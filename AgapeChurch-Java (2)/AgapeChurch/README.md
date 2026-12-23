# Ágape Church

## Comece pelo acesso compartilhado

Leia [LEIA-PRIMEIRO.txt](LEIA-PRIMEIRO.txt) para testar dois celulares pelo Wi-Fi ou instalar a versão web pelo endereço HTTPS. O ZIP inclui o servidor Java, a interface e um modelo de hospedagem. Os membros usam o endereço do serviço. A prévia HTML aberta como arquivo guarda dados apenas naquele navegador.

No Windows, execute **Iniciar-WiFi.bat**. Em outros sistemas, a partir desta pasta, execute `java -Dfile.encoding=UTF-8 servidor/Servidor.java --wifi`. Use somente uma rede privada e dados fictícios. O teste não é criptografado. A janela informa o endereço de acesso e a senha temporária da conta `adm`. O teste usa a pasta `.agape-church-wifi-teste` do usuário, separada dos dados da execução local comum e da produção.

## Acessar a administração

Abra o endereço do seu servidor ou a prévia individual `AgapeChurch.html`. Se já estiver conectado a uma conta comum, use **Mais → Sair**. Na prévia local, entre com o login `adm` e a senha `adm`. O painel abre na entrada. Use **Ver aplicativo** para conferir o resultado. Dentro do aplicativo, volte ao painel por **Mais → Administração**. A opção aparece somente para o administrador.

A prévia isolada serve para experimentar com dados fictícios. Use sempre o mesmo arquivo e o mesmo navegador. As contas e alterações ficam no armazenamento desse navegador, que tem limite de espaço e pode ser apagado. Evite dados pessoais e fotos reais nessa prévia. Para testar dois aparelhos com os mesmos dados ou lançar o aplicativo, use o servidor compartilhado. Os conteúdos de uma prévia local não migram para o servidor.

### Publicar sem alterar o código

1. Em **Publicar**, selecione em **Onde publicar** o destino da postagem. Para alterar algo que já existe, toque no item da lista.
2. Para um novo conteúdo, toque em **Nova publicação**, **Adicionar curso**, **Adicionar evento** ou **Criar notificação**. A capa da Agenda e a de Ao vivo são substituídas no próprio item.
3. Preencha o formulário. Em Agenda, informe data e hora de Brasília. Local, descrição, foto e link de inscrição são opcionais. Em Palavras, use **Destacar na Home e em Palavras** para incluir a mensagem nos destaques.
4. Use uma imagem JPG, PNG ou WebP de até 16 MB, ou uma URL HTTPS. O aplicativo adapta o arquivo enviado para caber no cartão. Para documentos, vídeos e transmissões, cole um link HTTPS. O servidor não hospeda arquivos de vídeo.
5. Toque em **Publicar** ou **Salvar alterações**. Para retirar um item temporariamente, marque **Ocultar dos membros** e salve. Desmarque para voltar a exibi-lo. **Excluir publicação** exige confirmação. Uma edição feita em outro aparelho precisa ser reaberta se houver conflito.

| Área | O que a administração controla |
| --- | --- |
| Fique por dentro | Notícias, textos, fotos e links na Home |
| Agenda e Capa da agenda | Eventos, inscrições por link, local, capa e horários |
| Trilhas | Inclusão, alteração e remoção dos cursos e dos links de vídeo |
| Palavras | Vídeos, título, descrição, autor e destaques |
| Notificações | Avisos no sino do aplicativo, com texto, foto e link |
| Ao vivo e Capa de Ao vivo | Programação, horários, links e arte de capa |
| Testemunhos | Texto, identificação e tema. A administração também pode revisar envios recebidos |
| Contribua | Publicações de campanhas e links externos. Nenhum cartão é processado aqui |
| Leituras, Nossas páginas, Downloads e Bíblia | Materiais, páginas, arquivos por link e textos na opção Igreja da Bíblia |
| Grupos e Assinaturas | Publicações informativas e links externos. Os acessos são ativados quando há conteúdo visível |

### Pessoas e indicadores

Em **Pessoas**, pesquise por nome ou e-mail, filtre e abra um cadastro. **Adicionar** cria uma conta com nome, e-mail e senha inicial. É possível editar o cadastro ou redefinir a senha sem visualizar a anterior. A troca de e-mail ou senha encerra as sessões do membro. A conta de administração fica fora da lista e dos totais.

