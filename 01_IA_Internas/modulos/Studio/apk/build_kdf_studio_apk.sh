#!/usr/bin/env bash
# ==============================================================================
# ⚡ BUILD KDF-STUDIO v5.0 MASTER APK — Compilador Nativo Directo en Termux
# Conectado al Servidor (:8888), Orquestador (:4250) y las 5 Funciones
# Exclusivo para Kadafi (X-KDF-App: kdf-studio | X-KDF-Token: KDF-MASTER-KADAFI-2026)
# ==============================================================================
set -e

BUILD_DIR="/data/data/com.termux/files/home/Enpresa-O/KDF-STUDIO/02_Aplicaciones/native_apk_build"
ICON_SRC="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/KDF-Tools/app/src/main/res/mipmap-xxhdpi/ic_launcher.png"
ANDROID_JAR="/data/data/com.termux/files/usr/share/java/android.jar"
FRAMEWORK_RES="/system/framework/framework-res.apk"
KEYSTORE="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/Keystores/kdf_nexus.keystore"

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/src/com/kdf/studio"
mkdir -p "$BUILD_DIR/res/drawable"
mkdir -p "$BUILD_DIR/res/values"
mkdir -p "$BUILD_DIR/build/obj"

if [ -f "$ICON_SRC" ]; then
    cp -f "$ICON_SRC" "$BUILD_DIR/res/drawable/ic_launcher.png"
fi

cat << 'EOF' > "$BUILD_DIR/res/values/strings.xml"
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">KDF-Studio</string>
</resources>
EOF

cat << 'EOF' > "$BUILD_DIR/AndroidManifest.xml"
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.kdf.studio"
    android:versionCode="50"
    android:versionName="5.0-Master-Orchestrator">

    <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="34" />

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />
    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.GET_ACCOUNTS" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <application
        android:allowBackup="true"
        android:label="@string/app_name"
        android:icon="@drawable/ic_launcher"
        android:usesCleartextTraffic="true"
        android:hardwareAccelerated="true"
        android:theme="@android:style/Theme.DeviceDefault.NoActionBar">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:label="@string/app_name"
            android:configChanges="orientation|screenSize|keyboardHidden">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
EOF

