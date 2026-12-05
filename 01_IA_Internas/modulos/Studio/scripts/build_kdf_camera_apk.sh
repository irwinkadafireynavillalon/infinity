#!/usr/bin/env bash
# ==============================================================================
# KDF CAMERA IA · GENERADOR Y COMPILADOR NATIVO DE APK EN TERMUX
# Visión Computacional Offline · Cero Costo · aapt2 + javac + dx + apksigner
# ==============================================================================
set -e

BUILD_DIR="$HOME/KDF-Ecosystem/KDF-Camera-App"
ANDROID_JAR="/data/data/com.termux/files/usr/share/java/android.jar"
FRAMEWORK_RES="/system/framework/framework-res.apk"
KEYSTORE="$BUILD_DIR/kdf_cam_debug.keystore"
OUTPUT_APK="$HOME/KDF-LuX/downloads/KDF-Camera.apk"

echo "=== [1/6] Preparando estructura de proyecto KDF-Camera ==="
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/src/com/kdf/camera/vision"
mkdir -p "$BUILD_DIR/res/layout"
mkdir -p "$BUILD_DIR/res/values"
mkdir -p "$BUILD_DIR/res/drawable"
mkdir -p "$BUILD_DIR/assets"
mkdir -p "$BUILD_DIR/build/obj"
mkdir -p "$BUILD_DIR/build/apk"

# Crear icono de cámara con Pillow
python3 -c "
from PIL import Image, ImageDraw
try:
    img = Image.new('RGB', (192, 192), color=(10, 15, 25))
    draw = ImageDraw.Draw(img)
    # Lente exterior cian
    draw.ellipse([26, 26, 166, 166], outline=(0, 240, 255), width=8)
    # Lente interior
    draw.ellipse([50, 50, 142, 142], outline=(150, 0, 255), width=6)
    # Núcleo
    draw.ellipse([70, 70, 122, 122], fill=(0, 240, 255))
    # Brillo
    draw.ellipse([80, 80, 95, 95], fill=(255, 255, 255))
    img.save('$BUILD_DIR/res/drawable/ic_launcher.png')
    print('Icono de Cámara KDF generado exitosamente.')
except Exception as e:
    print('Error generando icono:', e)
"

# 1. AndroidManifest.xml (allowBackup=false, permisos completos de cámara y hardware)
cat <<'EOF' > "$BUILD_DIR/AndroidManifest.xml"
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.kdf.camera.vision"
    android:versionCode="1"
    android:versionName="1.0.0">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.VIBRATE" />

    <uses-feature android:name="android.hardware.camera" android:required="true" />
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
            android:screenOrientation="portrait"
            android:configChanges="orientation|screenSize|keyboardHidden">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
EOF

# 2. strings.xml
cat <<'EOF' > "$BUILD_DIR/res/values/strings.xml"
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">KDF Cámara IA</string>
</resources>
EOF

# 3. layout activity_main.xml
cat <<'EOF' > "$BUILD_DIR/res/layout/activity_main.xml"
<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="#020305">

    <WebView
        android:id="@+id/webview"
        android:layout_width="match_parent"
        android:layout_height="match_parent" />
</FrameLayout>
EOF

# 4. MainActivity.java con solicitud automática de permisos en tiempo de ejecución
cat <<'EOF' > "$BUILD_DIR/src/com/kdf/camera/vision/MainActivity.java"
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
      -alias kdf_cam_key -keyalg RSA -keysize 2048 -validity 10000 \
      -storepass kdfsecret -keypass kdfsecret \
      -dname "CN=KDF Camera Vision, OU=Sovereign Systems, O=KDF-LuX, C=MX"
fi

zipalign -f -p 4 "$BUILD_DIR/build/app.apk.unaligned" "$BUILD_DIR/build/app.apk.aligned"

apksigner sign --ks "$KEYSTORE" \
    --ks-key-alias kdf_cam_key \
    --ks-pass pass:kdfsecret \
    --key-pass pass:kdfsecret \
    --out "$OUTPUT_APK" \
    "$BUILD_DIR/build/app.apk.aligned"

# Copia al almacenamiento de usuario en Downloads
mkdir -p "/data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK"
cp -f "$OUTPUT_APK" "/data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/KDF-Camera.apk"

echo "=========================================================="
echo "✔ KDF-Camera.apk GENERADO EXITOSAMENTE:"
ls -lh "$OUTPUT_APK"
echo "=========================================================="
