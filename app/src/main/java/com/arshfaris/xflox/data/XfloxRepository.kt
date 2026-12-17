package com.arshfaris.xflox.data

import android.content.Context
import com.arshfaris.xflox.config.AppConfig
import com.arshfaris.xflox.model.CallSession
import com.arshfaris.xflox.model.ChatMessage
import com.arshfaris.xflox.model.ChatSettings
import com.arshfaris.xflox.model.FeedPost
import com.arshfaris.xflox.model.ReelItem
import com.arshfaris.xflox.model.SecurityQuestionRecord
import com.arshfaris.xflox.model.StoryItem
import com.arshfaris.xflox.model.SupportChatMessage
import com.arshfaris.xflox.model.SupportThreadSummary
import com.arshfaris.xflox.model.SupportTicket
import com.arshfaris.xflox.model.UserProfile
import com.arshfaris.xflox.model.VaultRecoveryPayload
import com.arshfaris.xflox.model.computeChatId
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class XfloxRepository(
    private val database: FirebaseDatabase,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseDatabase.getInstance(AppConfig.realtimeDatabaseUrl(context.applicationContext))
    )

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google first.")

    private fun shortCodeFor(uid: String): String {
        val hash = kotlin.math.abs(uid.hashCode()) % 9000 + 1000
        return "XF-$hash"
    }

    suspend fun ensureCurrentUserProfile(user: FirebaseUser): Result<Unit> = try {
        val ref = database.getReference("users").child(user.uid)
        val snapshot = ref.get().await()
        val now = System.currentTimeMillis()
        if (!snapshot.exists()) {
            val rawName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: user.uid.take(8)
            val handle = "@" + rawName.lowercase().replace(Regex("[^a-z0-9]"), "").take(14).ifBlank {
                "user${user.uid.take(5)}"
            }
            val cleanNormalized = handle.removePrefix("@")
            val profile = UserProfile(
                uid = user.uid,
                displayName = rawName,
                handle = handle,
                email = user.email.orEmpty(),
                photoUrl = user.photoUrl?.toString().orEmpty(),
                bio = "",
                shortCode = shortCodeFor(user.uid),
                createdAt = now,
                updatedAt = now
            )
            ref.setValue(profile).await()
            val usernameRef = database.getReference("usernames").child(cleanNormalized)
            if (!usernameRef.get().await().exists()) {
                usernameRef.setValue(user.uid).await()
            }
        } else {
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to now
            )
            if (user.photoUrl != null) {
                updates["photoUrl"] = user.photoUrl.toString()
            }
            ref.updateChildren(updates).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun checkUsernameAvailable(rawUsername: String, myUid: String): Result<Boolean> = try {
        val normalized = normalizeUsername(rawUsername)
        if (normalized.length < 3) {
            return Result.failure(IllegalArgumentException("Username must be at least 3 characters"))
        }
        val owner = database.getReference("usernames").child(normalized).get().await()
            .getValue(String::class.java)
        Result.success(owner == null || owner == myUid)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun normalizeUsername(raw: String): String =
        raw.trim().removePrefix("@").lowercase().replace(Regex("[^a-z0-9._]"), "")

    suspend fun updateFullProfile(
        displayName: String,
        rawUsername: String,
        bio: String,
        newPhotoUrl: String?
    ): Result<Unit> = try {
        val uid = requireUid()
        val cleanName = displayName.trim().take(60)
        require(cleanName.isNotBlank()) { "Display name cannot be blank" }
        val cleanBio = bio.trim().take(180)
        val newNormalized = normalizeUsername(rawUsername)
        require(newNormalized.length >= 3) { "Username must be at least 3 characters (letters, numbers, . or _)" }

        val userRef = database.getReference("users").child(uid)
        val currentProfile = userRef.get().await().getValue(UserProfile::class.java)
        val oldNormalized = currentProfile?.handle?.let { normalizeUsername(it) }.orEmpty()

        if (newNormalized != oldNormalized) {
            val owner = database.getReference("usernames").child(newNormalized).get().await()
                .getValue(String::class.java)
            if (owner != null && owner != uid) {
                return Result.failure(IllegalStateException("@$newNormalized is already taken"))
            }
        }

        val updates = mutableMapOf<String, Any?>(
            "users/$uid/displayName" to cleanName,
            "users/$uid/handle" to "@$newNormalized",
            "users/$uid/bio" to cleanBio,
            "users/$uid/updatedAt" to System.currentTimeMillis(),
            "usernames/$newNormalized" to uid
        )
        if (!newPhotoUrl.isNullOrBlank()) {
            updates["users/$uid/photoUrl"] = newPhotoUrl
        }
        if (oldNormalized.isNotBlank() && oldNormalized != newNormalized) {
            updates["usernames/$oldNormalized"] = null
        }
        database.reference.updateChildren(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateProfile(displayName: String, bio: String): Result<Unit> = try {
        val uid = requireUid()
        val cleanName = displayName.trim().take(60)
        require(cleanName.isNotBlank()) { "Display name cannot be blank" }
        val cleanBio = bio.trim().take(180)
        database.getReference("users").child(uid).updateChildren(
            mapOf(
                "displayName" to cleanName,
                "bio" to cleanBio,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeUsers(): Flow<List<UserProfile>> = callbackFlow {
        val ref = database.getReference("users")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { it.getValue(UserProfile::class.java) }
                    .sortedByDescending { it.updatedAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeFollowers(uid: String): Flow<Set<String>> = callbackFlow {
        val ref = database.getReference("followers").child(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val set = snapshot.children.mapNotNull { child ->
                    if (child.getValue(Boolean::class.java) == true) child.key else null
                }.toSet()
                trySend(set)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeFollowing(uid: String): Flow<Set<String>> = callbackFlow {
        val ref = database.getReference("following").child(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val set = snapshot.children.mapNotNull { child ->
                    if (child.getValue(Boolean::class.java) == true) child.key else null
                }.toSet()
                trySend(set)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun toggleFollow(targetUid: String, currentlyFollowing: Boolean): Result<Unit> = try {
        val myUid = requireUid()
        require(targetUid.isNotBlank() && targetUid != myUid)
        val value: Any? = if (currentlyFollowing) null else true
        val updates = mapOf(
            "following/$myUid/$targetUid" to value,
            "followers/$targetUid/$myUid" to value
        )
        database.reference.updateChildren(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeBlockedUsers(myUid: String): Flow<Set<String>> = callbackFlow {
        val ref = database.getReference("blocks").child(myUid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val set = snapshot.children.mapNotNull { child ->
                    if (child.getValue(Boolean::class.java) == true) child.key else null
                }.toSet()
                trySend(set)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeBlockedByPeer(myUid: String, peerUid: String): Flow<Boolean> = callbackFlow {
        val ref = database.getReference("blocks").child(peerUid).child(myUid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(Boolean::class.java) == true)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(false)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun toggleBlockUser(peerUid: String, currentlyBlocked: Boolean): Result<Unit> = try {
        val myUid = requireUid()
        val ref = database.getReference("blocks").child(myUid).child(peerUid)
        if (currentlyBlocked) {
            ref.removeValue().await()
        } else {
            ref.setValue(true).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeChatSettings(chatId: String, uid: String): Flow<ChatSettings> = callbackFlow {
        val ref = database.getReference("chatSettings").child(chatId).child(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val settings = snapshot.getValue(ChatSettings::class.java) ?: ChatSettings(uid = uid)
                trySend(settings)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun updateChatWallpaper(chatId: String, wallpaperUrl: String): Result<Unit> = try {
        val myUid = requireUid()
        database.getReference("chatSettings").child(chatId).child(myUid).updateChildren(
            mapOf(
                "uid" to myUid,
                "wallpaperUrl" to wallpaperUrl,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateSelfDestructTimer(chatId: String, seconds: Long): Result<Unit> = try {
        val myUid = requireUid()
        database.getReference("chatSettings").child(chatId).child(myUid).updateChildren(
            mapOf(
                "uid" to myUid,
                "selfDestructSeconds" to seconds,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleCallsLocked(chatId: String, locked: Boolean): Result<Unit> = try {
        val myUid = requireUid()
        database.getReference("chatSettings").child(chatId).child(myUid).updateChildren(
            mapOf(
                "uid" to myUid,
                "callsLocked" to locked,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleAntiScreenshot(chatId: String, enabled: Boolean): Result<Unit> = try {
        val myUid = requireUid()
        database.getReference("chatSettings").child(chatId).child(myUid).updateChildren(
            mapOf(
                "uid" to myUid,
                "antiScreenshot" to enabled,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeMessages(chatId: String): Flow<List<ChatMessage>> = callbackFlow {
        val ref = database.getReference("messages").child(chatId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { it.getValue(ChatMessage::class.java) }
                    .sortedBy { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun sendMessage(
        chatId: String,
        peerUid: String,
        text: String,
        imageUrl: String = "",
        selfDestructSeconds: Long = 0L
    ): Result<Unit> = try {
        val myUid = requireUid()
        val ref = database.getReference("messages").child(chatId).push()
        val msgId = ref.key ?: UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val expiresAt = if (selfDestructSeconds > 0L) now + selfDestructSeconds * 1000L else 0L
        val msg = ChatMessage(
            id = msgId,
            senderUid = myUid,
            receiverUid = peerUid,
            text = text.trim(),
            imageUrl = imageUrl,
            createdAt = now,
            expiresAt = expiresAt
        )
        ref.setValue(msg).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteMessage(chatId: String, msgId: String): Result<Unit> = try {
        requireUid()
        database.getReference("messages").child(chatId).child(msgId).removeValue().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun clearChatHistory(chatId: String): Result<Unit> = try {
        requireUid()
        database.getReference("messages").child(chatId).removeValue().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeReels(): Flow<List<ReelItem>> = callbackFlow {
        val ref = database.getReference("reels")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { it.getValue(ReelItem::class.java) }
                    .sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun publishReel(
        videoUrl: String,
        caption: String,
        author: UserProfile,
        filterName: String = "Original"
    ): Result<Unit> = try {
        val myUid = requireUid()
        val ref = database.getReference("reels").push()
        val reelId = ref.key ?: UUID.randomUUID().toString()
        val reel = ReelItem(
            id = reelId,
            authorUid = myUid,
            authorName = author.displayName.ifBlank { author.handle },
            authorPhotoUrl = author.photoUrl,
            videoUrl = videoUrl,
            caption = caption.trim(),
            filterName = filterName.ifBlank { "Original" },
            likes = emptyMap(),
            createdAt = System.currentTimeMillis()
        )
        ref.setValue(reel).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleLikeReel(reelId: String, currentlyLiked: Boolean): Result<Unit> = try {
        val myUid = requireUid()
        val ref = database.getReference("reels").child(reelId).child("likes").child(myUid)
        if (currentlyLiked) {
            ref.removeValue().await()
        } else {
            ref.setValue(true).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeFeedPosts(): Flow<List<FeedPost>> = callbackFlow {
        val ref = database.getReference("posts")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { it.getValue(FeedPost::class.java) }
                    .sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun publishFeedPost(
        mediaUrl: String,
        isVideo: Boolean,
        caption: String,
        author: UserProfile,
        filterName: String = "Original"
    ): Result<Unit> = try {
        val myUid = requireUid()
        val ref = database.getReference("posts").push()
        val postId = ref.key ?: UUID.randomUUID().toString()
        val post = FeedPost(
            id = postId,
            authorUid = myUid,
            authorName = author.displayName.ifBlank { author.handle },
            authorHandle = author.handle,
            authorPhotoUrl = author.photoUrl,
            mediaUrl = mediaUrl,
            isVideo = isVideo,
            caption = caption.trim(),
            filterName = filterName.ifBlank { "Original" },
            likes = emptyMap(),
            createdAt = System.currentTimeMillis()
        )
        ref.setValue(post).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleLikeFeedPost(postId: String, currentlyLiked: Boolean): Result<Unit> = try {
        val myUid = requireUid()
        val ref = database.getReference("posts").child(postId).child("likes").child(myUid)
        if (currentlyLiked) {
            ref.removeValue().await()
        } else {
            ref.setValue(true).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeIncomingCalls(myUid: String): Flow<CallSession?> = callbackFlow {
        val ref = database.getReference("userCalls").child(myUid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val ringing = snapshot.children
                    .mapNotNull { it.getValue(CallSession::class.java) }
                    .filter { it.status == "ringing" && it.calleeUid == myUid }
                    .maxByOrNull { it.createdAt }
                trySend(ringing)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(null)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeCallSession(callId: String): Flow<CallSession?> = callbackFlow {
        val ref = database.getReference("calls").child(callId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(CallSession::class.java))
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(null)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun startCall(
        caller: UserProfile,
        callee: UserProfile,
        isVideo: Boolean
    ): Result<CallSession> = try {
        val myUid = requireUid()
        val callId = database.getReference("calls").push().key ?: UUID.randomUUID().toString()
        val chatId = computeChatId(myUid, callee.uid)
        val channelName = "xflox_${chatId.take(24)}_${callId.takeLast(6)}"
        val session = CallSession(
            callId = callId,
            chatId = chatId,
            channelName = channelName,
            callerUid = myUid,
            callerName = caller.displayName,
            callerPhotoUrl = caller.photoUrl,
            calleeUid = callee.uid,
            calleeName = callee.displayName,
            calleePhotoUrl = callee.photoUrl,
            videoCall = isVideo,
            status = "ringing",
            createdAt = System.currentTimeMillis()
        )
        val updates = mapOf(
            "calls/$callId" to session,
            "userCalls/${callee.uid}/$callId" to session,
            "userCalls/$myUid/$callId" to session
        )
        database.reference.updateChildren(updates).await()
        Result.success(session)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateCallStatus(
        callId: String,
        callerUid: String,
        calleeUid: String,
        status: String
    ): Result<Unit> = try {
        requireUid()
        val updates = mapOf(
            "calls/$callId/status" to status,
            "userCalls/$callerUid/$callId/status" to status,
            "userCalls/$calleeUid/$callId/status" to status
        )
        database.reference.updateChildren(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun setAccountType(accountType: String): Result<Unit> = try {
        val uid = requireUid()
        database.getReference("users").child(uid).updateChildren(
            mapOf(
                "accountType" to accountType,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun setUserSuspended(targetUid: String, suspended: Boolean): Result<Unit> = try {
        requireUid()
        database.getReference("users").child(targetUid).updateChildren(
            mapOf(
                "isSuspended" to suspended,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun submitSupportTicket(
        category: String,
        subject: String,
        message: String,
        userProfile: UserProfile
    ): Result<Unit> = try {
        val myUid = requireUid()
        val ref = database.getReference("support_tickets").child(myUid).push()
        val ticketId = ref.key ?: UUID.randomUUID().toString()
        val ticket = SupportTicket(
            id = ticketId,
            uid = myUid,
            email = userProfile.email,
            displayName = userProfile.displayName,
            category = category.trim().ifBlank { "General" },
            subject = subject.trim(),
            message = message.trim(),
            status = "Open",
            createdAt = System.currentTimeMillis()
        )
        ref.setValue(ticket).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeUserSupportTickets(uid: String): Flow<List<SupportTicket>> = callbackFlow {
        val ref = database.getReference("support_tickets").child(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { it.getValue(SupportTicket::class.java) }
                    .sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeAllSupportTickets(): Flow<List<SupportTicket>> = callbackFlow {
        val ref = database.getReference("support_tickets")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.flatMap { userNode ->
                    userNode.children.mapNotNull { it.getValue(SupportTicket::class.java) }
                }.sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeSupportChat(userUid: String): Flow<List<SupportChatMessage>> = callbackFlow {
        val ref = database.getReference("support_chats").child(userUid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { it.getValue(SupportChatMessage::class.java) }
                    .sortedBy { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeAllSupportChats(): Flow<Map<String, List<SupportChatMessage>>> = callbackFlow {
        val ref = database.getReference("support_chats")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val map = mutableMapOf<String, List<SupportChatMessage>>()
                snapshot.children.forEach { threadSnap ->
                    val uid = threadSnap.key ?: return@forEach
                    val msgs = threadSnap.children
                        .mapNotNull { it.getValue(SupportChatMessage::class.java) }
                        .sortedBy { it.createdAt }
                    if (msgs.isNotEmpty()) {
                        map[uid] = msgs
                    }
                }
                trySend(map)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun sendSupportChatMessage(
        threadUid: String,
        senderProfile: UserProfile,
        isAdmin: Boolean,
        text: String,
        attachmentUrl: String = ""
    ): Result<Unit> = try {
        val myUid = requireUid()
        val ref = database.getReference("support_chats").child(threadUid).push()
        val msgId = ref.key ?: UUID.randomUUID().toString()
        val msg = SupportChatMessage(
            id = msgId,
            senderUid = myUid,
            senderName = senderProfile.displayName,
            senderHandle = senderProfile.handle,
            senderEmail = senderProfile.email,
            isAdmin = isAdmin,
            text = text.trim(),
            attachmentUrl = attachmentUrl,
            createdAt = System.currentTimeMillis()
        )
        ref.setValue(msg).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeActiveStories(): Flow<List<StoryItem>> = callbackFlow {
        val ref = database.getReference("stories")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val now = System.currentTimeMillis()
                val list = snapshot.children
                    .mapNotNull { it.getValue(StoryItem::class.java) }
                    .filter { it.expiresAt > now }
                    .sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun publishStory(
        mediaUrl: String,
        isVideo: Boolean,
        caption: String,
        author: UserProfile,
        filterName: String = "Original"
    ): Result<Unit> = try {
        val myUid = requireUid()
        val ref = database.getReference("stories").push()
        val storyId = ref.key ?: UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val story = StoryItem(
            id = storyId,
            authorUid = myUid,
            authorName = author.displayName.ifBlank { author.handle },
            authorHandle = author.handle,
            authorPhotoUrl = author.photoUrl,
            mediaUrl = mediaUrl,
            isVideo = isVideo,
            caption = caption.trim(),
            filterName = filterName.ifBlank { "Original" },
            createdAt = now,
            expiresAt = now + 86_400_000L
        )
        ref.setValue(story).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveVaultRecovery(questions: List<SecurityQuestionRecord>): Result<Unit> = try {
        val myUid = requireUid()
        val payload = VaultRecoveryPayload(
            questions = questions,
            updatedAt = System.currentTimeMillis()
        )
        database.getReference("users")
            .child(myUid)
            .child("vaultRecovery")
            .setValue(payload)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeVaultRecovery(uid: String): Flow<VaultRecoveryPayload> = callbackFlow {
        val ref = database.getReference("users").child(uid).child("vaultRecovery")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val payload = snapshot.getValue(VaultRecoveryPayload::class.java)
                    ?: VaultRecoveryPayload()
                trySend(payload)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(VaultRecoveryPayload())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }
}
