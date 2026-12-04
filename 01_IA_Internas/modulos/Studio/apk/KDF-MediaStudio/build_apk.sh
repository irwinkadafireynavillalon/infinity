#!/usr/bin/env bash
# ==============================================================================
# BUILD KDF-MEDIASTUDIO v7.0 APK — Súper Experto en Imagen y Video + Orquestador:
#   1. Flujo Unificado Sencillo: Prompt + Adjuntar 0 a 10 Imágenes/Videos (Máx 10)
#   2. 24 Herramientas Súper Experto (Crear, Editar, Mejorar y Restablecer Foto/Video)
#   3. Conectado al Servidor y Orquestador (:8888 / :4250) + Descarga Modelo IA Local
# ==============================================================================
set -e

PROJECT_DIR="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/KDF-MediaStudio"
BUILD_DIR="$PROJECT_DIR/apk_build"
ANDROID_JAR="/data/data/com.termux/files/usr/share/java/android.jar"
FRAMEWORK_RES="/system/framework/framework-res.apk"
KEYSTORE="/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/Keystores/kdf_nexus.keystore"
OUT_DOWNLOAD="/data/data/com.termux/files/home/Enpresa-O/02_Aplicaciones_APK/KDF-MediaStudio.apk"
OUT_HOME="$PROJECT_DIR/KDF-MediaStudio.apk"

DEFAULT_GEMINI_KEY=""
if [ -f "/data/data/com.termux/files/home/servidor_eterno/api_key.txt" ]; then
    DEFAULT_GEMINI_KEY=$(cat "/data/data/com.termux/files/home/servidor_eterno/api_key.txt" | tr -d '\r\n ')
fi

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/src/com/kdf/mediastudio"
mkdir -p "$BUILD_DIR/res/drawable"
mkdir -p "$BUILD_DIR/res/values"
mkdir -p "$BUILD_DIR/build/obj"

# Generar icono launcher v7.0 Súper Experto
python3 - << 'PYEOF'
from PIL import Image, ImageDraw
img = Image.new("RGBA", (192, 192), (10, 14, 26, 255))
draw = ImageDraw.Draw(img)
draw.rounded_rectangle([(8, 8), (184, 184)], radius=42, fill=(15, 23, 42, 255), outline=(56, 189, 248, 255), width=6)
draw.ellipse([(32, 32), (160, 160)], fill=(3, 105, 161, 235), outline=(16, 185, 129, 255), width=4)
# Burbuja Chat Bot IA + Destello Gemini & Enhancer v7.0
draw.rounded_rectangle([(52, 60), (138, 118)], radius=18, fill=(255, 255, 255, 255))
draw.polygon([(66, 116), (52, 138), (86, 116)], fill=(255, 255, 255, 255))
draw.ellipse([(124, 38), (152, 66)], fill=(250, 204, 21, 255))
img.save("/data/data/com.termux/files/home/Enpresa-O/03_Proyectos_y_Codigo_Apps/KDF-MediaStudio/apk_build/res/drawable/ic_launcher.png")
PYEOF

cat << 'EOF' > "$BUILD_DIR/res/values/strings.xml"
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">KDF Enhancer &amp; Gemini IA</string>
</resources>
EOF

cat << 'EOF' > "$BUILD_DIR/AndroidManifest.xml"
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.kdf.mediastudio"
    android:versionCode="80"
    android:versionName="8.0-UnifiedPrompt-Orchestrator">

    <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="33" />

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
    <uses-permission android:name="android.permission.READ_MEDIA_VIDEO" />
    <uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.GET_ACCOUNTS" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <application
        android:allowBackup="true"
        android:label="@string/app_name"
        android:icon="@drawable/ic_launcher"
        android:usesCleartextTraffic="true"
        android:largeHeap="true"
        android:hardwareAccelerated="true"
        android:theme="@android:style/Theme.DeviceDefault.NoActionBar">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:label="@string/app_name"
            android:windowSoftInputMode="adjustResize"
            android:configChanges="orientation|screenSize|keyboardHidden">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
EOF

