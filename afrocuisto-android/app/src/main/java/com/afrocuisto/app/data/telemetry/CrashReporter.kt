package com.afrocuisto.app.data.telemetry

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import com.afrocuisto.app.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.ConnectionSpec
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.PrintWriter
import java.io.StringWriter
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentLinkedDeque
import java.util.concurrent.TimeUnit

/**
 * Pipeline hybride Crashlytics + Supabase bug_reports :
 * - Envoie les crashs et erreurs non fatales à Firebase Crashlytics (si google-services.json est configuré).
 * - Stocke un ticket structuré en local sur crash fatal et l'envoie vers Supabase `public.bug_reports`
 *   dès le prochain démarrage (ce qui déclenche la Edge Function d'envoi email SMTP).
 */
object CrashReporter {
    private const val TAG = "AfroCuistoCrash"
    private const val PREFS_NAME = "afrocuisto_auto_bug_reporter"
    private const val KEY_PENDING = "pending_bug_tickets"
    private const val KEY_SENT_HASHES = "sent_fingerprints"
    private const val MAX_BREADCRUMBS = 10
    private const val MAX_STACK_LENGTH = 3500
    private const val DEDUP_WINDOW_MS = 24L * 60L * 60L * 1000L // 24h

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val breadcrumbs = ConcurrentLinkedDeque<String>()

    @Volatile
    private var initialized = false
    @Volatile
    private var currentScreen: String = "Démarrage"
    @Volatile
    private var userName: String = "Utilisateur AfroCuisto"
    @Volatile
    private var userEmail: String = ""
    @Volatile
    private var prefs: SharedPreferences? = null
    @Volatile
    private var crashlyticsEnabled = false

    private val httpClient = OkHttpClient.Builder()
        .connectionSpecs(listOf(ConnectionSpec.RESTRICTED_TLS, ConnectionSpec.MODERN_TLS))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    @Serializable
    private data class PendingBugTicket(
        val title: String,
        val description: String,
        val stepsToReproduce: String,
        val severity: String,
        val category: String,
        val deviceInfo: String,
        val appVersion: String,
        val userName: String,
        val userEmail: String,
        val screenName: String,
        val stackTrace: String,
        val fingerprint: String,
        val createdAtMs: Long = System.currentTimeMillis()
    )

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appContext = context.applicationContext
            prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

            // Active Firebase Crashlytics uniquement si Firebase est initialisé (google-services.json présent)
            crashlyticsEnabled = runCatching {
                val hasFirebase = FirebaseApp.getApps(appContext).isNotEmpty() ||
                    FirebaseApp.initializeApp(appContext) != null
                if (hasFirebase) {
                    val crashlytics = FirebaseCrashlytics.getInstance()
                    crashlytics.setCrashlyticsCollectionEnabled(true)
                    crashlytics.setCustomKey("app_channel", BuildConfig.APP_CHANNEL)
                    crashlytics.setCustomKey("app_version", buildAppVersion())
                    true
                } else {
                    false
                }
            }.getOrElse {
                Log.w(TAG, "Firebase Crashlytics non initialisé (google-services.json manquant ?) : ${it.message}")
                false
            }

