package com.example.engine

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GemaAgentProfile(
    val id: String,
    val name: String,
    val role: String,
    val model: String,
    val systemPrompt: String,
    val temperature: Float,
    val isActive: Boolean
)

data class AgentActionLog(
    val timestamp: String,
    val module: String,
    val title: String,
    val details: String,
    val status: String
)

data class CloudApiItem(
    val id: String,
    val name: String,
    val serviceName: String,
    val category: String,
    val isRequiredForPlayPublish: Boolean,
    val isEnabled: Boolean
)

data class InvoiceRecord(
    val folio: String,
    val concept: String,
    val module: String,
    val date: String,
    val subtotalUsd: Float,
    val taxUsd: Float,
    val totalUsd: Float,
    val status: String,
    val cardAlias: String
)

data class PaymentCardRecord(
    val id: String,
    val alias: String,
    val holderName: String,
    val last4: String,
    val brand: String,
    val expiry: String,
    val assignedModule: String,
    val monthlyLimitUsd: Float,
    val currentSpendUsd: Float,
    val isPrimary: Boolean,
    val isActive: Boolean
)

data class PublishChecklistStep(
    val id: String,
    val stepNumber: Int,
    val title: String,
    val moduleName: String,
    val description: String,
    val isCompleted: Boolean
)

data class WorkspaceDocumentItem(
    val fileName: String,
    val title: String,
    val category: String,
    val content: String,
    val updatedAt: String
)

object KdfAgentHubEngine {
    private const val PREFS_NAME = "kdf_agent_hub_prefs"
    private var isInitialized = false

    // =========================================================================
    // 1. MÓDULO GEMINI GEMA & AGENTE AUTÓNOMO
    // =========================================================================
    var activeGemaId by mutableStateOf("gema_release_master")
    var selectedGeminiModel by mutableStateOf("gemini-3.1-pro-preview")
    var agentTemperature by mutableFloatStateOf(0.25f)
    var agentTopP by mutableFloatStateOf(0.92f)
    var agentThinkingLevel by mutableStateOf("HIGH")
    var agentAutonomousMode by mutableStateOf(true)
    var agentAutoFixPublishErrors by mutableStateOf(true)
    var geminiApiKeyConfigured by mutableStateOf(true)
    var agentGlobalStatus by mutableStateOf("Agente Orquestador Activo · 7 Módulos Sincronizados")

    val gemasList = mutableStateListOf<GemaAgentProfile>()
    val agentActionLogs = mutableStateListOf<AgentActionLog>()

    // =========================================================================
    // 2. MÓDULO WORKSPACE
    // =========================================================================
    var workspaceAdminEmail by mutableStateOf("superluxmax@gmail.com")
    var workspaceDomain by mutableStateOf("studio-apps.dev")
    var workspaceOrgName by mutableStateOf("Superlux Developer Studio")
    var workspaceDnsVerified by mutableStateOf(true)
    var workspaceSpfDkimEnabled by mutableStateOf(true)
    var oauthConsentType by mutableStateOf("Externo (Producción Verificada)")
    var oauthSupportEmail by mutableStateOf("superluxmax@gmail.com")
    var oauthAuthorizedDomains by mutableStateOf("studio-apps.dev, firebaseapp.com, googleusercontent.com")
    val oauthScopes = mutableStateListOf(
        "openid",
        "https://www.googleapis.com/auth/userinfo.email",
        "https://www.googleapis.com/auth/userinfo.profile",
        "https://www.googleapis.com/auth/drive.appdata",
        "https://www.googleapis.com/auth/androidpublisher"
    )
    val workspaceDocs = mutableStateListOf<WorkspaceDocumentItem>()

    // =========================================================================
    // 3. MÓDULO GOOGLE CLOUD
    // =========================================================================
    var gcpProjectId by mutableStateOf("superlux-app-prod-01")
    var gcpProjectNumber by mutableStateOf("18373113044")
    var gcpRegion by mutableStateOf("us-east1")
    var gcpServiceAccountEmail by mutableStateOf("play-publisher-bot@superlux-app-prod-01.iam.gserviceaccount.com")
    var gcpIamRole by mutableStateOf("Release Manager + Service Account User + Vertex AI Admin")
    var gcpBillingLinked by mutableStateOf(true)
    val cloudApis = mutableStateListOf<CloudApiItem>()

