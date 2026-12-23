import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.text.Normalizer;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Uma instância por pasta de dados. O acesso público passa pelo proxy HTTPS.
 * Sem configuração escuta somente no loopback. Requer JDK 17 ou 21.
 */
public final class Servidor {
    private static final SecureRandom RANDOM=new SecureRandom();
    private static final int DIAS_30=30*24*60*60, CUSTO=600_000;
    private final Path contas, sessoes;
    private final Encontros encontros;
    private final InterfaceWeb webApp;
    private final FileLock exclusividade;
    private final String origem, cookie;
    private final boolean https;
    private long minuto;
    private int total;
    private final Map<String,Integer> tentativas=new HashMap<>();

    public static void main(String[] args) throws Exception {
        Map<String,String> env=System.getenv();
        boolean container="1".equals(env.get("AGAPE_CONTAINER"));
        boolean teste=Arrays.asList(args).contains("--wifi");
        int porta=Integer.parseInt(env.getOrDefault("AGAPE_PORTA",container?env.getOrDefault("PORT","10000"):"8080"));
        if(porta<1||porta>65535) throw new IllegalArgumentException("Porta inválida");
        String externa=env.getOrDefault("AGAPE_ORIGEM",container?env.getOrDefault("RENDER_EXTERNAL_URL",""):"").trim();
        if(!externa.isEmpty() && !externa.matches("https://[a-z0-9.-]+(:[0-9]+)?"))
            throw new IllegalArgumentException("Informe a origem HTTPS sem caminho e sem barra final.");
        if(container && (externa.isEmpty()||env.getOrDefault("AGAPE_SENHA_ADM","").strip().length()<12
              ||env.getOrDefault("AGAPE_DADOS","").isBlank()))
            throw new IllegalArgumentException("Configure endereço HTTPS, senha administrativa forte e disco persistente.");
        Path pasta=Path.of(env.getOrDefault("AGAPE_DADOS",
            Path.of(System.getProperty("user.home"),".agape-church").toString()));
        String host=container?"0.0.0.0":"127.0.0.1";
        String senhaTeste=null;
        if(teste) {
            if(container||!externa.isEmpty()||!Collections.disjoint(env.keySet(),Set.of("AGAPE_DADOS","AGAPE_SENHA_ADM",
                "AGAPE_RESEND_API_KEY","AGAPE_EMAIL_DE","AGAPE_YOUVERSION_APP_KEY")))
                throw new IllegalArgumentException("Abra outro terminal sem variáveis do servidor para testar o Wi-Fi.");
            host=redeLocal();
            pasta=Path.of(System.getProperty("user.home"),".agape-church-wifi-teste");
            senhaTeste=aleatorio().substring(0,16);
        }
        String local="http://"+host+":"+porta;
        Servidor app=new Servidor(pasta,externa.isEmpty()?local:externa,senhaTeste);
        HttpServer http=HttpServer.create(new InetSocketAddress(host,porta),128);
        http.createContext("/",app::atender);
        http.setExecutor(new ThreadPoolExecutor(6,24,30,TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(64),new ThreadPoolExecutor.CallerRunsPolicy()));
        app.relogio.scheduleWithFixedDelay(app.webApp::conferir,3,3,TimeUnit.SECONDS);
        Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(app::limpar,0,6,TimeUnit.HOURS);
        Executors.newSingleThreadScheduledExecutor().scheduleWithFixedDelay(
            app.encontros::enviarPendentes,2,8,TimeUnit.SECONDS);
        http.start();
        System.out.println("Ágape Church em "+app.origem);
        if(teste) {
            System.out.println("TESTE em Wi-Fi privado. HTTP sem criptografia. Use só dados e senhas fictícios.");
            System.out.println("Abra o endereço acima em cada celular conectado à mesma rede.");
            System.out.println("Login de teste do administrador: adm   Senha temporária: "+senhaTeste);
            System.out.println("Mantenha esta janela aberta. Para encerrar pressione Ctrl+C.");
        }
    }

