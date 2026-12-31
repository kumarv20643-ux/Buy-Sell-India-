package com.example.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

object SupabaseHttpClient {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(35, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun isValidHttpsUrl(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        val parsed = raw.trim().toHttpUrlOrNull() ?: return false
        return parsed.isHttps
    }

    fun friendlyNetworkError(t: Throwable, fallback: String): String {
        return when (t) {
            is UnknownHostException -> "No internet connection. Please check mobile data or Wi-Fi."
            is SocketTimeoutException -> "Connection timed out. Please try again."
            is ConnectException -> "Could not reach server. Please try again shortly."
            is SSLException -> "Secure connection failed. Please check device date/time and network."
            is IOException -> t.localizedMessage?.takeIf { it.isNotBlank() } ?: "Network error. Please try again."
            is IllegalArgumentException -> t.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
            is IllegalStateException -> t.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
            else -> t.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
        }
    }

    fun parseErrorMessage(response: Response, bodyString: String, fallback: String): String {
        return try {
            val json = JSONObject(bodyString)
            json.optString("error_description")
                .ifBlank { json.optString("msg") }
                .ifBlank { json.optString("message") }
                .ifBlank { json.optString("error") }
                .ifBlank { "$fallback (HTTP ${response.code})" }
        } catch (_: Exception) {
            "$fallback (HTTP ${response.code})"
        }
    }
}