cat << 'EOF' > "$BUILD_DIR/src/com/kdf/studio/MainActivity.java"
package com.kdf.studio;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "kdf_studio_master_prefs";
    private static final String MASTER_TOKEN = "KDF-MASTER-KADAFI-2026";
    private static final String APP_ID = "kdf-studio";
    private static final int REQ_VOICE = 201;

    private String serverBaseUrl = "http://127.0.0.1:8888";
    private String activeModel4250 = "qwen2.5-1.5b";
    private boolean autoTts = false;
    private int currentTab = 0;

    private SharedPreferences prefs;
    private Handler mainHandler;
    private TextToSpeech tts;

    private LinearLayout rootLayout;
    private LinearLayout contentContainer;
    private TextView tvStatusBadge;
    private TextView tvModelBadge;
    private EditText activeChatInput;
    private TextView tvConsoleOutput;

    private final List<String[]> chatMessages = new ArrayList<String[]>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mainHandler = new Handler(Looper.getMainLooper());
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        serverBaseUrl = prefs.getString("server_url", "http://127.0.0.1:8888");
        autoTts = prefs.getBoolean("auto_tts", false);

        chatMessages.add(new String[]{
            "bot",
            "⚡ KDF-STUDIO v5.0 (Privada · Exclusiva de Kadafi)\n" +
            "Conectada al Servidor (:8888) y al Orquestador (:4250) con Token Maestro.\n\n" +
            "• Función 1: Liberación maestra de pagos de folios USB y licencias\n" +
            "• Función 2: Pasarela IA ilimitada\n" +
            "• Función 3: Suite Ingeniería (Android CLI, aapt2, adb, fastboot, Antigravity) y Reparación USB\n" +
            "• Función 4: Administración de GitHub, Google Cloud y tus 5 cuentas AI Studio\n" +
            "• Función 5: Chatbot directo con el Orquestador y AdGuard DNS"
        });

        initTts();
        requestPerms();
        buildMainUi();
        renderTab(0);
        autoDetectServer();
    }

    private void initTts() {
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            public void onInit(int status) {
                if (status == TextToSpeech.SUCCESS) {
                    int r = tts.setLanguage(new Locale("es", "MX"));
                    if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts.setLanguage(new Locale("es", "ES"));
                    }
                }
            }
        });
    }

    private void speak(String text) {
        if (tts == null || TextUtils.isEmpty(text)) return;
        String clean = text.replaceAll("[*_`#>\\[\\]]", "").trim();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "kdf_studio_tts");
        } else {
            tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null);
        }
    }

    private void requestPerms() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            String[] p = new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.INTERNET};
            requestPermissions(p, 100);
        }
    }

    private GradientDrawable roundedBg(int fillColor, int strokeColor, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) gd.setStroke(dp(1), strokeColor);
        return gd;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void buildMainUi() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(Color.parseColor("#07090F"));

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(14), dp(12), dp(14), dp(10));
        header.setBackgroundColor(Color.parseColor("#101422"));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("⚡ KDF-STUDIO MASTER");
        title.setTextColor(Color.parseColor("#FFD700"));
        title.setTextSize(17f);
        title.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        title.setLayoutParams(tp);

        tvStatusBadge = new TextView(this);
        tvStatusBadge.setText("● Conectando :8888...");
        tvStatusBadge.setTextColor(Color.parseColor("#00F0FF"));
        tvStatusBadge.setTextSize(11.5f);
        tvStatusBadge.setPadding(dp(10), dp(5), dp(10), dp(5));
        tvStatusBadge.setBackground(roundedBg(Color.parseColor("#182036"), Color.parseColor("#00F0FF"), 12));
        tvStatusBadge.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showServerDialog(); }
        });

        topRow.addView(title);
        topRow.addView(tvStatusBadge);

        tvModelBadge = new TextView(this);
        tvModelBadge.setText("Orquestador :4250 • Modelo: " + activeModel4250 + " • AdGuard DNS Activo");
        tvModelBadge.setTextColor(Color.parseColor("#A5B4FC"));
        tvModelBadge.setTextSize(11.5f);
        tvModelBadge.setPadding(0, dp(6), 0, 0);

        header.addView(topRow);
        header.addView(tvModelBadge);
        rootLayout.addView(header);

        // Barra de Pestañas (Las 5 Funciones y Orquestador)
        HorizontalScrollView tabScroll = new HorizontalScrollView(this);
        tabScroll.setFillViewport(true);
        tabScroll.setBackgroundColor(Color.parseColor("#0C0F1A"));
        LinearLayout tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setPadding(dp(8), dp(8), dp(8), dp(8));

        String[] tabs = new String[]{
            "🤖 Orquestador & :4250",
            "🛠️ Función 3: CLI & USB",
            "☁️ Función 4: Cuentas",
            "💳 Func 1, 2 y 5: Pagos/IA"
        };
        for (int i = 0; i < tabs.length; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setText(tabs[i]);
            b.setAllCaps(false);
            b.setTextSize(12f);
            b.setTextColor(Color.WHITE);
            b.setBackground(roundedBg(Color.parseColor("#1B2238"), Color.parseColor("#9B4DFF"), 10));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38));
            bp.rightMargin = dp(8);
            b.setLayoutParams(bp);
            b.setPadding(dp(12), 0, dp(12), 0);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { renderTab(idx); }
            });
            tabBar.addView(b);
        }
        tabScroll.addView(tabBar);
        rootLayout.addView(tabScroll);

        // Contenedor Dinámico
        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        rootLayout.addView(contentContainer);

        setContentView(rootLayout);
    }

    private void renderTab(int idx) {
        currentTab = idx;
        contentContainer.removeAllViews();
        if (idx == 0) buildTabOrchestrator();
        else if (idx == 1) buildTabFunc3Cli();
        else if (idx == 2) buildTabFunc4Accounts();
        else buildTabFunc125();
    }

    // ─── PESTAÑA 0: CHATBOT ORQUESTADOR Y MODELOS :4250 ───────────────────────
    private void buildTabOrchestrator() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        box.setPadding(dp(10), dp(8), dp(10), dp(8));

        // Selector rápido de los 5 modelos GGUF en :4250
        HorizontalScrollView mScroll = new HorizontalScrollView(this);
        LinearLayout mRow = new LinearLayout(this);
        mRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] models = new String[]{"qwen2.5-1.5b", "gemma-2-2b", "llama-3.2-1b", "gemma-3-270m", "flux-media-expert"};
        for (int i = 0; i < models.length; i++) {
            final String mid = models[i];
            Button mb = new Button(this);
            mb.setText("🧠 " + mid);
            mb.setAllCaps(false);
            mb.setTextSize(11f);
            boolean isAct = mid.equals(activeModel4250);
            mb.setTextColor(isAct ? Color.BLACK : Color.parseColor("#00F0FF"));
            mb.setBackground(roundedBg(
                isAct ? Color.parseColor("#00FF88") : Color.parseColor("#141929"),
                Color.parseColor("#00F0FF"), 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
            lp.rightMargin = dp(6);
            mb.setLayoutParams(lp);
            mb.setPadding(dp(10), 0, dp(10), 0);
            mb.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { switchModelOn4250(mid); }
            });
            mRow.addView(mb);
        }
        mScroll.addView(mRow);
        box.addView(mScroll);

        // Historial de Chat
        final ScrollView chatScroll = new ScrollView(this);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        sp.topMargin = dp(8);
        sp.bottomMargin = dp(8);
        chatScroll.setLayoutParams(sp);

        LinearLayout chatList = new LinearLayout(this);
        chatList.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < chatMessages.size(); i++) {
            final String role = chatMessages.get(i)[0];
            final String txt = chatMessages.get(i)[1];
            boolean isUser = "user".equals(role);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(12), dp(10), dp(12), dp(10));
            card.setBackground(roundedBg(
                isUser ? Color.parseColor("#2B1954") : Color.parseColor("#131829"),
                isUser ? Color.parseColor("#9B4DFF") : Color.parseColor("#00F0FF"), 12));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cp.bottomMargin = dp(8);
            cp.leftMargin = isUser ? dp(36) : 0;
            cp.rightMargin = isUser ? 0 : dp(20);
            card.setLayoutParams(cp);

            TextView tv = new TextView(this);
            tv.setText(txt);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(13.5f);
            tv.setTextIsSelectable(true);
            card.addView(tv);

            if (!isUser) {
                LinearLayout actRow = new LinearLayout(this);
                actRow.setOrientation(LinearLayout.HORIZONTAL);
                actRow.setPadding(0, dp(6), 0, 0);

                Button bSpeak = smallBtn("🔊 Audio", "#00F0FF", new View.OnClickListener() {
                    public void onClick(View v) { speak(txt); }
                });
                Button bCopy = smallBtn("📋 Copiar", "#FFD700", new View.OnClickListener() {
                    public void onClick(View v) { copyToClipboard(txt); }
                });
                actRow.addView(bSpeak);
                actRow.addView(bCopy);
                card.addView(actRow);
            }
            chatList.addView(card);
        }
        chatScroll.addView(chatList);
        box.addView(chatScroll);

        // Barra de entrada
        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);

        Button btnMic = smallBtn("🎙️", "#00FF88", new View.OnClickListener() {
            public void onClick(View v) { startVoiceInput(); }
        });

        activeChatInput = new EditText(this);
        activeChatInput.setHint("Habla con el Orquestador (:8888 ↔ :4250)...");
        activeChatInput.setHintTextColor(Color.parseColor("#778899"));
        activeChatInput.setTextColor(Color.WHITE);
        activeChatInput.setTextSize(13.5f);
        activeChatInput.setPadding(dp(10), dp(8), dp(10), dp(8));
        activeChatInput.setBackground(roundedBg(Color.parseColor("#121626"), Color.parseColor("#334155"), 10));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ip.leftMargin = dp(6);
        ip.rightMargin = dp(6);
        activeChatInput.setLayoutParams(ip);

        Button btnSend = smallBtn("Enviar ⚡", "#FFD700", new View.OnClickListener() {
            public void onClick(View v) { sendOrchestratorChat(); }
        });

        inputRow.addView(btnMic);
        inputRow.addView(activeChatInput);
        inputRow.addView(btnSend);
        box.addView(inputRow);

        contentContainer.addView(box);
        chatScroll.post(new Runnable() {
            public void run() { chatScroll.fullScroll(ScrollView.FOCUS_DOWN); }
        });
    }

    // ─── PESTAÑA 1: FUNCIÓN 3 (SUITE INGENIERÍA CLI & REPARACIÓN USB) ─────────
    private void buildTabFunc3Cli() {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(14));

        box.addView(sectionTitle("🛠️ FUNCIÓN 3: SUITE PRIVADA ANDROID CLI, GOOGLE STUDIO & ANTIGRAVITY"));

        final EditText etCmd = new EditText(this);
        etCmd.setHint("Comando CLI (ej: kdf-studio status, aapt2 version, adb devices -l)");
        etCmd.setText("kdf-studio status");
        etCmd.setTextColor(Color.WHITE);
        etCmd.setBackground(roundedBg(Color.parseColor("#121626"), Color.parseColor("#00F0FF"), 10));
        etCmd.setPadding(dp(10), dp(8), dp(10), dp(8));
        box.addView(etCmd);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setPadding(0, dp(8), 0, dp(8));

        row1.addView(actionButton("⚡ Ejecutar Studio CLI", "#FFD700", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    JSONObject p = new JSONObject();
                    p.put("tool", "kdf-studio-apk");
                    p.put("command", etCmd.getText().toString().trim());
                    callEndpoint("/api/v1/func3/studio-cli", "POST", p);
                } catch (Exception ignored) {}
            }
        }));

        row1.addView(actionButton("🔌 Diagnóstico USB Libre", "#00F0FF", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    JSONObject p = new JSONObject();
                    p.put("app_id", APP_ID);
                    p.put("operation", "hardware_diag");
                    callEndpoint("/api/v1/func3/usb-repair", "POST", p);
                } catch (Exception ignored) {}
            }
        }));
        box.addView(row1);

        // Botones rápidos de reparación USB Función 3
        String[][] ops = new String[][]{
            {"🔓 FRP Bypass Universal", "frp_bypass"},
            {"📡 Reparación Red / IMEI", "imei_network"},
            {"⚡ Qualcomm EDL 9008", "edl_flasher"},
            {"🔥 Flasheo Firmware / GSI", "flash_firmware"},
            {"🔓 Desbloqueo Bootloader", "bootloader_unlock"},
            {"🍎 Bypass iCloud / iOS", "icloud_ios_bypass"}
        };
        for (int i = 0; i < ops.length; i++) {
            final String label = ops[i][0];
            final String opCode = ops[i][1];
            box.addView(actionButton(label, "#9B4DFF", new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        JSONObject p = new JSONObject();
                        p.put("app_id", APP_ID);
                        p.put("operation", opCode);
                        callEndpoint("/api/v1/func3/usb-repair", "POST", p);
                    } catch (Exception ignored) {}
                }
            }));
        }

        tvConsoleOutput = createConsoleView();
        box.addView(tvConsoleOutput);
        sv.addView(box);
        contentContainer.addView(sv);
    }

    // ─── PESTAÑA 2: FUNCIÓN 4 (GITHUB, GOOGLE CLOUD & 5 CUENTAS AI STUDIO) ────
    private void buildTabFunc4Accounts() {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(14));

        box.addView(sectionTitle("☁️ FUNCIÓN 4: GITHUB, GOOGLE CLOUD Y 5 CUENTAS AI STUDIO"));

        box.addView(actionButton("📊 Consultar Estado de Cuentas y Llaves SSH (Función 4)", "#00FF88", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    JSONObject p = new JSONObject();
                    p.put("action", "status");
                    callEndpoint("/api/v1/func4/accounts", "POST", p);
                } catch (Exception ignored) {}
            }
        }));

        final String[] masterEmails = new String[]{
            "irwinkadafireynavillalon@gmail.com",
            "oraliamunoz36@gmail.com",
            "superluxmax@gmail.com",
            "elreykadafi@gmail.com",
            "secret901129@gmail.com"
        };
        for (int i = 0; i < masterEmails.length; i++) {
            final String em = masterEmails[i];
            box.addView(actionButton("👑 Vincular Cuenta Maestra: " + em, "#FFD700", new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        JSONObject p = new JSONObject();
                        p.put("email", em);
                        p.put("name", "Kadafi");
                        p.put("app_id", APP_ID);
                        callEndpoint("/api/v1/auth/google-link", "POST", p);
                    } catch (Exception ignored) {}
                }
            }));
        }

        tvConsoleOutput = createConsoleView();
        box.addView(tvConsoleOutput);
        sv.addView(box);
        contentContainer.addView(sv);
    }

    // ─── PESTAÑA 3: FUNCIONES 1, 2 Y 5 (PAGOS, LICENCIAS, IA Y CANDADOS) ──────
    private void buildTabFunc125() {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(14));

        box.addView(sectionTitle("💳 FUNCIÓN 1: AUTORIZAR PAGOS DE FOLIOS USB Y LICENCIAS"));

        final EditText etFolioOrApp = new EditText(this);
        etFolioOrApp.setHint("Folio USB (ej: KDF-REC-123456) o App (ej: kdf-mediastudio)");
        etFolioOrApp.setTextColor(Color.WHITE);
        etFolioOrApp.setBackground(roundedBg(Color.parseColor("#121626"), Color.parseColor("#FFD700"), 10));
        etFolioOrApp.setPadding(dp(10), dp(8), dp(10), dp(8));
        box.addView(etFolioOrApp);

        box.addView(actionButton("✅ Confirmar y Liberar Pago (Exclusivo Kadafi)", "#00FF88", new View.OnClickListener() {
            public void onClick(View v) {
                String val = etFolioOrApp.getText().toString().trim();
                if (TextUtils.isEmpty(val)) {
                    Toast.makeText(MainActivity.this, "Ingresa un Folio o ID de App", Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    JSONObject p = new JSONObject();
                    if (val.toUpperCase().startsWith("KDF-")) p.put("folio", val);
                    else p.put("app_id", val.toLowerCase());
                    callEndpoint("/api/v1/func1/confirm-payment", "POST", p);
                } catch (Exception ignored) {}
            }
        }));

        box.addView(actionButton("🏪 Ver Catálogo Público y Promociones (Función 1)", "#00F0FF", new View.OnClickListener() {
            public void onClick(View v) { callEndpoint("/api/v1/func1/catalog", "GET", null); }
        }));

        box.addView(actionButton("🧠 Probar Pasarela IA de Aplicaciones (Función 2)", "#9B4DFF", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    JSONObject p = new JSONObject();
                    p.put("app_id", APP_ID);
                    p.put("task_type", "master_verification");
                    p.put("prompt", "Verifica el enlace entre Función 2 y el puerto interno :4250");
                    callEndpoint("/api/v1/func2/ai-service", "POST", p);
                } catch (Exception ignored) {}
            }
        }));

        box.addView(actionButton("🔒 Auditar Candados, Versiones y AdGuard DNS (Función 5)", "#FFD700", new View.OnClickListener() {
            public void onClick(View v) { callEndpoint("/api/v1/func5/status", "GET", null); }
        }));

        tvConsoleOutput = createConsoleView();
        box.addView(tvConsoleOutput);
        sv.addView(box);
        contentContainer.addView(sv);
    }

    private TextView sectionTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor("#00F0FF"));
        tv.setTextSize(13f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(0, dp(4), 0, dp(8));
        return tv;
    }

    private Button smallBtn(String text, String hexColor, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(11.5f);
        b.setTextColor(Color.parseColor(hexColor));
        b.setBackground(roundedBg(Color.parseColor("#1A2138"), Color.parseColor(hexColor), 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        lp.rightMargin = dp(6);
        b.setLayoutParams(lp);
        b.setPadding(dp(10), 0, dp(10), 0);
        b.setOnClickListener(listener);
        return b;
    }

    private Button actionButton(String text, String borderHex, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(12.5f);
        b.setTextColor(Color.WHITE);
        b.setBackground(roundedBg(Color.parseColor("#161C30"), Color.parseColor(borderHex), 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        b.setLayoutParams(lp);
        b.setPadding(dp(12), dp(10), dp(12), dp(10));
        b.setOnClickListener(listener);
        return b;
    }

    private TextView createConsoleView() {
        TextView tv = new TextView(this);
        tv.setText("[Consola KDF-Studio]: Lista. Conectada a " + serverBaseUrl + " con Token Maestro.");
        tv.setTextColor(Color.parseColor("#00FF88"));
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setPadding(dp(12), dp(12), dp(12), dp(12));
        tv.setBackground(roundedBg(Color.parseColor("#04060A"), Color.parseColor("#00F0FF"), 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        tv.setLayoutParams(lp);
        tv.setTextIsSelectable(true);
        return tv;
    }

    private void copyToClipboard(String text) {
        ClipboardManager cb = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cb != null) {
            cb.setPrimaryClip(ClipData.newPlainText("KDF-Studio", text));
            Toast.makeText(this, "📋 Copiado al portapapeles", Toast.LENGTH_SHORT).show();
        }
    }

    private void startVoiceInput() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla con el Orquestador KDF-Studio...");
        try {
            startActivityForResult(intent, REQ_VOICE);
        } catch (Exception e) {
            Toast.makeText(this, "Reconocimiento de voz no disponible", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_VOICE && resultCode == RESULT_OK && data != null) {
            List<String> res = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (res != null && !res.isEmpty() && activeChatInput != null) {
                activeChatInput.setText(res.get(0));
                sendOrchestratorChat();
            }
        }
    }

    private void showServerDialog() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("⚡ Configurar Servidor (:8888)");
        final EditText input = new EditText(this);
        input.setText(serverBaseUrl);
        b.setView(input);
        b.setPositiveButton("Guardar", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                String u = input.getText().toString().trim();
                if (!TextUtils.isEmpty(u)) {
                    if (!u.startsWith("http")) u = "http://" + u;
                    serverBaseUrl = u;
                    prefs.edit().putString("server_url", u).apply();
                    autoDetectServer();
                }
            }
        });
        b.setNeutralButton("Auto-Detectar", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                prefs.edit().remove("server_url").apply();
                autoDetectServer();
            }
        });
        b.show();
    }

    private void autoDetectServer() {
        new Thread(new Runnable() {
            public void run() {
                String[] urls = new String[]{
                    "http://127.0.0.1:8888",
                    serverBaseUrl,
                    "http://192.168.100.17:8888",
                    "http://10.88.0.1:8888",
                    "http://192.168.43.1:8888"
                };
                String found = null;
                for (int i = 0; i < urls.length; i++) {
                    if (pingHealth(urls[i] + "/health")) {
                        found = urls[i];
                        break;
                    }
                }
                final String winner = found;
                mainHandler.post(new Runnable() {
                    public void run() {
                        if (winner != null) {
                            serverBaseUrl = winner;
                            tvStatusBadge.setText("🟢 " + winner.replace("http://", ""));
                            tvStatusBadge.setTextColor(Color.parseColor("#00FF88"));
                        } else {
                            tvStatusBadge.setText("🔴 Sin conexión :8888");
                            tvStatusBadge.setTextColor(Color.parseColor("#FF5555"));
                        }
                    }
                });
            }
        }).start();
    }

    private boolean pingHealth(String u) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
            c.setConnectTimeout(2000);
            c.setReadTimeout(2000);
            int code = c.getResponseCode();
            c.disconnect();
            return code == 200;
        } catch (Exception e) {
            return false;
        }
    }

    private void switchModelOn4250(final String modelId) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject p = new JSONObject();
                    p.put("action", "set_active");
                    p.put("model_id", modelId);
                    final String resp = httpCall(serverBaseUrl + "/api/orchestrator/models", "POST", p.toString());
                    mainHandler.post(new Runnable() {
                        public void run() {
                            activeModel4250 = modelId;
                            tvModelBadge.setText("Orquestador :4250 • Modelo: " + activeModel4250 + " • AdGuard DNS Activo");
                            Toast.makeText(MainActivity.this, "✅ Modelo en :4250 cambiado a " + modelId, Toast.LENGTH_SHORT).show();
                            if (currentTab == 0) renderTab(0);
                        }
                    });
                } catch (Exception ignored) {}
            }
        }).start();
    }

    private void sendOrchestratorChat() {
        if (activeChatInput == null) return;
        final String prompt = activeChatInput.getText().toString().trim();
        if (TextUtils.isEmpty(prompt)) return;
        activeChatInput.setText("");

        chatMessages.add(new String[]{"user", prompt});
        renderTab(0);

        new Thread(new Runnable() {
            public void run() {
                String replyText = null;
                try {
                    JSONObject body = new JSONObject();
                    body.put("app_id", APP_ID);
                    body.put("kdf_token", MASTER_TOKEN);
                    body.put("prompt", prompt);
                    String raw = httpCall(serverBaseUrl + "/api/orchestrator/chat", "POST", body.toString());
                    if (raw != null) {
                        JSONObject j = new JSONObject(raw);
                        replyText = j.optString("response", j.optString("reply", raw));
                        String mUsed = j.optString("model_used_on_4250", "");
                        if (!TextUtils.isEmpty(mUsed)) activeModel4250 = mUsed;
                    }
                } catch (Exception ignored) {}

                final String finalReply = replyText != null ? replyText : "⚠️ No se pudo conectar con el Orquestador en " + serverBaseUrl;
                mainHandler.post(new Runnable() {
                    public void run() {
                        chatMessages.add(new String[]{"bot", finalReply});
                        tvModelBadge.setText("Orquestador :4250 • Modelo: " + activeModel4250 + " • AdGuard DNS Activo");
                        if (currentTab == 0) renderTab(0);
                        if (autoTts) speak(finalReply);
                    }
                });
            }
        }).start();
    }

    private void callEndpoint(final String path, final String method, final JSONObject payload) {
        if (tvConsoleOutput != null) {
            tvConsoleOutput.setText("⚡ Ejecutando " + path + " en " + serverBaseUrl + "...");
        }
        new Thread(new Runnable() {
            public void run() {
                final String raw = httpCall(serverBaseUrl + path, method, payload != null ? payload.toString() : null);
                mainHandler.post(new Runnable() {
                    public void run() {
                        if (tvConsoleOutput != null) {
                            try {
                                if (raw != null) {
                                    JSONObject j = new JSONObject(raw);
                                    tvConsoleOutput.setText(j.toString(2));
                                } else {
                                    tvConsoleOutput.setText("⚠️ Sin respuesta desde " + serverBaseUrl + path);
                                }
                            } catch (Exception e) {
                                tvConsoleOutput.setText(raw != null ? raw : "Error");
                            }
                        }
                    }
                });
            }
        }).start();
    }

    private String httpCall(String fullUrl, String method, String jsonBody) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(fullUrl).openConnection();
            conn.setRequestMethod(method);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("X-KDF-App", APP_ID);
            conn.setRequestProperty("X-KDF-Token", MASTER_TOKEN);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(25000);
            if ("POST".equals(method) && jsonBody != null) {
                conn.setDoOutput(true);
                OutputStream os = conn.getOutputStream();
                os.write(jsonBody.getBytes("UTF-8"));
                os.close();
            }
            InputStreamReader isr = new InputStreamReader(
                conn.getResponseCode() < 400 ? conn.getInputStream() : conn.getErrorStream(), "UTF-8");
            BufferedReader br = new BufferedReader(isr);
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append("\n");
            br.close();
            conn.disconnect();
            return sb.toString().trim();
        } catch (Exception e) {
            return null;
        }
    }
}
EOF