    private static String redeLocal() throws IOException {
        List<String> ips=new ArrayList<>();
        for(NetworkInterface placa:Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if(!placa.isUp()||placa.isLoopback()||placa.isPointToPoint()) continue;
            for(InetAddress a:Collections.list(placa.getInetAddresses()))
                if(a instanceof Inet4Address && a.isSiteLocalAddress()) ips.add(a.getHostAddress());
        }
        if(ips.isEmpty()) throw new IOException("Conecte o computador ao Wi-Fi privado e tente novamente.");
        if(ips.size()==1) return ips.get(0);
        System.out.println("Escolha o endereço IPv4 do Wi-Fi do computador");
        for(int i=0;i<ips.size();i++) System.out.println((i+1)+"  "+ips.get(i));
        Scanner teclado=new Scanner(System.in);
        int indice=teclado.nextInt()-1;
        if(indice<0||indice>=ips.size()) throw new IOException("Opção inválida.");
        return ips.get(indice);
    }
    Servidor(Path raiz,String origem,String senhaTeste) throws IOException {
        this.origem=origem;
        https=origem.startsWith("https://");
        cookie=https?"__Host-agape":"agape_local";
        webApp=new InterfaceWeb(!chaveBiblia.isBlank(),senhaTeste!=null);
        if(!Files.exists(raiz) && FileSystems.getDefault().supportedFileAttributeViews().contains("posix"))
            Files.createDirectories(raiz,PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
        else Files.createDirectories(raiz);
        exclusividade=FileChannel.open(raiz.resolve(".instancia"),StandardOpenOption.CREATE,StandardOpenOption.WRITE).tryLock();
        if(exclusividade==null) throw new IOException("Já existe um servidor usando esta pasta de dados.");
        contas=Files.createDirectories(raiz.resolve("contas"));
        sessoes=Files.createDirectories(raiz.resolve("sessoes"));
        encontros=new Encontros(raiz);
        administrador=raiz.resolve("administrador.properties");
        publicacoes=Files.createDirectories(raiz.resolve("publicacoes"));
        caixa=Files.createDirectories(raiz.resolve("mensagens"));
        carregar(publicacoes,posts);carregar(caixa,mensagens);
        preferencias=Files.createDirectories(raiz.resolve("preferencias"));
        try(var itens=Files.newDirectoryStream(preferencias,"*.properties")) {
            for(Path arq:itens) {
                Properties p=ler(arq);
                escolhas.put(arq.getFileName().toString().replace(".properties",""),p);
                for(String k:p.stringPropertyNames()) if(k.startsWith("c.")) totais.merge(k.substring(2),1,Integer::sum);
            }
        }
        prepararAdministrador(senhaTeste);
        Properties adm=conta("adm");
        if(adm!=null) encontros.registrar("adm",adm);
    }

    /** Versão distribuída da interface, independente de posts, contas e sessões. */
    private static final class InterfaceWeb {
        private final Path arquivo=Path.of("AgapeChurch.html");
        private final String modo, selo;
        private final Map<String,byte[]> recursos=new HashMap<>();
        private record Edicao(String id,byte[] html) {}
        private volatile Edicao atual;
        private java.nio.file.attribute.FileTime data;
        private long tamanho;
        InterfaceWeb(boolean biblia,boolean wifi) throws IOException {
            modo="data-acesso='servidor'"+(biblia?" data-biblia='api'":"")+(wifi?" data-teste='wifi'":"");
            StringBuilder base=new StringBuilder(modo);
            for(String nome:List.of("app.webmanifest","sw.js","icone-180.png","icone-192.png","icone-512.png")) {
                byte[] bytes=Files.readAllBytes(Path.of("servidor","web",nome));
                recursos.put("/"+nome,bytes);
                base.append(Base64.getEncoder().encodeToString(bytes));
            }
            selo=base.append(System.getenv().getOrDefault("AGAPE_VERSAO","")).toString();
            atualizar();
        }
        private void atualizar() throws IOException {
            var modificado=Files.getLastModifiedTime(arquivo);
            long bytes=Files.size(arquivo);
            if(modificado.equals(data)&&bytes==tamanho) return;
            String html=Files.readString(arquivo);
            if(!html.contains("<main data-acesso='local'") || !html.contains("id='nova-versao'")
                || !html.stripTrailing().endsWith("</body></html>"))
                throw new IOException("Gere o AgapeChurch.html completo antes de publicar.");
            String id;
            try {id=chave(html+selo).substring(0,24);}
            catch(GeneralSecurityException e) {throw new IOException(e);}
            String cab="<link rel='manifest' href='/app.webmanifest'><link rel='apple-touch-icon' href='/icone-180.png'>"
                +"<meta name='theme-color' content='#161d2c'><meta name='apple-mobile-web-app-capable' content='yes'>";
            String pagina=html.replace("</head>",cab+"</head>")
                .replace("<main data-acesso='local'","<main "+modo+" data-versao-app='"+id+"'");
            atual=new Edicao(id,pagina.getBytes(UTF_8));
            data=modificado;tamanho=bytes;
        }
        void conferir() {
            try {atualizar();} catch(IOException e) { /* Mantém a última página válida durante a troca. */ }
        }
        String id() {return atual.id();}
        void servir(HttpExchange x,String caminho) throws IOException {
            Edicao pagina=atual;
            Headers h=x.getResponseHeaders();
            h.set("X-Agape-Versao",pagina.id());
            switch(caminho) {
                case "/" -> {
                    h.set("Content-Type","text/html; charset=utf-8");
                    responder(x,200,pagina.html());
                }
                case "/versao" -> json(x,200,"{\"versao\":"+texto(pagina.id())+"}");
                case "/app.webmanifest","/sw.js","/icone-180.png","/icone-192.png","/icone-512.png" -> {
                    h.set("Content-Type",caminho.endsWith(".png")?"image/png":
                        caminho.endsWith(".js")?"text/javascript; charset=utf-8":"application/manifest+json; charset=utf-8");
                    responder(x,200,recursos.get(caminho));
                }
                default -> responder(x,404,null);
            }
        }
    }
    // A conta administrativa não é um cadastro comum e não pode ser criada pela rota pública.
    private final Path administrador, publicacoes, caixa;
    private final Map<String,Properties> posts=new LinkedHashMap<>(), mensagens=new LinkedHashMap<>();
    private final ScheduledExecutorService relogio=Executors.newSingleThreadScheduledExecutor();
    private final ExecutorService avisar=Executors.newFixedThreadPool(3);
    private final Set<Espera> esperas=new HashSet<>();
    private String versao=aleatorio(), privada=aleatorio(), catalogo=aleatorio();
    private final Path preferencias;
    private final Map<String,Properties> escolhas=new HashMap<>();
    private final Map<String,Integer> totais=new HashMap<>();
    private final Map<String,String> pessoais=new HashMap<>();
    private record Espera(HttpExchange x,boolean adm,String conta,String publico,Path token) {}
    private static final Set<String> SECOES=Set.of("noticias","agenda","trilhas","palavras","avisos","testemunhos",
        "aovivo","projetos","leituras","paginas","downloads","grupos","biblia","capa","tv","assinaturas");
    private static final List<String> CAMPOS=List.of("id","titulo","texto","link","imagem","data","hora","local",
        "autor","tema","inscricao","area","quando","oculto","removido","de","tipo","concluida","destaque");
    private static void carregar(Path pasta,Map<String,Properties> destino) throws IOException {
        try(DirectoryStream<Path> itens=Files.newDirectoryStream(pasta,"*.properties")) {
            for(Path arq:itens) {
                Properties p=ler(arq);
                destino.put(p.getProperty("id"),p);
            }
        }
    }
    private static void gravar(Path arquivo,Properties p) throws IOException {
        Path temp=Files.createTempFile(arquivo.getParent(),".gravando",".tmp");
        try {
            try(OutputStream out=Files.newOutputStream(temp)) {p.store(out,null);}
            try {Files.move(temp,arquivo,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e) {Files.move(temp,arquivo,StandardCopyOption.REPLACE_EXISTING);}
        } finally {Files.deleteIfExists(temp);}
    }
    private static void definirSenha(Properties conta,String senha) throws GeneralSecurityException {
        String sal=aleatorio();
        conta.setProperty("salSenha",sal);
        conta.setProperty("controle",aleatorio());
        conta.setProperty("verificador",Base64.getEncoder().encodeToString(derivar(senha,sal)));
    }
    private static boolean confere(Properties conta,String senha) throws GeneralSecurityException {
        byte[] teste=derivar(senha,conta==null?aleatorio():conta.getProperty("salSenha",conta.getProperty("sal")));
        return conta!=null && MessageDigest.isEqual(teste,Base64.getDecoder().decode(conta.getProperty("verificador")));
    }
    private void prepararAdministrador(String senhaTeste) throws IOException {
        String senha=senhaTeste!=null?senhaTeste:System.getenv().getOrDefault("AGAPE_SENHA_ADM","");
        if(https && senha.isEmpty()) {
            System.err.println("Administração desativada. Configure AGAPE_SENHA_ADM para a origem HTTPS.");
            return;
        }
        if(!senha.isEmpty() && (senha.strip().length()<12 || senha.length()>128))
            throw new IllegalArgumentException("A senha administrativa configurada deve ter de 12 a 128 caracteres.");
        if(senha.isEmpty()) senha="adm";
        try {
            Properties adm=ler(administrador);
            if(adm==null) {
                adm=new Properties();
                adm.setProperty("sal",aleatorio());
                adm.setProperty("email","adm");
                adm.setProperty("nome","Administrador");
                adm.setProperty("admin","true");
            } else if(confere(adm,senha)) return;
            definirSenha(adm,senha);
            gravar(administrador,adm);
        } catch(GeneralSecurityException ex) {throw new IOException(ex);}
    }
    private Properties conta(String id) throws IOException {
        if(id==null) return null;
        if("adm".equals(id)) return https&&System.getenv().getOrDefault("AGAPE_SENHA_ADM","").isBlank()?null:ler(administrador);
        return id.matches("[0-9a-f]{64}")?ler(contas.resolve(id)):null;
    }
    private static String obj(Properties p,String... campos) {
        StringJoiner j=new StringJoiner(",","{","}");
        for(String k:campos) if(p.containsKey(k)) j.add(texto(k)+":"+texto(p.getProperty(k)));
        return j.toString();
    }
    private static String itens(Collection<Properties> objetos) {
        StringJoiner j=new StringJoiner(",","[","]");
        for(Properties p:objetos) j.add(obj(p,CAMPOS.toArray(String[]::new)));
        return j.toString();
    }
    private static void json(HttpExchange x,int status,String valor) throws IOException {
        x.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");
        responder(x,status,valor.getBytes(UTF_8));
    }
    private String revisao(boolean adm,String publico) {
        return (adm?privada:versao)+pessoais.getOrDefault(publico,"");
    }
    private synchronized void avisarPessoa(String publico) {
        if(publico==null) return;
        pessoais.put(publico,aleatorio());
        for(Espera e:new ArrayList<>(esperas)) if(e.publico().equals(publico)) liberar(e);
    }
    // Espera assíncrona. A mudança libera imediatamente os clientes, sem ocupar as threads HTTP.
    private synchronized void mudou(boolean todos) {
        privada=aleatorio();
        if(todos) versao=aleatorio();
        for(Espera e:new ArrayList<>(esperas)) if(todos||e.adm()) liberar(e);
    }
    private synchronized void liberar(Espera e) {
        if(!esperas.remove(e)) return;
        String v=revisao(e.adm(),e.publico());
        avisar.execute(()->{
            try {
                if(!e.conta().equals(restaurar(e.token()))) responder(e.x(),401,null);
                else json(e.x(),200,"{\"versao\":"+texto(v)+"}");
            } catch(IOException ignored) { /* aplicativo fechado */ }
            finally {e.x().close();}
        });
    }
    private static Encontros.Erro erro(String s) {return new Encontros.Erro(400,s);}
    private static String valor(Map<String,String> d,String campo,int limite) {
        String s=d.getOrDefault(campo,"").strip();
        if(s.length()>limite||s.chars().anyMatch(c->Character.isISOControl(c)&&
           !("texto".equals(campo)&&(c=='\n'||c=='\r'||c=='\t')))) throw erro("Revise o campo "+campo+".");
        return s;
    }
    private static boolean web(String s) {
        try {
            URI u=URI.create(s);
            return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null;
        } catch(IllegalArgumentException e) {return false;}
    }
    private void publicar(Map<String,String> d) throws IOException {
        String id=valor(d,"id",75), area=valor(d,"area",25);
        if(!SECOES.contains(area)||!id.matches(area+"-([0-9]{1,3}|n[a-f0-9]{32})")) throw erro("Publicação inválida.");
        Properties anterior=posts.get(id);
        if(!Objects.equals(d.getOrDefault("versaoItem",""),anterior==null?"":anterior.getProperty("quando")))
            throw new Encontros.Erro(409,"Este item mudou em outro aparelho. Reabra a publicação.");
        Properties p=new Properties();
        p.setProperty("id",id);p.setProperty("area",area);
        p.setProperty("quando",Long.toString(Math.max(System.currentTimeMillis(),
            anterior==null?0:Long.parseLong(anterior.getProperty("quando"))+1)));
        if("1".equals(d.get("removido"))) p.setProperty("removido","1");
        else {
            for(String k:List.of("titulo","autor","tema","texto","link","imagem","data","hora","local","inscricao","oculto","destaque")) {
                int limite=switch(k){case "texto" -> 16000;case "imagem" -> 700000;case "link" -> 2048;default -> 180;};
                String s=valor(d,k,limite);
                if(!s.isEmpty()) p.setProperty(k,s);
            }
            if(!p.containsKey("titulo")) throw erro("Informe o título.");
            String img=p.getProperty("imagem","");
            if(!img.isEmpty() && !web(img) && !img.matches("data:image/(jpeg|png|webp);base64,[A-Za-z0-9+/]+=*")
                && !img.matches("im-[a-z0-9]+")) throw erro("Use uma imagem ou um endereço HTTPS válido.");
            if(Set.of("avisos","testemunhos","biblia","leituras").contains(area)&&!p.containsKey("texto"))
                throw erro("Preencha o texto.");
            if(area.equals("downloads")&&!p.containsKey("link")) throw erro("Informe o link do arquivo.");
            if(p.containsKey("link")&&!web(p.getProperty("link"))) throw erro("Informe um link HTTPS válido.");
            if(area.equals("agenda") && (!p.containsKey("data")||!p.containsKey("hora")))
                throw erro("Escolha o dia e o horário do evento.");
            try {
                if(p.containsKey("data")) LocalDate.parse(p.getProperty("data"));
                if(p.containsKey("hora")) LocalTime.parse(p.getProperty("hora"));
            } catch(DateTimeException e) {throw erro("Confira a data e o horário.");}
        }
        gravar(publicacoes.resolve(id+".properties"),p);
        posts.put(id,p);
        catalogo=aleatorio();
        Properties m=mensagens.get(d.get("mensagem"));
        if(m!=null&&"testemunho".equals(m.getProperty("tipo"))&&area.equals("testemunhos")) {
            m.setProperty("concluida","1");
            gravar(caixa.resolve(m.getProperty("id")+".properties"),m);
        }
        mudou(true);
    }
    private void mensagem(String de,Map<String,String> d) throws IOException {
        String tipo=valor(d,"tipo",20),titulo=valor(d,"titulo",180),corpo=valor(d,"texto",6000);
        if(!Set.of("oracao","contato","testemunho").contains(tipo)||titulo.isEmpty()||corpo.isEmpty())
            throw erro("Preencha todos os campos.");
        long inicio=System.currentTimeMillis()-60000;
        if(mensagens.values().stream().filter(p->p.getProperty("de").equals(de)&&Long.parseLong(p.getProperty("quando"))>inicio).count()>=6)
            throw new Encontros.Erro(429,"Aguarde um momento.");
        String id=aleatorio();
        Properties p=new Properties();
        p.setProperty("de",de);p.setProperty("id",id);p.setProperty("tipo",tipo);
        p.setProperty("titulo",titulo);p.setProperty("texto",corpo);
        p.setProperty("quando",Long.toString(System.currentTimeMillis()));
        gravar(caixa.resolve(id+".properties"),p);
        mensagens.put(id,p);
        mudou(false);
    }
    private synchronized void gerirPessoa(String acao,Map<String,String> d) throws IOException,GeneralSecurityException {
        String publico=valor(d,"id",120);
        boolean novo=acao.equals("adicionar");
        String original=novo?null:encontros.identificador(publico);
        if(!novo && original==null) throw erro("Cadastro indisponível.");
        Properties p=novo?new Properties():conta(original);
        if(p==null || (!novo&&!Encontros.publico(p).equals(publico))) throw erro("Cadastro indisponível.");
        if(!novo && d.containsKey("versaoPessoa") && !p.getProperty("revisao","0").equals(d.get("versaoPessoa")))
            throw new Encontros.Erro(409,"Este cadastro mudou em outro aparelho. Reabra o cadastro.");
        if(acao.equals("remover")) {
            if(!p.getProperty("email").equals(d.get("email"))) throw erro("Confira o e-mail antes de remover.");
            encontros.excluir(original,publico);
            for(Properties m:new ArrayList<>(mensagens.values())) if(publico.equals(m.getProperty("de"))) {
                Files.deleteIfExists(caixa.resolve(m.getProperty("id")+".properties"));
                mensagens.remove(m.getProperty("id"));
            }
            Files.deleteIfExists(contas.resolve(original));
            Files.deleteIfExists(preferencias.resolve(publico+".properties"));
            Properties prefs=escolhas.remove(publico);
            if(prefs!=null) for(String k:prefs.stringPropertyNames())
                if(k.startsWith("c.")) ajustarTotal(k.substring(2),-1);
            pessoais.remove(publico);
        } else {
            String nome=valor(d,"nome",100), email=valor(d,"email",254).toLowerCase(Locale.ROOT);
            String senha=d.getOrDefault("senha","");
            if(nome.isEmpty()||!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw erro("Confira o nome e o e-mail.");
            if((novo||!senha.isEmpty())&&(senha.length()<8||senha.length()>128)) throw erro("Use uma senha de 8 a 128 caracteres.");
            String id=chave(email);
            if(!id.equals(original) && Files.exists(contas.resolve(id))) throw erro("Este e-mail já está cadastrado.");
            if(novo) p.setProperty("sal",aleatorio());
            p.setProperty("revisao",aleatorio());
            p.setProperty("nome",nome);p.setProperty("email",email);
            if(!senha.isEmpty()) definirSenha(p,senha);
            if(!id.equals(original)) {
                p.setProperty("controle",aleatorio());
                if(!criar(contas.resolve(id),p)) throw erro("Este e-mail já está cadastrado.");
                if(!novo) {
                    Files.deleteIfExists(contas.resolve(original));
                    encontros.desvincular(original);
                }
            } else gravar(contas.resolve(id),p);
            encontros.registrar(id,p);
        }
        mudou(true);
    }
    private void ajustarTotal(String id,int delta) {
        if(totais.merge(id,delta,Integer::sum)<=0) totais.remove(id);
    }
    private String atividades(String eu) {
        StringJoiner lista=new StringJoiner(",","[","]"), contagem=new StringJoiner(",","{","}");
        for(String k:escolhas.getOrDefault(eu,new Properties()).stringPropertyNames()) lista.add(texto(k));
        totais.forEach((k,v)->contagem.add(texto(k)+":"+v));
        return ",\"escolhas\":"+lista+",\"totais\":"+contagem;
    }
    // A escrita indica o estado final. Repetir um clique após perda da resposta não duplica a contagem.
    private void escolher(String eu,Map<String,String> d) throws IOException {
        String tipo=d.getOrDefault("tipo",""), estado=d.getOrDefault("ativo","");
        String[] ids=d.getOrDefault("itens","").split(",",-1);
        if(!Set.of("f","c","l","b").contains(tipo)||!Set.of("0","1").contains(estado)
             ||ids.length>100||(!tipo.equals("l")&&ids.length!=1)) throw erro("Opção inválida.");
        Properties p=(Properties)escolhas.getOrDefault(eu,new Properties()).clone();
        boolean alterou=false;
        for(String id:ids) {
            if(tipo.equals("b")) {
                String[] ref=id.split(":",-1);
                if(ref.length!=3 || !Set.of("NVT","NVI","igreja").contains(ref[0]) ||
                   !ref[2].matches("[1-9][0-9]{0,2}") || Integer.parseInt(ref[2])>Leitura.LIVROS.getOrDefault(ref[1],0))
                    throw erro("Referência inválida.");
                if(p.containsKey("b."+id)) return;
                p.keySet().removeIf(k->k.toString().startsWith("b."));
                p.setProperty("b."+id,"1");
                alterou=true;
                continue;
            }
            boolean valido=switch(tipo) {
                case "c" -> id.matches("[0-2]") || (id.matches("n[a-f0-9]{32}") && posts.containsKey("testemunhos-"+id));
                case "f" -> Set.of("conexao","ndn","ndnquarenta","homens","uncao","consolai","batismo","pre","conferencia").contains(id)
                    || (id.matches("agenda-(n[a-f0-9]{32}|[0-9]{1,3})") && posts.containsKey(id));
                default -> id.matches("[0-5]") || (id.matches("avisos-(n[a-f0-9]{32}|[0-9]{1,3})-[0-9]{1,18}")
                    && posts.containsKey(id.substring(0,id.lastIndexOf('-'))));
            };
            if(!valido) throw erro("Item indisponível.");
            String k=tipo+"."+id;
            if(estado.equals("1")) alterou|=p.setProperty(k,"1")==null;
            else alterou|=p.remove(k)!=null;
        }
        if(!alterou) return;
        if(p.size()>5000) throw erro("Limite de itens atingido.");
        gravar(preferencias.resolve(eu+".properties"),p);
        escolhas.put(eu,p);
        if(tipo.equals("c")) {
            ajustarTotal(ids[0],estado.equals("1")?1:-1);
            mudou(true);
        } else avisarPessoa(eu);
    }
    private synchronized String gerir(String acao,boolean adm,Properties usuario,Map<String,String> d) throws IOException,GeneralSecurityException {
        String de=Encontros.publico(usuario);
        if(acao.equals("dados")) {
            Collection<Properties> lista=posts.values();
            if(!adm) lista=lista.stream().map(p->{
                if(!"1".equals(p.getProperty("oculto"))) return p;
                Properties oculto=new Properties();
                for(String k:List.of("id","area","oculto","quando")) oculto.setProperty(k,p.getProperty(k));
                return oculto;
            }).toList();
            return "{\"versao\":"+texto(revisao(adm,de))+",\"nome\":"+texto(usuario.getProperty("nome"))+
                ",\"catalogo\":"+texto(catalogo)+(catalogo.equals(d.get("catalogo"))?"":",\"posts\":"+itens(lista))+
                atividades(de)+(adm?",\"mensagens\":"+itens(mensagens.values())+encontros.painel():"")+"}";
        }
        if(acao.equals("escolher")) escolher(de,d);
        else if(acao.equals("enviar")) mensagem(de,d);
        else if(!adm) throw new Encontros.Erro(403,"Acesso restrito à administração.");
        else switch(acao) {
            case "publicar" -> publicar(d);
            case "adicionar","editar","remover" -> gerirPessoa(acao,d);
            case "presenca" -> {encontros.presenca(d.get("id"),d.getOrDefault("valor",""));mudou(false);}
            case "arquivar","excluir" -> {
                Properties p=mensagens.get(d.get("id"));
                if(p==null) throw erro("Mensagem indisponível.");
                String id=p.getProperty("id");Path arquivo=caixa.resolve(id+".properties");
                if(acao.equals("excluir")) {Files.deleteIfExists(arquivo);mensagens.remove(id);}
                else {p.setProperty("concluida","1");gravar(arquivo,p);}
                mudou(false);
            }
            default -> throw new Encontros.Erro(404,"Ação desconhecida.");
        }
        return "{\"ok\":true}";
    }
    private boolean painel(HttpExchange x,String acao) throws IOException,GeneralSecurityException {
        Path token=atual(x);
        String id=restaurar(token);
        Properties usuario=conta(id);
        if(usuario==null||!Encontros.publico(usuario).equals(x.getRequestHeaders().getFirst("X-Agape-Conta"))) {
            responder(x,401,null);return false;
        }
        boolean adm=id.equals("adm");
        String publico=Encontros.publico(usuario);
        Map<String,String> dados=formulario(x,adm&&acao.equals("publicar")?2400000:90000);
        if(acao.equals("esperar")) {
            synchronized(this) {
                if(esperas.size()<1500 && revisao(adm,publico).equals(dados.get("versao"))) {
                    Espera e=new Espera(x,adm,id,publico,token);
                    esperas.add(e);
                    relogio.schedule(()->liberar(e),10,TimeUnit.SECONDS);
                    return true;
                }
                if(esperas.size()>=1500) {responder(x,429,null);return false;}
                json(x,200,"{\"versao\":"+texto(revisao(adm,publico))+"}");
            }
        } else {
            try {json(x,200,gerir(acao,adm,usuario,dados));}
            catch(Encontros.Erro e) {json(x,e.status,"{\"erro\":"+texto(e.getMessage())+"}");}
        }
        return false;
    }

    private static void responder(HttpExchange x,int status,byte[] dados) throws IOException {
        x.sendResponseHeaders(status,dados==null?-1:dados.length);
        if(dados!=null) x.getResponseBody().write(dados);
    }
    private static String texto(String s) {
        return "\""+s.replace("\\","\\\\").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t").replace("\"","\\\"")+"\"";
    }
    private static void perfil(HttpExchange x,Properties p) throws IOException {
        String json="{\"id\":"+texto(Encontros.publico(p))+",\"nome\":"+texto(p.getProperty("nome"))+",\"email\":"+texto(p.getProperty("email"))+("true".equals(p.getProperty("admin"))?",\"admin\":true":"")+"}";
        x.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");
        responder(x,200,json.getBytes(UTF_8));
    }
    private static Map<String,String> formulario(HttpExchange x) throws IOException {
        return formulario(x,8192);
    }
    private static Map<String,String> formulario(HttpExchange x,int max) throws IOException {
        byte[] corpo=x.getRequestBody().readNBytes(max+1);
        if(corpo.length>max) throw new IllegalArgumentException();
        Map<String,String> campos=new HashMap<>();
        for(String par:new String(corpo,UTF_8).split("&")) {
            String[] item=par.split("=",2);
            if(item.length==2) campos.put(item[0],URLDecoder.decode(item[1],UTF_8));
        }
        return campos;
    }
    private static String aleatorio() {
        byte[] b=new byte[32];RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
    private static String chave(String s) throws GeneralSecurityException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(UTF_8)));
    }
    private static byte[] derivar(String senha,String sal) throws GeneralSecurityException {
        PBEKeySpec spec=new PBEKeySpec(senha.toCharArray(),sal.getBytes(UTF_8),CUSTO,256);
        try {return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}
        finally {spec.clearPassword();}
    }
    private static Properties ler(Path arquivo) throws IOException {
        Properties itens=new Properties();
        try(InputStream in=Files.newInputStream(arquivo)) {itens.load(in);return itens;}
        catch(NoSuchFileException e) {return null;}
    }
    private synchronized boolean criar(Path destino,Properties dados) throws IOException {
        if(Files.exists(destino)) return false;
        Path temp=Files.createTempFile(destino.getParent(),".novo",".tmp");
        try {
            try(OutputStream out=Files.newOutputStream(temp)) {dados.store(out,null);}
            Files.move(temp,destino);
            return true;
        } finally {Files.deleteIfExists(temp);}
    }
    private synchronized boolean excesso(String id) {
        long agora=System.currentTimeMillis()/60000L;
        if(agora!=minuto) {minuto=agora;tentativas.clear();total=0;}
        return ++total>150 || tentativas.merge(id,1,Integer::sum)>10;
    }
    private Path atual(HttpExchange x) throws GeneralSecurityException {
        String memoria=x.getRequestHeaders().getFirst("X-Agape-Sessao");
        if(memoria!=null) return memoria.matches("[A-Za-z0-9_-]{43}")?sessoes.resolve(chave(memoria)):null;
        for(String linha:x.getRequestHeaders().getOrDefault("Cookie",List.of())) {
            for(String campo:linha.split(";")) {
                String[] par=campo.trim().split("=",2);
                if(par.length==2 && par[0].equals(cookie) && par[1].matches("[A-Za-z0-9_-]{43}"))
                    return sessoes.resolve(chave(par[1]));
            }
        }
        return null;
    }
    private void sessao(HttpExchange x,String conta,boolean manter,Properties titular) throws IOException,GeneralSecurityException {
        Path anterior=atual(x);
        if(anterior!=null) Files.deleteIfExists(anterior);
        String token="";
        if(conta!=null) {
            Properties p=new Properties();
            p.setProperty("conta",conta);
            p.setProperty("controle",titular.getProperty("controle",""));
            p.setProperty("ate",Long.toString(System.currentTimeMillis()+(manter?DIAS_30:86400)*1000L));
            do {token=aleatorio();} while(!criar(sessoes.resolve(chave(token)),p));
        }
        if(conta!=null && !manter) {
            // Credencial apenas em memória na tela ativa, sem restaurar após recarregar.
            x.getResponseHeaders().set("X-Agape-Sessao",token);
            token="";
        }
        x.getResponseHeaders().set("Set-Cookie",cookie+"="+token+"; Path=/; HttpOnly; SameSite=Strict; Max-Age="
            +(manter?DIAS_30:0)+(https?"; Secure":""));
    }
    private String restaurar(Path arquivo) throws IOException {
        if(arquivo==null) return null;
        Properties p=ler(arquivo);
        if(p==null) return null;
        if(Long.parseLong(p.getProperty("ate","0"))<=System.currentTimeMillis()) {
            Files.deleteIfExists(arquivo);return null;
        }
        String id=p.getProperty("conta");
        Properties atual=conta(id);
        if(atual==null||!p.getProperty("controle","").equals(atual.getProperty("controle",""))) {
            Files.deleteIfExists(arquivo);return null;
        }
        return id;
    }
    private void limpar() {
        try(DirectoryStream<Path> itens=Files.newDirectoryStream(sessoes)) {
            for(Path arq:itens) if(arq.getFileName().toString().matches("[0-9a-f]{64}")) restaurar(arq);
        } catch(IOException|RuntimeException e) {System.err.println("Falha ao limpar sessões vencidas.");}
    }
    private void identificar(HttpExchange x,boolean nova) throws IOException,GeneralSecurityException {
        Map<String,String> dados=formulario(x);
        String email=dados.getOrDefault("email","").strip().toLowerCase(Locale.ROOT);
        String nome=dados.getOrDefault("nome","").strip(),senha=dados.getOrDefault("senha","");
        if(!nova&&email.equals("adm")) {
            if(excesso("adm")) {responder(x,429,null);return;}
            Properties adm=conta("adm");
            if(senha.length()>128||!confere(adm,senha)) {responder(x,401,null);return;}
            sessao(x,"adm","true".equals(dados.get("lembrar")),adm);perfil(x,adm);return;
        }
        if(email.length()>254 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") ||
            email.chars().anyMatch(Character::isISOControl) || senha.length()<8 || senha.length()>128 ||
            (nova && (nome.isBlank() || nome.length()>100 || nome.chars().anyMatch(Character::isISOControl)))) {
            responder(x,400,null);return;
        }
        String id=chave(email);
        if(excesso(id)) {responder(x,429,null);return;}
        Path arquivo=contas.resolve(id);
        Properties conta;
        if(nova) {
            conta=new Properties();
            String sal=aleatorio();
            conta.setProperty("nome",nome);
            conta.setProperty("email",email);
            conta.setProperty("sal",sal);
            conta.setProperty("verificador",Base64.getEncoder().encodeToString(derivar(senha,sal)));
            conta.setProperty("controle",aleatorio());
            synchronized(this) {
                if(!criar(arquivo,conta)) {responder(x,409,null);return;}
                encontros.registrar(id,conta);
                mudou(false);
            }
        } else {
            conta=ler(arquivo);
            if(!confere(conta,senha)) {
                responder(x,401,null);return;
            }
        }
        sessao(x,id,"true".equals(dados.get("lembrar")),conta);
        perfil(x,conta);
    }
    // Apenas o servidor conhece a chave. As versões editáveis do painel ficam separadas.
    private final String chaveBiblia=System.getenv().getOrDefault("AGAPE_YOUVERSION_APP_KEY","").trim();
    private final Semaphore consultasBiblia=new Semaphore(12);
    private static final class Leitura {
        private static final HttpClient CLIENTE=HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build();
        private static final Map<String,Integer> LIVROS=new HashMap<>();
        static {
            String livros="GEN50 EXO40 LEV27 NUM36 DEU34 JOS24 JDG21 RUT4 1SA31 2SA24 1KI22 2KI25 "+
                "1CH29 2CH36 EZR10 NEH13 EST10 JOB42 PSA150 PRO31 ECC12 SNG8 ISA66 JER52 LAM5 "+
                "EZK48 DAN12 HOS14 JOL3 AMO9 OBA1 JON4 MIC7 NAM3 HAB3 ZEP3 HAG2 ZEC14 MAL4 "+
                "MAT28 MRK16 LUK24 JHN21 ACT28 ROM16 1CO16 2CO13 GAL6 EPH6 PHP4 COL4 1TH5 2TH3 "+
                "1TI6 2TI4 TIT3 PHM1 HEB13 JAS5 1PE5 2PE3 1JN5 2JN1 3JN1 JUD1 REV22";
            for(String livro:livros.split(" ")) LIVROS.put(livro.substring(0,3),Integer.parseInt(livro.substring(3)));
        }
        static HttpRequest pedido(String caminho,String chave) {
            return HttpRequest.newBuilder(URI.create("https://api.youversion.com/v1/bibles/"+caminho))
                .header("Accept","application/json").header("X-YVP-App-Key",chave)
                .timeout(Duration.ofSeconds(6)).GET().build();
        }
        static CompletableFuture<String> consultar(HttpRequest pedido) {
            return CLIENTE.sendAsync(pedido,HttpResponse.BodyHandlers.ofString(UTF_8)).thenApply(r->{
                String s=r.body().trim();
                if(r.statusCode()!=200 || s.length()>512000 || !s.startsWith("{") || !s.endsWith("}"))
                    throw new IllegalStateException("Leitura indisponível");
                return s;
            });
        }
    }
    private boolean biblia(HttpExchange x) throws IOException,GeneralSecurityException {
        Properties usuario=conta(restaurar(atual(x)));
        if(usuario==null || !Encontros.publico(usuario).equals(x.getRequestHeaders().getFirst("X-Agape-Conta"))) {
            responder(x,401,null);return false;
        }
        Map<String,String> dados=formulario(x,256);
        String edicao=switch(dados.getOrDefault("versao","")) {
            case "NVT" -> "1930";
            case "NVI" -> "129";
            default -> throw new IllegalArgumentException();
        };
        String livro=dados.getOrDefault("livro",""), cap=dados.getOrDefault("capitulo","");
        if(!cap.matches("[1-9][0-9]{0,2}") || Integer.parseInt(cap)>Leitura.LIVROS.getOrDefault(livro,0))
            throw new IllegalArgumentException();
        if(chaveBiblia.isBlank()) {json(x,200,"{}");return false;}
        HttpRequest direitos=Leitura.pedido(edicao,chaveBiblia);
        HttpRequest leitura=Leitura.pedido(edicao+"/passages/"+livro+"."+cap+"?format=text",chaveBiblia);
        if(!consultasBiblia.tryAcquire()) {responder(x,429,null);return false;}
        try {
            Leitura.consultar(direitos).thenCombine(Leitura.consultar(leitura),
                (v,p)->"{\"versao\":"+v+",\"passagem\":"+p+"}")
                .orTimeout(8,TimeUnit.SECONDS).whenComplete((resultado,erro)->{
                    try {json(x,200,erro==null?resultado:"{}");}
                    catch(IOException desconectado) { /* O leitor pode ter saído da tela. */ }
                    finally {consultasBiblia.release();x.close();}
                });
            return true;
        } catch(RuntimeException erro) {
            consultasBiblia.release();json(x,200,"{}");return false;
        }
    }
    private void atender(HttpExchange x) throws IOException {
        boolean retido=false;
        Headers h=x.getResponseHeaders();
        h.set("Cache-Control","no-store");
        h.set("X-Content-Type-Options","nosniff");
        h.set("Content-Security-Policy","frame-ancestors 'none'");
        h.set("Referrer-Policy","strict-origin-when-cross-origin");
        try {
            String caminho=x.getRequestURI().getRawPath();
            if(x.getRequestMethod().equals("GET") && !caminho.startsWith("/conta/")) {
                webApp.servir(x,caminho);return;
            }
            h.set("X-Agape-Versao",webApp.id());
            Headers pedido=x.getRequestHeaders();
            if(!caminho.startsWith("/conta/")) {responder(x,404,null);return;}
            if(!x.getRequestMethod().equals("POST") || !"1".equals(pedido.getFirst("X-Agape")) ||
                !origem.equals(pedido.getFirst("Origin"))) {responder(x,403,null);return;}
            if(caminho.equals("/conta/biblia")) {
                retido=biblia(x);return;
            }
            if(caminho.startsWith("/conta/painel/")) {
                retido=painel(x,caminho.substring("/conta/painel/".length()));return;
            }
            if(caminho.startsWith("/conta/discipulado/")) {
                String chave=restaurar(atual(x));
                if(chave==null) {responder(x,401,null);return;}
                String acao=caminho.substring("/conta/discipulado/".length());
                Map<String,String> dados=formulario(x);
                encontros.pedido(x,chave,acao,dados);
                if(x.getResponseCode()==200) {
                    String eu=pedido.getFirst("X-Agape-Conta");
                    if(acao.equals("marcar")||acao.equals("responder")) {
                        avisarPessoa(eu);
                        avisarPessoa(acao.equals("marcar")?dados.get("para"):encontros.solicitante(dados.get("id")));
                        mudou(false);
                    } else if(acao.equals("ler")||acao.equals("ler-todos")) avisarPessoa(eu);
                }
                return;
            }
            switch(caminho) {
                case "/conta/sessao" -> {
                    String id=restaurar(atual(x));
                    Properties conta=conta(id);
                    if(conta==null) responder(x,204,null); else perfil(x,conta);
                }
                case "/conta/sair" -> {sessao(x,null,false,null);responder(x,204,null);}
                case "/conta/cadastrar" -> identificar(x,true);
                case "/conta/entrar" -> identificar(x,false);
                default -> responder(x,404,null);
            }
        } catch(IllegalArgumentException ex) {responder(x,400,null);}
        catch(GeneralSecurityException|IOException ex) {
            if(x.getResponseCode()==-1) responder(x,500,null);
        } finally {if(!retido) x.close();}
    }

