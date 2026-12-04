#!/usr/bin/env bash
set -e

BUILD_DIR="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/Super-LuX-AO-Fusion/native_termux_build"
SRC_RES="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/Super-LuX-AO-Fusion/app/src/main/res"
ANDROID_JAR="/data/data/com.termux/files/usr/share/java/android.jar"
FRAMEWORK_RES="/system/framework/framework-res.apk"
KEYSTORE="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/Keystores/kdf_nexus.keystore"
OUTPUT_APK="/data/data/com.termux/files/home/Enpresa-O/02_Aplicaciones_APK/Super-LuX-AO.apk"

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/src/com/kdf/superlux"
mkdir -p "$BUILD_DIR/res/drawable"
mkdir -p "$BUILD_DIR/res/values"
mkdir -p "$BUILD_DIR/res/xml"
mkdir -p "$BUILD_DIR/build/obj"

cp -f "$SRC_RES/drawable/kdf_logo.png" "$BUILD_DIR/res/drawable/kdf_logo.png" 2>/dev/null || true
cp -f "$SRC_RES/values/strings.xml" "$BUILD_DIR/res/values/strings.xml" 2>/dev/null || true

cat << 'INNER_EOF' > "$BUILD_DIR/AndroidManifest.xml"
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.kdf.superlux"
    android:versionCode="1"
    android:versionName="1.0.0-SuperLuX-AO">

    <uses-sdk
        android:minSdkVersion="24"
        android:targetSdkVersion="34" />

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.USB_PERMISSION" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-feature android:name="android.hardware.usb.host" android:required="false" />

    <application
        android:label="Super LuX AO"
        android:icon="@drawable/kdf_logo"
        android:usesCleartextTraffic="true"
        android:theme="@android:style/Theme.DeviceDefault.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:configChanges="orientation|screenSize|keyboardHidden"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
INNER_EOF

