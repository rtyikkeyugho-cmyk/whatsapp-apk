package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.UserChannel
import com.example.data.UserProfile
import com.example.ui.components.MonogramAvatar
import com.example.ui.components.SocialLinksEditorSection
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.util.parseHexColor

@Composable
fun EditableAvatarPicker(
    name: String,
    photoUrl: String,
    chatType: ChatType = ChatType.DIRECT,
    size: Dp = 84.dp,
    label: String = "Choose picture",
    testTag: String = "pick_avatar_button",
    onPhotoSelected: (String) -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPhotoSelected(uri.toString())
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size + 6.dp)
                .clickable {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                .testTag(testTag)
        ) {
            MonogramAvatar(
                name = name.ifBlank { "W" },
                photoUrl = photoUrl,
                chatType = chatType,
                size = size,
                modifier = Modifier.align(Alignment.Center)
            )
            Surface(
                shape = CircleShape,
                color = EmeraldBright,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(32.dp)
                    .align(Alignment.BottomEnd)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            ) {
                Text(if (photoUrl.isBlank()) label else "Change picture", color = EmeraldPrimary)
            }
            if (photoUrl.isNotBlank()) {
                TextButton(onClick = { onPhotoSelected("") }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun ProfilePageDialog(
    profile: UserProfile,
    isGuestMode: Boolean,
    darkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSaveProfile: (displayName: String, about: String, photoUrl: String, socialLinks: Map<String, String>) -> Unit,
    onSignOutOrAuth: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var about by remember(profile.about) { mutableStateOf(profile.about) }
    var photoUrl by remember(profile.photoUrl) { mutableStateOf(profile.photoUrl) }
    var socialLinks by remember(profile.socialLinks) { mutableStateOf(profile.socialLinks) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                    Text(
                        text = if (isGuestMode) "Guest Profile" else "Edit Profile",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onSaveProfile(name, about, photoUrl, socialLinks)
                            onDismiss()
                        },
                        enabled = name.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldBright, contentColor = Color.White),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("save_profile_button")
                    ) {
                        Text("Save")
                    }
                }
                HorizontalDivider()

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    EditableAvatarPicker(
                        name = name.ifBlank { "You" },
                        photoUrl = photoUrl,
                        size = 104.dp,
                        label = "Choose profile picture",
                        testTag = "profile_pick_avatar_button",
                        onPhotoSelected = { photoUrl = it }
                    )

                    if (!isGuestMode && profile.email.isNotBlank()) {
                        Text(
                            text = profile.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (isGuestMode) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = "Local Guest preview · Sign in to sync profile & links",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 80) name = it },
                        label = { Text("Display name") },
                        leadingIcon = { Icon(Icons.Filled.Person, null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    OutlinedTextField(
                        value = about,
                        onValueChange = { if (it.length <= 140) about = it },
                        label = { Text("About") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_about_input")
                    )

                    HorizontalDivider()

                    // 36 Social Links Editor
                    SocialLinksEditorSection(
                        socialLinks = socialLinks,
                        onUpdateLinks = { socialLinks = it },
                        title = "Profile social links",
                        testTagPrefix = "profile_social_links"
                    )

                    HorizontalDivider()

                    // Theme toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (darkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(text = "Dark appearance", style = MaterialTheme.typography.bodyLarge)
                        }
                        Switch(
                            checked = darkTheme,
                            onCheckedChange = onToggleDarkTheme,
                            modifier = Modifier.testTag("theme_toggle_switch")
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onSignOutOrAuth()
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("profile_signout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = if (isGuestMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isGuestMode) "Exit Guest & Sign in with Google" else "Sign out",
                            color = if (isGuestMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
fun EditGroupDialog(
    group: ChatThread,
    onSave: (name: String, about: String, photoUrl: String, socialLinks: Map<String, String>) -> Unit,
    onPostGroupStatus: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(group.id) { mutableStateOf(group.peerName) }
    var about by remember(group.id) { mutableStateOf(group.peerAbout) }
    var photoUrl by remember(group.id) { mutableStateOf(group.photoUrl) }
    var socialLinks by remember(group.id) { mutableStateOf(group.socialLinks) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                    Text(
                        text = "Edit Group",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onSave(name, about, photoUrl, socialLinks)
                            onDismiss()
                        },
                        enabled = name.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldBright, contentColor = Color.White),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("save_edit_group_button")
                    ) {
                        Text("Save")
                    }
                }
                HorizontalDivider()

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    EditableAvatarPicker(
                        name = name.ifBlank { group.peerName },
                        photoUrl = photoUrl,
                        chatType = ChatType.GROUP,
                        size = 100.dp,
                        label = "Choose group picture",
                        testTag = "group_pick_avatar_button",
                        onPhotoSelected = { photoUrl = it }
                    )

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onPostGroupStatus()
                        },
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_group_post_status_button")
                    ) {
                        Icon(Icons.Filled.HistoryToggleOff, null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Post Group Status", color = EmeraldPrimary, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 80) name = it },
                        label = { Text("Group name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_group_name_input")
                    )

                    OutlinedTextField(
                        value = about,
                        onValueChange = { if (it.length <= 140) about = it },
                        label = { Text("Group description") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_group_about_input")
                    )

                    HorizontalDivider()

                    SocialLinksEditorSection(
                        socialLinks = socialLinks,
                        onUpdateLinks = { socialLinks = it },
                        title = "Group social links",
                        testTagPrefix = "group_social_links"
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditChannelDialog(
    channel: UserChannel,
    onSave: (name: String, description: String, category: String, accentHex: String, photoUrl: String, socialLinks: Map<String, String>) -> Unit,
    onPostChannelStatus: () -> Unit,
    onDismiss: () -> Unit
) {
    val categories = listOf("Updates", "Tech", "Community", "Sports", "Lifestyle", "Music")
    val accents = listOf("#008069", "#1E88E5", "#8E24AA", "#D81B60", "#F4511E", "#43A047")
    var name by remember(channel.id) { mutableStateOf(channel.name) }
    var description by remember(channel.id) { mutableStateOf(channel.description) }
    var selectedCategory by remember(channel.id) { mutableStateOf(channel.category) }
    var selectedAccent by remember(channel.id) { mutableStateOf(channel.accentHex) }
    var photoUrl by remember(channel.id) { mutableStateOf(channel.photoUrl) }
    var socialLinks by remember(channel.id) { mutableStateOf(channel.socialLinks) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                    Text(
                        text = "Edit Channel",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onSave(name, description, selectedCategory, selectedAccent, photoUrl, socialLinks)
                            onDismiss()
                        },
                        enabled = name.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldBright, contentColor = Color.White),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("save_edit_channel_button")
                    ) {
                        Text("Save")
                    }
                }
                HorizontalDivider()

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    EditableAvatarPicker(
                        name = name.ifBlank { channel.name },
                        photoUrl = photoUrl,
                        chatType = ChatType.GROUP,
                        size = 100.dp,
                        label = "Choose channel picture",
                        testTag = "channel_pick_avatar_button",
                        onPhotoSelected = { photoUrl = it }
                    )

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onPostChannelStatus()
                        },
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_channel_post_status_button")
                    ) {
                        Icon(Icons.Filled.HistoryToggleOff, null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Post Channel Status", color = EmeraldPrimary, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 80) name = it },
                        label = { Text("Channel name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_channel_name_input")
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { if (it.length <= 280) description = it },
                        label = { Text("Description") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_channel_desc_input")
                    )

                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Badge color", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            accents.forEach { hex ->
                                val color = parseHexColor(hex)
                                val selected = hex == selectedAccent
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            BorderStroke(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
                                            ),
                                            CircleShape
                                        )
                                        .clickable { selectedAccent = hex }
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    SocialLinksEditorSection(
                        socialLinks = socialLinks,
                        onUpdateLinks = { socialLinks = it },
                        title = "Channel social links",
                        testTagPrefix = "channel_social_links"
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