    /** Uma solicitação guarda também as duas notificações e a situação do envio de e-mail.
     * Uma única gravação registra a resposta e coloca o aviso na fila. */
    static final class Encontros {
        static final ZoneId BR=ZoneId.of("America/Sao_Paulo");
        private static final DateTimeFormatter FORMATO=DateTimeFormatter.ofPattern("dd/MM/uuuu 'às' HH:mm").withZone(BR);
        private final Path pasta;
        private record Pessoa(String id,String nome,String email,String busca,String revisao) {}
        private final Map<String,Pessoa> pessoas=new HashMap<>();
        private final Map<String,String> porConta=new HashMap<>();
        private final Map<String,Properties> registros=new LinkedHashMap<>();
        private final Map<String,Set<String>> indice=new HashMap<>();
        private final Map<String,Integer> consultas=new HashMap<>();
        private long minuto;
        private final String remetente=System.getenv().getOrDefault("AGAPE_EMAIL_DE","").strip();
        private final String segredo=System.getenv().getOrDefault("AGAPE_RESEND_API_KEY","").strip();
        private final HttpClient correio=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

        Encontros(Path raiz) throws IOException {
            pasta=Files.createDirectories(raiz.resolve("discipulados"));
            try(var arquivos=Files.newDirectoryStream(raiz.resolve("contas"))) {
                for(Path f:arquivos) {
                    String chave=f.getFileName().toString();
                    if(chave.matches("[0-9a-f]{64}")) registrar(chave,ler(f));
                }
            }
            try(var arquivos=Files.newDirectoryStream(pasta,"*.properties")) {
                for(Path f:arquivos) indexar(ler(f));
            }
        }
        static String publico(Properties conta) {
            // O identificador público não revela o endereço ou o verificador da conta.
            try {return chave("discipulado/"+conta.getProperty("sal"));}
            catch(GeneralSecurityException e) {throw new IllegalStateException(e);}
        }
        private static String normalizar(String s) {
            return Normalizer.normalize(s,Normalizer.Form.NFD).replaceAll("\\p{M}+","")
                .toLowerCase(Locale.ROOT).replaceAll("(?U)\\s+"," ").strip();
        }
        synchronized void registrar(String chave,Properties conta) {
            String id=publico(conta),nome=conta.getProperty("nome");
            pessoas.put(id,new Pessoa(id,nome,conta.getProperty("email"),normalizar(nome),conta.getProperty("revisao","0")));
            porConta.put(chave,id);
        }

