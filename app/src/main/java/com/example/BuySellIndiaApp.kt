package com.example

import android.app.Application
import android.content.Context
import android.os.Build
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Custom Application class providing:
 * 1. Bounded Coil image memory/disk caching to prevent OOM crashes on budget devices.
 * 2. Local crash-diagnostics capture (never swallows exceptions; delegates to Android's handler)
 *    so users and support can inspect/report real device stack traces from Report a Problem.
 */
class BuySellIndiaApp : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        CrashDiagnostics.install(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(50L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(true)
            .crossfade(true)
            .respectCacheHeaders(false)
            .build()
    }
}

object CrashDiagnostics {
    private const val TAG = "BuySellIndiaCrash"
    private const val FILE_NAME = "last_crash.log"
    private const val MAX_LOG_CHARS = 12_000

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appContext = context.applicationContext
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    val report = formatCrashReport(
                        threadName = thread.name,
                        throwable = throwable,
                        appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        device = "${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                    )
                    Log.e(TAG, report)
                    writeLog(appContext, report)
                } catch (_: Throwable) {
                    // Never block default crash handling
                } finally {
                    previousHandler?.uncaughtException(thread, throwable)
                }
            }
            installed = true
        }
    }

    fun formatCrashReport(
        threadName: String,
        throwable: Throwable,
        appVersion: String,
        device: String,
        timestampMs: Long = System.currentTimeMillis(),
    ): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val header = buildString {
            appendLine("Time: ${sdf.format(Date(timestampMs))}")
            appendLine("App: $appVersion")
            appendLine("Device: $device")
            appendLine("Thread: $threadName")
            appendLine("Exception: ${throwable::class.java.name}: ${throwable.message.orEmpty()}")
            appendLine("---")
        }
        val body = header + sw.toString()
        return if (body.length > MAX_LOG_CHARS) body.take(MAX_LOG_CHARS) + "\n...[truncated]" else body
    }

    private fun writeLog(context: Context, content: String) {
        val file = File(context.filesDir, FILE_NAME)
        file.writeText(content, Charsets.UTF_8)
    }

    fun readLastCrash(context: Context): String? {
        return try {
            val file = File(context.applicationContext.filesDir, FILE_NAME)
            if (file.exists() && file.length() > 0L) file.readText(Charsets.UTF_8).take(MAX_LOG_CHARS) else null
        } catch (_: Throwable) {
            null
        }
    }

    fun clearLastCrash(context: Context) {
        try {
            val file = File(context.applicationContext.filesDir, FILE_NAME)
            if (file.exists()) file.delete()
        } catch (_: Throwable) {
            // Safe ignore
        }
    }
}
