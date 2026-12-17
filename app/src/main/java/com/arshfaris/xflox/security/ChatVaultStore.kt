package com.arshfaris.xflox.security

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.arshfaris.xflox.model.ChatVaultState
import com.arshfaris.xflox.model.IntruderEvent
import com.arshfaris.xflox.model.SecurityQuestionRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.xfloxVaultDataStore by preferencesDataStore(name = "xflox_chat_vault")

class ChatVaultStore(private val context: Context) {

    private fun blobKeyFor(uid: String) = stringPreferencesKey("vault_blob_$uid")

    fun observeVault(uid: String): Flow<ChatVaultState> =
        context.xfloxVaultDataStore.data
            .catch { emit(emptyPreferences()) }
            .map { prefs ->
                val encrypted = prefs[blobKeyFor(uid)] ?: return@map ChatVaultState()
                val decrypted = VaultCryptoHelper.decryptBlob(encrypted, uid)
                    ?: return@map ChatVaultState()
                deserialize(decrypted)
            }

    suspend fun updateVault(uid: String, transform: (ChatVaultState) -> ChatVaultState) {
        context.xfloxVaultDataStore.edit { prefs ->
            val current = prefs[blobKeyFor(uid)]
                ?.let { VaultCryptoHelper.decryptBlob(it, uid) }
                ?.let(::deserialize)
                ?: ChatVaultState()
            val updated = transform(current)
            val json = serialize(updated)
            prefs[blobKeyFor(uid)] = VaultCryptoHelper.encryptBlob(json, uid)
        }
    }

    private fun serialize(state: ChatVaultState): String {
        val root = JSONObject().apply {
            put("isConfigured", state.isConfigured)
            put("pinHash", state.pinHash)
            put("pinSalt", state.pinSalt)
            put("voicePassphraseHash", state.voicePassphraseHash)
            put("voicePassphraseSalt", state.voicePassphraseSalt)
            put("biometricEnabled", state.biometricEnabled)
            put("intruderSelfieEnabled", state.intruderSelfieEnabled)
            put("failedAttempts", state.failedAttempts)
            put("hasUnseenIntruderAlert", state.hasUnseenIntruderAlert)
            put("lockedPeerUids", JSONArray(state.lockedPeerUids.toList()))

            val questionsArr = JSONArray()
            state.securityQuestions.forEach { q ->
                questionsArr.put(
                    JSONObject().apply {
                        put("id", q.id)
                        put("question", q.question)
                        put("salt", q.salt)
                        put("answerHash", q.answerHash)
                    }
                )
            }
            put("securityQuestions", questionsArr)

            val eventsArr = JSONArray()
            state.intruderEvents.takeLast(15).forEach { ev ->
                eventsArr.put(
                    JSONObject().apply {
                        put("id", ev.id)
                        put("timestamp", ev.timestamp)
                        put("attemptCount", ev.attemptCount)
                        put("savedUri", ev.savedUri)
                        put("savedLocationLabel", ev.savedLocationLabel)
                        put("targetPeerUid", ev.targetPeerUid)
                    }
                )
            }
            put("intruderEvents", eventsArr)
        }
        return root.toString()
    }

    private fun deserialize(raw: String): ChatVaultState = try {
        val root = JSONObject(raw)
        val lockedArr = root.optJSONArray("lockedPeerUids") ?: JSONArray()
        val lockedSet = buildSet {
            for (i in 0 until lockedArr.length()) {
                val id = lockedArr.optString(i)
                if (id.isNotBlank()) add(id)
            }
        }

        val qArr = root.optJSONArray("securityQuestions") ?: JSONArray()
        val questions = buildList {
            for (i in 0 until qArr.length()) {
                val obj = qArr.optJSONObject(i) ?: continue
                add(
                    SecurityQuestionRecord(
                        id = obj.optString("id"),
                        question = obj.optString("question"),
                        salt = obj.optString("salt"),
                        answerHash = obj.optString("answerHash")
                    )
                )
            }
        }

        val evArr = root.optJSONArray("intruderEvents") ?: JSONArray()
        val events = buildList {
            for (i in 0 until evArr.length()) {
                val obj = evArr.optJSONObject(i) ?: continue
                add(
                    IntruderEvent(
                        id = obj.optString("id"),
                        timestamp = obj.optLong("timestamp"),
                        attemptCount = obj.optInt("attemptCount"),
                        savedUri = obj.optString("savedUri"),
                        savedLocationLabel = obj.optString("savedLocationLabel"),
                        targetPeerUid = obj.optString("targetPeerUid")
                    )
                )
            }
        }

        ChatVaultState(
            isConfigured = root.optBoolean("isConfigured", false),
            pinHash = root.optString("pinHash"),
            pinSalt = root.optString("pinSalt"),
            voicePassphraseHash = root.optString("voicePassphraseHash"),
            voicePassphraseSalt = root.optString("voicePassphraseSalt"),
            biometricEnabled = root.optBoolean("biometricEnabled", true),
            intruderSelfieEnabled = root.optBoolean("intruderSelfieEnabled", true),
            lockedPeerUids = lockedSet,
            securityQuestions = questions,
            failedAttempts = root.optInt("failedAttempts", 0),
            intruderEvents = events,
            hasUnseenIntruderAlert = root.optBoolean("hasUnseenIntruderAlert", false)
        )
    } catch (_: Exception) {
        ChatVaultState()
    }
}
