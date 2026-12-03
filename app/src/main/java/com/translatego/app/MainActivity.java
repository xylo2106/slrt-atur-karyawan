package com.translatego.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.webkit.WebViewAssetLoader;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {
    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        web.addJavascriptInterface(new Bridge(), "TGNative");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("appassets.androidplatform.net".equals(u.getHost())) return false;
                startActivity(new Intent(Intent.ACTION_VIEW, u));
                return true;
            }
        });
        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    /** DeepL menolak panggilan dari browser (CORS), jadi dikirim dari sisi Android. */
    private class Bridge {
        @JavascriptInterface
        public void deepl(final int id, final String key, final String text,
                          final String src, final String tgt) {
            new Thread(() -> {
                int status = 0;
                String body;
                try {
                    String host = key.endsWith(":fx") ? "api-free.deepl.com" : "api.deepl.com";
                    HttpURLConnection c = (HttpURLConnection)
                            new URL("https://" + host + "/v2/translate").openConnection();
                    c.setRequestMethod("POST");
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(30000);
                    c.setDoOutput(true);
                    c.setRequestProperty("Authorization", "DeepL-Auth-Key " + key);
                    c.setRequestProperty("Content-Type", "application/json");
                    JSONObject o = new JSONObject();
                    o.put("text", new JSONArray().put(text));
                    o.put("source_lang", src);
                    o.put("target_lang", tgt);
                    try (OutputStream os = c.getOutputStream()) {
                        os.write(o.toString().getBytes("UTF-8"));
                    }
                    status = c.getResponseCode();
                    InputStream is = status >= 400 ? c.getErrorStream() : c.getInputStream();
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    if (is != null) {
                        byte[] buf = new byte[4096];
                        int n;
                        while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
                    }
                    body = bo.toString("UTF-8");
                } catch (Exception e) {
                    status = 0;
                    body = String.valueOf(e.getMessage());
                }
                final int st = status;
                final String bd = body;
                runOnUiThread(() -> web.evaluateJavascript(
                        "window.__tgDeepl(" + id + "," + st + "," + JSONObject.quote(bd) + ")", null));
            }).start();
        }
    }
}