        synchronized String identificador(String publico) {
            for(var e:porConta.entrySet()) if(!e.getKey().equals("adm")&&e.getValue().equals(publico)) return e.getKey();
            return null;
        }
        synchronized void desvincular(String chave) {porConta.remove(chave);}
        synchronized String solicitante(String id) {
            Properties r=registros.get(id);
            return r==null?null:r.getProperty("de");
        }
        synchronized void excluir(String chave,String id) throws IOException {
            for(String codigo:new ArrayList<>(ids(id))) {
                Files.deleteIfExists(pasta.resolve(codigo+".properties"));
                Properties r=registros.remove(codigo);
                for(String k:List.of("de","para")) indice.get(r.getProperty(k)).remove(codigo);
            }
            pessoas.remove(id);porConta.remove(chave);indice.remove(id);
        }
        synchronized void presenca(String codigo,String valor) throws IOException {
            Properties r=registros.get(codigo);
            if(r==null||!"aceito".equals(r.getProperty("estado"))||numero(r,"quando")>System.currentTimeMillis()
                ||!Set.of("sim","nao","").contains(valor)) throw erro("Escolha um encontro aceito que já ocorreu.");
            Properties p=(Properties)r.clone();
            p.setProperty("presenca",valor);salvar(p);
        }
        synchronized String painel() {
            StringJoiner lista=new StringJoiner(",","[","]");
            for(Pessoa p:pessoas.values()) if(!p.id.equals(porConta.get("adm"))) lista.add("{\"id\":"+texto(p.id)+",\"nome\":"+texto(p.nome)+",\"email\":"+texto(p.email)+",\"revisao\":"+texto(p.revisao)+"}");
            StringJoiner reunioes=new StringJoiner(",","[","]");
            for(Properties p:registros.values()) reunioes.add(obj(p,"id","de","para","estado","quando","presenca"));
            return ",\"pessoas\":"+lista+",\"reunioes\":"+reunioes;
        }

