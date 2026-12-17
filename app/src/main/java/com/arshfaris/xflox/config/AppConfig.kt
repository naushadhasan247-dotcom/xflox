package com.arshfaris.xflox.config

import android.content.Context
import com.arshfaris.xflox.R

object AppConfig {
    // Admin Control Center owner email
    const val ADMIN_EMAIL: String = "arshfaris23@gmail.com"

    fun isAdminEmail(email: String?): Boolean =
        !email.isNullOrBlank() && email.trim().equals(ADMIN_EMAIL, ignoreCase = true)

    // Supabase Storage configuration
    const val SUPABASE_URL: String = "https://your-project-ref.supabase.co"
    const val SUPABASE_ANON_KEY: String = "your-supabase-anon-key"
    const val SUPABASE_MEDIA_BUCKET: String = "xflox-media"

    // Google Web Client ID resolved directly from google-services.json
    val GOOGLE_WEB_CLIENT_ID: String = "default_web_client_id"

    fun googleWebClientId(context: Context): String =
        context.getString(R.string.default_web_client_id)

    fun realtimeDatabaseUrl(context: Context): String {
        val projectId = context.getString(R.string.project_id)
        return "https://$projectId-default-rtdb.firebaseio.com"
    }

    // Agora RTC configuration
    const val AGORA_APP_ID: String = "your-agora-app-id"

    // Google AdMob IDs (official Google test IDs active until production IDs are supplied)
    const val ADMOB_APP_ID: String = "ca-app-pub-3940256099942544~3347511713"
    const val ADMOB_BANNER_ID: String = "ca-app-pub-3940256099942544/6300978111"
    const val ADMOB_INTERSTITIAL_ID: String = "ca-app-pub-3940256099942544/1033173712"
    const val ADMOB_REWARDED_ID: String = "ca-app-pub-3940256099942544/5224354917"

    // Unity Ads configuration
    const val UNITY_GAME_ID: String = "14851"
    const val UNITY_TEST_MODE: Boolean = true
    const val UNITY_BANNER_PLACEMENT: String = "Banner_Android"
    const val UNITY_INTERSTITIAL_PLACEMENT: String = "Interstitial_Android"
    const val UNITY_REWARDED_PLACEMENT: String = "Rewarded_Android"

    // Start.io configuration
    const val STARTIO_APP_ID: String = "200000000"
    const val STARTIO_TEST_ADS: Boolean = true

    fun isSupabaseConfigured(): Boolean =
        SUPABASE_URL.isNotBlank() &&
            !SUPABASE_URL.contains("your-project-ref") &&
            SUPABASE_ANON_KEY.isNotBlank() &&
            !SUPABASE_ANON_KEY.contains("your-supabase-anon-key")

    fun isAgoraConfigured(): Boolean =
        AGORA_APP_ID.isNotBlank() && !AGORA_APP_ID.contains("your-agora-app-id")
}
