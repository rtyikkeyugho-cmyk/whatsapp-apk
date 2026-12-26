package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CallType
import com.example.data.ChatType
import com.example.data.MessageStatus
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDarkContainer
import com.example.ui.theme.LocalChatPalette
import com.example.ui.theme.MissedCallRed
import com.example.ui.util.avatarColorFor
import com.example.ui.util.initialsOf
import kotlinx.coroutines.delay

@Composable
fun WhatsAppBrandMark(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = EmeraldBright,
        shadowElevation = 2.dp,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.ChatBubble,
                contentDescription = stringResource(R.string.cd_app_logo),
                tint = Color.White,
                modifier = Modifier.size(size * 0.56f)
            )
            Icon(
                imageVector = Icons.Filled.DoneAll,
                contentDescription = null,
                tint = EmeraldBright,
                modifier = Modifier.size(size * 0.28f)
            )
        }
    }
}

@Composable
fun MonogramAvatar(
    name: String,
    size: Dp = 50.dp,
    chatType: ChatType = ChatType.DIRECT,
    photoUrl: String? = null,
    showOnlineDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatPalette.current
    val bgColor = avatarColorFor(name)
    Box(modifier = modifier.size(size)) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(bgColor)
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(bgColor, bgColor.copy(alpha = 0.8f))
                        )
                    )
            ) {
                when (chatType) {
                    ChatType.GROUP -> Icon(
                        imageVector = Icons.Filled.Groups,
                        contentDescription = name,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.52f)
                    )
                    ChatType.NOTE -> Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = name,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.52f)
                    )
                    ChatType.DIRECT -> Text(
                        text = initialsOf(name),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = (size.value * 0.34f).sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
        if (showOnlineDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.28f).coerceAtLeast(11.dp))
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(palette.onlineDot)
            )
        }
    }
}

@Composable
fun StatusRingAvatar(
    name: String,
    ringColor: Color = EmeraldBright,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size + 6.dp)
            .clip(CircleShape)
            .border(BorderStroke(2.5.dp, ringColor), CircleShape)
            .padding(3.dp)
    ) {
        MonogramAvatar(name = name, size = size - 2.dp)
    }
}

@Composable
fun MessageStatusTick(
    status: MessageStatus,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatPalette.current
    when (status) {
        MessageStatus.SENT -> Icon(
            imageVector = Icons.Filled.Done,
            contentDescription = "Sent",
            tint = palette.bubbleMeta,
            modifier = modifier.size(15.dp)
        )
        MessageStatus.DELIVERED -> Icon(
            imageVector = Icons.Filled.DoneAll,
            contentDescription = "Delivered",
            tint = palette.bubbleMeta,
            modifier = modifier.size(15.dp)
        )
        MessageStatus.READ -> Icon(
            imageVector = Icons.Filled.DoneAll,
            contentDescription = "Read",
            tint = palette.readTick,
            modifier = modifier.size(15.dp)
        )
    }
}

@Composable
fun ActiveCallDialog(
    peerName: String,
    callType: CallType,
    onEndCall: (durationSec: Long) -> Unit
) {
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var muted by remember { mutableStateOf(false) }
    var speakerOn by remember { mutableStateOf(callType == CallType.VIDEO) }
    var videoEnabled by remember { mutableStateOf(callType == CallType.VIDEO) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            elapsedSeconds += 1L
        }
    }

    val pulse = rememberInfiniteTransition(label = "callPulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseScale"
    )

    val timerText = String.format("%02d:%02d", elapsedSeconds / 60L, elapsedSeconds % 60L)

    Dialog(
        onDismissRequest = { onEndCall(elapsedSeconds) },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(EmeraldDarkContainer, Color(0xFF0B141A))
                    )
                )
                .padding(horizontal = 24.dp, vertical = 48.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Text(
                    text = if (callType == CallType.VIDEO) "WhatsApp Video Call" else "WhatsApp Voice Call",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = peerName,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (elapsedSeconds < 2L) "Calling..." else timerText,
                    color = Color(0xFFD9FDD3),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Interactive Call Preview",
                        color = Color.White.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(EmeraldBright.copy(alpha = 0.22f))
                )
                MonogramAvatar(name = peerName, size = 124.dp)
            }

            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color(0xFF1F2C34),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp)
                ) {
                    CallControlIcon(
                        active = speakerOn,
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Toggle speaker",
                        onClick = { speakerOn = !speakerOn }
                    )
                    if (callType == CallType.VIDEO) {
                        CallControlIcon(
                            active = !videoEnabled,
                            icon = if (videoEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                            contentDescription = "Toggle video",
                            onClick = { videoEnabled = !videoEnabled }
                        )
                    }
                    CallControlIcon(
                        active = muted,
                        icon = if (muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = "Toggle microphone",
                        onClick = { muted = !muted }
                    )
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = MissedCallRed,
                        modifier = Modifier.size(56.dp)
                    ) {
                        IconButton(
                            onClick = { onEndCall(elapsedSeconds) },
                            modifier = Modifier.testTag("end_call_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CallEnd,
                                contentDescription = "End call",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlIcon(
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (active) Color.White else Color.White.copy(alpha = 0.14f),
        modifier = Modifier.size(52.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) Color(0xFF111B21) else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
