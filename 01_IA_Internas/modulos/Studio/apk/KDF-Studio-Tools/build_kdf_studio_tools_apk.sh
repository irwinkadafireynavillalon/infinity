#!/usr/bin/env bash
set -e

PROJECT_DIR="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/KDF-Studio-Tools"
BUILD_DIR="$PROJECT_DIR/native_termux_build"
SRC_RES="$PROJECT_DIR/app/src/main/res"
ANDROID_JAR="/data/data/com.termux/files/usr/share/java/android.jar"
FRAMEWORK_RES="/system/framework/framework-res.apk"
KEYSTORE="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/Keystores/kdf_nexus.keystore"
OUTPUT_APK="/data/data/com.termux/files/home/Enpresa-O/02_Aplicaciones_APK/KDF-Studio-Tools.apk"
DOWNLOAD_APK="/sdcard/Download/KDF-Studio-Tools.apk"

echo "⚡ [1/6] Preparando entorno de compilación para KDF Studio Tools..."
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/src/com/kdf/studiotools"
mkdir -p "$BUILD_DIR/res/drawable"
mkdir -p "$BUILD_DIR/res/values"
mkdir -p "$BUILD_DIR/res/xml"
mkdir -p "$BUILD_DIR/build/obj"

cp -f "$SRC_RES/drawable/kdf_logo.png" "$BUILD_DIR/res/drawable/kdf_logo.png" 2>/dev/null || true
cp -f "$SRC_RES/drawable/kdf_ao_banner.png" "$BUILD_DIR/res/drawable/kdf_ao_banner.png" 2>/dev/null || true
cp -f "$SRC_RES/drawable/kdf_ao_emblem.png" "$BUILD_DIR/res/drawable/kdf_ao_emblem.png" 2>/dev/null || true

cat << 'INNER_EOF' > "$BUILD_DIR/res/values/strings.xml"
<resources>
    <string name="app_name">KDF Studio Tools</string>
</resources>
INNER_EOF

echo "⚡ [2/6] Configurando AndroidManifest.xml con permisos de grado de ingeniería..."
cat << 'INNER_EOF' > "$BUILD_DIR/AndroidManifest.xml"
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.kdf.studiotools"
    android:versionCode="2"
    android:versionName="2.0.0-KDF-Studio-Tools">

    <uses-sdk
        android:minSdkVersion="24"
        android:targetSdkVersion="34" />

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />
    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.WAKE_LOCK" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.USB_PERMISSION" />
    <uses-permission android:name="com.termux.permission.RUN_COMMAND" />

    <uses-feature
        android:name="android.hardware.usb.host"
        android:required="false" />

    <queries>
        <package android:name="com.termux" />
        <package android:name="com.termux.api" />
    </queries>

    <application
        android:label="KDF Studio Tools"
        android:icon="@drawable/kdf_logo"
        android:usesCleartextTraffic="true"
        android:largeHeap="true"
        android:hardwareAccelerated="true"
        android:vmSafeMode="false"
        android:theme="@android:style/Theme.DeviceDefault.NoActionBar">
        <meta-data android:name="android.graphics.renderthread.render_ahead" android:value="true" />
        <meta-data android:name="com.motorola.performance.boost" android:value="true" />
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

