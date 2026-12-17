package com.arshfaris.xflox.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arshfaris.xflox.ai.XaiSupportService
import com.arshfaris.xflox.config.AppConfig
import com.arshfaris.xflox.data.SupabaseStorageService
import com.arshfaris.xflox.data.UserPreferencesStore
import com.arshfaris.xflox.data.XfloxRepository
import com.arshfaris.xflox.model.AdNetworkType
import com.arshfaris.xflox.model.CallSession
import com.arshfaris.xflox.model.ChatMessage
import com.arshfaris.xflox.model.ChatSettings
import com.arshfaris.xflox.model.ChatVaultState
import com.arshfaris.xflox.model.FeedPost
import com.arshfaris.xflox.model.FollowStatus
import com.arshfaris.xflox.model.IntruderEvent
import com.arshfaris.xflox.model.ReelItem
import com.arshfaris.xflox.model.SecurityQuestionRecord
import com.arshfaris.xflox.model.StoryItem
import com.arshfaris.xflox.model.SupportChatMessage
import com.arshfaris.xflox.model.SupportThreadSummary
import com.arshfaris.xflox.model.SupportTicket
import com.arshfaris.xflox.model.UserAppPreferences
import com.arshfaris.xflox.model.UserProfile
import com.arshfaris.xflox.model.VaultRecoveryPayload
import com.arshfaris.xflox.model.XaiChatMessage
import com.arshfaris.xflox.model.computeChatId
import com.arshfaris.xflox.rtc.AgoraCallManager
import com.arshfaris.xflox.security.ChatVaultStore
import com.arshfaris.xflox.security.VaultCryptoHelper
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface UsernameCheckStatus {
    data object Idle : UsernameCheckStatus
    data object Checking : UsernameCheckStatus
    data object Available : UsernameCheckStatus
    data object Taken : UsernameCheckStatus
    data class Invalid(val reason: String) : UsernameCheckStatus
}

data class SecurityQuestionDraft(
    val id: String = UUID.randomUUID().toString(),
    val question: String,
    val plainAnswer: String
)

