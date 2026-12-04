package com.kdf.nexus;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.text.TextUtils;
import android.util.Base64;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Super LuX AO (Arquitecto Orquestado)
 * Fusión Maestra:
 * - Fase 1: KDF-Tools (Laboratorio USB) + KDF-Studio (Workspace & Editor de Código)
 * - Fase 2: Super LuX AO Server + KDF-Nexus + KDF-MediaStudio como Pantalla Principal y Chatbot Orquestador
 */
public class MainActivity extends Activity {

    private static final String PREFS_NAME = "super_lux_ao_prefs";
    private static final String PREF_HISTORY = "chat_history";
    private static final String PREF_AUTO_TTS = "pref_auto_tts";
    private static final String CHANNEL_ID = "super_lux_ao_channel";
    private static final String MASTER_TOKEN = "KDF-MASTER-KADAFI-2026";
    private static final String APP_ID = "super-lux-ao";

    private static final int REQ_VOICE = 101;
    private static final int REQ_PERMS = 102;
    private static final int REQ_FILE  = 103;

    private LinearLayout rootLayout;
    private TextView tvStatusBanner;
    private Button btnStudioLeft, btnServerCenter, btnToolsRight;

    // Selector de Pestañas Principales (Tab 0: Chatbot AO, Tab 1: KDF-Tools, Tab 2: KDF-Studio, Tab 3: Servidor/Termux)
    private int currentTab = 0;
    private LinearLayout tabChatContainer;
    private LinearLayout tabToolsContainer;
    private LinearLayout tabStudioContainer;
    private LinearLayout tabServerContainer;
    private Button btnTabChat, btnTabTools, btnTabStudio, btnTabServer;

    // Componentes del Chatbot (Pantalla Principal)
    private ScrollView scrollChat;
    private LinearLayout chatContainer;
    private EditText etInput;
    private LinearLayout layoutAttachment;
    private TextView tvAttachmentBadge;
    private HorizontalScrollView mediaScroll;
    private LinearLayout inputBar;

    // Componentes de KDF-Tools (Laboratorio USB)
    private TextView tvToolsSelectedDevice;
    private TextView tvToolsLogs;
    private ScrollView scrollToolsLogs;
    private String selectedCategory = "smartphones";
    private String selectedBrand = "Motorola Moto G / Edge";
    private String selectedProcessor = "MediaTek Helio G85 / Dimensity";

    // Componentes de KDF-Studio (Workspace & Editor de Código)
    private EditText etStudioFilePath;
    private EditText etStudioCodeEditor;
    private TextView tvStudioConsole;
    private ScrollView scrollStudioConsole;

    // Componentes de Servidor & Termux
    private TextView tvServerStatusInfo;
    private TextView tvTermuxConsole;
    private ScrollView scrollTermuxConsole;

    // Estado general
    private Handler mainHandler;
    private SharedPreferences prefs;
    private TextToSpeech tts;
    private boolean autoTts = true;
    private String activeModel4250 = "qwen2.5-1.5b";
    private String serverBaseUrl = "http://127.0.0.1:8888";
    private String activeMediaMode = "auto";

    // Archivo adjunto (Base64)
    private String selectedFileBase64 = null;
    private String selectedFileName = null;
    private String selectedFileType = null;
    private long selectedFileSize = 0L;

    // Historial
    private JSONArray chatHistory = new JSONArray();
    private View bubblePensando = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mainHandler = new Handler(Looper.getMainLooper());
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        autoTts = prefs.getBoolean(PREF_AUTO_TTS, true);
        serverBaseUrl = prefs.getString("custom_server_url", "http://127.0.0.1:8888");

        crearCanalNotificaciones();
        initTTS();
        cargarHistorial();

        buildMasterInterface();
        setContentView(rootLayout);