Para remover uma pessoa, abra o cadastro, toque em **Remover pessoa** e confirme digitando o e-mail. A remoção é permanente. Apaga o cadastro, as mensagens privadas e os encontros ligados à pessoa, inclusive da lista da outra parte. Os conteúdos publicados separadamente ficam no catálogo e podem ser removidos pelo editor.

O **Resumo** conta cada pessoa uma vez, seja como discípulo ou discipulador. Toque em um indicador para abrir a lista correspondente.

- **Em discipulado** inclui quem tem um horário futuro aceito ou uma presença registrada nos últimos 30 dias.
- **Sem discipulado ativo** inclui os demais cadastrados. Convites pendentes, recusados ou vencidos sozinhos não indicam participação.
- **Com convite pendente** e **Presença a confirmar** são filtros complementares que podem se sobrepor aos anteriores.
- Depois do horário de um encontro aceito, abra **Pessoas → cadastro → Histórico de discipulado**. Em **O encontro aconteceu?**, escolha **Sim** ou **Não**. A informação vale para ambos. **A confirmar** desfaz a marcação.

### Mensagens

Em **Mensagens** ficam os pedidos de oração, contatos e testemunhos enviados pelos membros. Pedidos e contatos são privados para a administração. Testemunhos aparecem na Home e em Testemunhos depois de **Revisar para publicar → Publicar**. Ao enviar um testemunho, o membro é avisado de que seu nome poderá aparecer. A caixa permite arquivar e excluir mensagens.

### Atualização para todas as contas

Com o serviço Java, os aplicativos conectados à mesma instância aguardam uma mudança e recebem o novo conteúdo assim que o servidor salva a publicação. O cliente tenta se reconectar em caso de falha e confere os dados ao voltar ao primeiro plano. A velocidade depende da conexão. Não há notificação do sistema operacional com o aplicativo fechado. Atualizações no painel dispensam uma nova compilação.

A senha de teste `adm` vale para o HTML isolado e para o serviço no computador local sem senha configurada. No Wi-Fi, use a senha do terminal. Na internet, configure `AGAPE_SENHA_ADM` no serviço. A instalação pelo modelo do Render usa automaticamente `RENDER_EXTERNAL_URL`. Para um domínio próprio, configure `AGAPE_ORIGEM` com o endereço HTTPS exato, sem barra final. Use o mesmo endereço em todos os dispositivos. O login continua sendo `adm`. A senha deve ser exclusiva, com 12 a 128 caracteres. Sem essa variável a administração fica desativada na origem HTTPS. A rotação da senha no servidor encerra as sessões administrativas anteriores. Não coloque a senha no código, no HTML ou nos pacotes móveis. Restrinja o acesso ao painel a quem cuida dos cadastros, dos pedidos e dos discipulados.

O servidor valida o papel da conta em cada operação administrativa. Salve a pasta de dados em armazenamento privado persistente com backup. Para disponibilizar a sincronização, mantenha as conexões de `/conta/painel/esperar` abertas pelo proxy por pelo menos 20 segundos e permita requisições de até 3 MB na rota de publicação. Use apenas uma instância neste projeto.

### Atualizar a interface

O serviço compara o conteúdo da interface com a última versão enviada. O endereço `/versao` e o cabeçalho `X-Agape-Versao` informam a versão. O app aberto verifica a cada 30 segundos, ao voltar à tela e quando a conexão retorna. O aviso permite atualizar ou adiar por 30 minutos. Primeiro salve formulários em andamento. A atualização recarrega a página e sessões sem **Manter conectado** exigem um novo login. Ao reabrir o endereço pela rede, o servidor já entrega a página atual.

Na rede local, altere os arquivos em `core` e execute `Publicar-Interface.bat` ou `java -Dfile.encoding=UTF-8 tools/Previa.java`. O servidor detecta a nova página em poucos segundos e mantém a versão anterior se a geração for interrompida. Para trocar ícones, manifesto ou código do servidor, reinicie o serviço após recompilar. Em hospedagem com o modelo incluído, envie as mudanças ao repositório vinculado e aguarde a nova implantação. Conserve o mesmo endereço e o mesmo volume. Pode haver uma breve indisponibilidade durante a troca. A variável opcional `AGAPE_VERSAO` permite sinalizar uma nova versão em uma implantação sem mudanças de interface.

As ações individuais, como favoritar um evento, marcar avisos como lidos e escolher uma referência bíblica, pertencem à conta. O total de celebrações é compartilhado. Alterações incompatíveis na mesma publicação exigem reabrir o item. Testes na prévia e no servidor usam dados separados.