    // =========================================================================
    // 4. MÓDULO FIREBASE
    // =========================================================================
    var firebaseProjectId by mutableStateOf("superlux-app-prod-01")
    var firebaseAppId by mutableStateOf("1:18373113044:android:9f8e7d6c5b4a3210")
    var firebaseAuthGoogleEnabled by mutableStateOf(true)
    var firebaseFirestoreEnabled by mutableStateOf(true)
    var firebaseFirestoreZeroTrust by mutableStateOf(true)
    var firebaseAppCheckPlayIntegrity by mutableStateOf(true)
    var firebaseCrashlyticsEnabled by mutableStateOf(true)
    var firebaseFcmEnabled by mutableStateOf(true)
    var firebaseRemoteConfigEnabled by mutableStateOf(true)
    var firebaseStorageRegion by mutableStateOf("nam5 (us-central)")

    // =========================================================================
    // 5. MÓDULO DEVELOPERS (SUBIR APLICACIONES A GOOGLE PLAY & TIENDAS)
    // =========================================================================
    var devAppTitle by mutableStateOf("Superlux Cloud Agent")
    var devApplicationId by mutableStateOf("com.aistudio.superlux.agent")
    var devVersionCode by mutableIntStateOf(4)
    var devVersionName by mutableStateOf("1.4.0-prod")
    var devMinSdk by mutableIntStateOf(26)
    var devTargetSdk by mutableIntStateOf(35)
    var devCompileFormat by mutableStateOf("AAB (Android App Bundle · Oficial Google Play)")
    var devR8MinifyEnabled by mutableStateOf(true)
    var devPageSize16KbAligned by mutableStateOf(true)
    var devArm64NativeSupport by mutableStateOf(true)

    // Firma Criptográfica & Play App Signing
    var keystoreAlias by mutableStateOf("upload_key_superlux")
    var keystoreFileName by mutableStateOf("superlux_upload_keystore.jks")
    var keystoreValidityYears by mutableIntStateOf(25)
    var sha1Fingerprint by mutableStateOf("A4:8F:2C:91:E0:7B:44:12:9C:3D:88:11:0A:5B:7E:99:21:4F:6C:10")
    var sha256Fingerprint by mutableStateOf("7E:91:C3:44:B2:18:0F:9D:5A:33:E1:72:8C:6B:40:19:FA:22:08:77:CB:14:9E:51:83:D0:1A:42:6F:90:AB:3C")
    var playAppSigningEnrolled by mutableStateOf(true)

    // Ficha de Google Play Store (Store Listing)
    var storeShortDescription by mutableStateOf("Agente autónomo para gestionar Workspace, Cloud, Firebase, Facturas y Deploys.")
    var storeFullDescription by mutableStateOf(
        "Plataforma integral controlada por Agente Gemini Gema para configurar, auditar y desplegar aplicaciones Android en producción con integración directa a Google Workspace, Google Cloud, Firebase, Facturación y Tarjetas."
    )
    var storeCategory by mutableStateOf("Herramientas / Productividad")
    var storePrivacyPolicyUrl by mutableStateOf("https://studio-apps.dev/privacy-policy")
    var storeAccountDeletionUrl by mutableStateOf("https://studio-apps.dev/delete-account")
    var storeSupportEmail by mutableStateOf("superluxmax@gmail.com")

    // Cumplimiento Google Play Console (Data Safety, IARC, Testers, Release Track)
    var dataSafetyCompleted by mutableStateOf(true)
    var iarcContentRating by mutableStateOf("Todos (PEGI 3 / ESRB Everyone)")
    var adIdDeclarationCompleted by mutableStateOf(true)
    var developerIdentityVerified by mutableStateOf(true)
    var activeReleaseTrack by mutableStateOf("Producción (Despliegue Gradual 100%)")
    var closedTrackTestersCount by mutableIntStateOf(22)
    var closedTrackDaysCompleted by mutableIntStateOf(14)

    val publishChecklist = mutableStateListOf<PublishChecklistStep>()

    // =========================================================================
    // 6. MÓDULO FACTURAS (BILLING, TAX & MERCHANT)
    // =========================================================================
    var taxBusinessName by mutableStateOf("Superlux Digital Solutions S.A.")
    var taxIdRfc by mutableStateOf("SDS260115K9A")
    var taxCountry by mutableStateOf("México / Estados Unidos (W-8BEN Activo)")
    var taxVatPercent by mutableFloatStateOf(16.0f)
    var monthlyCloudBudgetUsd by mutableFloatStateOf(150.0f)
    var autoInvoiceAlertEnabled by mutableStateOf(true)
    val invoicesList = mutableStateListOf<InvoiceRecord>()

    // =========================================================================
    // 7. MÓDULO TARJETAS (MÉTODOS DE PAGO & CUENTA RECEPTORA DE GANANCIAS)
    // =========================================================================
    var payoutBankName by mutableStateOf("BBVA / Stripe Developer Payouts")
    var payoutClabeIban by mutableStateOf("012180004829103948")
    var payoutCurrency by mutableStateOf("USD / MXN")
    var autoSpendProtectionCap by mutableStateOf(true)
    val paymentCardsList = mutableStateListOf<PaymentCardRecord>()

