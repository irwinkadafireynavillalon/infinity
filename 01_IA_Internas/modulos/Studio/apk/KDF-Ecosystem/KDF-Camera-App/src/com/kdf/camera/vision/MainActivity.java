package com.kdf.camera.vision;

import android.app.Activity;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.net.Uri;
import android.view.KeyEvent;
import android.graphics.Color;

public class MainActivity extends Activity {
    private WebView webView;
    private static final int PERMISSION_REQ_CODE = 301;
    private static final String FALLBACK_HTML = 
        "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width,initial-scale=1.0'>" +
        "<style>body{background:#05070a;color:#00f0ff;font-family:sans-serif;text-align:center;padding:20px;margin:0}" +
        "h2{color:#00f0ff;margin-top:20px}p{color:#8892b0;font-size:14px}" +
        "video{width:100%;max-width:400px;border-radius:12px;border:2px solid #00f0ff;margin:15px 0}" +
        "button{background:linear-gradient(135deg,#00f0ff,#7928ca);color:#fff;border:none;padding:12px 24px;border-radius:8px;font-weight:bold;margin:8px}</style></head>" +
        "<body><h2>⚡ KDF Cámara IA · Standby</h2><p>Sensor de Hardware Local Listo</p>" +
        "<video id='v' autoplay playsinline muted></video><br>" +
        "<button onclick='initCam()'>📷 Iniciar Visor Directo</button>" +
        "<button onclick='location.reload()'>🔄 Conectar con Core LuX</button>" +
        "<script>async function initCam(){try{const s=await navigator.mediaDevices.getUserMedia({video:{facingMode:'environment'}});document.getElementById('v').srcObject=s;}catch(e){alert('Permiso cámara: '+e);}}</script></body></html>";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Pedir permisos en tiempo de ejecución si no están concedidos
        String[] perms = new String[]{
            "android.permission.CAMERA",
            "android.permission.RECORD_AUDIO",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE"
        };
        boolean needReq = false;
        for (String p : perms) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
                needReq = true;
                break;
            }
        }
        if (needReq) {
            requestPermissions(perms, PERMISSION_REQ_CODE);
        }

        webView = (WebView) findViewById(R.id.webview);
        webView.setBackgroundColor(Color.parseColor("#020305"));

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                view.loadUrl(url);
                return true;
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                // Fallback offline autónomo si el servidor local está arrancando
                view.loadDataWithBaseURL("http://127.0.0.1:5000", FALLBACK_HTML, "text/html", "UTF-8", null);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                // Conceder automáticamente recursos de hardware solicitados por WebRTC
                request.grant(request.getResources());
            }
        });

        // Cargar vista dedicada de cámara KDF
        webView.loadUrl("http://127.0.0.1:5000/camera");
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
            webView.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
