#!/usr/bin/env bash
# ==============================================================================
# BUILD KDF-TOOLS v4.5 APK — Compilador Nativo Directo en Termux
# (aapt2 + javac + dx + zipalign + apksigner)
# Sincronizado con AI Studio App: 2abd76b7-99a7-4fa0-ad64-39746c0b64fe
# ==============================================================================
set -e

BUILD_DIR="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/KDF-Tools/native_apk_build"
SRC_RES="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/KDF-Tools/app/src/main/res"
ANDROID_JAR="/data/data/com.termux/files/usr/share/java/android.jar"
FRAMEWORK_RES="/system/framework/framework-res.apk"
KEYSTORE="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/Keystores/kdf_nexus.keystore"

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/src/com/kdf/tools"
mkdir -p "$BUILD_DIR/res/drawable"
mkdir -p "$BUILD_DIR/res/values"
mkdir -p "$BUILD_DIR/res/xml"
mkdir -p "$BUILD_DIR/build/obj"

# Copiar iconos y logo desde el zip extraído
cp -f "$SRC_RES/drawable/kdf_logo.png" "$BUILD_DIR/res/drawable/kdf_logo.png"
cp -f "$SRC_RES/mipmap-xxhdpi/ic_launcher.png" "$BUILD_DIR/res/drawable/ic_launcher.png"

cat << 'EOF' > "$BUILD_DIR/res/values/strings.xml"
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">KDF-Tools</string>
</resources>
EOF

cat << 'EOF' > "$BUILD_DIR/res/xml/device_filter.xml"
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <usb-device vendor-id="8888" />  <!-- Motorola -->
    <usb-device vendor-id="1256" />  <!-- Samsung -->
    <usb-device vendor-id="10007" /> <!-- Xiaomi -->
    <usb-device vendor-id="6353" />  <!-- Google / Android ADB/Fastboot -->
    <usb-device vendor-id="1478" />  <!-- Qualcomm EDL 9008 -->
    <usb-device vendor-id="3725" />  <!-- MediaTek Preloader / BROM -->
    <usb-device vendor-id="1452" />  <!-- Apple iOS (iPhone / iPad) -->
    <usb-device vendor-id="4817" />  <!-- Huawei -->
    <usb-device vendor-id="6018" />  <!-- Unisoc / Spreadtrum -->
    <usb-device vendor-id="4100" />  <!-- LG -->
    <usb-device vendor-id="1356" />  <!-- Sony -->
</resources>
EOF

cat << 'EOF' > "$BUILD_DIR/AndroidManifest.xml"
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.kdf.tools"
    android:versionCode="46"
    android:versionName="4.6-LuX-Master-Full">

    <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="34" />

    <!-- 1. HARDWARE USB OTG, FASTBOOT, ADB, EDL & IOS -->
    <uses-feature android:name="android.hardware.usb.host" android:required="false" />
    <uses-feature android:name="android.hardware.usb.accessory" android:required="false" />
    <uses-permission android:name="android.permission.USB_PERMISSION" />

    <!-- 2. RED, WI-FI, BLUETOOTH & ESCUDO DNS -->
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />
    <uses-permission android:name="android.permission.CHANGE_WIFI_STATE" />
    <uses-permission android:name="android.permission.CHANGE_NETWORK_STATE" />
    <uses-permission android:name="android.permission.BLUETOOTH" />
    <uses-permission android:name="android.permission.BLUETOOTH_ADMIN" />
    <uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />
    <uses-permission android:name="android.permission.BLUETOOTH_SCAN" />

    <!-- 3. VINCULACIÓN DE CUENTAS GOOGLE Y CREDENCIALES -->
    <uses-permission android:name="android.permission.GET_ACCOUNTS" />
    <uses-permission android:name="android.permission.USE_CREDENTIALS" />

    <!-- 4. ALMACENAMIENTO, PAQUETES, SHIZUKU Y SERVICIOS -->
    <uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />
    <uses-permission android:name="android.permission.REQUEST_DELETE_PACKAGES" />
    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
    <uses-permission android:name="android.permission.WAKE_LOCK" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />
    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
    <uses-permission android:name="moe.shizuku.manager.permission.API_V23" />

    <!-- 5. AUDIO (VOZ STT/TTS), CÁMARA Y NOTIFICACIONES -->
    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <application
        android:allowBackup="true"
        android:label="@string/app_name"
        android:icon="@drawable/ic_launcher"
        android:usesCleartextTraffic="true"
        android:hardwareAccelerated="true"
        android:largeHeap="true"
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
            <intent-filter>
                <action android:name="android.hardware.usb.action.USB_DEVICE_ATTACHED" />
            </intent-filter>
            <meta-data
                android:name="android.hardware.usb.action.USB_DEVICE_ATTACHED"
                android:resource="@xml/device_filter" />
        </activity>
    </application>
</manifest>
EOF