cat << 'INNER_EOF' > "$BUILD_DIR/src/com/kdf/superlux/MainActivity.java"
package com.kdf.superlux;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private int currentTopTab = 1;

    private FrameLayout contentContainer;
    private Button btnStudio, btnSuperLuxAo, btnTools;

    private LinearLayout chatViewLayout;
    private WebView studioWebView;
    private ScrollView toolsScrollView;

    private LinearLayout messagesContainer;
    private ScrollView chatScrollView;
    private EditText inputEditText;
    private TextView serverStatusText;

    private String serverUrl = "http://127.0.0.1:8888";
    private String activeModel = "gemma-2-2b";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        tts = new TextToSpeech(this, this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#07090E"));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setPadding(16, 24, 16, 12);
        topBar.setBackgroundColor(Color.parseColor("#0F111D"));

        btnStudio = new Button(this);
        btnStudio.setText("Studio");
        btnStudio.setTextSize(13);
        btnStudio.setTypeface(null, Typeface.BOLD);
        btnStudio.setTextColor(Color.parseColor("#FFD700"));
        btnStudio.setBackgroundColor(Color.parseColor("#1C1E30"));
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        p1.setMargins(4, 0, 4, 0);
        btnStudio.setLayoutParams(p1);

        btnSuperLuxAo = new Button(this);
        btnSuperLuxAo.setText("⚡ Super LuX AO");
        btnSuperLuxAo.setTextSize(13);
        btnSuperLuxAo.setTypeface(null, Typeface.BOLD);
        btnSuperLuxAo.setTextColor(Color.parseColor("#00F0FF"));
        btnSuperLuxAo.setBackgroundColor(Color.parseColor("#272048"));
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
        p2.setMargins(4, 0, 4, 0);
        btnSuperLuxAo.setLayoutParams(p2);

        btnTools = new Button(this);
        btnTools.setText("Tools");
        btnTools.setTextSize(13);
        btnTools.setTypeface(null, Typeface.BOLD);
        btnTools.setTextColor(Color.parseColor("#00FF88"));
        btnTools.setBackgroundColor(Color.parseColor("#1C1E30"));
        LinearLayout.LayoutParams p3 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        p3.setMargins(4, 0, 4, 0);
        btnTools.setLayoutParams(p3);

        topBar.addView(btnStudio);
        topBar.addView(btnSuperLuxAo);
        topBar.addView(btnTools);
        root.addView(topBar);

        View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#00F0FF"));
        root.addView(divider, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 2));

        contentContainer = new FrameLayout(this);
        root.addView(contentContainer, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));

        setContentView(root);

        initChatbotView();
        initStudioView();
        initToolsView();

        btnStudio.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTopTab(0);
            }
        });
        btnSuperLuxAo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTopTab(1);
            }
        });
        btnTools.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTopTab(2);
            }
        });

        switchTopTab(1);
        checkServerTelemetry();
    }

    private void switchTopTab(int tabIndex) {
        currentTopTab = tabIndex;
        contentContainer.removeAllViews();

        btnStudio.setBackgroundColor(tabIndex == 0 ? Color.parseColor("#382E12") : Color.parseColor("#1C1E30"));
        btnSuperLuxAo.setBackgroundColor(tabIndex == 1 ? Color.parseColor("#2A1E4D") : Color.parseColor("#1C1E30"));
        btnTools.setBackgroundColor(tabIndex == 2 ? Color.parseColor("#113322") : Color.parseColor("#1C1E30"));

        if (tabIndex == 0) {
            contentContainer.addView(studioWebView);
            studioWebView.loadUrl(serverUrl + "/master");
        } else if (tabIndex == 1) {
            contentContainer.addView(chatViewLayout);
        } else {
            contentContainer.addView(toolsScrollView);
        }
    }

    private void initChatbotView() {
        chatViewLayout = new LinearLayout(this);
        chatViewLayout.setOrientation(LinearLayout.VERTICAL);
        chatViewLayout.setBackgroundColor(Color.parseColor("#07090E"));

        serverStatusText = new TextView(this);
        serverStatusText.setText("⚡ SERVIDOR: CONECTANDO... • :4250 (" + activeModel + ")");
        serverStatusText.setTextColor(Color.parseColor("#00FF88"));
        serverStatusText.setTextSize(11);
        serverStatusText.setPadding(16, 8, 16, 8);
        serverStatusText.setBackgroundColor(Color.parseColor("#111524"));
        chatViewLayout.addView(serverStatusText);

        chatScrollView = new ScrollView(this);
        messagesContainer = new LinearLayout(this);
        messagesContainer.setOrientation(LinearLayout.VERTICAL);
        messagesContainer.setPadding(16, 16, 16, 16);
        chatScrollView.addView(messagesContainer);
        chatViewLayout.addView(chatScrollView, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));

        addChatMessage("bot", "⚡ ¡Bienvenido a Super LuX AO (Arquitecto Orquestado)!\n\nServidor Maestro (:8888) y Orquestador de IAs Locales (:4250) conectados con Token Maestro KDF-MASTER-KADAFI-2026.\n\nPuedes darme instrucciones por texto o voz, pedirme diagnósticos, compilar la app o navegar a Studio y Tools arriba.");

        LinearLayout inputBar = new LinearLayout(this);
        inputBar.setOrientation(LinearLayout.HORIZONTAL);
        inputBar.setPadding(10, 10, 10, 10);
        inputBar.setBackgroundColor(Color.parseColor("#0E111C"));

        Button btnConfig = new Button(this);
        btnConfig.setText("⚙️");
        btnConfig.setBackgroundColor(Color.parseColor("#22263D"));
        btnConfig.setTextColor(Color.parseColor("#FFD700"));
        btnConfig.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showServerConfigDialog();
            }
        });
        inputBar.addView(btnConfig, new LinearLayout.LayoutParams(110, LinearLayout.LayoutParams.WRAP_CONTENT));

        Button btnMic = new Button(this);
        btnMic.setText("🎤");
        btnMic.setBackgroundColor(Color.parseColor("#22263D"));
        btnMic.setTextColor(Color.parseColor("#00F0FF"));
        btnMic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startVoiceRecognition();
            }
        });
        inputBar.addView(btnMic, new LinearLayout.LayoutParams(110, LinearLayout.LayoutParams.WRAP_CONTENT));

        inputEditText = new EditText(this);
        inputEditText.setHint("Escribe comando o consulta...");
        inputEditText.setHintTextColor(Color.GRAY);
        inputEditText.setTextColor(Color.WHITE);
        inputEditText.setBackgroundColor(Color.parseColor("#080912"));
        inputEditText.setPadding(14, 10, 14, 10);
        inputBar.addView(inputEditText, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        Button btnSend = new Button(this);
        btnSend.setText("▶");
        btnSend.setTypeface(null, Typeface.BOLD);
        btnSend.setBackgroundColor(Color.parseColor("#FFD700"));
        btnSend.setTextColor(Color.BLACK);
        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendChatMessage();
            }
        });
        inputBar.addView(btnSend, new LinearLayout.LayoutParams(110, LinearLayout.LayoutParams.WRAP_CONTENT));

        chatViewLayout.addView(inputBar);
    }

    private void initStudioView() {
        studioWebView = new WebView(this);
        WebSettings settings = studioWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        studioWebView.setWebViewClient(new WebViewClient());
    }

    private void initToolsView() {
        toolsScrollView = new ScrollView(this);
        LinearLayout toolsLayout = new LinearLayout(this);
        toolsLayout.setOrientation(LinearLayout.VERTICAL);
        toolsLayout.setPadding(20, 20, 20, 20);
        toolsLayout.setBackgroundColor(Color.parseColor("#07090E"));

        TextView header = new TextView(this);
        header.setText("🛠️ KDF-TOOLS // LABORATORIO USB & REPARACIONES");
        header.setTextColor(Color.parseColor("#00FF88"));
        header.setTextSize(15);
        header.setTypeface(null, Typeface.BOLD);
        toolsLayout.addView(header);

        final String[] toolOps = {
            "🔍 Diagnóstico USB Completo (lsusb / ADB / Fastboot)",
            "🔓 Bypass FRP Universal (Cuenta Google)",
            "📡 Reparación de Red / IMEI / NVRAM",
            "⚡ Qualcomm EDL 9008 Sahara Flasher",
            "🛡️ Desbloqueo PayJoy / MDM Lock",
            "🍎 Bypass iCloud / iOS USB",
            "🔓 Desbloqueo de Bootloader & Unbrick",
            "🧹 Limpieza de Memoria y Particiones Caché"
        };

        for (final String op : toolOps) {
            Button b = new Button(this);
            b.setText(op);
            b.setBackgroundColor(Color.parseColor("#151B2A"));
            b.setTextColor(Color.parseColor("#E0E0E0"));
            b.setTextSize(12);
            b.setPadding(16, 12, 16, 12);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 8, 0, 8);
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchTopTab(1);
                    addChatMessage("user", "Ejecutar en Tools: " + op);
                    queryServer("ejecuta kdf-tools func3 " + op);
                }
            });
            toolsLayout.addView(b);
        }

        toolsScrollView.addView(toolsLayout);
    }

    private void addChatMessage(final String role, final String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setPadding(16, 12, 16, 12);
        tv.setLineSpacing(4, 1);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 6, 0, 6);

        if (role.equals("user")) {
            lp.gravity = Gravity.END;
            tv.setBackgroundColor(Color.parseColor("#38105A"));
            tv.setTextColor(Color.WHITE);
        } else {
            lp.gravity = Gravity.START;
            tv.setBackgroundColor(Color.parseColor("#131728"));
            tv.setTextColor(Color.parseColor("#DDE5ED"));
        }

        tv.setLayoutParams(lp);
        messagesContainer.addView(tv);

        chatScrollView.post(new Runnable() {
            @Override
            public void run() {
                chatScrollView.fullScroll(View.FOCUS_DOWN);
            }
        });

        if (role.equals("bot") && ttsReady) {
            tts.speak(text.replaceAll("[#*`_\\[\\]()]", " "), TextToSpeech.QUEUE_FLUSH, null, "tts_" + System.currentTimeMillis());
        }
    }

    private void sendChatMessage() {
        String msg = inputEditText.getText().toString().trim();
        if (msg.isEmpty()) return;

        addChatMessage("user", msg);
        inputEditText.setText("");

        String low = msg.toLowerCase();
        if (low.contains("studio") || low.contains("workspace")) {
            switchTopTab(0);
            return;
        } else if (low.contains("tools") || low.contains("laboratorio")) {
            switchTopTab(2);
            return;
        }

        queryServer(msg);
    }

    private void queryServer(final String prompt) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    URL url = new URL(serverUrl + "/api/chat");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("X-KDF-App", "super-lux-ao");
                    conn.setRequestProperty("X-KDF-Token", "KDF-MASTER-KADAFI-2026");
                    conn.setDoOutput(true);
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(20000);

                    JSONObject json = new JSONObject();
                    json.put("message", prompt);
                    json.put("model", activeModel);

                    OutputStream os = conn.getOutputStream();
                    os.write(json.toString().getBytes("UTF-8"));
                    os.close();

                    int code = conn.getResponseCode();
                    BufferedReader br = new BufferedReader(new InputStreamReader(
                        code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream()
                    ));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();

                    final String reply;
                    if (code == 200) {
                        JSONObject resObj = new JSONObject(sb.toString());
                        reply = resObj.optString("reply", resObj.optString("response", "✅ Acción completada."));
                    } else {
                        reply = "⚠️ Error Servidor (" + code + "): " + sb.toString();
                    }

                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        @Override
                        public void run() {
                            addChatMessage("bot", reply);
                        }
                    });

                } catch (final Exception e) {
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        @Override
                        public void run() {
                            addChatMessage("bot", "⚡ [Super LuX AO]: " + e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    private void checkServerTelemetry() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    URL url = new URL(serverUrl + "/health");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(2000);
                    conn.connect();
                    final boolean ok = (conn.getResponseCode() == 200);
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        @Override
                        public void run() {
                            if (ok) {
                                serverStatusText.setText("⚡ SERVIDOR: ONLINE (:8888) • ORQUESTADOR (:4250) • " + activeModel);
                                serverStatusText.setTextColor(Color.parseColor("#00FF88"));
                            } else {
                                serverStatusText.setText("⚠️ SERVIDOR OFFLINE • Toca en ⚙️ para configurar IP");
                                serverStatusText.setTextColor(Color.parseColor("#FF5555"));
                            }
                        }
                    });
                } catch (Exception e) {
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        @Override
                        public void run() {
                            serverStatusText.setText("⚠️ SERVIDOR OFFLINE • Toca en ⚙️ para configurar IP");
                            serverStatusText.setTextColor(Color.parseColor("#FF5555"));
                        }
                    });
                }
            }
        }).start();
    }

    private void showServerConfigDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("⚡ CONFIGURACIÓN SERVIDOR & ORQUESTADOR");

        final String[] options = {
            "1) Termux Local: http://127.0.0.1:8888",
            "2) Módem Wi-Fi: http://192.168.100.17:8888",
            "3) Malla VPN: http://10.88.0.1:8888",
            "🧠 Cambiar Modelo :4250 (gemma-2-2b)",
            "🧠 Cambiar Modelo :4250 (qwen2.5-1.5b)",
            "🧠 Cambiar Modelo :4250 (llama-3.2-1b)",
            "🚀 Re-Verificar Conexión /health"
        };

        builder.setItems(options, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (which == 0) serverUrl = "http://127.0.0.1:8888";
                else if (which == 1) serverUrl = "http://192.168.100.17:8888";
                else if (which == 2) serverUrl = "http://10.88.0.1:8888";
                else if (which == 3) activeModel = "gemma-2-2b";
                else if (which == 4) activeModel = "qwen2.5-1.5b";
                else if (which == 5) activeModel = "llama-3.2-1b";

                checkServerTelemetry();
                Toast.makeText(MainActivity.this, "Configuración actualizada: " + serverUrl, Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cerrar", null);
        builder.show();
    }

    private void startVoiceRecognition() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla para Super LuX AO...");
            startActivityForResult(intent, 101);
        } catch (Exception e) {
            Toast.makeText(this, "Voz no disponible", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 101 && resultCode == RESULT_OK && data != null) {
            java.util.ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (matches != null && !matches.isEmpty()) {
                inputEditText.setText(matches.get(0));
                sendChatMessage();
            }
        }
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            tts.setLanguage(new Locale("es", "MX"));
            ttsReady = true;
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}
INNER_EOF

