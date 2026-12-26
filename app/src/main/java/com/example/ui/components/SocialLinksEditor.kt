package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.SocialCategory
import com.example.data.SocialLinksCatalog
import com.example.data.SocialPlatform
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.util.parseHexColor

@Composable
fun PlatformBadge(
    platform: SocialPlatform,
    sizeDp: Int = 36
) {
    val bg = parseHexColor(platform.colorHex, EmeraldPrimary)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(bg)
    ) {
        Text(
            text = platform.shortCode,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = if (platform.shortCode.length >= 3) 9.sp else 11.sp
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialLinksPreviewChips(
    socialLinks: Map<String, String>,
    maxVisible: Int = 6,
    modifier: Modifier = Modifier
) {
    if (socialLinks.isEmpty()) return
    val context = LocalContext.current
    val entries = remember(socialLinks) {
        socialLinks.entries.mapNotNull { (id, value) ->
            val platform = SocialLinksCatalog.find(id)
            if (platform != null && value.isNotBlank()) platform to value else null
        }
    }
    if (entries.isEmpty()) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        entries.take(maxVisible).forEach { (platform, rawVal) ->
            val color = parseHexColor(platform.colorHex, EmeraldPrimary)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = color.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        val url = SocialLinksCatalog.formatLaunchUrl(platform, rawVal)
                        if (SocialLinksCatalog.isSafeUri(url)) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = platform.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = color,
                        maxLines = 1
                    )
                }
            }
        }
        if (entries.size > maxVisible) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Text(
                    text = "+${entries.size - maxVisible} more",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialLinksEditorSection(
    socialLinks: Map<String, String>,
    onUpdateLinks: (Map<String, String>) -> Unit,
    title: String = "Social links",
    testTagPrefix: String = "social_links"
) {
    var showPickerDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Link,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "$title (${socialLinks.size}/36)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            OutlinedButton(
                onClick = { showPickerDialog = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("${testTagPrefix}_open_button")
            ) {
                Icon(Icons.Filled.AddLink, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (socialLinks.isEmpty()) "Add links" else "Manage (36)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        if (socialLinks.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPickerDialog = true }
            ) {
                Text(
                    text = "Tap to choose from 36 social platforms (Instagram, YouTube, X, TikTok, LinkedIn, GitHub, Spotify & more).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                socialLinks.entries.forEach { (id, rawValue) ->
                    val platform = SocialLinksCatalog.find(id) ?: return@forEach
                    val color = parseHexColor(platform.colorHex, EmeraldPrimary)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = color.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showPickerDialog = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 8.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Text(
                                text = platform.name,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = color
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = rawValue,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(80.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPickerDialog) {
        SocialLinksPickerDialog(
            initialLinks = socialLinks,
            onSave = { updated ->
                onUpdateLinks(updated)
                showPickerDialog = false
            },
            onDismiss = { showPickerDialog = false }
        )
    }
}

@Composable
fun SocialLinksPickerDialog(
    initialLinks: Map<String, String>,
    onSave: (Map<String, String>) -> Unit,
    onDismiss: () -> Unit
) {
    var linksMap by remember(initialLinks) { mutableStateOf(initialLinks) }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SocialCategory.ALL) }
    var editingPlatform by remember { mutableStateOf<SocialPlatform?>(null) }

    val filteredPlatforms = remember(search, selectedCategory) {
        val q = search.trim().lowercase()
        SocialLinksCatalog.platforms.filter { platform ->
            val catOk = selectedCategory == SocialCategory.ALL || platform.category == selectedCategory
            val qOk = q.isEmpty() || platform.name.lowercase().contains(q)
            catOk && qOk
        }
    }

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
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add Social Links (36)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${linksMap.size} of 36 added",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary
                        )
                    }
                    Button(
                        onClick = { onSave(linksMap) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldBright, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("save_social_links_button")
                    ) {
                        Text("Done")
                    }
                }

                HorizontalDivider()

                // Search bar
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search 36 social platforms...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("search_social_platforms_input")
                )

                // Category filter chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    SocialCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                // 36 Platforms list
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredPlatforms, key = { it.id }) { platform ->
                        val currentValue = linksMap[platform.id]
                        val isAdded = !currentValue.isNullOrBlank()
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isAdded) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = if (isAdded) {
                                BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f))
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingPlatform = platform }
                                .testTag("social_platform_${platform.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                PlatformBadge(platform = platform, sizeDp = 40)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = platform.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isAdded) currentValue.orEmpty() else platform.placeholder,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isAdded) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isAdded) {
                                    IconButton(
                                        onClick = { editingPlatform = platform }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit ${platform.name}",
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { linksMap = linksMap - platform.id }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove ${platform.name}",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "Add",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingPlatform?.let { platform ->
        var inputValue by remember(platform.id) { mutableStateOf(linksMap[platform.id].orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingPlatform = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlatformBadge(platform = platform, sizeDp = 34)
                    Spacer(Modifier.width(10.dp))
                    Text(platform.name, style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter your ${platform.name} handle or link URL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = inputValue,
                        onValueChange = { if (it.length <= 300) inputValue = it },
                        label = { Text(platform.name) },
                        placeholder = { Text(platform.placeholder) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("social_link_value_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = inputValue.trim()
                        linksMap = if (trimmed.isEmpty()) {
                            linksMap - platform.id
                        } else {
                            linksMap + (platform.id to trimmed)
                        }
                        editingPlatform = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldBright, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_social_link_button")
                ) {
                    Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPlatform = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
