package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class WhatsAppRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user operation.")
        }
        return uid
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfile(
        userId: String,
        displayName: String,
        about: String,
        email: String?,
        photoUrl: String?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val cleanName = displayName.trim().ifBlank { "WhatsApp User" }.take(80)
            val cleanAbout = about.trim().ifBlank { "Hey there! I am using WhatsApp." }.take(140)
            if (!snap.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", cleanName)
                    put("about", cleanAbout)
                    if (!photoUrl.isNullOrBlank()) put("photoUrl", photoUrl.take(1000))
                    if (!email.isNullOrBlank()) put("email", email.take(160))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val update = buildMap<String, Any> {
                    put("updatedAt", FieldValue.serverTimestamp())
                    if (about.isNotBlank() && snap.getString("about").isNullOrBlank()) {
                        put("about", cleanAbout)
                    }
                    if (!photoUrl.isNullOrBlank() && snap.getString("photoUrl").isNullOrBlank()) {
                        put("photoUrl", photoUrl.take(1000))
                    }
                    if (!email.isNullOrBlank() && snap.getString("email").isNullOrBlank()) {
                        put("email", email.take(160))
                    }
                }
                if (update.size > 1) {
                    docRef.update(update).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        about: String,
        photoUrl: String,
        socialLinks: Map<String, String>
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = displayName.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 80) { "Name must be 1-80 characters." }
            val cleanAbout = about.trim().take(140)
            val cleanPhoto = photoUrl.trim().take(1000)
            val cleanLinks = socialLinks.entries
                .filter { (k, v) -> SocialLinksCatalog.find(k) != null && v.isNotBlank() }
                .take(36)
                .associate { (k, v) -> k to v.trim().take(300) }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "about" to cleanAbout,
                    "photoUrl" to cleanPhoto,
                    "socialLinks" to cleanLinks,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeChats(userId: String): Flow<List<ChatThread>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/chats"
        emitAll(
            db.collection("users").document(uid).collection("chats")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<ChatThread> { it.pinned }
                                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun seedStarterChatsIfEmpty(userId: String, displayName: String): Result<Unit> {
        val chatsPath = "users/$userId/chats"
        return try {
            val uid = requireUserId(userId)
            val existing = db.collection("users").document(uid).collection("chats").limit(1).get().await()
            if (!existing.isEmpty) return Result.success(Unit)

            val firstName = displayName.trim().substringBefore(" ").ifBlank { "You" }
            val batch = db.batch()

            val selfChatRef = db.collection("users").document(uid).collection("chats").document("chat_notes")
            batch.set(
                selfChatRef,
                mapOf(
                    "userId" to uid,
                    "peerName" to "$firstName (You)",
                    "peerAbout" to "Message yourself · synced notes & reminders",
                    "chatType" to ChatType.NOTE.name,
                    "lastMessage" to "Welcome! Save links, notes, and drafts here.",
                    "lastSenderName" to "You",
                    "unreadCount" to 0L,
                    "pinned" to true,
                    "muted" to false,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                selfChatRef.collection("messages").document("msg_welcome"),
                mapOf(
                    "userId" to uid,
                    "senderName" to "You",
                    "text" to "Welcome! Save links, notes, and drafts here.",
                    "outgoing" to true,
                    "status" to MessageStatus.READ.name,
                    "mediaType" to MediaType.TEXT.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            val teamChatRef = db.collection("users").document(uid).collection("chats").document("chat_welcome_group")
            batch.set(
                teamChatRef,
                mapOf(
                    "userId" to uid,
                    "peerName" to "Weekend Plans",
                    "peerAbout" to "Group · Maya, Devon, Priya, You",
                    "chatType" to ChatType.GROUP.name,
                    "lastMessage" to "Saturday coffee at 10am works great!",
                    "lastSenderName" to "Maya",
                    "unreadCount" to 1L,
                    "pinned" to false,
                    "muted" to false,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                teamChatRef.collection("messages").document("msg_1"),
                mapOf(
                    "userId" to uid,
                    "senderName" to "Maya",
                    "text" to "Saturday coffee at 10am works great!",
                    "outgoing" to false,
                    "status" to MessageStatus.READ.name,
                    "mediaType" to MediaType.TEXT.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            val statusRef = db.collection("users").document(uid).collection("statuses").document("status_welcome")
            batch.set(
                statusRef,
                mapOf(
                    "userId" to uid,
                    "authorName" to displayName.trim().ifBlank { "You" }.take(80),
                    "caption" to "Just joined WhatsApp with Google Sign-In!",
                    "bgColorHex" to "#005C4B",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, chatsPath)
            Result.failure(e)
        }
    }

    suspend fun createChat(
        userId: String,
        peerName: String,
        peerAbout: String,
        chatType: ChatType,
        initialMessage: String = "",
        photoUrl: String = "",
        socialLinks: Map<String, String> = emptyMap()
    ): Result<String> {
        val path = "users/$userId/chats"
        return try {
            val uid = requireUserId(userId)
            val cleanPeer = peerName.trim()
            require(cleanPeer.isNotEmpty() && cleanPeer.length <= 80) { "Name must be 1-80 characters." }
            val cleanAbout = peerAbout.trim().take(140)
            val cleanPhoto = photoUrl.trim().take(1000)
            val cleanMsg = initialMessage.trim().take(500)
            val cleanLinks = socialLinks.entries
                .filter { (k, v) -> SocialLinksCatalog.find(k) != null && v.isNotBlank() }
                .take(36)
                .associate { (k, v) -> k to v.trim().take(300) }

            val chatRef = db.collection("users").document(uid).collection("chats").document()
            val batch = db.batch()
            val chatPayload = buildMap<String, Any> {
                put("userId", uid)
                put("peerName", cleanPeer)
                if (cleanAbout.isNotEmpty()) put("peerAbout", cleanAbout)
                if (cleanPhoto.isNotEmpty()) put("photoUrl", cleanPhoto)
                if (cleanLinks.isNotEmpty()) put("socialLinks", cleanLinks)
                put("chatType", chatType.name)
                put("lastMessage", cleanMsg.ifBlank { "Started a new conversation" })
                put("lastSenderName", if (cleanMsg.isBlank()) "System" else "You")
                put("unreadCount", 0L)
                put("pinned", false)
                put("muted", false)
                put("archived", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(chatRef, chatPayload)

            if (cleanMsg.isNotEmpty()) {
                val msgRef = chatRef.collection("messages").document()
                batch.set(
                    msgRef,
                    mapOf(
                        "userId" to uid,
                        "senderName" to "You",
                        "text" to cleanMsg,
                        "outgoing" to true,
                        "status" to MessageStatus.READ.name,
                        "mediaType" to MediaType.TEXT.name,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(chatRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGroup(
        userId: String,
        chatId: String,
        peerName: String,
        peerAbout: String,
        photoUrl: String,
        socialLinks: Map<String, String>
    ): Result<Unit> {
        val path = "users/$userId/chats/$chatId"
        return try {
            val uid = requireUserId(userId)
            val cleanPeer = peerName.trim()
            require(cleanPeer.isNotEmpty() && cleanPeer.length <= 80) { "Group name must be 1-80 characters." }
            val cleanAbout = peerAbout.trim().take(140)
            val cleanPhoto = photoUrl.trim().take(1000)
            val cleanLinks = socialLinks.entries
                .filter { (k, v) -> SocialLinksCatalog.find(k) != null && v.isNotBlank() }
                .take(36)
                .associate { (k, v) -> k to v.trim().take(300) }

            db.collection("users").document(uid).collection("chats").document(chatId)
                .update(
                    mapOf(
                        "peerName" to cleanPeer,
                        "peerAbout" to cleanAbout,
                        "photoUrl" to cleanPhoto,
                        "socialLinks" to cleanLinks,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinChat(userId: String, chat: ChatThread): Result<Unit> =
        updateChatFlags(userId, chat, pinned = !chat.pinned, muted = chat.muted, archived = chat.archived)

    suspend fun toggleMuteChat(userId: String, chat: ChatThread): Result<Unit> =
        updateChatFlags(userId, chat, pinned = chat.pinned, muted = !chat.muted, archived = chat.archived)

    suspend fun toggleArchiveChat(userId: String, chat: ChatThread): Result<Unit> =
        updateChatFlags(userId, chat, pinned = chat.pinned, muted = chat.muted, archived = !chat.archived)

    private suspend fun updateChatFlags(
        userId: String,
        chat: ChatThread,
        pinned: Boolean,
        muted: Boolean,
        archived: Boolean
    ): Result<Unit> {
        val path = "users/$userId/chats/${chat.id}"
        return try {
            val uid = requireUserId(userId)
            require(chat.id.isNotBlank()) { "Chat ID must not be blank." }
            db.collection("users").document(uid).collection("chats").document(chat.id)
                .update(
                    mapOf(
                        "pinned" to pinned,
                        "muted" to muted,
                        "archived" to archived,
                        "unreadCount" to chat.unreadCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markChatRead(userId: String, chatId: String): Result<Unit> {
        val path = "users/$userId/chats/$chatId"
        return try {
            val uid = requireUserId(userId)
            require(chatId.isNotBlank()) { "Chat ID must not be blank." }
            db.collection("users").document(uid).collection("chats").document(chatId)
                .update(
                    mapOf(
                        "unreadCount" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChat(userId: String, chatId: String): Result<Unit> {
        val path = "users/$userId/chats/$chatId"
        return try {
            val uid = requireUserId(userId)
            require(chatId.isNotBlank()) { "Chat ID must not be blank." }
            db.collection("users").document(uid).collection("chats").document(chatId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMessages(userId: String, chatId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/chats/$chatId/messages"
        emitAll(
            db.collection("users").document(uid)
                .collection("chats").document(chatId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendMessage(
        userId: String,
        chatId: String,
        senderName: String,
        text: String
    ): Result<Unit> = sendMediaMessage(
        userId = userId,
        chatId = chatId,
        senderName = senderName,
        caption = text,
        mediaType = MediaType.TEXT,
        mediaUri = "",
        mediaName = ""
    )

    suspend fun sendMediaMessage(
        userId: String,
        chatId: String,
        senderName: String,
        caption: String,
        mediaType: MediaType,
        mediaUri: String,
        mediaName: String
    ): Result<Unit> {
        val path = "users/$userId/chats/$chatId/messages"
        return try {
            val uid = requireUserId(userId)
            val cleanCaption = caption.trim().take(2000)
            val isMedia = mediaType == MediaType.PHOTO || mediaType == MediaType.VIDEO
            require(cleanCaption.isNotEmpty() || isMedia) { "Message cannot be empty." }
            val cleanSender = senderName.trim().ifBlank { "You" }.take(80)
            val cleanUri = mediaUri.trim().take(1000)
            val cleanName = mediaName.trim().take(160)

            val preview = when (mediaType) {
                MediaType.PHOTO -> if (cleanCaption.isEmpty()) "Photo" else "Photo · $cleanCaption"
                MediaType.VIDEO -> if (cleanCaption.isEmpty()) "Video" else "Video · $cleanCaption"
                MediaType.TEXT -> cleanCaption
            }.take(500)

            val chatRef = db.collection("users").document(uid).collection("chats").document(chatId)
            val msgRef = chatRef.collection("messages").document()
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("senderName", cleanSender)
                put("text", cleanCaption)
                put("outgoing", true)
                put("status", MessageStatus.READ.name)
                put("mediaType", mediaType.name)
                if (cleanUri.isNotEmpty()) put("mediaUri", cleanUri)
                if (cleanName.isNotEmpty()) put("mediaName", cleanName)
                put("createdAt", FieldValue.serverTimestamp())
            }
            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                chatRef,
                mapOf(
                    "lastMessage" to preview,
                    "lastSenderName" to "You",
                    "unreadCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeStatuses(userId: String): Flow<List<StatusUpdate>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/statuses"
        emitAll(
            db.collection("users").document(uid).collection("statuses")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun postStatus(
        userId: String,
        authorName: String,
        caption: String,
        bgColorHex: String,
        mediaType: MediaType = MediaType.TEXT,
        mediaUri: String = "",
        mediaName: String = "",
        targetType: StatusTargetType = StatusTargetType.PERSONAL,
        targetId: String = "",
        targetName: String = ""
    ): Result<Unit> {
        val path = "users/$userId/statuses"
        return try {
            val uid = requireUserId(userId)
            val cleanCaption = caption.trim().take(280)
            val isMedia = mediaType == MediaType.PHOTO || mediaType == MediaType.VIDEO
            require(cleanCaption.isNotEmpty() || isMedia) { "Status must include text or media." }
            val safeHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(bgColorHex)) bgColorHex else "#005C4B"
            val cleanUri = mediaUri.trim().take(1000)
            val cleanName = mediaName.trim().take(160)
            val cleanTargetId = targetId.trim().take(128)
            val cleanTargetName = targetName.trim().take(80)

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("authorName", authorName.trim().ifBlank { "You" }.take(80))
                put("caption", cleanCaption)
                put("bgColorHex", safeHex)
                put("mediaType", mediaType.name)
                if (cleanUri.isNotEmpty()) put("mediaUri", cleanUri)
                if (cleanName.isNotEmpty()) put("mediaName", cleanName)
                put("targetType", targetType.name)
                if (cleanTargetId.isNotEmpty()) put("targetId", cleanTargetId)
                if (cleanTargetName.isNotEmpty()) put("targetName", cleanTargetName)
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).collection("statuses").document()
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStatus(userId: String, statusId: String): Result<Unit> {
        val path = "users/$userId/statuses/$statusId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("statuses").document(statusId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeChannels(userId: String): Flow<List<UserChannel>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/channels"
        emitAll(
            db.collection("users").document(uid).collection("channels")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserChannel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createChannel(
        userId: String,
        name: String,
        description: String,
        category: String,
        accentHex: String,
        photoUrl: String = "",
        socialLinks: Map<String, String> = emptyMap()
    ): Result<Unit> {
        val path = "users/$userId/channels"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 80) { "Channel name must be 1-80 characters." }
            val cleanDesc = description.trim().take(280)
            val cleanCategory = category.trim().ifBlank { "Updates" }.take(40)
            val safeHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(accentHex)) accentHex else "#008069"
            val cleanPhoto = photoUrl.trim().take(1000)
            val cleanLinks = socialLinks.entries
                .filter { (k, v) -> SocialLinksCatalog.find(k) != null && v.isNotBlank() }
                .take(36)
                .associate { (k, v) -> k to v.trim().take(300) }

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("name", cleanName)
                put("description", cleanDesc)
                put("category", cleanCategory)
                put("accentHex", safeHex)
                if (cleanPhoto.isNotEmpty()) put("photoUrl", cleanPhoto)
                if (cleanLinks.isNotEmpty()) put("socialLinks", cleanLinks)
                put("followersCount", 1L)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).collection("channels").document()
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateChannel(
        userId: String,
        channelId: String,
        name: String,
        description: String,
        category: String,
        accentHex: String,
        photoUrl: String,
        socialLinks: Map<String, String>
    ): Result<Unit> {
        val path = "users/$userId/channels/$channelId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 80) { "Channel name must be 1-80 characters." }
            val cleanDesc = description.trim().take(280)
            val cleanCategory = category.trim().ifBlank { "Updates" }.take(40)
            val safeHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(accentHex)) accentHex else "#008069"
            val cleanPhoto = photoUrl.trim().take(1000)
            val cleanLinks = socialLinks.entries
                .filter { (k, v) -> SocialLinksCatalog.find(k) != null && v.isNotBlank() }
                .take(36)
                .associate { (k, v) -> k to v.trim().take(300) }

            db.collection("users").document(uid).collection("channels").document(channelId)
                .update(
                    mapOf(
                        "name" to cleanName,
                        "description" to cleanDesc,
                        "category" to cleanCategory,
                        "accentHex" to safeHex,
                        "photoUrl" to cleanPhoto,
                        "socialLinks" to cleanLinks,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChannel(userId: String, channelId: String): Result<Unit> {
        val path = "users/$userId/channels/$channelId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("channels").document(channelId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeChannelMessages(userId: String, channelId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/channels/$channelId/messages"
        emitAll(
            db.collection("users").document(uid)
                .collection("channels").document(channelId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendChannelMessage(
        userId: String,
        channelId: String,
        senderName: String,
        caption: String,
        mediaType: MediaType,
        mediaUri: String,
        mediaName: String
    ): Result<Unit> {
        val path = "users/$userId/channels/$channelId/messages"
        return try {
            val uid = requireUserId(userId)
            val cleanCaption = caption.trim().take(2000)
            val isMedia = mediaType == MediaType.PHOTO || mediaType == MediaType.VIDEO
            require(cleanCaption.isNotEmpty() || isMedia) { "Channel message cannot be empty." }
            val cleanSender = senderName.trim().ifBlank { "Admin" }.take(80)
            val cleanUri = mediaUri.trim().take(1000)
            val cleanName = mediaName.trim().take(160)

            val preview = when (mediaType) {
                MediaType.PHOTO -> if (cleanCaption.isEmpty()) "Photo" else "Photo · $cleanCaption"
                MediaType.VIDEO -> if (cleanCaption.isEmpty()) "Video" else "Video · $cleanCaption"
                MediaType.TEXT -> cleanCaption
            }.take(500)

            val channelRef = db.collection("users").document(uid).collection("channels").document(channelId)
            val msgRef = channelRef.collection("messages").document()
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("senderName", cleanSender)
                put("text", cleanCaption)
                put("outgoing", true)
                put("status", MessageStatus.READ.name)
                put("mediaType", mediaType.name)
                if (cleanUri.isNotEmpty()) put("mediaUri", cleanUri)
                if (cleanName.isNotEmpty()) put("mediaName", cleanName)
                put("createdAt", FieldValue.serverTimestamp())
            }
            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                channelRef,
                mapOf(
                    "lastMessage" to preview,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChannelMessage(userId: String, channelId: String, messageId: String): Result<Unit> {
        val path = "users/$userId/channels/$channelId/messages/$messageId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid)
                .collection("channels").document(channelId)
                .collection("messages").document(messageId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCalls(userId: String): Flow<List<CallLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/calls"
        emitAll(
            db.collection("users").document(uid).collection("calls")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CallLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun logCall(
        userId: String,
        peerName: String,
        callType: CallType,
        direction: CallDirection,
        durationSec: Long
    ): Result<Unit> {
        val path = "users/$userId/calls"
        return try {
            val uid = requireUserId(userId)
            val cleanPeer = peerName.trim().ifBlank { "Contact" }.take(80)
            val safeDuration = durationSec.coerceIn(0L, 86400L)
            db.collection("users").document(uid).collection("calls").document()
                .set(
                    mapOf(
                        "userId" to uid,
                        "peerName" to cleanPeer,
                        "callType" to callType.name,
                        "direction" to direction.name,
                        "durationSec" to safeDuration,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCall(userId: String, callId: String): Result<Unit> {
        val path = "users/$userId/calls/$callId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("calls").document(callId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCallLinks(userId: String): Flow<List<CallLink>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/call_links"
        emitAll(
            db.collection("users").document(uid).collection("call_links")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CallLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createCallLink(userId: String, callType: CallType): Result<CallLink> {
        val path = "users/$userId/call_links"
        return try {
            val uid = requireUserId(userId)
            val code = UUID.randomUUID().toString().replace("-", "").take(12)
            val url = "https://call.whatsapp.chat/$code"
            val docRef = db.collection("users").document(uid).collection("call_links").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "linkCode" to code,
                    "callType" to callType.name,
                    "url" to url,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                CallLink(
                    id = docRef.id,
                    userId = uid,
                    linkCode = code,
                    callType = callType.name,
                    url = url,
                    createdAt = Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCallLink(userId: String, linkId: String): Result<Unit> {
        val path = "users/$userId/call_links/$linkId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("call_links").document(linkId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
