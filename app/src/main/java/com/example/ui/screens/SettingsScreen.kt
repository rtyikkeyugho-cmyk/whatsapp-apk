package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.AccountStore
import com.example.auth.SavedAccount
import com.example.auth.onAddGoogleAccountClicked
import com.example.data.UserProfile
import com.example.ui.components.MonogramAvatar
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalChatPalette

@Composable
fun SettingsScreen(
    profile: UserProfile,
    isGuestMode: Boolean,
    darkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSwitchAccount: () -> Unit,
    onCreateGroup: () -> Unit,
    onCreateChannel: () -> Unit,
    onSignOutOrGoogleAuth: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalChatPalette.current
    var notificationsEnabled by remember { mutableStateOf(AccountStore.getNotificationsEnabled(context)) }
    var autoDownloadEnabled by remember { mutableStateOf(AccountStore.getAutoDownloadEnabled(context)) }
    val savedCount = remember(profile.userId, isGuestMode) {
        AccountStore.getSavedAccounts(context).size
    }

    BackHandler { onBack() }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = palette.divider)

            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Profile header card
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenProfile)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("settings_profile_row")
                    ) {
                        MonogramAvatar(
                            name = profile.displayName.ifBlank { "You" },
                            photoUrl = profile.photoUrl,
                            size = 62.dp
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName.ifBlank { "WhatsApp User" },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile.about.ifBlank { "Hey there! I am using WhatsApp." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (profile.socialLinks.isNotEmpty()) {
                                Text(
                                    text = "${profile.socialLinks.size} social link${if (profile.socialLinks.size == 1) "" else "s"} connected",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenSwitchAccount,
                            modifier = Modifier.testTag("settings_header_switch_account_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwitchAccount,
                                contentDescription = "Switch account",
                                tint = EmeraldPrimary
                            )
                        }
                    }
                    HorizontalDivider(color = palette.divider)
                }

                // Account section
                item {
                    SettingsSectionHeader("Account")
                    SettingsRowItem(
                        icon = Icons.Filled.SwitchAccount,
                        title = "Switch account",
                        subtitle = if (isGuestMode) {
                            "Guest Mode · Tap to view other accounts or add Google account"
                        } else {
                            "${profile.email.ifBlank { profile.displayName }} · $savedCount saved account${if (savedCount == 1) "" else "s"}"
                        },
                        onClick = onOpenSwitchAccount,
                        testTag = "settings_switch_account_row"
                    )
                    SettingsRowItem(
                        icon = Icons.Filled.Key,
                        title = "Account & Social Links",
                        subtitle = "Edit profile picture, bio, and 36 social links",
                        onClick = onOpenProfile,
                        testTag = "settings_account_links_row"
                    )
                    SettingsRowItem(
                        icon = Icons.Filled.Lock,
                        title = "Privacy & Security",
                        subtitle = "Owner-only cloud sync secured by Google Sign-In",
                        onClick = { onShowMessage("All chats, channels, and statuses are private to your account.") }
                    )
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(top = 6.dp))
                }

                // Chats & Appearance
                item {
                    SettingsSectionHeader("Chats & Appearance")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleDarkTheme(!darkTheme) }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("settings_dark_theme_row")
                    ) {
                        SettingsIconCircle(icon = if (darkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode)
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark theme", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (darkTheme) "Dark mode enabled" else "Light mode enabled",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = darkTheme,
                            onCheckedChange = onToggleDarkTheme
                        )
                    }
                    SettingsRowItem(
                        icon = Icons.Filled.Groups,
                        title = "Create new group",
                        subtitle = "Start a group chat with custom photo & links",
                        onClick = onCreateGroup
                    )
                    SettingsRowItem(
                        icon = Icons.Filled.Campaign,
                        title = "Create new channel",
                        subtitle = "Broadcast text, photo & video messages",
                        onClick = onCreateChannel
                    )
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(top = 6.dp))
                }

                // Notifications & Storage
                item {
                    SettingsSectionHeader("Notifications & Storage")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = !notificationsEnabled
                                notificationsEnabled = next
                                AccountStore.setNotificationsEnabled(context, next)
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        SettingsIconCircle(icon = Icons.Filled.Notifications)
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Message notifications", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (notificationsEnabled) "Alerts & previews enabled" else "Muted",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = {
                                notificationsEnabled = it
                                AccountStore.setNotificationsEnabled(context, it)
                            }
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = !autoDownloadEnabled
                                autoDownloadEnabled = next
                                AccountStore.setAutoDownloadEnabled(context, itOrNext(next))
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        SettingsIconCircle(icon = Icons.Filled.DataUsage)
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Media auto-preview", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (autoDownloadEnabled) "Photos & video thumbnails enabled" else "On-tap only",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoDownloadEnabled,
                            onCheckedChange = {
                                autoDownloadEnabled = it
                                AccountStore.setAutoDownloadEnabled(context, it)
                            }
                        )
                    }
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(top = 6.dp))
                }

                // Help & Session
                item {
                    SettingsSectionHeader("Help & Session")
                    SettingsRowItem(
                        icon = Icons.Filled.Link,
                        title = "Manage 36 Social Links",
                        subtitle = "Connect Instagram, YouTube, X, TikTok & more",
                        onClick = onOpenProfile
                    )
                    SettingsRowItem(
                        icon = Icons.Filled.HelpOutline,
                        title = "App info",
                        subtitle = "WhatsApp v1.0 · Cloud Sync & Guest Mode",
                        onClick = { onShowMessage("WhatsApp v1.0 — Google Sign-In + Cloud Sync ready.") }
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = onSignOutOrGoogleAuth,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(50.dp)
                            .testTag("settings_signout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = if (isGuestMode) EmeraldPrimary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isGuestMode) "Exit Guest & Sign in with Google" else "Sign out",
                            color = if (isGuestMode) EmeraldPrimary else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private fun itOrNext(value: Boolean): Boolean = value

@Composable
fun SwitchAccountScreen(
    profile: UserProfile,
    currentUserId: String,
    isGuestMode: Boolean,
    onEnterGuestMode: () -> Unit,
    onAccountSwitched: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val palette = LocalChatPalette.current

    var savedAccounts by remember { mutableStateOf(AccountStore.getSavedAccounts(context)) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val otherAccounts: List<SavedAccount> = remember(savedAccounts, currentUserId, isGuestMode) {
        if (isGuestMode) savedAccounts else savedAccounts.filterNot { it.uid == currentUserId }
    }

    val launchGoogleAccountPicker: () -> Unit = {
        errorMessage = null
        isLoading = true
        onAddGoogleAccountClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isLoading = false
                savedAccounts = AccountStore.getSavedAccounts(context)
                onAccountSwitched()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    BackHandler { if (!isLoading) onBack() }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("switch_account_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Switch account",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = palette.divider)

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Current Account
                item {
                    Text(
                        text = "Current account",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f),
                        border = BorderStroke(1.2.dp, EmeraldBright.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            MonogramAvatar(
                                name = profile.displayName.ifBlank { "You" },
                                photoUrl = profile.photoUrl,
                                size = 50.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.displayName.ifBlank { "WhatsApp User" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isGuestMode) "Guest Mode · Local preview" else profile.email.ifBlank { "Signed in with Google" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Active account",
                                tint = EmeraldBright,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // Other Accounts
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Other accounts (${otherAccounts.size + if (!isGuestMode) 1 else 0})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (otherAccounts.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No other Google accounts added yet on this device. Tap \"Add account\" below to sign in with another Google account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    otherAccounts.forEach { acc ->
                        item(key = "saved_${acc.uid}") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isLoading) { launchGoogleAccountPicker() }
                                    .testTag("other_account_${acc.uid}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                                ) {
                                    MonogramAvatar(
                                        name = acc.displayName,
                                        photoUrl = acc.photoUrl,
                                        size = 46.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = acc.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = acc.email.ifBlank { "Google account · Tap to switch" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            AccountStore.removeAccount(context, acc.uid)
                                            savedAccounts = AccountStore.getSavedAccounts(context)
                                        },
                                        enabled = !isLoading
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove saved account",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Switch to Guest Mode row (when currently signed in with Google)
                if (!isGuestMode) {
                    item(key = "guest_option") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isLoading) { onEnterGuestMode() }
                                .testTag("switch_to_guest_row")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PersonOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Guest Mode",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "Explore locally without cloud sync",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    item {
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
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Add Account CTA
                item {
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = launchGoogleAccountPicker,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldBright, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("switch_account_add_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Opening Google accounts...")
                        } else {
                            Icon(Icons.Filled.AddCircleOutline, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Add account",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Uses Google Sign-In so your chats, channels, and profile stay securely separated per account.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = EmeraldPrimary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
    )
}

@Composable
private fun SettingsIconCircle(icon: ImageVector) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        SettingsIconCircle(icon = icon)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
