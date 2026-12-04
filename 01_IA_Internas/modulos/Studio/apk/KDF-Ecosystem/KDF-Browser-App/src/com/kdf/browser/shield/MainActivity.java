package com.kdf.browser.shield;

import android.app.Activity;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.PermissionRequest;
import android.webkit.GeolocationPermissions;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.graphics.Color;

public class MainActivity extends Activity {
    private WebView webView;
    private static final int PERMISSION_REQ_CODE = 201;
    private static final String DEFAULT_URL = "http://127.0.0.1:5000/browser";
    private static final String CAMERA_URL = "http://127.0.0.1:5000/camera";
    private static final String SECURITY_URL = "http://127.0.0.1:5000/security";

    private static final String OFFLINE_FALLBACK = 
        "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width,initial-scale=1.0'>" +
        "<style>body{background:#06080e;color:#e2e8f0;font-family:sans-serif;text-align:center;padding:25px;margin:0}" +
        "h2{color:#00f0ff}p{color:#94a3b8;font-size:14px}" +
        ".btn{display:inline-block;margin:10px 5px;padding:12px 20px;border-radius:8px;background:#00f0ff;color:#000;font-weight:bold;text-decoration:none}</style></head>" +
        "<body><h2>🛡️ KDF Navegador Blindado</h2><p>Servidor local en inicialización o modo offline autónomo.</p>" +
        "<a class='btn' href='http://127.0.0.1:5000/browser'>🔄 Reintentar</a>" +
        "<a class='btn' style='background:#7928ca;color:#fff' href='http://127.0.0.1:5000/camera'>📷 Abrir Cámara</a>" +
        "<a class='btn' style='background:#00ff88;color:#000' href='http://127.0.0.1:5000/security'>🛡️ Ver Seguridad</a>" +
        "</body></html>";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Solicitar permisos en tiempo de ejecución para Android 10/11/12/13/14
        String[] perms = new String[]{
            "android.permission.CAMERA",
            "android.permission.RECORD_AUDIO",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.ACCESS_FINE_LOCATION"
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
        webView.setBackgroundColor(Color.parseColor("#050608"));

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setSupportMultipleWindows(true);
        settings.setGeolocationEnabled(true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                view.loadUrl(url);
                return true;
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                view.loadDataWithBaseURL("http://127.0.0.1:5000", OFFLINE_FALLBACK, "text/html", "UTF-8", null);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                // Conceder automáticamente recursos WebRTC para cámara y micrófono
                request.grant(request.getResources());
            }

            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                callback.invoke(origin, true, false);
            }
        });

        // Configuración de botones de navegación
        Button btnBack = (Button) findViewById(R.id.btn_back);
        Button btnHome = (Button) findViewById(R.id.btn_home);
        Button btnCam = (Button) findViewById(R.id.btn_cam);
        Button btnSec = (Button) findViewById(R.id.btn_sec);
        Button btnReload = (Button) findViewById(R.id.btn_reload);

        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (webView.canGoBack()) webView.goBack();
            }
        });

        btnHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                webView.loadUrl(DEFAULT_URL);
            }
        });

        btnCam.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                webView.loadUrl(CAMERA_URL);
            }
        });

        btnSec.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                webView.loadUrl(SECURITY_URL);
            }
        });

        btnReload.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                webView.reload();
            }
        });

        // Cargar inicio
        webView.loadUrl(DEFAULT_URL);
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