echo "[1/5] Compilando recursos XML..."
aapt2 compile --dir "$BUILD_DIR/res" -o "$BUILD_DIR/build/resources.zip"

echo "[2/5] Vinculando APK con Target SDK 34..."
aapt2 link -I "$FRAMEWORK_RES" \
    --min-sdk-version 24 \
    --target-sdk-version 34 \
    --manifest "$BUILD_DIR/AndroidManifest.xml" \
    --java "$BUILD_DIR/src" \
    -o "$BUILD_DIR/build/app.unaligned.apk" \
    "$BUILD_DIR/build/resources.zip" \
    --auto-add-overlay

echo "[3/5] Compilando Java..."
find "$BUILD_DIR/src" -name "*.java" > "$BUILD_DIR/build/sources.txt"
javac -source 1.8 -target 1.8 \
    -bootclasspath "$ANDROID_JAR" \
    -classpath "$ANDROID_JAR" \
    -d "$BUILD_DIR/build/obj" \
    @"$BUILD_DIR/build/sources.txt"

echo "[4/5] Generando Dalvik bytecode..."
dx --dex --output="$BUILD_DIR/build/classes.dex" "$BUILD_DIR/build/obj"
cd "$BUILD_DIR/build"
zip -uj app.unaligned.apk classes.dex
cd -

echo "[5/5] Zipalign y Firma criptográfica..."
zipalign -f -p 4 "$BUILD_DIR/build/app.unaligned.apk" "$BUILD_DIR/build/app.aligned.apk"
apksigner sign \
    --ks "$KEYSTORE" \
    --ks-key-alias kdf_nexus \
    --ks-pass pass:kdfnexus2026 \
    --key-pass pass:kdfnexus2026 \
    --v1-signing-enabled true \
    --v2-signing-enabled true \
    --v3-signing-enabled true \
    --out "$OUTPUT_APK" \
    "$BUILD_DIR/build/app.aligned.apk"

cp -f "$OUTPUT_APK" /sdcard/Download/Super-LuX-AO.apk
echo "✅ Super LuX AO APK Generado con éxito!"
ls -lh "$OUTPUT_APK" /sdcard/Download/Super-LuX-AO.apk
