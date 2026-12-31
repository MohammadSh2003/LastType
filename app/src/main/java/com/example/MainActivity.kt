package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.CopyNevisAccessibilityService
import com.example.service.GlobalCaptureStatus
import com.example.ui.CopyNevisViewModel
import com.example.ui.EditorUiState
import com.example.ui.HistoryUiState
import com.example.ui.UiEvent
import com.example.ui.components.AccessibilityDisclosureDialog
import com.example.ui.components.EncryptionErrorBanner
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LanguageOnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CopyNevisTheme

private enum class AppDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    EDITOR(
        route = "editor",
        selectedIcon = Icons.Rounded.EditNote,
        unselectedIcon = Icons.Outlined.EditNote,
        testTag = "nav_editor",
    ),
    HISTORY(
        route = "history",
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history",
    ),
    SETTINGS(
        route = "settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
    );

    fun label(strings: AppStrings): String = when (this) {
        EDITOR -> strings.tabEditor
        HISTORY -> strings.tabHistory
        SETTINGS -> strings.tabSettings
    }
}

class MainActivity : ComponentActivity() {
    private val viewModel: CopyNevisViewModel by viewModels {
        CopyNevisViewModel.Factory((application as CopyNevisApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleExternalTextIntent(intent)
        viewModel.refreshAccessibilityStatus(this)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
            val strings = remember(settings.appLanguage) { stringsFor(settings.appLanguage) }

            CompositionLocalProvider(
                LocalAppStrings provides strings,
                LocalLayoutDirection provides strings.layoutDirection,
            ) {
                CopyNevisTheme(themeMode = settings.themeMode) {
                    if (!settingsLoaded) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background),
                        )
                    } else if (!settings.hasSelectedLanguage) {
                        LanguageOnboardingScreen(
                            initialLanguage = settings.appLanguage,
                            onLanguageConfirmed = { lang ->
                                viewModel.selectLanguage(lang, markSelected = true)
                            },
                            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.navigationBars),
                        )
                    } else {
                        CopyNevisRoot(viewModel = viewModel)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleExternalTextIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAccessibilityStatus(this)
    }

    override fun onPause() {
        super.onPause()
        viewModel.persistOnPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            viewModel.refreshClipboardPreview()
            viewModel.refreshAccessibilityStatus(this)
        }
    }

    private fun handleExternalTextIntent(intent: Intent?) {
        if (intent == null) return
        val extracted = when (intent.action) {
            Intent.ACTION_SEND -> if (intent.type == "text/plain") {
                intent.getStringExtra(Intent.EXTRA_TEXT)
            } else {
                null
            }

            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            else -> null
        }
        if (!extracted.isNullOrBlank()) {
            viewModel.handleIncomingText(extracted)
            intent.action = Intent.ACTION_MAIN
        }
    }
}