## Testar como membro

1. Abra o endereço compartilhado ou, para a prévia, `AgapeChurch.html` em um navegador atualizado com JavaScript, armazenamento local e Web Crypto habilitados. Se o visualizador do celular não executar o arquivo, abra a versão servida pelo Java no computador.
2. Toque em **Criar conta** e informe nome, e-mail e uma senha de teste com pelo menos oito caracteres. Use e-mails de teste diferentes para cada pessoa.
3. Selecione **Manter conectado** para reabrir a mesma conta por até 30 dias nesse navegador ou aparelho. Sem a seleção, recarregar a página ou iniciar outra sessão exige login.
4. Para trocar de usuário, acesse **Mais → Sair**. O botão Sair em Configurações também encerra a sessão. A saída limpa o formulário e as interações temporárias.

O arquivo HTML isolado e os projetos móveis com `SERVIDOR` vazio usam contas locais. Utilize dados fictícios para testar. O cadastro fica no armazenamento do navegador ou do aplicativo. Limpar o armazenamento pode apagar as contas. Não há sincronização nem migração automática dessas contas para o servidor. Um visualizador de arquivos com restrições pode impedir o cadastro ou a persistência da sessão.

## Ler a Bíblia

Abra **Mais → Bíblia** e escolha **NVT** (Nova Versão Transformadora) ou **NVI** (Nova Versão Internacional, revisão de 2023). Selecione o livro e toque no número do capítulo para ler. Também é possível escolher o capítulo na lista e tocar em **Ler**. As setas percorrem os capítulos, inclusive na mudança de livro. A troca de tradução mantém a referência. Na versão conectada a última seleção fica na conta para a próxima abertura da Bíblia, sem interromper a leitura em outro dispositivo. A prévia usa o armazenamento local quando disponível.

As duas traduções têm 66 livros e 1.189 capítulos cada. A leitura exige internet. O leitor do YouVersion abre na aba do navegador no Android e na janela do Safari no iPhone. Conforme o navegador e as preferências do Android, o link pode abrir em outro aplicativo. Na prévia HTML, use um navegador que permita abrir uma nova aba. Feche a leitura para voltar à seleção. Os controles de fonte e modo noturno do Ágape Church valem dentro da tela do aplicativo. O leitor externo usa os próprios controles.

