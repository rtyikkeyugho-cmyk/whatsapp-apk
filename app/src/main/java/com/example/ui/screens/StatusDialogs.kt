package com.example.ui.screens

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChatThread
import com.example.data.MediaType
import com.example.data.StatusTargetType
import com.example.data.StatusUpdate
import com.example.data.UserChannel
import com.example.ui.components.MonogramAvatar
import com.example.ui.theme.EmeraldBright
import com.example.ui.util.formatChatTime
import com.example.ui.util.parseHexColor

data class StatusTargetPreset(
    val type: StatusTargetType,
    val id: String = "",
    val name: String = ""
)

@Composable
fun StatusComposerDialog(
    groups: List<ChatThread>,
    channels: List<UserChannel>,
    initialTarget: StatusTargetPreset = StatusTargetPreset(StatusTargetType.PERSONAL),
    onDismiss: () -> Unit,
    onPost: (
        caption: String,
        bgHex: String,
        mediaType: MediaType,
        mediaUri: String,
        mediaName: String,
        targetType: StatusTargetType,
        targetId: String,
        targetName: String
    ) -> Unit
) {
    val context = LocalContext.current
    val swatches = listOf("#005C4B", "#008069", "#1E4B6E", "#5A3E78", "#B34233", "#2E3A40")
    var caption by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(swatches.first()) }
    var mediaType by remember { mutableStateOf(MediaType.TEXT) }
    var mediaUri by remember { mutableStateOf<Uri?>(null) }
    var mediaName by remember { mutableStateOf("") }

    var targetType by remember(initialTarget) { mutableStateOf(initialTarget.type) }
    var selectedTargetId by remember(initialTarget) {
        mutableStateOf(
            when {
                initialTarget.id.isNotEmpty() -> initialTarget.id
                initialTarget.type == StatusTargetType.GROUP -> groups.firstOrNull()?.id.orEmpty()
                initialTarget.type == StatusTargetType.CHANNEL -> channels.firstOrNull()?.id.orEmpty()
                else -> ""
            }
        )
    }
    var selectedTargetName by remember(initialTarget) {
        mutableStateOf(
            when {
                initialTarget.name.isNotEmpty() -> initialTarget.name
                initialTarget.type == StatusTargetType.GROUP -> groups.firstOrNull()?.peerName.orEmpty()
                initialTarget.type == StatusTargetType.CHANNEL -> channels.firstOrNull()?.name.orEmpty()
                else -> ""
            }
        )
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val pickedType = if (mime.startsWith("video/", ignoreCase = true)) {
                MediaType.VIDEO
            } else {
                MediaType.PHOTO
            }
            mediaUri = uri
            mediaType = pickedType
            mediaName = resolveStatusMediaName(context.contentResolver, uri)
                ?: if (pickedType == MediaType.VIDEO) "Status video" else "Status photo"
        }
    }

    val bgColor = parseHexColor(selectedHex)
    val hasMedia = mediaUri != null && (mediaType == MediaType.PHOTO || mediaType == MediaType.VIDEO)
    val targetReady = when (targetType) {
        StatusTargetType.PERSONAL -> true
        StatusTargetType.GROUP -> selectedTargetId.isNotBlank() && selectedTargetName.isNotBlank()
        StatusTargetType.CHANNEL -> selectedTargetId.isNotBlank() && selectedTargetName.isNotBlank()
    }
    val canPost = (caption.trim().isNotEmpty() || hasMedia) && targetReady

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (hasMedia) Color(0xFF0B141A) else bgColor)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            // Optional full-bleed background photo/video preview
            if (hasMedia) {
                AsyncImage(
                    model = mediaUri,
                    contentDescription = mediaName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.65f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                )
                if (mediaType == MediaType.VIDEO) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        border = BorderStroke(2.dp, Color.White),
                        modifier = Modifier
                            .size(64.dp)
                            .align(Alignment.Center)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Video status preview",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Top Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = Color.White
                        )
                    }
                    Text(
                        text = when (targetType) {
                            StatusTargetType.PERSONAL -> "New status"
                            StatusTargetType.GROUP -> "Group status"
                            StatusTargetType.CHANNEL -> "Channel status"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Button(
                        onClick = {
                            onPost(
                                caption,
                                selectedHex,
                                mediaType,
                                mediaUri?.toString().orEmpty(),
                                mediaName,
                                targetType,
                                if (targetType == StatusTargetType.PERSONAL) "" else selectedTargetId,
                                if (targetType == StatusTargetType.PERSONAL) "" else selectedTargetName
                            )
                        },
                        enabled = canPost,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasMedia) EmeraldBright else Color.White,
                            contentColor = if (hasMedia) Color.White else bgColor
                        ),
                        modifier = Modifier.testTag("post_status_button")
                    ) {
                        Text("Post")
                    }
                }

                // Audience selector: My Status / Group / Channel
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 6.dp)
                ) {
                    FilterChip(
                        selected = targetType == StatusTargetType.PERSONAL,
                        onClick = {
                            targetType = StatusTargetType.PERSONAL
                            selectedTargetId = ""
                            selectedTargetName = ""
                        },
                        leadingIcon = { Icon(Icons.Filled.Person, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("My status") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            labelColor = Color.White,
                            iconColor = Color.White,
                            selectedContainerColor = Color.White,
                            selectedLabelColor = Color(0xFF0B141A),
                            selectedLeadingIconColor = Color(0xFF008069)
                        ),
                        modifier = Modifier.testTag("status_target_personal")
                    )
                    FilterChip(
                        selected = targetType == StatusTargetType.GROUP,
                        onClick = {
                            targetType = StatusTargetType.GROUP
                            val first = groups.firstOrNull()
                            selectedTargetId = first?.id.orEmpty()
                            selectedTargetName = first?.peerName.orEmpty()
                        },
                        leadingIcon = { Icon(Icons.Filled.Groups, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Group (${groups.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            labelColor = Color.White,
                            iconColor = Color.White,
                            selectedContainerColor = Color.White,
                            selectedLabelColor = Color(0xFF0B141A),
                            selectedLeadingIconColor = Color(0xFF008069)
                        ),
                        modifier = Modifier.testTag("status_target_group")
                    )
                    FilterChip(
                        selected = targetType == StatusTargetType.CHANNEL,
                        onClick = {
                            targetType = StatusTargetType.CHANNEL
                            val first = channels.firstOrNull()
                            selectedTargetId = first?.id.orEmpty()
                            selectedTargetName = first?.name.orEmpty()
                        },
                        leadingIcon = { Icon(Icons.Filled.Campaign, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Channel (${channels.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            labelColor = Color.White,
                            iconColor = Color.White,
                            selectedContainerColor = Color.White,
                            selectedLabelColor = Color(0xFF0B141A),
                            selectedLeadingIconColor = Color(0xFF008069)
                        ),
                        modifier = Modifier.testTag("status_target_channel")
                    )
                }

                // Target picker strip when GROUP or CHANNEL selected
                if (targetType == StatusTargetType.GROUP) {
                    if (groups.isEmpty()) {
                        Text(
                            text = "No groups yet — create a group first to post a group status.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFE082),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(top = 4.dp)
                        ) {
                            groups.forEach { g ->
                                FilterChip(
                                    selected = selectedTargetId == g.id,
                                    onClick = {
                                        selectedTargetId = g.id
                                        selectedTargetName = g.peerName
                                    },
                                    label = { Text(g.peerName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color.Black.copy(alpha = 0.25f),
                                        labelColor = Color.White,
                                        selectedContainerColor = EmeraldBright,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                } else if (targetType == StatusTargetType.CHANNEL) {
                    if (channels.isEmpty()) {
                        Text(
                            text = "No channels yet — create a channel first to post a channel status.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFE082),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(top = 4.dp)
                        ) {
                            channels.forEach { ch ->
                                FilterChip(
                                    selected = selectedTargetId == ch.id,
                                    onClick = {
                                        selectedTargetId = ch.id
                                        selectedTargetName = ch.name
                                    },
                                    label = { Text(ch.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color.Black.copy(alpha = 0.25f),
                                        labelColor = Color.White,
                                        selectedContainerColor = EmeraldBright,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }

                // Media picker action bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            mediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.testTag("pick_status_media_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (hasMedia) "Change Photo/Video" else "Photo / Video")
                    }
                    if (hasMedia) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                            ) {
                                Icon(
                                    imageVector = if (mediaType == MediaType.VIDEO) Icons.Filled.Videocam else Icons.Filled.Image,
                                    contentDescription = null,
                                    tint = Color(0xFFD9FDD3),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = mediaName,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        mediaUri = null
                                        mediaType = MediaType.TEXT
                                        mediaName = ""
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove media",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                // Caption input
                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 280) caption = it },
                    placeholder = {
                        Text(
                            text = if (hasMedia) "Add a caption..." else "Type a status...",
                            color = Color.White.copy(alpha = 0.72f),
                            style = if (hasMedia) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineSmall,
                            textAlign = if (hasMedia) TextAlign.Start else TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    textStyle = (if (hasMedia) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineSmall).copy(
                        color = Color.White,
                        textAlign = if (hasMedia) TextAlign.Start else TextAlign.Center
                    ),
                    maxLines = if (hasMedia) 3 else 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.4f),
                        focusedContainerColor = if (hasMedia) Color.Black.copy(alpha = 0.45f) else Color.Transparent,
                        unfocusedContainerColor = if (hasMedia) Color.Black.copy(alpha = 0.35f) else Color.Transparent,
                        cursorColor = Color.White
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_caption_input")
                )

                if (!hasMedia) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        swatches.forEach { hex ->
                            val swatchColor = parseHexColor(hex)
                            val selected = hex == selectedHex
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        BorderStroke(if (selected) 3.dp else 1.5.dp, Color.White),
                                        CircleShape
                                    )
                                    .clickable { selectedHex = hex }
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun StatusViewerDialog(
    status: StatusUpdate,
    onDismiss: () -> Unit
) {
    val progress = remember(status.id) { Animatable(0f) }
    val mediaType = MediaType.fromRaw(status.mediaType)
    val hasMedia = status.mediaUri.isNotBlank() && (mediaType == MediaType.PHOTO || mediaType == MediaType.VIDEO)
    val targetType = StatusTargetType.fromRaw(status.targetType)

    LaunchedEffect(status.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 5500, easing = LinearEasing)
        )
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (hasMedia) Color(0xFF0B141A) else parseHexColor(status.bgColorHex))
                .clickable(onClick = onDismiss)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            if (hasMedia) {
                AsyncImage(
                    model = status.mediaUri,
                    contentDescription = status.mediaName.ifBlank { "Status media" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.6f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                if (mediaType == MediaType.VIDEO) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        border = BorderStroke(2.dp, Color.White),
                        modifier = Modifier
                            .size(64.dp)
                            .align(Alignment.Center)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Video status",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress.value },
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MonogramAvatar(name = status.authorName, size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (targetType != StatusTargetType.PERSONAL && status.targetName.isNotBlank()) {
                                status.targetName
                            } else {
                                status.authorName
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (targetType != StatusTargetType.PERSONAL) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = EmeraldBright
                                ) {
                                    Text(
                                        text = if (targetType == StatusTargetType.GROUP) "GROUP" else "CHANNEL",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = "${status.authorName} · ${formatChatTime(status.createdAt)}",
                                color = Color.White.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = Color.White
                        )
                    }
                }
            }

            if (hasMedia) {
                if (status.caption.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp)
                    ) {
                        Text(
                            text = status.caption,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = status.caption,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp)
                )
            }
        }
    }
}

private fun resolveStatusMediaName(resolver: ContentResolver, uri: Uri): String? =
    runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull()
