package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CallDirection
import com.example.data.CallLink
import com.example.data.CallLog
import com.example.data.CallType
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.GuestSampleData
import com.example.data.MediaType
import com.example.data.MessageStatus
import com.example.data.StatusTargetType
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.data.UserChannel
import com.example.data.UserProfile
import com.example.data.WhatsAppRepository
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class HomeTab(val label: String) {
    CHATS("Chats"),
    UPDATES("Updates"),
    COMMUNITIES("Communities"),
    CALLS("Calls")
}

enum class ChatFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    PINNED("Pinned"),
    GROUPS("Groups"),
    ARCHIVED("Archived")
}

@OptIn(ExperimentalCoroutinesApi::class)
class WhatsAppViewModel(
    private val repository: WhatsAppRepository?,
    val isGuestMode: Boolean,
    val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    initialPhotoUrl: String,
    initialAbout: String
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(HomeTab.CHATS)
    val selectedTab: StateFlow<HomeTab> = _selectedTab.asStateFlow()

    private val _selectedFilter = MutableStateFlow(ChatFilter.ALL)
    val selectedFilter: StateFlow<ChatFilter> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    private val _activeChannelId = MutableStateFlow<String?>(null)
    val activeChannelId: StateFlow<String?> = _activeChannelId.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _latestCallLink = MutableStateFlow<CallLink?>(null)
    val latestCallLink: StateFlow<CallLink?> = _latestCallLink.asStateFlow()

    // Guest-mode in-memory state (never touches Firestore)
    private val _guestProfile = MutableStateFlow(
        GuestSampleData.profile.copy(
            displayName = initialDisplayName.ifBlank { "Guest User" },
            about = initialAbout.ifBlank { "Exploring WhatsApp locally" }
        )
    )
    private val _guestChats = MutableStateFlow(GuestSampleData.starterChats)
    private val _guestMessages = MutableStateFlow(GuestSampleData.starterMessages)
    private val _guestStatuses = MutableStateFlow(GuestSampleData.starterStatuses)
    private val _guestCalls = MutableStateFlow(GuestSampleData.starterCalls)
    private val _guestChannels = MutableStateFlow<List<UserChannel>>(emptyList())
    private val _guestChannelMessages = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    private val _guestCallLinks = MutableStateFlow<List<CallLink>>(emptyList())

    val profileState: StateFlow<UserProfile> = if (isGuestMode || repository == null) {
        _guestProfile.asStateFlow()
    } else {
        repository.observeProfile(currentUserId)
            .map { profile ->
                profile ?: UserProfile(
                    id = currentUserId,
                    userId = currentUserId,
                    displayName = initialDisplayName.ifBlank { "WhatsApp User" },
                    about = initialAbout.ifBlank { "Hey there! I am using WhatsApp." },
                    photoUrl = initialPhotoUrl,
                    email = initialEmail
                )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing profile", fsError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UserProfile(
                    id = currentUserId,
                    userId = currentUserId,
                    displayName = initialDisplayName.ifBlank { "WhatsApp User" },
                    about = initialAbout.ifBlank { "Hey there! I am using WhatsApp." },
                    photoUrl = initialPhotoUrl,
                    email = initialEmail
                )
            )
    }

    val chatsState: StateFlow<UiState<List<ChatThread>>> = if (isGuestMode || repository == null) {
        _guestChats
            .map<List<ChatThread>, UiState<List<ChatThread>>> { list ->
                UiState.Success(
                    list.sortedWith(
                        compareByDescending<ChatThread> { it.pinned }
                            .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    )
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(GuestSampleData.starterChats))
    } else {
        repository.observeChats(currentUserId)
            .map<List<ChatThread>, UiState<List<ChatThread>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Error observing chats", root)
                emit(UiState.Error(friendlyFirestoreMessage(root, "Could not load chats.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    }

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = if (isGuestMode || repository == null) {
        _activeChatId.flatMapLatest { chatId ->
            if (chatId == null) flowOf(UiState.Success(emptyList()))
            else _guestMessages.map { map -> UiState.Success(map[chatId].orEmpty()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))
    } else {
        _activeChatId.flatMapLatest { chatId ->
            if (chatId == null) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(currentUserId, chatId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        val root = fsError ?: error
                        Log.w(TAG, "Error observing messages", root)
                        emit(UiState.Error(friendlyFirestoreMessage(root, "Could not load messages.")))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    }

    val statusesState: StateFlow<UiState<List<StatusUpdate>>> = if (isGuestMode || repository == null) {
        _guestStatuses
            .map<List<StatusUpdate>, UiState<List<StatusUpdate>>> { list ->
                UiState.Success(list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) })
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(GuestSampleData.starterStatuses))
    } else {
        repository.observeStatuses(currentUserId)
            .map<List<StatusUpdate>, UiState<List<StatusUpdate>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Error observing statuses", root)
                emit(UiState.Error(friendlyFirestoreMessage(root, "Could not load status updates.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    }

    val channelsState: StateFlow<UiState<List<UserChannel>>> = if (isGuestMode || repository == null) {
        _guestChannels
            .map<List<UserChannel>, UiState<List<UserChannel>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))
    } else {
        repository.observeChannels(currentUserId)
            .map<List<UserChannel>, UiState<List<UserChannel>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Error observing channels", root)
                emit(UiState.Error(friendlyFirestoreMessage(root, "Could not load channels.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    }

    val channelMessagesState: StateFlow<UiState<List<ChatMessage>>> = if (isGuestMode || repository == null) {
        _activeChannelId.flatMapLatest { channelId ->
            if (channelId == null) flowOf(UiState.Success(emptyList()))
            else _guestChannelMessages.map { map -> UiState.Success(map[channelId].orEmpty()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))
    } else {
        _activeChannelId.flatMapLatest { channelId ->
            if (channelId == null) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            } else {
                repository.observeChannelMessages(currentUserId, channelId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        val root = fsError ?: error
                        Log.w(TAG, "Error observing channel messages", root)
                        emit(UiState.Error(friendlyFirestoreMessage(root, "Could not load channel messages.")))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    }

    val callsState: StateFlow<UiState<List<CallLog>>> = if (isGuestMode || repository == null) {
        _guestCalls
            .map<List<CallLog>, UiState<List<CallLog>>> { list ->
                UiState.Success(list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) })
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(GuestSampleData.starterCalls))
    } else {
        repository.observeCalls(currentUserId)
            .map<List<CallLog>, UiState<List<CallLog>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Error observing calls", root)
                emit(UiState.Error(friendlyFirestoreMessage(root, "Could not load call history.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    }

    val callLinksState: StateFlow<UiState<List<CallLink>>> = if (isGuestMode || repository == null) {
        _guestCallLinks
            .map<List<CallLink>, UiState<List<CallLink>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))
    } else {
        repository.observeCallLinks(currentUserId)
            .map<List<CallLink>, UiState<List<CallLink>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Error observing call links", root)
                emit(UiState.Error(friendlyFirestoreMessage(root, "Could not load call links.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    }

    init {
        if (!isGuestMode && repository != null) {
            viewModelScope.launch {
                repository.ensureProfile(
                    userId = currentUserId,
                    displayName = initialDisplayName,
                    about = initialAbout,
                    email = initialEmail,
                    photoUrl = initialPhotoUrl
                )
                repository.seedStarterChatsIfEmpty(currentUserId, initialDisplayName)
            }
        }
    }

    fun selectTab(tab: HomeTab) {
        _selectedTab.value = tab
    }

    fun selectFilter(filter: ChatFilter) {
        _selectedFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openChat(chat: ChatThread) {
        _activeChannelId.value = null
        _activeChatId.value = chat.id
        if (chat.unreadCount > 0L) {
            if (isGuestMode || repository == null) {
                _guestChats.update { list ->
                    list.map { if (it.id == chat.id) it.copy(unreadCount = 0L) else it }
                }
            } else {
                viewModelScope.launch {
                    repository.markChatRead(currentUserId, chat.id)
                }
            }
        }
    }

    fun closeChat() {
        _activeChatId.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearLatestCallLink() {
        _latestCallLink.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun sendMessage(chatId: String, text: String) {
        sendMediaMessage(
            chatId = chatId,
            caption = text,
            mediaType = MediaType.TEXT,
            mediaUri = "",
            mediaName = ""
        )
    }

    fun sendMediaMessage(
        chatId: String,
        caption: String,
        mediaType: MediaType,
        mediaUri: String,
        mediaName: String
    ) {
        val clean = caption.trim()
        val isMedia = mediaType == MediaType.PHOTO || mediaType == MediaType.VIDEO
        if (clean.isEmpty() && !isMedia) return
        val senderName = profileState.value.displayName.ifBlank { "You" }
        if (isGuestMode || repository == null) {
            val now = Timestamp.now()
            val preview = when (mediaType) {
                MediaType.PHOTO -> if (clean.isEmpty()) "Photo" else "Photo · $clean"
                MediaType.VIDEO -> if (clean.isEmpty()) "Video" else "Video · $clean"
                MediaType.TEXT -> clean
            }
            val newMsg = ChatMessage(
                id = "gm_${UUID.randomUUID().toString().take(8)}",
                userId = "guest",
                senderName = senderName,
                text = clean,
                outgoing = true,
                status = MessageStatus.READ.name,
                mediaType = mediaType.name,
                mediaUri = mediaUri,
                mediaName = mediaName,
                createdAt = now
            )
            _guestMessages.update { map ->
                map + (chatId to (map[chatId].orEmpty() + newMsg))
            }
            _guestChats.update { list ->
                list.map {
                    if (it.id == chatId) {
                        it.copy(
                            lastMessage = preview.take(500),
                            lastSenderName = "You",
                            unreadCount = 0L,
                            updatedAt = now
                        )
                    } else it
                }
            }
        } else {
            viewModelScope.launch {
                repository.sendMediaMessage(
                    userId = currentUserId,
                    chatId = chatId,
                    senderName = senderName,
                    caption = clean,
                    mediaType = mediaType,
                    mediaUri = mediaUri,
                    mediaName = mediaName
                ).onFailure {
                    _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not send message.")
                }
            }
        }
    }

    fun createChat(
        peerName: String,
        peerAbout: String,
        chatType: ChatType,
        initialMessage: String = "",
        openAfterCreate: Boolean = true,
        photoUrl: String = "",
        socialLinks: Map<String, String> = emptyMap()
    ) {
        val cleanPeer = peerName.trim()
        if (cleanPeer.isEmpty()) {
            _snackbarMessage.value = "Please enter a name."
            return
        }
        if (isGuestMode || repository == null) {
            val now = Timestamp.now()
            val id = "gc_${UUID.randomUUID().toString().take(8)}"
            val cleanMsg = initialMessage.trim()
            val thread = ChatThread(
                id = id,
                userId = "guest",
                peerName = cleanPeer.take(80),
                peerAbout = peerAbout.trim().take(140),
                photoUrl = photoUrl.trim().take(1000),
                socialLinks = socialLinks.filterValues { it.isNotBlank() }.entries.take(36).associate { it.key to it.value },
                chatType = chatType.name,
                lastMessage = cleanMsg.ifBlank { "Started a new conversation" },
                lastSenderName = if (cleanMsg.isBlank()) "System" else "You",
                unreadCount = 0L,
                pinned = false,
                muted = false,
                archived = false,
                createdAt = now,
                updatedAt = now
            )
            _guestChats.update { listOf(thread) + it }
            if (cleanMsg.isNotEmpty()) {
                val msg = ChatMessage(
                    id = "gm_${UUID.randomUUID().toString().take(8)}",
                    userId = "guest",
                    senderName = "You",
                    text = cleanMsg,
                    outgoing = true,
                    status = MessageStatus.READ.name,
                    mediaType = MediaType.TEXT.name,
                    createdAt = now
                )
                _guestMessages.update { it + (id to listOf(msg)) }
            }
            if (openAfterCreate) _activeChatId.value = id
        } else {
            viewModelScope.launch {
                repository.createChat(currentUserId, cleanPeer, peerAbout, chatType, initialMessage, photoUrl, socialLinks)
                    .onSuccess { id ->
                        if (openAfterCreate) _activeChatId.value = id
                    }
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not create chat.") }
            }
        }
    }

    fun createGroup(name: String, description: String, members: List<String>, photoUrl: String = "") {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            _snackbarMessage.value = "Please enter a group name."
            return
        }
        val memberList = (members + "You").distinct().joinToString(", ")
        val subtitle = buildString {
            append("Group · ")
            append(memberList)
            if (description.isNotBlank()) {
                append(" · ")
                append(description.trim())
            }
        }.take(140)
        val welcomeMsg = if (description.isNotBlank()) {
            "Created group \"$cleanName\" — ${description.trim()}"
        } else {
            "Created group \"$cleanName\" with $memberList"
        }
        createChat(
            peerName = cleanName,
            peerAbout = subtitle,
            chatType = ChatType.GROUP,
            initialMessage = welcomeMsg,
            openAfterCreate = true,
            photoUrl = photoUrl
        )
        _snackbarMessage.value = "Group \"$cleanName\" created!"
    }

    fun updateGroup(
        chatId: String,
        name: String,
        description: String,
        photoUrl: String,
        socialLinks: Map<String, String>
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            _snackbarMessage.value = "Group name cannot be empty."
            return
        }
        val cleanDesc = description.trim().take(140)
        val cleanPhoto = photoUrl.trim().take(1000)
        val cleanLinks = socialLinks.filterValues { it.isNotBlank() }.entries.take(36).associate { it.key to it.value.trim().take(300) }
        if (isGuestMode || repository == null) {
            _guestChats.update { list ->
                list.map {
                    if (it.id == chatId) it.copy(
                        peerName = cleanName.take(80),
                        peerAbout = cleanDesc,
                        photoUrl = cleanPhoto,
                        socialLinks = cleanLinks
                    ) else it
                }
            }
            _snackbarMessage.value = "Group updated locally"
        } else {
            viewModelScope.launch {
                repository.updateGroup(currentUserId, chatId, cleanName, cleanDesc, cleanPhoto, cleanLinks)
                    .onSuccess { _snackbarMessage.value = "Group saved!" }
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not update group.") }
            }
        }
    }

    fun createChannel(
        name: String,
        description: String,
        category: String,
        accentHex: String,
        photoUrl: String = ""
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            _snackbarMessage.value = "Please enter a channel name."
            return
        }
        if (isGuestMode || repository == null) {
            val ch = UserChannel(
                id = "gch_${UUID.randomUUID().toString().take(8)}",
                userId = "guest",
                name = cleanName.take(80),
                description = description.trim().take(280),
                category = category.ifBlank { "Updates" },
                accentHex = accentHex,
                photoUrl = photoUrl.trim().take(1000),
                followersCount = 1L,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            _guestChannels.update { listOf(ch) + it }
            _snackbarMessage.value = "Channel created"
        } else {
            viewModelScope.launch {
                repository.createChannel(currentUserId, cleanName, description, category, accentHex, photoUrl)
                    .onSuccess { _snackbarMessage.value = "Channel \"$cleanName\" created!" }
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not create channel.") }
            }
        }
    }

    fun updateChannel(
        channelId: String,
        name: String,
        description: String,
        category: String,
        accentHex: String,
        photoUrl: String,
        socialLinks: Map<String, String>
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            _snackbarMessage.value = "Channel name cannot be empty."
            return
        }
        val cleanDesc = description.trim().take(280)
        val cleanCat = category.ifBlank { "Updates" }
        val cleanPhoto = photoUrl.trim().take(1000)
        val cleanLinks = socialLinks.filterValues { it.isNotBlank() }.entries.take(36).associate { it.key to it.value.trim().take(300) }
        if (isGuestMode || repository == null) {
            _guestChannels.update { list ->
                list.map {
                    if (it.id == channelId) it.copy(
                        name = cleanName.take(80),
                        description = cleanDesc,
                        category = cleanCat,
                        accentHex = accentHex,
                        photoUrl = cleanPhoto,
                        socialLinks = cleanLinks,
                        updatedAt = Timestamp.now()
                    ) else it
                }
            }
            _snackbarMessage.value = "Channel updated locally"
        } else {
            viewModelScope.launch {
                repository.updateChannel(currentUserId, channelId, cleanName, cleanDesc, cleanCat, accentHex, cleanPhoto, cleanLinks)
                    .onSuccess { _snackbarMessage.value = "Channel saved!" }
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not update channel.") }
            }
        }
    }

    fun openChannel(channel: UserChannel) {
        _activeChatId.value = null
        _activeChannelId.value = channel.id
    }

    fun closeChannel() {
        _activeChannelId.value = null
    }

    fun sendChannelMessage(
        channelId: String,
        caption: String,
        mediaType: MediaType,
        mediaUri: String,
        mediaName: String
    ) {
        val clean = caption.trim()
        val isMedia = mediaType == MediaType.PHOTO || mediaType == MediaType.VIDEO
        if (clean.isEmpty() && !isMedia) return
        val senderName = profileState.value.displayName.ifBlank { "Admin" }
        val preview = when (mediaType) {
            MediaType.PHOTO -> if (clean.isEmpty()) "Photo" else "Photo · $clean"
            MediaType.VIDEO -> if (clean.isEmpty()) "Video" else "Video · $clean"
            MediaType.TEXT -> clean
        }.take(500)
        if (isGuestMode || repository == null) {
            val now = Timestamp.now()
            val newMsg = ChatMessage(
                id = "gcm_${UUID.randomUUID().toString().take(8)}",
                userId = "guest",
                senderName = senderName,
                text = clean,
                outgoing = true,
                status = MessageStatus.READ.name,
                mediaType = mediaType.name,
                mediaUri = mediaUri,
                mediaName = mediaName,
                createdAt = now
            )
            _guestChannelMessages.update { map ->
                map + (channelId to (map[channelId].orEmpty() + newMsg))
            }
            _guestChannels.update { list ->
                list.map { if (it.id == channelId) it.copy(lastMessage = preview, updatedAt = now) else it }
            }
        } else {
            viewModelScope.launch {
                repository.sendChannelMessage(
                    userId = currentUserId,
                    channelId = channelId,
                    senderName = senderName,
                    caption = clean,
                    mediaType = mediaType,
                    mediaUri = mediaUri,
                    mediaName = mediaName
                ).onFailure {
                    _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not send channel message.")
                }
            }
        }
    }

    fun deleteChannelMessage(channelId: String, messageId: String) {
        if (isGuestMode || repository == null) {
            _guestChannelMessages.update { map ->
                map + (channelId to map[channelId].orEmpty().filterNot { it.id == messageId })
            }
        } else {
            viewModelScope.launch {
                repository.deleteChannelMessage(currentUserId, channelId, messageId)
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not delete message.") }
            }
        }
    }

    fun deleteChannel(channelId: String) {
        if (_activeChannelId.value == channelId) _activeChannelId.value = null
        if (isGuestMode || repository == null) {
            _guestChannels.update { list -> list.filterNot { it.id == channelId } }
            _guestChannelMessages.update { it - channelId }
        } else {
            viewModelScope.launch {
                repository.deleteChannel(currentUserId, channelId)
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not delete channel.") }
            }
        }
    }

    fun createCallLink(callType: CallType) {
        if (isGuestMode || repository == null) {
            val code = UUID.randomUUID().toString().replace("-", "").take(12)
            val link = CallLink(
                id = "gl_$code",
                userId = "guest",
                linkCode = code,
                callType = callType.name,
                url = "https://call.whatsapp.chat/$code",
                createdAt = Timestamp.now()
            )
            _guestCallLinks.update { listOf(link) + it }
            _latestCallLink.value = link
        } else {
            viewModelScope.launch {
                repository.createCallLink(currentUserId, callType)
                    .onSuccess { link -> _latestCallLink.value = link }
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not create call link.") }
            }
        }
    }

    fun deleteCallLink(linkId: String) {
        if (isGuestMode || repository == null) {
            _guestCallLinks.update { list -> list.filterNot { it.id == linkId } }
        } else {
            viewModelScope.launch {
                repository.deleteCallLink(currentUserId, linkId)
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not delete call link.") }
            }
        }
    }

    fun togglePin(chat: ChatThread) {
        if (isGuestMode || repository == null) {
            _guestChats.update { list ->
                list.map { if (it.id == chat.id) it.copy(pinned = !it.pinned) else it }
            }
        } else {
            viewModelScope.launch {
                repository.togglePinChat(currentUserId, chat)
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not update chat.") }
            }
        }
    }

    fun toggleMute(chat: ChatThread) {
        if (isGuestMode || repository == null) {
            _guestChats.update { list ->
                list.map { if (it.id == chat.id) it.copy(muted = !it.muted) else it }
            }
        } else {
            viewModelScope.launch {
                repository.toggleMuteChat(currentUserId, chat)
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not update chat.") }
            }
        }
    }

    fun toggleArchive(chat: ChatThread) {
        if (isGuestMode || repository == null) {
            _guestChats.update { list ->
                list.map { if (it.id == chat.id) it.copy(archived = !it.archived) else it }
            }
        } else {
            viewModelScope.launch {
                repository.toggleArchiveChat(currentUserId, chat)
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not update chat.") }
            }
        }
    }

    fun deleteChat(chatId: String) {
        if (_activeChatId.value == chatId) _activeChatId.value = null
        if (isGuestMode || repository == null) {
            _guestChats.update { list -> list.filterNot { it.id == chatId } }
            _guestMessages.update { it - chatId }
        } else {
            viewModelScope.launch {
                repository.deleteChat(currentUserId, chatId)
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not delete chat.") }
            }
        }
    }

    fun postStatus(
        caption: String,
        bgColorHex: String,
        mediaType: MediaType = MediaType.TEXT,
        mediaUri: String = "",
        mediaName: String = "",
        targetType: StatusTargetType = StatusTargetType.PERSONAL,
        targetId: String = "",
        targetName: String = ""
    ) {
        val clean = caption.trim()
        val isMedia = mediaType == MediaType.PHOTO || mediaType == MediaType.VIDEO
        if (clean.isEmpty() && !isMedia) return
        val author = profileState.value.displayName.ifBlank { "You" }
        val targetLabel = when (targetType) {
            StatusTargetType.PERSONAL -> "Status update posted!"
            StatusTargetType.GROUP -> "Posted to group ${targetName.ifBlank { "status" }}!"
            StatusTargetType.CHANNEL -> "Posted to channel ${targetName.ifBlank { "status" }}!"
        }
        if (isGuestMode || repository == null) {
            val status = StatusUpdate(
                id = "gs_${UUID.randomUUID().toString().take(8)}",
                userId = "guest",
                authorName = author,
                caption = clean.take(280),
                bgColorHex = bgColorHex,
                mediaType = mediaType.name,
                mediaUri = mediaUri.take(1000),
                mediaName = mediaName.take(160),
                targetType = targetType.name,
                targetId = targetId.take(128),
                targetName = targetName.take(80),
                createdAt = Timestamp.now()
            )
            _guestStatuses.update { listOf(status) + it }
            _snackbarMessage.value = "$targetLabel (Guest Mode)"
        } else {
            viewModelScope.launch {
                repository.postStatus(
                    userId = currentUserId,
                    authorName = author,
                    caption = clean,
                    bgColorHex = bgColorHex,
                    mediaType = mediaType,
                    mediaUri = mediaUri,
                    mediaName = mediaName,
                    targetType = targetType,
                    targetId = targetId,
                    targetName = targetName
                )
                    .onSuccess { _snackbarMessage.value = targetLabel }
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not post status.") }
            }
        }
    }

    fun deleteStatus(statusId: String) {
        if (isGuestMode || repository == null) {
            _guestStatuses.update { list -> list.filterNot { it.id == statusId } }
        } else {
            viewModelScope.launch {
                repository.deleteStatus(currentUserId, statusId)
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not remove status.") }
            }
        }
    }

    fun logCall(peerName: String, callType: CallType, durationSec: Long) {
        if (isGuestMode || repository == null) {
            val entry = CallLog(
                id = "gcall_${UUID.randomUUID().toString().take(8)}",
                userId = "guest",
                peerName = peerName.take(80),
                callType = callType.name,
                direction = CallDirection.OUTGOING.name,
                durationSec = durationSec.coerceIn(0L, 86400L),
                createdAt = Timestamp.now()
            )
            _guestCalls.update { listOf(entry) + it }
        } else {
            viewModelScope.launch {
                repository.logCall(currentUserId, peerName, callType, CallDirection.OUTGOING, durationSec)
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not save call log.") }
            }
        }
    }

    fun deleteCall(callId: String) {
        if (isGuestMode || repository == null) {
            _guestCalls.update { list -> list.filterNot { it.id == callId } }
        } else {
            viewModelScope.launch {
                repository.deleteCall(currentUserId, callId)
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not delete call log.") }
            }
        }
    }

    fun updateProfile(
        displayName: String,
        about: String,
        photoUrl: String,
        socialLinks: Map<String, String>
    ) {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) {
            _snackbarMessage.value = "Display name cannot be empty."
            return
        }
        val cleanAbout = about.trim().take(140)
        val cleanPhoto = photoUrl.trim().take(1000)
        val cleanLinks = socialLinks.filterValues { it.isNotBlank() }.entries.take(36).associate { it.key to it.value.trim().take(300) }
        if (isGuestMode || repository == null) {
            _guestProfile.update {
                it.copy(
                    displayName = cleanName.take(80),
                    about = cleanAbout,
                    photoUrl = cleanPhoto,
                    socialLinks = cleanLinks
                )
            }
            _snackbarMessage.value = "Profile updated locally"
        } else {
            viewModelScope.launch {
                repository.updateProfile(currentUserId, cleanName, cleanAbout, cleanPhoto, cleanLinks)
                    .onSuccess { _snackbarMessage.value = "Profile saved!" }
                    .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not save profile.") }
            }
        }
    }

    companion object {
        private const val TAG = "WhatsAppVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
