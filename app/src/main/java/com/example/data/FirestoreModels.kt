package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ChatType {
    DIRECT,
    GROUP,
    NOTE;

    companion object {
        fun fromRaw(raw: String): ChatType =
            entries.firstOrNull { it.name == raw } ?: DIRECT
    }
}

enum class MessageStatus {
    SENT,
    DELIVERED,
    READ;

    companion object {
        fun fromRaw(raw: String): MessageStatus =
            entries.firstOrNull { it.name == raw } ?: SENT
    }
}

enum class MediaType {
    TEXT,
    PHOTO,
    VIDEO;

    companion object {
        fun fromRaw(raw: String): MediaType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class StatusTargetType {
    PERSONAL,
    GROUP,
    CHANNEL;

    companion object {
        fun fromRaw(raw: String): StatusTargetType =
            entries.firstOrNull { it.name == raw } ?: PERSONAL
    }
}

enum class CallType {
    VOICE,
    VIDEO;

    companion object {
        fun fromRaw(raw: String): CallType =
            entries.firstOrNull { it.name == raw } ?: VOICE
    }
}

enum class CallDirection {
    OUTGOING,
    INCOMING,
    MISSED;

    companion object {
        fun fromRaw(raw: String): CallDirection =
            entries.firstOrNull { it.name == raw } ?: OUTGOING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val about: String = "Hey there! I am using WhatsApp.",
    val photoUrl: String = "",
    val socialLinks: Map<String, String> = emptyMap(),
    val email: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerName: String = "",
    val peerAbout: String = "",
    val photoUrl: String = "",
    val socialLinks: Map<String, String> = emptyMap(),
    val chatType: String = ChatType.DIRECT.name,
    val lastMessage: String = "",
    val lastSenderName: String = "",
    val unreadCount: Long = 0L,
    val pinned: Boolean = false,
    val muted: Boolean = false,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderName: String = "",
    val text: String = "",
    val outgoing: Boolean = true,
    val status: String = MessageStatus.SENT.name,
    val mediaType: String = MediaType.TEXT.name,
    val mediaUri: String = "",
    val mediaName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StatusUpdate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val caption: String = "",
    val bgColorHex: String = "#005C4B",
    val mediaType: String = MediaType.TEXT.name,
    val mediaUri: String = "",
    val mediaName: String = "",
    val targetType: String = StatusTargetType.PERSONAL.name,
    val targetId: String = "",
    val targetName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerName: String = "",
    val callType: String = CallType.VOICE.name,
    val direction: String = CallDirection.OUTGOING.name,
    val durationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserChannel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "Updates",
    val accentHex: String = "#008069",
    val photoUrl: String = "",
    val socialLinks: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val followersCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallLink(
    @DocumentId val id: String = "",
    val userId: String = "",
    val linkCode: String = "",
    val callType: String = CallType.VIDEO.name,
    val url: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CommunityGroup(
    val id: String,
    val name: String,
    val subtitle: String,
    val membersCount: Int,
    val announcement: String,
    val timeLabel: String
)

data class ChannelPreview(
    val id: String,
    val name: String,
    val followersLabel: String,
    val latestPost: String,
    val verified: Boolean = true
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
