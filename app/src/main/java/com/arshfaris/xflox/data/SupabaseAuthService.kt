package com.arshfaris.xflox.data

import com.arshfaris.xflox.config.AppConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SupabaseSession(
    val userId: String,
    val email: String,
    val fullName: String,
    val username: String,
    val accessToken: String
)

class SupabaseAuthService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun ensureConfigured(): String? {
        return if (!AppConfig.isSupabaseConfigured()) {
            "Supabase is not configured. Add SUPABASE_URL and SUPABASE_ANON_KEY in AppConfig.kt."
        } else null
    }

    suspend fun signUpWithEmail(
        fullName: String,
        username: String,
        email: String,
        password: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            ensureConfigured()?.let { return@withContext Result.failure(IllegalStateException(it)) }
            val cleanEmail = email.trim()
            val cleanName = fullName.trim()
            val cleanUsername = username.trim().removePrefix("@")

            require(cleanName.isNotBlank()) { "Full name is required" }
            require(cleanUsername.length >= 3) { "Username must be at least 3 characters" }
            require(cleanEmail.contains("@")) { "Enter a valid email address" }
            require(password.length >= 6) { "Password must be at least 6 characters" }

            val bodyJson = JSONObject().apply {
                put("email", cleanEmail)
                put("password", password)
                put("data", JSONObject().apply {
                    put("full_name", cleanName)
                    put("username", cleanUsername)
                })
            }

            val baseUrl = AppConfig.SUPABASE_URL.trimEnd('/')
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/signup")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .addHeader("apikey", AppConfig.SUPABASE_ANON_KEY)
                .addHeader("Content-Type", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = parseSupabaseError(raw, "Sign up failed (${response.code})")
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                Result.success("Verification link & OTP sent to $cleanEmail")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyEmailOtp(
        email: String,
        token: String,
        type: String = "signup"
    ): Result<SupabaseSession> = withContext(Dispatchers.IO) {
        try {
            ensureConfigured()?.let { return@withContext Result.failure(IllegalStateException(it)) }
            val cleanEmail = email.trim()
            val cleanToken = token.trim()
            require(cleanEmail.contains("@")) { "Enter a valid email address" }
            require(cleanToken.isNotBlank()) { "Enter the OTP code sent to your email" }

            val bodyJson = JSONObject().apply {
                put("type", type)
                put("email", cleanEmail)
                put("token", cleanToken)
            }

            val baseUrl = AppConfig.SUPABASE_URL.trimEnd('/')
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/verify")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .addHeader("apikey", AppConfig.SUPABASE_ANON_KEY)
                .addHeader("Content-Type", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = parseSupabaseError(raw, "OTP verification failed (${response.code})")
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                Result.success(parseSession(raw, cleanEmail))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signInWithPassword(
        email: String,
        password: String
    ): Result<SupabaseSession> = withContext(Dispatchers.IO) {
        try {
            ensureConfigured()?.let { return@withContext Result.failure(IllegalStateException(it)) }
            val cleanEmail = email.trim()
            require(cleanEmail.contains("@")) { "Enter a valid email address" }
            require(password.isNotBlank()) { "Password is required" }

            val bodyJson = JSONObject().apply {
                put("email", cleanEmail)
                put("password", password)
            }

            val baseUrl = AppConfig.SUPABASE_URL.trimEnd('/')
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=password")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .addHeader("apikey", AppConfig.SUPABASE_ANON_KEY)
                .addHeader("Content-Type", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = parseSupabaseError(raw, "Login failed (${response.code})")
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                Result.success(parseSession(raw, cleanEmail))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendPasswordResetOtp(email: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            ensureConfigured()?.let { return@withContext Result.failure(IllegalStateException(it)) }
            val cleanEmail = email.trim()
            require(cleanEmail.contains("@")) { "Enter your account email first" }

            val bodyJson = JSONObject().apply {
                put("email", cleanEmail)
            }

            val baseUrl = AppConfig.SUPABASE_URL.trimEnd('/')
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/recover")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .addHeader("apikey", AppConfig.SUPABASE_ANON_KEY)
                .addHeader("Content-Type", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = parseSupabaseError(raw, "Reset request failed (${response.code})")
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                Result.success("Password reset link & OTP sent to $cleanEmail")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetPasswordWithOtp(
        email: String,
        otpToken: String,
        newPassword: String
    ): Result<SupabaseSession> = withContext(Dispatchers.IO) {
        try {
            ensureConfigured()?.let { return@withContext Result.failure(IllegalStateException(it)) }
            require(newPassword.length >= 6) { "New password must be at least 6 characters" }

            val verified = verifyEmailOtp(email = email, token = otpToken, type = "recovery")
            val session = verified.getOrElse { return@withContext Result.failure(it) }

            val bodyJson = JSONObject().apply {
                put("password", newPassword)
            }

            val baseUrl = AppConfig.SUPABASE_URL.trimEnd('/')
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/user")
                .put(bodyJson.toString().toRequestBody(jsonMediaType))
                .addHeader("apikey", AppConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${session.accessToken}")
                .addHeader("Content-Type", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = parseSupabaseError(raw, "Password update failed (${response.code})")
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                Result.success(session)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseSession(raw: String, fallbackEmail: String): SupabaseSession {
        val json = JSONObject(raw)
        val accessToken = json.optString("access_token")
        val userObj = json.optJSONObject("user")
        val uid = userObj?.optString("id")?.takeIf { it.isNotBlank() }
            ?: "sb_${fallbackEmail.hashCode()}"
        val email = userObj?.optString("email")?.takeIf { it.isNotBlank() } ?: fallbackEmail
        val meta = userObj?.optJSONObject("user_metadata")
        val fullName = meta?.optString("full_name")?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@")
        val username = meta?.optString("username")?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@")
        return SupabaseSession(
            userId = uid,
            email = email,
            fullName = fullName,
            username = username,
            accessToken = accessToken
        )
    }

    private fun parseSupabaseError(raw: String, fallback: String): String {
        return try {
            val json = JSONObject(raw)
            json.optString("msg").takeIf { it.isNotBlank() }
                ?: json.optString("error_description").takeIf { it.isNotBlank() }
                ?: json.optString("message").takeIf { it.isNotBlank() }
                ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }
}