        solicitarPermisos();
        verificarServidor();
    }

    // ─── CONSTRUCCIÓN DE LA INTERFAZ MAESTRA UNIFICADA ─────────────────────────
    private void buildMasterInterface() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(Color.parseColor("#07090F"));

        // 1. BARRA SUPERIOR CON 3 MENÚS DESPLEGABLES 3D
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(8), dp(8), dp(8), dp(6));
        topBar.setBackgroundColor(Color.parseColor("#101422"));

        btnStudioLeft = new Button(this);
        btnStudioLeft.setText("☰ KDF-Studio ▾");
        btnStudioLeft.setAllCaps(false);
        btnStudioLeft.setTextSize(11f);
        btnStudioLeft.setTypeface(null, Typeface.BOLD);
        btnStudioLeft.setTextColor(Color.parseColor("#FFD700"));
        btnStudioLeft.setBackground(bgRounded(Color.parseColor("#1D1836"), Color.parseColor("#9B4DFF"), 10));
        LinearLayout.LayoutParams lpLeft = new LinearLayout.LayoutParams(0, dp(38), 1f);
        lpLeft.rightMargin = dp(4);
        btnStudioLeft.setLayoutParams(lpLeft);
        btnStudioLeft.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mostrarMenuDesplegableStudio(v); }
        });

        btnServerCenter = new Button(this);
        btnServerCenter.setText("⚡ Super LuX AO ▾");
        btnServerCenter.setAllCaps(false);
        btnServerCenter.setTextSize(11f);
        btnServerCenter.setTypeface(null, Typeface.BOLD);
        btnServerCenter.setTextColor(Color.parseColor("#00F0FF"));
        btnServerCenter.setBackground(bgRounded(Color.parseColor("#122238"), Color.parseColor("#00F0FF"), 10));
        LinearLayout.LayoutParams lpCenter = new LinearLayout.LayoutParams(0, dp(38), 1.15f);
        lpCenter.rightMargin = dp(4);
        btnServerCenter.setLayoutParams(lpCenter);
        btnServerCenter.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mostrarMenuDesplegableServidor(v); }
        });

        btnToolsRight = new Button(this);
        btnToolsRight.setText("🛠️ KDF-Tools ▾");
        btnToolsRight.setAllCaps(false);
        btnToolsRight.setTextSize(11f);
        btnToolsRight.setTypeface(null, Typeface.BOLD);
        btnToolsRight.setTextColor(Color.parseColor("#00FF88"));
        btnToolsRight.setBackground(bgRounded(Color.parseColor("#132824"), Color.parseColor("#00FF88"), 10));
        LinearLayout.LayoutParams lpRight = new LinearLayout.LayoutParams(0, dp(38), 1f);
        btnToolsRight.setLayoutParams(lpRight);
        btnToolsRight.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mostrarMenuDesplegableTools(v); }
        });

        topBar.addView(btnStudioLeft);
        topBar.addView(btnServerCenter);
        topBar.addView(btnToolsRight);
        rootLayout.addView(topBar);

        // 2. SELECTOR DE PESTAÑAS 3D (Chatbot Principal / Lab USB / Studio / Servidor)
        HorizontalScrollView tabScroll = new HorizontalScrollView(this);
        tabScroll.setBackgroundColor(Color.parseColor("#0A0D16"));
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabRow.setPadding(dp(6), dp(4), dp(6), dp(4));

        btnTabChat = crearBotonTab("💬 Chatbot AO", true);
        btnTabTools = crearBotonTab("🛠️ Lab USB (Tools)", false);
        btnTabStudio = crearBotonTab("📂 Studio & Código", false);
        btnTabServer = crearBotonTab("🐧 Servidor & Termux", false);

        btnTabChat.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { seleccionarPestaña(0); } });
        btnTabTools.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { seleccionarPestaña(1); } });
        btnTabStudio.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { seleccionarPestaña(2); } });
        btnTabServer.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { seleccionarPestaña(3); } });

        tabRow.addView(btnTabChat);
        tabRow.addView(btnTabTools);
        tabRow.addView(btnTabStudio);
        tabRow.addView(btnTabServer);
        tabScroll.addView(tabRow);
        rootLayout.addView(tabScroll);

        // 3. CINTA DE ESTADO EN VIVO
        tvStatusBanner = new TextView(this);
        tvStatusBanner.setText("● Conectando a Servidor :8888 y Orquestador :4250...");
        tvStatusBanner.setTextColor(Color.parseColor("#A5B4FC"));
        tvStatusBanner.setTextSize(10.5f);
        tvStatusBanner.setGravity(Gravity.CENTER);
        tvStatusBanner.setPadding(dp(8), dp(3), dp(8), dp(3));
        tvStatusBanner.setBackgroundColor(Color.parseColor("#0B0E18"));
        rootLayout.addView(tvStatusBanner);

        // 4. CONTENEDOR MAESTRO DE VISTAS
        LinearLayout masterContent = new LinearLayout(this);
        masterContent.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mcParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        masterContent.setLayoutParams(mcParams);

        // Construir cada una de las 4 vistas
        buildTabChat(masterContent);
        buildTabTools(masterContent);
        buildTabStudio(masterContent);
        buildTabServer(masterContent);

        rootLayout.addView(masterContent);

        // 5. INICIALIZAR EN PESTAÑA 0 (CHATBOT ORQUESTADOR)
        seleccionarPestaña(0);
    }

    private Button crearBotonTab(String texto, boolean seleccionado) {
        Button b = new Button(this);
        b.setText(texto);
        b.setAllCaps(false);
        b.setTextSize(11f);
        b.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
        lp.rightMargin = dp(6);
        b.setLayoutParams(lp);
        b.setPadding(dp(12), 0, dp(12), 0);
        estilizarBotonTab(b, seleccionado);
        return b;
    }

    private void estilizarBotonTab(Button b, boolean seleccionado) {
        if (seleccionado) {
            b.setTextColor(Color.BLACK);
            b.setBackground(bgRounded(Color.parseColor("#00F0FF"), Color.parseColor("#FFD700"), 8));
        } else {
            b.setTextColor(Color.parseColor("#94A3B8"));
            b.setBackground(bgRounded(Color.parseColor("#151A2C"), Color.parseColor("#334155"), 8));
        }
    }

    public void seleccionarPestaña(int tab) {
        currentTab = tab;
        tabChatContainer.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        tabToolsContainer.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        tabStudioContainer.setVisibility(tab == 2 ? View.VISIBLE : View.GONE);
        tabServerContainer.setVisibility(tab == 3 ? View.VISIBLE : View.GONE);

        estilizarBotonTab(btnTabChat, tab == 0);
        estilizarBotonTab(btnTabTools, tab == 1);
        estilizarBotonTab(btnTabStudio, tab == 2);
        estilizarBotonTab(btnTabServer, tab == 3);
    }

    // ─── PESTAÑA 0: CHATBOT SUPER LUX AO (PANTALLA PRINCIPAL) ───────────────────
    private void buildTabChat(LinearLayout parent) {
        tabChatContainer = new LinearLayout(this);
        tabChatContainer.setOrientation(LinearLayout.VERTICAL);
        tabChatContainer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        scrollChat = new ScrollView(this);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollChat.setLayoutParams(scrollParams);
        scrollChat.setPadding(dp(10), dp(6), dp(10), dp(6));

        chatContainer = new LinearLayout(this);
        chatContainer.setOrientation(LinearLayout.VERTICAL);
        scrollChat.addView(chatContainer);
        tabChatContainer.addView(scrollChat);

        // Barra rápida de modos KDF-MediaStudio
        mediaScroll = new HorizontalScrollView(this);
        mediaScroll.setBackgroundColor(Color.parseColor("#0D111D"));
        LinearLayout mediaRow = new LinearLayout(this);
        mediaRow.setOrientation(LinearLayout.HORIZONTAL);
        mediaRow.setPadding(dp(8), dp(4), dp(8), dp(4));

        final String[][] mediaModes = new String[][]{
            {"💬 Chat / Auto", "auto"},
            {"✨ Crear Imagen 8K", "create_image"},
            {"🎬 Crear Video MP4", "create_video"},
            {"🔍 Mejorar Calidad 4K", "enhance_4k"},
            {"🎨 Restaurar / Color", "restore_old"},
            {"👕 Cambiar Ropa", "clothing_swap"},
            {"🐧 Auto-Setup Termux", "termux_setup"}
        };
        for (int i = 0; i < mediaModes.length; i++) {
            final String label = mediaModes[i][0];
            final String modeKey = mediaModes[i][1];
            Button mb = new Button(this);
            mb.setText(label);
            mb.setAllCaps(false);
            mb.setTextSize(10.5f);
            mb.setTextColor(Color.WHITE);
            mb.setBackground(bgRounded(Color.parseColor("#181F34"), Color.parseColor("#9B4DFF"), 8));
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            mlp.rightMargin = dp(6);
            mb.setLayoutParams(mlp);
            mb.setPadding(dp(10), 0, dp(10), 0);
            mb.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if ("termux_setup".equals(modeKey)) {
                        mostrarDialogoTermuxAutoSetup();
                        return;
                    }
                    activeMediaMode = modeKey;
                    Toast.makeText(MainActivity.this, "🎨 Modo MediaStudio: " + label, Toast.LENGTH_SHORT).show();
                }
            });
            mediaRow.addView(mb);
        }
        mediaScroll.addView(mediaRow);
        tabChatContainer.addView(mediaScroll);

        // Insignia de archivo adjunto
        layoutAttachment = new LinearLayout(this);
        layoutAttachment.setOrientation(LinearLayout.HORIZONTAL);
        layoutAttachment.setGravity(Gravity.CENTER_VERTICAL);
        layoutAttachment.setPadding(dp(10), dp(4), dp(10), dp(4));
        layoutAttachment.setBackgroundColor(Color.parseColor("#192138"));
        layoutAttachment.setVisibility(View.GONE);

        tvAttachmentBadge = new TextView(this);
        tvAttachmentBadge.setTextColor(Color.parseColor("#00FF88"));
        tvAttachmentBadge.setTextSize(11.5f);
        LinearLayout.LayoutParams attLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tvAttachmentBadge.setLayoutParams(attLp);

        Button btnRemoveAttachment = new Button(this);
        btnRemoveAttachment.setText("✖");
        btnRemoveAttachment.setTextColor(Color.parseColor("#FF5555"));
        btnRemoveAttachment.setBackgroundColor(Color.TRANSPARENT);
        btnRemoveAttachment.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { limpiarArchivoAdjunto(); }
        });

        layoutAttachment.addView(tvAttachmentBadge);
        layoutAttachment.addView(btnRemoveAttachment);
        tabChatContainer.addView(layoutAttachment);

        // Barra inferior de entrada multimodal (📎 + 🎙️ + EditText + ⚡)
        inputBar = new LinearLayout(this);
        inputBar.setOrientation(LinearLayout.HORIZONTAL);
        inputBar.setGravity(Gravity.CENTER_VERTICAL);
        inputBar.setPadding(dp(8), dp(6), dp(8), dp(8));
        inputBar.setBackgroundColor(Color.parseColor("#101422"));

        Button btnAttach = new Button(this);
        btnAttach.setText("📎");
        btnAttach.setTextSize(15f);
        btnAttach.setBackground(bgRounded(Color.parseColor("#1B243B"), Color.parseColor("#00F0FF"), 10));
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(dp(40), dp(40));
        b1.rightMargin = dp(6);
        btnAttach.setLayoutParams(b1);
        btnAttach.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { seleccionarArchivo(); }
        });

        Button btnVoice = new Button(this);
        btnVoice.setText("🎙️");
        btnVoice.setTextSize(15f);
        btnVoice.setBackground(bgRounded(Color.parseColor("#1B243B"), Color.parseColor("#00FF88"), 10));
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(dp(40), dp(40));
        b2.rightMargin = dp(6);
        btnVoice.setLayoutParams(b2);
        btnVoice.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { iniciarVoz(); }
        });

        etInput = new EditText(this);
        etInput.setHint("Ordena al Agente, edita foto/video o controla Termux...");
        etInput.setHintTextColor(Color.parseColor("#78849E"));
        etInput.setTextColor(Color.WHITE);
        etInput.setTextSize(13f);
        etInput.setPadding(dp(12), dp(8), dp(12), dp(8));
        etInput.setBackground(bgRounded(Color.parseColor("#0B0E17"), Color.parseColor("#334155"), 12));
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        etLp.rightMargin = dp(6);
        etInput.setLayoutParams(etLp);

        Button btnSend = new Button(this);
        btnSend.setText("⚡");
        btnSend.setTextSize(16f);
        btnSend.setTextColor(Color.BLACK);
        btnSend.setBackground(bgRounded(Color.parseColor("#FFD700"), Color.parseColor("#00F0FF"), 10));
        LinearLayout.LayoutParams b3 = new LinearLayout.LayoutParams(dp(44), dp(40));
        btnSend.setLayoutParams(b3);
        btnSend.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { enviarMensaje(); }
        });

        inputBar.addView(btnAttach);
        inputBar.addView(btnVoice);
        inputBar.addView(etInput);
        inputBar.addView(btnSend);
        tabChatContainer.addView(inputBar);

        parent.addView(tabChatContainer);
    }

    // ─── PESTAÑA 1: KDF-TOOLS (LABORATORIO USB INTEGRAL) ──────────────────────
    private void buildTabTabToolsContent(LinearLayout content) {
        // Tarjeta de Dispositivo Seleccionado
        LinearLayout cardDevice = new LinearLayout(this);
        cardDevice.setOrientation(LinearLayout.VERTICAL);
        cardDevice.setPadding(dp(12), dp(10), dp(12), dp(10));
        cardDevice.setBackground(bgRounded(Color.parseColor("#111827"), Color.parseColor("#00FF88"), 12));

        TextView tvTitleDev = new TextView(this);
        tvTitleDev.setText("📱 DISPOSITIVO OBJETIVO USB");
        tvTitleDev.setTextColor(Color.parseColor("#00FF88"));
        tvTitleDev.setTextSize(11f);
        tvTitleDev.setTypeface(null, Typeface.BOLD);

        tvToolsSelectedDevice = new TextView(this);
        tvToolsSelectedDevice.setText("Categoría: " + selectedCategory + "\nMarca: " + selectedBrand + "\nChip: " + selectedProcessor);
        tvToolsSelectedDevice.setTextColor(Color.WHITE);
        tvToolsSelectedDevice.setTextSize(12.5f);
        tvToolsSelectedDevice.setPadding(0, dp(4), 0, dp(4));

        Button btnChangeDevice = new Button(this);
        btnChangeDevice.setText("⚙️ Cambiar Marca / Procesador / Tipo");
        btnChangeDevice.setAllCaps(false);
        btnChangeDevice.setTextSize(11f);
        btnChangeDevice.setTextColor(Color.BLACK);
        btnChangeDevice.setBackground(bgRounded(Color.parseColor("#00FF88"), Color.parseColor("#FFD700"), 8));
        btnChangeDevice.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mostrarDialogoSelectorDispositivo(); }
        });

        cardDevice.addView(tvTitleDev);
        cardDevice.addView(tvToolsSelectedDevice);
        cardDevice.addView(btnChangeDevice);
        content.addView(cardDevice);

        // Botones de Operaciones USB
        TextView tvOpHeader = new TextView(this);
        tvOpHeader.setText("⚡ OPERACIONES DIRECTAS POR USB (FUNCIÓN 1 & 3):");
        tvOpHeader.setTextColor(Color.parseColor("#FFD700"));
        tvOpHeader.setTextSize(12f);
        tvOpHeader.setTypeface(null, Typeface.BOLD);
        tvOpHeader.setPadding(0, dp(14), 0, dp(6));
        content.addView(tvOpHeader);

        final String[][] ops = new String[][]{
            {"🔍 Diagnóstico USB Completo (lsusb / adb / fastboot)", "usb_diag"},
            {"🔓 Bypass FRP Universal (Cuenta Google)", "frp_bypass"},
            {"📡 Reparación de Red / IMEI / NVRAM", "imei_network"},
            {"🛡️ Desbloqueo PayJoy / MDM Lock", "payjoy_mdm_unlock"},
            {"🍎 Bypass iCloud / iOS USB", "icloud_ios_bypass"},
            {"⚡ Qualcomm EDL 9008 Sahara Flasher", "edl_flasher"},
            {"🔥 Flasheo de Firmware / GSI AOSP", "flash_firmware"},
            {"🔓 Desbloqueo de Bootloader", "bootloader_unlock"},
            {"🧹 Limpiar Memoria y Particiones Caché", "clean_memory"},
            {"🛡️ Activar Modo Seguro USB", "enter_safe_mode"}
        };

        for (int i = 0; i < ops.length; i++) {
            final String label = ops[i][0];
            final String opKey = ops[i][1];
            Button ob = new Button(this);
            ob.setText(label);
            ob.setAllCaps(false);
            ob.setTextSize(11.5f);
            ob.setTextColor(Color.WHITE);
            ob.setBackground(bgRounded(Color.parseColor("#151D30"), Color.parseColor("#00E5FF"), 8));
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
            olp.topMargin = dp(5);
            ob.setLayoutParams(olp);
            ob.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if ("usb_diag".equals(opKey)) {
                        ejecutarDiagnosticoUsbFunc1();
                    } else {
                        ejecutarReparacionUsbFunc3(opKey, label);
                    }
                }
            });
            content.addView(ob);
        }

        // Terminal de Auditoría y Logs USB
        TextView tvLogHeader = new TextView(this);
        tvLogHeader.setText("📟 REGISTRO Y CONSOLA DE AUDITORÍA USB:");
        tvLogHeader.setTextColor(Color.parseColor("#00FF88"));
        tvLogHeader.setTextSize(12f);
        tvLogHeader.setTypeface(null, Typeface.BOLD);
        tvLogHeader.setPadding(0, dp(14), 0, dp(4));
        content.addView(tvLogHeader);

        scrollToolsLogs = new ScrollView(this);
        scrollToolsLogs.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(180)));
        scrollToolsLogs.setBackground(bgRounded(Color.parseColor("#050811"), Color.parseColor("#1E293B"), 8));
        scrollToolsLogs.setPadding(dp(8), dp(8), dp(8), dp(8));

        tvToolsLogs = new TextView(this);
        tvToolsLogs.setText("[$] Laboratorio USB KDF-Tools listo. Conecta un dispositivo por cable OTG.");
        tvToolsLogs.setTextColor(Color.parseColor("#10B981"));
        tvToolsLogs.setTextSize(11f);
        tvToolsLogs.setTypeface(Typeface.MONOSPACE);
        scrollToolsLogs.addView(tvToolsLogs);
        content.addView(scrollToolsLogs);

        // Botones de Copiar y Limpiar Logs
        LinearLayout logBtnRow = new LinearLayout(this);
        logBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        logBtnRow.setPadding(0, dp(6), 0, dp(16));

        Button btnCopyLog = new Button(this);
        btnCopyLog.setText("📋 Copiar Logs");
        btnCopyLog.setAllCaps(false);
        btnCopyLog.setTextColor(Color.CYAN);
        btnCopyLog.setBackgroundColor(Color.TRANSPARENT);
        btnCopyLog.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { copiarTexto(tvToolsLogs.getText().toString()); }
        });

        Button btnClearLog = new Button(this);
        btnClearLog.setText("🧹 Limpiar");
        btnClearLog.setAllCaps(false);
        btnClearLog.setTextColor(Color.parseColor("#FF5555"));
        btnClearLog.setBackgroundColor(Color.TRANSPARENT);
        btnClearLog.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { tvToolsLogs.setText("[$] Consola de auditoría reiniciada."); }
        });

        logBtnRow.addView(btnCopyLog);
        logBtnRow.addView(btnClearLog);
        content.addView(logBtnRow);
    }

    private void buildTabTools(LinearLayout parent) {
        tabToolsContainer = new LinearLayout(this);
        tabToolsContainer.setOrientation(LinearLayout.VERTICAL);
        tabToolsContainer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView scrollTools = new ScrollView(this);
        scrollTools.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        scrollTools.setPadding(dp(12), dp(8), dp(12), dp(8));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        buildTabTabToolsContent(content);
        scrollTools.addView(content);

        tabToolsContainer.addView(scrollTools);
        parent.addView(tabToolsContainer);
    }

    private void mostrarDialogoSelectorDispositivo() {
        final String[] brands = new String[]{
            "Motorola Moto G / Edge (Qualcomm / MediaTek)",
            "Samsung Galaxy (Exynos / Snapdragon)",
            "Xiaomi / Redmi / POCO",
            "Apple iPhone / iPad (iOS)",
            "Google Pixel (Tensor)",
            "Smart TV / Android Box / Wearable / Automotriz"
        };
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("📱 Seleccionar Tipo de Dispositivo");
        b.setItems(brands, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int which) {
                selectedBrand = brands[which];
                tvToolsSelectedDevice.setText("Categoría: " + selectedCategory + "\nMarca: " + selectedBrand + "\nChip: " + selectedProcessor);
                appendToolsLog("Configuración de dispositivo actualizada: " + selectedBrand);
            }
        });
        b.show();
    }

    private void appendToolsLog(String msg) {
        String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        String entry = "\n[" + ts + "] " + msg;
        if (tvToolsLogs != null) {
            tvToolsLogs.append(entry);
            if (scrollToolsLogs != null) {
                scrollToolsLogs.post(new Runnable() {
                    public void run() { scrollToolsLogs.fullScroll(ScrollView.FOCUS_DOWN); }
                });
            }
        }
    }

    // ─── PESTAÑA 2: KDF-STUDIO (WORKSPACE & EDITOR DE CÓDIGO) ───────────────────
    private void buildTabStudio(LinearLayout parent) {
        tabStudioContainer = new LinearLayout(this);
        tabStudioContainer.setOrientation(LinearLayout.VERTICAL);
        tabStudioContainer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        tabStudioContainer.setPadding(dp(10), dp(6), dp(10), dp(8));

        // Selector rápido de archivos de proyecto
        HorizontalScrollView hScrollFiles = new HorizontalScrollView(this);
        LinearLayout filesRow = new LinearLayout(this);
        filesRow.setOrientation(LinearLayout.HORIZONTAL);
        filesRow.setPadding(0, 0, 0, dp(6));

        final String[][] archivosRapidos = new String[][]{
            {"📄 app.py (:8888)", "/data/data/com.termux/files/home/servidor_eterno/app.py"},
            {"📄 kdf_orchestrator_core.py", "/data/data/com.termux/files/home/servidor_eterno/kdf_orchestrator_core.py"},
            {"⚙️ .env (:4250)", "/data/data/com.termux/files/home/.kdf-studio/.env"},
            {"🔑 kdf_app_licenses.json", "/data/data/com.termux/files/home/Enpresa-O/05_Boveda_y_Documentacion/KDF_CONFIG_VAULT/kdf_app_licenses.json"},
            {"📱 MainActivity.java", "/data/data/com.termux/files/home/Enpresa-O/01_IA_Internas/KDF_AI_Studio_Suite/kdf_nexus/src/com/kdf/nexus/MainActivity.java"},
            {"🛠️ build_kdf_nexus.sh", "/data/data/com.termux/files/home/Enpresa-O/01_IA_Internas/KDF_AI_Studio_Suite/build_kdf_nexus.sh"}
        };

        for (int i = 0; i < archivosRapidos.length; i++) {
            final String label = archivosRapidos[i][0];
            final String path = archivosRapidos[i][1];
            Button fb = new Button(this);
            fb.setText(label);
            fb.setAllCaps(false);
            fb.setTextSize(10.5f);
            fb.setTextColor(Color.WHITE);
            fb.setBackground(bgRounded(Color.parseColor("#1A2035"), Color.parseColor("#9B4DFF"), 6));
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            flp.rightMargin = dp(4);
            fb.setLayoutParams(flp);
            fb.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { cargarArchivoEnEditorStudio(path); }
            });
            filesRow.addView(fb);
        }
        hScrollFiles.addView(filesRow);
        tabStudioContainer.addView(hScrollFiles);

        // Barra con ruta de archivo + botón Recargar
        LinearLayout pathRow = new LinearLayout(this);
        pathRow.setOrientation(LinearLayout.HORIZONTAL);
        pathRow.setGravity(Gravity.CENTER_VERTICAL);
        pathRow.setPadding(0, dp(4), 0, dp(4));

        etStudioFilePath = new EditText(this);
        etStudioFilePath.setText("/data/data/com.termux/files/home/servidor_eterno/app.py");
        etStudioFilePath.setTextColor(Color.parseColor("#FFD700"));
        etStudioFilePath.setTextSize(11.5f);
        etStudioFilePath.setTypeface(Typeface.MONOSPACE);
        etStudioFilePath.setBackground(bgRounded(Color.parseColor("#0C0F1D"), Color.parseColor("#334155"), 6));
        etStudioFilePath.setPadding(dp(8), dp(4), dp(8), dp(4));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        pLp.rightMargin = dp(6);
        etStudioFilePath.setLayoutParams(pLp);

        Button btnLoadFile = new Button(this);
        btnLoadFile.setText("📂 Cargar");
        btnLoadFile.setAllCaps(false);
        btnLoadFile.setTextSize(11f);
        btnLoadFile.setTextColor(Color.BLACK);
        btnLoadFile.setBackground(bgRounded(Color.parseColor("#00E5FF"), Color.parseColor("#FFD700"), 6));
        btnLoadFile.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(32)));
        btnLoadFile.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { cargarArchivoEnEditorStudio(etStudioFilePath.getText().toString().trim()); }
        });

        pathRow.addView(etStudioFilePath);
        pathRow.addView(btnLoadFile);
        tabStudioContainer.addView(pathRow);

        // Editor de Código Multilínea
        etStudioCodeEditor = new EditText(this);
        etStudioCodeEditor.setHint("// El código cargado aparecerá aquí para edición...");
        etStudioCodeEditor.setHintTextColor(Color.parseColor("#64748B"));
        etStudioCodeEditor.setTextColor(Color.parseColor("#E2E8F0"));
        etStudioCodeEditor.setTextSize(12f);
        etStudioCodeEditor.setTypeface(Typeface.MONOSPACE);
        etStudioCodeEditor.setGravity(Gravity.TOP | Gravity.START);
        etStudioCodeEditor.setBackground(bgRounded(Color.parseColor("#06080F"), Color.parseColor("#1E293B"), 8));
        etStudioCodeEditor.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams editLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        etStudioCodeEditor.setLayoutParams(editLp);
        tabStudioContainer.addView(etStudioCodeEditor);

        // Barra de Acciones del Editor (Guardar, Compilar APK, Comando CLI)
        LinearLayout actionsRow = new LinearLayout(this);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        actionsRow.setPadding(0, dp(6), 0, dp(4));

        Button btnSaveCode = new Button(this);
        btnSaveCode.setText("💾 Guardar");
        btnSaveCode.setAllCaps(false);
        btnSaveCode.setTextSize(11f);
        btnSaveCode.setTextColor(Color.BLACK);
        btnSaveCode.setBackground(bgRounded(Color.parseColor("#00FF88"), Color.parseColor("#00E5FF"), 6));
        LinearLayout.LayoutParams a1 = new LinearLayout.LayoutParams(0, dp(36), 1f);
        a1.rightMargin = dp(4);
        btnSaveCode.setLayoutParams(a1);
        btnSaveCode.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { guardarArchivoStudio(); }
        });

        Button btnBuildApk = new Button(this);
        btnBuildApk.setText("📦 Compilar APK");
        btnBuildApk.setAllCaps(false);
        btnBuildApk.setTextSize(11f);
        btnBuildApk.setTextColor(Color.WHITE);
        btnBuildApk.setBackground(bgRounded(Color.parseColor("#1D1836"), Color.parseColor("#FFD700"), 6));
        LinearLayout.LayoutParams a2 = new LinearLayout.LayoutParams(0, dp(36), 1.2f);
        a2.rightMargin = dp(4);
        btnBuildApk.setLayoutParams(a2);
        btnBuildApk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { compilarApkEnVivo(); }
        });

        Button btnCliCmd = new Button(this);
        btnCliCmd.setText("🛠️ CLI");
        btnCliCmd.setAllCaps(false);
        btnCliCmd.setTextSize(11f);
        btnCliCmd.setTextColor(Color.CYAN);
        btnCliCmd.setBackground(bgRounded(Color.parseColor("#0F1E36"), Color.parseColor("#00E5FF"), 6));
        LinearLayout.LayoutParams a3 = new LinearLayout.LayoutParams(0, dp(36), 0.9f);
        btnCliCmd.setLayoutParams(a3);
        btnCliCmd.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { mostrarDialogoComandoStudioCli(); }
        });

        actionsRow.addView(btnSaveCode);
        actionsRow.addView(btnBuildApk);
        actionsRow.addView(btnCliCmd);
        tabStudioContainer.addView(actionsRow);

        // Consola de Salida de KDF-Studio
        scrollStudioConsole = new ScrollView(this);
        scrollStudioConsole.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(110)));
        scrollStudioConsole.setBackground(bgRounded(Color.parseColor("#04060C"), Color.parseColor("#00E5FF"), 6));
        scrollStudioConsole.setPadding(dp(6), dp(6), dp(6), dp(6));

        tvStudioConsole = new TextView(this);
        tvStudioConsole.setText("[$] Consola de compilación e ingeniería KDF-Studio lista.");
        tvStudioConsole.setTextColor(Color.parseColor("#38BDF8"));
        tvStudioConsole.setTextSize(10.5f);
        tvStudioConsole.setTypeface(Typeface.MONOSPACE);
        scrollStudioConsole.addView(tvStudioConsole);
        tabStudioContainer.addView(scrollStudioConsole);

        parent.addView(tabStudioContainer);
    }

    private void cargarArchivoEnEditorStudio(final String path) {
        etStudioFilePath.setText(path);
        appendStudioConsole("Cargando: " + path + "...");
        new Thread(new Runnable() {
            public void run() {
                try {
                    File f = new File(path);
                    if (!f.exists()) {
                        // Cargar por api studio-cli si f.exists() es falso
                        JSONObject p = new JSONObject();
                        p.put("tool", "kdf-fusion");
                        p.put("command", "head -n 250 " + path);
                        final String raw = httpRawRequest(serverBaseUrl + "/api/v1/func3/studio-cli", "POST", p.toString());
                        mainHandler.post(new Runnable() {
                            public void run() {
                                try {
                                    JSONObject j = new JSONObject(raw);
                                    etStudioCodeEditor.setText(j.optString("output", ""));
                                    appendStudioConsole("Cargado vía API Servidor.");
                                } catch (Exception e) {
                                    etStudioCodeEditor.setText("No se pudo leer el archivo: " + path);
                                }
                            }
                        });
                        return;
                    }
                    FileInputStream fis = new FileInputStream(f);
                    BufferedReader r = new BufferedReader(new InputStreamReader(fis, "UTF-8"));
                    final StringBuilder sb = new StringBuilder();
                    String l;
                    int count = 0;
                    while ((l = r.readLine()) != null && count < 600) {
                        sb.append(l).append("\n");
                        count++;
                    }
                    r.close();
                    mainHandler.post(new Runnable() {
                        public void run() {
                            etStudioCodeEditor.setText(sb.toString());
                            appendStudioConsole("Archivo cargado con éxito (" + path + ")");
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        public void run() {
                            appendStudioConsole("Error al cargar: " + e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    private void guardarArchivoStudio() {
        final String path = etStudioFilePath.getText().toString().trim();
        final String content = etStudioCodeEditor.getText().toString();
        if (TextUtils.isEmpty(path)) return;

        appendStudioConsole("Guardando cambios en: " + path + "...");
        new Thread(new Runnable() {
            public void run() {
                try {
                    File f = new File(path);
                    if (f.getParentFile() != null) f.getParentFile().mkdirs();
                    FileOutputStream fos = new FileOutputStream(f);
                    OutputStreamWriter w = new OutputStreamWriter(fos, "UTF-8");
                    w.write(content);
                    w.close();
                    mainHandler.post(new Runnable() {
                        public void run() {
                            appendStudioConsole("✅ Archivo guardado localmente con éxito.");
                            Toast.makeText(MainActivity.this, "✅ Guardado: " + path, Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (Exception e) {
                    // Guardar por comando CLI si hay restricción de permisos
                    ejecutarStudioCli("cat << 'EOF' > " + path + "\n" + content + "\nEOF");
                    mainHandler.post(new Runnable() {
                        public void run() {
                            appendStudioConsole("Guardado ejecutado vía KDF-Studio CLI.");
                        }
                    });
                }
            }
        }).start();
    }

    private void appendStudioConsole(String msg) {
        String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        String entry = "\n[" + ts + "] " + msg;
        if (tvStudioConsole != null) {
            tvStudioConsole.append(entry);
            if (scrollStudioConsole != null) {
                scrollStudioConsole.post(new Runnable() {
                    public void run() { scrollStudioConsole.fullScroll(ScrollView.FOCUS_DOWN); }
                });
            }
        }
    }

    private void compilarApkEnVivo() {
        appendStudioConsole("Iniciando compilación nativa en Termux con aapt2 + javac + dx + apksigner...");
        Toast.makeText(this, "📦 Compilando APK Nativo...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject p = new JSONObject();
                    p.put("tool", "kdf-fusion");
                    p.put("command", "bash /data/data/com.termux/files/home/Enpresa-O/01_IA_Internas/KDF_AI_Studio_Suite/build_kdf_nexus.sh && cp -f /data/data/com.termux/files/home/Enpresa-O/02_Aplicaciones_APK/KDF-Nexus.apk /data/data/com.termux/files/home/Enpresa-O/02_Aplicaciones_APK/Super-LuX-AO.apk && ls -lh /data/data/com.termux/files/home/Enpresa-O/02_Aplicaciones_APK/Super-LuX-AO.apk");
                    final String raw = httpRawRequest(serverBaseUrl + "/api/v1/func3/studio-cli", "POST", p.toString());
                    mainHandler.post(new Runnable() {
                        public void run() {
                            if (raw != null) {
                                try {
                                    JSONObject j = new JSONObject(raw);
                                    String out = j.optString("output", "");
                                    appendStudioConsole(out);
                                    Toast.makeText(MainActivity.this, "✅ Super-LuX-AO.apk compilada y firmada con éxito", Toast.LENGTH_LONG).show();
                                } catch (Exception e) {
                                    appendStudioConsole(raw);
                                }
                            } else {
                                appendStudioConsole("⚠️ Servidor sin respuesta para compilar.");
                            }
                        }
                    });
                } catch (Exception ignored) {}
            }
        }).start();
    }

    // ─── PESTAÑA 3: SERVIDOR (:8888), ORQUESTADOR (:4250) Y TERMUX ────────────
    private void buildTabServer(LinearLayout parent) {
        tabServerContainer = new LinearLayout(this);
        tabServerContainer.setOrientation(LinearLayout.VERTICAL);
        tabServerContainer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        scroll.setPadding(dp(12), dp(8), dp(12), dp(8));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        // Tarjeta de Estado de Servidor
        LinearLayout cardStatus = new LinearLayout(this);
        cardStatus.setOrientation(LinearLayout.VERTICAL);
        cardStatus.setPadding(dp(12), dp(10), dp(12), dp(10));
        cardStatus.setBackground(bgRounded(Color.parseColor("#0F172A"), Color.parseColor("#00F0FF"), 10));

        TextView tvCardTitle = new TextView(this);
        tvCardTitle.setText("⚡ SERVIDOR MAESTRO & ORQUESTADOR");
        tvCardTitle.setTextColor(Color.parseColor("#00F0FF"));
        tvCardTitle.setTextSize(12f);
        tvCardTitle.setTypeface(null, Typeface.BOLD);

        tvServerStatusInfo = new TextView(this);
        tvServerStatusInfo.setText("• Servidor Principal: " + serverBaseUrl + "\n• Orquestador IA: Puerto :4250\n• Modelo Activo :4250: " + activeModel4250);
        tvServerStatusInfo.setTextColor(Color.WHITE);
        tvServerStatusInfo.setTextSize(12f);
        tvServerStatusInfo.setPadding(0, dp(4), 0, dp(6));

        Button btnProbe = new Button(this);
        btnProbe.setText("📡 Re-Sondear Red Multi-Enlace (/health)");
        btnProbe.setAllCaps(false);
        btnProbe.setTextSize(11f);
        btnProbe.setTextColor(Color.BLACK);
        btnProbe.setBackground(bgRounded(Color.parseColor("#00F0FF"), Color.parseColor("#FFD700"), 6));
        btnProbe.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { verificarServidor(); }
        });

        cardStatus.addView(tvCardTitle);
        cardStatus.addView(tvServerStatusInfo);
        cardStatus.addView(btnProbe);
        content.addView(cardStatus);

        // Acciones Rápidas de Servidor y Termux
        TextView tvTermuxActions = new TextView(this);
        tvTermuxActions.setText("🐧 ACCIONES Y DAEMONS EN TERMUX (SEGUNDO PLANO):");
        tvTermuxActions.setTextColor(Color.parseColor("#FFD700"));
        tvTermuxActions.setTextSize(11.5f);
        tvTermuxActions.setTypeface(null, Typeface.BOLD);
        tvTermuxActions.setPadding(0, dp(14), 0, dp(6));
        content.addView(tvTermuxActions);

        final String[][] actions = new String[][]{
            {"⚙️ Ajustes & Administración del Servidor", "server_admin"},
            {"🧠 Cambiar Modelo IA en Puerto :4250", "switch_model"},
            {"⚡ Activar Antigravity CLI (agy) en 2º Plano", "activate_agy"},
            {"🚀 Levantar Servidor en Termux en 2º Plano", "start_bg_server"},
            {"🛡️ Verificar Escudo Interno AdGuard DNS (94.140.14.14)", "check_dns"},
            {"🔒 Auditar Función 5 (Candados y Arquitectura)", "audit_func5"},
            {"🐧 Auto-Setup Termux (Verificar e Instalar Paquetes)", "termux_setup"},
            {"👑 Vincular mis 5 Cuentas Maestras Google AI Studio", "link_accounts"}
        };

        for (int i = 0; i < actions.length; i++) {
            final String label = actions[i][0];
            final String actKey = actions[i][1];
            Button ab = new Button(this);
            ab.setText(label);
            ab.setAllCaps(false);
            ab.setTextSize(11f);
            ab.setTextColor(Color.WHITE);
            ab.setBackground(bgRounded(Color.parseColor("#172033"), Color.parseColor("#38BDF8"), 8));
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38));
            alp.topMargin = dp(4);
            ab.setLayoutParams(alp);
            ab.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if ("server_admin".equals(actKey)) mostrarDialogoAdministracionServidor();
                    else if ("switch_model".equals(actKey)) mostrarDialogoModelos4250();
                    else if ("activate_agy".equals(actKey)) ejecutarAccionTermux("activate_agy", "");
                    else if ("start_bg_server".equals(actKey)) mostrarDialogoServidorSegundoPlano();
                    else if ("check_dns".equals(actKey)) llamarApiDirecta("/api/dns/status", "GET", null, "🛡️ Escudo AdGuard DNS");
                    else if ("audit_func5".equals(actKey)) llamarApiDirecta("/api/v1/func5/status", "GET", null, "🔒 Función 5 (Arquitectura)");
                    else if ("termux_setup".equals(actKey)) mostrarDialogoTermuxAutoSetup();
                    else if ("link_accounts".equals(actKey)) mostrarDialogoVincular5Cuentas();
                }
            });
            content.addView(ab);
        }

        // Consola de Termux
        TextView tvTermuxHeader = new TextView(this);
        tvTermuxHeader.setText("📟 SALIDA EN TIEMPO REAL DE TERMUX:");
        tvTermuxHeader.setTextColor(Color.parseColor("#38BDF8"));
        tvTermuxHeader.setTextSize(11.5f);
        tvTermuxHeader.setTypeface(null, Typeface.BOLD);
        tvTermuxHeader.setPadding(0, dp(14), 0, dp(4));
        content.addView(tvTermuxHeader);

        scrollTermuxConsole = new ScrollView(this);
        scrollTermuxConsole.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(150)));
        scrollTermuxConsole.setBackground(bgRounded(Color.parseColor("#050811"), Color.parseColor("#1E293B"), 8));
        scrollTermuxConsole.setPadding(dp(8), dp(8), dp(8), dp(8));

        tvTermuxConsole = new TextView(this);
        tvTermuxConsole.setText("[$] Termux Daemon Controller listo.");
        tvTermuxConsole.setTextColor(Color.parseColor("#38BDF8"));
        tvTermuxConsole.setTextSize(11f);
        tvTermuxConsole.setTypeface(Typeface.MONOSPACE);
        scrollTermuxConsole.addView(tvTermuxConsole);
        content.addView(scrollTermuxConsole);

        scroll.addView(content);
        tabServerContainer.addView(scroll);
        parent.addView(tabServerContainer);
    }

    private void appendTermuxConsole(String msg) {
        String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        String entry = "\n[" + ts + "] " + msg;
        if (tvTermuxConsole != null) {
            tvTermuxConsole.append(entry);
            if (scrollTermuxConsole != null) {
                scrollTermuxConsole.post(new Runnable() {
                    public void run() { scrollTermuxConsole.fullScroll(ScrollView.FOCUS_DOWN); }
                });
            }
        }
    }

    // ─── 1. MENÚ DESPLEGABLE IZQUIERDO: KDF-STUDIO Y TODAS SUS FUNCIONES ─────
    private void mostrarMenuDesplegableStudio(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 1, "📂 Ir a Pestaña Workspace & Editor de Código");
        popup.getMenu().add(0, 2, 2, "📦 Compilar APK Nativo en Vivo (aapt2 + apksigner)");
        popup.getMenu().add(0, 3, 3, "🛠️ Función 3: Ejecutar Comando Android CLI / Studio");
        popup.getMenu().add(0, 4, 4, "⚡ Activar Antigravity CLI (agy) en Segundo Plano");
        popup.getMenu().add(0, 5, 5, "🚀 Levantar Servidor en Termux en Segundo Plano");
        popup.getMenu().add(0, 6, 6, "☁️ Función 4: Estado GitHub, SSH y Google Cloud");
        popup.getMenu().add(0, 7, 7, "👑 Función 4: Vincular mis 5 Cuentas Google AI Studio");
        popup.getMenu().add(0, 8, 8, "🐧 Auto-Setup Termux: Descargar/Instalar Paquetes y Apps");

        popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            public boolean onMenuItemClick(MenuItem item) {
                int id = item.getItemId();
                if (id == 1) seleccionarPestaña(2);
                else if (id == 2) compilarApkEnVivo();
                else if (id == 3) mostrarDialogoComandoStudioCli();
                else if (id == 4) ejecutarAccionTermux("activate_agy", "");
                else if (id == 5) mostrarDialogoServidorSegundoPlano();
                else if (id == 6) llamarApiDirecta("/api/v1/func4/accounts", "POST", "{\"action\":\"status\"}", "☁️ Función 4 (GitHub & Cloud)");
                else if (id == 7) mostrarDialogoVincular5Cuentas();
                else if (id == 8) mostrarDialogoTermuxAutoSetup();
                return true;
            }
        });
        popup.show();
    }

    // ─── 2. MENÚ DESPLEGABLE CENTRAL: SERVIDOR (:8888), ORQUESTADOR (:4250) Y 5 FUNCIONES ───
    private void mostrarMenuDesplegableServidor(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 10, 1, "⚙️ Ajustes & Administración del Servidor (Orquestador)");
        popup.getMenu().add(0, 1, 2, "🧠 Cambiar Modelo IA en :4250 (Actual: " + activeModel4250 + ")");
        popup.getMenu().add(0, 2, 3, "📡 Configurar IP / Red del Servidor (:8888)");
        popup.getMenu().add(0, 3, 4, "🔒 Función 5: Auditar Candados y las 5 Funciones");
        popup.getMenu().add(0, 4, 5, "🛡️ Verificar Escudo Interno AdGuard DNS (Anti-Anuncios)");
        popup.getMenu().add(0, 5, 6, "🎬 MediaStudio: Verificar/Activar Modelo FluxVideo 4K");
        popup.getMenu().add(0, 6, 7, "🔧 Auto-Reparar y Optimizar Servidor + Puerto :4250");
        popup.getMenu().add(0, 7, 8, autoTts ? "🔇 Silenciar Lectura Automática por Voz (TTS)" : "🔊 Activar Lectura Automática por Voz (TTS)");
        popup.getMenu().add(0, 8, 9, "📤 Exportar / Compartir Conversación Completa");
        popup.getMenu().add(0, 9, 10, "✨ Iniciar Nuevo Chat Limpio");

        popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            public boolean onMenuItemClick(MenuItem item) {
                int id = item.getItemId();
                if (id == 10) mostrarDialogoAdministracionServidor();
                else if (id == 1) mostrarDialogoModelos4250();
                else if (id == 2) mostrarDialogoServidor();
                else if (id == 3) llamarApiDirecta("/api/v1/func5/status", "GET", null, "🔒 Función 5 (Arquitectura y Candados)");
                else if (id == 4) llamarApiDirecta("/api/dns/status", "GET", null, "🛡️ Escudo AdGuard DNS Interno");
                else if (id == 5) llamarApiDirecta("/api/v1/mediastudio/download-model", "POST", "{}", "🎬 Modelo Especialista Imagen/Video");
                else if (id == 6) ejecutarAccionTermux("audit_and_fix", "");
                else if (id == 7) toggleAutoTts();
                else if (id == 8) compartirChatCompleto();
                else if (id == 9) nuevoChatConfirmar();
                return true;
            }
        });
        popup.show();
    }

    private void mostrarDialogoAdministracionServidor() {
        appendTermuxConsole("Consultando ajustes y telemetría de administración en /api/server/admin...");
        new Thread(new Runnable() {
            public void run() {
                final String raw = httpRawRequest(serverBaseUrl + "/api/server/admin", "GET", null);
                mainHandler.post(new Runnable() {
                    public void run() {
                        if (raw != null) {
                            try {
                                JSONObject root = new JSONObject(raw);
                                JSONObject orch = root.optJSONObject("orchestrator");
                                String activeM = orch != null ? orch.optString("active_local_model_4250", activeModel4250) : activeModel4250;
                                String geminiM = orch != null ? orch.optString("gemini_cloud_model", "gemini-2.5-flash") : "gemini-2.5-flash";
                                JSONObject enhancerObj = orch != null ? orch.optJSONObject("kdf_enhancer") : null;
                                boolean enhancerInstalled = enhancerObj != null && enhancerObj.optBoolean("installed", false);
                                JSONObject dnsObj = orch != null ? orch.optJSONObject("dns_shield") : null;
                                boolean dnsOn = dnsObj != null && dnsObj.optBoolean("active", false);

                                String infoMsg = "⚡ SUPER LUX AO — ADMINISTRACIÓN Y AJUSTES\n\n" +
                                        "• Estado Servidor: ✅ ONLINE (:8888 y :4250)\n" +
                                        "• Orquestador IA Local (:4250): " + activeM + "\n" +
                                        "• Orquestador Gemini Cloud: " + geminiM + "\n" +
                                        "• KDF Enhancer: " + (enhancerInstalled ? "✅ Flux-Prompt-Enhance + EDSR_x4 Activo" : "⚠️ En descarga") + "\n" +
                                        "• Escudo AdGuard DNS: " + (dnsOn ? "✅ Blindaje Anti-Rastreo Activo (94.140.14.14)" : "⚠️ Inactivo") + "\n" +
                                        "• Rol del Sistema: Master Orchestrator & Administrator\n" +
                                        "• Apps Privilegiadas: super-lux-ao, kdf-studio, kdf-tools-completa, kdf-nexus";

                                appendTermuxConsole(infoMsg);

                                AlertDialog.Builder b = new AlertDialog.Builder(MainActivity.this);
                                b.setTitle("⚙️ Ajustes del Servidor y Orquestador");
                                b.setMessage(infoMsg);
                                b.setPositiveButton("🧠 Cambiar Modelo :4250", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) { mostrarDialogoModelos4250(); }
                                });
                                b.setNeutralButton("🧹 Limpiar Caché", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        llamarApiDirecta("/api/server/admin", "POST", "{\"action\":\"clear_cache\"}", "🧹 Limpieza de Caché");
                                    }
                                });
                                b.setNegativeButton("Cerrar", null);
                                b.show();
                            } catch (Exception e) {
                                Toast.makeText(MainActivity.this, "Error al procesar telemetría: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(MainActivity.this, "Servidor sin respuesta en " + serverBaseUrl, Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        }).start();
    }

    // ─── 3. MENÚ DESPLEGABLE DERECHO: KDF-TOOLS Y TODAS SUS FUNCIONES ────────
    private void mostrarMenuDesplegableTools(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 1, "🛠️ Ir a Pestaña Laboratorio USB");
        popup.getMenu().add(0, 2, 2, "🔍 Función 1: Diagnóstico por USB (ADB / Fastboot / lsusb)");
        popup.getMenu().add(0, 3, 3, "🔓 Función 3: Bypass FRP Universal (Cuenta Google USB)");
        popup.getMenu().add(0, 4, 4, "📡 Función 3: Reparación de Red / IMEI / Baseband");
        popup.getMenu().add(0, 5, 5, "🛡️ Función 3: Desbloqueo PayJoy / MDM Lock");
        popup.getMenu().add(0, 6, 6, "🍎 Función 3: Bypass iCloud / iOS USB");
        popup.getMenu().add(0, 7, 7, "⚡ Función 3: Qualcomm EDL 9008 & Sahara Flasher");
        popup.getMenu().add(0, 8, 8, "🔥 Función 3: Flasheo de Firmware / AOSP GSI / Motorola");
        popup.getMenu().add(0, 9, 9, "🔓 Función 3: Desbloqueo de Bootloader & Unbrick Recovery");
        popup.getMenu().add(0, 10, 10, "🧹 Función 3: Modo Seguro, Limpiar Memoria y Particiones");
        popup.getMenu().add(0, 11, 11, "💳 Función 1 & 2: Confirmar Pago de Folio USB o Licencia App");

        popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            public boolean onMenuItemClick(MenuItem item) {
                int id = item.getItemId();
                if (id == 1) seleccionarPestaña(1);
                else if (id == 2) ejecutarDiagnosticoUsbFunc1();
                else if (id == 3) ejecutarReparacionUsbFunc3("frp_bypass", "🔓 Bypass FRP Universal");
                else if (id == 4) ejecutarReparacionUsbFunc3("imei_network", "📡 Reparación de Red / IMEI");
                else if (id == 5) ejecutarReparacionUsbFunc3("payjoy_mdm_unlock", "🛡️ Desbloqueo PayJoy / MDM");
                else if (id == 6) ejecutarReparacionUsbFunc3("icloud_ios_bypass", "🍎 Bypass iCloud / iOS");
                else if (id == 7) ejecutarReparacionUsbFunc3("edl_flasher", "⚡ Qualcomm EDL 9008");
                else if (id == 8) ejecutarReparacionUsbFunc3("flash_firmware", "🔥 Flasheo de Firmware");
                else if (id == 9) ejecutarReparacionUsbFunc3("bootloader_unlock", "🔓 Desbloqueo de Bootloader");
                else if (id == 10) ejecutarReparacionUsbFunc3("clean_memory", "🧹 Limpieza y Modo Seguro USB");
                else if (id == 11) mostrarDialogoLiberarPago();
                return true;
            }
        });
        popup.show();
    }

    // ─── DIÁLOGOS DE CONTROL Y CONFIGURACIÓN ─────────────────────────────────
    private void mostrarDialogoComandoStudioCli() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("🛠️ Función 3: KDF-Studio & Termux CLI");
        final EditText input = new EditText(this);
        input.setHint("Ej: kdf-studio status, adb devices -l, pkg update -y");
        input.setText("kdf-studio status");
        b.setView(input);
        b.setPositiveButton("Ejecutar", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                String cmd = input.getText().toString().trim();
                if (!TextUtils.isEmpty(cmd)) ejecutarStudioCli(cmd);
            }
        });
        b.setNegativeButton("Cancelar", null);
        b.show();
    }

    private void mostrarDialogoServidorSegundoPlano() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("🚀 Levantar Servidor o Proceso en Termux (2º Plano)");
        final EditText input = new EditText(this);
        input.setHint("Ej: python3 /data/data/com.termux/files/home/servidor_eterno/app.py");
        input.setText("python3 /data/data/com.termux/files/home/servidor_eterno/app.py");
        b.setView(input);
        b.setPositiveButton("Iniciar en 2º Plano", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                String cmd = input.getText().toString().trim();
                if (!TextUtils.isEmpty(cmd)) ejecutarAccionTermux("start_bg_server", cmd);
            }
        });
        b.setNegativeButton("Cancelar", null);
        b.show();
    }

    private void mostrarDialogoVincular5Cuentas() {
        final String[] cuentas = new String[]{
            "irwinkadafireynavillalon@gmail.com",
            "oraliamunoz36@gmail.com",
            "superluxmax@gmail.com",
            "elreykadafi@gmail.com",
            "secret901129@gmail.com"
        };
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("👑 Vincular Cuenta Maestra Google (Función 4)");
        b.setItems(cuentas, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int which) {
                try {
                    JSONObject p = new JSONObject();
                    p.put("email", cuentas[which]);
                    p.put("name", "Kadafi");
                    p.put("app_id", APP_ID);
                    llamarApiDirecta("/api/v1/auth/google-link", "POST", p.toString(), "👑 Cuenta Maestra Vinculada");
                } catch (Exception ignored) {}
            }
        });
        b.show();
    }

    private void mostrarDialogoModelos4250() {
        final String[] modelos = new String[]{
            "qwen2.5-1.5b",
            "gemma-2-2b",
            "llama-3.2-1b",
            "gemma-3-270m",
            "flux-media-expert"
        };
        final String[] etiquetas = new String[]{
            "🧠 qwen2.5-1.5b (Ingeniería de Código, CLI, GitHub)",
            "🧠 gemma-2-2b (Razonamiento General y Diagnóstico USB)",
            "⚡ llama-3.2-1b (Rápido para Aplicaciones)",
            "🚀 gemma-3-270m (Instantáneo de Bajo Consumo)",
            "🎬 flux-media-expert (Especialista Imagen y Video 4K)"
        };
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("🧠 Seleccionar Modelo IA en Puerto :4250");
        b.setItems(etiquetas, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int which) {
                final String elegido = modelos[which];
                activeModel4250 = elegido;
                tvServerStatusInfo.setText("• Servidor Principal: " + serverBaseUrl + "\n• Orquestador IA: Puerto :4250\n• Modelo Activo :4250: " + activeModel4250);
                try {
                    JSONObject p = new JSONObject();
                    p.put("action", "set_active");
                    p.put("model_id", elegido);
                    llamarApiDirecta("/api/orchestrator/models", "POST", p.toString(), "🧠 Cambio de Modelo en :4250");
                } catch (Exception ignored) {}
            }
        });
        b.show();
    }

    private void mostrarDialogoLiberarPago() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("💳 Confirmar Pago de Folio USB o Licencia App");
        final EditText input = new EditText(this);
        input.setHint("Ej: KDF-REC-123456 o kdf-mediastudio");
        b.setView(input);
        b.setPositiveButton("Autorizar Pago", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                String val = input.getText().toString().trim();
                if (TextUtils.isEmpty(val)) return;
                try {
                    JSONObject p = new JSONObject();
                    p.put("order_id", val);
                    p.put("folio", val);
                    p.put("amount_paid", 150.0);
                    p.put("currency", "MXN");
                    llamarApiDirecta("/api/v1/func1/confirm-payment", "POST", p.toString(), "💳 Pago Confirmado");
                } catch (Exception ignored) {}
            }
        });
        b.setNegativeButton("Cancelar", null);
        b.show();
    }

    private void mostrarDialogoTermuxAutoSetup() {
        final boolean hasTermux = isPackageInstalled("com.termux");
        final boolean hasTermuxApi = isPackageInstalled("com.termux.api");
        final boolean hasTermuxBoot = isPackageInstalled("com.termux.boot");
        final boolean hasShizuku = isPackageInstalled("moe.shizuku.privileged.api");

        String estadoApps =
            "📦 ESTADO DE APLICACIONES BASE EN EL TELÉFONO:\n" +
            "• Termux (com.termux): " + (hasTermux ? "✅ Instalado" : "⚠️ No instalado (Descargar/Instalar)") + "\n" +
            "• Termux:API: " + (hasTermuxApi ? "✅ Instalado" : "⚠️ No instalado (APK local disponible)") + "\n" +
            "• Termux:Boot: " + (hasTermuxBoot ? "✅ Instalado" : "⚠️ No instalado (APK local disponible)") + "\n" +
            "• Shizuku: " + (hasShizuku ? "✅ Instalado" : "⚠️ No instalado (APK local disponible)") + "\n\n" +
            "💡 Solo se descargará o instalará lo que NO esté instalado.";

        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("🐧 Conexión Directa Termux & Auto-Instalador");
        b.setMessage(estadoApps);
        b.setPositiveButton("⚡ Auto-Verificar Paquetes en Termux", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                ejecutarAccionTermux("audit_and_fix", "");
            }
        });
        b.setNegativeButton("Cerrar", null);
        b.show();
    }

    private boolean isPackageInstalled(String pkg) {
        try {
            getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    // ─── LLAMADAS A APIS DE KDF-STUDIO, KDF-TOOLS Y TERMUX ─────────────────────
    private void ejecutarStudioCli(String cmd) {
        appendStudioConsole("$ " + cmd);
        appendTermuxConsole("$ " + cmd);
        try {
            JSONObject p = new JSONObject();
            p.put("tool", "kdf-fusion");
            p.put("command", cmd);
            llamarApiDirecta("/api/v1/func3/studio-cli", "POST", p.toString(), "🛠️ KDF-Studio CLI");
        } catch (Exception ignored) {}
    }

    private void ejecutarAccionTermux(String action, String cmd) {
        appendTermuxConsole("Ejecutando acción Termux: " + action + (TextUtils.isEmpty(cmd) ? "" : " -> " + cmd));
        try {
            JSONObject p = new JSONObject();
            p.put("action", action);
            if (!TextUtils.isEmpty(cmd)) p.put("command", cmd);
            llamarApiDirecta("/api/v1/termux/auto-setup", "POST", p.toString(), "🐧 Termux Auto-Setup (" + action + ")");
        } catch (Exception ignored) {}
    }

    private void ejecutarDiagnosticoUsbFunc1() {
        appendToolsLog("Iniciando escaneo de hardware USB (lsusb, ADB, Fastboot)...");
        try {
            JSONObject p = new JSONObject();
            p.put("client_name", "Kadafi Master");
            p.put("device_type", "Android / USB OTG");
            p.put("brand_model", selectedBrand);
            p.put("issue", "Diagnóstico Integral USB");
            llamarApiDirecta("/api/v1/func1/usb-diagnostic", "POST", p.toString(), "🔍 Diagnóstico USB (Función 1)");
        } catch (Exception ignored) {}
    }

    private void ejecutarReparacionUsbFunc3(String op, String titulo) {
        appendToolsLog("Ejecutando operación USB: " + titulo + " (" + op + ") en " + selectedBrand);
        try {
            JSONObject p = new JSONObject();
            p.put("app_id", "kdf-tools-completa");
            p.put("operation", op);
            p.put("brand", selectedBrand);
            p.put("category", selectedCategory);
            p.put("processor", selectedProcessor);
            llamarApiDirecta("/api/v1/func3/usb-repair", "POST", p.toString(), titulo);
        } catch (Exception ignored) {}
    }

    private void llamarApiDirecta(final String path, final String method, final String jsonBody, final String titulo) {
        agregarBurbuja("⚡ Ejecutando: " + titulo, true);
        agregarBurbujaPensando();
        new Thread(new Runnable() {
            public void run() {
                final String raw = httpRawRequest(serverBaseUrl + path, method, jsonBody);
                mainHandler.post(new Runnable() {
                    public void run() {
                        quitarBurbujaPensando();
                        if (raw != null) {
                            try {
                                JSONObject j = new JSONObject(raw);
                                String msg = j.optString("message", j.optString("output", j.optString("usb_output", "")));
                                String pretty = (!TextUtils.isEmpty(msg) ? msg + "\n\n" : "") + j.toString(2);
                                agregarBurbuja("✅ [" + titulo + "]\n\n" + pretty, false);
                                appendToolsLog("[" + titulo + "] Completado con éxito.");
                                appendTermuxConsole("[" + titulo + "] Finalizado.");
                            } catch (Exception e) {
                                agregarBurbuja("✅ [" + titulo + "]\n\n" + raw, false);
                            }
                        } else {
                            agregarBurbuja("⚠️ Sin respuesta del servidor para: " + titulo, false);
                            appendToolsLog("⚠️ Error: Servidor sin respuesta.");
                        }
                    }
                });
            }
        }).start();
    }

    // ─── ENVÍO DEL CHATBOT: DISPATCHER AUTÓNOMO DE ÓRDENES Y MANEJO TOTAL ──────
    private void enviarMensaje() {
        String texto = etInput.getText().toString().trim();
        if (TextUtils.isEmpty(texto) && TextUtils.isEmpty(selectedFileBase64)) return;

        final String promptFinal = !TextUtils.isEmpty(texto)
                ? texto
                : (selectedFileName != null ? "Mejora la calidad en 4K o procesa este archivo: " + selectedFileName : "Procesa este archivo");
        final String fileB64 = selectedFileBase64;
        final String fileName = selectedFileName;
        final String fileType = selectedFileType;
        final long fileSize = selectedFileSize;
        final String modeToUse = activeMediaMode;

        etInput.setText("");
        limpiarArchivoAdjunto();
        activeMediaMode = "auto";

        String displayMsg = (fileName != null ? "📎 [" + fileName + "]\n" : "") + promptFinal;
        agregarBurbuja(displayMsg, true);
        registrarEnHistorial("user", displayMsg);

        // 🧠 DESPACHADOR AUTÓNOMO LOCAL: EL AGENTE MANEJA TODA LA APLICACIÓN
        String pLower = promptFinal.toLowerCase(Locale.ROOT);

        // A) Órdenes de Navegación de Vistas
        if (pLower.contains("herramienta") || pLower.contains("lab usb") || pLower.contains("kdf-tools") || pLower.contains("kdf tools")) {
            seleccionarPestaña(1);
            String r = "🛠️ He cambiado a la pantalla de **Laboratorio USB (KDF-Tools)** para operaciones de hardware.";
            agregarBurbuja(r, false);
            hablarTTS(r);
            return;
        } else if (pLower.contains("workspace") || pLower.contains("editor") || pLower.contains("codigo") || pLower.contains("código") || pLower.contains("kdf-studio") || pLower.contains("kdf studio")) {
            seleccionarPestaña(2);
            String r = "📂 He abierto el **Workspace y Editor de Código de KDF-Studio**.";
            agregarBurbuja(r, false);
            hablarTTS(r);
            return;
        } else if (pLower.contains("servidor") || pLower.contains("termux") || pLower.contains("daemon")) {
            seleccionarPestaña(3);
            String r = "🐧 He abierto el panel de **Servidor & Control de Termux**.";
            agregarBurbuja(r, false);
            hablarTTS(r);
            return;
        } else if (pLower.contains("chat") || pLower.contains("pantalla principal")) {
            seleccionarPestaña(0);
            String r = "💬 De vuelta a la pantalla principal del Chatbot.";
            agregarBurbuja(r, false);
            hablarTTS(r);
            return;
        }

        // B) Órdenes de Acción Directa KDF-Tools
        if (pLower.contains("diagnostico") || pLower.contains("diagnóstico usb")) {
            ejecutarDiagnosticoUsbFunc1();
            return;
        } else if (pLower.contains("bypass frp") || pLower.contains("cuenta google")) {
            ejecutarReparacionUsbFunc3("frp_bypass", "🔓 Bypass FRP Universal");
            return;
        } else if (pLower.contains("repara imei") || pLower.contains("reparar imei") || pLower.contains("red")) {
            ejecutarReparacionUsbFunc3("imei_network", "📡 Reparación de Red / IMEI");
            return;
        } else if (pLower.contains("payjoy") || pLower.contains("mdm")) {
            ejecutarReparacionUsbFunc3("payjoy_mdm_unlock", "🛡️ Desbloqueo PayJoy / MDM");
            return;
        } else if (pLower.contains("icloud") || pLower.contains("ios")) {
            ejecutarReparacionUsbFunc3("icloud_ios_bypass", "🍎 Bypass iCloud / iOS");
            return;
        } else if (pLower.contains("edl") || pLower.contains("9008")) {
            ejecutarReparacionUsbFunc3("edl_flasher", "⚡ Qualcomm EDL 9008");
            return;
        } else if (pLower.contains("bootloader") || pLower.contains("desbloquea bootloader")) {
            ejecutarReparacionUsbFunc3("bootloader_unlock", "🔓 Desbloqueo Bootloader");
            return;
        } else if (pLower.contains("compila") || pLower.contains("compilar apk") || pLower.contains("crea el apk")) {
            compilarApkEnVivo();
            return;
        } else if (pLower.contains("activa agy") || pLower.contains("antigravity")) {
            ejecutarAccionTermux("activate_agy", "");
            return;
        }

        agregarBurbujaPensando();

        // C) Enrutamiento a MediaStudio si corresponde
        final boolean usarMediaStudio = !"auto".equals(modeToUse) || esSolicitudMediaStudio(promptFinal, fileType);

        new Thread(new Runnable() {
            public void run() {
                if (usarMediaStudio) {
                    final String mediaResp = llamarMediaStudioSuperExpert(promptFinal, modeToUse, fileB64, fileName, fileType);
                    if (mediaResp != null) {
                        mainHandler.post(new Runnable() {
                            public void run() {
                                quitarBurbujaPensando();
                                procesarRespuestaMediaStudio(mediaResp);
                            }
                        });
                        return;
                    }
                }

                // D) Petición al Orquestador / Servidor con Function Calling
                final String respuesta = llamarServidorChat(promptFinal, fileB64, fileName, fileType, fileSize);
                mainHandler.post(new Runnable() {
                    public void run() {
                        quitarBurbujaPensando();
                        if (respuesta != null) {
                            procesarRespuesta(respuesta);
                        } else {
                            agregarBurbuja("⚠️ Sin respuesta del servidor (:8888). Sondeando nodos de respaldo...", false);
                        }
                    }
                });
            }
        }).start();
    }

    private boolean esSolicitudMediaStudio(String prompt, String mime) {
        if (!"auto".equals(activeMediaMode)) return true;
        if (mime != null && (mime.startsWith("image/") || mime.startsWith("video/"))) return true;
        String p = (prompt != null ? prompt.toLowerCase() : "");
        return p.contains("crea imagen") || p.contains("crear imagen") || p.contains("genera imagen")
                || p.contains("crea video") || p.contains("crear video") || p.contains("genera video")
                || p.contains("mejora calidad") || p.contains("mejorar calidad") || p.contains("restaura")
                || p.contains("colorea") || p.contains("cambiar ropa") || p.contains("4k");
    }

    private String llamarMediaStudioSuperExpert(String prompt, String mode, String fileB64, String fileName, String fileType) {
        try {
            JSONObject body = new JSONObject();
            body.put("prompt", prompt);
            body.put("mode", mode);
            body.put("aspect_ratio", "16:9");
            if (!TextUtils.isEmpty(fileB64)) {
                JSONArray filesArr = new JSONArray();
                JSONObject fObj = new JSONObject();
                fObj.put("b64", fileB64);
                fObj.put("name", fileName != null ? fileName : "media.png");
                fObj.put("type", fileType != null ? fileType : "image/png");
                filesArr.put(fObj);
                body.put("files", filesArr);
            }
            return httpRawRequest(serverBaseUrl + "/api/v1/mediastudio/super-expert", "POST", body.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private void procesarRespuestaMediaStudio(String rawJson) {
        try {
            JSONObject res = new JSONObject(rawJson);
            if (!"ok".equals(res.optString("status"))) {
                agregarBurbuja("⚠️ MediaStudio: " + res.optString("error", "Error desconocido"), false);
                return;
            }
            String replyEs = res.optString("reply_es", "✨ Procesado por KDF-MediaStudio 4K.");
            String imgB64 = res.optString("image_base64", "");
            String vidB64 = res.optString("video_base64", "");
            String outName = res.optString("filename", "kdf_media_output.png");

            agregarBurbuja(replyEs, false);
            registrarEnHistorial("assistant", replyEs);
            guardarHistorial();

            if (!TextUtils.isEmpty(imgB64)) {
                agregarBurbujaImagenBase64(imgB64, outName);
            } else if (!TextUtils.isEmpty(vidB64)) {
                String savedPath = guardarArchivoEnGaleria(vidB64, outName);
                agregarBurbuja("🎬 Video MP4 generado y guardado en:\n" + savedPath, false);
            }
        } catch (Exception e) {
            agregarBurbuja("⚠️ Error al mostrar resultado multimedia: " + e.getMessage(), false);
        }
    }

    private String llamarServidorChat(String prompt, String fileB64, String fileName, String fileType, long fileSize) {
        try {
            JSONObject body = new JSONObject();
            body.put("app_id", APP_ID);
            body.put("kdf_token", MASTER_TOKEN);
            body.put("prompt", prompt);
            body.put("history", chatHistory);

            if (!TextUtils.isEmpty(fileB64)) {
                JSONObject fileObj = new JSONObject();
                fileObj.put("name", fileName);
                fileObj.put("type", fileType);
                fileObj.put("base64", fileB64);
                fileObj.put("size", fileSize);
                body.put("file", fileObj);
            }

            return httpRawRequest(serverBaseUrl + "/api/chat", "POST", body.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private String httpRawRequest(String urlStr, String method, String jsonBody) {
        try {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("X-KDF-App", APP_ID);
            conn.setRequestProperty("X-KDF-Token", MASTER_TOKEN);
            conn.setConnectTimeout(25000);
            conn.setReadTimeout(45000);

            if ("POST".equals(method) && jsonBody != null) {
                conn.setDoOutput(true);
                OutputStream os = conn.getOutputStream();
                os.write(jsonBody.getBytes("UTF-8"));
                os.close();
            }

            InputStream is = conn.getResponseCode() < 400 ? conn.getInputStream() : conn.getErrorStream();
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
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

    private void procesarRespuesta(String respuestaJson) {
        try {
            JSONObject j = new JSONObject(respuestaJson);
            String texto = j.optString("response", j.optString("reply", j.optString("message", "")));
            String imgUrl = j.optString("image_url", "");
            String vidUrl = j.optString("video_url", "");

            if (TextUtils.isEmpty(texto)) {
                texto = j.toString(2);
            }

            agregarBurbuja(texto, false);
            registrarEnHistorial("assistant", texto);
            guardarHistorial();

            if (autoTts) {
                hablarTTS(texto);
            }

            if (!TextUtils.isEmpty(imgUrl)) {
                descargarYMostrarImagenUrl(imgUrl);
            }
            if (!TextUtils.isEmpty(vidUrl)) {
                agregarBurbuja("🎬 Video generado: " + vidUrl, false);
            }
        } catch (Exception e) {
            agregarBurbuja(respuestaJson, false);
            registrarEnHistorial("assistant", respuestaJson);
            guardarHistorial();
        }
    }

    // ─── BURBUJAS DE MENSAJE 3D CYBERPUNK ─────────────────────────────────────
    private void agregarBurbuja(String texto, boolean esUsuario) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(esUsuario ? Gravity.END : Gravity.START);
        row.setPadding(0, dp(4), 0, dp(4));

        LinearLayout bubble = new LinearLayout(this);
        bubble.setOrientation(LinearLayout.VERTICAL);
        bubble.setPadding(dp(14), dp(10), dp(14), dp(10));
        bubble.setBackground(esUsuario
                ? bgRounded(Color.parseColor("#2E1065"), Color.parseColor("#FFD700"), 16)
                : bgRounded(Color.parseColor("#0F172A"), Color.parseColor("#00F0FF"), 16));

        TextView tv = new TextView(this);
        tv.setText(texto);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(13.5f);
        bubble.addView(tv);

        if (!esUsuario) {
            LinearLayout chipRow = new LinearLayout(this);
            chipRow.setOrientation(LinearLayout.HORIZONTAL);
            chipRow.setPadding(0, dp(6), 0, 0);

            final String copiaTexto = texto;
            Button btnAudio = crearChipBurbuja("🔊 Voz");
            btnAudio.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { hablarTTS(copiaTexto); }
            });

            Button btnCopy = crearChipBurbuja("📋 Copiar");
            btnCopy.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { copiarTexto(copiaTexto); }
            });

            Button btnShare = crearChipBurbuja("📤 Compartir");
            btnShare.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { compartirTexto(copiaTexto); }
            });

            chipRow.addView(btnAudio);
            chipRow.addView(btnCopy);
            chipRow.addView(btnShare);
            bubble.addView(chipRow);
        }

        row.addView(bubble);
        chatContainer.addView(row);
        scrollChat.post(new Runnable() {
            public void run() { scrollChat.fullScroll(ScrollView.FOCUS_DOWN); }
        });
    }

    private Button crearChipBurbuja(String txt) {
        Button b = new Button(this);
        b.setText(txt);
        b.setAllCaps(false);
        b.setTextSize(10f);
        b.setTextColor(Color.parseColor("#38BDF8"));
        b.setBackground(bgRounded(Color.parseColor("#0B132B"), Color.parseColor("#1E293B"), 6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(26));
        lp.rightMargin = dp(4);
        b.setLayoutParams(lp);
        b.setPadding(dp(8), 0, dp(8), 0);
        return b;
    }

    private void agregarBurbujaPensando() {
        if (bubblePensando != null) return;
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.START);
        row.setPadding(0, dp(4), 0, dp(4));

        LinearLayout bubble = new LinearLayout(this);
        bubble.setPadding(dp(12), dp(8), dp(12), dp(8));
        bubble.setBackground(bgRounded(Color.parseColor("#151B2E"), Color.parseColor("#9B4DFF"), 14));

        TextView tv = new TextView(this);
        tv.setText("⚡ Orquestador pensando y ejecutando...");
        tv.setTextColor(Color.parseColor("#E0E7FF"));
        tv.setTextSize(12f);
        bubble.addView(tv);

        row.addView(bubble);
        bubblePensando = row;
        chatContainer.addView(bubblePensando);
        scrollChat.post(new Runnable() {
            public void run() { scrollChat.fullScroll(ScrollView.FOCUS_DOWN); }
        });
    }

    private void quitarBurbujaPensando() {
        if (bubblePensando != null) {
            chatContainer.removeView(bubblePensando);
            bubblePensando = null;
        }
    }

    private void agregarBurbujaImagenBase64(String b64, final String filename) {
        try {
            byte[] decoded = Base64.decode(b64, Base64.DEFAULT);
            final Bitmap bmp = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
            if (bmp == null) return;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.START);
            row.setPadding(0, dp(4), 0, dp(4));

            LinearLayout bubble = new LinearLayout(this);
            bubble.setOrientation(LinearLayout.VERTICAL);
            bubble.setPadding(dp(8), dp(8), dp(8), dp(8));
            bubble.setBackground(bgRounded(Color.parseColor("#111827"), Color.parseColor("#FFD700"), 14));

            ImageView iv = new ImageView(this);
            iv.setImageBitmap(bmp);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setAdjustViewBounds(true);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(260), ViewGroup.LayoutParams.WRAP_CONTENT);
            iv.setLayoutParams(ivLp);
            bubble.addView(iv);

            Button btnSave = new Button(this);
            btnSave.setText("💾 Guardar en Galería");
            btnSave.setAllCaps(false);
            btnSave.setTextSize(11f);
            btnSave.setTextColor(Color.BLACK);
            btnSave.setBackground(bgRounded(Color.parseColor("#FFD700"), Color.parseColor("#00F0FF"), 8));
            btnSave.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    guardarBitmapEnGaleria(bmp, filename);
                }
            });
            bubble.addView(btnSave);

            row.addView(bubble);
            chatContainer.addView(row);
            scrollChat.post(new Runnable() {
                public void run() { scrollChat.fullScroll(ScrollView.FOCUS_DOWN); }
            });
        } catch (Exception ignored) {}
    }

    private void descargarYMostrarImagenUrl(final String relativeOrFullUrl) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    String full = relativeOrFullUrl.startsWith("http") ? relativeOrFullUrl : serverBaseUrl + relativeOrFullUrl;
                    URL url = new URL(full);
                    InputStream is = url.openStream();
                    final Bitmap bmp = BitmapFactory.decodeStream(is);
                    is.close();
                    if (bmp != null) {
                        mainHandler.post(new Runnable() {
                            public void run() {
                                agregarBurbujaImagenBase64(bitmapToBase64(bmp), "kdf_image.png");
                            }
                        });
                    }
                } catch (Exception ignored) {}
            }
        }).start();
    }

    private String bitmapToBase64(Bitmap bmp) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.PNG, 95, baos);
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
    }

    private String guardarBitmapEnGaleria(Bitmap bmp, String fname) {
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "SuperLuX");
            dir.mkdirs();
            File dest = new File(dir, fname);
            FileOutputStream fos = new FileOutputStream(dest);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            Toast.makeText(this, "💾 Guardado: " + dest.getAbsolutePath(), Toast.LENGTH_SHORT).show();
            return dest.getAbsolutePath();
        } catch (Exception e) {
            Toast.makeText(this, "Error al guardar imagen: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    private String guardarArchivoEnGaleria(String b64, String fname) {
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "SuperLuX");
            dir.mkdirs();
            File dest = new File(dir, fname);
            byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
            FileOutputStream fos = new FileOutputStream(dest);
            fos.write(bytes);
            fos.close();
            Toast.makeText(this, "💾 Video guardado: " + dest.getAbsolutePath(), Toast.LENGTH_SHORT).show();
            return dest.getAbsolutePath();
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    // ─── AUDIO, TTS Y DICTADO POR VOZ (STT ES-MX) ─────────────────────────────
    private void initTTS() {
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            public void onInit(int status) {
                if (status == TextToSpeech.SUCCESS) {
                    tts.setLanguage(new Locale("es", "MX"));
                }
            }
        });
    }

    private void hablarTTS(String texto) {
        if (tts == null) return;
        if (tts.isSpeaking()) {
            tts.stop();
            return;
        }
        String hablar = texto.replaceAll("[*_`#>\\[\\]]", "").replaceAll("https?://\\S+", "enlace").trim();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            tts.speak(hablar, TextToSpeech.QUEUE_FLUSH, null, "kdf_speech_" + System.currentTimeMillis());
        } else {
            tts.speak(hablar, TextToSpeech.QUEUE_FLUSH, null);
        }
    }

    private void toggleAutoTts() {
        autoTts = !autoTts;
        prefs.edit().putBoolean(PREF_AUTO_TTS, autoTts).apply();
        Toast.makeText(this, autoTts ? "🔊 Lectura automática: ACTIVADA" : "🔇 Lectura automática: SILENCIADA", Toast.LENGTH_SHORT).show();
    }

    private void iniciarVoz() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Ordena al Agente Super LuX AO...");
            startActivityForResult(intent, REQ_VOICE);
        } catch (Exception e) {
            Toast.makeText(this, "Reconocimiento de voz no disponible", Toast.LENGTH_SHORT).show();
        }
    }

    // ─── SELECCIÓN DE ARCHIVOS ────────────────────────────────────────────────
    private void seleccionarArchivo() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "Adjuntar foto, video o archivo"), REQ_FILE);
    }

    private void limpiarArchivoAdjunto() {
        selectedFileBase64 = null;
        selectedFileName = null;
        selectedFileType = null;
        selectedFileSize = 0L;
        if (layoutAttachment != null) layoutAttachment.setVisibility(View.GONE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VOICE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (matches != null && !matches.isEmpty()) {
                etInput.setText(matches.get(0));
                enviarMensaje();
            }
        } else if (requestCode == REQ_FILE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            procesarUriAdjunto(data.getData());
        }
    }

    private void procesarUriAdjunto(Uri uri) {
        try {
            String nombre = "archivo_adjunto";
            long tamano = 0;
            Cursor cursor = getContentResolver().query(uri, null, null, null, null);
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    int nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    int sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE);
                    if (nameIdx != -1) nombre = cursor.getString(nameIdx);
                    if (sizeIdx != -1) tamano = cursor.getLong(sizeIdx);
                }
                cursor.close();
            }

            String mime = getContentResolver().getType(uri);
            if (TextUtils.isEmpty(mime)) mime = "application/octet-stream";

            InputStream is = getContentResolver().openInputStream(uri);
            if (is == null) return;
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) != -1) baos.write(buf, 0, n);
            is.close();
            byte[] fileBytes = baos.toByteArray();
            if (tamano <= 0) tamano = fileBytes.length;

            selectedFileBase64 = Base64.encodeToString(fileBytes, Base64.NO_WRAP);
            selectedFileName = nombre;
            selectedFileType = mime;
            selectedFileSize = tamano;

            String tamanoStr = tamano > (1024 * 1024)
                    ? String.format(Locale.US, "%.1f MB", tamano / (1024.0 * 1024.0))
                    : String.format(Locale.US, "%d KB", Math.max(1L, tamano / 1024));
            tvAttachmentBadge.setText("📎 " + selectedFileName + " (" + tamanoStr + " · " + selectedFileType + ")");
            layoutAttachment.setVisibility(View.VISIBLE);
        } catch (Exception e) {
            Toast.makeText(this, "Error al adjuntar: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // ─── UTILIDADES DE INTERFAZ Y RED ─────────────────────────────────────────
    private GradientDrawable bgRounded(int solidColor, int strokeColor, int cornerDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(solidColor);
        d.setCornerRadius(dp(cornerDp));
        d.setStroke(dp(1), strokeColor);
        return d;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void copiarTexto(String texto) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("Super LuX AO", texto);
        if (clipboard != null) {
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "📋 Copiado al portapapeles", Toast.LENGTH_SHORT).show();
        }
    }

    private void compartirTexto(String texto) {
        try {
            Intent sendIntent = new Intent();
            sendIntent.setAction(Intent.ACTION_SEND);
            sendIntent.putExtra(Intent.EXTRA_TEXT, texto);
            sendIntent.setType("text/plain");
            startActivity(Intent.createChooser(sendIntent, "Compartir respuesta"));
        } catch (Exception ignored) {}
    }

    private void compartirChatCompleto() {
        if (chatHistory.length() == 0) return;
        StringBuilder sb = new StringBuilder();
        sb.append("⚡ SUPER LUX AO (Arquitecto Orquestado) — Conversación\n\n");
        for (int i = 0; i < chatHistory.length(); i++) {
            try {
                JSONObject msg = chatHistory.getJSONObject(i);
                String user = msg.optString("user", "");
                String bot = msg.optString("bot", "");
                if (!TextUtils.isEmpty(user)) sb.append("👤 Tú:\n").append(user).append("\n\n");
                if (!TextUtils.isEmpty(bot)) sb.append("🤖 Super LuX AO:\n").append(bot).append("\n\n-----------------\n\n");
            } catch (Exception ignored) {}
        }
        compartirTexto(sb.toString());
    }

    private void nuevoChatConfirmar() {
        chatHistory = new JSONArray();
        guardarHistorial();
        chatContainer.removeAllViews();
        agregarBurbuja("✨ Conversación reiniciada. ¿En qué te ayudo como tu Arquitecto Orquestador?", false);
    }

    private void registrarEnHistorial(String role, String text) {
        try {
            JSONObject turn = new JSONObject();
            if ("user".equals(role)) {
                turn.put("user", text);
            } else {
                turn.put("bot", text);
            }
            chatHistory.put(turn);
        } catch (Exception ignored) {}
    }

    private void guardarHistorial() {
        prefs.edit().putString(PREF_HISTORY, chatHistory.toString()).apply();
    }

    private void cargarHistorial() {
        String h = prefs.getString(PREF_HISTORY, null);
        if (!TextUtils.isEmpty(h)) {
            try {
                chatHistory = new JSONArray(h);
            } catch (Exception ignored) {}
        }
        if (chatHistory.length() == 0) {
            agregarBurbuja("⚡ Bienvenido a **Super LuX AO (Arquitecto Orquestado)**.\nFusión integral de **KDF-Tools** (Lab USB), **KDF-Studio** (Workspace & Código), **KDF-Nexus + MediaStudio** (Chatbot) y control total de **Termux en segundo plano**.\n\nPuedes darme órdenes por voz o texto, o usar las pestañas superiores.", false);
        }
    }

    private void mostrarDialogoServidor() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("⚡ Configurar Servidor / IP (:8888)");
        final EditText input = new EditText(this);
        input.setHint("Ej: http://127.0.0.1:8888 o http://192.168.100.17:8888");
        input.setText(prefs.getString("custom_server_url", serverBaseUrl));
        builder.setView(input);

        builder.setPositiveButton("Guardar", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                String val = input.getText().toString().trim();
                if (!TextUtils.isEmpty(val)) {
                    if (!val.startsWith("http://") && !val.startsWith("https://")) val = "http://" + val;
                    serverBaseUrl = val;
                    prefs.edit().putString("custom_server_url", val).apply();
                    verificarServidor();
                }
            }
        });
        builder.setNeutralButton("Auto-Detectar", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                prefs.edit().remove("custom_server_url").apply();
                serverBaseUrl = "http://127.0.0.1:8888";
                verificarServidor();
            }
        });
        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    private void verificarServidor() {
        tvStatusBanner.setText("● Sondeando nodos Multi-Enlace (:8888 / :4250)...");
        new Thread(new Runnable() {
            public void run() {
                final boolean ok127 = pingUrl("http://127.0.0.1:8888/health");
                final boolean ok192 = !ok127 && pingUrl("http://192.168.100.17:8888/health");
                final boolean okWg  = !ok127 && !ok192 && pingUrl("http://10.88.0.1:8888/health");

                mainHandler.post(new Runnable() {
                    public void run() {
                        if (ok127) {
                            serverBaseUrl = "http://127.0.0.1:8888";
                            tvStatusBanner.setText("● Servidor Conectado: Loopback Local (127.0.0.1:8888) · Orquestador :4250 Activo");
                            tvStatusBanner.setTextColor(Color.parseColor("#00FF88"));
                        } else if (ok192) {
                            serverBaseUrl = "http://192.168.100.17:8888";
                            tvStatusBanner.setText("● Servidor Conectado: Wi-Fi Módem (192.168.100.17:8888)");
                            tvStatusBanner.setTextColor(Color.parseColor("#00FF88"));
                        } else if (okWg) {
                            serverBaseUrl = "http://10.88.0.1:8888";
                            tvStatusBanner.setText("● Servidor Conectado: VPN WireGuard (10.88.0.1:8888)");
                            tvStatusBanner.setTextColor(Color.parseColor("#00FF88"));
                        } else {
                            tvStatusBanner.setText("⚠️ Servidor Desconectado (:8888). Toca el menú central para configurar.");
                            tvStatusBanner.setTextColor(Color.parseColor("#F59E0B"));
                        }
                        if (tvServerStatusInfo != null) {
                            tvServerStatusInfo.setText("• Servidor Principal: " + serverBaseUrl + "\n• Orquestador IA: Puerto :4250\n• Modelo Activo :4250: " + activeModel4250);
                        }
                    }
                });
            }
        }).start();
    }

    private boolean pingUrl(String urlStr) {
        try {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(2500);
            conn.setReadTimeout(2500);
            conn.setRequestMethod("GET");
            int code = conn.getResponseCode();
            conn.disconnect();
            return code == 200;
        } catch (Exception e) {
            return false;
        }
    }

    private void crearCanalNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Super LuX AO Service", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private void solicitarPermisos() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            String[] perms = new String[]{
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CAMERA,
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            };
            List<String> list = new ArrayList<String>();
            for (String p : perms) {
                if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) list.add(p);
            }
            if (!list.isEmpty()) {
                requestPermissions(list.toArray(new String[0]), REQ_PERMS);
            }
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
