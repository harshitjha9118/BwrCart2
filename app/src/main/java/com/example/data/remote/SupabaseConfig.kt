package com.example.data.remote

import com.example.BuildConfig

/**
 * Modular Supabase configuration backed by Secrets Gradle Plugin (.env / .env.example).
 * When SUPABASE_URL and SUPABASE_ANON_KEY are configured via AI Studio Secrets,
 * BwrCart routes Auth, PostgREST database queries, Storage URLs, and Orders to Supabase.
 * Otherwise, it cleanly operates in Sample Preview Mode without crashing.
 */
object SupabaseConfig {
    val baseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") &&
            !baseUrl.contains("your-project.supabase.co") &&
            anonKey.isNotBlank() &&
            anonKey != "YOUR_SUPABASE_ANON_KEY"

    fun publicStorageUrl(bucket: String, objectPath: String): String? {
        if (!isConfigured || objectPath.isBlank()) return null
        val cleanPath = objectPath.trimStart('/')
        return "$baseUrl/storage/v1/object/public/$bucket/$cleanPath"
    }
}
