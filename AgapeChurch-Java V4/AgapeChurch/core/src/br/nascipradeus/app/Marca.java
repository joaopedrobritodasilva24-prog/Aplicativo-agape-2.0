package br.nascipradeus.app;

/** Mantém os recortes da versão aprovada e troca apenas as inscrições de marca na interface. */
final class Marca {
    private static String selo(double x,double y,double largura) {
        return "<i class='selo im-logo' style='left:"+x+"%;top:"+y+"%;width:"+largura+"%'></i>";
    }
    private static String sobrepor(String medidas,String desenho) {
        return "<svg class='legenda-marca' viewBox='0 0 "+medidas+"' preserveAspectRatio='none' aria-hidden='true'>"
            +desenho+"</svg>";
    }
    private static String etiqueta(int x,int y,int w,int h,String cor,int tam,String texto) {
        return "<rect x='"+x+"' y='"+y+"' width='"+w+"' height='"+h+"' rx='2' fill='"+cor+"'/>"
            +"<text x='"+(x+w/2)+"' y='"+(y+h/2+tam/3)+"' font-size='"+tam+"' text-anchor='middle'>"+texto+"</text>";
    }
    static String sobre(String id) {
        switch(id) {
            case "parking":
                return sobrepor("320 240",etiqueta(93,13,113,25,"#1c1f23",12,"ÁGAPE CHURCH")
                    +"<rect x='27' y='65' width='245' height='64' fill='#1d2023'/>"
                    +"<text x='32' y='124' font-size='66' textLength='231' lengthAdjust='spacingAndGlyphs'>ÁGAPE</text>");
            case "tv":
                return sobrepor("664 374",etiqueta(10,13,245,41,"#202125",27,"Ágape Church TV")
                    +etiqueta(150,220,368,32,"#272431",23,"À FAMÍLIA ÁGAPE CHURCH"))+selo(50,87,8);
            case "quilo":
                return sobrepor("294 165",etiqueta(111,128,70,36,"#11151b",0,""))+selo(50,88.5,11.5);
            case "dizimos": return selo(49.6,86.5,8.7);
            case "renovando": return sobrepor("320 180",etiqueta(11,12,43,10,"#192539",5,"ÁGAPE CHURCH"));
            case "geracao": case "casa": case "consolai": case "uncao":
                return sobrepor("320 180",etiqueta(262,4,50,11,"#191c23",5,"ÁGAPE CHURCH"))+selo(50,5.6,5);
            case "chamadauncao":
                return sobrepor("320 160",etiqueta(265,0,48,8,"#c52521",5,"ÁGAPE CHURCH"))+selo(50,2.9,3.5);
            case "ndn": case "ndnquarenta": return selo(89.5,14,8.5);
            case "conexao": return selo(94,89,5.3);
            default: return "";
        }
    }
}
