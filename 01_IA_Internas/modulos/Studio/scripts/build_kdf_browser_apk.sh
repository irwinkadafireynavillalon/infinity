#!/usr/bin/env bash
# ==============================================================================
# KDF BROWSER · GENERADOR Y COMPILADOR NATIVO DE APK EN TERMUX
# Navegador Seguro con Escudo, WebRTC, Visión y Cero Telemetría
# ==============================================================================
set -e

BUILD_DIR="$HOME/KDF-Ecosystem/KDF-Browser-App"
ANDROID_JAR="/data/data/com.termux/files/usr/share/java/android.jar"
FRAMEWORK_RES="/system/framework/framework-res.apk"
KEYSTORE="$BUILD_DIR/kdf_debug.keystore"
OUTPUT_APK="$HOME/KDF-LuX/downloads/KDF-Browser.apk"

echo "=== [1/6] Preparando estructura de proyecto KDF-Browser ==="
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/src/com/kdf/browser/shield"
mkdir -p "$BUILD_DIR/res/layout"
mkdir -p "$BUILD_DIR/res/values"
mkdir -p "$BUILD_DIR/res/drawable"
mkdir -p "$BUILD_DIR/assets"
mkdir -p "$BUILD_DIR/build/obj"
mkdir -p "$BUILD_DIR/build/apk"

# Copiar o generar icono
python3 -c "
from PIL import Image, ImageDraw
try:
    img = Image.new('RGB', (192, 192), color=(8, 12, 20))
    draw = ImageDraw.Draw(img)
    # Escudo exterior
    points = [(96, 20), (160, 50), (160, 120), (96, 172), (32, 120), (32, 50)]
    draw.polygon(points, outline=(0, 240, 255), width=6)
    # Globo terráqueo interno
    draw.ellipse([60, 60, 132, 132], outline=(150, 0, 255), width=5)
    draw.line([(60, 96), (132, 96)], fill=(0, 240, 255), width=3)
    draw.line([(96, 60), (96, 132)], fill=(0, 240, 255), width=3)
    img.save('$BUILD_DIR/res/drawable/ic_launcher.png')
    print('Icono KDF Browser generado.')
except Exception as e:
    print('Error generando icono:', e)
"

# 1. AndroidManifest.xml (allowBackup=false, permisos completos de seguridad, cámara y red)
cat <<'EOF' > "$BUILD_DIR/AndroidManifest.xml"
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.kdf.browser.shield"
    android:versionCode="2"
    android:versionName="2.0.0">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    <uses-permission android:name="android.permission.VIBRATE" />

    <uses-feature android:name="android.hardware.camera" android:required="false" />
    <uses-feature android:name="android.hardware.camera.autofocus" android:required="false" />
    <uses-feature android:name="android.hardware.camera.front" android:required="false" />
    <uses-feature android:name="android.hardware.microphone" android:required="false" />

    <application
        android:allowBackup="false"
        android:label="@string/app_name"
        android:icon="@drawable/ic_launcher"
        android:hardwareAccelerated="true"
        android:usesCleartextTraffic="true"
        android:theme="@android:style/Theme.NoTitleBar.Fullscreen">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:configChanges="orientation|screenSize|keyboardHidden">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.BROWSABLE" />
                <data android:scheme="http" />
                <data android:scheme="https" />
            </intent-filter>
        </activity>
    </application>
</manifest>
EOF

# 2. strings.xml
cat <<'EOF' > "$BUILD_DIR/res/values/strings.xml"
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">KDF Browser</string>
</resources>
EOF

