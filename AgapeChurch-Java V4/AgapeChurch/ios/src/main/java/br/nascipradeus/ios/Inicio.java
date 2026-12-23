package br.nascipradeus.ios;

import br.nascipradeus.app.Aplicativo;
import org.robovm.apple.foundation.NSAutoreleasePool;
import org.robovm.apple.uikit.UIApplication;
import org.robovm.apple.uikit.UIApplicationDelegateAdapter;
import org.robovm.apple.uikit.UIApplicationLaunchOptions;
import org.robovm.objc.ObjCClass;

public class Inicio extends UIApplicationDelegateAdapter {
    static String primeiraTela=Aplicativo.INICIAL;

    @Override
    public boolean didFinishLaunching(UIApplication app, UIApplicationLaunchOptions options) {
        ObjCClass.getByType(Cena.class);
        return true;
    }

    public static void main(String[] args) {
        for(String arg:args) {
            if(arg.startsWith("--tela=")) primeiraTela=arg.substring(7);
        }
        try (NSAutoreleasePool pool=new NSAutoreleasePool()) {
            UIApplication.main(args,null,Inicio.class);
        }
    }
}