echo "⚡ [3/6] Integrando MainActivity con estética Cyberpunk 3D y los 6 Modelos..."
cat << 'INNER_EOF' > "$BUILD_DIR/src/com/kdf/studiotools/MainActivity.java"
package com.kdf.studiotools;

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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private int currentTopTab = 1;
    private ExecutorService bgExecutor;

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
    private String activeModel = "Claude 3.5 Sonnet";

    private final String[] ENDPOINT_CANDIDATES = {
        "http://127.0.0.1:8888",
        "http://192.168.100.17:8888",
        "http://192.168.43.1:8888",
        "http://10.88.0.1:8888"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        System.setProperty("http.keepAlive", "true");
        System.setProperty("http.maxConnections", "10");
        bgExecutor = Executors.newFixedThreadPool(4);

        tts = new TextToSpeech(this, this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0A0A12"));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setPadding(16, 24, 16, 12);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.parseColor("#12121F"));

        TextView logoText = new TextView(this);
        logoText.setText("⚡ KDF STUDIO TOOLS");
        logoText.setTextSize(16);
        logoText.setTypeface(null, Typeface.BOLD);
        logoText.setTextColor(Color.parseColor("#FFD700"));
        LinearLayout.LayoutParams lpLogo = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        header.addView(logoText, lpLogo);

        Button btnSettings = new Button(this);
        btnSettings.setText("⚙️");
        btnSettings.setTextSize(14);
        btnSettings.setBackgroundColor(Color.parseColor("#1C1E30"));
        btnSettings.setTextColor(Color.parseColor("#00E5FF"));
        btnSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showServerConfigDialog();
            }
        });
        header.addView(btnSettings);
        root.addView(header);

        serverStatusText = new TextView(this);
        serverStatusText.setText("🔍 Conectando con Super LuX AO...");
        serverStatusText.setTextSize(11);
        serverStatusText.setPadding(16, 4, 16, 4);
        serverStatusText.setTextColor(Color.parseColor("#AAAAAA"));
        serverStatusText.setBackgroundColor(Color.parseColor("#0F0F1A"));
        root.addView(serverStatusText);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setPadding(8, 8, 8, 8);
        topBar.setBackgroundColor(Color.parseColor("#12121F"));

        btnStudio = new Button(this);
        btnStudio.setText("☰ Studio");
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
        btnSuperLuxAo.setTextColor(Color.parseColor("#00E5FF"));
        btnSuperLuxAo.setBackgroundColor(Color.parseColor("#2A1E4D"));
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        p2.setMargins(4, 0, 4, 0);
        btnSuperLuxAo.setLayoutParams(p2);

        btnTools = new Button(this);
        btnTools.setText("🛠️ Tools");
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
        divider.setBackgroundColor(Color.parseColor("#8A2BE2"));
        root.addView(divider, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 2));

        contentContainer = new FrameLayout(this);
        root.addView(contentContainer, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));

        setContentView(root);

        initChatbotView();
        initStudioView();
        initToolsView();

        btnStudio.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { switchTopTab(0); }
        });
        btnSuperLuxAo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { switchTopTab(1); }
        });
        btnTools.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { switchTopTab(2); }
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
        chatViewLayout.setBackgroundColor(Color.parseColor("#0A0A12"));

        LinearLayout quickActions = new LinearLayout(this);
        quickActions.setOrientation(LinearLayout.HORIZONTAL);
        quickActions.setPadding(8, 8, 8, 8);
        quickActions.setBackgroundColor(Color.parseColor("#12121F"));

        Button btnRelevo = createQuickBtn("⚡ Relevo ANC", "#FFD700");
        btnRelevo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                queryServer("anc relay");
            }
        });

        Button btnBitacora = createQuickBtn("📋 Bitácora", "#00E5FF");
        btnBitacora.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                queryServer("bitacora");
            }
        });

        Button btnCloudShell = createQuickBtn("☁ Cloud Shell", "#8A2BE2");
        btnCloudShell.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                queryServer("cloud shell uname -a");
            }
        });

        Button btnObservabilidad = createQuickBtn("📊 Métricas", "#00FF88");
        btnObservabilidad.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                queryServer("cuentas");
            }
        });

        quickActions.addView(btnRelevo);
        quickActions.addView(btnBitacora);
        quickActions.addView(btnCloudShell);
        quickActions.addView(btnObservabilidad);
        chatViewLayout.addView(quickActions);

        chatScrollView = new ScrollView(this);
        chatScrollView.setSmoothScrollingEnabled(true);
        chatScrollView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        messagesContainer = new LinearLayout(this);
        messagesContainer.setOrientation(LinearLayout.VERTICAL);
        messagesContainer.setPadding(12, 12, 12, 12);
        chatScrollView.addView(messagesContainer);

        chatViewLayout.addView(chatScrollView, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f
        ));

        LinearLayout inputBar = new LinearLayout(this);
        inputBar.setOrientation(LinearLayout.HORIZONTAL);
        inputBar.setPadding(8, 8, 8, 8);
        inputBar.setBackgroundColor(Color.parseColor("#12121F"));

        Button btnMic = new Button(this);
        btnMic.setText("🎤");
        btnMic.setTextSize(16);
        btnMic.setBackgroundColor(Color.parseColor("#2A1E4D"));
        btnMic.setTextColor(Color.parseColor("#00E5FF"));
        btnMic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { startVoiceRecognition(); }
        });
        inputBar.addView(btnMic);

        inputEditText = new EditText(this);
        inputEditText.setHint("Instrucción para Super LuX AO...");
        inputEditText.setHintTextColor(Color.parseColor("#666688"));
        inputEditText.setTextColor(Color.WHITE);
        inputEditText.setTextSize(14);
        inputEditText.setBackgroundColor(Color.parseColor("#1C1E30"));
        inputEditText.setPadding(12, 8, 12, 8);
        LinearLayout.LayoutParams lpInput = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        lpInput.setMargins(6, 0, 6, 0);
        inputBar.addView(inputEditText, lpInput);

        Button btnSend = new Button(this);
        btnSend.setText("➤");
        btnSend.setTextSize(16);
        btnSend.setBackgroundColor(Color.parseColor("#382E12"));
        btnSend.setTextColor(Color.parseColor("#FFD700"));
        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { sendChatMessage(); }
        });
        inputBar.addView(btnSend);

        chatViewLayout.addView(inputBar);

        addChatMessage("bot", "🛡️ ¡Super LuX AO & KDF Studio Tools enlazados!\n• Orquestador: Claude 3.5 & Gemini Pro\n• Constructor: Antigravity\n• Refutador: OpenClaw\n• Vigía 24/7: Grok Bot\n• Legal: KDF-Lex\n\nListo para recibir tus misiones.");
    }

    private Button createQuickBtn(String text, String colorHex) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(11);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(Color.parseColor(colorHex));
        b.setBackgroundColor(Color.parseColor("#1C1E30"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        lp.setMargins(2, 0, 2, 0);
        b.setLayoutParams(lp);
        return b;
    }

    private void initStudioView() {
        studioWebView = new WebView(this);
        studioWebView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        WebSettings s = studioWebView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        studioWebView.setWebViewClient(new WebViewClient());
    }

    private void initToolsView() {
        toolsScrollView = new ScrollView(this);
        toolsScrollView.setSmoothScrollingEnabled(true);
        toolsScrollView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        toolsScrollView.setBackgroundColor(Color.parseColor("#0A0A12"));

        LinearLayout toolsLayout = new LinearLayout(this);
        toolsLayout.setOrientation(LinearLayout.VERTICAL);
        toolsLayout.setPadding(16, 16, 16, 16);

        TextView tTitle = new TextView(this);
        tTitle.setText("🛠️ TALLER TÉCNICO USB E INALÁMBRICO");
        tTitle.setTextSize(16);
        tTitle.setTypeface(null, Typeface.BOLD);
        tTitle.setTextColor(Color.parseColor("#00FF88"));
        toolsLayout.addView(tTitle);

        addToolCategory(toolsLayout, "Diagnóstico USB", new String[]{
            "🔍 Detectar dispositivos USB / OTG (lsusb)",
            "📱 Escanear dispositivos ADB (adb devices -l)",
            "⚡ Escanear modo Fastboot (fastboot devices -l)"
        });

        addToolCategory(toolsLayout, "Reparación y Desbloqueos", new String[]{
            "🔓 Bypass FRP Universal (Cuenta Google)",
            "📡 Reparación de Red / IMEI / NVRAM",
            "🛡️ Desbloqueo MDM / PayJoy",
            "🔓 Desbloqueo de Bootloader",
            "⚡ Qualcomm EDL 9008 Flasher"
        });

        addToolCategory(toolsLayout, "Depuración Inalámbrica", new String[]{
            "📺 Optimizar SmartTV por Wi-Fi (ADB)",
            "⌚ Diagnóstico WearOS por Wi-Fi",
            "🚗 Cockpit Android Automotive (AAOS)",
            "🪟 Puente Windows WSA (Subsystem)"
        });

        toolsScrollView.addView(toolsLayout);
    }

    private void addToolCategory(LinearLayout parent, String catTitle, String[] ops) {
        TextView cat = new TextView(this);
        cat.setText("\n" + catTitle);
        cat.setTextSize(14);
        cat.setTypeface(null, Typeface.BOLD);
        cat.setTextColor(Color.parseColor("#FFD700"));
        parent.addView(cat);

        for (final String op : ops) {
            Button b = new Button(this);
            b.setText(op);
            b.setTextSize(12);
            b.setTextColor(Color.WHITE);
            b.setBackgroundColor(Color.parseColor("#1C1E30"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 4, 0, 4);
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    executeToolOperation(op);
                }
            });
            parent.addView(b);
        }
    }

    private void executeToolOperation(final String opName) {
        switchTopTab(1);
        addChatMessage("user", "🛠️ Ejecutar operación: " + opName);
        queryServer("ejecuta control_kdf_tools " + opName);
    }

    private void addChatMessage(String role, String text) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, 4, 0, 4);

        TextView bubble = new TextView(this);
        bubble.setText(text);
        bubble.setTextSize(13);
        bubble.setPadding(14, 10, 14, 10);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );

        if (role.equals("user")) {
            row.setGravity(Gravity.END);
            bubble.setBackgroundColor(Color.parseColor("#382E12"));
            bubble.setTextColor(Color.parseColor("#FFD700"));
            lp.setMargins(60, 0, 0, 0);
        } else {
            row.setGravity(Gravity.START);
            bubble.setBackgroundColor(Color.parseColor("#1C1E30"));
            bubble.setTextColor(Color.parseColor("#00E5FF"));
            lp.setMargins(0, 0, 60, 0);
        }

        bubble.setLayoutParams(lp);
        row.addView(bubble);
        messagesContainer.addView(row);

        chatScrollView.post(new Runnable() {
            @Override
            public void run() { chatScrollView.fullScroll(View.FOCUS_DOWN); }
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
        queryServer(msg);
    }

    private void queryServer(final String prompt) {
        bgExecutor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    URL url = new URL(serverUrl + "/api/chat");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("X-KDF-App", "kdf-studio-tools");
                    conn.setRequestProperty("X-KDF-Token", "KDF-MASTER-KADAFI-2026");
                    conn.setDoOutput(true);
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(30000);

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
                        reply = resObj.optString("reply", resObj.optString("response", "✅ Misión procesada."));
                    } else {
                        reply = "⚠️ Servidor KDF (" + code + "): " + sb.toString();
                    }

                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        @Override
                        public void run() { addChatMessage("bot", reply); }
                    });

                } catch (final Exception e) {
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        @Override
                        public void run() { addChatMessage("bot", "⚡ [Super LuX AO]: " + e.getMessage()); }
                    });
                }
            }
        });
    }

    private void checkServerTelemetry() {
        bgExecutor.execute(new Runnable() {
            @Override
            public void run() {
                String connectedEndpoint = null;
                for (String candidate : ENDPOINT_CANDIDATES) {
                    try {
                        URL url = new URL(candidate + "/health");
                        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                        conn.setConnectTimeout(1200);
                        conn.connect();
                        if (conn.getResponseCode() == 200) {
                            connectedEndpoint = candidate;
                            serverUrl = candidate;
                            break;
                        }
                    } catch (Exception ignored) {}
                }

                final String finalEndpoint = connectedEndpoint;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        if (finalEndpoint != null) {
                            serverStatusText.setText("🟢 EN LÍNEA: " + finalEndpoint + " • Modelo: " + activeModel);
                            serverStatusText.setTextColor(Color.parseColor("#00FF88"));
                        } else {
                            serverStatusText.setText("⚠️ SERVIDOR OFFLINE • Toca en ⚙️ para cambiar IP");
                            serverStatusText.setTextColor(Color.parseColor("#FF5555"));
                        }
                    }
                });
            }
        });
    }

    private void showServerConfigDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("⚡ CONFIGURACIÓN KDF STUDIO TOOLS");

        final String[] options = {
            "1) Termux Local: http://127.0.0.1:8888",
            "2) Módem Wi-Fi: http://192.168.100.17:8888",
            "3) Malla VPN: http://10.88.0.1:8888",
            "🧠 Modelo: Claude 3.5 Sonnet",
            "⚡ Modelo: Gemini Pro",
            "🔨 Modelo: Antigravity Code Engine",
            "🦀 Modelo: OpenClaw Refutador",
            "🤖 Modelo: Grok Bot Vigía 24/7",
            "🦙 Modelo: Ollama Local",
            "🔄 Re-Escanear Enlace Multi-Enlace"
        };

        builder.setItems(options, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (which == 0) serverUrl = "http://127.0.0.1:8888";
                else if (which == 1) serverUrl = "http://192.168.100.17:8888";
                else if (which == 2) serverUrl = "http://10.88.0.1:8888";
                else if (which == 3) activeModel = "Claude 3.5 Sonnet";
                else if (which == 4) activeModel = "Gemini Pro";
                else if (which == 5) activeModel = "Antigravity";
                else if (which == 6) activeModel = "OpenClaw";
                else if (which == 7) activeModel = "Grok Bot";
                else if (which == 8) activeModel = "Ollama";

                checkServerTelemetry();
                Toast.makeText(MainActivity.this, "Configuración: " + activeModel + " en " + serverUrl, Toast.LENGTH_SHORT).show();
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
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Instrucción para Super LuX AO...");
            startActivityForResult(intent, 101);
        } catch (Exception e) {
            Toast.makeText(this, "Reconocimiento de voz no disponible", Toast.LENGTH_SHORT).show();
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
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_MODERATE && studioWebView != null) {
            studioWebView.freeMemory();
        }
    }

    @Override
    protected void onDestroy() {
        if (bgExecutor != null) {
            bgExecutor.shutdown();
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}
INNER_EOF

echo "⚡ [4/6] Compilando recursos XML y vinculando APK con AAPT2..."
aapt2 compile --dir "$BUILD_DIR/res" -o "$BUILD_DIR/build/resources.zip"

aapt2 link -I "$FRAMEWORK_RES" \
    --min-sdk-version 24 \
    --target-sdk-version 34 \
    --manifest "$BUILD_DIR/AndroidManifest.xml" \
    --java "$BUILD_DIR/src" \
    -o "$BUILD_DIR/build/app.unaligned.apk" \
    "$BUILD_DIR/build/resources.zip" \
    --auto-add-overlay

echo "⚡ [5/6] Compilando código Java con target 1.8..."
find "$BUILD_DIR/src" -name "*.java" > "$BUILD_DIR/build/sources.txt"
javac -source 1.8 -target 1.8 \
    -bootclasspath "$ANDROID_JAR" \
    -classpath "$ANDROID_JAR" \
    -d "$BUILD_DIR/build/obj" \
    @"$BUILD_DIR/build/sources.txt"

dx --dex --output="$BUILD_DIR/build/classes.dex" "$BUILD_DIR/build/obj"
cd "$BUILD_DIR/build"
zip -uj app.unaligned.apk classes.dex
cd - >/dev/null

echo "⚡ [6/6] Zipalign y Firma Criptográfica Oficial..."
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

cp -f "$OUTPUT_APK" "$DOWNLOAD_APK"
echo "✅ ¡KDF STUDIO TOOLS COMPILADA Y FIRMADA CON ÉXITO!"
ls -lh "$OUTPUT_APK" "$DOWNLOAD_APK"
