package com.example.data

import android.content.Context
import android.os.Build
import org.json.JSONObject
import java.io.File

/**
 * Error reports kept by the app itself, in place of a foreign service like Sentry: when the app
 * crashes, the error is written to a private file of the phone; at the next start, if a BEAUTIZY
 * server is set, it is sent to that server (collection rapportsErreurs, in Algeria) and erased.
 * Without a server the last [MAX_FILES] reports stay on the phone, nowhere else.
 */
object ErrorReports {
    private const val DIR = "rapports_erreurs"
    const val MAX_FILES = 5
    const val MESSAGE_MAX = 500
    const val STACK_MAX = 8_000

    @Volatile
    private var installed = false

    /** Report fields as the server expects them. Cut to the server's limits. */
    fun payload(
        type: String,
        throwable: Throwable,
        screen: String,
        appVersion: String,
        android: Int,
        device: String
    ): JSONObject = JSONObject()
        .put("type", type)
        .put("message", (throwable.javaClass.name + ": " + (throwable.message ?: "")).take(MESSAGE_MAX))
        .put("pile", throwable.stackTraceToString().take(STACK_MAX))
        .put("ecran", screen.take(80))
        .put("versionAppli", appVersion.take(40))
        .put("android", android)
        .put("appareil", device.take(80))

    /** Writes a crash to a file before the app closes, then lets Android close it as usual. */
    fun install(context: Context, appVersion: String, currentScreen: () -> String) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                save(app, payload("PLANTAGE", error, currentScreen(), appVersion, Build.VERSION.SDK_INT, Build.MODEL ?: ""))
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** Keeps an error that did not close the app (caught, but should not happen). */
    fun record(context: Context, error: Throwable, screen: String, appVersion: String) {
        try {
            save(context.applicationContext, payload("ERREUR", error, screen, appVersion, Build.VERSION.SDK_INT, Build.MODEL ?: ""))
        } catch (_: Exception) {
        }
    }

    private fun dir(context: Context) = File(context.filesDir, DIR).apply { mkdirs() }

    private fun save(context: Context, report: JSONObject) {
        val d = dir(context)
        File(d, "r_${System.currentTimeMillis()}.json").writeText(report.toString())
        d.listFiles()?.sortedByDescending { it.name }?.drop(MAX_FILES)?.forEach { it.delete() }
    }

    /** Reports waiting to be sent, oldest first. */
    fun pending(context: Context): List<File> =
        dir(context).listFiles()?.filter { it.name.endsWith(".json") }?.sortedBy { it.name }.orEmpty()

    /** Sends each waiting report with [send]; a report is erased only once the server has it. */
    suspend fun flush(context: Context, send: suspend (JSONObject) -> Boolean) {
        for (file in pending(context)) {
            val report = try { JSONObject(file.readText()) } catch (_: Exception) { file.delete(); continue }
            if (send(report)) file.delete() else break
        }
    }
}