echo "[1/5] Compilando recursos con aapt2..."
aapt2 compile --dir "$BUILD_DIR/res" -o "$BUILD_DIR/build/resources.zip"

echo "[2/5] Enlazando APK con aapt2 link..."
aapt2 link -I "$FRAMEWORK_RES" \
    --manifest "$BUILD_DIR/AndroidManifest.xml" \
    --java "$BUILD_DIR/src" \
    -o "$BUILD_DIR/build/app.apk.unaligned" \
    "$BUILD_DIR/build/resources.zip" \
    --auto-add-overlay

echo "[3/5] Compilando código Java con javac..."
find "$BUILD_DIR/src" -name "*.java" > "$BUILD_DIR/build/sources.txt"
javac --release 8 -d "$BUILD_DIR/build/obj" -cp "$ANDROID_JAR" @"$BUILD_DIR/build/sources.txt"

echo "[4/5] Generando classes.dex con dx..."
dx --dex --output="$BUILD_DIR/build/classes.dex" "$BUILD_DIR/build/obj"
cd "$BUILD_DIR/build"
zip -u app.apk.unaligned classes.dex

echo "[5/5] Alineando y firmando KDF-Studio.apk..."
zipalign -f -p 4 app.apk.unaligned app.apk.aligned

OUT_APK="/data/data/com.termux/files/home/Enpresa-O/02_Aplicaciones_APK/KDF-Studio.apk"
apksigner sign \
    --ks "$KEYSTORE" \
    --ks-key-alias kdf_nexus \
    --ks-pass pass:kdfnexus2026 \
    --key-pass pass:kdfnexus2026 \
    --out "$OUT_APK" \
    app.apk.aligned

cp -f "$OUT_APK" "/data/data/com.termux/files/home/Enpresa-O/KDF-STUDIO/02_Aplicaciones/KDF-Studio.apk"
ls -lh "$OUT_APK"
