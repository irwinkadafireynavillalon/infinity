package com.kdf.nexus;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.provider.OpenableColumns;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.MimeTypeMap;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * KDF Nexus - Cliente Autónomo 3D Cyberpunk sin barra superior, con botón [⚙]
 * que despliega el panel de opciones y estado Multi-Enlace.
 */
public class MainActivity extends Activity implements TextToSpeech.OnInitListener {

    private static final int REQ_PICK_FILE = 1001;
    private static final int REQ_SPEECH_INPUT = 1002;
    private static final int HTTP_TIMEOUT_MS = 20000;

    private static final String PREFS_NAME = "kdf_nexus_prefs";
    private static final String KEY_CUSTOM_URL = "custom_server_url";
    private static final String KEY_AUTO_TTS = "auto_tts_enabled";
    private static final String KEY_CHAT_HISTORY = "chat_history_json";

    private static final String[] DEFAULT_ENDPOINTS = new String[]{
            "http://192.168.100.17:8888", // 1. Wi-Fi Módem
            "http://127.0.0.1:8888",      // 2. Loopback Local Termux
            "http://10.88.0.1:8888",      // 3. Malla WireGuard VPN
            "http://192.168.43.1:8888"    // 4. Hotspot Offline
    };

    private static final String[] ENDPOINT_LABELS = new String[]{
            "Wi-Fi Módem (192.168.100.17)",
            "Loopback Termux (127.0.0.1)",
            "WireGuard VPN (10.88.0.1)",
            "Hotspot Offline (192.168.43.1)"
    };

    private ScrollView chatScrollView;
    private LinearLayout messagesContainer;
    private LinearLayout filePreviewBar;
    private TextView tvFilePreviewInfo;
    private Button btnRemoveAttachment;
    private Button btnOptionsMenu;
    private Button btnAttachFile;
    private Button btnVoiceInput;
    private EditText etPromptInput;
    private Button btnSendPrompt;

    private SharedPreferences prefs;
    private final ExecutorService networkExecutor = Executors.newCachedThreadPool();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private volatile String activeBaseUrl = null;
    private volatile String activeNodeLabel = "SONDEANDO NODOS...";
    private volatile int activeStatusColor = Color.parseColor("#FFD700");
    private boolean isAutoTtsEnabled = false;
    private boolean isSending = false;

    private TextToSpeech ttsEngine;
    private boolean isTtsReady = false;
    private AttachedFile currentAttachment = null;
    private final List<ChatTurn> chatHistory = new ArrayList<ChatTurn>();

    private static class AttachedFile {
        final String name;
        final String mimeType;
        final String base64;
        final long size;

        AttachedFile(String name, String mimeType, String base64, long size) {
            this.name = name;
            this.mimeType = mimeType;
            this.base64 = base64;
            this.size = size;
        }
    }

    private static class ChatTurn {
        final String role;
        final String text;
        final String fileName;
        final long fileSize;
        final String timestamp;

        ChatTurn(String role, String text, String fileName, long fileSize, String timestamp) {
            this.role = role;
            this.text = text;
            this.fileName = fileName;
            this.fileSize = fileSize;
            this.timestamp = timestamp;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        isAutoTtsEnabled = prefs.getBoolean(KEY_AUTO_TTS, false);

        bindViews();
        setupListeners();

        ttsEngine = new TextToSpeech(this, this);

        loadChatHistoryFromPrefs();
        probeMultiLinkConnectivity(false);
    }

    private void bindViews() {
        chatScrollView = findViewById(R.id.chatScrollView);
        messagesContainer = findViewById(R.id.messagesContainer);
        filePreviewBar = findViewById(R.id.filePreviewBar);
        tvFilePreviewInfo = findViewById(R.id.tvFilePreviewInfo);
        btnRemoveAttachment = findViewById(R.id.btnRemoveAttachment);
        btnOptionsMenu = findViewById(R.id.btnOptionsMenu);
        btnAttachFile = findViewById(R.id.btnAttachFile);
        btnVoiceInput = findViewById(R.id.btnVoiceInput);
        etPromptInput = findViewById(R.id.etPromptInput);
        btnSendPrompt = findViewById(R.id.btnSendPrompt);
    }