        private void indexar(Properties r) {
            String id=r.getProperty("id");
            registros.put(id,r);
            for(String campo:List.of("de","para"))
                indice.computeIfAbsent(r.getProperty(campo),k->new LinkedHashSet<>()).add(id);
        }
        private synchronized void salvar(Properties r) throws IOException {
            Path temp=Files.createTempFile(pasta,".edicao",".tmp");
            try {
                try(OutputStream out=Files.newOutputStream(temp)) {r.store(out,null);}
                Path destino=pasta.resolve(r.getProperty("id")+".properties");
                try {Files.move(temp,destino,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
                catch(AtomicMoveNotSupportedException e) {Files.move(temp,destino,StandardCopyOption.REPLACE_EXISTING);}
                indexar(r);
            } finally {Files.deleteIfExists(temp);}
        }
        private static long numero(Properties r,String chave) {return Long.parseLong(r.getProperty(chave,"0"));}
        private static boolean pendente(Properties r) {return r.getProperty("estado").equals("pendente");}
        private static boolean recebido(Properties r,String eu) {return eu.equals(r.getProperty("para"));}
        private static class Erro extends RuntimeException {
            final int status;
            Erro(int status,String msg) {super(msg);this.status=status;}
        }
        private String buscar(String eu,String termo) {
            String q=normalizar(termo);
            if(q.length()<2||q.length()>100) return "[]";
            StringJoiner json=new StringJoiner(",","[","]");
            pessoas.values().stream()
                .filter(p->!p.id.equals(eu)&&!p.id.equals(porConta.get("adm"))&&p.busca.contains(q))
                .sorted(Comparator.comparing((Pessoa p)->!p.busca.startsWith(q)).thenComparing(Pessoa::busca).thenComparing(Pessoa::id))
                .limit(25).forEach(p->json.add("{\"id\":"+texto(p.id)+",\"nome\":"+texto(p.nome)+"}"));
            return json.toString();
        }
        private Set<String> ids(String eu) {return indice.getOrDefault(eu,Set.of());}
        private String listar(String eu) {
            StringJoiner json=new StringJoiner(",","[","]");
            for(String id:ids(eu)) {
                Properties r=registros.get(id);
                boolean entrada=recebido(r,eu);
                Pessoa pessoa=pessoas.get(r.getProperty(entrada?"de":"para"));
                json.add("{\"id\":"+texto(id)+",\"nome\":"+texto(pessoa==null?"Conta indisponível":pessoa.nome)
                    +",\"recebido\":"+entrada+",\"quando\":"+numero(r,"quando")+",\"criado\":"+numero(r,"criado")
                    +",\"resposta\":"+numero(r,"resposta")+",\"estado\":"+texto(r.getProperty("estado"))
                    +",\"leu\":"+r.containsKey(entrada?"leuConvite":"leuResposta")+"}");
            }
            return json.toString();
        }
        private boolean ocupado(String pessoa,long hora) {
            for(String id:ids(pessoa)) {
                Properties r=registros.get(id);
                if(hora==numero(r,"quando")&&"aceito".equals(r.getProperty("estado"))) return true;
            }
            return false;
        }
        private void marcar(String eu,String para,String local) throws IOException {
            if(eu.equals(para)||para.equals(porConta.get("adm"))||!pessoas.containsKey(para)) throw new Erro(400,"Escolha outra pessoa cadastrada.");
            long quando;
            try {
                if(!local.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}")) throw new DateTimeException("Formato");
                quando=LocalDateTime.parse(local).atZone(BR).toInstant().toEpochMilli();
            } catch(DateTimeException e) {throw new Erro(400,"Informe uma data e um horário válidos.");}
            long agora=System.currentTimeMillis();
            if(quando<=agora) throw new Erro(400,"Escolha uma data e um horário futuros.");
            for(String id:ids(eu)) {
                Properties r=registros.get(id);
                if(pendente(r)&&numero(r,"quando")==quando&&(recebido(r,para)||para.equals(r.getProperty("de"))))
                    throw new Erro(409,"Já existe um convite para esse dia e horário.");
            }
            if(ocupado(eu,quando)||ocupado(para,quando)) throw new Erro(409,"Horário indisponível. Escolha outro horário.");
            Properties r=new Properties();
            r.setProperty("id",aleatorio());
            r.setProperty("de",eu);
            r.setProperty("para",para);
            r.setProperty("quando",Long.toString(quando));
            r.setProperty("criado",Long.toString(agora));
            r.setProperty("estado","pendente");
            salvar(r);
        }
        private void responderConvite(String eu,String id,String estado) throws IOException {
            Properties r=registros.get(id);
            if(r==null||!recebido(r,eu)) throw new Erro(403,"Este convite não está disponível.");
            if(!estado.equals("aceito")&&!estado.equals("recusado")) throw new Erro(400,"Opção inválida.");
            long agora=System.currentTimeMillis(),quando=numero(r,"quando");
            if(!pendente(r)||quando<=agora) throw new Erro(409,"Este convite já foi respondido ou expirou.");
            if(estado.equals("aceito") && (ocupado(eu,quando)||ocupado(r.getProperty("de"),quando)))
                throw new Erro(409,"Horário indisponível. Você pode recusar este convite.");
            Properties novo=(Properties)r.clone();
            novo.setProperty("estado",estado);
            novo.setProperty("resposta",Long.toString(agora));
            novo.setProperty("leuConvite","1");
            novo.setProperty("email","pendente");
            salvar(novo);
        }
        private void marcarLeitura(String eu,String id) throws IOException {
            if(!ids(eu).contains(id)) throw new Erro(404,"Convite não encontrado.");
            Properties r=registros.get(id);
            boolean entrada=recebido(r,eu);
            String chave=entrada?"leuConvite":"leuResposta";
            if(r.containsKey(chave)||(!entrada&&pendente(r))) return;
            Properties novo=(Properties)r.clone();
            novo.setProperty(chave,"1");
            salvar(novo);
        }
        private synchronized String executar(String conta,String identidade,String acao,Map<String,String> d) throws IOException {
            String eu=porConta.get(conta);
            if(eu==null||!eu.equals(identidade)) throw new Erro(401,"Entre novamente para continuar.");
            long m=System.currentTimeMillis()/60000L;
            if(m!=minuto) {consultas.clear();minuto=m;}
            if(consultas.merge(eu+"/"+acao,1,Integer::sum)>(acao.equals("marcar")?12:100))
                throw new Erro(429,"Aguarde um momento e tente novamente.");
            String id=d.getOrDefault("id","");
            switch(acao) {
                case "buscar" -> {return buscar(eu,d.getOrDefault("q",""));}
                case "listar" -> {}
                case "marcar" -> marcar(eu,d.getOrDefault("para",""),d.getOrDefault("horario",""));
                case "responder" -> responderConvite(eu,id,d.getOrDefault("estado",""));
                case "ler" -> marcarLeitura(eu,id);
                case "ler-todos" -> {for(String item:ids(eu)) marcarLeitura(eu,item);}
                default -> throw new Erro(404,"Opção inválida.");
            }
            return listar(eu);
        }
        void pedido(HttpExchange x,String conta,String acao,Map<String,String> dados) throws IOException {
            String json;
            int status=200;
            try {json=executar(conta,x.getRequestHeaders().getFirst("X-Agape-Conta"),acao,dados);}
            catch(Erro e) {status=e.status;json="{\"erro\":"+texto(e.getMessage())+"}";}
            x.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");
            responder(x,status,json.getBytes(UTF_8));
        }

        // A fila é processada fora da requisição. Falhas do provedor não desfazem a resposta.
        private record Entrega(String id,String email,String nome,String estado,long quando) {}
        private synchronized List<Entrega> fila() {
            List<Entrega> fila=new ArrayList<>();
            long agora=System.currentTimeMillis();
            for(Properties r:registros.values()) {
                if(!"pendente".equals(r.getProperty("email")) || numero(r,"tentar")>agora) continue;
                Pessoa destino=pessoas.get(r.getProperty("de")),origem=pessoas.get(r.getProperty("para"));
                if(destino==null||origem==null||destino.email.equals("adm")) continue;
                fila.add(new Entrega(r.getProperty("id"),destino.email,origem.nome,r.getProperty("estado"),numero(r,"quando")));
                if(fila.size()>=12) break;
            }
            return fila;
        }
        private synchronized void resultado(String id,boolean entregue) throws IOException {
            if(!registros.containsKey(id)) return;
            Properties novo=(Properties)registros.get(id).clone();
            if(entregue) novo.setProperty("email","enviado");
            else {
                long n=numero(novo,"tentativas")+1;
                novo.setProperty("tentativas",Long.toString(n));
                novo.setProperty("tentar",Long.toString(System.currentTimeMillis()+Math.min(3600000L,30000L<<Math.min(7,n-1))));
                if(n>=18) {
                    novo.setProperty("email","falhou");
                    System.err.println("E-mail de discipulado não entregue após novas tentativas. Registro "+id);
                }
            }
            salvar(novo);
        }
        private boolean entregar(Entrega e) throws IOException,InterruptedException {
            String assunto="Ágape Church | Discipulado "+e.estado;
            String corpo=e.nome+" "+(e.estado.equals("aceito")?"aceitou":"recusou")
                +" seu convite para discipulado em "+FORMATO.format(Instant.ofEpochMilli(e.quando))
                +" (horário de Brasília).\n\nVocê também pode consultar a resposta em Mais → Discipulado.\n\nÁgape Church";
            String payload="{\"from\":"+texto(remetente)+",\"to\":["+texto(e.email)
                +"],\"subject\":"+texto(assunto)+",\"text\":"+texto(corpo).replace("\n","\\n")+"}";
            HttpRequest pedido=HttpRequest.newBuilder(URI.create("https://api.resend.com/emails"))
                .timeout(Duration.ofSeconds(12)).header("Authorization","Bearer "+segredo)
                .header("Content-Type","application/json").header("Idempotency-Key","discipulado-"+e.id)
                .POST(HttpRequest.BodyPublishers.ofString(payload,UTF_8)).build();
            int status=correio.send(pedido,HttpResponse.BodyHandlers.discarding()).statusCode();
            return status>=200 && status<300;
        }
        void enviarPendentes() {
            if(segredo.isEmpty()||remetente.isEmpty()) return;
            for(Entrega e:fila()) {
                boolean entregue=false;
                try {entregue=entregar(e);}
                catch(InterruptedException ex) {Thread.currentThread().interrupt();return;}
                catch(IOException|RuntimeException ex) {System.err.println("Falha temporária no envio de e-mail.");}
                try {resultado(e.id,entregue);}
                catch(IOException ex) {System.err.println("Não foi possível gravar a situação do e-mail.");}
            }
        }
    }

}