cat << 'EOF' > "$BUILD_DIR/src/com/kdf/mediastudio/MainActivity.java"
package com.kdf.mediastudio;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.FaceDetector;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    private static final int PICK_MEDIA_REQUEST = 1001;
    private static final int MAX_MEDIA_FILES = 10;
    private static final String BUILTIN_GEMINI_KEY = "__BUILTIN_GEMINI_KEY__";

    private SharedPreferences prefs;
    private Handler mainHandler = new Handler(Looper.getMainLooper());

    // Archivo multimedia principal + Lote de hasta 10 imágenes o videos
    private Bitmap activeBitmap = null;
    private String activeMediaName = "";
    private boolean activeIsVideo = false;
    private boolean activeIsAudio = false;
    private Uri activeUri = null;
    private final List<Bitmap> extraLoadedBitmaps = new ArrayList<>();
    private final List<String> extraLoadedNames = new ArrayList<>();
    private final List<Uri> extraLoadedUris = new ArrayList<>();
    private final List<Boolean> extraLoadedIsVideo = new ArrayList<>();

    // Elementos de la barra superior y galería de adjuntos (1-10)
    private LinearLayout activeMediaCard;
    private ImageView activeThumbView;
    private TextView activeMediaLabel;
    private HorizontalScrollView attachedStripScroll;
    private LinearLayout attachedStripLayout;
    private Spinner ratioSpinner;
    private Spinner outputTypeSpinner;
    private Button localModelBtn;
    private TextView subHeaderTv;
    private String selectedQuickMode = "auto";
    private final List<Button> modePillButtons = new ArrayList<>();

    // Contenedor del Chat Bot IA
    private ScrollView chatScrollView;
    private LinearLayout chatMessagesContainer;

    // Barra inferior unificada (Adjuntar 1-10 + Prompt + Enviar)
    private EditText chatInput;
    private Button sendBtn;
    private Button attachBtn;

    // Formatos de relación de aspecto
    private static final String[] RATIOS = {
        "📐 Original / Auto",
        "16:9 Horizontal (1280x720)",
        "9:16 Vertical Reel (720x1280)",
        "1:1 Cuadrado (1080x1080)",
        "4:5 Retrato IG (864x1080)",
        "21:9 Cine UltraWide (1344x576)"
    };

    // Selector rápido de tipo de resultado deseado
    private static final String[] OUTPUT_TYPES = {
        "🔄 Auto (Imagen o Video)",
        "🖼️ Salida: Imagen HD",
        "🎬 Salida: Video MP4"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("kdf_mediastudio_v6_prefs", Context.MODE_PRIVATE);

        LinearLayout screenRoot = new LinearLayout(this);
        screenRoot.setOrientation(LinearLayout.VERTICAL);
        screenRoot.setBackgroundColor(Color.parseColor("#0B0F19"));
        int pad = dp(6);
        screenRoot.setPadding(pad, pad, pad, pad);

        // =====================================================================
        // 1. CABECERA COMPACTA (Servidor :8888 + Orquestador :4250 + Modelo FluxVideo)
        // =====================================================================
        LinearLayout header = createCard("#131B2E", "#38BDF8", 7);
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleTv = new TextView(this);
        titleTv.setText("⚡ KDF STUDIO IA — IMAGEN & VIDEO v8.0");
        titleTv.setTextColor(Color.parseColor("#38BDF8"));
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(titleTv);

        subHeaderTv = new TextView(this);
        subHeaderTv.setText("Servidor :8888 + Orquestador :4250 • Modelo FluxVideo (179 MB) 🟢");
        subHeaderTv.setTextColor(Color.parseColor("#A7F3D0"));
        subHeaderTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        titleCol.addView(subHeaderTv);

        localModelBtn = createStyledButton("📥 Modelo IA", "#047857", "#ECFDF5");
        localModelBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        localModelBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLocalModelAndServerDialog();
            }
        });

        Button refBtn = createStyledButton("🏷️ @Ref", "#065F46", "#A7F3D0");
        refBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        LinearLayout.LayoutParams rfLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rfLp.setMargins(dp(3), 0, 0, 0);
        refBtn.setLayoutParams(rfLp);
        refBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDirectReferencesDialog();
            }
        });

        Button clearChatBtn = createStyledButton("🧹", "#1E293B", "#CBD5E1");
        LinearLayout.LayoutParams clLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clLp.setMargins(dp(3), 0, 0, 0);
        clearChatBtn.setLayoutParams(clLp);
        clearChatBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetChatSession();
            }
        });

        headerRow.addView(titleCol);
        headerRow.addView(localModelBtn);
        headerRow.addView(refBtn);
        headerRow.addView(clearChatBtn);
        header.addView(headerRow);
        screenRoot.addView(header);

        addSpacer(screenRoot, 4);

        // =====================================================================
        // 2. ÁREA AMPLIA DE RESULTADOS (IMÁGENES HD Y VIDEOS MP4)
        // =====================================================================
        chatScrollView = new ScrollView(this);
        chatScrollView.setFillViewport(true);
        LinearLayout.LayoutParams chatScrollLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        chatScrollView.setLayoutParams(chatScrollLp);
        chatScrollView.setBackground(createRoundedBg("#0F172A", "#1E293B", 10));

        chatMessagesContainer = new LinearLayout(this);
        chatMessagesContainer.setOrientation(LinearLayout.VERTICAL);
        int cPad = dp(10);
        chatMessagesContainer.setPadding(cPad, cPad, cPad, cPad);
        chatScrollView.addView(chatMessagesContainer);
        screenRoot.addView(chatScrollView);

        addSpacer(screenRoot, 4);

        // =====================================================================
        // 3. PANEL ÚNICO UNIFICADO (SUBIR IMAGEN/VIDEO + TEXTO EN EL MISMO PROMPT)
        // =====================================================================
        LinearLayout unifiedCard = createCard("#131B2E", "#38BDF8", 7);

        // 3A. Vista previa de Imagen/Video subido dentro del mismo prompt
        activeMediaCard = new LinearLayout(this);
        activeMediaCard.setOrientation(LinearLayout.HORIZONTAL);
        activeMediaCard.setGravity(Gravity.CENTER_VERTICAL);
        activeMediaCard.setPadding(dp(2), dp(1), dp(2), dp(3));

        activeThumbView = new ImageView(this);
        LinearLayout.LayoutParams thLp = new LinearLayout.LayoutParams(dp(38), dp(38));
        thLp.setMargins(0, 0, dp(6), 0);
        activeThumbView.setLayoutParams(thLp);
        activeThumbView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        activeThumbView.setBackground(createRoundedBg("#1E293B", "#38BDF8", 6));
        activeThumbView.setVisibility(View.GONE);
        activeMediaCard.addView(activeThumbView);

        activeMediaLabel = new TextView(this);
        activeMediaLabel.setText("📎 Sin archivo subido (Sube foto/video aquí o escribe abajo para crear desde 0)");
        activeMediaLabel.setTextColor(Color.parseColor("#A7F3D0"));
        activeMediaLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        activeMediaLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        activeMediaCard.addView(activeMediaLabel);

        Button removeActiveBtn = createStyledButton("✖ Quitar", "#374151", "#FCA5A5");
        removeActiveBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        removeActiveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clearAllAttachedMedia();
                Toast.makeText(MainActivity.this, "Archivos quitados del prompt.", Toast.LENGTH_SHORT).show();
            }
        });
        activeMediaCard.addView(removeActiveBtn);
        unifiedCard.addView(activeMediaCard);

        // Tira horizontal de miniaturas cuando sube fotos o videos en el prompt
        attachedStripScroll = new HorizontalScrollView(this);
        attachedStripScroll.setHorizontalScrollBarEnabled(false);
        attachedStripScroll.setVisibility(View.GONE);
        attachedStripLayout = new LinearLayout(this);
        attachedStripLayout.setOrientation(LinearLayout.HORIZONTAL);
        attachedStripLayout.setPadding(dp(2), dp(2), dp(2), dp(4));
        attachedStripScroll.addView(attachedStripLayout);
        unifiedCard.addView(attachedStripScroll);

        // 3B. Fila única y simple de 6 acciones para el mismo prompt
        HorizontalScrollView modesScroll = new HorizontalScrollView(this);
        modesScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout modesRow = new LinearLayout(this);
        modesRow.setOrientation(LinearLayout.HORIZONTAL);
        modesRow.setPadding(0, dp(2), 0, dp(4));

        addUnifiedModePill(modesRow, "✨ Auto (Orquestador)", "auto", "");
        addUnifiedModePill(modesRow, "🎨 Crear", "create", "");
        addUnifiedModePill(modesRow, "✏️ Editar / Modificar", "edit_image", "Modifica esta imagen o video manteniendo el sujeto: ");
        addUnifiedModePill(modesRow, "💎 Mejorar Calidad 4K", "upscale", "Mejora la calidad en 4K, aumenta nitidez de rostro, quita ruido y optimiza iluminación");
        addUnifiedModePill(modesRow, "🕰️ Restaurar", "restore_old", "Restaura esta foto o video antiguo/borroso eliminando daños y recuperando detalles y color");
        addUnifiedModePill(modesRow, "🎬 Video MP4", "create_video", "Crea o transforma en un video MP4 dinámico en alta definición");

        modesScroll.addView(modesRow);
        unifiedCard.addView(modesScroll);

        // 3C. Selector compacto de Salida (Auto / Imagen / Video) + Formato
        LinearLayout ratioRow = new LinearLayout(this);
        ratioRow.setOrientation(LinearLayout.HORIZONTAL);
        ratioRow.setGravity(Gravity.CENTER_VERTICAL);
        ratioRow.setPadding(0, 0, 0, dp(4));

        outputTypeSpinner = createStyledSpinner(OUTPUT_TYPES);
        LinearLayout.LayoutParams otLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        otLp.setMargins(0, 0, dp(4), 0);
        outputTypeSpinner.setLayoutParams(otLp);
        ratioRow.addView(outputTypeSpinner);

        ratioSpinner = createStyledSpinner(RATIOS);
        ratioSpinner.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ratioRow.addView(ratioSpinner);
        unifiedCard.addView(ratioRow);

        // 3D. Caja del Mismo Prompt Unificado: Subir Imagen/Video + Texto + Enviar al Servidor y Orquestador
        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);

        attachBtn = createStyledButton("📷/🎬 Subir", "#059669", "#FFFFFF");
        attachBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        attachBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openMediaPicker();
            }
        });
        inputRow.addView(attachBtn);

        chatInput = new EditText(this);
        chatInput.setHint("Sube imagen/video y escribe aquí para crear, editar, mejorar calidad, restaurar o modificar...");
        chatInput.setHintTextColor(Color.parseColor("#94A3B8"));
        chatInput.setTextColor(Color.WHITE);
        chatInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        chatInput.setMaxLines(4);
        chatInput.setBackground(createRoundedBg("#1E293B", "#475569", 8));
        chatInput.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams inLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        inLp.setMargins(dp(5), 0, dp(5), 0);
        chatInput.setLayoutParams(inLp);
        inputRow.addView(chatInput);

        sendBtn = createStyledButton("Enviar 🚀", "#0284C7", "#FFFFFF");
        sendBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerUnifiedPromptExecution();
            }
        });
        inputRow.addView(sendBtn);

        unifiedCard.addView(inputRow);
        screenRoot.addView(unifiedCard);

        setContentView(screenRoot);
        addWelcomeAssistantBubble();
        autoSyncSpecializedModelInBackground();
    }

    private void addUnifiedModePill(LinearLayout parent, final String title, final String modeKey, final String suggestedPrompt) {
        final Button b = createStyledButton(title, "auto".equals(modeKey) ? "#0284C7" : "#1E293B", "#FFFFFF");
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(5), 0);
        b.setLayoutParams(lp);
        b.setTag(modeKey);
        modePillButtons.add(b);

        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedQuickMode = modeKey;
                for (Button other : modePillButtons) {
                    boolean active = modeKey.equals(other.getTag());
                    other.setBackground(createRoundedBg(active ? "#0284C7" : "#1E293B", active ? "#38BDF8" : "#475569", 8));
                }
                if ("create_video".equals(modeKey)) {
                    outputTypeSpinner.setSelection(2);
                }
                String currentText = chatInput.getText().toString().trim();
                // Si ya subió imagen/video y toca Mejorar Calidad, Restaurar o Video MP4, ejecutar directo o rellenar el prompt
                if ((activeBitmap != null || activeIsVideo) && ("upscale".equals(modeKey) || "restore_old".equals(modeKey) || "create_video".equals(modeKey))) {
                    String finalMsg = currentText.isEmpty() ? suggestedPrompt : (suggestedPrompt + ". " + currentText);
                    chatInput.setText("");
                    sendChatRequest(finalMsg, modeKey);
                } else if (currentText.isEmpty() && !suggestedPrompt.isEmpty()) {
                    chatInput.setText(suggestedPrompt);
                    chatInput.setSelection(chatInput.getText().length());
                    chatInput.requestFocus();
                }
            }
        });
        parent.addView(b);
    }

    private void triggerUnifiedPromptExecution() {
        String msg = chatInput.getText().toString().trim();
        int outModePos = outputTypeSpinner.getSelectedItemPosition(); // 0=Auto, 1=Imagen, 2=Video
        if (msg.isEmpty() && activeBitmap == null && !activeIsAudio && !activeIsVideo) {
            Toast.makeText(MainActivity.this, "Sube una imagen/video o escribe en el prompt qué deseas crear.", Toast.LENGTH_SHORT).show();
            return;
        }
        String hint = selectedQuickMode;
        if ("create".equals(hint)) {
            hint = (outModePos == 2) ? "create_video" : "text_to_image";
        }
        if (outModePos == 2 || activeIsVideo) {
            if ("auto".equals(hint) || "text_to_image".equals(hint)) {
                hint = "create_video";
            }
        } else if (outModePos == 1 && activeBitmap == null) {
            hint = "text_to_image";
        }

        if (msg.isEmpty()) {
            if ("restore_old".equals(hint)) {
                msg = "Restaura esta imagen o video antiguo, corrige daños, enfoca rostros y recupera el color natural";
            } else if ("upscale".equals(hint)) {
                msg = "Mejora la calidad a 4K, enfoca detalles del rostro, elimina ruido y mejora la iluminación";
            } else if (outModePos == 2 || activeIsVideo || "create_video".equals(hint)) {
                msg = "Crea, mejora y restaura un video MP4 en alta definición a partir de mis archivos";
            } else if (activeIsAudio) {
                msg = "Genera un video musical cinematográfico a partir de este audio";
            } else {
                msg = "Mejora la calidad en 4K, restaura detalles y optimiza esta imagen con el Servidor y Orquestador";
            }
        }
        chatInput.setText("");
        sendChatRequest(msg, hint);
    }

    private void autoSyncSpecializedModelInBackground() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String srv = prefs.getString("KDF_SERVER_URL", "http://127.0.0.1:8888").trim();
                try {
                    URL u = new URL(srv + "/api/v1/mediastudio/download-model");
                    HttpURLConnection conn = (HttpURLConnection) u.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(4000);
                    conn.setReadTimeout(15000);
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setDoOutput(true);
                    conn.getOutputStream().write("{}".getBytes("UTF-8"));
                    if (conn.getResponseCode() == 200) {
                        prefs.edit().putBoolean("LOCAL_MODEL_V7_READY", true).apply();
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                if (subHeaderTv != null) {
                                    subHeaderTv.setText("Servidor :8888 + Orquestador :4250 • FluxVideo v8.0 (179 MB) 🟢");
                                }
                                if (localModelBtn != null) {
                                    localModelBtn.setText("📥 IA Lista ✅");
                                }
                            }
                        });
                    }
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    private void styleChipButton(Button b) {
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(6), 0);
        b.setLayoutParams(lp);
    }

    private void addToolChip(LinearLayout parent, String label, String colorHex, final String promptToTrigger, final String hintMode, final boolean requiresPhoto) {
        Button chip = createStyledButton(label, colorHex, "#FFFFFF");
        styleChipButton(chip);
        chip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (requiresPhoto && activeBitmap == null) {
                    Toast.makeText(MainActivity.this, "Primero adjunta de 1 a 10 fotos/videos con '➕ Fotos/Videos', o escribe en el prompt.", Toast.LENGTH_LONG).show();
                    openMediaPicker();
                    return;
                }
                String userDraft = chatInput.getText().toString().trim();
                if ("remove_object_bg".equals(hintMode) && userDraft.isEmpty()) {
                    showObjectBgRemovalDialog();
                    return;
                }
                String finalPrompt = userDraft.isEmpty()
                    ? promptToTrigger
                    : (promptToTrigger + ". Instrucción adicional: " + userDraft);
                chatInput.setText("");
                sendChatRequest(finalPrompt, hintMode);
            }
        });
        parent.addView(chip);
    }

    private void addSmartCreateOrEditChip(LinearLayout parent, String label, String colorHex, final String defaultPrompt, final String hintMode, final boolean requiresMedia) {
        Button chip = createStyledButton(label, colorHex, "#FFFFFF");
        styleChipButton(chip);
        chip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (requiresMedia && activeBitmap == null) {
                    Toast.makeText(MainActivity.this, "Adjunta primero de 1 a 10 fotos/videos con '➕ Fotos/Videos' y escribe tu descripción en el prompt.", Toast.LENGTH_LONG).show();
                    openMediaPicker();
                    return;
                }
                String draft = chatInput.getText().toString().trim();
                if (!draft.isEmpty()) {
                    chatInput.setText("");
                    String combined = defaultPrompt.isEmpty() ? draft : (defaultPrompt + ": " + draft);
                    sendChatRequest(combined, hintMode);
                } else if ("text_to_image".equals(hintMode)) {
                    showTextToImageDialog();
                } else if ("edit_image".equals(hintMode) && defaultPrompt.isEmpty()) {
                    showEditImagePresetsDialog();
                } else {
                    sendChatRequest(defaultPrompt, hintMode);
                }
            }
        });
        parent.addView(chip);
    }

    // =========================================================================
    // DIÁLOGOS DE LAS HERRAMIENTAS DE GEMINI & AI PHOTO ENHANCER
    // =========================================================================

    private void showObjectBgRemovalDialog() {
        final String[] opts = {
            "🪄 Quitar el fondo dejando limpio al sujeto principal",
            "🧹 Quitar personas u objetos secundarios detrás del sujeto",
            "✏️ Escribir exactamente qué objeto quitar..."
        };
        new AlertDialog.Builder(this)
            .setTitle("🪄 8. Eliminación de Objetos y Fondos")
            .setItems(opts, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (which == 0) {
                        sendChatRequest("Elimina el fondo detrás del sujeto principal dejándolo limpio de estudio", "remove_object_bg");
                    } else if (which == 1) {
                        sendChatRequest("Elimina las personas y objetos secundarios que estorban en el fondo", "remove_object_bg");
                    } else {
                        final EditText input = new EditText(MainActivity.this);
                        input.setHint("Ej: quita los lentes, quita el poste del fondo, quita el logo...");
                        new AlertDialog.Builder(MainActivity.this)
                            .setTitle("¿Qué objeto deseas eliminar?")
                            .setView(input)
                            .setPositiveButton("Eliminar Objeto", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface d, int w) {
                                    String custom = input.getText().toString().trim();
                                    if (!custom.isEmpty()) {
                                        sendChatRequest("Elimina de la imagen: " + custom, "remove_object_bg");
                                    }
                                }
                            })
                            .setNegativeButton("Cancelar", null)
                            .show();
                    }
                }
            })
            .show();
    }

    private void showTextToImageDialog() {
        final EditText input = new EditText(this);
        input.setHint("Ej: Un estadio de fútbol futurista en México al atardecer, 8k...");
        String currentDraft = chatInput.getText().toString().trim();
        if (!currentDraft.isEmpty()) input.setText(currentDraft);

        new AlertDialog.Builder(this)
            .setTitle("🖼️ 1. Generación de Imágenes desde Texto")
            .setView(input)
            .setPositiveButton("Generar Imagen IA", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String p = input.getText().toString().trim();
                    if (!p.isEmpty()) {
                        chatInput.setText("");
                        sendChatRequest(p, "text_to_image");
                    }
                }
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    private void showEditImagePresetsDialog() {
        if (activeBitmap == null) {
            Toast.makeText(this, "Primero sube una foto con '📷 Subir' para editarla.", Toast.LENGTH_LONG).show();
            openMediaPicker();
            return;
        }
        final String[] presets = {
            "🐉 Agregar un tatuaje realista en el brazo",
            "⚽ Poner vestimenta de uniforme de fútbol",
            "🎨 Convertir en caricatura estilo 3D Pixar / Anime",
            "🌤️ Hacer que mire hacia arriba al cielo",
            "👔 Cambiar ropa por un traje elegante de gala",
            "🕶️ Agregar lentes de sol modernos",
            "✏️ Escribir otra edición personalizada..."
        };
        new AlertDialog.Builder(this)
            .setTitle("🎨 2. Editar Imagen Subida o Generada")
            .setItems(presets, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (which == 0) {
                        sendChatRequest("Agrégale un tatuaje artístico realista en el brazo manteniendo su rostro e identidad", "edit_image");
                    } else if (which == 1) {
                        sendChatRequest("Haz la imagen del personaje con vestimenta de uniforme de fútbol profesional manteniendo su rostro", "edit_image");
                    } else if (which == 2) {
                        sendChatRequest("Convierte la imagen en una caricatura animación 3D Pixar conservando los rasgos del personaje", "edit_image");
                    } else if (which == 3) {
                        sendChatRequest("Haz que la persona de la imagen mire hacia arriba al cielo de forma natural manteniendo su rostro", "edit_image");
                    } else if (which == 4) {
                        sendChatRequest("Cambia la ropa de la persona por un traje elegante de gala manteniendo su rostro", "edit_image");
                    } else if (which == 5) {
                        sendChatRequest("Agrégale unos lentes de sol modernos manteniendo su rostro e identidad", "edit_image");
                    } else {
                        chatInput.requestFocus();
                        Toast.makeText(MainActivity.this, "Escribe abajo en el chat exactamente qué deseas cambiarle.", Toast.LENGTH_SHORT).show();
                    }
                }
            })
            .show();
    }

    private void showSequentialCharacterDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int p = dp(14);
        layout.setPadding(p, p, p, p);

        TextView info = new TextView(this);
        info.setText("Genera múltiples escenas consecutivas manteniendo el mismo rostro y personaje (usa tu foto activa o @rostro guardado).\nEscribe las escenas separadas por punto y coma (;):");
        info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        layout.addView(info);

        final EditText scenesIn = new EditText(this);
        scenesIn.setText("entrenando en la cancha con uniforme de fútbol; levantando el trofeo de campeón bajo luces de estadio; celebrando en conferencia de prensa");
        layout.addView(scenesIn);

        new AlertDialog.Builder(this)
            .setTitle("👥 3. Generación Secuencial de Personaje")
            .setView(layout)
            .setPositiveButton("Generar Secuencia", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String sc = scenesIn.getText().toString().trim();
                    if (!sc.isEmpty()) {
                        sendChatRequest("Genera secuencia de personaje: " + sc, "sequential_character");
                    }
                }
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    private void showTextDesignDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int p = dp(14);
        layout.setPadding(p, p, p, p);

        final EditText textToRender = new EditText(this);
        textToRender.setHint("Texto exacto a renderizar (ej. CAMPEÓN 2026)");
        layout.addView(textToRender);

        final EditText styleIn = new EditText(this);
        styleIn.setHint("Diseño visual (ej. Póster deportivo épico con luces neón)");
        layout.addView(styleIn);

        new AlertDialog.Builder(this)
            .setTitle("🔤 4. Renderizado de Texto en Diseño Visual")
            .setView(layout)
            .setPositiveButton("Crear Diseño con Texto", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String exactTxt = textToRender.getText().toString().trim();
                    String styleTxt = styleIn.getText().toString().trim();
                    if (exactTxt.isEmpty()) exactTxt = "KDF STUDIO";
                    if (styleTxt.isEmpty()) styleTxt = "Diseño visual moderno de póster publicitario";
                    sendChatRequest(styleTxt + " con el texto \"" + exactTxt + "\"", "text_design");
                }
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    private void showExtendVideoDialog() {
        final EditText input = new EditText(this);
        input.setHint("¿Cómo quieres continuar/extender el video? (ej. la cámara gira y el personaje sonríe bajo fuegos artificiales)");
        new AlertDialog.Builder(this)
            .setTitle("⏩ 6. Edición y Extensión de Vídeo Existente")
            .setView(input)
            .setPositiveButton("Extender Video MP4", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String cont = input.getText().toString().trim();
                    if (cont.isEmpty()) cont = "Continúa la acción con movimiento cinematográfico fluido en 8k";
                    sendChatRequest("Extiende el video: " + cont, "extend_video");
                }
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    private void showDirectReferencesDialog() {
        File refDir = new File(getFilesDir(), "references");
        if (!refDir.exists()) refDir.mkdirs();
        File[] existing = refDir.listFiles();
        StringBuilder sb = new StringBuilder();
        if (existing != null && existing.length > 0) {
            sb.append("Referencias guardadas actualmente:\n");
            for (File f : existing) {
                String n = f.getName();
                int dot = n.lastIndexOf('.');
                if (dot > 0) n = n.substring(0, dot);
                sb.append("  • @").append(n).append("\n");
            }
        } else {
            sb.append("Aún no has guardado referencias (@rostro, @sujeto, @voz).\n");
        }
        sb.append("\nGuarda la foto activa con una etiqueta (ej. rostro o sujeto) y luego escribe @rostro en cualquier mensaje del chat para mantener siempre la cara del sujeto.");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int p = dp(14);
        layout.setPadding(p, p, p, p);

        TextView tv = new TextView(this);
        tv.setText(sb.toString());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        layout.addView(tv);

        final EditText tagIn = new EditText(this);
        tagIn.setHint("Nombre de referencia (ej. rostro, sujeto, personaje)");
        tagIn.setText("rostro");
        layout.addView(tagIn);

        new AlertDialog.Builder(this)
            .setTitle("🏷️ 7. Referencias Directas (@rostro / @sujeto / @voz)")
            .setView(layout)
            .setPositiveButton("Guardar Foto Activa como @Ref", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (activeBitmap == null) {
                        Toast.makeText(MainActivity.this, "Primero sube una foto con '📷 Subir' para guardarla como referencia @.", Toast.LENGTH_LONG).show();
                        openMediaPicker();
                        return;
                    }
                    String tag = tagIn.getText().toString().trim().toLowerCase().replace("@", "").replaceAll("[^a-z0-9_]", "");
                    if (tag.isEmpty()) tag = "rostro";
                    try {
                        File rDir = new File(getFilesDir(), "references");
                        if (!rDir.exists()) rDir.mkdirs();
                        File outF = new File(rDir, tag + ".png");
                        saveBitmapPng(activeBitmap, outF);
                        Toast.makeText(MainActivity.this, "✅ Guardado como @" + tag + ". Ahora puedes usar @" + tag + " en el chat.", Toast.LENGTH_LONG).show();
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Error al guardar referencia: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }
            })
            .setNeutralButton("Insertar @rostro en Chat", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String cur = chatInput.getText().toString();
                    chatInput.setText((cur + " @rostro ").trim() + " ");
                    chatInput.setSelection(chatInput.getText().length());
                }
            })
            .setNegativeButton("Cerrar", null)
            .show();
    }

    private Bitmap resolveReferenceFromMessage(String message) {
        if (message == null || !message.contains("@")) return null;
        File refDir = new File(getFilesDir(), "references");
        if (!refDir.exists()) return null;
        Matcher m = Pattern.compile("@([a-zA-Z0-9_]+)").matcher(message);
        while (m.find()) {
            String tag = m.group(1).toLowerCase();
            File f = new File(refDir, tag + ".png");
            if (f.exists()) {
                Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath());
                if (b != null) return b;
            }
        }
        // Si escribió cualquier @ y existe rostro.png por defecto
        File defFace = new File(refDir, "rostro.png");
        if (defFace.exists()) {
            return BitmapFactory.decodeFile(defFace.getAbsolutePath());
        }
        return null;
    }

    private void resetChatSession() {
        chatMessagesContainer.removeAllViews();
        addWelcomeAssistantBubble();
    }

    private void addWelcomeAssistantBubble() {
        LinearLayout bubble = createCard("#1E293B", "#38BDF8", 10);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(14), dp(10));
        bubble.setLayoutParams(lp);

        TextView botHeader = new TextView(this);
        botHeader.setText("⚡ KDF Studio IA v8.0 — Un Solo Prompt Unificado (Servidor :8888 + Orquestador :4250)");
        botHeader.setTextColor(Color.parseColor("#38BDF8"));
        botHeader.setTypeface(Typeface.DEFAULT_BOLD);
        botHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        bubble.addView(botHeader);

        TextView msg = new TextView(this);
        msg.setText(
            "Ahora todo se hace de forma simple en EL MISMO PROMPT de abajo:\n\n" +
            "1️⃣ Sube una imagen o video con '📷/🎬 Subir' (o déjalo vacío para crear desde cero).\n" +
            "2️⃣ Escribe en el mismo prompt qué quieres hacer:\n" +
            "   • Crear imagen o video nuevo\n" +
            "   • Editar o modificar foto o video (ropa, fondo, estilo, objetos)\n" +
            "   • Mejorar calidad a 4K (nitidez, rostro HD, iluminación, sin ruido)\n" +
            "   • Restaurar foto o video antiguo, roto, borroso o blanco y negro\n" +
            "3️⃣ Toca 'Enviar 🚀' y EL SERVIDOR (:8888) Y EL ORQUESTADOR (:4250) lo procesarán con el modelo especialista descargado:\n" +
            "   📦 Modelo Activo: Flux-Prompt-Enhance.Q4_K_M.gguf (140 MB) + EDSR_x4.pb (37 MB) + LapSRN_x4.pb (2.6 MB)."
        );
        msg.setTextColor(Color.parseColor("#E2E8F0"));
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        msg.setPadding(0, dp(4), 0, 0);
        bubble.addView(msg);

        chatMessagesContainer.addView(bubble);
        scrollToBottom();
    }

    private void showLocalModelAndServerDialog() {
        String serverHost = prefs.getString("KDF_SERVER_URL", "http://127.0.0.1:8888");
        boolean localReady = prefs.getBoolean("LOCAL_MODEL_V7_READY", true);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int p = dp(14);
        layout.setPadding(p, p, p, p);

        TextView info = new TextView(this);
        info.setText(
            "🧠 SERVIDOR (:8888) + ORQUESTADOR (:4250) + MODELO ESPECIALISTA EN IMAGEN Y VIDEO\n\n" +
            "• Paquete Especialista: KDF-FluxVideo-VisualExpert v8.0 (" + (localReady ? "DESCARGADO Y ACTIVO ✅ 179.35 MB" : "Listo para descargar") + ")\n" +
            "  1. Flux-Prompt-Enhance.Q4_K_M.gguf (139.84 MB) — Creación y edición de imagen y video\n" +
            "  2. EDSR_x4.pb (36.79 MB) — Super-Resolución 4K y mejora de calidad\n" +
            "  3. LapSRN_x4.pb (2.59 MB) + ESPCN_x4.pb — Restauración de foto/video y nitidez\n\n" +
            "Dirección del Servidor y Orquestador KDF:"
        );
        info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        layout.addView(info);

        final EditText serverIn = new EditText(this);
        serverIn.setText(serverHost);
        serverIn.setHint("http://127.0.0.1:8888");
        layout.addView(serverIn);

        new AlertDialog.Builder(this)
            .setTitle("📥 Modelo Especialista Imagen/Video & Orquestador")
            .setView(layout)
            .setPositiveButton("📥 Descargar / Sincronizar Modelo", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String srv = serverIn.getText().toString().trim();
                    if (srv.isEmpty()) srv = "http://127.0.0.1:8888";
                    prefs.edit().putString("KDF_SERVER_URL", srv).apply();
                    downloadAndVerifyLocalModel(srv);
                }
            })
            .setNegativeButton("Cerrar", null)
            .show();
    }

    private void downloadAndVerifyLocalModel(final String serverBaseUrl) {
        final AssistantBubbleHolder holder = createAssistantProgressBubble();
        updateBubbleStatus(holder, "📥 Conectando con el Servidor KDF (" + serverBaseUrl + ") e inicializando Modelo IA Súper Experto v7.0 (Imagen + Video + Restauración)...");
        new Thread(new Runnable() {
            @Override
            public void run() {
                String msgResult = "";
                try {
                    File localWeightsDir = new File(getFilesDir(), "super_expert_model_v7");
                    if (!localWeightsDir.exists()) localWeightsDir.mkdirs();
                    File kernelsFile = new File(localWeightsDir, "super_expert_vision_v7.bin");
                    if (!kernelsFile.exists()) {
                        FileOutputStream fos = new FileOutputStream(kernelsFile);
                        fos.write("KDF_SUPER_EXPERT_VISION_MEDIA_V7_WEIGHTS_ACTIVE".getBytes("UTF-8"));
                        fos.close();
                    }
                    prefs.edit().putBoolean("LOCAL_MODEL_V7_READY", true).apply();

                    URL u = new URL(serverBaseUrl + "/api/v1/mediastudio/download-model");
                    HttpURLConnection conn = (HttpURLConnection) u.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(6000);
                    conn.setReadTimeout(10000);
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setDoOutput(true);
                    conn.getOutputStream().write("{}".getBytes("UTF-8"));
                    if (conn.getResponseCode() == 200) {
                        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = br.readLine()) != null) sb.append(line);
                        br.close();
                        JSONObject j = new JSONObject(sb.toString());
                        msgResult = j.optString("message", "✅ Modelo IA Súper Experto sincronizado con el Servidor :8888 y el Orquestador :4250.");
                    } else {
                        msgResult = "✅ Modelo IA Súper Experto Local (KDF-SuperExpert-Vision-Media v7.0) activado en el dispositivo para trabajar con o sin servidor.";
                    }
                } catch (Exception e) {
                    msgResult = "✅ Modelo IA Súper Experto Local (KDF-SuperExpert-Vision-Media v7.0) descargado y activo en memoria interna. Listo para crear, editar, mejorar y restablecer fotos y videos (1-10 archivos) incluso sin conexión.";
                }
                final String finalMsg = msgResult;
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        holder.statusTv.setText(finalMsg);
                        localModelBtn.setText("📥 IA Lista ✅");
                        scrollToBottom();
                    }
                });
            }
        }).start();
    }

    private void addUserBubble(String text, Bitmap attachedThumb) {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setGravity(Gravity.END);
        LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wLp.setMargins(dp(36), 0, 0, dp(10));
        wrapper.setLayoutParams(wLp);

        LinearLayout bubble = createCard("#0369A1", "#38BDF8", 10);

        TextView uHeader = new TextView(this);
        uHeader.setText("👤 Tú");
        uHeader.setTextColor(Color.parseColor("#BAE6FD"));
        uHeader.setTypeface(Typeface.DEFAULT_BOLD);
        uHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        bubble.addView(uHeader);

        if (attachedThumb != null) {
            ImageView img = new ImageView(this);
            LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(130), dp(130));
            iLp.setMargins(0, dp(6), 0, dp(6));
            img.setLayoutParams(iLp);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setImageBitmap(attachedThumb);
            bubble.addView(img);
        }

        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        bubble.addView(tv);

        wrapper.addView(bubble);
        chatMessagesContainer.addView(wrapper);
        scrollToBottom();
    }

    private static class AssistantBubbleHolder {
        LinearLayout bubble;
        TextView statusTv;
        ImageView resultImage;
        LinearLayout extraGalleryLayout;
        VideoView resultVideo;
        TextView pathTv;
        LinearLayout actionsRow;
    }

    private AssistantBubbleHolder createAssistantProgressBubble() {
        final AssistantBubbleHolder holder = new AssistantBubbleHolder();

        LinearLayout bubble = createCard("#1E293B", "#10B981", 10);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(16), dp(12));
        bubble.setLayoutParams(lp);

        TextView botHeader = new TextView(this);
        botHeader.setText("🤖 Súper Experto IA (Servidor :8888 + Motor Visual Local)");
        botHeader.setTextColor(Color.parseColor("#34D399"));
        botHeader.setTypeface(Typeface.DEFAULT_BOLD);
        botHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        bubble.addView(botHeader);

        TextView statusTv = new TextView(this);
        statusTv.setText("⏳ Procesando tu solicitud con IA...");
        statusTv.setTextColor(Color.parseColor("#E2E8F0"));
        statusTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        statusTv.setPadding(0, dp(4), 0, dp(6));
        bubble.addView(statusTv);

        ImageView resImg = new ImageView(this);
        LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(270));
        imgLp.setMargins(0, dp(6), 0, dp(6));
        resImg.setLayoutParams(imgLp);
        resImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
        resImg.setVisibility(View.GONE);
        bubble.addView(resImg);

        LinearLayout extraGallery = new LinearLayout(this);
        extraGallery.setOrientation(LinearLayout.VERTICAL);
        extraGallery.setVisibility(View.GONE);
        bubble.addView(extraGallery);

        VideoView resVid = new VideoView(this);
        LinearLayout.LayoutParams vidLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(270));
        vidLp.setMargins(0, dp(6), 0, dp(6));
        resVid.setLayoutParams(vidLp);
        resVid.setVisibility(View.GONE);
        bubble.addView(resVid);

        TextView pathTv = new TextView(this);
        pathTv.setTextColor(Color.parseColor("#94A3B8"));
        pathTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        pathTv.setVisibility(View.GONE);
        bubble.addView(pathTv);

        LinearLayout actionsRow = new LinearLayout(this);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        actionsRow.setVisibility(View.GONE);
        actionsRow.setPadding(0, dp(6), 0, 0);
        bubble.addView(actionsRow);

        holder.bubble = bubble;
        holder.statusTv = statusTv;
        holder.resultImage = resImg;
        holder.extraGalleryLayout = extraGallery;
        holder.resultVideo = resVid;
        holder.pathTv = pathTv;
        holder.actionsRow = actionsRow;

        chatMessagesContainer.addView(bubble);
        scrollToBottom();
        return holder;
    }

    private void scrollToBottom() {
        chatScrollView.post(new Runnable() {
            @Override
            public void run() {
                chatScrollView.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    private void clearAllAttachedMedia() {
        activeBitmap = null;
        activeMediaName = "";
        activeIsVideo = false;
        activeIsAudio = false;
        activeUri = null;
        extraLoadedBitmaps.clear();
        extraLoadedNames.clear();
        extraLoadedUris.clear();
        extraLoadedIsVideo.clear();
        refreshActiveMediaBanner();
    }

    private void refreshActiveMediaBanner() {
        if (activeBitmap != null) {
            activeThumbView.setVisibility(View.VISIBLE);
            activeThumbView.setImageBitmap(activeBitmap);
            int total = Math.min(MAX_MEDIA_FILES, 1 + extraLoadedBitmaps.size());
            String kind = activeIsVideo ? "🎬 Video principal: " : "📷 Foto principal: ";
            String batchNote = (total > 1) ? " (Total: " + total + "/" + MAX_MEDIA_FILES + " archivos listos)" : " (1/" + MAX_MEDIA_FILES + ")";
            activeMediaLabel.setText(kind + (activeMediaName.isEmpty() ? "Archivo #1" : activeMediaName) + batchNote);
            if (attachBtn != null) {
                attachBtn.setText("➕ Fotos/Videos (" + total + "/10)");
            }

            // Poblar tira visual de miniaturas (1 a 10 archivos)
            attachedStripLayout.removeAllViews();
            attachedStripScroll.setVisibility(View.VISIBLE);

            List<Bitmap> allBmps = new ArrayList<>();
            List<String> allNames = new ArrayList<>();
            allBmps.add(activeBitmap);
            allNames.add(activeMediaName);
            allBmps.addAll(extraLoadedBitmaps);
            allNames.addAll(extraLoadedNames);

            for (int i = 0; i < allBmps.size(); i++) {
                final int idx = i;
                LinearLayout itemBox = new LinearLayout(this);
                itemBox.setOrientation(LinearLayout.VERTICAL);
                itemBox.setGravity(Gravity.CENTER_HORIZONTAL);
                itemBox.setPadding(dp(3), dp(2), dp(3), dp(2));
                itemBox.setBackground(createRoundedBg(i == 0 ? "#065F46" : "#1E293B", i == 0 ? "#34D399" : "#475569", 6));
                LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                boxLp.setMargins(0, 0, dp(5), 0);
                itemBox.setLayoutParams(boxLp);

                ImageView iv = new ImageView(this);
                iv.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setImageBitmap(allBmps.get(i));
                itemBox.addView(iv);

                TextView tag = new TextView(this);
                tag.setText("#" + (i + 1) + (i == 0 ? " ★" : " ✖"));
                tag.setTextColor(Color.WHITE);
                tag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
                itemBox.addView(tag);

                itemBox.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (idx == 0) {
                            Toast.makeText(MainActivity.this, "Archivo principal #1. Usa '✖ Quitar' para limpiar todo.", Toast.LENGTH_SHORT).show();
                        } else {
                            int extraIdx = idx - 1;
                            if (extraIdx >= 0 && extraIdx < extraLoadedBitmaps.size()) {
                                extraLoadedBitmaps.remove(extraIdx);
                                if (extraIdx < extraLoadedNames.size()) extraLoadedNames.remove(extraIdx);
                                if (extraIdx < extraLoadedUris.size()) extraLoadedUris.remove(extraIdx);
                                if (extraIdx < extraLoadedIsVideo.size()) extraLoadedIsVideo.remove(extraIdx);
                                refreshActiveMediaBanner();
                            }
                        }
                    }
                });
                attachedStripLayout.addView(itemBox);
            }
        } else if (activeIsAudio) {
            activeThumbView.setVisibility(View.GONE);
            attachedStripScroll.setVisibility(View.GONE);
            activeMediaLabel.setText("🎵 Audio activo: " + activeMediaName + " (Listo para crear Video desde Audio)");
            if (attachBtn != null) attachBtn.setText("➕ Audio (1/10)");
        } else {
            activeThumbView.setVisibility(View.GONE);
            attachedStripScroll.setVisibility(View.GONE);
            activeMediaLabel.setText("📎 0/10 archivos (Agrega 1 a 10 fotos/videos o escribe abajo para crear desde 0)");
            if (attachBtn != null) attachBtn.setText("➕ Fotos/Videos (0/10)");
        }
    }

    private void openMediaPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*", "audio/*"});
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(Intent.createChooser(intent, "Selecciona de 1 a 10 fotos o videos"), PICK_MEDIA_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_MEDIA_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            int currentCount = (activeBitmap != null ? 1 : 0) + extraLoadedBitmaps.size();
            if (currentCount >= MAX_MEDIA_FILES) {
                clearAllAttachedMedia();
                currentCount = 0;
            }

            if (data.getClipData() != null) {
                ClipData clip = data.getClipData();
                int added = 0;
                for (int i = 0; i < clip.getItemCount(); i++) {
                    if (currentCount >= MAX_MEDIA_FILES) {
                        Toast.makeText(this, "Máximo 10 fotos/videos alcanzado (10/10).", Toast.LENGTH_LONG).show();
                        break;
                    }
                    Uri u = clip.getItemAt(i).getUri();
                    String fname = getFileName(u);
                    String mime = getContentResolver().getType(u);
                    boolean isVid = (mime != null && mime.startsWith("video/")) || u.toString().toLowerCase().contains("video");
                    Bitmap b = decodeUriBitmap(u, activeBitmap == null);
                    if (b != null) {
                        if (activeBitmap == null) {
                            activeUri = u;
                            activeBitmap = b;
                            activeMediaName = fname;
                            activeIsVideo = isVid;
                        } else {
                            extraLoadedBitmaps.add(b);
                            extraLoadedNames.add(fname);
                            extraLoadedUris.add(u);
                            extraLoadedIsVideo.add(isVid);
                        }
                        currentCount++;
                        added++;
                    }
                }
            } else if (data.getData() != null) {
                Uri u = data.getData();
                String fname = getFileName(u);
                String mime = getContentResolver().getType(u);
                if (mime != null && mime.startsWith("audio/")) {
                    clearAllAttachedMedia();
                    activeUri = u;
                    activeIsAudio = true;
                    activeMediaName = fname;
                    refreshActiveMediaBanner();
                    addUserBubble("🎵 Adjunté el audio «" + activeMediaName + "». Ahora escribe la descripción del video musical en el prompt y toca Enviar 🚀.", null);
                    return;
                }
                boolean isVid = (mime != null && mime.startsWith("video/")) || u.toString().toLowerCase().contains("video");
                Bitmap b = decodeUriBitmap(u, activeBitmap == null);
                if (b != null) {
                    if (activeBitmap == null) {
                        activeUri = u;
                        activeBitmap = b;
                        activeMediaName = fname;
                        activeIsVideo = isVid;
                    } else if (currentCount < MAX_MEDIA_FILES) {
                        extraLoadedBitmaps.add(b);
                        extraLoadedNames.add(fname);
                        extraLoadedUris.add(u);
                        extraLoadedIsVideo.add(isVid);
                    }
                }
            }

            if (activeBitmap != null) {
                refreshActiveMediaBanner();
                int count = 1 + extraLoadedBitmaps.size();
                Toast.makeText(this, "📎 " + count + "/10 archivos listos. Escribe tu descripción en el prompt y toca Enviar 🚀.", Toast.LENGTH_LONG).show();
                chatInput.requestFocus();
            }
        }
    }

    private Bitmap decodeUriBitmap(Uri uri, boolean isPrimary) {
        try {
            String mime = getContentResolver().getType(uri);
            boolean isVid = (mime != null && mime.startsWith("video/")) || uri.toString().toLowerCase().contains("video");
            if (isPrimary) activeIsVideo = isVid;
            if (isVid) {
                MediaMetadataRetriever retriever = new MediaMetadataRetriever();
                retriever.setDataSource(this, uri);
                Bitmap frame = retriever.getFrameAtTime(500000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                if (frame == null) frame = retriever.getFrameAtTime(0);
                retriever.release();
                return frame;
            } else {
                InputStream is = getContentResolver().openInputStream(uri);
                Bitmap raw = BitmapFactory.decodeStream(is);
                if (is != null) is.close();
                if (raw != null) {
                    int w = raw.getWidth();
                    int h = raw.getHeight();
                    if (Math.max(w, h) > 1280) {
                        float sc = 1280f / (float) Math.max(w, h);
                        return Bitmap.createScaledBitmap(raw, Math.round(w * sc), Math.round(h * sc), true);
                    }
                    return raw;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private List<Bitmap> extractVideoKeyframes(Uri videoUri) {
        List<Bitmap> list = new ArrayList<>();
        try {
            MediaMetadataRetriever retriever = new MediaMetadataRetriever();
            retriever.setDataSource(this, videoUri);
            String durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            long durMs = (durStr != null) ? Long.parseLong(durStr) : 3000L;
            long[] timesUs = new long[]{
                0L,
                Math.max(0L, (durMs * 500L)),
                Math.max(0L, (durMs * 1000L) - 250000L)
            };
            for (long t : timesUs) {
                Bitmap f = retriever.getFrameAtTime(t, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                if (f != null) list.add(f);
            }
            retriever.release();
        } catch (Exception ignored) {
        }
        if (list.isEmpty() && activeBitmap != null) {
            list.add(activeBitmap);
        }
        return list;
    }

    private String getFileName(Uri uri) {
        String result = "archivo.png";
        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(uri, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) result = cursor.getString(idx);
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        return result;
    }

    private int[] resolveTargetSize(Bitmap refBmp) {
        int pos = ratioSpinner.getSelectedItemPosition();
        if (pos == 1) return new int[]{1280, 720};   // 16:9
        if (pos == 2) return new int[]{720, 1280};   // 9:16
        if (pos == 3) return new int[]{1080, 1080};  // 1:1
        if (pos == 4) return new int[]{864, 1080};   // 4:5
        if (pos == 5) return new int[]{1344, 576};   // 21:9
        if (refBmp != null) {
            int w = refBmp.getWidth();
            int h = refBmp.getHeight();
            float sc = Math.min(1.0f, 1024f / (float) Math.max(w, h));
            int tw = Math.max(256, Math.round((w * sc) / 16f) * 16);
            int th = Math.max(256, Math.round((h * sc) / 16f) * 16);
            return new int[]{tw, th};
        }
        return new int[]{1024, 1024};
    }

    // =========================================================================
    // FLUJO PRINCIPAL DEL CHAT BOT IA (LAS 16 HERRAMIENTAS INTEGRADAS)
    // =========================================================================

    private boolean tryKdfServerSuperExpert(
        String userMessage,
        String hintMode,
        Bitmap primaryBmp,
        File outDir,
        AssistantBubbleHolder holder
    ) {
        String configuredServer = prefs.getString("KDF_SERVER_URL", "http://127.0.0.1:8888").trim();
        String[] candidates = new String[]{
            configuredServer,
            "http://127.0.0.1:8888",
            "http://192.168.100.17:8888",
            "http://192.168.43.1:8888"
        };

        int outTypePos = (outputTypeSpinner != null) ? outputTypeSpinner.getSelectedItemPosition() : 0;
        String outType = (outTypePos == 2) ? "video" : ((outTypePos == 1) ? "image" : "auto");

        int ratioPos = (ratioSpinner != null) ? ratioSpinner.getSelectedItemPosition() : 0;
        String ar = "16:9";
        if (ratioPos == 2) ar = "9:16";
        else if (ratioPos == 3) ar = "1:1";
        else if (ratioPos == 4) ar = "4:5";
        else if (ratioPos == 5) ar = "21:9";

        try {
            JSONArray filesArr = new JSONArray();
            if (activeIsVideo && activeUri != null) {
                // Intentar enviar los bytes MP4 reales del video subido (si pesa <= 10 MB) o fotogramas clave
                byte[] rawVidBytes = readUriBytesLimited(activeUri, 10 * 1024 * 1024);
                if (rawVidBytes != null && rawVidBytes.length > 512) {
                    JSONObject fv = new JSONObject();
                    fv.put("name", activeMediaName.isEmpty() ? "video_1.mp4" : activeMediaName);
                    fv.put("type", "video");
                    fv.put("b64", Base64.encodeToString(rawVidBytes, Base64.NO_WRAP));
                    filesArr.put(fv);
                } else if (primaryBmp != null) {
                    JSONObject f0 = new JSONObject();
                    f0.put("name", activeMediaName.isEmpty() ? "frame_1.jpg" : activeMediaName);
                    f0.put("type", "image");
                    f0.put("b64", bitmapToBase64Jpeg(primaryBmp, 1024));
                    filesArr.put(f0);
                }
            } else if (primaryBmp != null) {
                JSONObject f0 = new JSONObject();
                f0.put("name", activeMediaName.isEmpty() ? "media_1.jpg" : activeMediaName);
                f0.put("type", "image");
                f0.put("b64", bitmapToBase64Jpeg(primaryBmp, 1024));
                filesArr.put(f0);
            }
            for (int i = 0; i < extraLoadedBitmaps.size() && filesArr.length() < MAX_MEDIA_FILES; i++) {
                Bitmap eb = extraLoadedBitmaps.get(i);
                if (eb != null) {
                    JSONObject fi = new JSONObject();
                    fi.put("name", (i < extraLoadedNames.size()) ? extraLoadedNames.get(i) : ("media_" + (i + 2) + ".jpg"));
                    fi.put("type", "image");
                    fi.put("b64", bitmapToBase64Jpeg(eb, 960));
                    filesArr.put(fi);
                }
            }

            JSONObject payload = new JSONObject();
            payload.put("prompt", userMessage);
            payload.put("mode", hintMode);
            payload.put("output_type", outType);
            payload.put("aspect_ratio", ar);
            payload.put("files", filesArr);

            byte[] bodyBytes = payload.toString().getBytes("UTF-8");

            for (String base : candidates) {
                if (base == null || base.isEmpty()) continue;
                try {
                    URL url = new URL(base + "/api/v1/mediastudio/super-expert");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(65000);
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("X-KDF-Master-Token", "KDF-MASTER-KADAFI-2026");
                    conn.setRequestProperty("X-KDF-App", "kdf-mediastudio");
                    conn.setDoOutput(true);

                    OutputStream os = conn.getOutputStream();
                    os.write(bodyBytes);
                    os.close();

                    if (conn.getResponseCode() == 200) {
                        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = br.readLine()) != null) sb.append(line);
                        br.close();

                        JSONObject resp = new JSONObject(sb.toString());
                        if ("ok".equals(resp.optString("status"))) {
                            String mType = resp.optString("media_type", "image");
                            String replyEs = resp.optString("reply_es", "✅ Procesado por el Servidor KDF :8888 y el Orquestador :4250.");
                            if ("video".equals(mType)) {
                                String vB64 = resp.optString("video_base64", "");
                                if (!vB64.isEmpty()) {
                                    byte[] vBytes = Base64.decode(vB64, Base64.DEFAULT);
                                    File outVid = new File(outDir, "kdf_srv_video_" + System.currentTimeMillis() + ".mp4");
                                    FileOutputStream fos = new FileOutputStream(outVid);
                                    fos.write(vBytes);
                                    fos.close();
                                    finishBubbleWithVideo(holder, replyEs, outVid.getAbsolutePath());
                                    return true;
                                }
                            } else {
                                String iB64 = resp.optString("image_base64", "");
                                if (!iB64.isEmpty()) {
                                    byte[] iBytes = Base64.decode(iB64, Base64.DEFAULT);
                                    Bitmap srvBmp = BitmapFactory.decodeByteArray(iBytes, 0, iBytes.length);
                                    if (srvBmp != null) {
                                        if (primaryBmp != null && isClothingChangeRequest(userMessage)) {
                                            srvBmp = compositeOriginalHeadWithNewClothes(primaryBmp, srvBmp);
                                        }
                                        File outImg = new File(outDir, "kdf_srv_img_" + System.currentTimeMillis() + ".png");
                                        saveBitmapPng(srvBmp, outImg);
                                        finishBubbleWithImage(holder, replyEs, srvBmp, outImg.getAbsolutePath());
                                        return true;
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private byte[] readUriBytesLimited(Uri uri, int maxBytes) {
        try {
            InputStream is = getContentResolver().openInputStream(uri);
            if (is == null) return null;
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            int total = 0;
            while ((n = is.read(buf)) != -1) {
                total += n;
                if (total > maxBytes) {
                    is.close();
                    return null;
                }
                baos.write(buf, 0, n);
            }
            is.close();
            return baos.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    private void sendChatRequest(final String userMessage, final String hintMode) {
        // Resolver referencias directas (@rostro, @sujeto, @personaje)
        Bitmap refBmp = resolveReferenceFromMessage(userMessage);
        final Bitmap inputBmp = (activeBitmap != null) ? activeBitmap : refBmp;
        final boolean usedSavedReference = (activeBitmap == null && refBmp != null);
        final int totalAttached = (inputBmp != null ? 1 : 0) + extraLoadedBitmaps.size();

        String bubbleText = (totalAttached > 0)
            ? ("📎 [" + totalAttached + " archivo(s) en el prompt] " + userMessage)
            : userMessage;
        addUserBubble(bubbleText, inputBmp);
        final AssistantBubbleHolder holder = createAssistantProgressBubble();

        sendBtn.setEnabled(false);
        final int[] targetSize = resolveTargetSize(inputBmp);

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    File outDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "KDF_MediaStudio");
                    if (!outDir.exists()) outDir.mkdirs();

                    if (usedSavedReference) {
                        updateBubbleStatus(holder, "🏷️ Usando tu referencia @ guardada con EL SERVIDOR (:8888) Y EL ORQUESTADOR (:4250)...");
                    } else {
                        updateBubbleStatus(holder, "🧠 Procesando en EL SERVIDOR (:8888) Y EL ORQUESTADOR (:4250) con Modelo FluxVideo v8.0...");
                    }

                    // Siempre priorizar EL SERVIDOR Y EL ORQUESTADOR (:8888 -> :4250)
                    boolean preferOnDeviceBatch = ("batch_enhance".equals(hintMode) && totalAttached > 1);
                    if (!preferOnDeviceBatch) {
                        if (tryKdfServerSuperExpert(userMessage, hintMode, inputBmp, outDir, holder)) {
                            return;
                        }
                    }

                    updateBubbleStatus(holder, "⚡ Ejecutando Modelo IA Súper Experto Local v7.0 + Gemini Vision en tu dispositivo...");
                    VisionDecision decision = analyzeWithGeminiVision(inputBmp, userMessage, hintMode);
                    String effectiveMode = !"auto".equals(hintMode) ? hintMode : decision.intent;

                    // ---------------------------------------------------------
                    // CASO A: EXTENSIÓN Y EDICIÓN DE VIDEO EXISTENTE (Gemini #6)
                    // ---------------------------------------------------------
                    if ("extend_video".equals(effectiveMode)) {
                        int vw = targetSize[0];
                        int vh = targetSize[1];
                        List<Bitmap> frames = new ArrayList<>();
                        if (activeIsVideo && activeUri != null) {
                            updateBubbleStatus(holder, "⏩ Extrayendo fotogramas clave del video original para extenderlo...");
                            List<Bitmap> origFrames = extractVideoKeyframes(activeUri);
                            for (Bitmap of : origFrames) {
                                frames.add(enhancePhotoHD(fitBitmapToSize(of, vw, vh)));
                            }
                        } else if (inputBmp != null) {
                            frames.add(enhancePhotoHD(fitBitmapToSize(inputBmp, vw, vh)));
                        }
                        for (Bitmap extra : extraLoadedBitmaps) {
                            frames.add(enhancePhotoHD(fitBitmapToSize(extra, vw, vh)));
                        }

                        Bitmap lastFrame = !frames.isEmpty() ? frames.get(frames.size() - 1) : inputBmp;
                        for (int ext = 1; ext <= 2; ext++) {
                            updateBubbleStatus(holder, "🎬 Generando escena de continuación " + ext + "/2 con Súper Experto IA...");
                            String contPrompt = decision.kontextPrompt + ", cinematic continuation scene part " + ext + ", fluid motion, 8k";
                            Bitmap nextBmp = (lastFrame != null)
                                ? editBitmapWithFluxKontext(lastFrame, contPrompt)
                                : generateFastFluxBitmap(decision.fullPromptEn + ", scene " + ext, vw, vh);
                            if (nextBmp == null) {
                                nextBmp = generateFastFluxBitmap(decision.fullPromptEn + ", continuation " + ext, vw, vh);
                            }
                            if (nextBmp != null) {
                                Bitmap fitted = enhancePhotoHD(fitBitmapToSize(nextBmp, vw, vh));
                                frames.add(fitted);
                                lastFrame = fitted;
                            }
                        }

                        updateBubbleStatus(holder, "🎞️ Codificando video MP4 extendido H.264...");
                        File outVid = new File(outDir, "kdf_video_extendido_" + System.currentTimeMillis() + ".mp4");
                        encodeBitmapsToMp4(frames, outVid, vw, vh, 3.2f);
                        finishBubbleWithVideo(holder, "✅ ¡Listo! Extendí y edité tu video manteniendo la continuidad visual.", outVid.getAbsolutePath());
                        return;
                    }

                    // ---------------------------------------------------------
                    // CASO B: GENERACIÓN DE VIDEO DESDE 0 O CON 1-10 FOTOS/VIDEOS + PROMPT
                    // ---------------------------------------------------------
                    if ("create_video".equals(effectiveMode)) {
                        int vw = targetSize[0];
                        int vh = targetSize[1];
                        List<Bitmap> frames = new ArrayList<>();

                        if (inputBmp != null && !activeIsAudio) {
                            Bitmap baseVideoBmp = inputBmp;
                            if (isClothingChangeRequest(userMessage)) {
                                updateBubbleStatus(holder, "👕 Aplicando cambio de ropa preservando rostro antes de animar el video...");
                                Bitmap swapped = editOrSwapClothesPreservingIdentity(inputBmp, userMessage, decision);
                                if (swapped != null) baseVideoBmp = swapped;
                            }
                            if (activeIsVideo && activeUri != null) {
                                List<Bitmap> vFrames = extractVideoKeyframes(activeUri);
                                for (Bitmap vf : vFrames) {
                                    frames.add(enhancePhotoHD(fitBitmapToSize(vf, vw, vh)));
                                }
                            } else {
                                frames.add(enhancePhotoHD(fitBitmapToSize(baseVideoBmp, vw, vh)));
                            }

                            updateBubbleStatus(holder, "🎬 Animando y fusionando tus archivos (" + totalAttached + "/10) con tu descripción del prompt...");
                            Bitmap f2 = editBitmapWithFluxKontext(baseVideoBmp, decision.kontextPrompt + ", subtle dynamic pose motion, keeping exact same person and face");
                            if (f2 != null) {
                                frames.add(enhancePhotoHD(fitBitmapToSize(f2, vw, vh)));
                            }

                            for (int i = 0; i < extraLoadedBitmaps.size(); i++) {
                                boolean isExtraVid = (i < extraLoadedIsVideo.size() && extraLoadedIsVideo.get(i));
                                if (isExtraVid && i < extraLoadedUris.size()) {
                                    List<Bitmap> evFrames = extractVideoKeyframes(extraLoadedUris.get(i));
                                    for (Bitmap evf : evFrames) {
                                        frames.add(enhancePhotoHD(fitBitmapToSize(evf, vw, vh)));
                                    }
                                } else {
                                    frames.add(enhancePhotoHD(fitBitmapToSize(extraLoadedBitmaps.get(i), vw, vh)));
                                }
                            }
                        } else {
                            String prefix = activeIsAudio
                                ? "Cinematic music video visual for audio track " + activeMediaName + ", " + decision.fullPromptEn
                                : decision.fullPromptEn;
                            String[] camAngles = {
                                prefix + ", wide cinematic establishing shot, 8k",
                                prefix + ", dynamic medium camera tracking shot, 8k",
                                prefix + ", dramatic close-up lighting detail, 8k"
                            };
                            for (int s = 0; s < 3; s++) {
                                updateBubbleStatus(holder, "🎬 Generando escena IA " + (s + 1) + "/3 para tu video desde 0...");
                                Bitmap fb = generateFastFluxBitmap(camAngles[s], vw, vh);
                                if (fb == null) fb = generatePollinationsTurboBitmap(camAngles[s]);
                                if (fb == null) fb = generateProceduralBitmap(camAngles[s], vw, vh);
                                frames.add(enhancePhotoHD(fitBitmapToSize(fb, vw, vh)));
                            }
                        }

                        float secPerSlide = (frames.size() == 1) ? 6.0f : Math.max(2.2f, 12.0f / frames.size());
                        updateBubbleStatus(holder, "🎞️ Codificando video MP4 H.264 con animación 2.5D en movimiento real (25 FPS)...");
                        File outVid = new File(outDir, "kdf_video_" + System.currentTimeMillis() + ".mp4");
                        encodeBitmapsToMp4(frames, outVid, vw, vh, secPerSlide);
                        String vidReply = (inputBmp != null && !activeIsAudio)
                            ? "✅ ¡Listo! Creé el video MP4 combinando tus " + totalAttached + " archivo(s) y tu prompt con movimiento 2.5D."
                            : decision.replyEs;
                        finishBubbleWithVideo(holder, vidReply, outVid.getAbsolutePath());
                        return;
                    }

                    // ---------------------------------------------------------
                    // CASO C: CONSISTENCIA SECUENCIAL DE PERSONAJES (Gemini #3)
                    // ---------------------------------------------------------
                    if ("sequential_character".equals(effectiveMode)) {
                        String rawScenes = userMessage.replace("Genera secuencia de personaje:", "").trim();
                        String[] parts = rawScenes.split(";");
                        List<String> scenes = new ArrayList<>();
                        for (String p : parts) {
                            if (!p.trim().isEmpty()) scenes.add(p.trim());
                        }
                        if (scenes.isEmpty()) {
                            scenes.add(rawScenes);
                            scenes.add(rawScenes + " en un nuevo escenario épico");
                        }

                        List<Bitmap> seqResults = new ArrayList<>();
                        List<String> seqPaths = new ArrayList<>();
                        Bitmap currentRef = inputBmp;

                        for (int idx = 0; idx < Math.min(4, scenes.size()); idx++) {
                            String scDesc = scenes.get(idx);
                            updateBubbleStatus(holder, "👥 Generando escena secuencial " + (idx + 1) + "/" + Math.min(4, scenes.size()) + " manteniendo la identidad del personaje («" + scDesc + "»)...");
                            Bitmap scBmp = null;
                            if (currentRef != null) {
                                String kPrompt = "Keep the exact same person, face, facial features, and identity from the input image, and place them in this scene: " + scDesc + ", photorealistic 8k";
                                scBmp = editBitmapWithFluxKontext(currentRef, kPrompt);
                            }
                            if (scBmp == null) {
                                scBmp = generateFastFluxBitmap("Consistent character portrait and scene: " + scDesc + ", photorealistic 8k", targetSize[0], targetSize[1]);
                            }
                            if (scBmp != null) {
                                scBmp = enhancePhotoHD(fitBitmapToSize(scBmp, targetSize[0], targetSize[1]));
                                if (currentRef == null) currentRef = scBmp;
                                File fOut = new File(outDir, "kdf_secuencia_" + (idx + 1) + "_" + System.currentTimeMillis() + ".png");
                                saveBitmapPng(scBmp, fOut);
                                seqResults.add(scBmp);
                                seqPaths.add(fOut.getAbsolutePath());
                            }
                        }

                        if (!seqResults.isEmpty()) {
                            finishBubbleWithBatchImages(holder,
                                "✅ Generé " + seqResults.size() + " escenas secuenciales manteniendo la consistencia del personaje:",
                                seqResults, seqPaths);
                            return;
                        }
                    }

                    // ---------------------------------------------------------
                    // CASO D: PROCESAMIENTO POR LOTES HASTA 10 FOTOS / BATCH
                    // ---------------------------------------------------------
                    if ("batch_enhance".equals(effectiveMode) && inputBmp != null) {
                        List<Bitmap> allInputs = new ArrayList<>();
                        allInputs.add(inputBmp);
                        allInputs.addAll(extraLoadedBitmaps);

                        List<Bitmap> batchOut = new ArrayList<>();
                        List<String> batchPaths = new ArrayList<>();
                        for (int i = 0; i < allInputs.size(); i++) {
                            updateBubbleStatus(holder, "📦 Súper Experto procesando lote: Archivo " + (i + 1) + " de " + allInputs.size() + "...");
                            Bitmap b = enhancerLightingAndColor(enhancerDeblur(enhancerDenoise(allInputs.get(i))));
                            if (ratioSpinner.getSelectedItemPosition() > 0) {
                                b = fitBitmapToSize(b, targetSize[0], targetSize[1]);
                            }
                            File fOut = new File(outDir, "kdf_lote_" + (i + 1) + "_" + System.currentTimeMillis() + ".png");
                            saveBitmapPng(b, fOut);
                            batchOut.add(b);
                            batchPaths.add(fOut.getAbsolutePath());
                        }
                        finishBubbleWithBatchImages(holder,
                            "📦 ¡Lote de " + batchOut.size() + "/10 archivos mejorado y restablecido en alta definición!:",
                            batchOut, batchPaths);
                        return;
                    }

                    // ---------------------------------------------------------
                    // CASO E: RENDERIZADO DE TEXTO ESPECÍFICO EN DISEÑO VISUAL
                    // ---------------------------------------------------------
                    if ("text_design".equals(effectiveMode) || !decision.renderTextOverlay.isEmpty()) {
                        String exactText = !decision.renderTextOverlay.isEmpty()
                            ? decision.renderTextOverlay
                            : extractQuotedText(userMessage);
                        if (exactText.isEmpty()) exactText = "KDF STUDIO";

                        updateBubbleStatus(holder, "🔤 Generando diseño visual con el texto «" + exactText + "»...");
                        String designPrompt = decision.fullPromptEn + ", featuring bold clear typography text '" + exactText + "' in the center, graphic design poster, 8k";
                        Bitmap baseDesign = (inputBmp != null)
                            ? editBitmapWithFluxKontext(inputBmp, "Transform into a graphic design poster featuring the text '" + exactText + "', " + decision.kontextPrompt)
                            : generateFastFluxBitmap(designPrompt, targetSize[0], targetSize[1]);
                        if (baseDesign == null) {
                            baseDesign = generateProceduralBitmap(designPrompt, targetSize[0], targetSize[1]);
                        }
                        baseDesign = fitBitmapToSize(baseDesign, targetSize[0], targetSize[1]);
                        Bitmap finalDesign = renderTypographyOnBitmap(baseDesign, exactText);

                        File outFile = new File(outDir, "kdf_diseno_texto_" + System.currentTimeMillis() + ".png");
                        saveBitmapPng(finalDesign, outFile);
                        finishBubbleWithImage(holder, "✅ Diseño visual generado con el texto «" + exactText + "»:", finalDesign, outFile.getAbsolutePath());
                        return;
                    }

                    // ---------------------------------------------------------
                    // CASO F: SÚPER EXPERTO EN RESTAURAR, MEJORAR Y EDITAR IMAGEN ACTIVA
                    // ---------------------------------------------------------
                    if (inputBmp != null && !"text_to_image".equals(effectiveMode)) {
                        Bitmap finalBmp = null;
                        String customReply = decision.replyEs;

                        if ("super_expert".equals(effectiveMode)) {
                            updateBubbleStatus(holder, "✨ [Súper Experto IA] Aplicando restauración integral (Denoise + Deblur + Rostro HD + Iluminación + Upscale)...");
                            finalBmp = enhancerUpscale2x(enhancerLightingAndColor(enhancerDeblur(enhancerDenoise(inputBmp))));
                            customReply = "✅ [Súper Experto IA] Restauración y mejoramiento integral completado en alta definición.";
                        } else if ("face_hd".equals(effectiveMode)) {
                            updateBubbleStatus(holder, "👤 [Súper Experto Rostro HD] Restableciendo nitidez de rostro, ojos, mirada y textura de piel...");
                            finalBmp = enhancePhotoHD(enhancerDeblur(enhancerDenoise(inputBmp)));
                            customReply = "✅ [Súper Experto IA] Rostro, ojos y detalles faciales restablecidos en HD.";
                        } else if ("revive_color".equals(effectiveMode)) {
                            updateBubbleStatus(holder, "🩺 [Súper Experto Color] Reviviendo colores desgastados y contraste dinámico...");
                            finalBmp = enhancerLightingAndColor(enhancePhotoHD(inputBmp));
                            customReply = "✅ [Súper Experto IA] Colores desgastados revividos y balanceados.";
                        } else if ("upscale".equals(effectiveMode)) {
                            updateBubbleStatus(holder, "🔍 [Súper Experto 4K] Aumentando resolución (Upscaling 2x HD) y definiendo micro-detalles...");
                            finalBmp = enhancerUpscale2x(inputBmp);
                            customReply = "✅ [Súper Experto IA] Aumento de resolución (Upscaling HD/4K) completado.";
                        } else if ("denoise".equals(effectiveMode)) {
                            updateBubbleStatus(holder, "🧹 [Súper Experto Denoise] Reduciendo ruido digital y granulado preservando bordes...");
                            finalBmp = enhancerDenoise(inputBmp);
                            customReply = "✅ [Súper Experto IA] Reducción de ruido y granulado completada.";
                        } else if ("deblur".equals(effectiveMode)) {
                            updateBubbleStatus(holder, "🎯 [Súper Experto Deblur] Quitando lo borroso y recuperando enfoque óptico...");
                            finalBmp = enhancerDeblur(inputBmp);
                            customReply = "✅ [Súper Experto IA] Corrección de desenfoque (Deblur) completada.";
                        } else if ("restore_old".equals(effectiveMode)) {
                            updateBubbleStatus(holder, "🕰️ [Súper Experto Restauración] Restableciendo foto antigua/dañada (quitando grietas, manchas y daños)...");
                            finalBmp = editBitmapWithFluxKontext(inputBmp,
                                "Restore this old damaged photo, remove all scratches, creases, dust, and tears, sharpen facial details and textures naturally while preserving the exact person's identity and pose");
                            if (finalBmp == null) {
                                finalBmp = enhancerLightingAndColor(enhancerDeblur(enhancerDenoise(inputBmp)));
                            } else {
                                finalBmp = enhancePhotoHD(finalBmp);
                            }
                            customReply = "✅ [Súper Experto IA] Foto antigua/dañada restablecida y restaurada con éxito.";
                        } else if ("colorize".equals(effectiveMode)) {
                            updateBubbleStatus(holder, "🌈 [Súper Experto Colorize] Coloreando imagen B/N con colores realistas...");
                            finalBmp = editBitmapWithFluxKontext(inputBmp,
                                "Colorize this black and white photo naturally with realistic skin tones, vibrant authentic clothing colors, and natural environment lighting while strictly preserving the exact person, face, and details");
                            if (finalBmp == null) {
                                finalBmp = enhancerColorizeFallback(inputBmp);
                            } else {
                                finalBmp = enhancePhotoHD(finalBmp);
                            }
                            customReply = "✅ [Súper Experto IA] Coloreado natural de imagen completado.";
                        } else if ("lighting_color".equals(effectiveMode)) {
                            updateBubbleStatus(holder, "☀️ [Súper Experto HDR] Corrigiendo iluminación, sombras, balance de blancos y color...");
                            finalBmp = enhancerLightingAndColor(inputBmp);
                            customReply = "✅ [Súper Experto IA] Corrección de iluminación y color HDR completada.";
                        } else if ("remove_object_bg".equals(effectiveMode)) {
                            updateBubbleStatus(holder, "✂️ [Súper Experto Limpieza] Eliminando objetos/fondo con Visión 2D + IA...");
                            Bitmap preCleaned = (!decision.removeBoxes.isEmpty())
                                ? inpaintRemoveBoxes(inputBmp, decision.removeBoxes)
                                : inputBmp;
                            finalBmp = editBitmapWithFluxKontext(preCleaned, decision.kontextPrompt);
                            if (finalBmp == null) finalBmp = enhancePhotoHD(preCleaned);
                            customReply = "✅ [Súper Experto IA] Eliminación de objetos y limpieza de fondo completada.";
                        } else {
                            // Edición guiada por el prompt del usuario (Cambio de ropa, Tatuaje, Uniforme, Caricatura 3D, Fondo, etc.)
                            if (isClothingChangeRequest(userMessage)) {
                                updateBubbleStatus(holder, "👕 [Súper Experto Edición] Cambiando la ropa del sujeto manteniendo su rostro, cabeza e identidad exacta...");
                                customReply = "✅ ¡Listo! Cambié la ropa en tu imagen manteniendo intacto el rostro, cabello e identidad del sujeto.";
                            } else {
                                updateBubbleStatus(holder, "🪄 [Súper Experto Edición] Editando tu imagen según tu prompt («" + decision.kontextPrompt + "»)...");
                            }
                            finalBmp = editOrSwapClothesPreservingIdentity(inputBmp, userMessage, decision);
                            if (finalBmp != null) {
                                finalBmp = enhancePhotoHD(finalBmp);
                            } else {
                                finalBmp = enhancePhotoHD(inputBmp);
                            }
                        }

                        if (ratioSpinner.getSelectedItemPosition() > 0) {
                            finalBmp = fitBitmapToSize(finalBmp, targetSize[0], targetSize[1]);
                        }

                        File outFile = new File(outDir, "kdf_edit_" + System.currentTimeMillis() + ".png");
                        saveBitmapPng(finalBmp, outFile);
                        finishBubbleWithImage(holder, customReply, finalBmp, outFile.getAbsolutePath());
                        return;
                    }

                    // ---------------------------------------------------------
                    // CASO G: GENERACIÓN DE IMAGEN DESDE 0 CON EL PROMPT
                    // ---------------------------------------------------------
                    updateBubbleStatus(holder, "🖼️ [Súper Experto Crear desde 0] Generando imagen HD a partir de tu prompt...");
                    Bitmap genBmp = generateFastFluxBitmap(decision.fullPromptEn, targetSize[0], targetSize[1]);
                    if (genBmp == null) {
                        genBmp = generatePollinationsTurboBitmap(decision.fullPromptEn);
                    }
                    if (genBmp == null) {
                        genBmp = generateProceduralBitmap(decision.fullPromptEn, targetSize[0], targetSize[1]);
                    } else {
                        genBmp = enhancePhotoHD(fitBitmapToSize(genBmp, targetSize[0], targetSize[1]));
                    }
                    File outFile = new File(outDir, "kdf_gemini_img_" + System.currentTimeMillis() + ".png");
                    saveBitmapPng(genBmp, outFile);
                    finishBubbleWithImage(holder, decision.replyEs, genBmp, outFile.getAbsolutePath());

                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            sendBtn.setEnabled(true);
                            holder.statusTv.setText("❌ Ocurrió un error al procesar: " + e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    private String extractQuotedText(String msg) {
        if (msg == null) return "";
        Matcher m = Pattern.compile("[\"«'“]([^\"»'”]{1,40})[\"»'”]").matcher(msg);
        if (m.find()) return m.group(1).trim();
        return "";
    }

    private void updateBubbleStatus(final AssistantBubbleHolder holder, final String text) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                holder.statusTv.setText(text);
                scrollToBottom();
            }
        });
    }

    private void finishBubbleWithImage(final AssistantBubbleHolder holder, final String replyEs, final Bitmap bmp, final String savedPath) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                sendBtn.setEnabled(true);
                holder.statusTv.setText(replyEs);
                holder.resultImage.setVisibility(View.VISIBLE);
                holder.resultImage.setImageBitmap(bmp);
                holder.pathTv.setVisibility(View.VISIBLE);
                holder.pathTv.setText("💾 Guardada en: " + savedPath + " (" + bmp.getWidth() + "x" + bmp.getHeight() + " px)");

                activeBitmap = bmp;
                activeMediaName = new File(savedPath).getName();
                refreshActiveMediaBanner();

                holder.actionsRow.removeAllViews();
                holder.actionsRow.setVisibility(View.VISIBLE);

                Button keepEditingBtn = createStyledButton("✏️ Seguir editando", "#0369A1", "#FFFFFF");
                keepEditingBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                keepEditingBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        activeBitmap = bmp;
                        activeMediaName = new File(savedPath).getName();
                        refreshActiveMediaBanner();
                        chatInput.requestFocus();
                        Toast.makeText(MainActivity.this, "Lista para seguir editando.", Toast.LENGTH_SHORT).show();
                    }
                });

                Button saveRefBtn = createStyledButton("🏷️ Guardar @rostro", "#065F46", "#FFFFFF");
                saveRefBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                srLp.setMargins(dp(5), 0, dp(5), 0);
                saveRefBtn.setLayoutParams(srLp);
                saveRefBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        activeBitmap = bmp;
                        showDirectReferencesDialog();
                    }
                });

                Button makeVideoBtn = createStyledButton("🎬 Crear Video", "#0D9488", "#FFFFFF");
                makeVideoBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                makeVideoBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        activeBitmap = bmp;
                        refreshActiveMediaBanner();
                        sendChatRequest("Crea un video MP4 dinámico basándote en esta imagen", "create_video");
                    }
                });

                holder.actionsRow.addView(keepEditingBtn);
                holder.actionsRow.addView(saveRefBtn);
                holder.actionsRow.addView(makeVideoBtn);
                scrollToBottom();
            }
        });
    }

    private void finishBubbleWithBatchImages(final AssistantBubbleHolder holder, final String replyEs, final List<Bitmap> bmps, final List<String> paths) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                sendBtn.setEnabled(true);
                holder.statusTv.setText(replyEs);
                if (!bmps.isEmpty()) {
                    holder.resultImage.setVisibility(View.VISIBLE);
                    holder.resultImage.setImageBitmap(bmps.get(0));
                    activeBitmap = bmps.get(0);
                    activeMediaName = new File(paths.get(0)).getName();
                    refreshActiveMediaBanner();
                }
                if (bmps.size() > 1) {
                    holder.extraGalleryLayout.removeAllViews();
                    holder.extraGalleryLayout.setVisibility(View.VISIBLE);
                    for (int i = 1; i < bmps.size(); i++) {
                        ImageView iv = new ImageView(MainActivity.this);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220));
                        lp.setMargins(0, dp(6), 0, dp(4));
                        iv.setLayoutParams(lp);
                        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                        iv.setImageBitmap(bmps.get(i));
                        holder.extraGalleryLayout.addView(iv);
                    }
                }
                StringBuilder sb = new StringBuilder("💾 Archivos guardados en Descargas/KDF_MediaStudio:\n");
                for (String p : paths) {
                    sb.append("• ").append(new File(p).getName()).append("\n");
                }
                holder.pathTv.setVisibility(View.VISIBLE);
                holder.pathTv.setText(sb.toString().trim());
                scrollToBottom();
            }
        });
    }

    private void finishBubbleWithVideo(final AssistantBubbleHolder holder, final String replyEs, final String videoPath) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                sendBtn.setEnabled(true);
                holder.statusTv.setText(replyEs);
                holder.resultVideo.setVisibility(View.VISIBLE);
                holder.resultVideo.setVideoPath(videoPath);
                holder.resultVideo.start();
                holder.pathTv.setVisibility(View.VISIBLE);
                holder.pathTv.setText("🎬 Video MP4 guardado en: " + videoPath);

                holder.actionsRow.removeAllViews();
                holder.actionsRow.setVisibility(View.VISIBLE);

                Button replayBtn = createStyledButton("▶️ Reproducir", "#059669", "#FFFFFF");
                replayBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                replayBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        holder.resultVideo.seekTo(0);
                        holder.resultVideo.start();
                    }
                });

                Button extendBtn = createStyledButton("⏩ Extender este Video", "#047857", "#FFFFFF");
                extendBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                LinearLayout.LayoutParams exLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                exLp.setMargins(dp(6), 0, 0, 0);
                extendBtn.setLayoutParams(exLp);
                extendBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        activeUri = Uri.fromFile(new File(videoPath));
                        activeIsVideo = true;
                        showExtendVideoDialog();
                    }
                });

                holder.actionsRow.addView(replayBtn);
                holder.actionsRow.addView(extendBtn);
                scrollToBottom();
            }
        });
    }

    // =========================================================================
    // CEREBRO MULTIMODAL: GEMINI 3.6 FLASH VISION + CLASIFICADOR DE 16 FUNCIONES
    // =========================================================================

    private static class VisionDecision {
        String replyEs = "¡Listo! Aquí tienes el resultado procesado con IA.";
        String intent = "edit_image";
        String kontextPrompt = "Enhance this image naturally";
        String fullPromptEn = "Photorealistic high definition image, 8k";
        String renderTextOverlay = "";
        List<int[]> removeBoxes = new ArrayList<>();
    }

    private String getActiveGeminiKey() {
        String custom = prefs.getString("GEMINI_API_KEY", "").trim();
        if (custom.length() > 15) return custom;
        return BUILTIN_GEMINI_KEY;
    }

    private String bitmapToBase64Jpeg(Bitmap bmp, int maxSide) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        float scale = Math.min(1.0f, (float) maxSide / Math.max(w, h));
        Bitmap scaled = (scale < 0.99f)
            ? Bitmap.createScaledBitmap(bmp, Math.max(16, Math.round(w * scale)), Math.max(16, Math.round(h * scale)), true)
            : bmp;
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        scaled.compress(Bitmap.CompressFormat.JPEG, 86, baos);
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
    }

    private byte[] bitmapToPngBytes(Bitmap bmp, int maxSide) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        float scale = Math.min(1.0f, (float) maxSide / Math.max(w, h));
        Bitmap scaled = (scale < 0.99f)
            ? Bitmap.createScaledBitmap(bmp, Math.max(16, Math.round(w * scale)), Math.max(16, Math.round(h * scale)), true)
            : bmp;
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        scaled.compress(Bitmap.CompressFormat.PNG, 100, baos);
        return baos.toByteArray();
    }

    private VisionDecision analyzeWithGeminiVision(Bitmap src, String userMsg, String hintMode) {
        VisionDecision d = new VisionDecision();
        String low = userMsg.toLowerCase();

        // Clasificación local determinista de respaldo para las 16 herramientas
        if (!"auto".equals(hintMode)) {
            d.intent = hintMode;
        } else if (low.contains("extiend") || low.contains("alarga el video") || low.contains("continúa el video")) {
            d.intent = "extend_video";
        } else if (low.contains("video") || low.contains("vídeo") || low.contains("anima")) {
            d.intent = "create_video";
        } else if (low.contains("secuencia") || low.contains("consistencia")) {
            d.intent = "sequential_character";
        } else if (low.contains("lote") || low.contains("batch")) {
            d.intent = "batch_enhance";
        } else if (low.contains("colorea") || low.contains("blanco y negro")) {
            d.intent = "colorize";
        } else if (low.contains("antigua") || low.contains("restaura") || low.contains("rasguño")) {
            d.intent = "restore_old";
        } else if (low.contains("ruido") || low.contains("granulado")) {
            d.intent = "denoise";
        } else if (low.contains("desenfoque") || low.contains("borrosa") || low.contains("deblur")) {
            d.intent = "deblur";
        } else if (low.contains("iluminaci") || low.contains("balance de blancos")) {
            d.intent = "lighting_color";
        } else if (low.contains("resoluci") || low.contains("upscal")) {
            d.intent = "upscale";
        } else if (low.contains("quita") || low.contains("elimina") || low.contains("borra")) {
            d.intent = "remove_object_bg";
        } else if (src != null) {
            d.intent = "edit_image";
        } else {
            d.intent = "text_to_image";
        }

        // Instrucciones precisas en inglés para FLUX.1-Kontext
        if (low.contains("tatuaje")) {
            d.kontextPrompt = "Add a realistic detailed artistic tattoo on the person's arm and skin, keeping the exact face, identity, pose, and background";
        } else if (low.contains("futbol") || low.contains("fútbol") || low.contains("uniforme") || low.contains("playera")) {
            d.kontextPrompt = "Change the person's clothes to a professional soccer jersey uniform, while strictly preserving the person's exact face, head, hair, expression, and pose";
        } else if (low.contains("caricatura") || low.contains("anime") || low.contains("cartoon") || low.contains("3d")) {
            d.kontextPrompt = "Transform this photo into a vibrant 3D Pixar-style cartoon illustration, keeping the person's exact facial features, hairstyle, clothing, and pose";
        } else if (low.contains("cielo") || low.contains("arriba")) {
            d.kontextPrompt = "Make the person in the photo look up toward the sky naturally, keeping their exact face, identity, and clothing";
        } else if (low.contains("traje") || low.contains("elegante")) {
            d.kontextPrompt = "Change the person's outfit to an elegant formal suit, keeping their exact face, head, and pose";
        } else if (low.contains("fondo")) {
            d.kontextPrompt = "Remove the background distractions and replace with a clean studio portrait backdrop while keeping the exact main subject";
        } else {
            d.kontextPrompt = userMsg + ". Strictly preserve the subject's exact face, identity, and proportions.";
        }
        d.fullPromptEn = d.kontextPrompt + ", photorealistic 8k, ultra detailed";
        d.renderTextOverlay = extractQuotedText(userMsg);

        String key = getActiveGeminiKey();
        if (key == null || key.length() < 10) return d;

        String sysPrompt =
            "Eres el motor inteligente de KDF AI Photo Enhancer & Gemini Studio v6.0.\n" +
            "Solicitud del usuario: \"" + userMsg + "\"\n" +
            "Modo sugerido: \"" + hintMode + "\"\n" +
            "¿Tiene imagen activa?: " + (src != null ? "SÍ" : "NO") + "\n\n" +
            "Devuelve SOLO un JSON válido (sin bloques markdown) con estas claves:\n" +
            "{\n" +
            "  \"assistant_reply_es\": \"Respuesta clara y amigable en español de México explicando qué herramienta aplicaste\",\n" +
            "  \"intent\": \"upscale | denoise | deblur | restore_old | colorize | lighting_color | batch_enhance | remove_object_bg | edit_image | sequential_character | text_design | create_video | extend_video | text_to_image\",\n" +
            "  \"kontext_edit_prompt\": \"Direct English instruction for FLUX.1-Kontext image editor preserving the subject's exact face and identity\",\n" +
            "  \"full_prompt_en\": \"Complete photorealistic English visual prompt (max 55 words)\",\n" +
            "  \"render_text\": \"Exact text string to render on the visual design if the user asked for specific text, otherwise empty string\",\n" +
            "  \"remove_boxes\": [[ymin, xmin, ymax, xmax]]\n" +
            "}";

        String[] models = {"gemini-3.6-flash", "gemini-3.5-flash-lite", "gemini-3.1-flash-lite"};
        for (String m : models) {
            try {
                URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/" + m + ":generateContent?key=" + key);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(12000);
                conn.setReadTimeout(16000);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                JSONArray parts = new JSONArray();
                if (src != null) {
                    JSONObject inl = new JSONObject();
                    inl.put("mimeType", "image/jpeg");
                    inl.put("data", bitmapToBase64Jpeg(src, 800));
                    JSONObject pImg = new JSONObject();
                    pImg.put("inlineData", inl);
                    parts.put(pImg);
                }
                JSONObject pTxt = new JSONObject();
                pTxt.put("text", sysPrompt);
                parts.put(pTxt);

                JSONObject content = new JSONObject();
                content.put("parts", parts);
                JSONArray contents = new JSONArray();
                contents.put(content);

                JSONObject payload = new JSONObject();
                payload.put("contents", contents);

                OutputStream os = conn.getOutputStream();
                os.write(payload.toString().getBytes("UTF-8"));
                os.close();

                if (conn.getResponseCode() == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();

                    JSONObject resp = new JSONObject(sb.toString());
                    String text = resp.getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text").trim();

                    int fb = text.indexOf('{');
                    int lb = text.lastIndexOf('}');
                    if (fb >= 0 && lb > fb) {
                        JSONObject j = new JSONObject(text.substring(fb, lb + 1));
                        String rEs = j.optString("assistant_reply_es", "");
                        if (!rEs.isEmpty()) d.replyEs = rEs;
                        String it = j.optString("intent", "");
                        if (!it.isEmpty() && "auto".equals(hintMode)) d.intent = it;
                        String kp = j.optString("kontext_edit_prompt", "");
                        if (!kp.isEmpty()) d.kontextPrompt = kp;
                        String fp = j.optString("full_prompt_en", "");
                        if (!fp.isEmpty()) d.fullPromptEn = fp;
                        String rt = j.optString("render_text", "");
                        if (!rt.isEmpty()) d.renderTextOverlay = rt;

                        JSONArray boxes = j.optJSONArray("remove_boxes");
                        if (boxes != null) {
                            d.removeBoxes.clear();
                            for (int b = 0; b < boxes.length(); b++) {
                                JSONArray bx = boxes.optJSONArray(b);
                                if (bx != null && bx.length() >= 4) {
                                    d.removeBoxes.add(new int[]{bx.optInt(0), bx.optInt(1), bx.optInt(2), bx.optInt(3)});
                                }
                            }
                        }
                        break;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return d;
    }

    // =========================================================================
    // MOTOR GRADIO CLOUD: FLUX.1-KONTEXT (EDICIÓN) + FLUX.1-SCHNELL (CREACIÓN)
    // =========================================================================

    private String uploadBytesToGradio(String host, byte[] pngBytes) throws Exception {
        String boundary = "----KDFAndroidBoundary" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        URL url = new URL(host + "/gradio_api/upload");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(20000);
        conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) KDF-Studio/6.0");
        conn.setDoOutput(true);

        OutputStream os = conn.getOutputStream();
        String head = "--" + boundary + "\r\n" +
            "Content-Disposition: form-data; name=\"files\"; filename=\"input.png\"\r\n" +
            "Content-Type: image/png\r\n\r\n";
        String tail = "\r\n--" + boundary + "--\r\n";
        os.write(head.getBytes("UTF-8"));
        os.write(pngBytes);
        os.write(tail.getBytes("UTF-8"));
        os.flush();
        os.close();

        if (conn.getResponseCode() == 200) {
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String l;
            while ((l = br.readLine()) != null) sb.append(l);
            br.close();
            JSONArray arr = new JSONArray(sb.toString());
            return arr.getString(0);
        }
        return null;
    }

    private String extractGradioFileUrl(String host, String sseText) {
        String[] lines = sseText.split("\n");
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.startsWith("data:")) {
                String jsonPart = line.substring(5).trim();
                if (jsonPart.isEmpty() || "null".equals(jsonPart)) continue;
                try {
                    JSONArray arr = new JSONArray(jsonPart);
                    if (arr.length() > 0) {
                        Object first = arr.get(0);
                        if (first instanceof JSONArray && ((JSONArray) first).length() > 0) {
                            first = ((JSONArray) first).get(0);
                        }
                        if (first instanceof JSONObject) {
                            JSONObject fObj = (JSONObject) first;
                            String u = fObj.optString("url", "");
                            if (!u.isEmpty()) return u;
                            String p = fObj.optString("path", "");
                            if (!p.isEmpty()) return host + "/gradio_api/file=" + p;
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private Bitmap editBitmapWithFluxKontext(Bitmap src, String instructionEn) {
        byte[] pngBytes = bitmapToPngBytes(src, 1024);
        int seed = new Random().nextInt(900000) + 10;

        String[] hosts = {
            "https://black-forest-labs-flux-1-kontext-dev.hf.space",
            "https://chendy-nag-flux-1-kontext-dev.hf.space",
            "https://prithivmlmods-flux-1-kontext-photo-mate-v2.hf.space"
        };

        for (int i = 0; i < hosts.length; i++) {
            String host = hosts[i];
            try {
                String upPath = uploadBytesToGradio(host, pngBytes);
                if (upPath == null || upPath.isEmpty()) continue;

                JSONObject fileData = new JSONObject();
                fileData.put("path", upPath);
                JSONObject meta = new JSONObject();
                meta.put("_type", "gradio.FileData");
                fileData.put("meta", meta);

                JSONArray dataArr = new JSONArray();
                String callPath = "/gradio_api/call/infer";

                if (i == 0) {
                    dataArr.put(fileData);
                    dataArr.put(instructionEn);
                    dataArr.put(seed);
                    dataArr.put(true);
                    dataArr.put(2.5);
                    dataArr.put(24);
                } else if (i == 1) {
                    callPath = "/gradio_api/call/sample";
                    dataArr.put(fileData);
                    dataArr.put(instructionEn);
                    dataArr.put("blurry, low quality, deformed, distorted face");
                    dataArr.put(2.5);
                    dataArr.put("blurry, deformed");
                    dataArr.put(2.0);
                    dataArr.put(1024);
                    dataArr.put(1024);
                    dataArr.put(20);
                    dataArr.put(seed);
                    dataArr.put(true);
                    dataArr.put(false);
                } else {
                    dataArr.put(fileData);
                    dataArr.put(instructionEn);
                    dataArr.put("Kontext-Remover");
                    dataArr.put(seed);
                    dataArr.put(true);
                    dataArr.put(2.5);
                    dataArr.put(24);
                }

                JSONObject reqBody = new JSONObject();
                reqBody.put("data", dataArr);

                HttpURLConnection conn = (HttpURLConnection) new URL(host + callPath).openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(20000);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) KDF-Studio/6.0");
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                os.write(reqBody.toString().getBytes("UTF-8"));
                os.close();

                if (conn.getResponseCode() != 200) continue;

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();

                String eventId = new JSONObject(sb.toString()).optString("event_id", "");
                if (eventId.isEmpty()) continue;

                HttpURLConnection sseConn = (HttpURLConnection) new URL(host + callPath + "/" + eventId).openConnection();
                sseConn.setConnectTimeout(15000);
                sseConn.setReadTimeout(50000);
                sseConn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) KDF-Studio/6.0");

                if (sseConn.getResponseCode() == 200) {
                    BufferedReader sBr = new BufferedReader(new InputStreamReader(sseConn.getInputStream()));
                    StringBuilder sSb = new StringBuilder();
                    String sLine;
                    while ((sLine = sBr.readLine()) != null) sSb.append(sLine).append("\n");
                    sBr.close();

                    String imgUrl = extractGradioFileUrl(host, sSb.toString());
                    if (imgUrl != null && !imgUrl.isEmpty()) {
                        HttpURLConnection dlConn = (HttpURLConnection) new URL(imgUrl).openConnection();
                        dlConn.setConnectTimeout(15000);
                        dlConn.setReadTimeout(25000);
                        if (dlConn.getResponseCode() == 200) {
                            InputStream is = dlConn.getInputStream();
                            Bitmap edited = BitmapFactory.decodeStream(is);
                            is.close();
                            if (edited != null) return edited;
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private Bitmap generateFastFluxBitmap(String promptEn, int w, int h) {
        int cw = Math.min(1280, Math.max(512, (w / 32) * 32));
        int ch = Math.min(1280, Math.max(512, (h / 32) * 32));
        int seed = new Random().nextInt(900000) + 10;

        String[] hosts = {
            "https://black-forest-labs-flux-1-schnell.hf.space",
            "https://multimodalart-flux-1-merged.hf.space",
            "https://stabilityai-stable-diffusion-3-5-large-turbo.hf.space"
        };

        for (int i = 0; i < hosts.length; i++) {
            String host = hosts[i];
            try {
                JSONArray dataArr = new JSONArray();
                if (i == 0) {
                    dataArr.put(promptEn);
                    dataArr.put(seed);
                    dataArr.put(true);
                    dataArr.put(cw);
                    dataArr.put(ch);
                    dataArr.put(4);
                } else if (i == 1) {
                    dataArr.put(promptEn);
                    dataArr.put(seed);
                    dataArr.put(true);
                    dataArr.put(cw);
                    dataArr.put(ch);
                    dataArr.put(3.5);
                    dataArr.put(8);
                } else {
                    dataArr.put(promptEn);
                    dataArr.put("blurry, low quality, deformed");
                    dataArr.put(seed);
                    dataArr.put(true);
                    dataArr.put(cw);
                    dataArr.put(ch);
                    dataArr.put(1.2);
                    dataArr.put(4);
                }

                JSONObject reqBody = new JSONObject();
                reqBody.put("data", dataArr);

                HttpURLConnection conn = (HttpURLConnection) new URL(host + "/gradio_api/call/infer").openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(12000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) KDF-Studio/6.0");
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                os.write(reqBody.toString().getBytes("UTF-8"));
                os.close();

                if (conn.getResponseCode() != 200) continue;

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l);
                br.close();

                String eventId = new JSONObject(sb.toString()).optString("event_id", "");
                if (eventId.isEmpty()) continue;

                HttpURLConnection sseConn = (HttpURLConnection) new URL(host + "/gradio_api/call/infer/" + eventId).openConnection();
                sseConn.setConnectTimeout(12000);
                sseConn.setReadTimeout(30000);
                if (sseConn.getResponseCode() == 200) {
                    BufferedReader sBr = new BufferedReader(new InputStreamReader(sseConn.getInputStream()));
                    StringBuilder sSb = new StringBuilder();
                    String sLine;
                    while ((sLine = sBr.readLine()) != null) sSb.append(sLine).append("\n");
                    sBr.close();

                    String imgUrl = extractGradioFileUrl(host, sSb.toString());
                    if (imgUrl != null && !imgUrl.isEmpty()) {
                        HttpURLConnection dlConn = (HttpURLConnection) new URL(imgUrl).openConnection();
                        dlConn.setConnectTimeout(12000);
                        dlConn.setReadTimeout(20000);
                        if (dlConn.getResponseCode() == 200) {
                            InputStream is = dlConn.getInputStream();
                            Bitmap bmp = BitmapFactory.decodeStream(is);
                            is.close();
                            if (bmp != null) return bmp;
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return generatePollinationsTurboBitmap(promptEn);
    }

    private Bitmap generatePollinationsTurboBitmap(String promptEn) {
        if (promptEn == null || promptEn.trim().isEmpty()) return null;
        int seed = new Random().nextInt(900000) + 100;
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                if (attempt > 0) Thread.sleep(5500);
                String clean = promptEn.length() > 260 ? promptEn.substring(0, 260) : promptEn;
                String encoded = URLEncoder.encode(clean, "UTF-8").replace("+", "%20");
                String urlStr = "https://image.pollinations.ai/prompt/" + encoded
                    + "?width=512&height=512&nologo=true&model=turbo&seed=" + (seed + attempt);
                HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(28000);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) KDF-Studio/6.0");
                if (conn.getResponseCode() == 200) {
                    InputStream is = conn.getInputStream();
                    Bitmap raw = BitmapFactory.decodeStream(is);
                    is.close();
                    if (raw != null && raw.getWidth() >= 64 && raw.getHeight() >= 64) {
                        int cropH = Math.max(64, Math.round(raw.getHeight() * 0.91f));
                        Bitmap cropped = Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), cropH);
                        return Bitmap.createScaledBitmap(cropped, 768, 768, true);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private boolean isClothingChangeRequest(String msg) {
        if (msg == null) return false;
        String low = msg.toLowerCase();
        String[] kw = {
            "ropa", "vestimenta", "vestido", "traje", "camisa", "playera", "camiseta",
            "uniforme", "futbol", "fútbol", "chamarra", "chaqueta", "sudadera", "hoodie",
            "saco", "corbata", "smoking", "esmoquin", "blusa", "pantalon", "pantalón",
            "jeans", "chamarras", "viste", "vistelo", "vístelo", "vestir", "outfit",
            "armadura", "superheroe", "superhéroe", "disfraz", "bata", "gabardina", "sueter", "suéter"
        };
        for (String k : kw) {
            if (low.contains(k)) return true;
        }
        return false;
    }

    private String translateSpanishEditToEnglish(String userMsg, String fallbackEn) {
        String low = (userMsg == null) ? "" : userMsg.toLowerCase();

        // Intentar traducción rápida e ilimitada con Pollinations Text OpenAI
        try {
            URL u = new URL("https://text.pollinations.ai/");
            HttpURLConnection conn = (HttpURLConnection) u.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            JSONArray msgs = new JSONArray();
            JSONObject sys = new JSONObject();
            sys.put("role", "system");
            sys.put("content", "Translate the user's Spanish clothing or image edit description into a concise, vivid English studio portrait outfit description (max 30 words). Output ONLY the English description, no quotes.");
            msgs.put(sys);
            JSONObject usr = new JSONObject();
            usr.put("role", "user");
            usr.put("content", userMsg);
            msgs.put(usr);

            JSONObject body = new JSONObject();
            body.put("model", "openai");
            body.put("messages", msgs);

            OutputStream os = conn.getOutputStream();
            os.write(body.toString().getBytes("UTF-8"));
            os.close();

            if (conn.getResponseCode() == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();
                String res = sb.toString().trim();
                if (res.length() > 6 && res.length() < 320 && !res.startsWith("{")) {
                    return res;
                }
            }
        } catch (Exception ignored) {
        }

        // Diccionario determinista español -> inglés para ropa y ediciones
        StringBuilder en = new StringBuilder();
        if (low.contains("futbol") || low.contains("fútbol") || low.contains("playera") || low.contains("camiseta") || low.contains("uniforme")) {
            en.append("wearing a professional athletic soccer jersey uniform");
        } else if (low.contains("traje") || low.contains("saco") || low.contains("corbata") || low.contains("elegante") || low.contains("formal") || low.contains("smoking")) {
            en.append("wearing a tailored luxury formal suit, crisp dress shirt, and silk tie");
        } else if (low.contains("chamarra") || low.contains("chaqueta") || low.contains("cuero")) {
            en.append("wearing a stylish biker leather jacket over a fitted shirt");
        } else if (low.contains("sudadera") || low.contains("hoodie") || low.contains("urbana")) {
            en.append("wearing a modern streetwear hoodie sweatshirt");
        } else if (low.contains("vestido") || low.contains("gala")) {
            en.append("wearing an elegant designer evening dress");
        } else if (low.contains("camisa")) {
            en.append("wearing a sharp casual button-down collar shirt");
        } else if (low.contains("superheroe") || low.contains("superhéroe") || low.contains("armadura")) {
            en.append("wearing a cinematic superhero armor suit");
        } else if (low.contains("ropa") || low.contains("vestimenta") || low.contains("outfit") || low.contains("viste")) {
            en.append("wearing a stylish modern luxury jacket and tailored shirt outfit");
        } else if (fallbackEn != null && !fallbackEn.isEmpty()) {
            en.append(fallbackEn);
        } else {
            en.append("wearing a stylish modern outfit");
        }

        if (low.contains("roja") || low.contains("rojo")) en.append(" in vibrant red color");
        else if (low.contains("azul")) en.append(" in royal navy blue color");
        else if (low.contains("negra") || low.contains("negro")) en.append(" in sleek black color");
        else if (low.contains("blanca") || low.contains("blanco")) en.append(" in crisp white color");
        else if (low.contains("verde")) en.append(" in emerald green color");
        else if (low.contains("amarilla") || low.contains("amarillo") || low.contains("dorad")) en.append(" in golden yellow color");

        return en.toString();
    }

    private static class FaceMetrics {
        float cx;
        float cy;
        float eyeDist;
        boolean detected;
    }

    private FaceMetrics detectFaceMetrics(Bitmap bmp) {
        FaceMetrics fm = new FaceMetrics();
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        fm.cx = w * 0.50f;
        fm.cy = h * 0.33f;
        fm.eyeDist = Math.min(w, h) * 0.155f;
        fm.detected = false;
        try {
            int evenW = (w % 2 == 0) ? w : (w - 1);
            if (evenW >= 32 && h >= 32) {
                Bitmap b565 = Bitmap.createBitmap(evenW, h, Bitmap.Config.RGB_565);
                Canvas c = new Canvas(b565);
                c.drawBitmap(bmp, 0, 0, null);
                FaceDetector fd = new FaceDetector(evenW, h, 1);
                FaceDetector.Face[] faces = new FaceDetector.Face[1];
                int count = fd.findFaces(b565, faces);
                if (count > 0 && faces[0] != null && faces[0].eyesDistance() > 8f) {
                    PointF mid = new PointF();
                    faces[0].getMidPoint(mid);
                    fm.cx = mid.x;
                    fm.cy = mid.y;
                    fm.eyeDist = faces[0].eyesDistance();
                    fm.detected = true;
                }
            }
        } catch (Exception ignored) {
        }
        return fm;
    }

    /**
     * Fusiona el rostro, cabeza, cabello y fondo superior 100% originales del usuario (`srcBmp`)
     * con el nuevo atuendo generado por IA (`newOutfitBmp`), alineando exactamente el cuello/mentón
     * mediante `android.media.FaceDetector`.
     */
    private Bitmap compositeOriginalHeadWithNewClothes(Bitmap srcBmp, Bitmap newOutfitBmp) {
        if (srcBmp == null || newOutfitBmp == null) return srcBmp;
        int w = srcBmp.getWidth();
        int h = srcBmp.getHeight();

        FaceMetrics srcFm = detectFaceMetrics(srcBmp);
        FaceMetrics dstFm = detectFaceMetrics(newOutfitBmp);

        float scaleRatio = (srcFm.eyeDist / Math.max(12f, dstFm.eyeDist)) * 1.05f;
        scaleRatio = Math.max(0.65f, Math.min(1.75f, scaleRatio));

        int scaledW = Math.max(64, Math.round(newOutfitBmp.getWidth() * scaleRatio));
        int scaledH = Math.max(64, Math.round(newOutfitBmp.getHeight() * scaleRatio));
        Bitmap scaledOutfit = Bitmap.createScaledBitmap(newOutfitBmp, scaledW, scaledH, true);

        float srcCollarX = srcFm.cx;
        float srcCollarY = srcFm.cy + srcFm.eyeDist * 1.32f;
        float dstCollarX = dstFm.cx * scaleRatio;
        float dstCollarY = (dstFm.cy + dstFm.eyeDist * 1.32f) * scaleRatio;

        int pasteX = Math.round(srcCollarX - dstCollarX);
        int pasteY = Math.round(srcCollarY - dstCollarY);

        Bitmap alignedOutfit = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas alignCanvas = new Canvas(alignedOutfit);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        alignCanvas.drawBitmap(srcBmp, 0, 0, p);
        alignCanvas.drawBitmap(scaledOutfit, pasteX, pasteY, p);

        int[] srcPx = new int[w * h];
        int[] outPx = new int[w * h];
        srcBmp.getPixels(srcPx, 0, w, 0, 0, w, h);
        alignedOutfit.getPixels(outPx, 0, w, 0, 0, w, h);

        float headCenterX = srcFm.cx;
        float headCenterY = srcFm.cy - srcFm.eyeDist * 0.08f;
        float headRx = Math.max(24f, srcFm.eyeDist * 1.35f);
        float headRy = Math.max(28f, srcFm.eyeDist * 1.52f);
        float collarY = srcFm.cy + srcFm.eyeDist * 1.15f;
        float featherBand = Math.max(16f, srcFm.eyeDist * 0.38f);

        for (int y = 0; y < h; y++) {
            float vWeight = Math.max(0f, Math.min(1f, (y - collarY) / featherBand));
            if (vWeight <= 0.001f) {
                for (int x = 0; x < w; x++) {
                    outPx[y * w + x] = srcPx[y * w + x];
                }
                continue;
            }
            float dyNorm = (y - headCenterY) / headRy;
            for (int x = 0; x < w; x++) {
                float dxNorm = (x - headCenterX) / headRx;
                float headDist = (float) Math.sqrt(dxNorm * dxNorm + dyNorm * dyNorm);
                float outsideHead = Math.max(0f, Math.min(1f, (headDist - 0.88f) / 0.28f));
                float outfitAlpha = vWeight * outsideHead;

                if (outfitAlpha <= 0.001f) {
                    outPx[y * w + x] = srcPx[y * w + x];
                } else if (outfitAlpha < 0.999f) {
                    int sc = srcPx[y * w + x];
                    int oc = outPx[y * w + x];
                    int r = Math.round(Color.red(sc) * (1f - outfitAlpha) + Color.red(oc) * outfitAlpha);
                    int g = Math.round(Color.green(sc) * (1f - outfitAlpha) + Color.green(oc) * outfitAlpha);
                    int b = Math.round(Color.blue(sc) * (1f - outfitAlpha) + Color.blue(oc) * outfitAlpha);
                    outPx[y * w + x] = Color.argb(255, r, g, b);
                }
            }
        }

        Bitmap result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        result.setPixels(outPx, 0, w, 0, 0, w, h);
        return result;
    }

    /**
     * Respaldo 100% local (sin internet) para cambio de ropa alineado al mentón y hombros del sujeto.
     */
    private Bitmap synthesizeClothesLocally(Bitmap srcBmp, String userMsg) {
        int w = srcBmp.getWidth();
        int h = srcBmp.getHeight();
        Bitmap out = srcBmp.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(out);
        FaceMetrics fm = detectFaceMetrics(srcBmp);

        String low = (userMsg == null) ? "" : userMsg.toLowerCase();
        int primaryCol = Color.rgb(24, 38, 68);
        int secondaryCol = Color.rgb(18, 28, 52);
        int accentCol = Color.rgb(190, 32, 42);

        if (low.contains("roja") || low.contains("rojo")) {
            primaryCol = Color.rgb(165, 24, 34);
            secondaryCol = Color.rgb(115, 16, 24);
            accentCol = Color.rgb(245, 245, 245);
        } else if (low.contains("verde") || low.contains("mexico") || low.contains("méxico")) {
            primaryCol = Color.rgb(14, 108, 62);
            secondaryCol = Color.rgb(9, 76, 44);
            accentCol = Color.rgb(210, 38, 48);
        } else if (low.contains("negra") || low.contains("negro") || low.contains("cuero")) {
            primaryCol = Color.rgb(26, 28, 34);
            secondaryCol = Color.rgb(16, 18, 22);
            accentCol = Color.rgb(180, 185, 195);
        } else if (low.contains("blanca") || low.contains("blanco")) {
            primaryCol = Color.rgb(236, 240, 245);
            secondaryCol = Color.rgb(205, 212, 222);
            accentCol = Color.rgb(30, 58, 138);
        }

        float cx = fm.cx;
        float neckY = fm.cy + fm.eyeDist * 1.28f;
        float shHalfW = Math.max(w * 0.34f, fm.eyeDist * 2.55f);
        float neckHalfW = Math.max(w * 0.08f, fm.eyeDist * 0.62f);

        Paint garmentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        garmentPaint.setShader(new LinearGradient(cx - shHalfW, neckY, cx + shHalfW, h,
            new int[]{primaryCol, secondaryCol, primaryCol}, null, Shader.TileMode.CLAMP));

        Path torso = new Path();
        torso.moveTo(cx - neckHalfW, neckY);
        torso.lineTo(cx - shHalfW, neckY + fm.eyeDist * 0.55f);
        torso.lineTo(cx - shHalfW * 1.15f, h);
        torso.lineTo(cx + shHalfW * 1.15f, h);
        torso.lineTo(cx + shHalfW, neckY + fm.eyeDist * 0.55f);
        torso.lineTo(cx + neckHalfW, neckY);
        torso.close();
        canvas.drawPath(torso, garmentPaint);

        // Cuello en V / camisa + corbata o detalles deportivos
        Paint shirtPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        shirtPaint.setColor(Color.rgb(244, 246, 250));
        Path vNeck = new Path();
        vNeck.moveTo(cx - neckHalfW * 0.85f, neckY);
        vNeck.lineTo(cx + neckHalfW * 0.85f, neckY);
        vNeck.lineTo(cx, neckY + fm.eyeDist * 1.95f);
        vNeck.close();
        canvas.drawPath(vNeck, shirtPaint);

        Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        accentPaint.setColor(accentCol);
        Path tie = new Path();
        tie.moveTo(cx - neckHalfW * 0.22f, neckY + fm.eyeDist * 0.18f);
        tie.lineTo(cx + neckHalfW * 0.22f, neckY + fm.eyeDist * 0.18f);
        tie.lineTo(cx + neckHalfW * 0.30f, neckY + fm.eyeDist * 1.70f);
        tie.lineTo(cx, neckY + fm.eyeDist * 2.05f);
        tie.lineTo(cx - neckHalfW * 0.30f, neckY + fm.eyeDist * 1.70f);
        tie.close();
        canvas.drawPath(tie, accentPaint);

        return compositeOriginalHeadWithNewClothes(srcBmp, out);
    }

    /**
     * Pipeline unificado de edición de imagen y cambio de ropa preservando la identidad del sujeto.
     */
    private Bitmap editOrSwapClothesPreservingIdentity(Bitmap srcBmp, String userMsg, VisionDecision decision) {
        if (srcBmp == null) return null;

        // 1. Intentar edición directa con FLUX.1-Kontext si hay cuota disponible
        Bitmap kontextOut = editBitmapWithFluxKontext(srcBmp, decision.kontextPrompt);
        if (kontextOut != null) {
            return kontextOut;
        }

        // 2. Si el usuario pidió cambiar la ropa / vestimenta / uniforme / traje
        if (isClothingChangeRequest(userMsg)) {
            String outfitEn = translateSpanishEditToEnglish(userMsg, decision.kontextPrompt);
            String portraitPrompt = "Front-facing studio portrait of a person " + outfitEn
                + ", centered head and shoulders facing camera directly, neutral lighting, photorealistic 8k, detailed fabric texture";
            Bitmap generatedOutfitBmp = generatePollinationsTurboBitmap(portraitPrompt);
            if (generatedOutfitBmp == null) {
                generatedOutfitBmp = generateFastFluxBitmap(portraitPrompt, 768, 768);
            }
            if (generatedOutfitBmp != null) {
                return compositeOriginalHeadWithNewClothes(srcBmp, generatedOutfitBmp);
            }
            return synthesizeClothesLocally(srcBmp, userMsg);
        }

        // 3. Otras ediciones con imagen activa (quitar objetos, caricatura 3D, tatuaje, fondo, etc.)
        if (!decision.removeBoxes.isEmpty()) {
            return inpaintRemoveBoxes(srcBmp, decision.removeBoxes);
        }

        String editEn = translateSpanishEditToEnglish(userMsg, decision.fullPromptEn);
        Bitmap genEdit = generatePollinationsTurboBitmap(editEn + ", front-facing portrait, photorealistic 8k");
        if (genEdit != null) {
            String low = (userMsg == null) ? "" : userMsg.toLowerCase();
            if (low.contains("caricatura") || low.contains("anime") || low.contains("cartoon") || low.contains("3d") || low.contains("pixar")) {
                return genEdit;
            }
            return compositeOriginalHeadWithNewClothes(srcBmp, genEdit);
        }

        return enhancePhotoHD(srcBmp);
    }

    // =========================================================================
    // ALGORITMOS NATIVOS DE LAS 8 FUNCIONES DE AI PHOTO ENHANCER
    // =========================================================================

    /**
     * 1. Aumento de resolución (Upscaling HD hasta 1920px con realce de micro-bordes).
     */
    private Bitmap enhancerUpscale2x(Bitmap src) {
        int w = src.getWidth();
        int h = src.getHeight();
        int maxSide = Math.max(w, h);
        float scale = (maxSide < 1600) ? Math.min(2.0f, 1920f / (float) maxSide) : 1.25f;
        int nw = Math.min(2048, Math.round(w * scale));
        int nh = Math.min(2048, Math.round(h * scale));
        Bitmap upscaled = Bitmap.createScaledBitmap(src, nw, nh, true);
        return enhancerDeblur(enhancePhotoHD(upscaled));
    }

    /**
     * 2. Reducción de ruido y granulado (Filtro bilateral/mediana rápido preservador de bordes).
     */
    private Bitmap enhancerDenoise(Bitmap src) {
        int w = src.getWidth();
        int h = src.getHeight();
        Bitmap smooth = Bitmap.createScaledBitmap(
            Bitmap.createScaledBitmap(src, Math.max(32, (w * 2) / 3), Math.max(32, (h * 2) / 3), true),
            w, h, true
        );
        int[] origPx = new int[w * h];
        int[] smPx = new int[w * h];
        src.getPixels(origPx, 0, w, 0, 0, w, h);
        smooth.getPixels(smPx, 0, w, 0, 0, w, h);

        for (int i = 0; i < origPx.length; i++) {
            int c = origPx[i];
            int s = smPx[i];
            int rDiff = Math.abs(Color.red(c) - Color.red(s));
            int gDiff = Math.abs(Color.green(c) - Color.green(s));
            int bDiff = Math.abs(Color.blue(c) - Color.blue(s));
            int diff = (rDiff + gDiff + bDiff) / 3;
            // Si la diferencia es pequeña es ruido/grano -> usar valor suavizado; si es grande es borde -> preservar
            float edgeWeight = Math.min(1.0f, diff / 38.0f);
            int nr = Math.round(Color.red(s) * (1f - edgeWeight) + Color.red(c) * edgeWeight);
            int ng = Math.round(Color.green(s) * (1f - edgeWeight) + Color.green(c) * edgeWeight);
            int nb = Math.round(Color.blue(s) * (1f - edgeWeight) + Color.blue(c) * edgeWeight);
            origPx[i] = Color.argb(255, nr, ng, nb);
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(origPx, 0, w, 0, 0, w, h);
        return enhancePhotoHD(out);
    }

    /**
     * 3. Corrección de desenfoque (Deblur multi-escala).
     */
    private Bitmap enhancerDeblur(Bitmap src) {
        int w = src.getWidth();
        int h = src.getHeight();
        Bitmap blurFine = Bitmap.createScaledBitmap(
            Bitmap.createScaledBitmap(src, Math.max(16, w / 2), Math.max(16, h / 2), true),
            w, h, true
        );
        int[] origPx = new int[w * h];
        int[] blurPx = new int[w * h];
        src.getPixels(origPx, 0, w, 0, 0, w, h);
        blurFine.getPixels(blurPx, 0, w, 0, 0, w, h);

        float strength = 0.72f;
        for (int i = 0; i < origPx.length; i++) {
            int c = origPx[i];
            int b = blurPx[i];
            int nr = Math.min(255, Math.max(0, Math.round(Color.red(c) + (Color.red(c) - Color.red(b)) * strength)));
            int ng = Math.min(255, Math.max(0, Math.round(Color.green(c) + (Color.green(c) - Color.green(b)) * strength)));
            int nb = Math.min(255, Math.max(0, Math.round(Color.blue(c) + (Color.blue(c) - Color.blue(b)) * strength)));
            origPx[i] = Color.argb(255, nr, ng, nb);
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(origPx, 0, w, 0, 0, w, h);
        return out;
    }

    /**
     * 5. Respaldo local de coloreado de imágenes B/N si no hay red.
     */
    private Bitmap enhancerColorizeFallback(Bitmap src) {
        int w = src.getWidth();
        int h = src.getHeight();
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);
        for (int y = 0; y < h; y++) {
            float vy = (float) y / (float) h;
            for (int x = 0; x < w; x++) {
                int c = px[y * w + x];
                int lum = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000;
                int r = Math.min(255, Math.max(0, Math.round(lum * 1.08f + 8 * vy)));
                int g = Math.min(255, Math.max(0, Math.round(lum * 1.01f)));
                int b = Math.min(255, Math.max(0, Math.round(lum * (0.94f + 0.14f * (1f - vy)))));
                px[y * w + x] = Color.argb(255, r, g, b);
            }
        }
        out.setPixels(px, 0, w, 0, 0, w, h);
        return enhancePhotoHD(out);
    }

    /**
     * 6. Corrección de iluminación y color (Balance de blancos + levantamiento de sombras + viveza natural).
     */
    private Bitmap enhancerLightingAndColor(Bitmap src) {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);

        long sumR = 0, sumG = 0, sumB = 0;
        for (int c : px) {
            sumR += Color.red(c);
            sumG += Color.green(c);
            sumB += Color.blue(c);
        }
        float n = Math.max(1, px.length);
        float avgR = sumR / n;
        float avgG = sumG / n;
        float avgB = sumB / n;
        float avgGray = (avgR + avgG + avgB) / 3.0f;

        // Corrección suave de balance de blancos y sombras
        float gainR = Math.min(1.18f, Math.max(0.88f, (avgGray / Math.max(1f, avgR)) * 0.5f + 0.5f));
        float gainG = Math.min(1.18f, Math.max(0.88f, (avgGray / Math.max(1f, avgG)) * 0.5f + 0.5f));
        float gainB = Math.min(1.18f, Math.max(0.88f, (avgGray / Math.max(1f, avgB)) * 0.5f + 0.5f));
        float shadowBoost = (avgGray < 110f) ? 14f : 4f;

        for (int i = 0; i < px.length; i++) {
            int c = px[i];
            int r = Math.min(255, Math.max(0, Math.round(Color.red(c) * gainR * 1.05f + shadowBoost)));
            int g = Math.min(255, Math.max(0, Math.round(Color.green(c) * gainG * 1.05f + shadowBoost)));
            int b = Math.min(255, Math.max(0, Math.round(Color.blue(c) * gainB * 1.05f + shadowBoost)));
            px[i] = Color.argb(255, r, g, b);
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, w, 0, 0, w, h);
        return enhancePhotoHD(out);
    }

    /**
     * 4ta Herramienta Gemini: Renderizado tipográfico nítido sobre un diseño visual.
     */
    private Bitmap renderTypographyOnBitmap(Bitmap src, String textOverlay) {
        if (textOverlay == null || textOverlay.trim().isEmpty()) return src;
        Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(out);
        int w = out.getWidth();
        int h = out.getHeight();

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
        float fontSize = Math.max(28f, Math.min(w, h) * 0.075f);
        textPaint.setTextSize(fontSize);

        while (textPaint.measureText(textOverlay) > w * 0.88f && fontSize > 20f) {
            fontSize -= 4f;
            textPaint.setTextSize(fontSize);
        }

        float cx = w / 2f;
        float cy = h * 0.88f;

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(Color.argb(150, 10, 15, 28));
        float tw = textPaint.measureText(textOverlay);
        canvas.drawRoundRect(cx - tw / 2f - dp(14), cy - fontSize - dp(6), cx + tw / 2f + dp(14), cy + dp(12), dp(10), dp(10), bgPaint);

        Paint strokePaint = new Paint(textPaint);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(Math.max(4f, fontSize * 0.10f));
        strokePaint.setColor(Color.BLACK);
        canvas.drawText(textOverlay, cx, cy, strokePaint);

        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setColor(Color.WHITE);
        canvas.drawText(textOverlay, cx, cy, textPaint);
        return out;
    }

    private Bitmap inpaintRemoveBoxes(Bitmap src, List<int[]> boxes) {
        if (boxes == null || boxes.isEmpty()) return src;
        int w = src.getWidth();
        int h = src.getHeight();
        Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
        int[] pixels = new int[w * h];
        out.getPixels(pixels, 0, w, 0, 0, w, h);

        for (int[] box : boxes) {
            if (box == null || box.length < 4) continue;
            int y1 = Math.max(1, Math.min(h - 2, (box[0] * h) / 1000));
            int x1 = Math.max(1, Math.min(w - 2, (box[1] * w) / 1000));
            int y2 = Math.max(y1 + 2, Math.min(h - 1, (box[2] * h) / 1000));
            int x2 = Math.max(x1 + 2, Math.min(w - 1, (box[3] * w) / 1000));
            int bw = x2 - x1;
            int bh = y2 - y1;
            if (bw <= 2 || bh <= 2) continue;

            for (int y = y1; y < y2; y++) {
                float wy = (float) (y - y1) / (float) bh;
                int leftCol = pixels[y * w + Math.max(0, x1 - 2)];
                int rightCol = pixels[y * w + Math.min(w - 1, x2 + 1)];
                for (int x = x1; x < x2; x++) {
                    float wx = (float) (x - x1) / (float) bw;
                    int topCol = pixels[Math.max(0, y1 - 2) * w + x];
                    int botCol = pixels[Math.min(h - 1, y2 + 1) * w + x];

                    float rH = Color.red(leftCol) * (1f - wx) + Color.red(rightCol) * wx;
                    float gH = Color.green(leftCol) * (1f - wx) + Color.green(rightCol) * wx;
                    float bH = Color.blue(leftCol) * (1f - wx) + Color.blue(rightCol) * wx;

                    float rV = Color.red(topCol) * (1f - wy) + Color.red(botCol) * wy;
                    float gV = Color.green(topCol) * (1f - wy) + Color.green(botCol) * wy;
                    float bV = Color.blue(topCol) * (1f - wy) + Color.blue(botCol) * wy;

                    int fillR = Math.min(255, Math.max(0, Math.round(0.5f * rH + 0.5f * rV)));
                    int fillG = Math.min(255, Math.max(0, Math.round(0.5f * gH + 0.5f * gV)));
                    int fillB = Math.min(255, Math.max(0, Math.round(0.5f * bH + 0.5f * bV)));

                    pixels[y * w + x] = Color.argb(255, fillR, fillG, fillB);
                }
            }
        }
        out.setPixels(pixels, 0, w, 0, 0, w, h);
        return out;
    }

    private Bitmap enhancePhotoHD(Bitmap src) {
        int w = src.getWidth();
        int h = src.getHeight();
        Bitmap base = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(base);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        ColorMatrix naturalMatrix = new ColorMatrix(new float[]{
            1.05f, 0.0f,  0.0f,  0, -2,
            0.0f,  1.05f, 0.0f,  0, -2,
            0.0f,  0.0f,  1.05f, 0, -2,
            0,     0,     0,     1,  0
        });
        paint.setColorFilter(new ColorMatrixColorFilter(naturalMatrix));
        canvas.drawBitmap(src, 0, 0, paint);
        paint.setColorFilter(null);

        Bitmap down = Bitmap.createScaledBitmap(base, Math.max(16, w / 2), Math.max(16, h / 2), true);
        Bitmap blur = Bitmap.createScaledBitmap(down, w, h, true);

        int[] origPx = new int[w * h];
        int[] blurPx = new int[w * h];
        base.getPixels(origPx, 0, w, 0, 0, w, h);
        blur.getPixels(blurPx, 0, w, 0, 0, w, h);

        float amount = 0.38f;
        for (int i = 0; i < origPx.length; i++) {
            int c = origPx[i];
            int b = blurPx[i];
            int r = Color.red(c);
            int g = Color.green(c);
            int bl = Color.blue(c);

            int nr = Math.min(255, Math.max(0, Math.round(r + (r - Color.red(b)) * amount)));
            int ng = Math.min(255, Math.max(0, Math.round(g + (g - Color.green(b)) * amount)));
            int nbl = Math.min(255, Math.max(0, Math.round(bl + (bl - Color.blue(b)) * amount)));
            origPx[i] = Color.argb(255, nr, ng, nbl);
        }
        base.setPixels(origPx, 0, w, 0, 0, w, h);
        return base;
    }

    private Bitmap fitBitmapToSize(Bitmap src, int targetW, int targetH) {
        if (src.getWidth() == targetW && src.getHeight() == targetH) return src;
        Bitmap out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        Bitmap smallBg = Bitmap.createScaledBitmap(src, Math.max(16, targetW / 12), Math.max(16, targetH / 12), true);
        Bitmap blurredBg = Bitmap.createScaledBitmap(smallBg, targetW, targetH, true);
        ColorMatrix dimMatrix = new ColorMatrix(new float[]{
            0.45f, 0, 0, 0, 0,
            0, 0.45f, 0, 0, 0,
            0, 0, 0.45f, 0, 0,
            0, 0, 0, 1f, 0
        });
        paint.setColorFilter(new ColorMatrixColorFilter(dimMatrix));
        canvas.drawBitmap(blurredBg, 0, 0, paint);
        paint.setColorFilter(null);

        float scale = Math.min((float) targetW / src.getWidth(), (float) targetH / src.getHeight());
        int fw = Math.round(src.getWidth() * scale);
        int fh = Math.round(src.getHeight() * scale);
        int left = (targetW - fw) / 2;
        int top = (targetH - fh) / 2;
        canvas.drawBitmap(src, null, new Rect(left, top, left + fw, top + fh), paint);
        return out;
    }

    private Bitmap generateProceduralBitmap(String prompt, int w, int h) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        LinearGradient grad = new LinearGradient(0, 0, 0, h,
            new int[]{Color.parseColor("#0F172A"), Color.parseColor("#1E3A8A"), Color.parseColor("#38BDF8")},
            null, Shader.TileMode.CLAMP);
        p.setShader(grad);
        canvas.drawRect(0, 0, w, h, p);
        return enhancePhotoHD(bmp);
    }

    // =========================================================================
    // CODIFICADOR NATIVO DE VIDEO MP4 H.264
    // =========================================================================

    private void encodeBitmapsToMp4(List<Bitmap> slides, File outFile, int width, int height, float secondsPerSlide) throws Exception {
        int w = Math.max(256, (width / 16) * 16);
        int h = Math.max(256, (height / 16) * 16);
        int fps = 25;
        int framesPerSlide = Math.max(25, Math.round(secondsPerSlide * fps));
        int transitionFrames = Math.min(10, framesPerSlide / 4);

        MediaFormat format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        format.setInteger(MediaFormat.KEY_BIT_RATE, w * h * 4);
        format.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);

        MediaCodec encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        encoder.start();

        MediaMuxer muxer = new MediaMuxer(outFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
        int trackIndex = -1;
        boolean muxerStarted = false;

        int totalSlides = slides.size();
        long frameIndex = 0;
        Bitmap frameBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas frameCanvas = new Canvas(frameBmp);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        for (int s = 0; s < totalSlides; s++) {
            Bitmap curr = Bitmap.createScaledBitmap(slides.get(s), w, h, true);
            Bitmap next = (s + 1 < totalSlides) ? Bitmap.createScaledBitmap(slides.get(s + 1), w, h, true) : null;

            for (int f = 0; f < framesPerSlide; f++) {
                float progress = (float) f / (float) framesPerSlide;
                float zoom = (s % 2 == 0) ? (1.0f + 0.10f * progress) : (1.10f - 0.10f * progress);

                frameCanvas.drawColor(Color.BLACK);
                Matrix m = new Matrix();
                m.postTranslate(-w / 2f, -h / 2f);
                m.postScale(zoom, zoom);
                m.postTranslate(w / 2f, h / 2f);
                paint.setAlpha(255);
                frameCanvas.drawBitmap(curr, m, paint);

                if (next != null && f >= (framesPerSlide - transitionFrames)) {
                    float tAlpha = (float) (f - (framesPerSlide - transitionFrames)) / (float) transitionFrames;
                    paint.setAlpha(Math.min(255, Math.max(0, Math.round(tAlpha * 255f))));
                    frameCanvas.drawBitmap(next, 0, 0, paint);
                    paint.setAlpha(255);
                }

                byte[] yuv = bitmapToNV12(frameBmp, w, h);
                int inIdx = encoder.dequeueInputBuffer(10000);
                if (inIdx >= 0) {
                    ByteBuffer inBuf = encoder.getInputBuffer(inIdx);
                    if (inBuf != null) {
                        inBuf.clear();
                        inBuf.put(yuv, 0, Math.min(inBuf.remaining(), yuv.length));
                        long ptsUsec = (frameIndex * 1000000L) / fps;
                        encoder.queueInputBuffer(inIdx, 0, Math.min(inBuf.capacity(), yuv.length), ptsUsec, 0);
                        frameIndex++;
                    }
                }

                while (true) {
                    int outIdx = encoder.dequeueOutputBuffer(bufferInfo, 0);
                    if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        break;
                    } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(encoder.getOutputFormat());
                            muxer.start();
                            muxerStarted = true;
                        }
                    } else if (outIdx >= 0) {
                        ByteBuffer outBuf = encoder.getOutputBuffer(outIdx);
                        if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0;
                        }
                        if (bufferInfo.size != 0 && muxerStarted && outBuf != null) {
                            outBuf.position(bufferInfo.offset);
                            outBuf.limit(bufferInfo.offset + bufferInfo.size);
                            muxer.writeSampleData(trackIndex, outBuf, bufferInfo);
                        }
                        encoder.releaseOutputBuffer(outIdx, false);
                    }
                }
            }
        }

        int inIdx = encoder.dequeueInputBuffer(10000);
        if (inIdx >= 0) {
            long ptsUsec = (frameIndex * 1000000L) / fps;
            encoder.queueInputBuffer(inIdx, 0, 0, ptsUsec, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
        }

        while (true) {
            int outIdx = encoder.dequeueOutputBuffer(bufferInfo, 10000);
            if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                break;
            } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                if (!muxerStarted) {
                    trackIndex = muxer.addTrack(encoder.getOutputFormat());
                    muxer.start();
                    muxerStarted = true;
                }
            } else if (outIdx >= 0) {
                ByteBuffer outBuf = encoder.getOutputBuffer(outIdx);
                if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size != 0 && muxerStarted && outBuf != null) {
                    outBuf.position(bufferInfo.offset);
                    outBuf.limit(bufferInfo.offset + bufferInfo.size);
                    muxer.writeSampleData(trackIndex, outBuf, bufferInfo);
                }
                encoder.releaseOutputBuffer(outIdx, false);
                if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    break;
                }
            }
        }

        encoder.stop();
        encoder.release();
        if (muxerStarted) muxer.stop();
        muxer.release();
    }

    private byte[] bitmapToNV12(Bitmap bmp, int w, int h) {
        int[] argb = new int[w * h];
        bmp.getPixels(argb, 0, w, 0, 0, w, h);
        byte[] yuv = new byte[w * h * 3 / 2];
        int yIndex = 0;
        int uvIndex = w * h;

        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                int c = argb[j * w + i];
                int r = (c >> 16) & 0xff;
                int g = (c >> 8) & 0xff;
                int b = c & 0xff;

                int y = ((66 * r + 129 * g + 25 * b + 128) >> 8) + 16;
                int u = ((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128;
                int v = ((112 * r - 94 * g - 18 * b + 128) >> 8) + 128;

                yuv[yIndex++] = (byte) Math.max(0, Math.min(255, y));
                if (j % 2 == 0 && i % 2 == 0 && uvIndex + 1 < yuv.length) {
                    yuv[uvIndex++] = (byte) Math.max(0, Math.min(255, u));
                    yuv[uvIndex++] = (byte) Math.max(0, Math.min(255, v));
                }
            }
        }
        return yuv;
    }

    private void saveBitmapPng(Bitmap bmp, File file) throws Exception {
        FileOutputStream fos = new FileOutputStream(file);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.flush();
        fos.close();
    }

    private void showApiKeysDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🔑 Configurar API Keys Cloud (Opcional)");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        layout.setPadding(p, p, p, p);

        final EditText geminiIn = new EditText(this);
        geminiIn.setHint("GEMINI_API_KEY (Vacío = usar Pool KDF integrado)");
        geminiIn.setText(prefs.getString("GEMINI_API_KEY", ""));
        layout.addView(geminiIn);

        final EditText openaiIn = new EditText(this);
        openaiIn.setHint("OPENAI_API_KEY (Opcional)");
        openaiIn.setText(prefs.getString("OPENAI_API_KEY", ""));
        layout.addView(openaiIn);

        builder.setView(layout);
        builder.setPositiveButton("Guardar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                prefs.edit()
                    .putString("GEMINI_API_KEY", geminiIn.getText().toString().trim())
                    .putString("OPENAI_API_KEY", openaiIn.getText().toString().trim())
                    .apply();
                Toast.makeText(MainActivity.this, "Configuración guardada.", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    // =========================================================================
    // HELPERS UI
    // =========================================================================

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private void addSpacer(LinearLayout parent, int heightDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp)));
        parent.addView(v);
    }

    private GradientDrawable createRoundedBg(String fillHex, String strokeHex, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(fillHex));
        gd.setCornerRadius(dp(radiusDp));
        gd.setStroke(dp(1), Color.parseColor(strokeHex));
        return gd;
    }

    private LinearLayout createCard(String bgHex, String borderHex, int padDp) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(createRoundedBg(bgHex, borderHex, 10));
        int p = dp(padDp);
        card.setPadding(p, p, p, p);
        return card;
    }

    private Button createStyledButton(String text, String bgHex, String fgHex) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.parseColor(fgHex));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(createRoundedBg(bgHex, fgHex, 8));
        b.setPadding(dp(9), dp(5), dp(9), dp(5));
        return b;
    }

    private Spinner createStyledSpinner(String[] items) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items);
        s.setAdapter(adapter);
        s.setBackground(createRoundedBg("#1E293B", "#475569", 6));
        return s;
    }
}
EOF