data class VaultUnlockOutcome(
    val success: Boolean,
    val failedAttempts: Int = 0,
    val shouldCaptureIntruderSelfie: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class XfloxViewModel(
    private val repository: XfloxRepository,
    private val storageService: SupabaseStorageService,
    private val preferencesStore: UserPreferencesStore,
    private val chatVaultStore: ChatVaultStore,
    private val xaiSupportService: XaiSupportService,
    val agoraCallManager: AgoraCallManager,
    val currentUserId: String,
    firebaseUser: FirebaseUser?,
    private val initialDisplayName: String = "",
    private val initialUsername: String = "",
    private val initialEmail: String = ""
) : ViewModel() {

    private val sessionEmail: String = firebaseUser?.email ?: initialEmail

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _selectedAdNetwork = MutableStateFlow(AdNetworkType.ADMOB)
    val selectedAdNetwork: StateFlow<AdNetworkType> = _selectedAdNetwork.asStateFlow()

    private val _activeChatPeerUid = MutableStateFlow<String?>(null)
    val activeChatPeerUid: StateFlow<String?> = _activeChatPeerUid.asStateFlow()

    private val _activeCallId = MutableStateFlow<String?>(null)
    private val _activeSupportThreadUid = MutableStateFlow(currentUserId)
    val activeSupportThreadUid: StateFlow<String> = _activeSupportThreadUid.asStateFlow()

    private val _usernameCheckStatus = MutableStateFlow<UsernameCheckStatus>(UsernameCheckStatus.Idle)
    val usernameCheckStatus: StateFlow<UsernameCheckStatus> = _usernameCheckStatus.asStateFlow()
    private var usernameCheckJob: Job? = null

    private val _xaiMessages = MutableStateFlow(
        listOf(
            XaiChatMessage(
                id = "xai_welcome",
                isFromUser = false,
                text = "Hi! I'm XAI, your Xflox Support Assistant. Ask me about mutual follow-back chats, Agora calls, privacy controls, Reels data saver, or tap below to chat directly with Xflox Admin Support."
            )
        )
    )
    val xaiMessages: StateFlow<List<XaiChatMessage>> = _xaiMessages.asStateFlow()

    private val _xaiStreaming = MutableStateFlow(false)
    val xaiStreaming: StateFlow<Boolean> = _xaiStreaming.asStateFlow()

    private val defaultSessionProfile = UserProfile(
        uid = currentUserId,
        displayName = firebaseUser?.displayName?.takeIf { it.isNotBlank() } ?: initialDisplayName,
        handle = initialUsername.takeIf { it.isNotBlank() }?.let { "@$it" }.orEmpty(),
        email = sessionEmail,
        photoUrl = firebaseUser?.photoUrl?.toString().orEmpty(),
        shortCode = "XF-${kotlin.math.abs(currentUserId.hashCode()) % 9000 + 1000}"
    )

    val preferences: StateFlow<UserAppPreferences> = preferencesStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserAppPreferences())

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    val vaultState: StateFlow<ChatVaultState> = combine(
        chatVaultStore.observeVault(currentUserId),
        repository.observeVaultRecovery(currentUserId).catch { emit(VaultRecoveryPayload()) }
    ) { local, remote ->
        val mergedQuestions = if (local.securityQuestions.isNotEmpty()) {
            local.securityQuestions
        } else {
            remote.questions
        }
        local.copy(
            securityQuestions = mergedQuestions,
            isConfigured = local.isConfigured || mergedQuestions.isNotEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ChatVaultState())

    val users: StateFlow<List<UserProfile>> =
        repository.observeUsers().catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chatPeers: StateFlow<List<UserProfile>> = users

    val followers: StateFlow<Set<String>> =
        repository.observeFollowers(currentUserId).catch { emit(emptySet()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val following: StateFlow<Set<String>> =
        repository.observeFollowing(currentUserId).catch { emit(emptySet()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val blockedUsers: StateFlow<Set<String>> =
        repository.observeBlockedUsers(currentUserId).catch { emit(emptySet()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val reels: StateFlow<List<ReelItem>> =
        repository.observeReels().catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val feedPosts: StateFlow<List<FeedPost>> =
        repository.observeFeedPosts().catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val stories: StateFlow<List<StoryItem>> =
        repository.observeActiveStories().catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val incomingCall: StateFlow<CallSession?> =
        repository.observeIncomingCalls(currentUserId).catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeCall: StateFlow<CallSession?> =
        _activeCallId
            .flatMapLatest { callId ->
                if (callId.isNullOrBlank()) flowOf(null)
                else repository.observeCallSession(callId).catch { emit(null) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val currentUserProfile: StateFlow<UserProfile> =
        combine(users) { array ->
            val list = array[0]
            list.firstOrNull { it.uid == currentUserId } ?: defaultSessionProfile
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), defaultSessionProfile)

    val isAdminUser: StateFlow<Boolean> = currentUserProfile
        .map { profile ->
            AppConfig.isAdminEmail(sessionEmail) || AppConfig.isAdminEmail(profile.email)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            AppConfig.isAdminEmail(sessionEmail)
        )

    val supportTickets: StateFlow<List<SupportTicket>> =
        repository.observeUserSupportTickets(currentUserId).catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val supportChatMessages: StateFlow<List<SupportChatMessage>> =
        _activeSupportThreadUid
            .flatMapLatest { uid ->
                repository.observeSupportChat(uid).catch { emit(emptyList()) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allAdminTickets: StateFlow<List<SupportTicket>> =
        if (AppConfig.isAdminEmail(sessionEmail)) {
            repository.observeAllSupportTickets().catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            flowOf(emptyList<SupportTicket>())
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        }

    val allSupportThreads: StateFlow<List<SupportThreadSummary>> =
        if (AppConfig.isAdminEmail(sessionEmail)) {
            combine(
                repository.observeAllSupportChats().catch { emit(emptyMap()) },
                users
            ) { chatMap, userList ->
                val userByUid = userList.associateBy { it.uid }
                chatMap.map { (uid, msgs) ->
                    val user = userByUid[uid]
                    val last = msgs.lastOrNull()
                    SupportThreadSummary(
                        userUid = uid,
                        displayName = user?.displayName?.ifBlank { last?.senderName }
                            ?: last?.senderName?.ifBlank { uid.take(10) } ?: uid.take(10),
                        handle = user?.handle ?: last?.senderHandle.orEmpty(),
                        email = user?.email ?: last?.senderEmail.orEmpty(),
                        isSuspended = user?.isSuspended ?: false,
                        lastMessage = last?.text?.ifBlank { if (last.attachmentUrl.isNotBlank()) "Sent an image" else "" }
                            .orEmpty(),
                        updatedAt = last?.createdAt ?: 0L,
                        messages = msgs
                    )
                }.sortedByDescending { it.updatedAt }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            flowOf(emptyList<SupportThreadSummary>())
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        }

    val activeMessages: StateFlow<List<ChatMessage>> =
        _activeChatPeerUid
            .flatMapLatest { peerUid ->
                if (peerUid.isNullOrBlank()) flowOf(emptyList())
                else repository.observeMessages(computeChatId(currentUserId, peerUid)).catch { emit(emptyList()) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myActiveChatSettings: StateFlow<ChatSettings> =
        _activeChatPeerUid
            .flatMapLatest { peerUid ->
                if (peerUid.isNullOrBlank()) flowOf(ChatSettings(uid = currentUserId))
                else repository.observeChatSettings(computeChatId(currentUserId, peerUid), currentUserId)
                    .catch { emit(ChatSettings(uid = currentUserId)) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ChatSettings(uid = currentUserId))

    val peerActiveChatSettings: StateFlow<ChatSettings> =
        _activeChatPeerUid
            .flatMapLatest { peerUid ->
                if (peerUid.isNullOrBlank()) flowOf(ChatSettings())
                else repository.observeChatSettings(computeChatId(currentUserId, peerUid), peerUid)
                    .catch { emit(ChatSettings(uid = peerUid)) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ChatSettings())

    val blockedByActivePeer: StateFlow<Boolean> =
        _activeChatPeerUid
            .flatMapLatest { peerUid ->
                if (peerUid.isNullOrBlank()) flowOf(false)
                else repository.observeBlockedByPeer(currentUserId, peerUid).catch { emit(false) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    init {
        if (firebaseUser != null) {
            viewModelScope.launch {
                repository.ensureCurrentUserProfile(firebaseUser)
            }
        }
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                _nowMillis.value = now
                val peerUid = _activeChatPeerUid.value
                if (!peerUid.isNullOrBlank()) {
                    val chatId = computeChatId(currentUserId, peerUid)
                    val expired = activeMessages.value.filter { it.expiresAt in 1..now }
                    for (msg in expired) {
                        repository.deleteMessage(chatId, msg.id)
                    }
                }
                delay(1000L)
            }
        }
    }

    fun resolvePeerProfile(peerUid: String): UserProfile =
        users.value.firstOrNull { it.uid == peerUid } ?: UserProfile(
            uid = peerUid,
            displayName = peerUid.take(8)
        )

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun postStatusMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun followStatusFor(peerUid: String): FollowStatus {
        val iFollow = peerUid in following.value
        val followsMe = peerUid in followers.value
        return when {
            iFollow && followsMe -> FollowStatus.MUTUAL
            iFollow -> FollowStatus.FOLLOWING
            followsMe -> FollowStatus.FOLLOW_BACK
            else -> FollowStatus.NONE
        }
    }

    fun toggleFollow(targetUid: String) {
        viewModelScope.launch {
            val currentlyFollowing = targetUid in following.value
            repository.toggleFollow(targetUid, currentlyFollowing)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Follow update failed" }
        }
    }

    fun openChatWith(peerUid: String) {
        _activeChatPeerUid.value = peerUid
    }

    fun closeActiveChat() {
        _activeChatPeerUid.value = null
    }

    // --- Full Edit Profile + Live @username uniqueness validation ---

    fun resetUsernameCheck() {
        usernameCheckJob?.cancel()
        _usernameCheckStatus.value = UsernameCheckStatus.Idle
    }

    fun checkUsernameAvailability(rawUsername: String) {
        usernameCheckJob?.cancel()
        val normalized = rawUsername.trim().removePrefix("@").lowercase().replace(Regex("[^a-z0-9._]"), "")
        val currentNormalized = currentUserProfile.value.handle.trim().removePrefix("@").lowercase()
        if (normalized.length < 3) {
            _usernameCheckStatus.value = UsernameCheckStatus.Invalid("Min 3 characters (letters, numbers, . or _)")
            return
        }
        if (normalized == currentNormalized) {
            _usernameCheckStatus.value = UsernameCheckStatus.Available
            return
        }
        _usernameCheckStatus.value = UsernameCheckStatus.Checking
        usernameCheckJob = viewModelScope.launch {
            delay(300L)
            repository.checkUsernameAvailable(normalized, currentUserId).fold(
                onSuccess = { available ->
                    _usernameCheckStatus.value = if (available) {
                        UsernameCheckStatus.Available
                    } else {
                        UsernameCheckStatus.Taken
                    }
                },
                onFailure = { err ->
                    _usernameCheckStatus.value = UsernameCheckStatus.Invalid(err.localizedMessage ?: "Check failed")
                }
            )
        }
    }

    fun saveFullProfile(
        displayName: String,
        rawUsername: String,
        bio: String,
        newAvatarUri: Uri?,
        onComplete: () -> Unit = {}
    ) {
        val normalized = rawUsername.trim().removePrefix("@").lowercase().replace(Regex("[^a-z0-9._]"), "")
        if (displayName.isBlank()) {
            _statusMessage.value = "Display name cannot be blank"
            return
        }
        if (normalized.length < 3) {
            _statusMessage.value = "Username must be at least 3 characters"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            var uploadedAvatarUrl: String? = null
            if (newAvatarUri != null) {
                storageService.uploadMedia(
                    uri = newAvatarUri,
                    folder = "avatars/$currentUserId",
                    fallbackMimeType = "image/jpeg",
                    extension = "jpg"
                ).fold(
                    onSuccess = { uploadedAvatarUrl = it },
                    onFailure = { err ->
                        _statusMessage.value = err.localizedMessage ?: "Avatar upload failed"
                        _isBusy.value = false
                        return@launch
                    }
                )
            }
            repository.updateFullProfile(
                displayName = displayName,
                rawUsername = normalized,
                bio = bio,
                newPhotoUrl = uploadedAvatarUrl
            ).onSuccess {
                _statusMessage.value = "Profile & @$normalized saved"
                onComplete()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to update profile"
            }
            _isBusy.value = false
        }
    }

    // --- 24-Hour Stories ---

    fun publishStory(
        mediaUri: Uri,
        isVideo: Boolean,
        caption: String,
        filterName: String = "Original",
        onComplete: () -> Unit = {}
    ) {
        val me = currentUserProfile.value
        viewModelScope.launch {
            _isBusy.value = true
            storageService.uploadMedia(
                uri = mediaUri,
                folder = "stories/$currentUserId",
                fallbackMimeType = if (isVideo) "video/mp4" else "image/jpeg",
                extension = if (isVideo) "mp4" else "jpg"
            ).fold(
                onSuccess = { url ->
                    repository.publishStory(url, isVideo, caption, me, filterName)
                        .onSuccess {
                            _statusMessage.value = "Your 24h Story is live!"
                            onComplete()
                        }
                        .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to publish story" }
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Story upload failed"
                }
            )
            _isBusy.value = false
        }
    }

    fun publishFeedPost(
        mediaUri: Uri,
        isVideo: Boolean,
        caption: String,
        filterName: String = "Original",
        onComplete: () -> Unit = {}
    ) {
        val me = currentUserProfile.value
        viewModelScope.launch {
            _isBusy.value = true
            storageService.uploadMedia(
                uri = mediaUri,
                folder = "posts/$currentUserId",
                fallbackMimeType = if (isVideo) "video/mp4" else "image/jpeg",
                extension = if (isVideo) "mp4" else "jpg"
            ).fold(
                onSuccess = { url ->
                    repository.publishFeedPost(url, isVideo, caption, me, filterName)
                        .onSuccess {
                            _statusMessage.value = "Post published to Feed!"
                            onComplete()
                        }
                        .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to publish post" }
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Post upload failed"
                }
            )
            _isBusy.value = false
        }
    }

    fun toggleLikeFeedPost(post: FeedPost) {
        viewModelScope.launch {
            val liked = currentUserId in post.likes
            repository.toggleLikeFeedPost(post.id, liked)
        }
    }

    // --- Settings Preferences (DataStore + Firebase accountType) ---

    fun addHiddenWord(word: String) {
        viewModelScope.launch { preferencesStore.addHiddenWord(word) }
    }

    fun removeHiddenWord(word: String) {
        viewModelScope.launch { preferencesStore.removeHiddenWord(word) }
    }

    fun toggleFavoriteUser(uid: String) {
        viewModelScope.launch { preferencesStore.toggleFavorite(uid) }
    }

    fun toggleMutedUser(uid: String) {
        viewModelScope.launch { preferencesStore.toggleMuted(uid) }
    }

    fun setShowLikeShareCounts(show: Boolean) {
        viewModelScope.launch { preferencesStore.setShowLikeShareCounts(show) }
    }

    fun setDataSaver(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setDataSaver(enabled) }
    }

    fun setAllowDownloads(allowed: Boolean) {
        viewModelScope.launch { preferencesStore.setAllowDownloads(allowed) }
    }

    fun setHighContrastCaptions(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setHighContrastCaptions(enabled) }
    }

    fun setLanguageLabel(label: String) {
        viewModelScope.launch { preferencesStore.setLanguageLabel(label) }
    }

    fun setTeenSupervision(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setTeenSupervision(enabled) }
    }

    fun setContentPreferenceMode(mode: String) {
        viewModelScope.launch { preferencesStore.setContentPreferenceMode(mode) }
    }

    fun switchAccountType(type: String) {
        viewModelScope.launch {
            preferencesStore.setAccountType(type)
            repository.setAccountType(type)
            _statusMessage.value = "Switched to $type Account"
        }
    }

    // --- XAI Support Assistant (Firebase AI Logic + Gemini streaming) ---

    fun sendXaiPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isBlank() || _xaiStreaming.value) return

        val priorHistory = _xaiMessages.value
            .filter { !it.isError && it.id != "xai_welcome" }
            .map { it.isFromUser to it.text }

        val userMsg = XaiChatMessage(id = "u_${UUID.randomUUID()}", isFromUser = true, text = prompt)
        val assistantMsgId = "a_${UUID.randomUUID()}"
        val placeholderMsg = XaiChatMessage(id = assistantMsgId, isFromUser = false, text = "")
        _xaiMessages.update { it + userMsg + placeholderMsg }
        _xaiStreaming.value = true

        viewModelScope.launch {
            try {
                xaiSupportService.streamReply(priorHistory, prompt).collect { partial ->
                    _xaiMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(text = partial) else msg
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errText = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Unable to reach XAI right now. Verify network & App Check or tap 'Chat with Xflox Support Team' below."
                _xaiMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == assistantMsgId) msg.copy(text = errText, isError = true) else msg
                    }
                }
            } finally {
                _xaiStreaming.value = false
            }
        }
    }

    // --- Help & Support Tickets + Live Support Chat + Admin Controls ---

    fun submitSupportTicket(category: String, subject: String, message: String, onComplete: () -> Unit = {}) {
        if (subject.isBlank() || message.isBlank()) {
            _statusMessage.value = "Subject and details are required"
            return
        }
        val me = currentUserProfile.value
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitSupportTicket(category, subject, message, me)
                .onSuccess {
                    _statusMessage.value = "Support ticket submitted to Xflox Team"
                    onComplete()
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to submit ticket" }
            _isBusy.value = false
        }
    }

    fun openSupportThread(threadUid: String = currentUserId) {
        _activeSupportThreadUid.value = threadUid
    }

    fun sendSupportChatMessage(
        threadUid: String,
        text: String,
        attachmentUri: Uri? = null
    ) {
        if (text.isBlank() && attachmentUri == null) return
        val me = currentUserProfile.value
        val actingAsAdmin = AppConfig.isAdminEmail(sessionEmail) || threadUid != currentUserId
        viewModelScope.launch {
            var attachmentUrl = ""
            if (attachmentUri != null) {
                storageService.uploadMedia(
                    uri = attachmentUri,
                    folder = "support_attachments/$threadUid",
                    fallbackMimeType = "image/jpeg",
                    extension = "jpg"
                ).fold(
                    onSuccess = { attachmentUrl = it },
                    onFailure = { err ->
                        _statusMessage.value = err.localizedMessage ?: "Attachment upload failed"
                        return@launch
                    }
                )
            }
            repository.sendSupportChatMessage(
                threadUid = threadUid,
                senderProfile = me,
                isAdmin = actingAsAdmin,
                text = text,
                attachmentUrl = attachmentUrl
            ).onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to send support message"
            }
        }
    }

    fun toggleUserSuspended(targetUid: String, suspend: Boolean) {
        if (!isAdminUser.value) return
        viewModelScope.launch {
            repository.setUserSuspended(targetUid, suspend)
                .onSuccess {
                    _statusMessage.value = if (suspend) "Account suspended" else "Account unsuspended"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update account status" }
        }
    }

    // --- Chat & Call Operations ---

    fun sendTextMessage(peerUid: String, text: String) {
        if (text.isBlank()) return
        val status = followStatusFor(peerUid)
        if (status != FollowStatus.MUTUAL) {
            _statusMessage.value = "Mutual follow-back is required to send messages"
            return
        }
        viewModelScope.launch {
            val chatId = computeChatId(currentUserId, peerUid)
            val timer = myActiveChatSettings.value.selfDestructSeconds
            repository.sendMessage(chatId, peerUid, text = text, selfDestructSeconds = timer)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to send message" }
        }
    }

    fun sendPhotoMessage(peerUid: String, imageUri: Uri) {
        val status = followStatusFor(peerUid)
        if (status != FollowStatus.MUTUAL) {
            _statusMessage.value = "Mutual follow-back is required to send photos"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val chatId = computeChatId(currentUserId, peerUid)
            val uploadResult = storageService.uploadMedia(
                uri = imageUri,
                folder = "chat_photos/$chatId",
                fallbackMimeType = "image/jpeg",
                extension = "jpg"
            )
            uploadResult.fold(
                onSuccess = { url ->
                    val timer = myActiveChatSettings.value.selfDestructSeconds
                    repository.sendMessage(
                        chatId = chatId,
                        peerUid = peerUid,
                        text = "",
                        imageUrl = url,
                        selfDestructSeconds = timer
                    ).onFailure {
                        _statusMessage.value = it.localizedMessage ?: "Failed to send photo message"
                    }
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Photo upload failed"
                }
            )
            _isBusy.value = false
        }
    }

    fun setCustomWallpaper(peerUid: String, imageUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val chatId = computeChatId(currentUserId, peerUid)
            storageService.uploadMedia(
                uri = imageUri,
                folder = "wallpapers/$chatId/$currentUserId",
                fallbackMimeType = "image/jpeg",
                extension = "jpg"
            ).fold(
                onSuccess = { url ->
                    repository.updateChatWallpaper(chatId, url)
                        .onSuccess { _statusMessage.value = "Custom chat wallpaper updated" }
                        .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to save wallpaper" }
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Wallpaper upload failed"
                }
            )
            _isBusy.value = false
        }
    }

    fun clearCustomWallpaper(peerUid: String) {
        viewModelScope.launch {
            val chatId = computeChatId(currentUserId, peerUid)
            repository.updateChatWallpaper(chatId, "")
                .onSuccess { _statusMessage.value = "Wallpaper reset to default" }
        }
    }

    fun updateSelfDestructTimer(peerUid: String, seconds: Long) {
        viewModelScope.launch {
            val chatId = computeChatId(currentUserId, peerUid)
            repository.updateSelfDestructTimer(chatId, seconds)
                .onSuccess {
                    val label = if (seconds <= 0L) "Off" else "${seconds}s"
                    _statusMessage.value = "Self-destruct timer: $label"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to set timer" }
        }
    }

    fun toggleCallsLocked(peerUid: String) {
        viewModelScope.launch {
            val chatId = computeChatId(currentUserId, peerUid)
            val next = !myActiveChatSettings.value.callsLocked
            repository.toggleCallsLocked(chatId, next)
                .onSuccess {
                    _statusMessage.value = if (next) "Calls locked for this chat" else "Calls unlocked"
                }
        }
    }

    fun toggleAntiScreenshot(peerUid: String) {
        viewModelScope.launch {
            val chatId = computeChatId(currentUserId, peerUid)
            val next = !myActiveChatSettings.value.antiScreenshot
            repository.toggleAntiScreenshot(chatId, next)
                .onSuccess {
                    _statusMessage.value = if (next) "Anti-Screenshot Shield active" else "Anti-Screenshot Shield off"
                }
        }
    }

    fun toggleBlockPeer(peerUid: String) {
        viewModelScope.launch {
            val blocked = peerUid in blockedUsers.value
            repository.toggleBlockUser(peerUid, blocked)
                .onSuccess {
                    _statusMessage.value = if (blocked) "User unblocked" else "User blocked"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update block state" }
        }
    }

    fun clearChatHistory(peerUid: String) {
        viewModelScope.launch {
            val chatId = computeChatId(currentUserId, peerUid)
            repository.clearChatHistory(chatId)
                .onSuccess { _statusMessage.value = "Chat history cleared" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to clear chat" }
        }
    }

    fun uploadAndPublishReel(
        videoUri: Uri,
        caption: String,
        filterName: String = "Original",
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            storageService.uploadMedia(
                uri = videoUri,
                folder = "reels/$currentUserId",
                fallbackMimeType = "video/mp4",
                extension = "mp4"
            ).fold(
                onSuccess = { videoUrl ->
                    repository.publishReel(videoUrl, caption, currentUserProfile.value, filterName)
                        .onSuccess {
                            _statusMessage.value = "Reel published to feed!"
                            onComplete()
                        }
                        .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to index reel" }
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Video upload failed"
                }
            )
            _isBusy.value = false
        }
    }

    fun toggleLikeReel(reel: ReelItem) {
        viewModelScope.launch {
            val liked = currentUserId in reel.likes
            repository.toggleLikeReel(reel.id, liked)
        }
    }

    fun startCall(peer: UserProfile, isVideo: Boolean) {
        if (followStatusFor(peer.uid) != FollowStatus.MUTUAL) {
            _statusMessage.value = "Mutual follow-back is required to start a call"
            return
        }
        if (peer.uid in blockedUsers.value || blockedByActivePeer.value) {
            _statusMessage.value = "Calls are unavailable while blocked"
            return
        }
        if (myActiveChatSettings.value.callsLocked || peerActiveChatSettings.value.callsLocked) {
            _statusMessage.value = "Calls are locked for this conversation"
            return
        }
        viewModelScope.launch {
            repository.startCall(currentUserProfile.value, peer, isVideo)
                .onSuccess { session ->
                    _activeCallId.value = session.callId
                    agoraCallManager.joinCall(session.channelName, isVideo, currentUserId)
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to initiate call" }
        }
    }

    fun acceptIncomingCall(call: CallSession) {
        viewModelScope.launch {
            repository.updateCallStatus(call.callId, call.callerUid, call.calleeUid, "accepted")
            _activeCallId.value = call.callId
            agoraCallManager.joinCall(call.channelName, call.videoCall, currentUserId)
        }
    }

    fun declineIncomingCall(call: CallSession) {
        viewModelScope.launch {
            repository.updateCallStatus(call.callId, call.callerUid, call.calleeUid, "declined")
        }
    }

    fun endActiveCall() {
        val call = activeCall.value
        agoraCallManager.leaveAndDestroy()
        _activeCallId.value = null
        if (call != null) {
            viewModelScope.launch {
                repository.updateCallStatus(call.callId, call.callerUid, call.calleeUid, "ended")
            }
        }
    }

    // --- Chat Lock Vault Security (Biometric, Voice, PIN, Intruder Selfie & Custom Recovery) ---

    fun isChatLocked(peerUid: String): Boolean =
        peerUid in vaultState.value.lockedPeerUids

    fun lockVaultSession() {
        _isVaultUnlocked.value = false
    }

    fun unlockWithBiometric() {
        _isVaultUnlocked.value = true
        viewModelScope.launch {
            chatVaultStore.updateVault(currentUserId) { it.copy(failedAttempts = 0) }
        }
    }

    suspend fun attemptPinUnlock(rawPin: String): VaultUnlockOutcome {
        val current = vaultState.value
        val normalized = VaultCryptoHelper.normalizePin(rawPin)
        val ok = current.pinHash.isNotBlank() &&
            VaultCryptoHelper.verifySecret(normalized, current.pinSalt, current.pinHash)
        return if (ok) {
            chatVaultStore.updateVault(currentUserId) { it.copy(failedAttempts = 0) }
            _isVaultUnlocked.value = true
            VaultUnlockOutcome(success = true, failedAttempts = 0, shouldCaptureIntruderSelfie = false)
        } else {
            var nextFailed = current.failedAttempts + 1
            chatVaultStore.updateVault(currentUserId) { state ->
                nextFailed = state.failedAttempts + 1
                state.copy(failedAttempts = nextFailed)
            }
            VaultUnlockOutcome(
                success = false,
                failedAttempts = nextFailed,
                shouldCaptureIntruderSelfie = current.intruderSelfieEnabled && nextFailed >= 2
            )
        }
    }

    suspend fun attemptVoiceUnlock(candidates: List<String>): VaultUnlockOutcome {
        val current = vaultState.value
        val matched = current.voicePassphraseHash.isNotBlank() && candidates.any { candidate ->
            val norm = VaultCryptoHelper.normalizeVoicePhrase(candidate)
            VaultCryptoHelper.verifySecret(norm, current.voicePassphraseSalt, current.voicePassphraseHash)
        }
        return if (matched) {
            chatVaultStore.updateVault(currentUserId) { it.copy(failedAttempts = 0) }
            _isVaultUnlocked.value = true
            VaultUnlockOutcome(success = true, failedAttempts = 0, shouldCaptureIntruderSelfie = false)
        } else {
            var nextFailed = current.failedAttempts + 1
            chatVaultStore.updateVault(currentUserId) { state ->
                nextFailed = state.failedAttempts + 1
                state.copy(failedAttempts = nextFailed)
            }
            VaultUnlockOutcome(
                success = false,
                failedAttempts = nextFailed,
                shouldCaptureIntruderSelfie = current.intruderSelfieEnabled && nextFailed >= 2
            )
        }
    }

    fun recordIntruderSelfie(
        savedUri: String,
        locationLabel: String,
        targetPeerUid: String,
        attemptCount: Int
    ) {
        viewModelScope.launch {
            val event = IntruderEvent(
                id = UUID.randomUUID().toString(),
                timestamp = System.currentTimeMillis(),
                attemptCount = attemptCount,
                savedUri = savedUri,
                savedLocationLabel = locationLabel,
                targetPeerUid = targetPeerUid
            )
            chatVaultStore.updateVault(currentUserId) { state ->
                state.copy(
                    intruderEvents = (state.intruderEvents + event).takeLast(15),
                    hasUnseenIntruderAlert = true
                )
            }
        }
    }

    fun dismissIntruderAlert() {
        viewModelScope.launch {
            chatVaultStore.updateVault(currentUserId) { it.copy(hasUnseenIntruderAlert = false) }
        }
    }

    fun clearIntruderEvents() {
        viewModelScope.launch {
            chatVaultStore.updateVault(currentUserId) {
                it.copy(intruderEvents = emptyList(), hasUnseenIntruderAlert = false)
            }
            _statusMessage.value = "Security alert log cleared"
        }
    }

    fun setChatLocked(peerUid: String, locked: Boolean) {
        viewModelScope.launch {
            chatVaultStore.updateVault(currentUserId) { state ->
                val updated = if (locked) state.lockedPeerUids + peerUid else state.lockedPeerUids - peerUid
                state.copy(lockedPeerUids = updated)
            }
            _statusMessage.value = if (locked) "Chat moved to Locked Chats Vault" else "Chat removed from Vault"
        }
    }

    fun saveVaultConfiguration(
        rawPin: String,
        rawVoicePhrase: String,
        keepExistingPinIfBlank: Boolean,
        keepExistingVoiceIfBlank: Boolean,
        biometricEnabled: Boolean,
        intruderSelfieEnabled: Boolean,
        retainedExistingQuestions: List<SecurityQuestionRecord>,
        newQuestionDrafts: List<SecurityQuestionDraft>,
        autoLockPeerUid: String? = null,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val current = vaultState.value
        val normalizedPin = VaultCryptoHelper.normalizePin(rawPin)
        val hasExistingPin = current.pinHash.isNotBlank() && keepExistingPinIfBlank
        if (normalizedPin.isBlank() && !hasExistingPin) {
            onError("Enter a 4 to 6 digit backup PIN")
            return
        }
        if (normalizedPin.isNotBlank() && normalizedPin.length < 4) {
            onError("PIN must be at least 4 digits")
            return
        }

        val validDrafts = newQuestionDrafts.filter {
            it.question.isNotBlank() && it.plainAnswer.isNotBlank()
        }
        if (retainedExistingQuestions.isEmpty() && validDrafts.isEmpty()) {
            onError("Add at least 1 security question & answer for lock recovery")
            return
        }

        val hashedDrafts = validDrafts.map { draft ->
            val normAnswer = VaultCryptoHelper.normalizeSecurityAnswer(draft.plainAnswer)
            val (salt, hash) = VaultCryptoHelper.hashSecret(normAnswer)
            SecurityQuestionRecord(
                id = draft.id,
                question = draft.question.trim(),
                salt = salt,
                answerHash = hash
            )
        }
        val finalQuestions = retainedExistingQuestions + hashedDrafts

        val (pinSalt, pinHash) = if (normalizedPin.isNotBlank()) {
            VaultCryptoHelper.hashSecret(normalizedPin)
        } else {
            current.pinSalt to current.pinHash
        }

        val normalizedVoice = VaultCryptoHelper.normalizeVoicePhrase(rawVoicePhrase)
        val (voiceSalt, voiceHash) = when {
            normalizedVoice.isNotBlank() -> VaultCryptoHelper.hashSecret(normalizedVoice)
            keepExistingVoiceIfBlank -> current.voicePassphraseSalt to current.voicePassphraseHash
            else -> "" to ""
        }

        viewModelScope.launch {
            chatVaultStore.updateVault(currentUserId) { state ->
                val lockedSet = if (!autoLockPeerUid.isNullOrBlank()) {
                    state.lockedPeerUids + autoLockPeerUid
                } else {
                    state.lockedPeerUids
                }
                state.copy(
                    isConfigured = true,
                    pinSalt = pinSalt,
                    pinHash = pinHash,
                    voicePassphraseSalt = voiceSalt,
                    voicePassphraseHash = voiceHash,
                    biometricEnabled = biometricEnabled,
                    intruderSelfieEnabled = intruderSelfieEnabled,
                    securityQuestions = finalQuestions,
                    lockedPeerUids = lockedSet,
                    failedAttempts = 0
                )
            }
            repository.saveVaultRecovery(finalQuestions)
            _statusMessage.value = if (!autoLockPeerUid.isNullOrBlank()) {
                "Vault security saved & chat locked"
            } else {
                "Chat Lock & Vault Security saved"
            }
            onSuccess()
        }
    }

    suspend fun verifySecurityAnswersAndReset(
        answersByQuestionId: Map<String, String>,
        newRawPin: String,
        newRawVoicePhrase: String
    ): Result<Unit> {
        val current = vaultState.value
        val questions = current.securityQuestions
        if (questions.isEmpty()) {
            return Result.failure(IllegalStateException("No security questions saved for this vault"))
        }
        val allMatched = questions.all { q ->
            val candidate = VaultCryptoHelper.normalizeSecurityAnswer(answersByQuestionId[q.id].orEmpty())
            VaultCryptoHelper.verifySecret(candidate, q.salt, q.answerHash)
        }
        if (!allMatched) {
            return Result.failure(IllegalArgumentException("One or more security answers do not match"))
        }

        val normPin = VaultCryptoHelper.normalizePin(newRawPin)
        if (normPin.length < 4) {
            return Result.failure(IllegalArgumentException("New PIN must be at least 4 digits"))
        }
        val (pinSalt, pinHash) = VaultCryptoHelper.hashSecret(normPin)
        val normVoice = VaultCryptoHelper.normalizeVoicePhrase(newRawVoicePhrase)
        val (voiceSalt, voiceHash) = if (normVoice.isNotBlank()) {
            VaultCryptoHelper.hashSecret(normVoice)
        } else {
            current.voicePassphraseSalt to current.voicePassphraseHash
        }

        chatVaultStore.updateVault(currentUserId) { state ->
            state.copy(
                isConfigured = true,
                pinSalt = pinSalt,
                pinHash = pinHash,
                voicePassphraseSalt = voiceSalt,
                voicePassphraseHash = voiceHash,
                failedAttempts = 0
            )
        }
        _isVaultUnlocked.value = true
        _statusMessage.value = "Vault PIN & lock reset successfully"
        return Result.success(Unit)
    }

    override fun onCleared() {
        super.onCleared()
        agoraCallManager.leaveAndDestroy()
    }
}