A opção **Igreja** mantém os trechos anteriores e as publicações criadas em **Administração → Bíblia**. Esses conteúdos são independentes da [NVT](https://www.bible.com/pt/bible/1930/GEN.1.NVT) e da [NVI](https://www.bible.com/pt/bible/129/GEN.1.NVI). O aplicativo não distribui cópias das traduções.

### Leitura integrada opcional no servidor

O acesso por link já funciona sem chave. Para que o texto também apareça diretamente na tela do aplicativo, registre o aplicativo na [plataforma YouVersion](https://platform.youversion.com/) e verifique a disponibilidade de licença para a NVT (1930) e a NVI (129). Habilite as licenças aplicáveis à igreja e ao uso pretendido. Confira as [instruções da API](https://developers.youversion.com/api-usage) e as [regras de atribuição](https://developers.youversion.com/sdks/javascript/guides/copyright-and-attribution).

Com o acesso autorizado, defina `AGAPE_YOUVERSION_APP_KEY` no ambiente privado do servidor e reinicie o serviço Java. Mantenha a chave fora dos arquivos distribuídos. Abra a versão servida pelo serviço. O HTML isolado sempre usa os links. Na versão integrada, a seleção carrega o capítulo e o crédito da editora. Se a versão estiver indisponível ou sem atribuição, continua disponível o link de leitura. O servidor consulta apenas a versão e a referência e não grava o texto no disco.

## Marcar discipulado

1. Para testar na prévia, crie duas contas fictícias no mesmo navegador e no mesmo arquivo. Dê a uma delas o nome João Pedro Brito. Use **Mais → Sair** para alternar entre as contas.
2. Entre com a outra conta e abra **Mais → Discipulado**. Digite “Jo”, “Joa” ou “Joao”. A lista mostra até 25 nomes de outras pessoas cadastradas, sem diferenciar acentos ou maiúsculas. Qualquer pessoa cadastrada pode receber um convite.
3. Toque no nome, escolha um dia e um horário futuros, no horário de Brasília, e toque em **Marcar discipulado**. O pedido aparece como **Pendente** em **Meus discipulados**.
4. Entre como João Pedro Brito. Abra o convite pelo sino na Home ou por **Mais → Discipulado**. Se o aviso já tiver sido lido, ele continua disponível em **Lidas**. Só a pessoa convidada pode **Aceitar** ou **Recusar**, até a hora marcada. Marcar como lido não responde ao convite.
5. Volte à conta que enviou o pedido. Confira a resposta no sino e em **Meus discipulados**. Para testar a outra resposta, faça outro convite para um horário diferente.

O serviço avisa as sessões conectadas quando um convite ou uma resposta chega. O aplicativo também consulta os avisos ao abrir, ao voltar ao primeiro plano e a cada 12 segundos enquanto está visível. A notificação fica disponível na próxima abertura se o aplicativo estiver fechado. Esta versão não envia alertas pela tela de bloqueio do celular.

A prévia isolada simula o fluxo no armazenamento do navegador e não envia e-mails. Para testar entre aparelhos, use o mesmo serviço Java com contas cadastradas nele. Os dois participantes recebem seus avisos. A administração vê os nomes, horário, situação e presença no histórico de discipulado. Mantém os registros e a situação de leitura ao reiniciar. O serviço impede que qualquer um dos dois confirme dois discipulados para o mesmo horário.

## Associar os vídeos

Entre como administrador e abra **Publicar → Trilhas**. Toque em Tadel, Espresso ou EDD, cole a URL de um vídeo HTTPS compatível ou do YouTube com incorporação permitida e salve. Para cadastrar outro curso, use **Adicionar curso**. Sem link, aparece a mensagem de vídeo indisponível. A reprodução automática depende do aparelho e do provedor.

## Executar no computador

Use um JDK completo 17 ou 21. Execute os comandos na raiz da pasta extraída.

```sh
java -Dfile.encoding=UTF-8 tools/Previa.java
java -Dfile.encoding=UTF-8 servidor/Servidor.java
```

No computador, abra `http://127.0.0.1:8080/`. Use dois navegadores ou perfis diferentes para testar contas separadas. Encerre o servidor com Ctrl+C. Ele escuta apenas no endereço local do computador. Para mudar a porta, defina a variável de ambiente `AGAPE_PORTA`.

## Contas compartilhadas entre aparelhos

O serviço Java atende contas, discipulados, mensagens, publicações e administração. As informações de conta são nome, e-mail, sal aleatório e verificador PBKDF2-HMAC-SHA256. O serviço utiliza um identificador de sessão aleatório em cookie HttpOnly quando a pessoa seleciona Manter conectado. O servidor guarda o resumo desse identificador e sua validade. Sem essa opção, a interface mantém a identificação só em memória.

O servidor grava arquivos persistentes por conta, sessão e registro, com substituição atômica e bloqueio de instância. Não precisa instalar um banco SQL à parte. Para o uso proposto, mantenha um processo por pasta. Monitore o espaço ocupado e a memória, especialmente se publicar muitas fotos. Para uma cópia consistente, pause as gravações e faça um backup protegido de toda a pasta de dados. Teste a restauração fora da produção sem credenciais de e-mail.

O arquivo `render.yaml` monta o disco em `/dados` e direciona os registros para `/dados/agape`. O serviço não foi publicado nesta entrega. Para hospedar em outro servidor com proxy próprio, siga as etapas abaixo.

1. Execute uma instância do serviço com armazenamento persistente privado. A pasta padrão é `.agape-church` no diretório pessoal de quem executa o Java. É possível informar uma pasta dedicada em `AGAPE_DADOS`. Restrinja as permissões e não publique essa pasta.
2. Configure um proxy HTTPS no mesmo computador do serviço, com certificado válido. Encaminhe todas as rotas, inclusive `/versao`, `/sw.js`, os ícones, o manifesto e `/conta/`, para o serviço local sem cache, preservando o cabeçalho Origin. Não registre senhas, corpos das requisições ou cookies. Defina `AGAPE_SENHA_ADM` conforme a seção de administração e configure `AGAPE_ORIGEM` com a origem HTTPS externa, sem barras finais nem caminhos, antes de iniciar o serviço.
3. Para a versão web, abra o endereço HTTPS pelo navegador. Para os projetos nativos, defina `SERVIDOR` em `core/src/br/nascipradeus/app/Configuracao.java` com o mesmo endereço HTTPS e compile os dois projetos móveis. Nesse modo, os celulares carregam a interface do serviço. Não há troca silenciosa para uma conta local quando a conexão falha.

As demais áreas conservam o comportamento de demonstração da versão aprovada. O serviço não valida vínculo de membro, não verifica o e-mail e não sincroniza o restante do perfil. Antes de uso público, valide as permissões, os limites de acesso, a proteção dos dados e os backups com o responsável pela infraestrutura.

## E-mail das respostas

Quando a pessoa convidada aceita ou recusa, o servidor prepara uma mensagem para o e-mail cadastrado de quem enviou o pedido. A mensagem contém o nome de quem respondeu, a decisão, a data e o horário de Brasília. A notificação no aplicativo funciona independentemente do e-mail.

Para ativar o envio, configure estas variáveis de ambiente somente no serviço Java e reinicie o serviço.

| Variável | Valor |
| --- | --- |
| `AGAPE_RESEND_API_KEY` | Chave secreta de envio do Resend |
| `AGAPE_EMAIL_DE` | Endereço de remetente autorizado em um domínio verificado no Resend |

Mantenha a chave no gerenciador de segredos do servidor. Não a coloque no aplicativo, no HTML ou no repositório. Use pastas `AGAPE_DADOS` separadas para teste e produção. Ao ativar o envio, o servidor processa também as respostas pendentes nessa pasta.

O servidor grava a fila em `discipulados` dentro da pasta de dados. Sem configuração, o campo `email` permanece em `pendente`. Em caso de erro, o serviço repete o envio com intervalos progressivos e a mesma chave de idempotência. Após 18 tentativas sem sucesso, marca `falhou` e registra o identificador do pedido no log. O estado `enviado` indica que o provedor aceitou a mensagem. A entrega na caixa de entrada depende do provedor e do destinatário.

O pacote não inclui credenciais nem hospedagem. Para testar as duas respostas sem enviar mensagens reais, execute `java -Dfile.encoding=UTF-8 tests/Agendamento.java` na raiz extraída. O teste usa uma pasta temporária, contas fictícias e um receptor local que simula o serviço de e-mail.

## Conferência das telas

| Área | Como abrir |
| --- | --- |
| Home | Início, com Minha Agenda, Para sua edificação, Testemunhos e Fique por dentro |
| Palavras | Barra inferior. A lupa abre Pesquise aqui |
| Agenda | Barra inferior ou chamada dentro de Minha Agenda |
| Contribua | Barra inferior. O ícone de recibo abre Minhas Contribuições |
| Mais | Barra inferior. Mantém a ordem dos itens anteriores e inclui Discipulado |
| Meu perfil | Ver meu perfil em Mais ou identificação na Home |
| Notificações | Sino na Home. Abra Noite de Unção e Hoje tem Encontro na Ágape Church para conferir os dois modelos de aviso |
| Discipulado | Mais → Discipulado. Convites e respostas também aparecem no sino da Home |
| Trilhas | Mais, Trilhas e seleção de Tadel, Espresso ou EDD |
| Ao vivo, Bíblia, Leituras e Nossas páginas | Itens correspondentes no Menu mais |
| Pedido de oração, Testemunhos e Downloads | Itens correspondentes no Menu mais |
| Fale Conosco | Contato no Menu mais |

Nas fotos não aparece o menu de origem de algumas telas. Também há atalhos diretos para conferência. Após entrar na prévia local, acrescente um desses sufixos ao final do endereço.

| Sufixo da prévia | Tela |
| --- | --- |
| [#grupos](AgapeChurch.html#grupos) | Grupos |
| [#carteirinhas](AgapeChurch.html#carteirinhas) | Minhas carteirinhas. Membro abre a carteirinha |
| [#membro](AgapeChurch.html#membro) | Carteirinha em formato horizontal |
| [#pagamentos](AgapeChurch.html#pagamentos) | Dados de Pagamentos |
| [#notas](AgapeChurch.html#notas) | Notas |
| [#configuracoes](AgapeChurch.html#configuracoes) | Configurações |

Também é possível abrir a prévia em uma tela específica sem mudar a barra. Por exemplo, na pasta raiz, rode `java tools/Previa.java grupos`. Para restaurar a Home, rode `java tools/Previa.java`.

## Verificar o projeto

Use um JDK completo, de preferência 17 ou 21. Na pasta onde se encontra este arquivo, execute

```sh
java -Dfile.encoding=UTF-8 tools/Previa.java
```

O comando empacota os arquivos de mídia, compila o núcleo, testa a presença das telas e dos destinos e recria a prévia. Também verifica a sintaxe dos arquivos Java das duas plataformas. A compilação contra os SDKs deve ser feita em separado. Para testar o serviço, use os quatro comandos abaixo. Cada teste abre uma instância local em outra porta e usa dados temporários.
 
```sh
java -Dfile.encoding=UTF-8 tests/Contas.java
java -Dfile.encoding=UTF-8 tests/Agendamento.java
java -Dfile.encoding=UTF-8 tests/Administracao.java
java -Dfile.encoding=UTF-8 tests/Dispositivos.java
```
 
O teste de interação em `tests/interacoes.js` pode ser executado no console de desenvolvimento do navegador na Home logo depois de entrar. O teste modifica apenas o estado temporário da prévia.

Na prévia local, com uma conta de teste na Home, execute `tests/biblia.js` no mesmo console. O teste confere a montagem dos links das duas versões para os 2.378 capítulos, a troca de tradução, os limites entre livros e a separação das leituras da igreja. Ele não acessa o conteúdo remoto.

## Android

Abra a pasta `android` como projeto Gradle no Android Studio, mantendo a pasta `core` no mesmo nível. A configuração usa JDK 17, Gradle 8.9, Android Gradle Plugin 8.7.3 e Android SDK 35. Instale o SDK da plataforma 35 e configure o local do SDK no Android Studio ou em `ANDROID_HOME`. Use o Gradle local. O pacote não contém uma distribuição Gradle nem o Gradle Wrapper.

Para compilar no terminal, a partir da raiz extraída, com Gradle instalado

```sh
gradle -p android assembleDebug
```

Procure o APK de teste em `android/build/outputs/apk/debug/`. O aplicativo está configurado para Android 8 ou superior, com WebView atualizado. Para conferir uma tela isolada com o app instalado no emulador, use, por exemplo

```sh
adb shell am start -S -n br.nascipradeus.referencia/br.nascipradeus.android.PrincipalActivity --es tela grupos
```

## iPhone

A pasta `ios` é um projeto Gradle separado, com RoboVM 2.3.26, uma cena UIKit e uma WKWebView. Para testar, use macOS, Xcode com um simulador de iPhone instalado, JDK 17 e Gradle. A partir da raiz, execute

```sh
gradle -p ios tasks --all
gradle -p ios launchIPhoneSimulator
```

O argumento de inicialização `--tela=grupos` permite conferir uma tela isolada. Para uso em um aparelho físico, configure localmente o identificador de pacote, o certificado e o perfil de provisionamento da organização. Após a configuração, a tarefa para empacotamento é `gradle -p ios createIPA`. O identificador de desenvolvimento é `br.nascipradeus.referencia`. Não foram incluídos certificados ou credenciais. Os identificadores internos foram preservados para manter a continuidade do projeto. Os ícones de teste em 120 e 180 pixels usam a logo recebida. Para publicação nas lojas, ainda é preciso configurar os recursos de distribuição.

## Limites e verificações

- O pacote mantém o material demonstrativo da versão aprovada, incluindo os eventos, as datas, endereços dos avisos, trechos de leitura, depoimentos e percentuais do perfil. O cadastro fotografado e as fotos pessoais não fazem parte da entrega. A saudação, o nome e o e-mail passam a refletir a conta em uso.
- O painel gerencia os conteúdos e cadastros. Inscrições, assinaturas e pagamentos dependem dos sites de destino. A edição dos demais campos do perfil e a adesão a grupos não fazem parte da gestão de publicações.
- O núcleo Java foi compilado para gerar o HTML. A verificação local abrangeu as 29 telas registradas, 96 testes de interação em cada um dos quatro tamanhos de tela e, no servidor Java, 29 verificações de contas, 56 de agendamento, avisos e e-mail simulado e 76 de administração e sincronização. O teste Dispositivos simula 12 sessões concorrentes e verifica conflitos, privacidade, troca de versão e persistência após reinício. Esse cenário não estabelece um limite de usuários. A reprodução de mídia direta foi verificada com um vídeo temporário em um servidor HTTPS de teste. Nenhum vídeo foi incluído. A reprodução dos cursos reais e a incorporação no YouTube ainda dependem dos links.
- A sintaxe Java das plataformas e os arquivos XML foram verificados. Não houve compilação nem teste em aparelho Android ou iPhone neste ambiente. Não há APK, IPA ou assinatura de distribuição no ZIP.