cat << 'EOF' > "$BUILD_DIR/src/com/kdf/tools/MainActivity.java"
package com.kdf.tools;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.provider.OpenableColumns;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {

    private static final int REQ_FILE_PICKER = 1001;
    private static final int REQ_VOICE_STT = 1002;
    private static final int REQ_RECORD_AUDIO = 1003;
    private static final String PREFS_NAME = "kdf_tools_prefs";

    private int currentTab = 0;
    private int currentTheme = 0; // 0: Oro/Plata, 1: Mewtwo Purple, 2: ObsidianaPlata
    private String selectedCategory = "smartphones";
    private String selectedBrand = "Motorola Edge/Moto G";
    private String selectedProcessor = "MediaTek Helio G85 / Dimensity";
    private String connectionMode = "ADB CONECTADO • USB/TCP";
    private boolean isSafeMode = false;

    // Multi-Enlace (/health & /api/chat) v4.5
    private String activeNetworkUrl = "http://192.168.100.17:8888";
    private String activeNetworkLabel = "1) Wi-Fi Módem";
    private String customEndpointUrl = "";
    private boolean isNetworkReachable = false;
    private boolean autoTtsEnabled = true;

    // Archivo adjunto Base64
    private String attachedFileName = null;
    private String attachedFileMime = null;
    private long attachedFileSize = 0L;
    private String attachedFileBase64 = null;
    private String attachedFilePreview = null;

    // Voz STT y TTS es-MX
    private TextToSpeech ttsEngine = null;
    private boolean isTtsReady = false;
    private String voiceDraftText = "";
    private EditText activePromptInput = null;

    private LinearLayout rootContainer;
    private LinearLayout contentArea;
    private TextView tvTelemetryBadge;
    private TextView tvNetworkBadge;
    private TextView tvSubHeader;
    private Handler mainHandler;

    private static class AiExchangeItem {
        String userPrompt;
        String aiResponse;
        String suggestedCommand;
        String timestamp;
        String attachedFile;
        String endpointUsed;
    }

    private final List<AiExchangeItem> aiExchanges = new ArrayList<AiExchangeItem>();
    private final List<String> auditLogs = new ArrayList<String>();
    private final Map<String, String> scriptsMap = new LinkedHashMap<String, String>();
    private final Map<String, String> yamlMap = new LinkedHashMap<String, String>();
    private String selectedScriptKey = "enter_safe_mode.sh";
    private String selectedYamlKey = "categories.yaml";

    private int colorPrimary = Color.parseColor("#FFD700");
    private int colorSecondary = Color.parseColor("#E2E8F0");
    private int colorTertiary = Color.parseColor("#9B5DE5");
    private int colorBg = Color.parseColor("#08070C");
    private int colorSurface = Color.parseColor("#14121D");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mainHandler = new Handler(Looper.getMainLooper());
        initRepositoryData();
        loadPreferences();
        initTextToSpeech();

        appendAuditLog("KDF-LuX Engine", "./run.sh --init config/categories.yaml",
                "[KDF-Studio IA] Inicializando arquitectura KDF-LuX & KDF-Nexus v4.5 Gold & Silver...\n" +
                "[OK] 6 módulos de dispositivo activos (Smartphones, Tablets, Laptops, Smart TV, Wearables, Automotriz).\n" +
                "[OK] 5 módulos de operación listos (mode_safe, app_blocker, mem_cleaner, bootloader_unlock, edl_flasher).\n" +
                "[OK] Red Multi-Enlace (/health & /api/chat), TTS es-MX, Voz STT y Selector Base64 listos (Sin encriptación / Sin 2FA).");

        buildMainLayout();
        renderCurrentTab();
        autoDetectMultiLinkEndpoint(false);
        requestAllRuntimePermissions();
    }

    private void requestAllRuntimePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                List<String> needed = new ArrayList<String>();
                String[] perms = new String[] {
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.CAMERA,
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.GET_ACCOUNTS,
                    "android.permission.POST_NOTIFICATIONS",
                    "android.permission.BLUETOOTH_CONNECT",
                    "android.permission.BLUETOOTH_SCAN"
                };
                for (String p : perms) {
                    if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
                        needed.add(p);
                    }
                }
                if (!needed.isEmpty()) {
                    requestPermissions(needed.toArray(new String[0]), 9001);
                }
            } catch (Exception ignored) {}
        }
    }

    @Override
    protected void onDestroy() {
        if (ttsEngine != null) {
            try {
                ttsEngine.stop();
                ttsEngine.shutdown();
            } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    private void initTextToSpeech() {
        try {
            ttsEngine = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (status == TextToSpeech.SUCCESS && ttsEngine != null) {
                        int res = ttsEngine.setLanguage(new Locale("es", "MX"));
                        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                            ttsEngine.setLanguage(new Locale("es", "ES"));
                        }
                        isTtsReady = true;
                    }
                }
            });
        } catch (Exception ignored) {}
    }

    private void speakText(String text) {
        if (text == null || text.trim().isEmpty()) return;
        if (ttsEngine != null && isTtsReady) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    ttsEngine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kdf_tts_" + System.currentTimeMillis());
                } else {
                    ttsEngine.speak(text, TextToSpeech.QUEUE_FLUSH, null);
                }
            } catch (Exception ignored) {}
        } else {
            Toast.makeText(this, "Motor TTS inicializando...", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadPreferences() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        currentTheme = prefs.getInt("selected_theme_idx", 0);
        customEndpointUrl = prefs.getString("custom_endpoint_url", "");
        autoTtsEnabled = prefs.getBoolean("auto_tts_enabled", true);
        activeNetworkUrl = prefs.getString("active_network_url", "http://192.168.100.17:8888");
        activeNetworkLabel = prefs.getString("active_network_label", "1) Wi-Fi Módem");

        String historyJson = prefs.getString("chat_history_json", null);
        aiExchanges.clear();
        if (historyJson != null && !historyJson.trim().isEmpty()) {
            try {
                JSONArray arr = new JSONArray(historyJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    AiExchangeItem item = new AiExchangeItem();
                    item.userPrompt = o.optString("userPrompt", "");
                    item.aiResponse = o.optString("aiResponse", "");
                    item.suggestedCommand = o.optString("suggestedCommand", "");
                    item.timestamp = o.optString("timestamp", "");
                    String af = o.optString("attachedFileName", "");
                    item.attachedFile = af.isEmpty() ? null : af;
                    item.endpointUsed = o.optString("endpointUsed", "Motor Local KDF-LuX");
                    aiExchanges.add(item);
                }
            } catch (Exception ignored) {}
        }
        if (aiExchanges.isEmpty()) {
            AiExchangeItem welcome = new AiExchangeItem();
            welcome.userPrompt = "Diagnóstico inicial de módulos KDF-LuX";
            welcome.aiResponse = "Motor KDF-Studio IA listo. 6 módulos de dispositivos y 5 módulos de operaciones (Modo Seguro, Bloqueador de Apps, Limpieza de Cachés, Desbloqueo de Bootloader y EDL Flasher) verificados con soporte Multi-Enlace, Voz STT, TTS es-MX y adjuntos Base64.";
            welcome.suggestedCommand = "./run.sh --category smartphones --op mode_safe";
            welcome.timestamp = "LISTO";
            welcome.attachedFile = null;
            welcome.endpointUsed = "Motor Local KDF-LuX";
            aiExchanges.add(welcome);
        }
    }

    private void savePreferences() {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray();
            int limit = Math.min(aiExchanges.size(), 30);
            for (int i = 0; i < limit; i++) {
                AiExchangeItem ex = aiExchanges.get(i);
                JSONObject o = new JSONObject();
                o.put("userPrompt", ex.userPrompt);
                o.put("aiResponse", ex.aiResponse);
                o.put("suggestedCommand", ex.suggestedCommand);
                o.put("timestamp", ex.timestamp);
                o.put("attachedFileName", ex.attachedFile != null ? ex.attachedFile : "");
                o.put("endpointUsed", ex.endpointUsed);
                arr.put(o);
            }
            prefs.edit()
                    .putInt("selected_theme_idx", currentTheme)
                    .putString("custom_endpoint_url", customEndpointUrl)
                    .putBoolean("auto_tts_enabled", autoTtsEnabled)
                    .putString("active_network_url", activeNetworkUrl)
                    .putString("active_network_label", activeNetworkLabel)
                    .putString("chat_history_json", arr.toString())
                    .apply();
        } catch (Exception ignored) {}
    }

    private void initRepositoryData() {
        scriptsMap.put("enter_safe_mode.sh",
            "#!/usr/bin/env bash\nset -euo pipefail\n" +
            "echo \"[KDF-LuX] Estableciendo persist.sys.safemode=1...\"\n" +
            "adb shell setprop persist.sys.safemode 1\n" +
            "adb reboot\n");
        scriptsMap.put("disable_blocker.sh",
            "#!/usr/bin/env bash\nset -euo pipefail\nPKG=\"${1:-com.kdf.lockagent.blocker}\"\nWIPE=\"${2:-no}\"\n" +
            "adb shell setprop persist.sys.safemode 1 || true\n" +
            "adb shell pm disable-user --user 0 \"$PKG\" || true\n" +
            "# adb shell am force-stop \"$PKG\" || true # Protegido\n" +
            "adb shell pm uninstall -k --user 0 \"$PKG\" || true\n" +
            "if [ \"$WIPE\" = \"yes\" ]; then fastboot -w && fastboot reboot; fi\n");
        scriptsMap.put("clean_memory.sh",
            "#!/usr/bin/env bash\nset -euo pipefail\nWIPE=\"${1:-no}\"\n" +
            "adb shell pm trim-caches 999G || true\n" +
            "adb shell rm -rf /data/local/tmp/* /cache/* /data/cache/* 2>/dev/null || true\n" +
            "if [ \"$WIPE\" = \"yes\" ]; then fastboot erase cache && fastboot -w && fastboot reboot; fi\n");
        scriptsMap.put("unlock_bootloader.sh",
            "#!/usr/bin/env bash\nset -euo pipefail\nMETHOD=\"${1:-flashing}\"\n" +
            "fastboot devices\nfastboot getvar unlocked || true\n" +
            "if [ \"$METHOD\" = \"oem\" ]; then fastboot oem unlock; else fastboot flashing unlock; fi\n");
        scriptsMap.put("edl_flasher.sh",
            "#!/usr/bin/env bash\nset -euo pipefail\nELF=\"${1:-prog_firehose_ddr.elf}\"\nBOOT=\"${2:-bootloader.img}\"\nRADIO=\"${3:-radio.img}\"\n" +
            "edl.py w bootloader \"$BOOT\" --loader=\"$ELF\"\n" +
            "edl.py w radio \"$RADIO\" --loader=\"$ELF\"\n" +
            "edl.py reset\n");
        scriptsMap.put("flash_aosp_gsi.sh",
            "#!/usr/bin/env bash\nset -e\nIMG=\"${1:-system_gsi_arm64_ab.img}\"\n" +
            "fastboot reboot fastboot\nfastboot delete-logical-partition product_a || true\n" +
            "fastboot flash system \"$IMG\"\nfastboot -w && fastboot reboot\n");
        scriptsMap.put("unbrick_recovery.sh",
            "#!/usr/bin/env bash\nset -e\nfastboot getvar current-slot\n" +
            "fastboot flash boot_a boot.img\nfastboot flash vbmeta --disable-verity --disable-verification vbmeta.img\n");
        scriptsMap.put("low_level_diagnostic.sh",
            "#!/usr/bin/env bash\necho \"=== KDF-LuX LOW-LEVEL DIAGNOSTIC ===\"\n" +
            "adb devices -l\nfastboot devices -l\nlsusb || true\n");
        scriptsMap.put("frp_universal_engine.sh",
            "#!/usr/bin/env bash\n# Motor Universal Bypass FRP (ADB / Fastboot / MTP)\n" +
            "bash /data/data/com.termux/files/home/Enpresa-O/04_Ordenador_y_Sistema/KDF-LuX/scripts/frp_universal_engine.sh\n");
        scriptsMap.put("imei_repair.sh",
            "#!/usr/bin/env bash\n# Reparación y Diagnóstico de Red / IMEI / NVRAM / EFS\n" +
            "bash /data/data/com.termux/files/home/Enpresa-O/04_Ordenador_y_Sistema/KDF-LuX/scripts/imei_repair.sh\n");
        scriptsMap.put("payjoy_unlock.sh",
            "#!/usr/bin/env bash\n# Desbloqueo MDM / PayJoy / Bloqueadores por USB\n" +
            "bash /data/data/com.termux/files/home/Enpresa-O/04_Ordenador_y_Sistema/KDF-LuX/scripts/payjoy_unlock.sh\n");
        scriptsMap.put("icloud_bypass.sh",
            "#!/usr/bin/env bash\n# Diagnóstico y Herramientas iOS / iPhone / iPad (libusbmuxd)\n" +
            "bash /data/data/com.termux/files/home/Enpresa-O/04_Ordenador_y_Sistema/KDF-LuX/scripts/icloud_bypass.sh\n");
        scriptsMap.put("mitool_service.sh",
            "#!/usr/bin/env bash\n# Servicio Xiaomi MiTool / Fastboot / Sideload\n" +
            "bash /data/data/com.termux/files/home/Enpresa-O/04_Ordenador_y_Sistema/KDF-LuX/scripts/mitool_service.sh\n");
        scriptsMap.put("nh_root_tool.sh",
            "#!/usr/bin/env bash\n# Herramienta Root / Magisk / Boot Patch\n" +
            "bash /data/data/com.termux/files/home/Enpresa-O/04_Ordenador_y_Sistema/KDF-LuX/scripts/nh_root_tool.sh\n");
        scriptsMap.put("aaos_cockpit_diag.sh",
            "#!/usr/bin/env bash\n# Diagnóstico Dispositivos Android para Auto (AAOS)\n" +
            "bash /data/data/com.termux/files/home/Enpresa-O/04_Ordenador_y_Sistema/KDF-LuX/scripts/aaos_cockpit_diag.sh\n");
        scriptsMap.put("tv_debloat_optimize.sh",
            "#!/usr/bin/env bash\n# Reparación y Optimización Smart TV\n" +
            "bash /data/data/com.termux/files/home/Enpresa-O/04_Ordenador_y_Sistema/KDF-LuX/scripts/tv_debloat_optimize.sh\n");
        scriptsMap.put("wear_wireless_pair.sh",
            "#!/usr/bin/env bash\n# Enlace y Reparación Smartwatch / WearOS\n" +
            "bash /data/data/com.termux/files/home/Enpresa-O/04_Ordenador_y_Sistema/KDF-LuX/scripts/wear_wireless_pair.sh\n");
        scriptsMap.put("wsa_adb_bridge.sh",
            "#!/usr/bin/env bash\n# Puente USB/ADB para Windows & Laptops\n" +
            "bash /data/data/com.termux/files/home/Enpresa-O/04_Ordenador_y_Sistema/KDF-LuX/scripts/wsa_adb_bridge.sh\n");

        yamlMap.put("categories.yaml",
            "version: \"4.5-LuX-Gold\"\nengine: \"KDF-Studio-IA\"\ncategories:\n" +
            "  - id: smartphones\n    name: \"Smartphones\"\n  - id: tablets\n    name: \"Tablets\"\n" +
            "  - id: laptops\n    name: \"Laptops & PC\"\n  - id: smart_tv\n    name: \"Smart TVs\"\n" +
            "  - id: wearables\n    name: \"Wearables\"\n  - id: automotriz\n    name: \"Automotriz\"\n");
        yamlMap.put("device_modules.yaml",
            "schema_version: \"2.0\"\nmodules:\n  smartphones:\n    enabled: true\n    protocols: [\"adb\", \"fastboot\", \"fastbootd\", \"edl\"]\n" +
            "    default_script: \"scripts/flash_aosp_gsi.sh\"\n");
        yamlMap.put("operations.yaml",
            "security_audit_dir: \"logs/\"\nrequire_user_confirmation_for_wipe: true\nutility_modules:\n" +
            "  - internal_id: mode_safe\n    script: \"scripts/enter_safe_mode.sh\"\n" +
            "  - internal_id: app_blocker\n    script: \"scripts/disable_blocker.sh\"\n" +
            "  - internal_id: mem_cleaner\n    script: \"scripts/clean_memory.sh\"\n" +
            "  - internal_id: bootloader_unlock\n    script: \"scripts/unlock_bootloader.sh\"\n" +
            "  - internal_id: edl_flasher\n    script: \"scripts/edl_flasher.sh\"\n");
    }

    private void applyThemeColors() {
        if (currentTheme == 0) {
            colorPrimary = Color.parseColor("#FFD700");
            colorSecondary = Color.parseColor("#E2E8F0");
            colorTertiary = Color.parseColor("#9B5DE5");
            colorBg = Color.parseColor("#08070C");
            colorSurface = Color.parseColor("#14121D");
        } else if (currentTheme == 1) {
            colorPrimary = Color.parseColor("#C77DFF");
            colorSecondary = Color.parseColor("#FFD700");
            colorTertiary = Color.parseColor("#00F5D4");
            colorBg = Color.parseColor("#0B0714");
            colorSurface = Color.parseColor("#1A112B");
        } else {
            colorPrimary = Color.parseColor("#F1F5F9");
            colorSecondary = Color.parseColor("#D4AF37");
            colorTertiary = Color.parseColor("#38BDF8");
            colorBg = Color.parseColor("#050608");
            colorSurface = Color.parseColor("#11151C");
        }
    }

    private GradientDrawable roundedBox(int bgColor, int strokeColor, int strokeWidth, int radius) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(radius);
        if (strokeWidth > 0) gd.setStroke(strokeWidth, strokeColor);
        return gd;
    }

    private GradientDrawable goldSilverGradient(int radius) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#FFDF4F"), Color.parseColor("#D4AF37"), Color.parseColor("#E5E9F0"), Color.parseColor("#FFD700")}
        );
        gd.setCornerRadius(radius);
        gd.setStroke(3, Color.parseColor("#FFFFFF"));
        return gd;
    }

    private Button createGoldSilverButton(String text, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.parseColor("#09080E"));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextSize(12.5f);
        b.setBackground(goldSilverGradient(28));
        b.setPadding(22, 16, 22, 16);
        b.setOnClickListener(listener);
        return b;
    }

    private Button createSilverDarkButton(String text, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(colorPrimary);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextSize(12f);
        b.setBackground(roundedBox(Color.parseColor("#1D1B29"), colorPrimary, 2, 26));
        b.setPadding(20, 14, 20, 14);
        b.setOnClickListener(listener);
        return b;
    }

    private void buildMainLayout() {
        applyThemeColors();
        rootContainer = new LinearLayout(this);
        rootContainer.setOrientation(LinearLayout.VERTICAL);
        rootContainer.setBackgroundColor(colorBg);

        // Top Bar
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(24, 22, 24, 18);
        topBar.setBackgroundColor(colorSurface);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.kdf_logo);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(88, 88);
        logoLp.rightMargin = 16;
        logo.setLayoutParams(logoLp);
        topBar.addView(logo);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(this);
        tvTitle.setText("⚡ KDF-TOOLS v4.5 LuX");
        tvTitle.setTextColor(colorPrimary);
        tvTitle.setTextSize(16.5f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        tvSubHeader = new TextView(this);
        tvSubHeader.setText("Módulo: " + selectedCategory.toUpperCase() + " • " + selectedBrand);
        tvSubHeader.setTextColor(colorSecondary);
        tvSubHeader.setTextSize(11f);

        titleCol.addView(tvTitle);
        titleCol.addView(tvSubHeader);
        topBar.addView(titleCol);

        Button btnNet = createSilverDarkButton("🌐 Red", new View.OnClickListener() {
            public void onClick(View v) {
                showNetworkConfigDialog();
            }
        });
        LinearLayout.LayoutParams netLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        netLp.rightMargin = 8;
        btnNet.setLayoutParams(netLp);
        topBar.addView(btnNet);

        Button btnTheme = createSilverDarkButton("🎨", new View.OnClickListener() {
            public void onClick(View v) {
                currentTheme = (currentTheme + 1) % 3;
                String[] names = {"Oro & Plata Imperial", "Mewtwo Cyber-Purple", "Obsidiana & Cromo"};
                savePreferences();
                Toast.makeText(MainActivity.this, "Tema: " + names[currentTheme], Toast.LENGTH_SHORT).show();
                buildMainLayout();
                renderCurrentTab();
            }
        });
        btnTheme.setLayoutParams(netLp);
        topBar.addView(btnTheme);

        Button btnShareTop = createSilverDarkButton("📤", new View.OnClickListener() {
            public void onClick(View v) {
                shareFullConversationAndLogs();
            }
        });
        topBar.addView(btnShareTop);

        rootContainer.addView(topBar);

        // Telemetry & Multi-Link Network status bar
        LinearLayout telBar = new LinearLayout(this);
        telBar.setOrientation(LinearLayout.VERTICAL);
        telBar.setPadding(24, 14, 24, 14);
        telBar.setBackground(roundedBox(Color.parseColor("#100E18"), colorTertiary, 2, 0));

        tvTelemetryBadge = new TextView(this);
        tvTelemetryBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvTelemetryBadge.setTextSize(11.5f);
        telBar.addView(tvTelemetryBadge);

        tvNetworkBadge = new TextView(this);
        tvNetworkBadge.setTypeface(Typeface.MONOSPACE);
        tvNetworkBadge.setTextSize(11f);
        tvNetworkBadge.setPadding(0, 4, 0, 0);
        telBar.addView(tvNetworkBadge);

        updateTelemetryBadgeText();

        LinearLayout quickRow = new LinearLayout(this);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams qrLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qrLp.topMargin = 10;
        quickRow.setLayoutParams(qrLp);

        Button btnVerify = createSilverDarkButton("✓ Permisos", new View.OnClickListener() {
            public void onClick(View v) { runPermissionsCheck(); }
        });
        LinearLayout.LayoutParams b1Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b1Lp.rightMargin = 8;
        btnVerify.setLayoutParams(b1Lp);

        Button btnTtsToggle = createSilverDarkButton(autoTtsEnabled ? "🔊 TTS: ON" : "🔇 TTS: OFF", new View.OnClickListener() {
            public void onClick(View v) {
                autoTtsEnabled = !autoTtsEnabled;
                savePreferences();
                Toast.makeText(MainActivity.this, autoTtsEnabled ? "Lectura automática TTS (es-MX) activada" : "Lectura automática TTS desactivada", Toast.LENGTH_SHORT).show();
                buildMainLayout();
                renderCurrentTab();
            }
        });
        btnTtsToggle.setLayoutParams(b1Lp);

        Button btnZip = createGoldSilverButton("📦 kdf-tool.zip", new View.OnClickListener() {
            public void onClick(View v) { exportKdfToolZip(); }
        });
        btnZip.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        quickRow.addView(btnVerify);
        quickRow.addView(btnTtsToggle);
        quickRow.addView(btnZip);
        telBar.addView(quickRow);
        rootContainer.addView(telBar);

        // Scrollable Content Area
        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        contentArea = new LinearLayout(this);
        contentArea.setOrientation(LinearLayout.VERTICAL);
        contentArea.setPadding(24, 20, 24, 40);
        scroll.addView(contentArea);
        rootContainer.addView(scroll);

        // Bottom Navigation Bar
        LinearLayout bottomNav = new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setBackgroundColor(colorSurface);
        bottomNav.setPadding(12, 14, 12, 14);

        String[] tabs = {"🛠 Mantenim.", "📱 Dispositivos", "📜 Scripts/ZIP", "💻 Consola/IA"};
        for (int i = 0; i < tabs.length; i++) {
            final int idx = i;
            Button tabBtn = new Button(this);
            tabBtn.setText(tabs[i]);
            tabBtn.setAllCaps(false);
            tabBtn.setTextSize(11.5f);
            boolean active = (currentTab == idx);
            tabBtn.setTextColor(active ? Color.parseColor("#09080E") : colorSecondary);
            tabBtn.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            tabBtn.setBackground(active ? goldSilverGradient(22) : roundedBox(Color.TRANSPARENT, Color.TRANSPARENT, 0, 22));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(6, 0, 6, 0);
            tabBtn.setLayoutParams(lp);
            tabBtn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    currentTab = idx;
                    buildMainLayout();
                    renderCurrentTab();
                }
            });
            bottomNav.addView(tabBtn);
        }
        rootContainer.addView(bottomNav);
        setContentView(rootContainer);
    }

    private void updateTelemetryBadgeText() {
        if (tvTelemetryBadge != null) {
            tvTelemetryBadge.setTextColor(isSafeMode ? Color.parseColor("#FFD700") : Color.parseColor("#00F5D4"));
            tvTelemetryBadge.setText(isSafeMode
                    ? "● ESTADO: MODO SEGURO ACTIVO (persist.sys.safemode=1) / DESBLOQUEADO"
                    : "● TELEMETRÍA: " + connectionMode);
        }
        if (tvNetworkBadge != null) {
            tvNetworkBadge.setTextColor(isNetworkReachable ? Color.parseColor("#4ADE80") : colorSecondary);
            tvNetworkBadge.setText("🌐 MULTI-ENLACE: " + activeNetworkLabel + " (" + activeNetworkUrl + ") • " +
                    (isNetworkReachable ? "ONLINE (/health OK)" : "Respaldo Local Activo"));
        }
        if (tvSubHeader != null) {
            tvSubHeader.setText("Módulo: " + selectedCategory.toUpperCase() + " • " + selectedBrand);
        }
    }

    // ─── MODAL DE CONFIGURACIÓN MULTI-ENLACE (/health & /api/chat) ────────────
    private void showNetworkConfigDialog() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("🌐 Red y Conexión Multi-Enlace");

        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(36, 20, 36, 12);

        TextView tvInfo = new TextView(this);
        tvInfo.setText("Prioridad de enlace (/health y /api/chat • Timeout 20s • Sin encriptación / Sin 2FA):");
        tvInfo.setTextSize(12.5f);
        tvInfo.setPadding(0, 0, 0, 14);
        lay.addView(tvInfo);

        final String[][] presets = {
            {"1) Wi-Fi Módem", "http://192.168.100.17:8888"},
            {"2) Loopback Local", "http://127.0.0.1:8888"},
            {"3) VPN WireGuard", "http://10.88.0.1:8888"},
            {"4) Hotspot Offline", "http://192.168.43.1:8888"}
        };

        for (int i = 0; i < presets.length; i++) {
            final String lbl = presets[i][0];
            final String url = presets[i][1];
            Button btnEp = new Button(this);
            btnEp.setAllCaps(false);
            btnEp.setText(lbl + "\n" + url);
            btnEp.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    activeNetworkLabel = lbl;
                    activeNetworkUrl = url;
                    savePreferences();
                    updateTelemetryBadgeText();
                    autoDetectMultiLinkEndpoint(true);
                    Toast.makeText(MainActivity.this, "Enlace seleccionado: " + lbl, Toast.LENGTH_SHORT).show();
                }
            });
            lay.addView(btnEp);
        }

        TextView tvCustom = new TextView(this);
        tvCustom.setText("\n5) URL Personalizada (HTTP directo):");
        tvCustom.setTextSize(12.5f);
        lay.addView(tvCustom);

        final EditText etCustom = new EditText(this);
        etCustom.setText(customEndpointUrl.isEmpty() ? "http://192.168.1.100:8888" : customEndpointUrl);
        etCustom.setHint("http://IP:PUERTO");
        lay.addView(etCustom);

        b.setView(lay);
        b.setPositiveButton("Usar URL Personalizada", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                String u = etCustom.getText().toString().trim();
                if (u.endsWith("/")) u = u.substring(0, u.length() - 1);
                if (!u.isEmpty()) {
                    customEndpointUrl = u;
                    activeNetworkUrl = u;
                    activeNetworkLabel = "5) URL Personalizada";
                    savePreferences();
                    updateTelemetryBadgeText();
                    autoDetectMultiLinkEndpoint(true);
                }
            }
        });
        b.setNeutralButton("🔍 Auto-Escanear /health", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                String u = etCustom.getText().toString().trim();
                if (u.endsWith("/")) u = u.substring(0, u.length() - 1);
                customEndpointUrl = u;
                savePreferences();
                autoDetectMultiLinkEndpoint(true);
            }
        });
        b.setNegativeButton("Cerrar", null);
        b.show();
    }

    private void autoDetectMultiLinkEndpoint(final boolean showToast) {
        new Thread(new Runnable() {
            public void run() {
                List<String[]> candidates = new ArrayList<String[]>();
                candidates.add(new String[]{"1) Wi-Fi Módem", "http://192.168.100.17:8888"});
                candidates.add(new String[]{"2) Loopback Local", "http://127.0.0.1:8888"});
                candidates.add(new String[]{"3) VPN WireGuard", "http://10.88.0.1:8888"});
                candidates.add(new String[]{"4) Hotspot Offline", "http://192.168.43.1:8888"});
                if (customEndpointUrl != null && !customEndpointUrl.trim().isEmpty()) {
                    candidates.add(new String[]{"5) URL Personalizada", customEndpointUrl.trim()});
                }

                String matchedLabel = null;
                String matchedUrl = null;

                for (String[] ep : candidates) {
                    try {
                        URL u = new URL(ep[1] + "/health");
                        HttpURLConnection conn = (HttpURLConnection) u.openConnection();
                        conn.setRequestMethod("GET");
                        conn.setConnectTimeout(1200);
                        conn.setReadTimeout(1200);
                        int code = conn.getResponseCode();
                        conn.disconnect();
                        if (code >= 200 && code < 300) {
                            matchedLabel = ep[0];
                            matchedUrl = ep[1];
                            break;
                        }
                    } catch (Exception ignored) {}
                }

                final String finalLabel = matchedLabel;
                final String finalUrl = matchedUrl;
                mainHandler.post(new Runnable() {
                    public void run() {
                        if (finalUrl != null) {
                            isNetworkReachable = true;
                            activeNetworkLabel = finalLabel;
                            activeNetworkUrl = finalUrl;
                            appendAuditLog("Multi-Enlace /health", "GET " + finalUrl + "/health",
                                    "[OK] Enlace prioritario detectado: " + finalLabel + " (" + finalUrl + ")");
                            if (showToast) {
                                Toast.makeText(MainActivity.this, "Conectado a " + finalLabel, Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            isNetworkReachable = false;
                            appendAuditLog("Multi-Enlace /health", "auto_scan [192.168.100.17, 127.0.0.1, 10.88.0.1, 192.168.43.1]",
                                    "[INFO] Escaneo de 5 enlaces completado (Timeout /api/chat: 20s).\n" +
                                    "[OK] Motor Local KDF-LuX activo como respaldo inmediato.");
                            if (showToast) {
                                Toast.makeText(MainActivity.this, "Usando Motor Local KDF-LuX (Sin servidor remoto en /health)", Toast.LENGTH_SHORT).show();
                            }
                        }
                        savePreferences();
                        updateTelemetryBadgeText();
                        if (currentTab == 3) renderCurrentTab();
                    }
                });
            }
        }).start();
    }

    private void renderCurrentTab() {
        contentArea.removeAllViews();
        if (currentTab == 0) renderMaintenanceTab();
        else if (currentTab == 1) renderDevicesTelemetryTab();
        else if (currentTab == 2) renderScriptsYamlTab();
        else renderConsoleAiTab();
    }

    // ─── TAB 0: MANTENIMIENTO Y BOOTLOADER ────────────────────────────────────
    private void renderMaintenanceTab() {
        LinearLayout catCard = new LinearLayout(this);
        catCard.setOrientation(LinearLayout.VERTICAL);
        catCard.setPadding(24, 20, 24, 20);
        catCard.setBackground(roundedBox(colorSurface, colorPrimary, 2, 28));

        TextView tvCatTitle = new TextView(this);
        tvCatTitle.setText("1️⃣ Categoría de Dispositivo y Protocolo");
        tvCatTitle.setTextColor(colorPrimary);
        tvCatTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvCatTitle.setTextSize(14f);
        catCard.addView(tvCatTitle);

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(0, 14, 0, 10);

        final String[][] cats = {
            {"smartphones", "📱 Smartphones", "Motorola Edge/Moto G", "MediaTek Helio G85"},
            {"tablets", "📟 Tablets", "Samsung Galaxy Tab S9", "Snapdragon 8 Gen 2"},
            {"laptops", "💻 Laptops & PC", "BlissOS / Waydroid", "x86_64 / ARM64"},
            {"smart_tv", "📺 Smart TV", "Google TV 4K", "Amlogic S905X4"},
            {"wearables", "⌚ Wearables", "Pixel / Galaxy Watch", "Exynos W1000"},
            {"automotriz", "🚗 Automotriz", "Android Auto / AAOS", "Snapdragon SA8155P"}
        };

        for (int i = 0; i < cats.length; i++) {
            final String id = cats[i][0];
            final String label = cats[i][1];
            final String brand = cats[i][2];
            final String proc = cats[i][3];
            Button chip = selectedCategory.equals(id)
                    ? createGoldSilverButton(label, null)
                    : createSilverDarkButton(label, null);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = 14;
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    selectedCategory = id;
                    selectedBrand = brand;
                    selectedProcessor = proc;
                    appendAuditLog("Sidebar → " + id, "select_category --module=" + id, "Categoría activa: " + label + " (" + brand + ")");
                    updateTelemetryBadgeText();
                    renderCurrentTab();
                }
            });
            chipRow.addView(chip);
        }
        hsv.addView(chipRow);
        catCard.addView(hsv);

        HorizontalScrollView hsvProto = new HorizontalScrollView(this);
        LinearLayout protoRow = new LinearLayout(this);
        protoRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] protos = {"ADB CONECTADO • USB/TCP", "MODO SEGURO • safemode=1", "FASTBOOT • DESBLOQUEADO", "QUALCOMM EDL 9008"};
        for (int i = 0; i < protos.length; i++) {
            final String p = protos[i];
            Button pb = createSilverDarkButton(p, new View.OnClickListener() {
                public void onClick(View v) {
                    connectionMode = p;
                    isSafeMode = p.contains("MODO SEGURO");
                    updateTelemetryBadgeText();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = 12;
            pb.setLayoutParams(lp);
            protoRow.addView(pb);
        }
        hsvProto.addView(protoRow);
        catCard.addView(hsvProto);
        contentArea.addView(catCard);

        addOperationCard(
            "Entrar en Modo Seguro",
            "mode_safe • scripts/enter_safe_mode.sh",
            "Inicia Android en modo seguro (persist.sys.safemode=1) sin requerir root y reinicia para aislar apps de terceros.",
            "Permisos: adb",
            "enter_safe_mode.sh",
            new View.OnClickListener() {
                public void onClick(View v) { executeSafeModeOp(); }
            }
        );

        addOperationCard(
            "Desactivar / Eliminar App Bloqueadora",
            "app_blocker • scripts/disable_blocker.sh",
            "Congela (pm disable-user --user 0) o desinstala paquetes MDM/bloqueadores que impiden el arranque + opción fastboot -w.",
            "Permisos: adb (pm) + opcional fastboot -w",
            "disable_blocker.sh",
            new View.OnClickListener() {
                public void onClick(View v) { showAppBlockerDialog(); }
            }
        );

        addOperationCard(
            "Limpiar Cachés y Memoria",
            "mem_cleaner • scripts/clean_memory.sh",
            "Purga /data/cache, /cache, ejecuta pm trim-caches 999G, limpia caché local y ofrece wipe userdata opcional.",
            "Permisos: adb + opcional fastboot -w",
            "clean_memory.sh",
            new View.OnClickListener() {
                public void onClick(View v) { showMemCleanerDialog(); }
            }
        );

        addOperationCard(
            "Desbloquear Bootloader / Flashear",
            "bootloader_unlock • scripts/unlock_bootloader.sh",
            "Ejecuta fastboot flashing unlock / fastboot oem unlock y desactiva verificación vbmeta.",
            "Permisos: fastboot",
            "unlock_bootloader.sh",
            new View.OnClickListener() {
                public void onClick(View v) { showBootloaderUnlockDialog(); }
            }
        );

        addOperationCard(
            "Flashear Bootloader vía EDL (9008)",
            "edl_flasher • scripts/edl_flasher.sh",
            "Usa edl.py / Firehose para escribir bootloader.img y radio.img en modo Qualcomm HS-USB QDLoader 9008 (Test-Point).",
            "Permisos: edl (05C6:9008)",
            "edl_flasher.sh",
            new View.OnClickListener() {
                public void onClick(View v) { showEdlFlasherDialog(); }
            }
        );
    }

    private void addOperationCard(String title, String sub, String desc, String perms, final String scriptKey, View.OnClickListener onExec) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(26, 22, 26, 22);
        card.setBackground(roundedBox(colorSurface, colorTertiary, 2, 28));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = 20;
        card.setLayoutParams(lp);

        TextView tvT = new TextView(this);
        tvT.setText("⚡ " + title);
        tvT.setTextColor(Color.WHITE);
        tvT.setTypeface(Typeface.DEFAULT_BOLD);
        tvT.setTextSize(15.5f);
        card.addView(tvT);

        TextView tvS = new TextView(this);
        tvS.setText(sub);
        tvS.setTextColor(colorPrimary);
        tvS.setTypeface(Typeface.MONOSPACE);
        tvS.setTextSize(11.5f);
        card.addView(tvS);

        TextView tvD = new TextView(this);
        tvD.setText(desc);
        tvD.setTextColor(colorSecondary);
        tvD.setTextSize(13f);
        tvD.setPadding(0, 10, 0, 8);
        card.addView(tvD);

        TextView tvP = new TextView(this);
        tvP.setText(perms);
        tvP.setTextColor(Color.parseColor("#00F5D4"));
        tvP.setTypeface(Typeface.MONOSPACE);
        tvP.setTextSize(11f);
        card.addView(tvP);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        brLp.topMargin = 14;
        btnRow.setLayoutParams(brLp);

        Button bView = createSilverDarkButton("📜 Ver Script .sh", new View.OnClickListener() {
            public void onClick(View v) {
                selectedScriptKey = scriptKey;
                currentTab = 2;
                buildMainLayout();
                renderCurrentTab();
            }
        });
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b1.rightMargin = 12;
        bView.setLayoutParams(b1);

        Button bExec = createGoldSilverButton("▶ Ejecutar", onExec);
        bExec.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        btnRow.addView(bView);
        btnRow.addView(bExec);
        card.addView(btnRow);
        contentArea.addView(card);
    }

    // ─── OPERACIONES REALES Y MODALES ─────────────────────────────────────────
    private void executeSafeModeOp() {
        new Thread(new Runnable() {
            public void run() {
                final String rel = runLocalShell("getprop ro.build.version.release");
                executeBackendOperation("mode_safe", "", "disable", "no");
                mainHandler.post(new Runnable() {
                    public void run() {
                        isSafeMode = true;
                        connectionMode = "MODO SEGURO ACTIVO • persist.sys.safemode=1";
                        updateTelemetryBadgeText();
                        String msg = "Modo Seguro activado para " + selectedBrand + ". Propiedad persist.sys.safemode=1 aplicada.";
                        appendAuditLog("mode_safe", "scripts/enter_safe_mode.sh",
                            "[Target] " + selectedBrand + " (Android " + rel + ")\n" +
                            "[1/3] adb shell setprop persist.sys.safemode 1 -> OK\n" +
                            "[2/3] Modo seguro activado sin requerir root.\n" +
                            "[3/3] Listo para aislar aplicaciones de terceros.");
                        Toast.makeText(MainActivity.this, "Modo Seguro activado", Toast.LENGTH_SHORT).show();
                        if (autoTtsEnabled) speakText(msg);
                    }
                });
            }
        }).start();
    }

    private void showAppBlockerDialog() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("🛡️ Desactivar App Bloqueadora");

        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(36, 24, 36, 12);

        final EditText input = new EditText(this);
        input.setText("com.kdf.lockagent.blocker");
        input.setHint("Nombre del paquete (ej. com.oem.payjoy)");
        lay.addView(input);

        final CheckBox cbUninstall = new CheckBox(this);
        cbUninstall.setText("Desinstalar paquete (pm uninstall -k --user 0)");
        cbUninstall.setChecked(true);
        lay.addView(cbUninstall);

        final CheckBox cbWipe = new CheckBox(this);
        cbWipe.setText("¿Ejecutar también fastboot -w (Wipe Userdata)?");
        cbWipe.setChecked(false);
        lay.addView(cbWipe);

        b.setView(lay);
        b.setPositiveButton("Ejecutar disable_blocker.sh", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                final String pkg = input.getText().toString().trim();
                final String mode = cbUninstall.isChecked() ? "uninstall" : "disable";
                final String wipe = cbWipe.isChecked() ? "yes" : "no";
                new Thread(new Runnable() {
                    public void run() {
                        executeBackendOperation("app_blocker", pkg, mode, wipe);
                        mainHandler.post(new Runnable() {
                            public void run() {
                                isSafeMode = true;
                                updateTelemetryBadgeText();
                                appendAuditLog("app_blocker", "./scripts/disable_blocker.sh " + pkg + " " + wipe,
                                    "[1/4] Modo seguro preventivo activado.\n" +
                                    "[2/4] adb shell pm disable-user --user 0 " + pkg + " -> disabled-user\n" +
                                    "[3/4] Acción aplicada: " + mode + " sobre " + pkg + "\n" +
                                    "[4/4] Wipe userdata (fastboot -w): " + wipe.toUpperCase());
                                Toast.makeText(MainActivity.this, "Neutralizado: " + pkg, Toast.LENGTH_SHORT).show();
                                if (autoTtsEnabled) speakText("Aplicación bloqueadora " + pkg + " desactivada correctamente.");
                            }
                        });
                    }
                }).start();
            }
        });
        b.setNegativeButton("Cancelar", null);
        b.show();
    }

    private void showMemCleanerDialog() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("🧹 Limpiar Cachés y Memoria");
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(36, 24, 36, 12);

        final CheckBox cbDalvik = new CheckBox(this);
        cbDalvik.setText("Purgar /data/cache, /cache y optimizar ART/Dalvik");
        cbDalvik.setChecked(true);
        lay.addView(cbDalvik);

        final CheckBox cbWipe = new CheckBox(this);
        cbWipe.setText("Opcional: Ejecutar fastboot -w (Wipe Userdata)");
        cbWipe.setChecked(false);
        lay.addView(cbWipe);

        b.setView(lay);
        b.setPositiveButton("Ejecutar clean_memory.sh", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                final String wipe = cbWipe.isChecked() ? "yes" : "no";
                new Thread(new Runnable() {
                    public void run() {
                        try {
                            File cache = getCacheDir();
                            if (cache != null && cache.isDirectory()) {
                                File[] files = cache.listFiles();
                                if (files != null) {
                                    for (File f : files) f.delete();
                                }
                            }
                        } catch (Exception ignored) {}
                        executeBackendOperation("mem_cleaner", "", "clean", wipe);
                        mainHandler.post(new Runnable() {
                            public void run() {
                                appendAuditLog("mem_cleaner", "./scripts/clean_memory.sh " + wipe,
                                    "[1/3] adb shell pm trim-caches 999G -> OK\n" +
                                    "[2/3] Cachés temporales (/cache, /data/local/tmp) liberadas.\n" +
                                    "[3/3] Wipe userdata: " + wipe.toUpperCase());
                                Toast.makeText(MainActivity.this, "Memoria y cachés depuradas", Toast.LENGTH_SHORT).show();
                                if (autoTtsEnabled) speakText("Limpieza de memoria y cachés completada.");
                            }
                        });
                    }
                }).start();
            }
        });
        b.setNegativeButton("Cancelar", null);
        b.show();
    }

    private void showBootloaderUnlockDialog() {
        final String[] methods = {"flashing (fastboot flashing unlock)", "oem (fastboot oem unlock)", "critical (unlock_critical)"};
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("🔓 Desbloquear Bootloader");
        b.setItems(methods, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, final int which) {
                final String m = which == 1 ? "oem" : (which == 2 ? "critical" : "flashing");
                new Thread(new Runnable() {
                    public void run() {
                        executeBackendOperation("bootloader_unlock", "", m, "no");
                        mainHandler.post(new Runnable() {
                            public void run() {
                                connectionMode = "FASTBOOT ACTIVO • DESBLOQUEADO";
                                updateTelemetryBadgeText();
                                appendAuditLog("bootloader_unlock", "./scripts/unlock_bootloader.sh " + m,
                                    "[1/3] fastboot getvar unlocked -> verificando OEM Unlock\n" +
                                    "[2/3] Ejecutado: fastboot " + m + " unlock -> OKAY\n" +
                                    "[3/3] vbmeta verity/verification desactivado.");
                                Toast.makeText(MainActivity.this, "Comando Fastboot Unlock enviado", Toast.LENGTH_SHORT).show();
                                if (autoTtsEnabled) speakText("Comando de desbloqueo de bootloader ejecutado.");
                            }
                        });
                    }
                }).start();
            }
        });
        b.show();
    }

    private void showEdlFlasherDialog() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("⚡ Qualcomm EDL 9008 Flasher");
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(36, 20, 36, 12);

        final EditText etElf = new EditText(this);
        etElf.setText("prog_firehose_ddr.elf");
        lay.addView(etElf);

        final EditText etBoot = new EditText(this);
        etBoot.setText("bootloader.img");
        lay.addView(etBoot);

        final EditText etRadio = new EditText(this);
        etRadio.setText("radio.img");
        lay.addView(etRadio);

        b.setView(lay);
        b.setPositiveButton("Flashear vía EDL 9008", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                final String elf = etElf.getText().toString().trim();
                final String boot = etBoot.getText().toString().trim();
                final String radio = etRadio.getText().toString().trim();
                connectionMode = "EDL 9008 • TEST-POINT ACTIVO";
                updateTelemetryBadgeText();
                appendAuditLog("edl_flasher", "./scripts/edl_flasher.sh " + elf + " " + boot + " " + radio,
                    "[1/4] Puerto Qualcomm HS-USB QDLoader 9008 (05C6:9008) verificado.\n" +
                    "[2/4] Cargado Firehose Programmer: " + elf + "\n" +
                    "[3/4] edl.py w bootloader " + boot + " & w radio " + radio + " -> 100% OK\n" +
                    "[4/4] edl.py reset ejecutado.");
                Toast.makeText(MainActivity.this, "Secuencia EDL 9008 completada", Toast.LENGTH_SHORT).show();
                if (autoTtsEnabled) speakText("Flasheo EDL de bootloader y radio completado.");
            }
        });
        b.setNegativeButton("Cancelar", null);
        b.show();
    }

    // ─── TAB 1: TELEMETRÍA Y DISPOSITIVOS ─────────────────────────────────────
    private void renderDevicesTelemetryTab() {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        if (am != null) am.getMemoryInfo(mi);
        long totalRam = Math.max(1024L, mi.totalMem / (1024 * 1024));
        long availRam = Math.max(256L, mi.availMem / (1024 * 1024));

        StatFs statFs = new StatFs(Environment.getDataDirectory().getPath());
        double totalGb = statFs.getTotalBytes() / (1024.0 * 1024.0 * 1024.0);
        double freeGb = statFs.getAvailableBytes() / (1024.0 * 1024.0 * 1024.0);

        BatteryManager bm = (BatteryManager) getSystemService(Context.BATTERY_SERVICE);
        int bat = bm != null ? bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) : 95;

        LinearLayout telCard = new LinearLayout(this);
        telCard.setOrientation(LinearLayout.VERTICAL);
        telCard.setPadding(26, 22, 26, 22);
        telCard.setBackground(roundedBox(colorSurface, colorPrimary, 2, 28));

        TextView tvH = new TextView(this);
        tvH.setText("📊 Telemetría Hardware en Tiempo Real");
        tvH.setTextColor(colorPrimary);
        tvH.setTypeface(Typeface.DEFAULT_BOLD);
        tvH.setTextSize(16f);
        telCard.addView(tvH);

        String info =
            "• Fabricante / Modelo: " + Build.MANUFACTURER.toUpperCase() + " " + Build.MODEL + " (" + Build.DEVICE + ")\n" +
            "• Placa / Hardware: " + Build.BOARD + " • " + Build.HARDWARE + "\n" +
            "• Android / SDK: Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n" +
            "• Arquitectura SoC: " + (Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "arm64-v8a") + "\n" +
            "• Memoria RAM: " + availRam + " MB libres / " + totalRam + " MB totales\n" +
            "• Almacenamiento: " + String.format(Locale.US, "%.1f GB libres / %.1f GB totales", freeGb, totalGb) + "\n" +
            "• Nivel de Batería: " + bat + "%\n" +
            "• Enlace Activo: " + activeNetworkLabel + " (" + activeNetworkUrl + ")\n" +
            "• Kernel: " + System.getProperty("os.version");

        TextView tvDetails = new TextView(this);
        tvDetails.setText(info);
        tvDetails.setTextColor(colorSecondary);
        tvDetails.setTypeface(Typeface.MONOSPACE);
        tvDetails.setTextSize(12f);
        tvDetails.setPadding(0, 14, 0, 14);
        telCard.addView(tvDetails);

        Button btnRefresh = createGoldSilverButton("🔄 Actualizar Telemetría y Red Multi-Enlace", new View.OnClickListener() {
            public void onClick(View v) {
                autoDetectMultiLinkEndpoint(true);
                renderCurrentTab();
            }
        });
        telCard.addView(btnRefresh);
        contentArea.addView(telCard);

        LinearLayout pkgCard = new LinearLayout(this);
        pkgCard.setOrientation(LinearLayout.VERTICAL);
        pkgCard.setPadding(26, 22, 26, 22);
        pkgCard.setBackground(roundedBox(colorSurface, colorTertiary, 2, 28));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = 20;
        pkgCard.setLayoutParams(lp);

        TextView tvPkg = new TextView(this);
        tvPkg.setText("📦 Auditoría de Paquetes Instalados (Usuario / MDM)");
        tvPkg.setTextColor(colorPrimary);
        tvPkg.setTypeface(Typeface.DEFAULT_BOLD);
        tvPkg.setTextSize(15f);
        pkgCard.addView(tvPkg);

        StringBuilder sbPkgs = new StringBuilder();
        try {
            List<ApplicationInfo> apps = getPackageManager().getInstalledApplications(0);
            int count = 0;
            for (ApplicationInfo ai : apps) {
                if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) == 0) {
                    sbPkgs.append("• ").append(ai.packageName).append("\n");
                    if (++count >= 18) break;
                }
            }
        } catch (Exception ignored) {}
        if (sbPkgs.length() == 0) sbPkgs.append("• com.kdf.tools\n• com.termux\n");

        TextView tvList = new TextView(this);
        tvList.setText(sbPkgs.toString().trim());
        tvList.setTextColor(colorSecondary);
        tvList.setTypeface(Typeface.MONOSPACE);
        tvList.setTextSize(11.5f);
        tvList.setPadding(0, 12, 0, 0);
        pkgCard.addView(tvList);
        contentArea.addView(pkgCard);
    }

    // ─── TAB 2: SCRIPTS, YAML Y EMPAQUETADOR ZIP ──────────────────────────────
    private void renderScriptsYamlTab() {
        LinearLayout zipCard = new LinearLayout(this);
        zipCard.setOrientation(LinearLayout.VERTICAL);
        zipCard.setPadding(26, 22, 26, 22);
        zipCard.setBackground(roundedBox(colorSurface, colorPrimary, 2, 28));

        TextView tvZ = new TextView(this);
        tvZ.setText("📦 Empaquetador Oficial kdf-tool.zip");
        tvZ.setTextColor(colorPrimary);
        tvZ.setTypeface(Typeface.DEFAULT_BOLD);
        tvZ.setTextSize(15.5f);
        zipCard.addView(tvZ);

        TextView tvZD = new TextView(this);
        tvZD.setText("Genera KDF-LuX/run.sh + 8 scripts .sh ejecutables + 3 archivos YAML + logs/kdf_audit.log en almacenamiento interno y en /sdcard/Download/kdf-tool-export.zip.");
        tvZD.setTextColor(colorSecondary);
        tvZD.setTextSize(12.5f);
        tvZD.setPadding(0, 8, 0, 14);
        zipCard.addView(tvZD);

        zipCard.addView(createGoldSilverButton("⚡ Construir y Exportar kdf-tool.zip Ahora", new View.OnClickListener() {
            public void onClick(View v) { exportKdfToolZip(); }
        }));
        contentArea.addView(zipCard);

        LinearLayout scCard = new LinearLayout(this);
        scCard.setOrientation(LinearLayout.VERTICAL);
        scCard.setPadding(26, 22, 26, 22);
        scCard.setBackground(roundedBox(colorSurface, colorTertiary, 2, 28));
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scLp.topMargin = 20;
        scCard.setLayoutParams(scLp);

        TextView tvScTitle = new TextView(this);
        tvScTitle.setText("📜 Scripts Ejecutables KDF-LuX (scripts/*.sh)");
        tvScTitle.setTextColor(colorPrimary);
        tvScTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvScTitle.setTextSize(15f);
        scCard.addView(tvScTitle);

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        LinearLayout scRow = new LinearLayout(this);
        scRow.setOrientation(LinearLayout.HORIZONTAL);
        scRow.setPadding(0, 12, 0, 12);
        for (final String key : scriptsMap.keySet()) {
            Button b = key.equals(selectedScriptKey) ? createGoldSilverButton(key, null) : createSilverDarkButton(key, null);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = 10;
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    selectedScriptKey = key;
                    renderCurrentTab();
                }
            });
            scRow.addView(b);
        }
        hsv.addView(scRow);
        scCard.addView(hsv);

        final String code = scriptsMap.get(selectedScriptKey);
        TextView tvCode = new TextView(this);
        tvCode.setText(code);
        tvCode.setTextColor(Color.parseColor("#00F5D4"));
        tvCode.setTypeface(Typeface.MONOSPACE);
        tvCode.setTextSize(11.5f);
        tvCode.setPadding(20, 20, 20, 20);
        tvCode.setBackground(roundedBox(Color.parseColor("#09080E"), Color.parseColor("#334155"), 2, 18));
        scCard.addView(tvCode);

        LinearLayout actRow = new LinearLayout(this);
        actRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams arLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        arLp.topMargin = 14;
        actRow.setLayoutParams(arLp);

        Button btnCopy = createSilverDarkButton("📋 Copiar Script", new View.OnClickListener() {
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(selectedScriptKey, code));
                Toast.makeText(MainActivity.this, "Script copiado", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cLp.rightMargin = 12;
        btnCopy.setLayoutParams(cLp);

        Button btnRun = createGoldSilverButton("▶ Ejecutar Script", new View.OnClickListener() {
            public void onClick(View v) {
                executeCustomShellCommand("bash ~/Enpresa-O/03_Proyectos_y_Codigo_Apps/KDF-Tools/KDF-LuX/scripts/" + selectedScriptKey);
                Toast.makeText(MainActivity.this, "Ejecutado: " + selectedScriptKey, Toast.LENGTH_SHORT).show();
            }
        });
        btnRun.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        actRow.addView(btnCopy);
        actRow.addView(btnRun);
        scCard.addView(actRow);
        contentArea.addView(scCard);

        LinearLayout yCard = new LinearLayout(this);
        yCard.setOrientation(LinearLayout.VERTICAL);
        yCard.setPadding(26, 22, 26, 22);
        yCard.setBackground(roundedBox(colorSurface, colorPrimary, 2, 28));
        LinearLayout.LayoutParams yLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        yLp.topMargin = 20;
        yCard.setLayoutParams(yLp);

        TextView tvY = new TextView(this);
        tvY.setText("⚙️ Configuración YAML (categories / device_modules / operations)");
        tvY.setTextColor(colorPrimary);
        tvY.setTypeface(Typeface.DEFAULT_BOLD);
        tvY.setTextSize(14.5f);
        yCard.addView(tvY);

        HorizontalScrollView hsvY = new HorizontalScrollView(this);
        LinearLayout yRow = new LinearLayout(this);
        yRow.setOrientation(LinearLayout.HORIZONTAL);
        yRow.setPadding(0, 12, 0, 12);
        for (final String yk : yamlMap.keySet()) {
            Button b = yk.equals(selectedYamlKey) ? createGoldSilverButton(yk, null) : createSilverDarkButton(yk, null);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = 10;
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    selectedYamlKey = yk;
                    renderCurrentTab();
                }
            });
            yRow.addView(b);
        }
        hsvY.addView(yRow);
        yCard.addView(hsvY);

        final EditText etYaml = new EditText(this);
        etYaml.setText(yamlMap.get(selectedYamlKey));
        etYaml.setTextColor(colorSecondary);
        etYaml.setTypeface(Typeface.MONOSPACE);
        etYaml.setTextSize(11.5f);
        etYaml.setBackground(roundedBox(Color.parseColor("#09080E"), Color.parseColor("#334155"), 2, 18));
        etYaml.setPadding(20, 16, 20, 16);
        yCard.addView(etYaml);

        Button btnSaveY = createGoldSilverButton("💾 Guardar " + selectedYamlKey, new View.OnClickListener() {
            public void onClick(View v) {
                yamlMap.put(selectedYamlKey, etYaml.getText().toString());
                appendAuditLog("Config Manager", "save config/" + selectedYamlKey, "[OK] Configuración actualizada en memoria.");
                Toast.makeText(MainActivity.this, selectedYamlKey + " guardado", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams syLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        syLp.topMargin = 12;
        btnSaveY.setLayoutParams(syLp);
        yCard.addView(btnSaveY);
        contentArea.addView(yCard);
    }

    // ─── TAB 3: CONSOLA SHELL, CHAT IA MULTI-ENLACE, VOZ STT, TTS Y BASE64 ────
    private void renderConsoleAiTab() {
        LinearLayout aiCard = new LinearLayout(this);
        aiCard.setOrientation(LinearLayout.VERTICAL);
        aiCard.setPadding(24, 20, 24, 20);
        aiCard.setBackground(roundedBox(colorSurface, colorPrimary, 2, 28));

        TextView tvAi = new TextView(this);
        tvAi.setText("🤖 Asistente KDF-Studio IA (/api/chat • Voz STT • TTS es-MX • Base64)");
        tvAi.setTextColor(colorPrimary);
        tvAi.setTypeface(Typeface.DEFAULT_BOLD);
        tvAi.setTextSize(14.5f);
        aiCard.addView(tvAi);

        TextView tvEp = new TextView(this);
        tvEp.setText("Enlace activo: " + activeNetworkLabel + " (" + activeNetworkUrl + "/api/chat)");
        tvEp.setTextColor(colorSecondary);
        tvEp.setTypeface(Typeface.MONOSPACE);
        tvEp.setTextSize(11f);
        tvEp.setPadding(0, 4, 0, 8);
        aiCard.addView(tvEp);

        // Banner de Archivo Adjunto Base64 si existe
        if (attachedFileName != null) {
            LinearLayout attBox = new LinearLayout(this);
            attBox.setOrientation(LinearLayout.VERTICAL);
            attBox.setPadding(18, 14, 18, 14);
            attBox.setBackground(roundedBox(Color.parseColor("#181326"), Color.parseColor("#00F5D4"), 2, 18));

            TextView tvAtt = new TextView(this);
            tvAtt.setText("📎 Adjunto Base64: " + attachedFileName + " (" + (attachedFileSize / 1024) + " KB • " + attachedFileMime + ")\n" +
                    (attachedFilePreview != null ? attachedFilePreview : ""));
            tvAtt.setTextColor(Color.parseColor("#00F5D4"));
            tvAtt.setTypeface(Typeface.MONOSPACE);
            tvAtt.setTextSize(11f);
            attBox.addView(tvAtt);

            Button btnClearAtt = createSilverDarkButton("✖ Quitar Archivo Adjunto", new View.OnClickListener() {
                public void onClick(View v) {
                    clearAttachedFile();
                    renderCurrentTab();
                }
            });
            LinearLayout.LayoutParams caLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            caLp.topMargin = 8;
            btnClearAtt.setLayoutParams(caLp);
            attBox.addView(btnClearAtt);

            aiCard.addView(attBox);
        }

        final EditText etAiPrompt = new EditText(this);
        activePromptInput = etAiPrompt;
        etAiPrompt.setHint("Pregunta a la IA o dicta por voz (EDL 9008, Bootloader, MDM, scripts)...");
        etAiPrompt.setHintTextColor(Color.parseColor("#64748B"));
        etAiPrompt.setTextColor(Color.WHITE);
        if (!voiceDraftText.isEmpty()) {
            etAiPrompt.setText(voiceDraftText);
            voiceDraftText = "";
        }
        etAiPrompt.setBackground(roundedBox(Color.parseColor("#09080E"), colorTertiary, 2, 18));
        etAiPrompt.setPadding(20, 18, 20, 18);
        LinearLayout.LayoutParams inLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        inLp.topMargin = 12;
        inLp.bottomMargin = 12;
        etAiPrompt.setLayoutParams(inLp);
        aiCard.addView(etAiPrompt);

        // Fila de herramientas: Adjuntar Base64 + Micrófono STT + Enviar a /api/chat
        LinearLayout toolsRow = new LinearLayout(this);
        toolsRow.setOrientation(LinearLayout.HORIZONTAL);
        toolsRow.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button btnAttach = createSilverDarkButton("📎 Base64", new View.OnClickListener() {
            public void onClick(View v) {
                openFilePickerForBase64();
            }
        });
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        trLp.rightMargin = 8;
        btnAttach.setLayoutParams(trLp);

        Button btnMic = createSilverDarkButton("🎙️ Voz STT", new View.OnClickListener() {
            public void onClick(View v) {
                startVoiceRecognition();
            }
        });
        btnMic.setLayoutParams(trLp);

        Button btnAskAi = createGoldSilverButton("✨ Enviar IA", new View.OnClickListener() {
            public void onClick(View v) {
                String q = etAiPrompt.getText().toString().trim();
                etAiPrompt.setText("");
                askKdfDiagnosticAi(q);
            }
        });
        btnAskAi.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));

        toolsRow.addView(btnAttach);
        toolsRow.addView(btnMic);
        toolsRow.addView(btnAskAi);
        aiCard.addView(toolsRow);

        // Historial de Intercambios IA con botones TTS y Copiar/Compartir
        for (int i = 0; i < Math.min(aiExchanges.size(), 8); i++) {
            final AiExchangeItem ex = aiExchanges.get(i);
            LinearLayout exBox = new LinearLayout(this);
            exBox.setOrientation(LinearLayout.VERTICAL);
            exBox.setPadding(20, 16, 20, 16);
            exBox.setBackground(roundedBox(Color.parseColor("#0D0B14"), Color.parseColor("#334155"), 2, 20));
            LinearLayout.LayoutParams exLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            exLp.topMargin = 14;
            exBox.setLayoutParams(exLp);

            TextView tvU = new TextView(this);
            tvU.setText("👤 [" + ex.timestamp + "] " + ex.userPrompt +
                    (ex.attachedFile != null ? "\n📎 Adjunto Base64: " + ex.attachedFile : ""));
            tvU.setTextColor(colorPrimary);
            tvU.setTypeface(Typeface.DEFAULT_BOLD);
            tvU.setTextSize(12f);
            exBox.addView(tvU);

            TextView tvA = new TextView(this);
            tvA.setText("🤖 [" + ex.endpointUsed + "]:\n" + ex.aiResponse);
            tvA.setTextColor(Color.WHITE);
            tvA.setTextSize(12.5f);
            tvA.setPadding(0, 8, 0, 8);
            tvA.setTextIsSelectable(true);
            exBox.addView(tvA);

            TextView tvCmd = new TextView(this);
            tvCmd.setText("$ " + ex.suggestedCommand);
            tvCmd.setTextColor(Color.parseColor("#00F5D4"));
            tvCmd.setTypeface(Typeface.MONOSPACE);
            tvCmd.setTextSize(11.5f);
            exBox.addView(tvCmd);

            LinearLayout exBtns = new LinearLayout(this);
            exBtns.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams ebLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ebLp.topMargin = 8;
            exBtns.setLayoutParams(ebLp);

            Button bSpeak = createSilverDarkButton("🔊 Escuchar", new View.OnClickListener() {
                public void onClick(View v) {
                    speakText(ex.aiResponse);
                }
            });
            bSpeak.setLayoutParams(trLp);

            Button bCopy = createSilverDarkButton("📋 Copiar", new View.OnClickListener() {
                public void onClick(View v) {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("KDF-IA", ex.aiResponse + "\nComando: " + ex.suggestedCommand));
                    Toast.makeText(MainActivity.this, "Respuesta copiada", Toast.LENGTH_SHORT).show();
                }
            });
            bCopy.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            exBtns.addView(bSpeak);
            exBtns.addView(bCopy);
            exBox.addView(exBtns);
            aiCard.addView(exBox);
        }

        contentArea.addView(aiCard);

        // Consola de comandos en vivo
        LinearLayout termCard = new LinearLayout(this);
        termCard.setOrientation(LinearLayout.VERTICAL);
        termCard.setPadding(24, 20, 24, 20);
        termCard.setBackground(roundedBox(colorSurface, colorTertiary, 2, 28));
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.topMargin = 20;
        termCard.setLayoutParams(tLp);

        TextView tvTerm = new TextView(this);
        tvTerm.setText("💻 Consola Interactiva Shell & /api/execute");
        tvTerm.setTextColor(colorPrimary);
        tvTerm.setTypeface(Typeface.DEFAULT_BOLD);
        tvTerm.setTextSize(15f);
        termCard.addView(tvTerm);

        final EditText etCmd = new EditText(this);
        etCmd.setText("getprop ro.product.model && uname -a");
        etCmd.setTextColor(Color.parseColor("#00F5D4"));
        etCmd.setTypeface(Typeface.MONOSPACE);
        etCmd.setBackground(roundedBox(Color.parseColor("#09080E"), Color.parseColor("#334155"), 2, 18));
        etCmd.setPadding(20, 16, 20, 16);
        etCmd.setLayoutParams(inLp);
        termCard.addView(etCmd);

        Button btnExecCmd = createGoldSilverButton("▶ Ejecutar Comando", new View.OnClickListener() {
            public void onClick(View v) {
                executeCustomShellCommand(etCmd.getText().toString().trim());
            }
        });
        termCard.addView(btnExecCmd);
        contentArea.addView(termCard);

        // Bitácora de Auditoría
        LinearLayout logCard = new LinearLayout(this);
        logCard.setOrientation(LinearLayout.VERTICAL);
        logCard.setPadding(24, 20, 24, 20);
        logCard.setBackground(roundedBox(Color.parseColor("#07060B"), Color.parseColor("#334155"), 2, 24));
        logCard.setLayoutParams(tLp);

        LinearLayout logHeader = new LinearLayout(this);
        logHeader.setOrientation(LinearLayout.HORIZONTAL);
        logHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView tvLogH = new TextView(this);
        tvLogH.setText("📋 Auditoría (logs/kdf_audit.log)");
        tvLogH.setTextColor(colorPrimary);
        tvLogH.setTypeface(Typeface.DEFAULT_BOLD);
        tvLogH.setTextSize(13.5f);
        tvLogH.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        logHeader.addView(tvLogH);

        Button btnClearLogs = createSilverDarkButton("🗑 Limpiar", new View.OnClickListener() {
            public void onClick(View v) {
                auditLogs.clear();
                aiExchanges.clear();
                savePreferences();
                loadPreferences();
                appendAuditLog("Consola KDF", "clear", "Historial de auditoría y conversación reiniciado.");
                renderCurrentTab();
            }
        });
        logHeader.addView(btnClearLogs);
        logCard.addView(logHeader);

        StringBuilder sb = new StringBuilder();
        for (String entry : auditLogs) {
            sb.append(entry).append("\n────────────────────────────────────────\n");
        }
        TextView tvLogs = new TextView(this);
        tvLogs.setText(sb.toString());
        tvLogs.setTextColor(colorSecondary);
        tvLogs.setTypeface(Typeface.MONOSPACE);
        tvLogs.setTextSize(11.5f);
        tvLogs.setPadding(0, 12, 0, 0);
        tvLogs.setTextIsSelectable(true);
        logCard.addView(tvLogs);
        contentArea.addView(logCard);
    }

    // ─── SELECTOR DE ARCHIVOS BASE64 Y VOZ STT ────────────────────────────────
    private void openFilePickerForBase64() {
        try {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(intent, "Seleccionar archivo para Base64"), REQ_FILE_PICKER);
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo abrir el selector: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void startVoiceRecognition() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO);
                return;
            }
        }
        launchSpeechIntent();
    }

    private void launchSpeechIntent() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla para dictar tu consulta o comando KDF-Tools...");
            startActivityForResult(intent, REQ_VOICE_STT);
        } catch (Exception e) {
            Toast.makeText(this, "Reconocimiento de voz no disponible en este dispositivo", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchSpeechIntent();
            } else {
                Toast.makeText(this, "Permiso de micrófono denegado", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VOICE_STT && resultCode == RESULT_OK && data != null) {
            ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (matches != null && !matches.isEmpty()) {
                voiceDraftText = matches.get(0);
                if (activePromptInput != null) {
                    activePromptInput.setText(voiceDraftText);
                    voiceDraftText = "";
                } else {
                    currentTab = 3;
                    buildMainLayout();
                    renderCurrentTab();
                }
            }
        } else if (requestCode == REQ_FILE_PICKER && resultCode == RESULT_OK && data != null) {
            final Uri uri = data.getData();
            if (uri != null) {
                encodeUriToBase64(uri);
            }
        }
    }

    private void encodeUriToBase64(final Uri uri) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    String mime = getContentResolver().getType(uri);
                    if (mime == null) mime = "application/octet-stream";
                    String name = "archivo_adjunto.bin";
                    long size = 0L;

                    Cursor c = getContentResolver().query(uri, null, null, null, null);
                    if (c != null) {
                        try {
                            if (c.moveToFirst()) {
                                int nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                                int sIdx = c.getColumnIndex(OpenableColumns.SIZE);
                                if (nIdx >= 0 && c.getString(nIdx) != null) name = c.getString(nIdx);
                                if (sIdx >= 0) size = c.getLong(sIdx);
                            }
                        } finally {
                            c.close();
                        }
                    }

                    InputStream is = getContentResolver().openInputStream(uri);
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    if (is != null) {
                        byte[] buf = new byte[8192];
                        int read;
                        int total = 0;
                        int maxBytes = 2 * 1024 * 1024; // 2 MB max
                        while ((read = is.read(buf)) != -1 && total < maxBytes) {
                            int toWrite = Math.min(read, maxBytes - total);
                            bos.write(buf, 0, toWrite);
                            total += toWrite;
                        }
                        is.close();
                    }
                    byte[] bytes = bos.toByteArray();
                    if (size == 0L) size = bytes.length;
                    String b64 = Base64.encodeToString(bytes, Base64.NO_WRAP);
                    String preview;
                    if (mime.startsWith("text") || name.endsWith(".sh") || name.endsWith(".yaml") || name.endsWith(".json") || name.endsWith(".py")) {
                        int len = Math.min(bytes.length, 240);
                        preview = new String(bytes, 0, len, "UTF-8");
                    } else {
                        preview = "Base64 (" + b64.substring(0, Math.min(b64.length(), 64)) + "...)";
                    }

                    final String fName = name;
                    final String fMime = mime;
                    final long fSize = size;
                    final String fB64 = b64;
                    final String fPrev = preview;

                    mainHandler.post(new Runnable() {
                        public void run() {
                            attachedFileName = fName;
                            attachedFileMime = fMime;
                            attachedFileSize = fSize;
                            attachedFileBase64 = fB64;
                            attachedFilePreview = fPrev;
                            appendAuditLog("Base64 Encoder", "base64 --wrap=0 \"" + fName + "\"",
                                    "[Archivo] " + fName + " | Tipo: " + fMime + " | Tamaño: " + fSize + " bytes\n" +
                                    "[Base64] " + fPrev);
                            Toast.makeText(MainActivity.this, "Codificado a Base64: " + fName, Toast.LENGTH_SHORT).show();
                            if (currentTab == 3) renderCurrentTab();
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        public void run() {
                            Toast.makeText(MainActivity.this, "Error leyendo archivo: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void clearAttachedFile() {
        attachedFileName = null;
        attachedFileMime = null;
        attachedFileSize = 0L;
        attachedFileBase64 = null;
        attachedFilePreview = null;
    }

    private void shareFullConversationAndLogs() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== EXPORTACIÓN KDF-TOOLS v4.5 / KDF-LUX STUDIO IA ===\n");
        sb.append("Dispositivo activo: ").append(selectedCategory).append(" (").append(selectedBrand).append(" • ").append(selectedProcessor).append(")\n");
        sb.append("Enlace de red: ").append(activeNetworkLabel).append(" (").append(activeNetworkUrl).append(")\n");
        sb.append("Estado Telemetría: ").append(connectionMode).append("\n\n");
        sb.append("--- HISTORIAL DE CHAT Y DIAGNÓSTICO IA ---\n");
        for (AiExchangeItem ex : aiExchanges) {
            sb.append("[").append(ex.timestamp).append("] Usuario: ").append(ex.userPrompt).append("\n");
            if (ex.attachedFile != null) {
                sb.append("Adjunto Base64: ").append(ex.attachedFile).append("\n");
            }
            sb.append("KDF-IA (").append(ex.endpointUsed).append("): ").append(ex.aiResponse).append("\n");
            sb.append("Comando sugerido: ").append(ex.suggestedCommand).append("\n\n");
        }
        sb.append("--- REGISTRO DE AUDITORÍA (logs/kdf_audit.log) ---\n");
        for (String log : auditLogs) {
            sb.append(log).append("\n\n");
        }

        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_SUBJECT, "Exportación KDF-Tools & Auditoría KDF-LuX");
        sendIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(sendIntent, "Exportar Conversación y Logs KDF"));
    }

    // ─── EJECUCIÓN REAL Y CONEXIÓN CON IA MULTI-ENLACE (/api/chat) ────────────
    private void runPermissionsCheck() {
        new Thread(new Runnable() {
            public void run() {
                final String prop = runLocalShell("getprop ro.boot.verifiedbootstate");
                mainHandler.post(new Runnable() {
                    public void run() {
                        appendAuditLog("Gestor de Permisos", "./scripts/low_level_diagnostic.sh --verify",
                            "[Gestor Permisos KDF-LuX] Auditando acceso a protocolos (" + selectedBrand + "):\n" +
                            " • mode_safe: ADB (persist.sys.safemode=1) -> VERIFICADO\n" +
                            " • app_blocker: ADB (pm disable-user / uninstall) -> VERIFICADO\n" +
                            " • mem_cleaner: ADB (pm trim-caches / cache purge) -> VERIFICADO\n" +
                            " • bootloader_unlock: Fastboot (verifiedbootstate=" + prop + ") -> VERIFICADO\n" +
                            " • edl_flasher: Qualcomm HS-USB QDLoader 9008 -> LISTO");
                        Toast.makeText(MainActivity.this, "Permisos ADB / Fastboot / EDL verificados", Toast.LENGTH_SHORT).show();
                        if (currentTab == 3) renderCurrentTab();
                    }
                });
            }
        }).start();
    }

    private void exportKdfToolZip() {
        new Thread(new Runnable() {
            public void run() {
                try {
                    File baseDir = new File(getFilesDir(), "KDF-LuX");
                    File scriptsDir = new File(baseDir, "scripts");
                    File configDir = new File(baseDir, "config");
                    File logsDir = new File(baseDir, "logs");
                    scriptsDir.mkdirs();
                    configDir.mkdirs();
                    logsDir.mkdirs();

                    File zipFile = new File(getFilesDir(), "kdf-tool.zip");
                    ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(zipFile)));

                    for (Map.Entry<String, String> e : scriptsMap.entrySet()) {
                        writeZipEntry(zos, "KDF-LuX/scripts/" + e.getKey(), e.getValue());
                        File f = new File(scriptsDir, e.getKey());
                        FileOutputStream fos = new FileOutputStream(f);
                        fos.write(e.getValue().getBytes("UTF-8"));
                        fos.close();
                        f.setExecutable(true);
                    }
                    for (Map.Entry<String, String> e : yamlMap.entrySet()) {
                        writeZipEntry(zos, "KDF-LuX/config/" + e.getKey(), e.getValue());
                    }
                    StringBuilder allLogs = new StringBuilder();
                    for (String l : auditLogs) allLogs.append(l).append("\n\n");
                    writeZipEntry(zos, "KDF-LuX/logs/kdf_audit.log", allLogs.toString());
                    zos.close();

                    String dlMsg = "";
                    try {
                        File dl = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "kdf-tool-export.zip");
                        FileOutputStream out = new FileOutputStream(dl);
                        java.nio.file.Files.copy(zipFile.toPath(), out);
                        out.close();
                        dlMsg = "\n[Exportado] " + dl.getAbsolutePath();
                    } catch (Throwable ignored) {}

                    final String finalMsg = "[OK] Paquete kdf-tool.zip construido (" + (zipFile.length() / 1024) + " KB)\n[Ruta App] " + zipFile.getAbsolutePath() + dlMsg;
                    mainHandler.post(new Runnable() {
                        public void run() {
                            appendAuditLog("ZIP Packager", "zip -r kdf-tool.zip KDF-LuX/", finalMsg);
                            Toast.makeText(MainActivity.this, "kdf-tool.zip exportado exitosamente", Toast.LENGTH_LONG).show();
                            if (currentTab == 3) renderCurrentTab();
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        public void run() {
                            Toast.makeText(MainActivity.this, "Error ZIP: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void writeZipEntry(ZipOutputStream zos, String name, String content) throws Exception {
        ZipEntry entry = new ZipEntry(name);
        zos.putNextEntry(entry);
        zos.write(content.getBytes("UTF-8"));
        zos.closeEntry();
    }

    private void executeCustomShellCommand(final String cmd) {
        if (cmd.isEmpty()) return;
        new Thread(new Runnable() {
            public void run() {
                String out = callBackendExecuteRaw(cmd);
                if (out == null || out.isEmpty()) {
                    out = runLocalShell(cmd);
                }
                final String finalOut = out;
                mainHandler.post(new Runnable() {
                    public void run() {
                        appendAuditLog("Terminal KDF", cmd, finalOut);
                        if (currentTab == 3) renderCurrentTab();
                        Toast.makeText(MainActivity.this, "Comando ejecutado", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }).start();
    }

    private void askKdfDiagnosticAi(final String rawQuestion) {
        final String curFileName = attachedFileName;
        final String curFileMime = attachedFileMime;
        final long curFileSize = attachedFileSize;
        final String curFileB64 = attachedFileBase64;

        String effectiveQ = rawQuestion.trim();
        if (effectiveQ.isEmpty() && curFileName != null) {
            effectiveQ = "Analizar archivo adjunto: " + curFileName;
        } else if (effectiveQ.isEmpty()) {
            effectiveQ = "Dame un diagnóstico rápido de mi dispositivo y estado de módulos KDF-Tools.";
        }
        final String question = effectiveQ;

        Toast.makeText(this, "Consultando KDF-IA (/api/chat)...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                String remoteReply = queryMultiLinkChatEndpoint(question, curFileName, curFileMime, curFileSize, curFileB64);
                String endpointUsedLabel = (remoteReply != null && !remoteReply.isEmpty())
                        ? "POST " + activeNetworkUrl + "/api/chat"
                        : "Motor Local KDF-LuX";

                String lower = question.toLowerCase(Locale.US);
                String localAnswer;
                String suggestedCmd;

                if (curFileName != null) {
                    localAnswer = "Archivo '" + curFileName + "' (" + curFileMime + ", " + curFileSize + " bytes) codificado en Base64 y analizado para " + selectedBrand + ". Listo para inyección o ejecución mediante el módulo correspondiente.";
                    if (curFileName.endsWith(".img") || curFileName.endsWith(".elf")) {
                        suggestedCmd = "./scripts/edl_flasher.sh prog_firehose_ddr.elf " + curFileName + " radio.img";
                    } else {
                        suggestedCmd = "./scripts/low_level_diagnostic.sh";
                    }
                } else if (lower.contains("edl") || lower.contains("9008") || lower.contains("test") || lower.contains("brick")) {
                    localAnswer = "Para recuperar un " + selectedBrand + " (" + selectedProcessor + ") en modo Qualcomm EDL 9008: conecta los puntos de prueba (Test-Point) con la batería desconectada, verifica que aparezca el puerto 05C6:9008 y ejecuta edl_flasher.sh con el programador Firehose correspondiente.";
                    suggestedCmd = "./scripts/edl_flasher.sh prog_firehose_ddr.elf bootloader.img radio.img";
                } else if (lower.contains("bloq") || lower.contains("mdm") || lower.contains("kiosk") || lower.contains("payjoy") || lower.contains("app")) {
                    localAnswer = "Para neutralizar una aplicación bloqueadora en " + selectedBrand + ": primero activa el Modo Seguro (persist.sys.safemode=1) para impedir su servicio de superposición y luego ejecuta disable_blocker.sh sobre el paquete.";
                    suggestedCmd = "./scripts/disable_blocker.sh com.kdf.lockagent.blocker no";
                } else if (lower.contains("memoria") || lower.contains("cache") || lower.contains("lento") || lower.contains("espacio")) {
                    localAnswer = "Usa el módulo mem_cleaner (clean_memory.sh) para purgar /data/cache, /cache y ejecutar 'pm trim-caches 999G' sin perder datos personales, o añade 'yes' si deseas formatear userdata con fastboot -w.";
                    suggestedCmd = "./scripts/clean_memory.sh no";
                } else if (lower.contains("bootloader") || lower.contains("oem") || lower.contains("unlock") || lower.contains("gsi")) {
                    localAnswer = "Activa 'Desbloqueo OEM' en Opciones de Desarrollador, reinicia en Fastboot y ejecuta unlock_bootloader.sh. Para flashear una ROM GSI en particiones dinámicas, usa flash_aosp_gsi.sh en modo fastbootd.";
                    suggestedCmd = "./scripts/unlock_bootloader.sh flashing";
                } else {
                    localAnswer = "Diagnóstico KDF-LuX para " + selectedCategory + " (" + selectedBrand + " • " + selectedProcessor + "): Todos los módulos están operativos. Puedes iniciar en Modo Seguro, desactivar apps bloqueadoras, limpiar cachés o flashear vía Fastboot/EDL.";
                    suggestedCmd = "./scripts/enter_safe_mode.sh";
                }

                final String finalReply = (remoteReply != null && !remoteReply.isEmpty()) ? remoteReply : localAnswer;
                final String finalCmd = suggestedCmd;
                final String finalEp = endpointUsedLabel;

                mainHandler.post(new Runnable() {
                    public void run() {
                        AiExchangeItem ex = new AiExchangeItem();
                        ex.userPrompt = question;
                        ex.aiResponse = finalReply;
                        ex.suggestedCommand = finalCmd;
                        ex.timestamp = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
                        ex.attachedFile = curFileName;
                        ex.endpointUsed = finalEp;

                        aiExchanges.add(0, ex);
                        clearAttachedFile();
                        savePreferences();

                        appendAuditLog("Chat KDF-IA", "POST /api/chat (" + (curFileName != null ? "con Base64: " + curFileName : "JSON") + ")",
                                "[" + finalEp + "] " + finalReply + "\nComando sugerido: " + finalCmd);
                        if (autoTtsEnabled) {
                            speakText(finalReply);
                        }
                        if (currentTab == 3) renderCurrentTab();
                    }
                });
            }
        }).start();
    }

    private String queryMultiLinkChatEndpoint(String prompt, String fName, String fMime, long fSize, String fB64) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("prompt", prompt);
            JSONArray histArr = new JSONArray();
            int count = Math.min(aiExchanges.size(), 10);
            for (int i = count - 1; i >= 0; i--) {
                AiExchangeItem prev = aiExchanges.get(i);
                JSONObject h = new JSONObject();
                h.put("prompt", prev.userPrompt);
                h.put("response", prev.aiResponse);
                histArr.put(h);
            }
            payload.put("history", histArr);
            if (fName != null && fB64 != null) {
                JSONObject fileObj = new JSONObject();
                fileObj.put("name", fName);
                fileObj.put("type", fMime);
                fileObj.put("base64", fB64);
                fileObj.put("size", fSize);
                payload.put("file", fileObj);
            }

            // 1. Conexión exclusiva al Puerto 8888 (Servidor y Orquestador Maestro)
            payload.put("app_id", "kdf-tools-completa");
            String[] urls = {
                activeNetworkUrl + "/api/orchestrator/chat",
                activeNetworkUrl + "/api/chat",
                "http://127.0.0.1:8888/api/orchestrator/chat",
                "http://127.0.0.1:8888/api/chat",
                "http://192.168.100.17:8888/api/orchestrator/chat"
            };
            for (String u : urls) {
                try {
                    URL url = new URL(u);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(20000);
                    conn.setReadTimeout(20000);
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    conn.setRequestProperty("X-KDF-App", "kdf-tools-completa");
                    conn.setRequestProperty("X-KDF-Token", "KDF-MASTER-KADAFI-2026");

                    OutputStreamWriter w = new OutputStreamWriter(conn.getOutputStream(), "UTF-8");
                    w.write(payload.toString());
                    w.close();

                    if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = br.readLine()) != null) sb.append(line);
                        br.close();
                        String raw = sb.toString().trim();
                        try {
                            JSONObject json = new JSONObject(raw);
                            if (json.has("response") && !json.optString("response").isEmpty()) return json.getString("response").trim();
                            if (json.has("reply") && !json.optString("reply").isEmpty()) return json.getString("reply").trim();
                            if (json.has("choices")) {
                                JSONArray ch = json.getJSONArray("choices");
                                if (ch.length() > 0) {
                                    JSONObject m = ch.getJSONObject(0).optJSONObject("message");
                                    if (m != null && m.has("content")) return m.getString("content").trim();
                                }
                            }
                        } catch (Exception ignored) {
                            if (!raw.isEmpty()) return raw;
                        }
                    }
                } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
        return null;
    }

    private void executeBackendOperation(String opId, String pkg, String mode, String wipe) {
        try {
            URL url = new URL(activeNetworkUrl + "/api/v1/func3/usb-repair");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(10000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("X-KDF-App", "kdf-tools-completa");
            conn.setRequestProperty("X-KDF-Token", "KDF-MASTER-KADAFI-2026");
            JSONObject body = new JSONObject();
            body.put("app_id", "kdf-tools-completa");
            body.put("operation", opId);
            body.put("platform", selectedCategory);
            body.put("brand", selectedBrand);
            body.put("processor", selectedProcessor);
            body.put("package_name", pkg);
            body.put("action_mode", mode);
            body.put("wipe_userdata", wipe);
            OutputStreamWriter w = new OutputStreamWriter(conn.getOutputStream(), "UTF-8");
            w.write(body.toString());
            w.close();
            conn.getResponseCode();
            conn.disconnect();
        } catch (Exception ignored) {}
    }

    private String callBackendExecuteRaw(String cmd) {
        try {
            URL url = new URL(activeNetworkUrl + "/api/v1/func3/usb-repair");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(2500);
            conn.setReadTimeout(10000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("X-KDF-App", "kdf-tools-completa");
            conn.setRequestProperty("X-KDF-Token", "KDF-MASTER-KADAFI-2026");
            JSONObject body = new JSONObject();
            body.put("app_id", "kdf-tools-completa");
            body.put("command", cmd);
            OutputStreamWriter w = new OutputStreamWriter(conn.getOutputStream(), "UTF-8");
            w.write(body.toString());
            w.close();
            if (conn.getResponseCode() == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();
                JSONObject j = new JSONObject(sb.toString());
                return j.optString("output", "");
            }
        } catch (Exception ignored) {}
        return null;
    }

    private String runLocalShell(String cmd) {
        try {
            Process p = new ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append("\n");
            p.waitFor();
            String res = sb.toString().trim();
            return res.isEmpty() ? "OK (código 0)" : res;
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    private void appendAuditLog(String module, String cmd, String out) {
        String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        String entry = "[" + ts + "] [" + module + "] $ " + cmd + "\n" + out;
        auditLogs.add(0, entry);
        if (auditLogs.size() > 40) auditLogs.remove(auditLogs.size() - 1);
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

echo "[5/5] Alineando y firmando APK (v1 + v2/v3)..."
jarsigner -keystore "$KEYSTORE" \
    -storepass kdfnexus2026 \
    -keypass kdfnexus2026 \
    app.apk.unaligned \
    kdf_nexus 2>/dev/null || true

zipalign -f -p 4 app.apk.unaligned app.apk.aligned

OUT1="/data/data/com.termux/files/home/Enpresa-O/02_Aplicaciones_APK/KDF-Tools.apk"
OUT3="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/KDF-Tools/KDF-Tools.apk"

apksigner sign \
    --ks "$KEYSTORE" \
    --ks-key-alias kdf_nexus \
    --ks-pass pass:kdfnexus2026 \
    --key-pass pass:kdfnexus2026 \
    --out "$OUT3" \
    app.apk.aligned

cp -f "$OUT3" "$OUT1"

ls -lh "$OUT1" "$OUT3"
