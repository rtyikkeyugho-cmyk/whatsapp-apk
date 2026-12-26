package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CallType
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.MediaType
import com.example.data.StatusTargetType
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.data.UserChannel
import com.example.ui.components.ActiveCallDialog
import com.example.ui.components.MonogramAvatar
import com.example.ui.components.WhatsAppBrandMark
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.LocalChatPalette
import com.example.ui.viewmodel.HomeTab
import com.example.ui.viewmodel.WhatsAppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: WhatsAppViewModel,
    darkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSignOutOrSwitchToGoogle: () -> Unit,
    onEnterGuestMode: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalChatPalette.current
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeChatId by viewModel.activeChatId.collectAsStateWithLifecycle()
    val activeChannelId by viewModel.activeChannelId.collectAsStateWithLifecycle()
    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val statusesState by viewModel.statusesState.collectAsStateWithLifecycle()
    val channelsState by viewModel.channelsState.collectAsStateWithLifecycle()
    val channelMessagesState by viewModel.channelMessagesState.collectAsStateWithLifecycle()
    val callsState by viewModel.callsState.collectAsStateWithLifecycle()
    val callLinksState by viewModel.callLinksState.collectAsStateWithLifecycle()
    val latestCallLink by viewModel.latestCallLink.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showCreateChannelDialog by remember { mutableStateOf(false) }
    var showCallLinkDialog by remember { mutableStateOf(false) }
    var showStatusComposer by remember { mutableStateOf(false) }
    var statusTargetPreset by remember { mutableStateOf(StatusTargetPreset(StatusTargetType.PERSONAL)) }
    var viewingStatus by remember { mutableStateOf<StatusUpdate?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showSwitchAccountScreen by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<ChatThread?>(null) }
    var editingChannel by remember { mutableStateOf<UserChannel?>(null) }
    var activeCall by remember { mutableStateOf<Pair<String, CallType>?>(null) }
    var topMenuExpanded by remember { mutableStateOf(false) }
    var activeAuthGate by remember { mutableStateOf<FeatureAuthGate?>(null) }

    val availableGroups = remember(chatsState) {
        if (chatsState is UiState.Success) {
            (chatsState as UiState.Success).data.filter { ChatType.fromRaw(it.chatType) == ChatType.GROUP }
        } else emptyList()
    }
    val availableChannels = remember(channelsState) {
        if (channelsState is UiState.Success) (channelsState as UiState.Success).data else emptyList()
    }

    // Helper gates for Guest Mode -> dedicated Auth Pages
    val requestAddStatus: (StatusTargetPreset) -> Unit = { preset ->
        if (viewModel.isGuestMode) {
            activeAuthGate = FeatureAuthGate.ADD_STATUS
        } else {
            statusTargetPreset = preset
            showStatusComposer = true
        }
    }
    val requestCreateGroup = {
        if (viewModel.isGuestMode) {
            activeAuthGate = FeatureAuthGate.CREATE_GROUP_CHANNEL
        } else {
            showCreateGroupDialog = true
        }
    }
    val requestCreateChannel = {
        if (viewModel.isGuestMode) {
            activeAuthGate = FeatureAuthGate.CREATE_GROUP_CHANNEL
        } else {
            showCreateChannelDialog = true
        }
    }
    val requestCreateCallLink = {
        if (viewModel.isGuestMode) {
            activeAuthGate = FeatureAuthGate.CREATE_CALL_LINK
        } else {
            showCallLinkDialog = true
        }
    }
    val requestStartCall: (String, CallType) -> Unit = { peer, callType ->
        if (viewModel.isGuestMode) {
            activeAuthGate = FeatureAuthGate.VIDEO_VOICE_CALL
        } else {
            activeCall = peer to callType
        }
    }
    val requestSendText: (String, String) -> Unit = { chatId, text ->
        if (viewModel.isGuestMode) {
            activeAuthGate = FeatureAuthGate.SEND_MESSAGES
        } else {
            viewModel.sendMessage(chatId, text)
        }
    }
    val requestSendMedia: (String, String, MediaType, String, String) -> Unit = { chatId, caption, mediaType, mediaUri, mediaName ->
        if (viewModel.isGuestMode) {
            activeAuthGate = FeatureAuthGate.SEND_MESSAGES
        } else {
            viewModel.sendMediaMessage(chatId, caption, mediaType, mediaUri, mediaName)
        }
    }

    val copyToClipboard: (String) -> Unit = { url ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Call link", url))
        viewModel.showMessage("Call link copied!")
    }

    val shareLink: (String) -> Unit = { url ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Join my WhatsApp call: $url")
        }
        context.startActivity(Intent.createChooser(intent, "Share call link"))
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    // If a dedicated Auth Gate page is open (Guest Mode user clicked a gated feature)
    val gate = activeAuthGate
    if (gate != null && viewModel.isGuestMode) {
        FeatureAuthScreen(
            gate = gate,
            onBackToGuest = { activeAuthGate = null },
            onAuthSuccess = { activeAuthGate = null }
        )
        return
    }

    if (showSwitchAccountScreen) {
        SwitchAccountScreen(
            profile = profile,
            currentUserId = viewModel.currentUserId,
            isGuestMode = viewModel.isGuestMode,
            onEnterGuestMode = {
                showSwitchAccountScreen = false
                showSettingsScreen = false
                onEnterGuestMode()
            },
            onAccountSwitched = {
                showSwitchAccountScreen = false
                showSettingsScreen = false
            },
            onBack = { showSwitchAccountScreen = false }
        )
        return
    }

    if (showSettingsScreen) {
        SettingsScreen(
            profile = profile,
            isGuestMode = viewModel.isGuestMode,
            darkTheme = darkTheme,
            onToggleDarkTheme = onToggleDarkTheme,
            onOpenProfile = {
                showSettingsScreen = false
                showProfileDialog = true
            },
            onOpenSwitchAccount = { showSwitchAccountScreen = true },
            onCreateGroup = {
                showSettingsScreen = false
                requestCreateGroup()
            },
            onCreateChannel = {
                showSettingsScreen = false
                requestCreateChannel()
            },
            onSignOutOrGoogleAuth = {
                showSettingsScreen = false
                onSignOutOrSwitchToGoogle()
            },
            onShowMessage = viewModel::showMessage,
            onBack = { showSettingsScreen = false }
        )
        return
    }

    val activeChat = remember(chatsState, activeChatId) {
        if (activeChatId == null || chatsState !is UiState.Success) null
        else (chatsState as UiState.Success).data.firstOrNull { it.id == activeChatId }
    }
    val activeChannel = remember(channelsState, activeChannelId) {
        if (activeChannelId == null || channelsState !is UiState.Success) null
        else (channelsState as UiState.Success).data.firstOrNull { it.id == activeChannelId }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        if (!isExpanded && activeChannel != null) {
            ChannelDetailScreen(
                channel = activeChannel,
                messagesState = channelMessagesState,
                isGuestMode = viewModel.isGuestMode,
                onBack = { viewModel.closeChannel() },
                onSendChannelMessage = { caption, mediaType, mediaUri, mediaName ->
                    if (viewModel.isGuestMode) {
                        activeAuthGate = FeatureAuthGate.SEND_MESSAGES
                    } else {
                        viewModel.sendChannelMessage(
                            channelId = activeChannel.id,
                            caption = caption,
                            mediaType = mediaType,
                            mediaUri = mediaUri,
                            mediaName = mediaName
                        )
                    }
                },
                onDeleteChannelMessage = { msgId ->
                    viewModel.deleteChannelMessage(activeChannel.id, msgId)
                },
                onEditChannel = { editingChannel = activeChannel },
                onPostChannelStatus = {
                    requestAddStatus(
                        StatusTargetPreset(
                            type = StatusTargetType.CHANNEL,
                            id = activeChannel.id,
                            name = activeChannel.name
                        )
                    )
                },
                onDeleteChannel = { viewModel.deleteChannel(activeChannel.id) }
            )
        } else if (!isExpanded && activeChat != null) {
            // Compact full-screen chat thread view
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                ChatDetailScreen(
                    chat = activeChat,
                    messagesState = messagesState,
                    isGuestMode = viewModel.isGuestMode,
                    showBackButton = true,
                    onBack = { viewModel.closeChat() },
                    onSendMessage = { text -> requestSendText(activeChat.id, text) },
                    onSendMediaMessage = { caption, mediaType, mediaUri, mediaName ->
                        requestSendMedia(activeChat.id, caption, mediaType, mediaUri, mediaName)
                    },
                    onStartCall = { type -> requestStartCall(activeChat.peerName, type) },
                    onTogglePin = { viewModel.togglePin(activeChat) },
                    onToggleMute = { viewModel.toggleMute(activeChat) },
                    onDeleteChat = { viewModel.deleteChat(activeChat.id) },
                    onEditGroup = { editingGroup = activeChat },
                    onPostGroupStatus = {
                        requestAddStatus(
                            StatusTargetPreset(
                                type = StatusTargetType.GROUP,
                                id = activeChat.id,
                                name = activeChat.peerName
                            )
                        )
                    }
                )
            }
        } else {
            // Main shell (Bottom Bar on phones, NavigationRail + Two-Pane on tablets)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        Spacer(Modifier.height(12.dp))
                        WhatsAppBrandMark(size = 36.dp)
                        Spacer(Modifier.height(20.dp))
                        HomeTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab = tab, selected = selectedTab == tab) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { showProfileDialog = true }) {
                            MonogramAvatar(
                                name = profile.displayName.ifBlank { "You" },
                                photoUrl = profile.photoUrl,
                                size = 32.dp
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    VerticalDivider(color = palette.divider)
                }

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = when (selectedTab) {
                                            HomeTab.CHATS -> stringResource(R.string.app_name)
                                            else -> selectedTab.label
                                        },
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (selectedTab == HomeTab.CHATS) palette.brandTitle
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                actions = {
                                    IconButton(
                                        onClick = { onToggleDarkTheme(!darkTheme) },
                                        modifier = Modifier.testTag("topbar_theme_button")
                                    ) {
                                        Icon(
                                            imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                            contentDescription = "Toggle theme",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    IconButton(
                                        onClick = { showProfileDialog = true },
                                        modifier = Modifier.testTag("topbar_profile_button")
                                    ) {
                                        MonogramAvatar(
                                            name = profile.displayName.ifBlank { "You" },
                                            photoUrl = profile.photoUrl,
                                            size = 32.dp
                                        )
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { topMenuExpanded = true },
                                            modifier = Modifier.testTag("topbar_more_menu_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.MoreVert,
                                                contentDescription = stringResource(R.string.cd_more_options),
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = topMenuExpanded,
                                            onDismissRequest = { topMenuExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("New group") },
                                                leadingIcon = { Icon(Icons.Filled.Groups, null) },
                                                onClick = { topMenuExpanded = false; requestCreateGroup() },
                                                modifier = Modifier.testTag("menu_create_group")
                                            )
                                            DropdownMenuItem(
                                                text = { Text("New channel") },
                                                leadingIcon = { Icon(Icons.Filled.Campaign, null) },
                                                onClick = { topMenuExpanded = false; requestCreateChannel() },
                                                modifier = Modifier.testTag("menu_create_channel")
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Create call link") },
                                                leadingIcon = { Icon(Icons.Filled.AddIcCall, null) },
                                                onClick = { topMenuExpanded = false; requestCreateCallLink() },
                                                modifier = Modifier.testTag("menu_create_call_link")
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Profile") },
                                                leadingIcon = { Icon(Icons.Filled.PersonOutline, null) },
                                                onClick = { topMenuExpanded = false; showProfileDialog = true },
                                                modifier = Modifier.testTag("menu_profile")
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Settings") },
                                                leadingIcon = { Icon(Icons.Filled.Settings, null) },
                                                onClick = { topMenuExpanded = false; showSettingsScreen = true },
                                                modifier = Modifier.testTag("menu_settings")
                                            )
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            )
                            if (viewModel.isGuestMode) {
                                GuestModeBanner(onSignInClick = onSignOutOrSwitchToGoogle)
                            }
                            HorizontalDivider(color = palette.divider, thickness = 0.6.dp)
                        }
                    },
                    bottomBar = {
                        if (!isExpanded) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.navigationBars,
                                tonalElevation = 2.dp
                            ) {
                                HomeTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = { TabIcon(tab = tab, selected = selected) },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        when (selectedTab) {
                            HomeTab.CHATS -> FloatingActionButton(
                                onClick = {
                                    if (viewModel.isGuestMode) {
                                        activeAuthGate = FeatureAuthGate.SEND_MESSAGES
                                    } else {
                                        showNewChatDialog = true
                                    }
                                },
                                containerColor = EmeraldBright,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("fab_new_chat")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChatBubble,
                                    contentDescription = stringResource(R.string.cd_new_chat)
                                )
                            }
                            HomeTab.UPDATES -> FloatingActionButton(
                                onClick = { requestAddStatus(StatusTargetPreset(StatusTargetType.PERSONAL)) },
                                containerColor = EmeraldBright,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("fab_add_status")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Create,
                                    contentDescription = stringResource(R.string.cd_add_status)
                                )
                            }
                            HomeTab.CALLS -> FloatingActionButton(
                                onClick = { requestStartCall("Maya Lin", CallType.VOICE) },
                                containerColor = EmeraldBright,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("fab_new_call")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddIcCall,
                                    contentDescription = stringResource(R.string.cd_voice_call)
                                )
                            }
                            HomeTab.COMMUNITIES -> FloatingActionButton(
                                onClick = requestCreateGroup,
                                containerColor = EmeraldBright,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("fab_new_group")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Groups,
                                    contentDescription = "Create group"
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(if (isExpanded) 0.42f else 1f)
                                .fillMaxHeight()
                        ) {
                            when (selectedTab) {
                                HomeTab.CHATS -> ChatsTabContent(
                                    chatsState = chatsState,
                                    selectedFilter = selectedFilter,
                                    searchQuery = searchQuery,
                                    activeChatId = activeChatId,
                                    onSelectFilter = viewModel::selectFilter,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onChatClick = viewModel::openChat,
                                    onTogglePin = viewModel::togglePin,
                                    onToggleMute = viewModel::toggleMute,
                                    onToggleArchive = viewModel::toggleArchive,
                                    onDeleteChat = { viewModel.deleteChat(it.id) }
                                )
                                HomeTab.UPDATES -> UpdatesTabContent(
                                    profile = profile,
                                    statusesState = statusesState,
                                    channelsState = channelsState,
                                    onAddStatusClick = { requestAddStatus(StatusTargetPreset(StatusTargetType.PERSONAL)) },
                                    onViewStatus = { viewingStatus = it },
                                    onDeleteStatus = { viewModel.deleteStatus(it.id) },
                                    onCreateChannelClick = requestCreateChannel,
                                    onEditChannel = { ch -> editingChannel = ch },
                                    onPostChannelStatus = { ch ->
                                        requestAddStatus(
                                            StatusTargetPreset(
                                                type = StatusTargetType.CHANNEL,
                                                id = ch.id,
                                                name = ch.name
                                            )
                                        )
                                    },
                                    onDeleteChannel = { viewModel.deleteChannel(it.id) },
                                    onOpenChannel = viewModel::openChannel,
                                    onChannelFollowToast = viewModel::showMessage
                                )
                                HomeTab.COMMUNITIES -> CommunitiesTabContent(
                                    onCreateGroupClick = requestCreateGroup,
                                    onCreateChannelClick = requestCreateChannel,
                                    onOpenCommunityChat = { name, subtitle ->
                                        viewModel.createChat(
                                            peerName = name,
                                            peerAbout = subtitle,
                                            chatType = ChatType.GROUP,
                                            initialMessage = "",
                                            openAfterCreate = true
                                        )
                                    }
                                )
                                HomeTab.CALLS -> CallsTabContent(
                                    callsState = callsState,
                                    callLinksState = callLinksState,
                                    onStartCall = requestStartCall,
                                    onDeleteCall = { viewModel.deleteCall(it.id) },
                                    onCreateCallLinkClick = requestCreateCallLink,
                                    onCopyCallLink = copyToClipboard,
                                    onDeleteCallLink = { viewModel.deleteCallLink(it.id) }
                                )
                            }
                        }

                        if (isExpanded) {
                            VerticalDivider(color = palette.divider)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(0.58f)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                if (activeChannel != null) {
                                    ChannelDetailScreen(
                                        channel = activeChannel,
                                        messagesState = channelMessagesState,
                                        isGuestMode = viewModel.isGuestMode,
                                        onBack = { viewModel.closeChannel() },
                                        onSendChannelMessage = { caption, mediaType, mediaUri, mediaName ->
                                            if (viewModel.isGuestMode) {
                                                activeAuthGate = FeatureAuthGate.SEND_MESSAGES
                                            } else {
                                                viewModel.sendChannelMessage(
                                                    channelId = activeChannel.id,
                                                    caption = caption,
                                                    mediaType = mediaType,
                                                    mediaUri = mediaUri,
                                                    mediaName = mediaName
                                                )
                                            }
                                        },
                                        onDeleteChannelMessage = { msgId ->
                                            viewModel.deleteChannelMessage(activeChannel.id, msgId)
                                        },
                                        onEditChannel = { editingChannel = activeChannel },
                                        onPostChannelStatus = {
                                            requestAddStatus(
                                                StatusTargetPreset(
                                                    type = StatusTargetType.CHANNEL,
                                                    id = activeChannel.id,
                                                    name = activeChannel.name
                                                )
                                            )
                                        },
                                        onDeleteChannel = { viewModel.deleteChannel(activeChannel.id) }
                                    )
                                } else if (activeChat != null) {
                                    ChatDetailScreen(
                                        chat = activeChat,
                                        messagesState = messagesState,
                                        isGuestMode = viewModel.isGuestMode,
                                        showBackButton = false,
                                        onBack = {},
                                        onSendMessage = { text -> requestSendText(activeChat.id, text) },
                                        onSendMediaMessage = { caption, mediaType, mediaUri, mediaName ->
                                            requestSendMedia(activeChat.id, caption, mediaType, mediaUri, mediaName)
                                        },
                                        onStartCall = { type -> requestStartCall(activeChat.peerName, type) },
                                        onTogglePin = { viewModel.togglePin(activeChat) },
                                        onToggleMute = { viewModel.toggleMute(activeChat) },
                                        onDeleteChat = { viewModel.deleteChat(activeChat.id) },
                                        onEditGroup = { editingGroup = activeChat },
                                        onPostGroupStatus = {
                                            requestAddStatus(
                                                StatusTargetPreset(
                                                    type = StatusTargetType.GROUP,
                                                    id = activeChat.id,
                                                    name = activeChat.peerName
                                                )
                                            )
                                        }
                                    )
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(32.dp)
                                    ) {
                                        WhatsAppBrandMark(size = 64.dp)
                                        Spacer(Modifier.height(16.dp))
                                        Text(
                                            text = "Select a chat to start messaging",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Your conversations, media, channels, and call links stay right here.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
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

    if (showNewChatDialog) {
        NewChatDialog(
            onDismiss = { showNewChatDialog = false },
            onCreate = { name, about, type, firstMsg ->
                showNewChatDialog = false
                viewModel.createChat(name, about, type, firstMsg)
            }
        )
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            onDismiss = { showCreateGroupDialog = false },
            onCreateGroup = { name, desc, members, photoUrl ->
                showCreateGroupDialog = false
                viewModel.createGroup(name, desc, members, photoUrl)
            }
        )
    }

    if (showCreateChannelDialog) {
        CreateChannelDialog(
            onDismiss = { showCreateChannelDialog = false },
            onCreateChannel = { name, desc, cat, accentHex, photoUrl ->
                showCreateChannelDialog = false
                viewModel.createChannel(name, desc, cat, accentHex, photoUrl)
            }
        )
    }

    if (showCallLinkDialog) {
        CreateCallLinkDialog(
            latestLink = latestCallLink,
            onGenerateLink = { type -> viewModel.createCallLink(type) },
            onCopyLink = copyToClipboard,
            onShareLink = shareLink,
            onDismiss = {
                showCallLinkDialog = false
                viewModel.clearLatestCallLink()
            }
        )
    }

    if (showStatusComposer) {
        StatusComposerDialog(
            groups = availableGroups,
            channels = availableChannels,
            initialTarget = statusTargetPreset,
            onDismiss = { showStatusComposer = false },
            onPost = { caption, bgHex, mediaType, mediaUri, mediaName, targetType, targetId, targetName ->
                showStatusComposer = false
                viewModel.postStatus(
                    caption = caption,
                    bgColorHex = bgHex,
                    mediaType = mediaType,
                    mediaUri = mediaUri,
                    mediaName = mediaName,
                    targetType = targetType,
                    targetId = targetId,
                    targetName = targetName
                )
            }
        )
    }

    viewingStatus?.let { status ->
        StatusViewerDialog(
            status = status,
            onDismiss = { viewingStatus = null }
        )
    }

    if (showProfileDialog) {
        ProfilePageDialog(
            profile = profile,
            isGuestMode = viewModel.isGuestMode,
            darkTheme = darkTheme,
            onToggleDarkTheme = onToggleDarkTheme,
            onSaveProfile = viewModel::updateProfile,
            onSignOutOrAuth = onSignOutOrSwitchToGoogle,
            onDismiss = { showProfileDialog = false }
        )
    }

    editingGroup?.let { grp ->
        EditGroupDialog(
            group = grp,
            onSave = { name, about, photoUrl, socialLinks ->
                viewModel.updateGroup(grp.id, name, about, photoUrl, socialLinks)
            },
            onPostGroupStatus = {
                requestAddStatus(
                    StatusTargetPreset(
                        type = StatusTargetType.GROUP,
                        id = grp.id,
                        name = grp.peerName
                    )
                )
            },
            onDismiss = { editingGroup = null }
        )
    }

    editingChannel?.let { ch ->
        EditChannelDialog(
            channel = ch,
            onSave = { name, desc, cat, accentHex, photoUrl, socialLinks ->
                viewModel.updateChannel(ch.id, name, desc, cat, accentHex, photoUrl, socialLinks)
            },
            onPostChannelStatus = {
                requestAddStatus(
                    StatusTargetPreset(
                        type = StatusTargetType.CHANNEL,
                        id = ch.id,
                        name = ch.name
                    )
                )
            },
            onDismiss = { editingChannel = null }
        )
    }

    activeCall?.let { (peer, callType) ->
        ActiveCallDialog(
            peerName = peer,
            callType = callType,
            onEndCall = { duration ->
                activeCall = null
                viewModel.logCall(peer, callType, duration)
                viewModel.showMessage("Call ended (${duration}s) and logged")
            }
        )
    }
}

@Composable
private fun TabIcon(tab: HomeTab, selected: Boolean) {
    val icon = when (tab) {
        HomeTab.CHATS -> if (selected) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat
        HomeTab.UPDATES -> if (selected) Icons.Filled.Update else Icons.Outlined.Update
        HomeTab.COMMUNITIES -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
        HomeTab.CALLS -> if (selected) Icons.Filled.Phone else Icons.Outlined.Phone
    }
    Icon(imageVector = icon, contentDescription = tab.label)
}

@Composable
private fun GuestModeBanner(onSignInClick: () -> Unit) {
    val palette = LocalChatPalette.current
    Surface(
        color = palette.guestBannerBg,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSignInClick)
            .testTag("guest_mode_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Filled.PersonOutline,
                    contentDescription = null,
                    tint = palette.guestBannerContent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.guest_banner_title)} · Local preview",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.guestBannerContent
                )
            }
            Text(
                text = stringResource(R.string.guest_banner_action),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.guestBannerContent
            )
        }
    }
}
