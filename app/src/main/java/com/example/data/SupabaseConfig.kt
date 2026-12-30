package com.example.data

import com.example.BuildConfig

object SupabaseConfig {
    val url: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            url.contains(".") &&
            !url.contains("your-project-ref", ignoreCase = true) &&
            anonKey.length > 20 &&
            !anonKey.contains("YOUR_", ignoreCase = true)

    fun configurationErrorMessage(): String =
        "Supabase is not configured yet. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets (or GitHub Secrets for CI builds)."
}