# 3. layout activity_main.xml (con barra rápida superior)
cat <<'EOF' > "$BUILD_DIR/res/layout/activity_main.xml"
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:background="#050608">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="48dp"
        android:orientation="horizontal"
        android:background="#0b0f19"
        android:padding="4dp">

        <Button
            android:id="@+id/btn_back"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            android:layout_weight="1"
            android:text="◀"
            android:textColor="#00f0ff"
            android:background="#131b2e"
            android:textSize="16sp" />

        <Button
            android:id="@+id/btn_home"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            android:layout_weight="1"
            android:text="🌐"
            android:textColor="#ffffff"
            android:background="#131b2e"
            android:layout_marginLeft="2dp"
            android:textSize="16sp" />

        <Button
            android:id="@+id/btn_cam"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            android:layout_weight="1"
            android:text="📷"
            android:textColor="#00f0ff"
            android:background="#131b2e"
            android:layout_marginLeft="2dp"
            android:textSize="16sp" />

        <Button
            android:id="@+id/btn_sec"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            android:layout_weight="1"
            android:text="🛡️"
            android:textColor="#00ff88"
            android:background="#131b2e"
            android:layout_marginLeft="2dp"
            android:textSize="16sp" />

        <Button
            android:id="@+id/btn_reload"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            android:layout_weight="1"
            android:text="🔄"
            android:textColor="#00f0ff"
            android:background="#131b2e"
            android:layout_marginLeft="2dp"
            android:textSize="16sp" />
    </LinearLayout>

    <WebView
        android:id="@+id/webview"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1" />
</LinearLayout>
EOF

# 4. MainActivity.java
cat <<'EOF' > "$BUILD_DIR/src/com/kdf/browser/shield/MainActivity.java"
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
EOF

echo "=== [2/6] Compilando recursos XML con aapt2 ==="
aapt2 compile --dir "$BUILD_DIR/res" -o "$BUILD_DIR/build/resources.zip"

echo "=== [3/6] Vinculando APK con framework-res.apk ==="
aapt2 link -I "$FRAMEWORK_RES" \
    --manifest "$BUILD_DIR/AndroidManifest.xml" \
    --java "$BUILD_DIR/src" \
    -o "$BUILD_DIR/build/app.apk.unaligned" \
    "$BUILD_DIR/build/resources.zip" \
    --auto-add-overlay

echo "=== [4/6] Compilando código Java con javac (OpenJDK 21) ==="
find "$BUILD_DIR/src" -name "*.java" > "$BUILD_DIR/build/sources.txt"
javac --release 8 -d "$BUILD_DIR/build/obj" \
    -cp "$ANDROID_JAR" \
    @"$BUILD_DIR/build/sources.txt"

echo "=== [5/6] Generando bytecode Dalvik (classes.dex) con dx ==="
dx --dex --output="$BUILD_DIR/build/classes.dex" "$BUILD_DIR/build/obj"

cd "$BUILD_DIR/build"
zip -u "app.apk.unaligned" classes.dex
cd - >/dev/null

echo "=== [6/6] Zipalign y Firma Criptográfica con apksigner ==="
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v -keystore "$KEYSTORE" \
      -alias kdf_key -keyalg RSA -keysize 2048 -validity 10000 \
      -storepass kdfsecret -keypass kdfsecret \
      -dname "CN=KDF Developer, OU=Sovereign Systems, O=KDF-LuX, C=MX"
fi

zipalign -f -p 4 "$BUILD_DIR/build/app.apk.unaligned" "$BUILD_DIR/build/app.apk.aligned"

apksigner sign --ks "$KEYSTORE" \
    --ks-key-alias kdf_key \
    --ks-pass pass:kdfsecret \
    --key-pass pass:kdfsecret \
    --out "$OUTPUT_APK" \
    "$BUILD_DIR/build/app.apk.aligned"

# Copia adicional a Downloads del almacenamiento de Android
mkdir -p "/data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK"
cp -f "$OUTPUT_APK" "/data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/KDF-Browser.apk"

echo "=========================================================="
echo "✔ KDF-Browser.apk ACTUALIZADO EXITOSAMENTE:"
ls -lh "$OUTPUT_APK"
echo "=========================================================="
