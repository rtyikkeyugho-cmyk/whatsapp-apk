package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CallType
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.MediaType
import com.example.data.MessageStatus
import com.example.data.UiState
import com.example.ui.components.MessageStatusTick
import com.example.ui.components.MonogramAvatar
import com.example.ui.components.SocialLinksPreviewChips
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDarkContainer
import com.example.ui.theme.LocalChatPalette
import com.example.ui.util.formatMessageTime

internal data class PendingMedia(
    val uri: Uri,
    val mediaType: MediaType,
    val displayName: String
)

@Composable
fun ChatDetailScreen(
    chat: ChatThread,
    messagesState: UiState<List<ChatMessage>>,
    isGuestMode: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onSendMediaMessage: (caption: String, mediaType: MediaType, mediaUri: String, mediaName: String) -> Unit,
    onStartCall: (CallType) -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onDeleteChat: () -> Unit,
    onEditGroup: (() -> Unit)? = null,
    onPostGroupStatus: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalChatPalette.current
    var draft by remember(chat.id) { mutableStateOf("") }
    var showEmojiBar by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var pendingMedia by remember { mutableStateOf<PendingMedia?>(null) }
    val listState = rememberLazyListState()

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val mediaType = if (mime.startsWith("video/", ignoreCase = true)) {
                MediaType.VIDEO
            } else {
                MediaType.PHOTO
            }
            val displayName = resolveDisplayName(context.contentResolver, uri)
                ?: if (mediaType == MediaType.VIDEO) "Video clip" else "Photo"
            pendingMedia = PendingMedia(uri = uri, mediaType = mediaType, displayName = displayName)
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_chat_wallpaper)
    } else {
        null
    }

    BackHandler(enabled = showBackButton) {
        onBack()
    }

    LaunchedEffect(messagesState) {
        if (messagesState is UiState.Success && messagesState.data.isNotEmpty()) {
            listState.animateScrollToItem(messagesState.data.lastIndex + 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.wallpaperBase)
            .imePadding()
    ) {
        // Conversation Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets(top = 0.dp))
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Spacer(Modifier.width(12.dp))
                }

                val isGroupChat = ChatType.fromRaw(chat.chatType) == ChatType.GROUP
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (isGroupChat && onEditGroup != null) {
                                Modifier.clickable { onEditGroup() }
                            } else Modifier
                        )
                        .testTag("chat_header_info")
                ) {
                    MonogramAvatar(
                        name = chat.peerName,
                        size = 40.dp,
                        chatType = ChatType.fromRaw(chat.chatType),
                        photoUrl = chat.photoUrl
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = chat.peerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = chat.peerAbout.ifBlank {
                                if (isGroupChat) "Tap to edit group & social links"
                                else if (isGuestMode) "Guest preview" else "Synced with cloud"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { onStartCall(CallType.VIDEO) },
                    modifier = Modifier.testTag("chat_video_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = stringResource(R.string.cd_video_call),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = { onStartCall(CallType.VOICE) },
                    modifier = Modifier.testTag("chat_voice_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Phone,
                        contentDescription = stringResource(R.string.cd_voice_call),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.cd_more_options),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (ChatType.fromRaw(chat.chatType) == ChatType.GROUP && onEditGroup != null) {
                            DropdownMenuItem(
                                text = { Text("Edit group & links") },
                                leadingIcon = { Icon(Icons.Filled.Edit, null) },
                                onClick = { menuExpanded = false; onEditGroup() },
                                modifier = Modifier.testTag("menu_edit_group")
                            )
                        }
                        if (ChatType.fromRaw(chat.chatType) == ChatType.GROUP && onPostGroupStatus != null) {
                            DropdownMenuItem(
                                text = { Text("Post group status") },
                                leadingIcon = { Icon(Icons.Filled.HistoryToggleOff, null) },
                                onClick = { menuExpanded = false; onPostGroupStatus() },
                                modifier = Modifier.testTag("menu_post_group_status")
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(if (chat.pinned) "Unpin chat" else "Pin chat") },
                            leadingIcon = { Icon(Icons.Filled.PushPin, null) },
                            onClick = { menuExpanded = false; onTogglePin() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (chat.muted) "Unmute" else "Mute") },
                            leadingIcon = { Icon(if (chat.muted) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff, null) },
                            onClick = { menuExpanded = false; onToggleMute() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete chat", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Filled.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuExpanded = false; onDeleteChat() }
                        )
                    }
                }
            }
            if (ChatType.fromRaw(chat.chatType) == ChatType.GROUP && chat.socialLinks.isNotEmpty()) {
                SocialLinksPreviewChips(
                    socialLinks = chat.socialLinks,
                    maxVisible = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Wallpaper + Messages list
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AsyncImage(
                model = R.drawable.img_chat_wallpaper,
                contentDescription = stringResource(R.string.cd_chat_wallpaper),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (palette.wallpaperOverlayAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.wallpaperBase.copy(alpha = palette.wallpaperOverlayAlpha))
                )
            }

            when (messagesState) {
                is UiState.Loading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                is UiState.Error -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                    ) {
                        Text(
                            text = messagesState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                is UiState.Success -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(key = "privacy_pill") {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isGuestMode) palette.guestBannerBg else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                    shadowElevation = 0.5.dp
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = null,
                                            tint = if (isGuestMode) palette.guestBannerContent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isGuestMode) {
                                                "Guest Mode · Sign in with Google to send messages & calls."
                                            } else {
                                                "Messages are private and synced to your account."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isGuestMode) palette.guestBannerContent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        items(messagesState.data, key = { it.id }) { message ->
                            MessageBubble(
                                message = message,
                                isGroup = ChatType.fromRaw(chat.chatType) == ChatType.GROUP
                            )
                        }
                    }
                }
            }
        }

        // Quick Emoji picker strip
        AnimatedVisibility(visible = showEmojiBar) {
            val emojis = listOf("😊", "👍", "❤️", "😂", "🔥", "🎉", "🙏", "✨", "👏", "☕")
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    emojis.forEach { emoji ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable { draft += emoji }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }

        // Bottom message composer bar with Photo/Video picker button
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Transparent)
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = { showEmojiBar = !showEmojiBar },
                        modifier = Modifier.testTag("toggle_emoji_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SentimentSatisfiedAlt,
                            contentDescription = stringResource(R.string.cd_emoji_toggle),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 4.dp, top = 12.dp, bottom = 12.dp)
                    ) {
                        if (draft.isEmpty()) {
                            Text(
                                text = stringResource(R.string.message_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = { if (it.length <= 2000) draft = it },
                            maxLines = 5,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("message_input")
                        )
                    }
                    IconButton(
                        onClick = {
                            mediaPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        modifier = Modifier.testTag("attach_media_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = "Attach photo or video",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            Surface(
                shape = CircleShape,
                color = EmeraldBright,
                shadowElevation = 3.dp,
                modifier = Modifier.size(50.dp)
            ) {
                IconButton(
                    onClick = {
                        val toSend = draft.trim()
                        if (toSend.isNotEmpty()) {
                            onSendMessage(toSend)
                            if (!isGuestMode) {
                                draft = ""
                                showEmojiBar = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("send_message_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.cd_send),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    pendingMedia?.let { media ->
        MediaCaptionComposerDialog(
            media = media,
            recipientName = chat.peerName,
            onDismiss = { pendingMedia = null },
            onSend = { caption ->
                pendingMedia = null
                onSendMediaMessage(
                    caption,
                    media.mediaType,
                    media.uri.toString(),
                    media.displayName
                )
            }
        )
    }
}

@Composable
internal fun MediaCaptionComposerDialog(
    media: PendingMedia,
    recipientName: String,
    onDismiss: () -> Unit,
    onSend: (caption: String) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    val isVideo = media.mediaType == MediaType.VIDEO

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B141A))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Image,
                            contentDescription = null,
                            tint = Color(0xFFD9FDD3),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isVideo) "Video · Add caption" else "Photo · Add caption",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }

            // Center Media Preview
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp, vertical = 84.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF1F2C34),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = media.uri,
                            contentDescription = media.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isVideo) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.35f))
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = EmeraldBright,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Video preview",
                                            tint = Color.White,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Caption Input & Send bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xDD0B141A))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "To: $recipientName",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD9FDD3),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = Color(0xFF1F2C34),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            if (caption.isEmpty()) {
                                Text(
                                    text = "Add a caption...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            }
                            BasicTextField(
                                value = caption,
                                onValueChange = { if (it.length <= 500) caption = it },
                                maxLines = 4,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                                cursorBrush = SolidColor(EmeraldBright),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("media_caption_input")
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        shape = CircleShape,
                        color = EmeraldBright,
                        modifier = Modifier.size(52.dp)
                    ) {
                        IconButton(
                            onClick = { onSend(caption) },
                            modifier = Modifier.testTag("send_media_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send media message",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    isGroup: Boolean
) {
    val palette = LocalChatPalette.current
    val isOutgoing = message.outgoing
    val mediaType = MediaType.fromRaw(message.mediaType)
    val isMedia = mediaType == MediaType.PHOTO || mediaType == MediaType.VIDEO

    val bubbleShape = if (isOutgoing) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    }

    Row(
        horizontalArrangement = if (isOutgoing) Arrangement.End else Arrangement.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = bubbleShape,
            color = if (isOutgoing) palette.outgoingBubble else palette.incomingBubble,
            shadowElevation = 0.8.dp,
            modifier = Modifier.widthIn(min = 84.dp, max = 300.dp)
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = if (isMedia) 6.dp else 12.dp,
                    vertical = if (isMedia) 6.dp else 7.dp
                )
            ) {
                if (!isOutgoing && isGroup) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = if (isMedia) 6.dp else 0.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                }

                if (isMedia) {
                    val isVideo = mediaType == MediaType.VIDEO
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(EmeraldDarkContainer, Color(0xFF1F2C34))
                                )
                            )
                    ) {
                        if (message.mediaUri.isNotBlank()) {
                            AsyncImage(
                                model = message.mediaUri,
                                contentDescription = message.mediaName.ifBlank { mediaType.name },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Image,
                                contentDescription = mediaType.name,
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        if (isVideo) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Video attachment",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Image,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isVideo) "VIDEO" else "PHOTO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    if (message.text.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                    }
                }

                if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.bubbleText,
                        modifier = Modifier.padding(horizontal = if (isMedia) 6.dp else 0.dp)
                    )
                }

                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = if (isMedia) 6.dp else 0.dp)
                ) {
                    Text(
                        text = formatMessageTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.bubbleMeta
                    )
                    if (isOutgoing) {
                        Spacer(Modifier.width(4.dp))
                        MessageStatusTick(status = MessageStatus.fromRaw(message.status))
                    }
                }
            }
        }
    }
}

internal fun resolveDisplayName(
    contentResolver: android.content.ContentResolver,
    uri: Uri
): String? {
    return try {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }
}
