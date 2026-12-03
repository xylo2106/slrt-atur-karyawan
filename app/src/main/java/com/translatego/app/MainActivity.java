package com.translatego.app;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.core.content.FileProvider;
import androidx.webkit.WebViewAssetLoader;

import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_FILE = 1001;
    private static final int REQ_CAMERA = 1002;
    private static final int REQ_MIC = 2001;

    private WebView web;
    private ValueCallback<Uri[]> fileCb;
    private Uri cameraUri;

    private SpeechRecognizer recognizer;
    private int pendingListenId;
    private String pendingListenLang;

    private TextToSpeech tts;
    private boolean ttsReady;
    private String pendingSpeakText, pendingSpeakLang;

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
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try {
                    if (params.isCaptureEnabled()) {
                        File dir = new File(getCacheDir(), "cam");
                        if (!dir.exists()) dir.mkdirs();
                        File f = new File(dir, "foto_" + System.currentTimeMillis() + ".jpg");
                        cameraUri = FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".files", f);
                        Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                        i.putExtra(MediaStore.EXTRA_OUTPUT, cameraUri);
                        i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        i.setClipData(ClipData.newRawUri("foto", cameraUri));
                        startActivityForResult(i, REQ_CAMERA);
                    } else {
                        startActivityForResult(params.createIntent(), REQ_FILE);
                    }
                } catch (Exception e) {
                    fileCb = null;
                    cb.onReceiveValue(null);
                    return false;
                }
                return true;
            }
        });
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
    protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (req != REQ_FILE && req != REQ_CAMERA) return;
        if (fileCb == null) return;
        Uri[] out = null;
        if (result == RESULT_OK) {
            if (req == REQ_CAMERA && cameraUri != null) {
                out = new Uri[]{cameraUri};
            } else {
                out = WebChromeClient.FileChooserParams.parseResult(result, data);
            }
        }
        fileCb.onReceiveValue(out);
        fileCb = null;
        cameraUri = null;
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req != REQ_MIC) return;
        boolean ok = results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED;
        if (ok) startListen(pendingListenId, pendingListenLang);
        else js("window.__tgSpeech(" + pendingListenId + ",'error','permission')");
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onDestroy() {
        destroyRecognizer();
        if (tts != null) { tts.stop(); tts.shutdown(); tts = null; }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    private void js(final String code) {
        runOnUiThread(() -> web.evaluateJavascript(code, null));
    }

    /* ---------- suara ---------- */
    private void destroyRecognizer() {
        if (recognizer != null) {
            try { recognizer.cancel(); recognizer.destroy(); } catch (Exception ignored) { }
            recognizer = null;
        }
    }

    private void startListen(final int id, final String lang) {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            js("window.__tgSpeech(" + id + ",'error','unsupported')");
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingListenId = id;
            pendingListenLang = lang;
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        destroyRecognizer();
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            private String text(Bundle b) {
                ArrayList<String> l = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                return (l == null || l.isEmpty()) ? "" : l.get(0);
            }
            @Override public void onPartialResults(Bundle b) {
                String t = text(b);
                if (!t.isEmpty()) js("window.__tgSpeech(" + id + ",'partial'," + JSONObject.quote(t) + ")");
            }
            @Override public void onResults(Bundle b) {
                js("window.__tgSpeech(" + id + ",'final'," + JSONObject.quote(text(b)) + ")");
            }
            @Override public void onError(int code) {
                String why;
                if (code == SpeechRecognizer.ERROR_NO_MATCH || code == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) why = "nomatch";
                else if (code == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) why = "permission";
                else if (code == SpeechRecognizer.ERROR_NETWORK || code == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) why = "network";
                else why = "error";
                js("window.__tgSpeech(" + id + ",'error','" + why + "')");
            }
            @Override public void onReadyForSpeech(Bundle b) { }
            @Override public void onBeginningOfSpeech() { }
            @Override public void onRmsChanged(float v) { }
            @Override public void onBufferReceived(byte[] bytes) { }
            @Override public void onEndOfSpeech() { }
            @Override public void onEvent(int i, Bundle b) { }
        });
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        recognizer.startListening(i);
    }

    private void doSpeak(String text, String bcp) {
        int r = tts.setLanguage(Locale.forLanguageTag(bcp));
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            js("window.__tgTts('unavailable')");
            return;
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tg");
    }

    /** Jembatan JavaScript. Dipanggil dari thread latar WebView, jadi kerja UI lewat runOnUiThread. */
    private class Bridge {
        @JavascriptInterface
        public void listen(final int id, final String lang) {
            runOnUiThread(() -> startListen(id, lang));
        }

        @JavascriptInterface
        public void stopListen() {
            runOnUiThread(() -> { if (recognizer != null) recognizer.stopListening(); });
        }

        @JavascriptInterface
        public void speak(final String text, final String bcp) {
            runOnUiThread(() -> {
                if (tts == null) {
                    pendingSpeakText = text;
                    pendingSpeakLang = bcp;
                    tts = new TextToSpeech(MainActivity.this, status -> {
                        ttsReady = status == TextToSpeech.SUCCESS;
                        if (ttsReady && pendingSpeakText != null) doSpeak(pendingSpeakText, pendingSpeakLang);
                        else if (!ttsReady) js("window.__tgTts('unavailable')");
                        pendingSpeakText = null;
                    });
                } else if (ttsReady) {
                    doSpeak(text, bcp);
                }
            });
        }

        @JavascriptInterface
        public void deepl(final int id, final String key, final String text, final String src, final String tgt) {
            new Thread(() -> {
                int status = 0;
                String body;
                try {
                    String host = key.endsWith(":fx") ? "api-free.deepl.com" : "api.deepl.com";
                    HttpURLConnection c = (HttpURLConnection) new URL("https://" + host + "/v2/translate").openConnection();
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
                    body = read(status >= 400 ? c.getErrorStream() : c.getInputStream(), 1 << 20);
                } catch (Exception e) {
                    status = 0;
                    body = String.valueOf(e.getMessage());
                }
                js("window.__tgDeepl(" + id + "," + status + "," + JSONObject.quote(body) + ")");
            }).start();
        }

        @JavascriptInterface
        public void fetchPage(final int id, final String url) {
            new Thread(() -> {
                int status = 0;
                String body;
                try {
                    if (!url.startsWith("http://") && !url.startsWith("https://")) throw new Exception("Alamat harus diawali http atau https");
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setInstanceFollowRedirects(true);
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(20000);
                    c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) TranslateGo");
                    c.setRequestProperty("Accept", "text/html,*/*;q=0.8");
                    status = c.getResponseCode();
                    body = read(status >= 400 ? c.getErrorStream() : c.getInputStream(), 2 << 20);
                } catch (Exception e) {
                    status = 0;
                    body = String.valueOf(e.getMessage());
                }
                js("window.__tgPage(" + id + "," + status + "," + JSONObject.quote(body) + ")");
            }).start();
        }

        @JavascriptInterface
        public void offline(final int id, final String text, final String src, final String tgt) {
            final String s = TranslateLanguage.fromLanguageTag(src);
            final String t = TranslateLanguage.fromLanguageTag(tgt);
            if (s == null || t == null) {
                js("window.__tgOffline(" + id + ",false," + JSONObject.quote("Bahasa ini belum didukung mode offline") + ")");
                return;
            }
            final Translator tr = Translation.getClient(new TranslatorOptions.Builder()
                    .setSourceLanguage(s).setTargetLanguage(t).build());
            tr.downloadModelIfNeeded(new DownloadConditions.Builder().build())
                    .addOnSuccessListener(v -> tr.translate(text)
                            .addOnSuccessListener(r -> {
                                js("window.__tgOffline(" + id + ",true," + JSONObject.quote(r) + ")");
                                tr.close();
                            })
                            .addOnFailureListener(e -> {
                                js("window.__tgOffline(" + id + ",false," + JSONObject.quote(String.valueOf(e.getMessage())) + ")");
                                tr.close();
                            }))
                    .addOnFailureListener(e -> {
                        js("window.__tgOffline(" + id + ",false," + JSONObject.quote("Model belum bisa diunduh. Sambungkan internet sekali. " + e.getMessage()) + ")");
                        tr.close();
                    });
        }
    }

    private static String read(InputStream is, int max) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        if (is != null) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0 && bo.size() < max) bo.write(buf, 0, n);
            is.close();
        }
        return bo.toString("UTF-8");
    }
}
