package br.nascipradeus.android;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.webkit.WebChromeClient;
import android.webkit.ValueCallback;
import android.graphics.Color;
import android.graphics.Insets;
import android.os.Build;
import android.net.Uri;
import br.nascipradeus.app.Configuracao;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.window.OnBackInvokedDispatcher;
import androidx.browser.customtabs.CustomTabsClient;
import androidx.browser.customtabs.CustomTabsIntent;
import br.nascipradeus.app.Aplicativo;

/** O acesso compartilhado só é usado quando há uma origem configurada. */
public final class PrincipalActivity extends Activity {
    private WebView navegador;
    private static final int SELECIONAR_FOTO=62;
    private ValueCallback<Uri[]> escolha;

    @Override
    @SuppressLint("SetJavaScriptEnabled")
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.rgb(238,238,240));

        FrameLayout area=new FrameLayout(this);
        area.setBackgroundColor(Color.WHITE);
        if(Build.VERSION.SDK_INT>=35) {
            area.setOnApplyWindowInsetsListener((v, recuos) -> {
                Insets margens=recuos.getInsets(WindowInsets.Type.systemBars()
                   | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(margens.left,margens.top,margens.right,margens.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        navegador=new WebView(this);
        navegador.setVerticalScrollBarEnabled(false);
        navegador.setHorizontalScrollBarEnabled(false);
        navegador.setOverScrollMode(View.OVER_SCROLL_NEVER);
        navegador.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        WebSettings configs=navegador.getSettings();
        configs.setJavaScriptEnabled(true);
        configs.setDomStorageEnabled(true);
        configs.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        configs.setBlockNetworkLoads(false);
        configs.setAllowContentAccess(false);
        configs.setAllowFileAccess(false);
        configs.setSupportMultipleWindows(false);
        configs.setCacheMode(WebSettings.LOAD_NO_CACHE);
        navegador.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView web,ValueCallback<Uri[]> resultado,FileChooserParams params) {
                if(escolha!=null) escolha.onReceiveValue(null);
                escolha=resultado;
                Intent seletor=new Intent(Intent.ACTION_OPEN_DOCUMENT);
                seletor.addCategory(Intent.CATEGORY_OPENABLE);
                seletor.setType("image/*");
                seletor.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/jpeg","image/png","image/webp"});
                try {startActivityForResult(seletor,SELECIONAR_FOTO);}
                catch(ActivityNotFoundException e) {escolha=null;resultado.onReceiveValue(null);}
                return true;
            }
        });
        navegador.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri destino=request.getUrl();
                if(request.isForMainFrame()) {
                    if(!Configuracao.endereco().isEmpty() && "GET".equals(request.getMethod())
                            && destino.toString().equals(Configuracao.endereco().replaceAll("/+$","")+"/")) return false;
                    if(request.hasGesture() && "https".equals(destino.getScheme()) && destino.getHost()!=null) {
                        if("www.bible.com".equals(destino.getHost()) && destino.getPath()!=null &&
                                destino.getPath().startsWith("/pt/bible/")) {
                            CustomTabsIntent aba=new CustomTabsIntent.Builder().setShowTitle(true).build();
                            String provedor=CustomTabsClient.getPackageName(PrincipalActivity.this,null);
                            if(provedor!=null) aba.intent.setPackage(provedor);
                            try {aba.launchUrl(PrincipalActivity.this,destino);return true;}
                            catch(ActivityNotFoundException ignored) { /* Usar o navegador padrão. */ }
                        }
                        try {startActivity(new Intent(Intent.ACTION_VIEW,destino).addCategory(Intent.CATEGORY_BROWSABLE));}
                        catch(ActivityNotFoundException ignored) {}
                    }
                    return true;
                }
                return !("https".equals(destino.getScheme()) &&
                    "www.youtube-nocookie.com".equals(destino.getHost()));
            }
        });
        area.addView(navegador, new FrameLayout.LayoutParams(-1,-1));
        setContentView(area);
        String endereco=Configuracao.endereco();
        if(endereco.isEmpty()) {
            String inicio=getIntent().getStringExtra("tela");
            String pagina=Aplicativo.gerar(inicio==null ? Aplicativo.INICIAL : inicio);
            navegador.loadDataWithBaseURL("https://agapechurch.invalid/",pagina,"text/html","UTF-8",null);
        } else {
            navegador.loadUrl(endereco);
        }
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::voltar);
        }
    }

    @Override protected void onActivityResult(int codigo,int resultado,Intent dados) {
        super.onActivityResult(codigo,resultado,dados);
        if(codigo!=SELECIONAR_FOTO||escolha==null) return;
        Uri uri=resultado==RESULT_OK&&dados!=null?dados.getData():null;
        ValueCallback<Uri[]> chamada=escolha;escolha=null;
        chamada.onReceiveValue(uri!=null&&"content".equals(uri.getScheme())?new Uri[]{uri}:null);
    }

    private void voltar() {
        navegador.evaluateJavascript("typeof window.voltar==='function' && window.voltar()", consumido -> {
            if(!"true".equals(consumido) && !isFinishing()) finish();
        });
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() { voltar(); }

    @Override protected void onPause() {
        navegador.onPause();
        android.webkit.CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        navegador.onResume();
    }

    @Override protected void onDestroy() {
        if(escolha!=null) {escolha.onReceiveValue(null);escolha=null;}
        if(navegador!=null) {
            if(navegador.getParent() instanceof FrameLayout) {
                ((FrameLayout)navegador.getParent()).removeView(navegador);
            }
            navegador.destroy();
            navegador=null;
        }
        super.onDestroy();
    }
}
