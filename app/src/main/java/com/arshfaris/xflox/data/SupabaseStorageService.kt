package com.arshfaris.xflox.data

import android.content.Context
import android.net.Uri
import com.arshfaris.xflox.config.AppConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit

class SupabaseStorageService(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun uploadMedia(
        uri: Uri,
        folder: String,
        fallbackMimeType: String = "image/jpeg",
        extension: String = "jpg"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (!AppConfig.isSupabaseConfigured()) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "Supabase Storage is not configured. Set SUPABASE_URL and SUPABASE_ANON_KEY in AppConfig.kt."
                    )
                )
            }

            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: fallbackMimeType
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("Unable to read selected file"))

            val safeFolder = folder.trim('/')
            val fileName = "${UUID.randomUUID()}.$extension"
            val objectPath = "$safeFolder/$fileName"
            val baseUrl = AppConfig.SUPABASE_URL.trimEnd('/')
            val bucket = AppConfig.SUPABASE_MEDIA_BUCKET
            val uploadUrl = "$baseUrl/storage/v1/object/$bucket/$objectPath"

            val request = Request.Builder()
                .url(uploadUrl)
                .put(bytes.toRequestBody(mimeType.toMediaType()))
                .addHeader("Authorization", "Bearer ${AppConfig.SUPABASE_ANON_KEY}")
                .addHeader("apikey", AppConfig.SUPABASE_ANON_KEY)
                .addHeader("x-upsert", "true")
                .addHeader("Content-Type", mimeType)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string().orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException("Supabase upload failed (${response.code}): $errorBody")
                    )
                }
            }

            val publicUrl = "$baseUrl/storage/v1/object/public/$bucket/$objectPath"
            Result.success(publicUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