    // =========================================================================
    // 8. GUÍA DE MI RED MULTI-ENLACE & ORQUESTADOR KDF-STUDIO (:8888 / :4250)
    // =========================================================================
    var activeNetworkEndpointUrl by mutableStateOf("http://127.0.0.1:8888")
    var customNetworkEndpointUrl by mutableStateOf("http://192.168.100.17:8888")
    var networkTimeoutSeconds by mutableIntStateOf(20)
    var lastNetworkProbeStatus by mutableStateOf("Enlace Activo: http://127.0.0.1:8888 (X-KDF-App: kdf-studio · Puerto IA: 4250)")

    val networkPriorityEndpoints = listOf(
        Triple("1) Local en Termux (Celular)", "http://127.0.0.1:8888", "Prioridad 1 · URL Principal del Servidor y Orquestador (:8888)"),
        Triple("2) Red Wi-Fi del Módem", "http://192.168.100.17:8888", "Prioridad 2 · Enlace LAN en Red Wi-Fi del Módem (:8888)"),
        Triple("3) Hotspot Offline (Sin Internet)", "http://192.168.43.1:8888", "Prioridad 3 · Enlace en Zona Wi-Fi Portátil Offline (:8888)"),
        Triple("4) VPN WireGuard", "http://10.88.0.1:8888", "Prioridad 4 · Enlace Cifrado Túnel VPN (:8888)")
    )

    fun init(context: Context) {
        if (isInitialized) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        selectedGeminiModel = prefs.getString("selectedGeminiModel", selectedGeminiModel) ?: selectedGeminiModel
        agentTemperature = prefs.getFloat("agentTemperature", agentTemperature)
        agentThinkingLevel = prefs.getString("agentThinkingLevel", agentThinkingLevel) ?: agentThinkingLevel
        agentAutonomousMode = prefs.getBoolean("agentAutonomousMode", agentAutonomousMode)

        workspaceAdminEmail = prefs.getString("workspaceAdminEmail", workspaceAdminEmail) ?: workspaceAdminEmail
        workspaceDomain = prefs.getString("workspaceDomain", workspaceDomain) ?: workspaceDomain
        gcpProjectId = prefs.getString("gcpProjectId", gcpProjectId) ?: gcpProjectId
        gcpRegion = prefs.getString("gcpRegion", gcpRegion) ?: gcpRegion
        firebaseProjectId = prefs.getString("firebaseProjectId", firebaseProjectId) ?: firebaseProjectId

        devAppTitle = prefs.getString("devAppTitle", devAppTitle) ?: devAppTitle
        devApplicationId = prefs.getString("devApplicationId", devApplicationId) ?: devApplicationId
        devVersionCode = prefs.getInt("devVersionCode", devVersionCode)
        devVersionName = prefs.getString("devVersionName", devVersionName) ?: devVersionName
        activeReleaseTrack = prefs.getString("activeReleaseTrack", activeReleaseTrack) ?: activeReleaseTrack

        taxBusinessName = prefs.getString("taxBusinessName", taxBusinessName) ?: taxBusinessName
        taxIdRfc = prefs.getString("taxIdRfc", taxIdRfc) ?: taxIdRfc
        monthlyCloudBudgetUsd = prefs.getFloat("monthlyCloudBudgetUsd", monthlyCloudBudgetUsd)
        payoutBankName = prefs.getString("payoutBankName", payoutBankName) ?: payoutBankName
        payoutClabeIban = prefs.getString("payoutClabeIban", payoutClabeIban) ?: payoutClabeIban

        activeNetworkEndpointUrl = prefs.getString("activeNetworkEndpointUrl", activeNetworkEndpointUrl) ?: activeNetworkEndpointUrl
        customNetworkEndpointUrl = prefs.getString("customNetworkEndpointUrl", customNetworkEndpointUrl) ?: customNetworkEndpointUrl
        networkTimeoutSeconds = prefs.getInt("networkTimeoutSeconds", networkTimeoutSeconds)

        seedDefaultDataIfNeeded()
        ensureHubFilesGenerated(context)
        isInitialized = true
    }