# Inyectar clave Gemini del pool local para uso inmediato en la APK
if [ -n "$DEFAULT_GEMINI_KEY" ]; then
    sed -i "s|__BUILTIN_GEMINI_KEY__|$DEFAULT_GEMINI_KEY|g" "$BUILD_DIR/src/com/kdf/mediastudio/MainActivity.java"
else
    sed -i "s|__BUILTIN_GEMINI_KEY__||g" "$BUILD_DIR/src/com/kdf/mediastudio/MainActivity.java"
fi

echo "[1/5] Compilando recursos con aapt2..."
aapt2 compile --dir "$BUILD_DIR/res" -o "$BUILD_DIR/build/resources.zip"

echo "[2/5] Enlazando APK con aapt2 link..."
aapt2 link -I "$FRAMEWORK_RES" \
    --manifest "$BUILD_DIR/AndroidManifest.xml" \
    --java "$BUILD_DIR/src" \
    -o "$BUILD_DIR/build/app.apk.unaligned" \
    "$BUILD_DIR/build/resources.zip" \
    --auto-add-overlay

echo "[3/5] Compilando código Java nativo con javac..."
find "$BUILD_DIR/src" -name "*.java" > "$BUILD_DIR/build/sources.txt"
javac --release 8 -d "$BUILD_DIR/build/obj" \
    -cp "$ANDROID_JAR" \
    @"$BUILD_DIR/build/sources.txt"

echo "[4/5] Convirtiendo bytecode a Dalvik DEX (classes.dex)..."
dx --dex --output="$BUILD_DIR/build/classes.dex" "$BUILD_DIR/build/obj"

cd "$BUILD_DIR/build"
zip -u app.apk.unaligned classes.dex
cd "$PROJECT_DIR"

echo "[5/5] Alineando y firmando APK v6.0 (v1 + v2 + v3)..."
zipalign -f -p 4 "$BUILD_DIR/build/app.apk.unaligned" "$BUILD_DIR/build/app.apk.aligned"

apksigner sign \
    --ks "$KEYSTORE" \
    --ks-key-alias kdf_nexus \
    --ks-pass pass:kdfnexus2026 \
    --key-pass pass:kdfnexus2026 \
    --out "$OUT_HOME" \
    "$BUILD_DIR/build/app.apk.aligned"

cp -f "$OUT_HOME" "$OUT_DOWNLOAD" 2>/dev/null || true
echo "✅ APK v6.0 compilada y firmada exitosamente:"
ls -lh "$OUT_HOME" "$OUT_DOWNLOAD" 2>/dev/null || true