@Composable
private fun CopyNevisRoot(viewModel: CopyNevisViewModel) {
    val s = LocalAppStrings.current
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isAccessibilityEnabled by viewModel.isAccessibilityEnabled.collectAsStateWithLifecycle()
    val captureStatus by viewModel.globalCaptureStatus.collectAsStateWithLifecycle()
    val encryptionError by viewModel.encryptionError.collectAsStateWithLifecycle()
    val recentSourceApps by viewModel.recentSourceApps.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.EDITOR) }
    var showDisclosureDialog by remember { mutableStateOf(false) }
    var isStartupAccessPrompt by remember { mutableStateOf(false) }
    var hasPromptedAccessibilityThisLaunch by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        if (!hasPromptedAccessibilityThisLaunch && !CopyNevisAccessibilityService.isServiceEnabled(context)) {
            hasPromptedAccessibilityThisLaunch = true
            isStartupAccessPrompt = true
            showDisclosureDialog = true
        }
    }

    LaunchedEffect(isAccessibilityEnabled) {
        if (isAccessibilityEnabled && isStartupAccessPrompt) {
            showDisclosureDialog = false
            isStartupAccessPrompt = false
        }
    }

    val openAccessibilitySettings = remember(context) {
        {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
            Unit
        }
    }

    val openAppSettings = remember(context) {
        {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
            Unit
        }
    }

    val openSupportUrl = remember(context) {
        { url: String ->
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
            Unit
        }
    }

    if (showDisclosureDialog) {
        val isKilled = isStartupAccessPrompt && settings.wasServicePreviouslyEnabled && !isAccessibilityEnabled
        AccessibilityDisclosureDialog(
            onConfirm = {
                showDisclosureDialog = false
                isStartupAccessPrompt = false
                openAccessibilitySettings()
            },
            onDismiss = {
                showDisclosureDialog = false
                isStartupAccessPrompt = false
            },
            titleOverride = when {
                isKilled -> s.globalKilledTitle
                isStartupAccessPrompt -> s.accessPromptTitle
                else -> null
            },
            bodyOverride = when {
                isKilled -> "${s.globalKilledDesc}\n\n${s.accessPromptBody}"
                isStartupAccessPrompt -> s.accessPromptBody
                else -> null
            },
            confirmLabelOverride = if (isStartupAccessPrompt) s.accessPromptEnableBtn else null,
            dismissLabelOverride = if (isStartupAccessPrompt) s.accessPromptLaterBtn else null,
        )
    }

    BackHandler(enabled = currentDestination != AppDestination.EDITOR) {
        currentDestination = AppDestination.EDITOR
    }

    LaunchedEffect(viewModel, s) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.UndoDelete -> {
                    val result = snackbarHostState.showSnackbar(
                        message = s.deletedSnackbar,
                        actionLabel = s.undoAction,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreDeletedDraft(event.draft)
                    }
                }

                UiEvent.OpenEditor -> {
                    currentDestination = AppDestination.EDITOR
                }

                UiEvent.TriggerHaptic -> {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }

                is UiEvent.ShareText -> {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, event.text)
                    }
                    val chooser = Intent.createChooser(sendIntent, s.shareChooserTitle)
                    context.startActivity(chooser)
                }
            }
        }
    }

    val atmosphericBackground = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f),
            MaterialTheme.colorScheme.background,
        )
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(atmosphericBackground),
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        if (useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    AppDestination.entries.forEach { destination ->
                        val selected = currentDestination == destination
                        val label = destination.label(s)
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                currentDestination = destination
                                if (destination == AppDestination.HISTORY) {
                                    viewModel.refreshClipboardPreview()
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = label,
                                )
                            },
                            label = { Text(label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            modifier = Modifier.testTag(destination.testTag),
                        )
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.statusBars,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        if (encryptionError != null) {
                            EncryptionErrorBanner(onDismiss = viewModel::dismissEncryptionError)
                        }
                        DestinationContent(
                            destination = currentDestination,
                            viewModel = viewModel,
                            editorState = editorState,
                            historyState = historyState,
                            settings = settings,
                            isAccessibilityEnabled = isAccessibilityEnabled,
                            captureStatus = captureStatus,
                            recentSourceApps = recentSourceApps,
                            onRequestEnableService = { showDisclosureDialog = true },
                            onOpenAccessibilitySettings = openAccessibilitySettings,
                            onOpenAppSettings = openAppSettings,
                            onOpenSupportUrl = openSupportUrl,
                            onNavigateToEditor = { currentDestination = AppDestination.EDITOR },
                        )
                    }
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 2.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        AppDestination.entries.forEach { destination ->
                            val selected = currentDestination == destination
                            val label = destination.label(s)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentDestination = destination
                                    if (destination == AppDestination.HISTORY) {
                                        viewModel.refreshClipboardPreview()
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(destination.testTag),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (encryptionError != null) {
                        EncryptionErrorBanner(onDismiss = viewModel::dismissEncryptionError)
                    }
                    DestinationContent(
                        destination = currentDestination,
                        viewModel = viewModel,
                        editorState = editorState,
                        historyState = historyState,
                        settings = settings,
                        isAccessibilityEnabled = isAccessibilityEnabled,
                        captureStatus = captureStatus,
                        recentSourceApps = recentSourceApps,
                        onRequestEnableService = { showDisclosureDialog = true },
                        onOpenAccessibilitySettings = openAccessibilitySettings,
                        onOpenAppSettings = openAppSettings,
                        onOpenSupportUrl = openSupportUrl,
                        onNavigateToEditor = { currentDestination = AppDestination.EDITOR },
                    )
                }
            }
        }
    }
}