    private void setupListeners() {
        // Botón [⚙] que abre todas las opciones que antes estaban en la barra superior
        btnOptionsMenu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateShort();
                showTopBarOptionsDialog();
            }
        });

        btnAttachFile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateShort();
                openUniversalFilePicker();
            }
        });

        btnRemoveAttachment.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateShort();
                clearAttachment();
            }
        });

        btnVoiceInput.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateShort();
                startVoiceRecognition();
            }
        });

        btnSendPrompt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateShort();
                sendChatPrompt();
            }
        });

        etPromptInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    sendChatPrompt();
                    return true;
                }
                return false;
            }
        });
    }

    private void showTopBarOptionsDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = dpToPx(16);
        container.setPadding(pad, pad, pad, pad);
        container.setBackgroundColor(Color.parseColor("#121222"));

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("⚡ KDF NEXUS // OPCIONES")
                .setView(container)
                .setNegativeButton("Cerrar", null)
                .create();

        // Indicador de estado de red (Toque para sondear, Mantener presionado para IP/VPN)
        TextView tvStatusPill = new TextView(this);
        tvStatusPill.setText("● " + activeNodeLabel + "\n(Toca para sondear • Mantén presionado para IP/VPN)");
        tvStatusPill.setTextColor(activeStatusColor);
        tvStatusPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvStatusPill.setBackgroundResource(R.drawable.bg_status_pill);
        tvStatusPill.setPadding(dpToPx(12), dpToPx(10), dpToPx(12), dpToPx(10));
        tvStatusPill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateShort();
                dialog.dismiss();
                probeMultiLinkConnectivity(true);
            }
        });
        tvStatusPill.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                vibrateShort();
                dialog.dismiss();
                showCustomUrlConfigDialog();
                return true;
            }
        });
        container.addView(tvStatusPill);

        // Botón Switch Lectura Automática TTS (🔊 / 🔇)
        Button btnTtsToggle = createDialogOptionButton(
                isAutoTtsEnabled ? "🔊 Lectura Automática TTS: ACTIVA" : "🔇 Lectura Automática TTS: INACTIVA",
                isAutoTtsEnabled ? Color.parseColor("#00FF9D") : Color.parseColor("#FFD700")
        );
        btnTtsToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateShort();
                isAutoTtsEnabled = !isAutoTtsEnabled;
                prefs.edit().putBoolean(KEY_AUTO_TTS, isAutoTtsEnabled).apply();
                if (!isAutoTtsEnabled && ttsEngine != null) {
                    ttsEngine.stop();
                }
                Toast.makeText(
                        MainActivity.this,
                        isAutoTtsEnabled ? R.string.toast_tts_auto_on : R.string.toast_tts_auto_off,
                        Toast.LENGTH_SHORT
                ).show();
                dialog.dismiss();
            }
        });
        container.addView(btnTtsToggle);

        // Botón Configurar IP / VPN
        Button btnConfigIp = createDialogOptionButton("⚙ Configurar IP / Dominio VPN", Color.parseColor("#FFD700"));
        btnConfigIp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateShort();
                dialog.dismiss();
                showCustomUrlConfigDialog();
            }
        });
        container.addView(btnConfigIp);

        // Botón Exportar Conversación (📤 Exportar)
        Button btnExport = createDialogOptionButton("📤 Exportar Transcripción Completa", Color.parseColor("#00E5FF"));
        btnExport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateShort();
                dialog.dismiss();
                exportFullConversation();
            }
        });
        container.addView(btnExport);

        // Botón Nuevo Chat (＋)
        Button btnReset = createDialogOptionButton("＋ Nuevo Chat (Limpiar Historial)", Color.parseColor("#FF3366"));
        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateShort();
                dialog.dismiss();
                showNewChatConfirmDialog();
            }
        });
        container.addView(btnReset);

        dialog.show();
    }

    private Button createDialogOptionButton(String label, int textColor) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(textColor);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        b.setBackgroundResource(R.drawable.bg_button_oval_3d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(44)
        );
        lp.topMargin = dpToPx(10);
        b.setLayoutParams(lp);
        return b;
    }

    private void probeMultiLinkConnectivity(final boolean showToast) {
        updateStatusState("SONDEANDO NODOS KDF...", Color.parseColor("#FFD700"));

        networkExecutor.execute(new Runnable() {
            @Override
            public void run() {
                String customUrl = normalizeBaseUrl(prefs.getString(KEY_CUSTOM_URL, ""));
                List<String> urlsToProbe = new ArrayList<String>();
                List<String> labelsToProbe = new ArrayList<String>();

                for (int i = 0; i < DEFAULT_ENDPOINTS.length; i++) {
                    urlsToProbe.add(DEFAULT_ENDPOINTS[i]);
                    labelsToProbe.add(ENDPOINT_LABELS[i]);
                }
                if (!customUrl.isEmpty()) {
                    urlsToProbe.add(customUrl);
                    labelsToProbe.add("Personalizado (" + customUrl.replace("http://", "").replace("https://", "") + ")");
                }

                String foundUrl = null;
                String foundLabel = null;

                for (int i = 0; i < urlsToProbe.size(); i++) {
                    String candidateUrl = urlsToProbe.get(i);
                    if (checkHealthEndpoint(candidateUrl + "/health")) {
                        foundUrl = candidateUrl;
                        foundLabel = labelsToProbe.get(i);
                        break;
                    }
                }

                final String resolvedUrl = foundUrl;
                final String resolvedLabel = foundLabel;

                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (resolvedUrl != null) {
                            activeBaseUrl = resolvedUrl;
                            updateStatusState("ACTIVO: " + resolvedLabel, Color.parseColor("#00FF9D"));
                            if (showToast) {
                                Toast.makeText(MainActivity.this, "Conectado a " + resolvedLabel, Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            String fallbackCustom = normalizeBaseUrl(prefs.getString(KEY_CUSTOM_URL, ""));
                            activeBaseUrl = !fallbackCustom.isEmpty() ? fallbackCustom : DEFAULT_ENDPOINTS[0];
                            updateStatusState("SIN ENLACE (USA ⚙ PARA IP)", Color.parseColor("#FF3366"));
                            if (showToast) {
                                Toast.makeText(MainActivity.this, "Ningún nodo /health respondió.", Toast.LENGTH_LONG).show();
                            }
                        }
                    }
                });
            }
        });
    }

    private boolean checkHealthEndpoint(String healthUrl) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(healthUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(2500);
            conn.setReadTimeout(2500);
            conn.setRequestProperty("Accept", "application/json");
            int code = conn.getResponseCode();
            return (code >= 200 && code < 300);
        } catch (Exception ignored) {
            return false;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private void updateStatusState(String statusText, int color) {
        activeNodeLabel = statusText;
        activeStatusColor = color;
        if (btnOptionsMenu != null) {
            btnOptionsMenu.setTextColor(color);
        }
    }

    private void showCustomUrlConfigDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = dpToPx(18);
        container.setPadding(pad, pad, pad, pad);
        container.setBackgroundColor(Color.parseColor("#121222"));

        TextView tvInfo = new TextView(this);
        tvInfo.setText("Orden de prioridad automática:\n"
                + "1) Wi-Fi Módem: http://192.168.100.17:8888\n"
                + "2) Loopback Local: http://127.0.0.1:8888\n"
                + "3) VPN WireGuard: http://10.88.0.1:8888\n"
                + "4) Hotspot Offline: http://192.168.43.1:8888\n"
                + "5) URL personalizada guardada abajo:");
        tvInfo.setTextColor(Color.parseColor("#B0BEC5"));
        tvInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        container.addView(tvInfo);

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setHint("http://10.88.0.5:8888");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.parseColor("#6E7A94"));
        input.setText(prefs.getString(KEY_CUSTOM_URL, ""));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = dpToPx(12);
        input.setLayoutParams(lp);
        container.addView(input);

        new AlertDialog.Builder(this)
                .setTitle("Configurar Nodo / VPN KDF")
                .setView(container)
                .setPositiveButton("Guardar y Sondear", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String custom = normalizeBaseUrl(input.getText().toString());
                        prefs.edit().putString(KEY_CUSTOM_URL, custom).apply();
                        if (!custom.isEmpty()) {
                            activeBaseUrl = custom;
                        }
                        probeMultiLinkConnectivity(true);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private String normalizeBaseUrl(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return "";
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            trimmed = "http://" + trimmed;
        }
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private void sendChatPrompt() {
        if (isSending) {
            Toast.makeText(this, "Esperando respuesta del servidor KDF...", Toast.LENGTH_SHORT).show();
            return;
        }

        final String promptText = etPromptInput.getText().toString().trim();
        if (promptText.isEmpty() && currentAttachment == null) {
            Toast.makeText(this, "Escribe un mensaje o adjunta un archivo", Toast.LENGTH_SHORT).show();
            return;
        }

        final AttachedFile attachmentToSend = currentAttachment;
        final JSONArray historyArray = buildHistoryPairsJsonArray();

        String displayUserText = promptText.isEmpty()
                ? "[Archivo adjunto: " + attachmentToSend.name + "]"
                : promptText;

        ChatTurn userTurn = new ChatTurn(
                "user",
                displayUserText,
                attachmentToSend != null ? attachmentToSend.name : null,
                attachmentToSend != null ? attachmentToSend.size : 0L,
                currentTimestamp()
        );
        chatHistory.add(userTurn);
        addMessageBubbleToUI(userTurn);
        saveChatHistoryToPrefs();

        etPromptInput.setText("");
        clearAttachment();

        isSending = true;
        btnSendPrompt.setEnabled(false);
        btnSendPrompt.setText("⏳");

        networkExecutor.execute(new Runnable() {
            @Override
            public void run() {
                String responseBotText = executePostChatWithFailover(promptText, historyArray, attachmentToSend);

                final ChatTurn botTurn = new ChatTurn(
                        "bot",
                        responseBotText,
                        null,
                        0L,
                        currentTimestamp()
                );

                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        isSending = false;
                        btnSendPrompt.setEnabled(true);
                        btnSendPrompt.setText("▶");

                        chatHistory.add(botTurn);
                        addMessageBubbleToUI(botTurn);
                        saveChatHistoryToPrefs();

                        if (isAutoTtsEnabled) {
                            speakCleanText(botTurn.text);
                        }
                    }
                });
            }
        });
    }

    private String executePostChatWithFailover(
            String prompt,
            JSONArray historyArray,
            AttachedFile attachment
    ) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("prompt", prompt);
            payload.put("history", historyArray);

            if (attachment != null) {
                JSONObject fileObj = new JSONObject();
                fileObj.put("name", attachment.name);
                fileObj.put("type", attachment.mimeType);
                fileObj.put("base64", attachment.base64);
                fileObj.put("size", attachment.size);
                payload.put("file", fileObj);
            } else {
                payload.put("file", JSONObject.NULL);
            }

            byte[] bodyBytes = payload.toString().getBytes(StandardCharsets.UTF_8);

            List<String> candidateUrls = new ArrayList<String>();
            if (activeBaseUrl != null && !activeBaseUrl.isEmpty()) {
                candidateUrls.add(activeBaseUrl);
            }
            for (String ep : DEFAULT_ENDPOINTS) {
                if (!candidateUrls.contains(ep)) {
                    candidateUrls.add(ep);
                }
            }
            String customUrl = normalizeBaseUrl(prefs.getString(KEY_CUSTOM_URL, ""));
            if (!customUrl.isEmpty() && !candidateUrls.contains(customUrl)) {
                candidateUrls.add(customUrl);
            }

            String lastError = "Sin respuesta de los nodos KDF";

            for (String baseUrl : candidateUrls) {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(baseUrl + "/api/chat");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(HTTP_TIMEOUT_MS);
                    conn.setReadTimeout(HTTP_TIMEOUT_MS);
                    conn.setDoInput(true);
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    conn.setRequestProperty("Accept", "application/json");

                    OutputStream os = conn.getOutputStream();
                    os.write(bodyBytes);
                    os.flush();
                    os.close();

                    int statusCode = conn.getResponseCode();
                    InputStream is = (statusCode >= 200 && statusCode < 300)
                            ? conn.getInputStream()
                            : conn.getErrorStream();

                    String rawResp = readStreamToString(is);
                    if (statusCode >= 200 && statusCode < 300) {
                        final String winningUrl = baseUrl;
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                activeBaseUrl = winningUrl;
                                updateStatusState("ACTIVO: " + winningUrl.replace("http://", ""), Color.parseColor("#00FF9D"));
                            }
                        });
                        return parseBotResponseJson(rawResp);
                    } else {
                        lastError = "HTTP " + statusCode + " en " + baseUrl + ": " + rawResp;
                    }
                } catch (Exception e) {
                    lastError = e.getClass().getSimpleName() + " (" + baseUrl + "): " + e.getMessage();
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }

            return "⚠️ Error de Enlace Multi-Nodo KDF:\n" + lastError
                    + "\n\nVerifica que el orquestador en Termux o red Wi-Fi/WireGuard esté activo en el puerto 8888 (/health y /api/chat).";
        } catch (JSONException e) {
            return "⚠️ Error construyendo payload JSON: " + e.getMessage();
        }
    }

    private String parseBotResponseJson(String rawResponse) {
        if (rawResponse == null || rawResponse.trim().isEmpty()) {
            return "(Respuesta vacía del servidor KDF)";
        }
        try {
            JSONObject json = new JSONObject(rawResponse);
            if (json.has("response")) return json.optString("response");
            if (json.has("reply")) return json.optString("reply");
            if (json.has("message")) return json.optString("message");
            if (json.has("text")) return json.optString("text");
            if (json.has("output")) return json.optString("output");
            if (json.has("content")) return json.optString("content");
            return json.toString(2);
        } catch (JSONException ignored) {
            return rawResponse.trim();
        }
    }

    private JSONArray buildHistoryPairsJsonArray() {
        JSONArray array = new JSONArray();
        String pendingUser = null;
        for (int i = 0; i < chatHistory.size(); i++) {
            ChatTurn turn = chatHistory.get(i);
            if ("user".equals(turn.role)) {
                pendingUser = turn.text;
            } else if ("bot".equals(turn.role) && pendingUser != null) {
                try {
                    JSONObject pair = new JSONObject();
                    pair.put("user", pendingUser);
                    pair.put("bot", turn.text);
                    array.put(pair);
                } catch (JSONException ignored) {
                }
                pendingUser = null;
            }
        }
        return array;
    }

    private void openUniversalFilePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        String[] mimeTypes = new String[]{
                "image/*",
                "video/*",
                "audio/*",
                "application/pdf",
                "text/*",
                "application/json",
                "application/javascript",
                "application/octet-stream"
        };
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        try {
            startActivityForResult(Intent.createChooser(intent, "Seleccionar archivo para KDF Nexus"), REQ_PICK_FILE);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No se encontró selector de archivos en el sistema", Toast.LENGTH_SHORT).show();
        }
    }

    private void handlePickedFileUri(final Uri uri) {
        if (uri == null) return;
        networkExecutor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    ContentResolver resolver = getContentResolver();
                    String fileName = queryFileName(resolver, uri);
                    String mimeType = resolver.getType(uri);
                    if (mimeType == null || mimeType.trim().isEmpty()) {
                        mimeType = guessMimeTypeFromName(fileName);
                    }

                    byte[] bytes = readBytesFromUri(resolver, uri);
                    final long size = bytes.length;
                    final String base64Encoded = Base64.encodeToString(bytes, Base64.NO_WRAP);
                    final String finalName = fileName;
                    final String finalMime = mimeType;

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            currentAttachment = new AttachedFile(finalName, finalMime, base64Encoded, size);
                            filePreviewBar.setVisibility(View.VISIBLE);
                            tvFilePreviewInfo.setText("📎 " + finalName + " (" + formatFileSize(size) + " • " + finalMime + ")");
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(MainActivity.this, "Error al codificar archivo: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        });
    }

    private void clearAttachment() {
        currentAttachment = null;
        filePreviewBar.setVisibility(View.GONE);
        tvFilePreviewInfo.setText("");
    }

    private String queryFileName(ContentResolver resolver, Uri uri) {
        String result = null;
        if ("content".equals(uri.getScheme())) {
            Cursor cursor = null;
            try {
                cursor = resolver.query(uri, null, null, null, null);
                if (cursor != null && cursor.moveToFirst()) {
                    int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0) {
                        result = cursor.getString(idx);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (cursor != null) cursor.close();
            }
        }
        if (result == null) {
            result = uri.getLastPathSegment();
            if (result == null) result = "adjunto_kdf.bin";
        }
        return result;
    }

    private String guessMimeTypeFromName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot >= 0 && dot < fileName.length() - 1) {
            String ext = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            if (mime != null) return mime;
        }
        return "application/octet-stream";
    }

    private byte[] readBytesFromUri(ContentResolver resolver, Uri uri) throws IOException {
        InputStream is = resolver.openInputStream(uri);
        if (is == null) throw new IOException("No se pudo abrir el flujo del archivo");
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] data = new byte[8192];
            int nRead;
            while ((nRead = is.read(data, 0, data.length)) != -1) {
                buffer.write(data, 0, nRead);
            }
            buffer.flush();
            return buffer.toByteArray();
        } finally {
            is.close();
        }
    }

    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        return String.format(Locale.US, "%.2f MB", mb);
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS && ttsEngine != null) {
            Locale locMx = new Locale("es", "MX");
            int res = ttsEngine.setLanguage(locMx);
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                ttsEngine.setLanguage(new Locale("es"));
            }
            isTtsReady = true;
        }
    }

    private void speakCleanText(String rawText) {
        if (!isTtsReady || ttsEngine == null) {
            Toast.makeText(this, "Motor TTS en español no disponible aún", Toast.LENGTH_SHORT).show();
            return;
        }
        if (ttsEngine.isSpeaking()) {
            ttsEngine.stop();
            return;
        }
        String clean = cleanTextForSpeech(rawText);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            ttsEngine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "kdf_tts_" + System.currentTimeMillis());
        } else {
            ttsEngine.speak(clean, TextToSpeech.QUEUE_FLUSH, null);
        }
    }

    public static String cleanTextForSpeech(String text) {
        if (text == null) return "";
        return text
                .replaceAll("https?://\\S+", " enlace ")
                .replaceAll("[*#_`~>|]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private void startVoiceRecognition() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla ahora para KDF Nexus (es-MX)...");
        try {
            startActivityForResult(intent, REQ_SPEECH_INPUT);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Reconocimiento de voz no instalado en este dispositivo", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null) return;

        if (requestCode == REQ_PICK_FILE) {
            Uri uri = data.getData();
            handlePickedFileUri(uri);
        } else if (requestCode == REQ_SPEECH_INPUT) {
            ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (matches != null && !matches.isEmpty()) {
                String spokenText = matches.get(0);
                String current = etPromptInput.getText().toString().trim();
                etPromptInput.setText(current.isEmpty() ? spokenText : current + " " + spokenText);
                etPromptInput.setSelection(etPromptInput.getText().length());
            }
        }
    }

    private void addMessageBubbleToUI(final ChatTurn turn) {
        boolean isUser = "user".equals(turn.role);

        LinearLayout rowWrapper = new LinearLayout(this);
        rowWrapper.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        rowParams.bottomMargin = dpToPx(12);
        rowWrapper.setLayoutParams(rowParams);
        rowWrapper.setGravity(isUser ? Gravity.END : Gravity.START);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(isUser ? R.drawable.bg_user_bubble_3d : R.drawable.bg_bot_bubble_3d);
        int padH = dpToPx(14);
        int padV = dpToPx(12);
        card.setPadding(padH, padV, padH, padV);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        if (isUser) {
            cardParams.leftMargin = dpToPx(44);
        } else {
            cardParams.rightMargin = dpToPx(28);
        }
        card.setLayoutParams(cardParams);

        TextView tvRoleHeader = new TextView(this);
        tvRoleHeader.setText((isUser ? "OPERADOR // " : "KDF NEXUS // ") + turn.timestamp);
        tvRoleHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        tvRoleHeader.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvRoleHeader.setTextColor(isUser ? Color.parseColor("#FFD700") : Color.parseColor("#00E5FF"));
        card.addView(tvRoleHeader);

        if (turn.fileName != null && !turn.fileName.isEmpty()) {
            TextView tvBadge = new TextView(this);
            tvBadge.setText("📎 " + turn.fileName + " (" + formatFileSize(turn.fileSize) + ")");
            tvBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tvBadge.setTextColor(Color.parseColor("#FFD700"));
            tvBadge.setPadding(0, dpToPx(4), 0, dpToPx(2));
            card.addView(tvBadge);
        }

        TextView tvBody = new TextView(this);
        tvBody.setText(turn.text);
        tvBody.setTextColor(Color.WHITE);
        tvBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvBody.setLineSpacing(dpToPx(2), 1.05f);
        tvBody.setTextIsSelectable(true);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        bodyParams.topMargin = dpToPx(6);
        tvBody.setLayoutParams(bodyParams);
        card.addView(tvBody);

        if (!isUser) {
            LinearLayout actionRow = new LinearLayout(this);
            actionRow.setOrientation(LinearLayout.HORIZONTAL);
            actionRow.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams actionRowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            actionRowParams.topMargin = dpToPx(10);
            actionRow.setLayoutParams(actionRowParams);

            Button btnAudio = createActionChipButton("🔊 Audio", Color.parseColor("#00E5FF"));
            btnAudio.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrateShort();
                    speakCleanText(turn.text);
                }
            });

            Button btnCopy = createActionChipButton("📋 Copiar", Color.parseColor("#FFD700"));
            btnCopy.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrateShort();
                    copyTextToClipboard(turn.text);
                }
            });

            Button btnShare = createActionChipButton("📤", Color.WHITE);
            btnShare.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrateShort();
                    shareSingleMessage(turn.text);
                }
            });

            actionRow.addView(btnAudio);
            actionRow.addView(btnCopy);
            actionRow.addView(btnShare);
            card.addView(actionRow);
        }

        rowWrapper.addView(card);
        messagesContainer.addView(rowWrapper);

        chatScrollView.post(new Runnable() {
            @Override
            public void run() {
                chatScrollView.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    private Button createActionChipButton(String text, int textColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setTextColor(textColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        btn.setBackgroundResource(R.drawable.bg_action_chip_cyber);
        int padH = dpToPx(10);
        int padV = dpToPx(4);
        btn.setPadding(padH, padV, padH, padV);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dpToPx(32)
        );
        lp.rightMargin = dpToPx(8);
        btn.setLayoutParams(lp);
        return btn;
    }

    private void copyTextToClipboard(String text) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            ClipData clip = ClipData.newPlainText("Respuesta KDF Nexus", text);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, R.string.toast_copied, Toast.LENGTH_SHORT).show();
        }
    }

    private void shareSingleMessage(String text) {
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_SUBJECT, "Respuesta de KDF Nexus");
        sendIntent.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(sendIntent, "Compartir respuesta KDF Nexus"));
    }

    private void exportFullConversation() {
        if (chatHistory.isEmpty()) {
            Toast.makeText(this, "No hay mensajes para exportar", Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("=== TRANSCRIPCIÓN KDF NEXUS ===\n");
        sb.append("Nodo Activo: ").append(activeNodeLabel).append("\n\n");
        for (int i = 0; i < chatHistory.size(); i++) {
            ChatTurn turn = chatHistory.get(i);
            String speaker = "user".equals(turn.role) ? "[OPERADOR]" : "[KDF NEXUS]";
            sb.append(speaker).append(" (").append(turn.timestamp).append("):\n");
            if (turn.fileName != null && !turn.fileName.isEmpty()) {
                sb.append("Adjunto: ").append(turn.fileName).append("\n");
            }
            sb.append(turn.text).append("\n\n-------------------------------\n\n");
        }
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_SUBJECT, "Transcripción Completa KDF Nexus");
        sendIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(sendIntent, "Exportar Conversación KDF Nexus"));
    }

    private void saveChatHistoryToPrefs() {
        JSONArray array = new JSONArray();
        for (int i = 0; i < chatHistory.size(); i++) {
            ChatTurn turn = chatHistory.get(i);
            try {
                JSONObject obj = new JSONObject();
                obj.put("role", turn.role);
                obj.put("text", turn.text);
                obj.put("fileName", turn.fileName != null ? turn.fileName : "");
                obj.put("fileSize", turn.fileSize);
                obj.put("timestamp", turn.timestamp);
                array.put(obj);
            } catch (JSONException ignored) {
            }
        }
        prefs.edit().putString(KEY_CHAT_HISTORY, array.toString()).apply();
    }

    private void loadChatHistoryFromPrefs() {
        chatHistory.clear();
        messagesContainer.removeAllViews();

        String rawJson = prefs.getString(KEY_CHAT_HISTORY, "");
        if (rawJson != null && !rawJson.trim().isEmpty()) {
            try {
                JSONArray array = new JSONArray(rawJson);
                for (int i = 0; i < array.length(); i++) {
                    JSONObject obj = array.getJSONObject(i);
                    ChatTurn turn = new ChatTurn(
                            obj.optString("role", "bot"),
                            obj.optString("text", ""),
                            obj.optString("fileName", ""),
                            obj.optLong("fileSize", 0L),
                            obj.optString("timestamp", currentTimestamp())
                    );
                    chatHistory.add(turn);
                    addMessageBubbleToUI(turn);
                }
            } catch (JSONException ignored) {
            }
        }

        if (chatHistory.isEmpty()) {
            ChatTurn welcome = new ChatTurn(
                    "bot",
                    getString(R.string.welcome_bot_message),
                    null,
                    0L,
                    currentTimestamp()
            );
            chatHistory.add(welcome);
            addMessageBubbleToUI(welcome);
            saveChatHistoryToPrefs();
        }
    }

    private void showNewChatConfirmDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_new_chat_title)
                .setMessage(R.string.dialog_new_chat_msg)
                .setPositiveButton(R.string.dialog_confirm_clear, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (ttsEngine != null) {
                            ttsEngine.stop();
                        }
                        prefs.edit().remove(KEY_CHAT_HISTORY).apply();
                        loadChatHistoryFromPrefs();
                        Toast.makeText(MainActivity.this, R.string.toast_chat_cleared, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private String readStreamToString(InputStream is) throws IOException {
        if (is == null) return "";
        BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        try {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        } finally {
            reader.close();
        }
    }

    private String currentTimestamp() {
        return new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void vibrateShort() {
        try {
            Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                vib.vibrate(25);
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        if (ttsEngine != null) {
            ttsEngine.stop();
            ttsEngine.shutdown();
        }
        networkExecutor.shutdownNow();
        super.onDestroy();
    }
}
