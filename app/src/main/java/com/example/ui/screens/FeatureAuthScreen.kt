package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.GoogleContinueButton
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.WhatsAppBrandMark
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDarkContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSurfaceTint

enum class FeatureAuthGate(
    val badgeLabel: String,
    val title: String,
    val subtitle: String,
    val primaryPerk: String,
    val secondaryPerk: String,
    val tertiaryPerk: String,
    val testTagKey: String
) {
    CREATE_GROUP_CHANNEL(
        badgeLabel = "GROUPS & CHANNELS",
        title = "Sign in to create Groups & Channels",
        subtitle = "Build group chats with multiple members or launch your own broadcast channel synced to your Google account.",
        primaryPerk = "Add multiple members to organized group chats",
        secondaryPerk = "Publish branded channels with custom categories",
        tertiaryPerk = "Manage & sync across all your devices",
        testTagKey = "group_channel"
    ),
    SEND_MESSAGES(
        badgeLabel = "MESSAGING & MEDIA",
        title = "Sign in to send messages",
        subtitle = "Unlock private real-time text messaging plus captioned photo and video sharing.",
        primaryPerk = "Send text messages backed up in real time",
        secondaryPerk = "Share photos & videos with rich captions",
        tertiaryPerk = "Private owner-scoped cloud sync",
        testTagKey = "send_messages"
    ),
    CREATE_CALL_LINK(
        badgeLabel = "CALL LINKS",
        title = "Sign in to create call links",
        subtitle = "Generate shareable voice and video call links so friends can join with one tap.",
        primaryPerk = "Create instant Voice or Video call URLs",
        secondaryPerk = "Copy or share directly via system apps",
        tertiaryPerk = "Save & manage your recent call links",
        testTagKey = "call_link"
    ),
    VIDEO_VOICE_CALL(
        badgeLabel = "VOICE & VIDEO CALLS",
        title = "Sign in for Video & Voice calls",
        subtitle = "Start interactive WhatsApp voice and video calls and keep your call history synced.",
        primaryPerk = "HD-style voice & video call controls",
        secondaryPerk = "Mute, speaker, and video toggle support",
        tertiaryPerk = "Automatic call duration log history",
        testTagKey = "video_voice_call"
    ),
    ADD_STATUS(
        badgeLabel = "STATUS & STORIES",
        title = "Sign in to post Status updates",
        subtitle = "Share captioned photo, video, and colorful text statuses to your profile, groups, and channels.",
        primaryPerk = "Post photo & video statuses with captions",
        secondaryPerk = "Publish updates to Groups & Channels",
        tertiaryPerk = "Synced securely to your Google account",
        testTagKey = "add_status"
    )
}

@Composable
fun FeatureAuthScreen(
    gate: FeatureAuthGate,
    onBackToGuest: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    BackHandler {
        if (!isLoading) onBackToGuest()
    }

    val heroIcon: ImageVector = when (gate) {
        FeatureAuthGate.CREATE_GROUP_CHANNEL -> Icons.Filled.Groups
        FeatureAuthGate.SEND_MESSAGES -> Icons.AutoMirrored.Filled.Send
        FeatureAuthGate.CREATE_CALL_LINK -> Icons.Filled.Link
        FeatureAuthGate.VIDEO_VOICE_CALL -> Icons.Filled.Videocam
        FeatureAuthGate.ADD_STATUS -> Icons.Filled.HistoryToggleOff
    }

    val accentIcon: ImageVector = when (gate) {
        FeatureAuthGate.CREATE_GROUP_CHANNEL -> Icons.Filled.Campaign
        FeatureAuthGate.SEND_MESSAGES -> Icons.Filled.PhotoLibrary
        FeatureAuthGate.CREATE_CALL_LINK -> Icons.Filled.PhoneInTalk
        FeatureAuthGate.VIDEO_VOICE_CALL -> Icons.Filled.PhoneInTalk
        FeatureAuthGate.ADD_STATUS -> Icons.Filled.PhotoCamera
    }

    val accentColors = when (gate) {
        FeatureAuthGate.CREATE_GROUP_CHANNEL -> listOf(EmeraldPrimary, Color(0xFF005C4B))
        FeatureAuthGate.SEND_MESSAGES -> listOf(EmeraldBright, Color(0xFF0277BD))
        FeatureAuthGate.CREATE_CALL_LINK -> listOf(Color(0xFF008069), Color(0xFF3949AB))
        FeatureAuthGate.VIDEO_VOICE_CALL -> listOf(EmeraldDarkContainer, Color(0xFF1565C0))
        FeatureAuthGate.ADD_STATUS -> listOf(EmeraldBright, Color(0xFF8E24AA))
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MintSurfaceTint,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBackToGuest,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("feature_auth_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(Modifier.width(4.dp))
                WhatsAppBrandMark(size = 30.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = EmeraldPrimary
                )
            }

            Spacer(Modifier.height(22.dp))

            // Distinctive Hero Badge Cluster
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(124.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(Brush.linearGradient(accentColors))
                ) {
                    Icon(
                        imageVector = heroIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .size(42.dp)
                        .align(Alignment.BottomEnd)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = accentIcon,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = gate.badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = gate.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = gate.subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(Modifier.height(22.dp))

            // Perks Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    listOf(gate.primaryPerk, gate.secondaryPerk, gate.tertiaryPerk).forEach { perk ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = perk,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            GoogleContinueButton(
                text = stringResource(R.string.action_continue_google),
                isLoading = isLoading,
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                testTag = "feature_auth_google_${gate.testTagKey}"
            )

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onBackToGuest,
                enabled = !isLoading,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("feature_auth_cancel_button")
            ) {
                Text(
                    text = "Back to Guest Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.weight(1f, fill = true))
            Spacer(Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Secured by Google Sign-In & Cloud Sync",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