            // Enveloppe le gestionnaire d'exceptions non gérées (conserve celui de Crashlytics / Android)
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    val ticket = buildTicket(
                        throwable = throwable,
                        isFatal = true,
                        category = inferCategory(currentScreen, throwable),
                        contextNote = "Crash fatal sur le thread « ${thread.name} »."
                    )
                    savePendingTicketSync(ticket)
                }
                previousHandler?.uncaughtException(thread, throwable)
            }

            initialized = true
            breadcrumb("App démarrée (${buildAppVersion()}, canal ${BuildConfig.APP_CHANNEL})")
            flushPendingReports()
        }
    }

    fun setUserContext(name: String?, email: String?) {
        if (!name.isNullOrBlank()) userName = name.trim()
        if (!email.isNullOrBlank()) userEmail = email.trim()
        if (crashlyticsEnabled) {
            runCatching {
                val identifier = email?.takeIf { it.isNotBlank() } ?: name.orEmpty()
                if (identifier.isNotBlank()) {
                    FirebaseCrashlytics.getInstance().setUserId(identifier)
                }
            }
        }
    }

    fun setScreen(screenName: String) {
        val clean = screenName.trim().ifBlank { "Écran inconnu" }
        currentScreen = clean
        breadcrumb("Écran : $clean")
        if (crashlyticsEnabled) {
            runCatching {
                FirebaseCrashlytics.getInstance().setCustomKey("last_screen", clean)
            }
        }
    }

    fun breadcrumb(action: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.FRANCE).apply {
            timeZone = TimeZone.getDefault()
        }.format(Date())
        breadcrumbs.addLast("[$ts] $action")
        while (breadcrumbs.size > MAX_BREADCRUMBS) {
            breadcrumbs.pollFirst()
        }
        if (crashlyticsEnabled) {
            runCatching {
                FirebaseCrashlytics.getInstance().log(action)
            }
        }
    }

    fun recordNonFatal(
        throwable: Throwable,
        category: String = "Autre",
        contextNote: String = ""
    ) {
        if (crashlyticsEnabled) {
            runCatching {
                val crashlytics = FirebaseCrashlytics.getInstance()
                if (contextNote.isNotBlank()) {
                    crashlytics.setCustomKey("error_context", contextNote.take(120))
                }
                crashlytics.recordException(throwable)
            }
        }

        val ticket = buildTicket(
            throwable = throwable,
            isFatal = false,
            category = category,
            contextNote = contextNote
        )

        if (!shouldSendFingerprint(ticket.fingerprint)) return

        scope.launch {
            val sent = postTicketToSupabase(ticket)
            if (sent) {
                markFingerprintSent(ticket.fingerprint)
            } else {
                savePendingTicketSync(ticket)
            }
        }
    }

    fun flushPendingReports() {
        val localPrefs = prefs ?: return
        scope.launch {
            val raw = localPrefs.getString(KEY_PENDING, null) ?: return@launch
            val pending = runCatching {
                json.decodeFromString<List<PendingBugTicket>>(raw)
            }.getOrDefault(emptyList())
            if (pending.isEmpty()) return@launch

            val remaining = mutableListOf<PendingBugTicket>()
            for (ticket in pending) {
                if (!shouldSendFingerprint(ticket.fingerprint)) continue
                val ok = postTicketToSupabase(ticket)
                if (ok) {
                    markFingerprintSent(ticket.fingerprint)
                } else {
                    remaining.add(ticket)
                }
            }

            localPrefs.edit()
                .putString(KEY_PENDING, if (remaining.isEmpty()) null else json.encodeToString(remaining))
                .apply()
        }
    }

    private fun buildTicket(
        throwable: Throwable,
        isFatal: Boolean,
        category: String,
        contextNote: String
    ): PendingBugTicket {
        val exceptionName = throwable::class.java.simpleName.ifBlank { "Exception" }
        val message = throwable.message?.trim().orEmpty().ifBlank { "Aucun message d'erreur" }
        val prefix = if (isFatal) "[CRASH]" else "[ERREUR]"
        val title = "$prefix $exceptionName : ${message.take(90)}"

        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val fullStack = sw.toString().take(MAX_STACK_LENGTH)

        val trail = if (breadcrumbs.isEmpty()) {
            "- Aucune action enregistrée"
        } else {
            breadcrumbs.joinToString("\n") { "- $it" }
        }

        val steps = buildString {
            appendLine("Écran actif : $currentScreen")
            if (contextNote.isNotBlank()) {
                appendLine("Contexte : $contextNote")
            }
            appendLine("Historique récent :")
            append(trail)
        }.trim()

        val description = buildString {
            appendLine("Rapport automatique (${if (isFatal) "crash fatal" else "erreur non fatale"}) — canal ${BuildConfig.APP_CHANNEL}.")
            appendLine("Exception : ${throwable::class.java.name}")
            appendLine("Message : $message")
            if (contextNote.isNotBlank()) {
                appendLine("Détail : $contextNote")
            }
            appendLine()
            appendLine("Stack trace (extrait) :")
            append(fullStack.take(1500))
        }.trim()

        return PendingBugTicket(
            title = title,
            description = description,
            stepsToReproduce = steps,
            severity = if (isFatal) "Bloquant" else "Majeur",
            category = category,
            deviceInfo = buildDeviceInfo(),
            appVersion = buildAppVersion(),
            userName = userName,
            userEmail = userEmail,
            screenName = currentScreen,
            stackTrace = fullStack,
            fingerprint = computeFingerprint(throwable)
        )
    }

    private fun postTicketToSupabase(ticket: PendingBugTicket): Boolean {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isBlank() || anonKey.isBlank()) return false

        val payload = buildJsonObject {
            put("title", ticket.title)
            put("description", ticket.description)
            put("steps_to_reproduce", ticket.stepsToReproduce)
            put("severity", ticket.severity)
            put("category", ticket.category)
            put("status", "Nouveau")
            put("device_info", ticket.deviceInfo)
            put("app_version", ticket.appVersion)
            put("user_name", ticket.userName)
            put("user_email", ticket.userEmail)
            put("source", "crashlytics_auto")
            put("screen_name", ticket.screenName)
            put("stack_trace", ticket.stackTrace)
            put("fingerprint", ticket.fingerprint)
        }.toString()

        return runCatching {
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/bug_reports")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $anonKey")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "Échec envoi ticket auto Supabase (HTTP ${response.code})")
                }
                response.isSuccessful
            }
        }.getOrElse {
            Log.w(TAG, "Erreur réseau envoi ticket auto Supabase : ${it.message}")
            false
        }
    }

    private fun savePendingTicketSync(ticket: PendingBugTicket) {
        val localPrefs = prefs ?: return
        val existing = runCatching {
            val raw = localPrefs.getString(KEY_PENDING, null)
            if (raw.isNullOrBlank()) mutableListOf()
            else json.decodeFromString<List<PendingBugTicket>>(raw).toMutableList()
        }.getOrDefault(mutableListOf())

        if (existing.none { it.fingerprint == ticket.fingerprint }) {
            existing.add(ticket)
            // Limite à 10 tickets en attente
            val trimmed = if (existing.size > 10) existing.takeLast(10) else existing
            localPrefs.edit().putString(KEY_PENDING, json.encodeToString(trimmed)).commit()
        }
    }

    private fun shouldSendFingerprint(fingerprint: String): Boolean {
        val localPrefs = prefs ?: return true
        val map = loadSentHashes(localPrefs)
        val lastSent = map[fingerprint] ?: return true
        return System.currentTimeMillis() - lastSent > DEDUP_WINDOW_MS
    }

    private fun markFingerprintSent(fingerprint: String) {
        val localPrefs = prefs ?: return
        val now = System.currentTimeMillis()
        val map = loadSentHashes(localPrefs)
            .filterValues { now - it <= DEDUP_WINDOW_MS }
            .toMutableMap()
        map[fingerprint] = now
        localPrefs.edit().putString(KEY_SENT_HASHES, json.encodeToString(map)).apply()
    }

    private fun loadSentHashes(localPrefs: SharedPreferences): Map<String, Long> {
        val raw = localPrefs.getString(KEY_SENT_HASHES, null) ?: return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, Long>>(raw)
        }.getOrDefault(emptyMap())
    }

    private fun computeFingerprint(throwable: Throwable): String {
        val topFrames = throwable.stackTrace.take(3).joinToString("|") {
            "${it.className}.${it.methodName}:${it.lineNumber}"
        }
        val seed = "${throwable::class.java.name}|$topFrames"
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray())
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    private fun inferCategory(screen: String, throwable: Throwable): String {
        val s = "${screen.lowercase()} ${throwable.message?.lowercase().orEmpty()}"
        return when {
            "network" in s || "socket" in s || "timeout" in s || "http" in s || "unknownhost" in s -> "Connexion"
            "recipe" in s || "recette" in s -> "Recettes"
            "chef" in s || "gemini" in s || "ia" in s -> "Chef IA"
            "market" in s || "marche" in s || "shop" in s || "panier" in s -> "Marché"
            "community" in s || "communaut" in s || "story" in s -> "Communauté"
            "timer" in s || "minuteur" in s -> "Minuteur"
            "outofmemory" in s || "anr" in s -> "Performance"
            else -> "Autre"
        }
    }

    private fun buildDeviceInfo(): String {
        val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = Build.MODEL
        val fullModel = if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model"
        return "$fullModel · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    }

    private fun buildAppVersion(): String = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
}
