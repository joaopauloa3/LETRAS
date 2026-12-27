package br.com.l1nea.letras;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.webkit.WebViewAssetLoader;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Mostra o app que vai dentro do APK (assets/www). Nao acessa a internet. */
public class MainActivity extends Activity {
    // O repertorio fica preso a este endereco: mudar aqui faz as musicas salvas sumirem.
    private static final String HOST = "letras.l1nea.com.br";
    private static final int IMPORTAR = 1, EXPORTAR = 2;

    private WebView web;
    private ValueCallback<Uri[]> escolha;
    private String backup;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (saved != null) backup = saved.getString("backup");
        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.fundo));
        setContentView(web);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setTextZoom(100);

        WebViewAssetLoader.AssetsPathHandler assets = new WebViewAssetLoader.AssetsPathHandler(this);
        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .setDomain(HOST)
                .addPathHandler("/", path -> assets.handle("www/" + path))
                .build();

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return !HOST.equals(r.getUrl().getHost());
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (escolha != null) escolha.onReceiveValue(null);
                escolha = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                if (!abrir(i, IMPORTAR)) {
                    escolha = null;
                    return false;
                }
                return true;
            }
        });
        web.addJavascriptInterface(new Ponte(), "LetrasAndroid");
        web.loadUrl("https://" + HOST + "/index.html");
    }

    private boolean abrir(Intent i, int codigo) {
        try {
            startActivityForResult(i, codigo);
            return true;
        } catch (ActivityNotFoundException e) {
            aviso("Este aparelho não tem um app de arquivos.");
            return false;
        }
    }

    private void aviso(String t) {
        Toast.makeText(this, t, Toast.LENGTH_LONG).show();
    }

    private class Ponte {
        @JavascriptInterface
        public void salvarBackup(String json) {
            runOnUiThread(() -> {
                backup = json;
                abrir(new Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/json")
                        .putExtra(Intent.EXTRA_TITLE, "repertorio.json"), EXPORTAR);
            });
        }

        @JavascriptInterface
        public void telaLigada(boolean ligada) {
            runOnUiThread(() -> {
                if (ligada) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            });
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        Uri uri = res == RESULT_OK && data != null ? data.getData() : null;
        if (req == IMPORTAR && escolha != null) {
            escolha.onReceiveValue(uri == null ? null : new Uri[]{uri});
            escolha = null;
        } else if (req == EXPORTAR) {
            if (uri != null && backup != null) {
                try (OutputStream o = getContentResolver().openOutputStream(uri, "wt")) {
                    o.write(backup.getBytes(StandardCharsets.UTF_8));
                    aviso("Backup salvo.");
                } catch (Exception e) {
                    aviso("Não consegui salvar o backup.");
                }
            }
            backup = null;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        // Limite do Android para este pacote; backup maior que isso so se perde se o sistema matar o app.
        if (backup != null && backup.length() < 200000) out.putString("backup", backup);
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("!!(window.letrasVoltar && window.letrasVoltar())", r -> {
            if (!"true".equals(r)) moveTaskToBack(true);
        });
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }
}
