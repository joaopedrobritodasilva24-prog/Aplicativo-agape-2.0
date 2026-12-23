package br.nascipradeus.ios;

import br.nascipradeus.app.Aplicativo;
import br.nascipradeus.app.Configuracao;
import org.robovm.apple.foundation.NSURL;
import org.robovm.apple.foundation.NSURLRequest;
import org.robovm.apple.safariservices.SFSafariViewController;
import org.robovm.apple.safariservices.SFSafariViewControllerConfiguration;
import org.robovm.apple.uikit.*;
import org.robovm.apple.webkit.WKWebView;
import org.robovm.apple.webkit.WKWebViewConfiguration;
import org.robovm.apple.webkit.WKUIDelegateAdapter;
import org.robovm.apple.webkit.WKNavigationAction;
import org.robovm.apple.webkit.WKWindowFeatures;
import org.robovm.objc.annotation.CustomClass;

/** Cena UIKit em Java. O documento, as fontes e as imagens residem no aplicativo. */
@CustomClass("AgapeCena")
public class Cena extends UIWindowSceneDelegateAdapter {
    private UIWindow janela;
    private WKWebView navegador;
    private WKUIDelegateAdapter links;

    @Override
    public void willConnect(UIScene cena, UISceneSession sessao, UISceneConnectionOptions opcoes) {
        if (!(cena instanceof UIWindowScene)) return;
        janela=new UIWindow(UIScreen.getMainScreen().getBounds());
        janela.setWindowScene((UIWindowScene)cena);
        UIViewController raiz=new UIViewController();
        WKWebViewConfiguration web=new WKWebViewConfiguration();
        web.setAllowsInlineMediaPlayback(true);
        navegador=new WKWebView(janela.getBounds(),web);
        links=new WKUIDelegateAdapter() {
            @Override public WKWebView createWebView(WKWebView webView, WKWebViewConfiguration cfg,
                WKNavigationAction acao, WKWindowFeatures recursos) {
                NSURL url=acao.getRequest().getURL();
                if(url!=null&&"https".equalsIgnoreCase(url.getScheme())) {
                    if("www.bible.com".equalsIgnoreCase(url.getHost()) && url.getPath()!=null &&
                            url.getPath().startsWith("/pt/bible/")) {
                        raiz.presentViewController(new SFSafariViewController(url,
                            new SFSafariViewControllerConfiguration()),true,null);
                        return null;
                    }
                    UIApplication.getSharedApplication().openURL(url,new UIApplicationOpenURLOptions(),null);
                }
                return null;
            }
        };
        navegador.setUIDelegate(links);
        navegador.getScrollView().setBounces(false);
        raiz.setView(navegador);
        janela.setRootViewController(raiz);
        janela.makeKeyAndVisible();
        String endereco=Configuracao.endereco();
        if(endereco.isEmpty()) {
            navegador.loadHTMLString(Aplicativo.gerar(Inicio.primeiraTela),new NSURL("https://agapechurch.invalid/"));
        } else {
            navegador.loadRequest(new NSURLRequest(new NSURL(endereco)));
        }
    }

    public UIWindow getWindow() { return janela; }
    public void setWindow(UIWindow valor) { janela=valor; }
}