@Composable
private fun DestinationContent(
    destination: AppDestination,
    viewModel: CopyNevisViewModel,
    editorState: EditorUiState,
    historyState: HistoryUiState,
    settings: com.example.data.preferences.UserSettings,
    isAccessibilityEnabled: Boolean,
    captureStatus: GlobalCaptureStatus,
    recentSourceApps: List<Pair<String, String>>,
    onRequestEnableService: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenSupportUrl: (String) -> Unit,
    onNavigateToEditor: () -> Unit,
) {
    Crossfade(
        targetState = destination,
        animationSpec = tween(durationMillis = 200),
        label = "screen_crossfade",
    ) { target ->
        when (target) {
            AppDestination.EDITOR -> EditorScreen(
                uiState = editorState,
                settings = settings,
                isAccessibilityEnabled = isAccessibilityEnabled,
                captureStatus = captureStatus,
                onRequestEnableService = onRequestEnableService,
                onToggleGlobalEnabled = viewModel::setGlobalServiceEnabled,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onOpenAppSettings = onOpenAppSettings,
                onTextChanged = viewModel::onTextChanged,
                onToggleLiveCopy = { viewModel.toggleLiveCopy(!settings.liveCopyEnabled) },
                onDismissRecoveredBanner = viewModel::dismissRecoveredBanner,
                onUndo = viewModel::undo,
                onRedo = viewModel::redo,
                onCopy = viewModel::manualCopy,
                onPaste = viewModel::pasteFromClipboard,
                onSaveSnapshot = viewModel::saveSnapshotNow,
                onNewDraft = viewModel::startNewDraft,
                onCycleDirection = viewModel::cycleTextDirection,
                onShare = viewModel::shareCurrentText,
            )

            AppDestination.HISTORY -> HistoryScreen(
                historyState = historyState,
                activeDraftId = editorState.activeDraftId,
                clipboardPreview = editorState.currentClipboardPreview,
                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                onFilterChanged = viewModel::onFilterChanged,
                onRefreshClipboard = viewModel::refreshClipboardPreview,
                onSaveClipboardToHistory = viewModel::saveClipboardToHistory,
                onOpenClipboardInEditor = { clipText ->
                    viewModel.handleIncomingText(clipText)
                    onNavigateToEditor()
                },
                onOpenDraft = { draft ->
                    viewModel.openDraftInEditor(draft)
                    onNavigateToEditor()
                },
                onCopyDraft = { draft ->
                    viewModel.copyArbitraryText(draft.content)
                },
                onTogglePin = viewModel::toggleDraftPinned,
                onShareDraft = { draft -> viewModel.shareText(draft.content) },
                onDeleteDraft = viewModel::deleteDraft,
                onClearUnpinned = viewModel::clearUnpinnedHistory,
            )

            AppDestination.SETTINGS -> {
                val context = LocalContext.current
                SettingsScreen(
                    settings = settings,
                    isAccessibilityEnabled = isAccessibilityEnabled,
                    captureStatus = captureStatus,
                    recentSourceApps = recentSourceApps,
                    onLanguageSelected = { lang -> viewModel.selectLanguage(lang, markSelected = true) },
                    onRequestEnableService = onRequestEnableService,
                    onToggleGlobalEnabled = viewModel::setGlobalServiceEnabled,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onOpenAppSettings = onOpenAppSettings,
                    onToggleLiveCopy = viewModel::toggleLiveCopy,
                    onToggleAutoSave = viewModel::setAutoSaveEnabled,
                    onRetentionSelected = viewModel::setRetentionPeriod,
                    onToggleProtectClipboard = viewModel::setProtectClipboardOnClear,
                    onToggleMarkSensitive = viewModel::setMarkClipSensitive,
                    onToggleIgnorePasswords = viewModel::setIgnorePasswordFields,
                    onToggleStatusNotification = { enabled ->
                        viewModel.setStatusNotificationEnabled(enabled, context)
                    },
                    onAddExcludedPackage = viewModel::addExcludedPackage,
                    onRemoveExcludedPackage = viewModel::removeExcludedPackage,
                    onToggleHaptics = viewModel::setHapticsEnabled,
                    onFontSizeChanged = viewModel::setEditorFontSize,
                    onThemeModeSelected = viewModel::setThemeMode,
                    onTextDirectionSelected = viewModel::setTextDirection,
                    onOpenSupportUrl = onOpenSupportUrl,
                    onCopyTonAddress = { address -> viewModel.copyArbitraryText(address) },
                )
            }
        }
    }
}