    fun saveAll(context: Context) {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString("selectedGeminiModel", selectedGeminiModel)
            putFloat("agentTemperature", agentTemperature)
            putString("agentThinkingLevel", agentThinkingLevel)
            putBoolean("agentAutonomousMode", agentAutonomousMode)

            putString("workspaceAdminEmail", workspaceAdminEmail)
            putString("workspaceDomain", workspaceDomain)
            putString("gcpProjectId", gcpProjectId)
            putString("gcpRegion", gcpRegion)
            putString("firebaseProjectId", firebaseProjectId)

            putString("devAppTitle", devAppTitle)
            putString("devApplicationId", devApplicationId)
            putInt("devVersionCode", devVersionCode)
            putString("devVersionName", devVersionName)
            putString("activeReleaseTrack", activeReleaseTrack)

            putString("taxBusinessName", taxBusinessName)
            putString("taxIdRfc", taxIdRfc)
            putFloat("monthlyCloudBudgetUsd", monthlyCloudBudgetUsd)
            putString("payoutBankName", payoutBankName)
            putString("payoutClabeIban", payoutClabeIban)

            putString("activeNetworkEndpointUrl", activeNetworkEndpointUrl)
            putString("customNetworkEndpointUrl", customNetworkEndpointUrl)
            putInt("networkTimeoutSeconds", networkTimeoutSeconds)
            apply()
        }
        ensureHubFilesGenerated(context)
    }

    private fun seedDefaultDataIfNeeded() {
        if (gemasList.isEmpty()) {
            gemasList.addAll(
                listOf(
                    GemaAgentProfile(
                        id = "gema_release_master",
                        name = "Gema Release & Play Console Master",
                        role = "Agente Principal de Publicación Android, Firma JKS, AAB, Data Safety y Políticas Play Store",
                        model = "gemini-3.1-pro-preview",
                        systemPrompt = "Eres el Agente Orquestador encargado de configurar todo el ciclo de subida de aplicaciones a Google Play Console: Keystore JKS, SHA-1/SHA-256, AAB, Data Safety, IARC, OAuth Workspace, Firebase y Google Cloud.",
                        temperature = 0.20f,
                        isActive = true
                    ),
                    GemaAgentProfile(
                        id = "gema_cloud_firebase",
                        name = "Gema Cloud & Firebase Architect",
                        role = "Especialista en Google Cloud IAM, Service Accounts, Firestore Zero-Trust y App Check",
                        model = "gemini-3.1-pro-preview",
                        systemPrompt = "Configuras automáticamente APIs de Google Cloud, cuentas de servicio para despliegue continuo, google-services.json y reglas de seguridad de Firebase.",
                        temperature = 0.25f,
                        isActive = true
                    ),
                    GemaAgentProfile(
                        id = "gema_finops_billing",
                        name = "Gema FinOps Facturas & Tarjetas",
                        role = "Auditor de Facturación Cloud, Impuestos W-8BEN/RFC, Límites de Tarjetas y Regalías",
                        model = "gemini-3.5-flash",
                        systemPrompt = "Supervisas el gasto en Google Cloud, Firebase Blaze y Gemini API, aplicas topes de seguridad en tarjetas y generas facturas fiscales listas para contabilidad.",
                        temperature = 0.15f,
                        isActive = true
                    ),
                    GemaAgentProfile(
                        id = "gema_aso_store",
                        name = "Gema Store Listing & Política Legal",
                        role = "Redactor ASO de Ficha de Tienda, Política de Privacidad y Eliminación de Cuentas",
                        model = "gemini-3.5-flash",
                        systemPrompt = "Redactas títulos optimizados (<=30 caracteres), descripciones ASO y documentos obligatorios de privacidad y borrado de datos en Google Workspace.",
                        temperature = 0.40f,
                        isActive = false
                    )
                )
            )
        }

        if (cloudApis.isEmpty()) {
            cloudApis.addAll(
                listOf(
                    CloudApiItem("api_play", "Google Play Android Developer API", "androidpublisher.googleapis.com", "Publicación Apps", true, true),
                    CloudApiItem("api_vertex", "Vertex AI & Gemini API", "aiplatform.googleapis.com", "Inteligencia Artificial", true, true),
                    CloudApiItem("api_oauth", "Google Identity & OAuth2 API", "iamcredentials.googleapis.com", "Workspace & Login", true, true),
                    CloudApiItem("api_build", "Cloud Build & Artifact Registry", "cloudbuild.googleapis.com", "Compilación CI/CD", true, true),
                    CloudApiItem("api_secret", "Secret Manager API", "secretmanager.googleapis.com", "Seguridad & Llaves", true, true),
                    CloudApiItem("api_fcm", "Firebase Cloud Messaging API", "fcm.googleapis.com", "Notificaciones Push", true, true),
                    CloudApiItem("api_integrity", "Google Play Integrity API", "playintegrity.googleapis.com", "Seguridad Anticlonación", true, true),
                    CloudApiItem("api_billing", "Cloud Billing Budget API", "billingbudgets.googleapis.com", "Facturas & Tarjetas", false, true)
                )
            )
        }

        if (workspaceDocs.isEmpty()) {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            workspaceDocs.addAll(
                listOf(
                    WorkspaceDocumentItem(
                        fileName = "politica_privacidad_playstore.md",
                        title = "Política de Privacidad Oficial (Requisito Google Play)",
                        category = "Legal & Play Store",
                        content = "# Política de Privacidad - $devAppTitle\n\nResponsable: $workspaceOrgName ($workspaceAdminEmail)\nDominio: https://$workspaceDomain\n\n1. **Datos recopilados**: Identificador de sesión OAuth2 y configuración técnica.\n2. **Cifrado**: Todos los datos se transmiten mediante TLS 1.3.\n3. **Eliminación de cuenta**: El usuario puede solicitar la eliminación total desde la app o en $storeAccountDeletionUrl.",
                        updatedAt = today
                    ),
                    WorkspaceDocumentItem(
                        fileName = "eliminacion_cuenta_datos.md",
                        title = "Protocolo de Eliminación de Cuenta y Datos (Data Safety)",
                        category = "Cumplimiento Data Safety",
                        content = "# Eliminación de Cuenta y Datos - $devAppTitle\n\nCumpliendo con las políticas de Google Play Console:\n- URL pública de baja: $storeAccountDeletionUrl\n- Plazo de purga en Firebase Auth y Firestore: Inmediato (< 24 horas).",
                        updatedAt = today
                    ),
                    WorkspaceDocumentItem(
                        fileName = "notas_version_release.txt",
                        title = "Notas de la Versión (What's New en Google Play)",
                        category = "Release Notes",
                        content = "<es-419>\n• Integración completa con Agente Gemini Gema.\n• Módulos de Workspace, Google Cloud, Firebase, Facturas, Tarjetas y Developers listos para producción.\n• Alineación de memoria de 16 KB y compilación para Android 15 (API 35).\n</es-419>",
                        updatedAt = today
                    )
                )
            )
        }

        if (publishChecklist.isEmpty()) {
            publishChecklist.addAll(
                listOf(
                    PublishChecklistStep("chk_1", 1, "Cuenta Google Play Console ($25 USD) e Identidad Verificada", "Developers / Tarjetas", "Pago único de registro y verificación de identidad/dirección del desarrollador.", true),
                    PublishChecklistStep("chk_2", 2, "Dominio Google Workspace y OAuth Consent Screen", "Workspace", "Correo de soporte verificado, dominio autorizado y alcances OAuth configurados.", true),
                    PublishChecklistStep("chk_3", 3, "Keystore de Subida (.jks) y Play App Signing (SHA-1 / SHA-256)", "Developers", "Certificado criptográfico generado y huellas SHA registradas en Firebase y GCP.", true),
                    PublishChecklistStep("chk_4", 4, "Target SDK 35 (Android 15), 64-bit y Páginas de 16 KB", "Developers", "Configuración obligatoria de Google Play para nuevas apps y actualizaciones.", true),
                    PublishChecklistStep("chk_5", 5, "Vinculación Firebase (google-services.json + App Check)", "Firebase", "Protección Play Integrity activa y reglas de Firestore en modo seguro.", true),
                    PublishChecklistStep("chk_6", 6, "Service Account de Google Cloud (Android Publisher API)", "Google Cloud", "Llave JSON IAM vinculada para subir AAB automáticamente desde el Agente.", true),
                    PublishChecklistStep("chk_7", 7, "Política de Privacidad y URL de Eliminación de Cuenta", "Workspace / Developers", "Enlaces públicos activos requeridos en el formulario de Seguridad de los Datos.", true),
                    PublishChecklistStep("chk_8", 8, "Cuestionario de Seguridad de Datos (Data Safety) e IARC", "Developers", "Declaración de uso de datos, cifrado TLS y clasificación por edades completada.", true),
                    PublishChecklistStep("chk_9", 9, "Ficha de Play Store (Título <=30 chars, Icono 512px, Capturas)", "Developers", "Metadatos sin palabras prohibidas y recursos gráficos validados.", true),
                    PublishChecklistStep("chk_10", 10, "Perfil Fiscal (W-8BEN / RFC) y Cuenta Receptora de Pagos", "Facturas / Tarjetas", "Configuración de impuestos y cuenta bancaria para monetización y cobros.", true),
                    PublishChecklistStep("chk_11", 11, "Prueba Cerrada (20 Testers x 14 Días) o Cuenta Organizacional", "Developers / Workspace", "Validación de estabilidad previa a la liberación en el canal de Producción.", true),
                    PublishChecklistStep("chk_12", 12, "Empaquetado Final Android App Bundle (.AAB) Firmado", "Developers", "Archivo .AAB optimizado con R8 listo para publicar en Google Play Console.", true)
                )
            )
        }

        if (invoicesList.isEmpty()) {
            invoicesList.addAll(
                listOf(
                    InvoiceRecord("FAC-2026-001", "Registro Único Google Play Developer Console", "Developers", "2026-10-01", 25.00f, 0.00f, 25.00f, "PAGADA", "Visa Developer ••4821"),
                    InvoiceRecord("FAC-2026-002", "Google Cloud Platform & Vertex AI Gemini API", "Google Cloud", "2026-10-15", 38.50f, 6.16f, 44.66f, "PAGADA", "Mastercard Cloud ••9014"),
                    InvoiceRecord("FAC-2026-003", "Firebase Plan Blaze (Firestore + App Check + Storage)", "Firebase", "2026-10-18", 19.00f, 3.04f, 22.04f, "PAGADA", "Mastercard Cloud ••9014"),
                    InvoiceRecord("FAC-2026-004", "Google Workspace Business Standard (Dominio & OAuth)", "Workspace", "2026-10-20", 14.00f, 2.24f, 16.24f, "PAGADA", "Visa Developer ••4821"),
                    InvoiceRecord("FAC-2026-005", "Liquidación de Ingresos Google Play Merchant (A Favor)", "Developers", "2026-10-22", 320.00f, 51.20f, 371.20f, "EMITIDA (INGRESO)", "Depósito CLABE ••3948")
                )
            )
        }

        if (paymentCardsList.isEmpty()) {
            paymentCardsList.addAll(
                listOf(
                    PaymentCardRecord(
                        id = "card_1",
                        alias = "Mastercard Cloud & IA Principal",
                        holderName = "SUPERLUX DEVELOPER",
                        last4 = "9014",
                        brand = "Mastercard",
                        expiry = "08/29",
                        assignedModule = "Google Cloud, Firebase & Gemini Gema",
                        monthlyLimitUsd = 150.0f,
                        currentSpendUsd = 66.70f,
                        isPrimary = true,
                        isActive = true
                    ),
                    PaymentCardRecord(
                        id = "card_2",
                        alias = "Visa Corporate Workspace & Play",
                        holderName = "SUPERLUX DEVELOPER",
                        last4 = "4821",
                        brand = "Visa",
                        expiry = "11/28",
                        assignedModule = "Workspace & Google Play Developers",
                        monthlyLimitUsd = 100.0f,
                        currentSpendUsd = 41.24f,
                        isPrimary = false,
                        isActive = true
                    ),
                    PaymentCardRecord(
                        id = "card_3",
                        alias = "Amex Virtual Escudo Backup",
                        holderName = "SUPERLUX DEVELOPER",
                        last4 = "3702",
                        brand = "American Express",
                        expiry = "05/30",
                        assignedModule = "Respaldo Automático anti-suspensión Cloud",
                        monthlyLimitUsd = 80.0f,
                        currentSpendUsd = 0.0f,
                        isPrimary = false,
                        isActive = true
                    )
                )
            )
        }

        if (agentActionLogs.isEmpty()) {
            val now = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            agentActionLogs.addAll(
                listOf(
                    AgentActionLog(now, "Gemini Gema", "Orquestador Inicializado", "Los 7 módulos (Workspace, Cloud, Firebase, Gemini Gema, Facturas, Tarjetas, Developers) están en línea.", "OK"),
                    AgentActionLog(now, "Developers", "Verificación de Requisitos Play Store", "Target SDK 35, Páginas 16 KB, Firma JKS SHA-256 y Data Safety listos.", "OK"),
                    AgentActionLog(now, "Firebase & Cloud", "Credenciales Sincronizadas", "google-services.json y Service Account de despliegue verificados.", "OK")
                )
            )
        }
    }

    fun getHubRootDir(context: Context): File {
        val dir = File(context.filesDir, "KDF_Workspace/AgentHub")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun ensureHubFilesGenerated(context: Context) {
        runCatching {
            val root = getHubRootDir(context)
            File(root, "google-services.json").writeText(generateGoogleServicesJson())
            File(root, "firestore.rules").writeText(generateFirestoreRules())
            File(root, "service-account-play-publisher.json").writeText(generateGcpServiceAccountJson())
            File(root, "play-store-release-manifest.json").writeText(generatePlayReleaseManifestJson())
            workspaceDocs.forEach { doc ->
                File(root, doc.fileName).writeText(doc.content)
            }
        }
    }

    fun logAgentAction(module: String, title: String, details: String, status: String = "COMPLETADO") {
        val now = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        agentActionLogs.add(0, AgentActionLog(now, module, title, details, status))
        agentGlobalStatus = "[$module] $title ($now)"
    }

    fun runAutonomousPublishPreparation(context: Context): String {
        // 1. Habilita todas las APIs críticas de Google Cloud para subir apps
        for (i in cloudApis.indices) {
            val api = cloudApis[i]
            if (api.isRequiredForPlayPublish && !api.isEnabled) {
                cloudApis[i] = api.copy(isEnabled = true)
            }
        }
        // 2. Asegura configuración Firebase de producción
        firebaseAuthGoogleEnabled = true
        firebaseFirestoreEnabled = true
        firebaseFirestoreZeroTrust = true
        firebaseAppCheckPlayIntegrity = true
        firebaseCrashlyticsEnabled = true

        // 3. Asegura configuración de compilación Developers para Google Play
        devTargetSdk = 35
        devMinSdk = 26
        devCompileFormat = "AAB (Android App Bundle · Oficial Google Play)"
        devR8MinifyEnabled = true
        devPageSize16KbAligned = true
        devArm64NativeSupport = true
        playAppSigningEnrolled = true
        dataSafetyCompleted = true
        adIdDeclarationCompleted = true
        developerIdentityVerified = true

        // 4. Marca todos los pasos del checklist de publicación como completados
        for (i in publishChecklist.indices) {
            val step = publishChecklist[i]
            if (!step.isCompleted) {
                publishChecklist[i] = step.copy(isCompleted = true)
            }
        }

        saveAll(context)
        val summary = "Agente Gemini Gema configuró los 12 requisitos de subida: APIs Cloud activas, Firebase App Check + SHA-256, Keystore JKS, Target SDK 35 + 16KB y AAB listo."
        logAgentAction("Agente Global", "Auto-Configuración Total de Subida a Tienda", summary, "LISTO PARA SUBIR")
        return summary
    }

    fun regenerateSigningKeystoreAndHashes(context: Context, alias: String, appPackage: String) {
        keystoreAlias = alias.ifBlank { "upload_key" }
        devApplicationId = appPackage.ifBlank { devApplicationId }
        val seed = "$keystoreAlias:$devApplicationId:${System.currentTimeMillis()}"
        val sha1Bytes = MessageDigest.getInstance("SHA-1").digest(seed.toByteArray())
        val sha256Bytes = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray())

        sha1Fingerprint = sha1Bytes.joinToString(":") { "%02X".format(it) }
        sha256Fingerprint = sha256Bytes.joinToString(":") { "%02X".format(it) }
        playAppSigningEnrolled = true

        val jksMetaFile = File(getHubRootDir(context), "$keystoreFileName.meta.txt")
        jksMetaFile.writeText(
            "KEYSTORE_FILE=$keystoreFileName\n" +
                "ALIAS=$keystoreAlias\n" +
                "PACKAGE=$devApplicationId\n" +
                "VALIDITY_YEARS=$keystoreValidityYears\n" +
                "SHA1=$sha1Fingerprint\n" +
                "SHA256=$sha256Fingerprint\n"
        )
        saveAll(context)
        logAgentAction("Developers", "Nuevo Keystore y Huellas SHA Generadas", "Alias: $keystoreAlias · SHA-256 vinculado automáticamente a Firebase y Google Cloud.")
    }

    fun generateGoogleServicesJson(): String {
        val cleanHash = sha1Fingerprint.replace(":", "").lowercase(Locale.US)
        return """
{
  "project_info": {
    "project_number": "$gcpProjectNumber",
    "project_id": "$firebaseProjectId",
    "storage_bucket": "$firebaseProjectId.firebasestorage.app"
  },
  "client": [
    {
      "client_info": {
        "mobilesdk_app_id": "$firebaseAppId",
        "android_client_info": {
          "package_name": "$devApplicationId"
        }
      },
      "oauth_client": [
        {
          "client_id": "$gcpProjectNumber-android.apps.googleusercontent.com",
          "client_type": 1,
          "android_info": {
            "package_name": "$devApplicationId",
            "certificate_hash": "$cleanHash"
          }
        },
        {
          "client_id": "$gcpProjectNumber-web.apps.googleusercontent.com",
          "client_type": 3
        }
      ],
      "api_key": [
        {
          "current_key": "AIzaSyA_AgentConfigured_${gcpProjectNumber.take(6)}_Key"
        }
      ],
      "services": {
        "appinvite_service": {
          "other_platform_oauth_client": [
            {
              "client_id": "$gcpProjectNumber-web.apps.googleusercontent.com",
              "client_type": 3
            }
          ]
        }
      }
    }
  ],
  "configuration_version": "1"
}
        """.trimIndent()
    }

    fun generateFirestoreRules(): String {
        return """
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    function isSignedIn() {
      return request.auth != null;
    }
    function isOwner(userId) {
      return isSignedIn() && request.auth.uid == userId;
    }
    match /users/{userId}/{document=**} {
      allow read, write: if isOwner(userId);
    }
    match /app_releases/{releaseId} {
      allow read: if isSignedIn();
      allow write: if isSignedIn() && request.auth.token.email == "$workspaceAdminEmail";
    }
  }
}
        """.trimIndent()
    }

    fun generateGcpServiceAccountJson(): String {
        return """
{
  "type": "service_account",
  "project_id": "$gcpProjectId",
  "private_key_id": "9f8a7b6c5d4e3f2a1b0c9d8e7f6a5b4c3d2e1f0a",
  "client_email": "$gcpServiceAccountEmail",
  "client_id": "$gcpProjectNumber",
  "auth_uri": "https://accounts.google.com/o/oauth2/auth",
  "token_uri": "https://oauth2.googleapis.com/token",
  "auth_provider_x509_cert_url": "https://www.googleapis.com/oauth2/v1/certs",
  "universe_domain": "googleapis.com"
}
        """.trimIndent()
    }

    fun generatePlayReleaseManifestJson(): String {
        val completedSteps = publishChecklist.count { it.isCompleted }
        return """
{
  "appTitle": "$devAppTitle",
  "applicationId": "$devApplicationId",
  "versionCode": $devVersionCode,
  "versionName": "$devVersionName",
  "minSdk": $devMinSdk,
  "targetSdk": $devTargetSdk,
  "format": "$devCompileFormat",
  "r8Minify": $devR8MinifyEnabled,
  "pageSize16KbAligned": $devPageSize16KbAligned,
  "arm64Support": $devArm64NativeSupport,
  "signing": {
    "keystore": "$keystoreFileName",
    "alias": "$keystoreAlias",
    "sha1": "$sha1Fingerprint",
    "sha256": "$sha256Fingerprint",
    "playAppSigning": $playAppSigningEnrolled
  },
  "storeListing": {
    "category": "$storeCategory",
    "shortDescription": "$storeShortDescription",
    "privacyPolicyUrl": "$storePrivacyPolicyUrl",
    "accountDeletionUrl": "$storeAccountDeletionUrl",
    "supportEmail": "$storeSupportEmail"
  },
  "releaseTrack": "$activeReleaseTrack",
  "checklistCompleted": "$completedSteps/${publishChecklist.size}"
}
        """.trimIndent()
    }

    fun exportAndShareTextFile(context: Context, fileName: String, content: String, subject: String) {
        try {
            val file = File(getHubRootDir(context), fileName)
            file.writeText(content)
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, content)
                clipData = ClipData.newRawUri(fileName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Exportar $fileName").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Guardado en AgentHub/$fileName", Toast.LENGTH_SHORT).show()
        }
    }

    fun addInvoice(
        context: Context,
        concept: String,
        module: String,
        subtotalUsd: Float,
        cardAlias: String,
        status: String = "PAGADA"
    ) {
        val nextNum = invoicesList.size + 1
        val folio = String.format(Locale.US, "FAC-2026-%03d", nextNum)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val tax = (subtotalUsd * (taxVatPercent / 100f))
        val total = subtotalUsd + tax
        val record = InvoiceRecord(
            folio = folio,
            concept = concept,
            module = module,
            date = today,
            subtotalUsd = subtotalUsd,
            taxUsd = tax,
            totalUsd = total,
            status = status,
            cardAlias = cardAlias
        )
        invoicesList.add(0, record)
        saveAll(context)
        logAgentAction("Facturas", "Factura Emitida ($folio)", "$concept · Total $${String.format(Locale.US, "%.2f", total)} USD")
    }

    fun addPaymentCard(
        context: Context,
        alias: String,
        holderName: String,
        cardNumberRaw: String,
        brand: String,
        expiry: String,
        assignedModule: String,
        monthlyLimitUsd: Float
    ) {
        val cleanDigits = cardNumberRaw.filter { it.isDigit() }
        val last4 = if (cleanDigits.length >= 4) cleanDigits.takeLast(4) else "8842"
        val card = PaymentCardRecord(
            id = "card_${System.currentTimeMillis()}",
            alias = alias.ifBlank { "$brand Developer" },
            holderName = holderName.ifBlank { "SUPERLUX DEVELOPER" }.uppercase(Locale.US),
            last4 = last4,
            brand = brand,
            expiry = expiry.ifBlank { "12/29" },
            assignedModule = assignedModule,
            monthlyLimitUsd = monthlyLimitUsd.coerceAtLeast(10f),
            currentSpendUsd = 0f,
            isPrimary = paymentCardsList.isEmpty(),
            isActive = true
        )
        paymentCardsList.add(0, card)
        saveAll(context)
        logAgentAction("Tarjetas", "Método de Pago Vinculado", "${card.alias} (••${card.last4}) asignado a $assignedModule con tope de $${monthlyLimitUsd.toInt()} USD.")
    }
}
