package `in`.bwrcart.core.config

data class BackendConfig(
    val supabaseUrl: String,
    val supabaseAnonKey: String,
    val routingApiUrl: String = ""
) {
    val cleanBaseUrl: String
        get() = supabaseUrl.trim().trimEnd('/')

    val isConfigured: Boolean
        get() = cleanBaseUrl.startsWith("https://") &&
            supabaseAnonKey.trim().isNotBlank() &&
            supabaseAnonKey.trim() != "YOUR_SUPABASE_ANON_KEY"

    val hasRoutingProvider: Boolean
        get() = routingApiUrl.trim().startsWith("https://")

    fun storagePublicUrl(bucket: String, path: String?): String? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        if (!cleanBaseUrl.startsWith("https://")) return null
        return "$cleanBaseUrl/storage/v1/object/public/$bucket/${path.trimStart('/')}"
    }
}
