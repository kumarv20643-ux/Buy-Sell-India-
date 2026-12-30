package com.example.data

import okhttp3.OkHttpClient
import okhttp3.Response
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object SupabaseHttpClient {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(35, TimeUnit.SECONDS)
            .build()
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
