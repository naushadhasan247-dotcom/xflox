package com.arshfaris.xflox.model

import androidx.annotation.Keep
import com.google.firebase.database.IgnoreExtraProperties

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Streaming(val text: String) : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class SelfDestructOption(val seconds: Long, val label: String) {
    OFF(0L, "Off"),
    TEN_SECONDS(10L, "10s"),
    ONE_MINUTE(60L, "1m"),
    TWENTY_FOUR_HOURS(86400L, "24h");

    companion object {
        fun fromSeconds(seconds: Long): SelfDestructOption =
            entries.firstOrNull { it.seconds == seconds } ?: OFF
    }
}

enum class AdNetworkType(val displayName: String) {
    ADMOB("Google AdMob"),
    UNITY("Unity Ads"),
    STARTIO("Start.io")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val handle: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val bio: String = "",
    val shortCode: String = "",
    val accountType: String = "Personal",
    val isSuspended: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class ChatSettings(
    val uid: String = "",
    val wallpaperUrl: String = "",
    val selfDestructSeconds: Long = 0L,
    val callsLocked: Boolean = false,
    val antiScreenshot: Boolean = false,
    val updatedAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    val id: String = "",
    val senderUid: String = "",
    val receiverUid: String = "",
    val text: String = "",
    val imageUrl: String = "",
    val createdAt: Long = 0L,
    val expiresAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class ReelItem(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String = "",
    val videoUrl: String = "",
    val caption: String = "",
    val filterName: String = "Original",
    val likes: Map<String, Boolean> = emptyMap(),
    val createdAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class FeedPost(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorPhotoUrl: String = "",
    val mediaUrl: String = "",
    val isVideo: Boolean = false,
    val caption: String = "",
    val filterName: String = "Original",
    val likes: Map<String, Boolean> = emptyMap(),
    val createdAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class StoryItem(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorPhotoUrl: String = "",
    val mediaUrl: String = "",
    val isVideo: Boolean = false,
    val caption: String = "",
    val filterName: String = "Original",
    val createdAt: Long = 0L,
    val expiresAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    val callId: String = "",
    val chatId: String = "",
    val channelName: String = "",
    val callerUid: String = "",
    val callerName: String = "",
    val callerPhotoUrl: String = "",
    val calleeUid: String = "",
    val calleeName: String = "",
    val calleePhotoUrl: String = "",
    val videoCall: Boolean = true,
    val status: String = "ringing",
    val createdAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val category: String = "General",
    val subject: String = "",
    val message: String = "",
    val status: String = "Open",
    val createdAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class SupportChatMessage(
    val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderHandle: String = "",
    val senderEmail: String = "",
    val isAdmin: Boolean = false,
    val text: String = "",
    val attachmentUrl: String = "",
    val createdAt: Long = 0L
)

data class SupportThreadSummary(
    val userUid: String,
    val displayName: String,
    val handle: String,
    val email: String,
    val isSuspended: Boolean,
    val lastMessage: String,
    val updatedAt: Long,
    val messages: List<SupportChatMessage>
)

data class XaiChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

data class UserAppPreferences(
    val hiddenWords: List<String> = emptyList(),
    val favoritesUids: Set<String> = emptySet(),
    val mutedUids: Set<String> = emptySet(),
    val showLikeShareCounts: Boolean = true,
    val dataSaverEnabled: Boolean = false,
    val allowDownloads: Boolean = true,
    val highContrastCaptions: Boolean = false,
    val languageLabel: String = "English (Auto-Translate)",
    val teenSupervisionEnabled: Boolean = false,
    val contentPreferenceMode: String = "Balanced",
    val accountType: String = "Personal"
)

enum class FollowStatus {
    NONE,
    FOLLOWING,
    FOLLOW_BACK,
    MUTUAL
}

val VaultPresetQuestions = listOf(
    "What is your school name?",
    "What is your date of birth?",
    "What is your childhood nickname?",
    "What city were you born in?"
)

@Keep
@IgnoreExtraProperties
data class SecurityQuestionRecord(
    val id: String = "",
    val question: String = "",
    val salt: String = "",
    val answerHash: String = ""
)

@Keep
@IgnoreExtraProperties
data class VaultRecoveryPayload(
    val questions: List<SecurityQuestionRecord> = emptyList(),
    val updatedAt: Long = 0L
)

data class IntruderEvent(
    val id: String = "",
    val timestamp: Long = 0L,
    val attemptCount: Int = 0,
    val savedUri: String = "",
    val savedLocationLabel: String = "",
    val targetPeerUid: String = ""
)

data class ChatVaultState(
    val isConfigured: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val voicePassphraseHash: String = "",
    val voicePassphraseSalt: String = "",
    val biometricEnabled: Boolean = true,
    val intruderSelfieEnabled: Boolean = true,
    val lockedPeerUids: Set<String> = emptySet(),
    val securityQuestions: List<SecurityQuestionRecord> = emptyList(),
    val failedAttempts: Int = 0,
    val intruderEvents: List<IntruderEvent> = emptyList(),
    val hasUnseenIntruderAlert: Boolean = false
)

fun computeChatId(uidA: String, uidB: String): String =
    if (uidA <= uidB) "${uidA}_$uidB" else "${uidB}_$uidA"
