package com.example.ui

import android.content.Context
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.clipboard.ClipboardHelper
import com.example.data.local.DraftEntity
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.RetentionPeriod
import com.example.data.preferences.TextDirectionMode
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserSettings
import com.example.data.repository.DraftRepository
import com.example.data.repository.TextMetrics
import com.example.security.EncryptionError
import com.example.service.CopyNevisAccessibilityService
import com.example.service.GlobalCaptureStatus
import com.example.service.StatusNotificationHelper
import com.example.ui.i18n.stringsFor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HistoryFilter {
    ALL, PINNED, TODAY
}

sealed class UiEvent {
    data class UndoDelete(val draft: DraftEntity) : UiEvent()
    data object OpenEditor : UiEvent()
    data object TriggerHaptic : UiEvent()
    data class ShareText(val text: String) : UiEvent()
}

data class EditorUiState(
    val value: TextFieldValue = TextFieldValue(""),
    val activeDraftId: Long? = null,
    val charCount: Int = 0,
    val wordCount: Int = 0,
    val lineCount: Int = 1,
    val lastSavedAt: Long? = null,
    val saveFlashCounter: Int = 0,
    val recoveredBannerVisible: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val currentClipboardPreview: String? = null,
    val isInitialized: Boolean = false,
)

data class HistoryUiState(
    val drafts: List<DraftEntity> = emptyList(),
    val searchQuery: String = "",
    val filter: HistoryFilter = HistoryFilter.ALL,
)

class CopyNevisViewModel(
    private val draftRepository: DraftRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val clipboardHelper: ClipboardHelper,
) : ViewModel() {

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    val settings: StateFlow<UserSettings> = preferencesRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserSettings(),
        )

    private val _isAccessibilityEnabled = MutableStateFlow(false)
    val isAccessibilityEnabled: StateFlow<Boolean> = _isAccessibilityEnabled.asStateFlow()

    val globalCaptureStatus: StateFlow<GlobalCaptureStatus> = CopyNevisAccessibilityService.status

    val encryptionError: StateFlow<EncryptionError?> = draftRepository.encryptionError

    fun dismissEncryptionError() {
        draftRepository.clearEncryptionError()
    }

    val recentSourceApps: StateFlow<List<Pair<String, String>>> = draftRepository.allDrafts
        .map { drafts ->
            drafts.mapNotNull { draft ->
                val pkg = draft.sourcePackage ?: return@mapNotNull null
                val label = draft.sourceAppLabel?.takeIf { it.isNotBlank() } ?: pkg
                pkg to label
            }.distinctBy { it.first }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _editorState = MutableStateFlow(EditorUiState())
    val editorState: StateFlow<EditorUiState> = _editorState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)

    val historyState: StateFlow<HistoryUiState> = combine(
        draftRepository.allDrafts,
        _searchQuery,
        _historyFilter,
    ) { drafts, query, filter ->
        val filtered = drafts.filter { draft ->
            val matchesFilter = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.PINNED -> draft.isPinned
                HistoryFilter.TODAY -> com.example.ui.util.isToday(draft.updatedAt)
            }
            val matchesQuery = query.isBlank() ||
                draft.title.contains(query, ignoreCase = true) ||
                draft.content.contains(query, ignoreCase = true) ||
                (draft.sourceAppLabel?.contains(query, ignoreCase = true) == true)
            matchesFilter && matchesQuery
        }
        HistoryUiState(
            drafts = filtered,
            searchQuery = query,
            filter = filter,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val undoStack = ArrayDeque<TextFieldValue>()
    private val redoStack = ArrayDeque<TextFieldValue>()
    private val maxHistoryDepth = 60

    private var lastUndoPushTime = 0L
    private var lastSavedEditorContent: String? = null
    private var firstUnsavedEditorChangeAt = 0L
    private var autoSaveJob: Job? = null
    private var pendingExternalText: String? = null

    init {
        viewModelScope.launch {
            val initialSettings = preferencesRepository.settingsFlow.first()
            _settingsLoaded.value = true
            if (initialSettings.retentionPeriod.durationMillis > 0L) {
                draftRepository.deleteExpiredDrafts(initialSettings.retentionPeriod.durationMillis)
            }
        }
        restoreLastDraft()
    }

    private fun restoreLastDraft() {
        viewModelScope.launch {
            val active = draftRepository.getActiveDraft()
            val external = pendingExternalText
            pendingExternalText = null

            when {
                !external.isNullOrEmpty() -> {
                    val tfv = TextFieldValue(external, TextRange(external.length))
                    updateEditorValueState(tfv, activeDraftId = null, showRecovered = false)
                    persistDraftImmediately(external, draftId = null)
                }

                active != null && active.content.isNotEmpty() -> {
                    val tfv = TextFieldValue(active.content, TextRange(active.content.length))
                    updateEditorValueState(tfv, activeDraftId = active.id, showRecovered = true)
                }

                else -> {
                    _editorState.update { it.copy(isInitialized = true) }
                }
            }
            refreshClipboardPreview()
        }
    }

    fun handleIncomingText(text: String) {
        if (text.isBlank()) return
        if (!_editorState.value.isInitialized) {
            pendingExternalText = text
            return
        }
        viewModelScope.launch {
            val current = _editorState.value.value.text
            if (current.isNotBlank() && current != text) {
                draftRepository.saveSnapshot(current, markActive = false)
            }
            pushUndoSnapshot(_editorState.value.value)
            val newValue = TextFieldValue(text, TextRange(text.length))
            _editorState.update {
                it.copy(
                    value = newValue,
                    activeDraftId = null,
                    charCount = TextMetrics.charCount(text),
                    wordCount = TextMetrics.wordCount(text),
                    lineCount = TextMetrics.lineCount(text),
                    recoveredBannerVisible = false,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty(),
                )
            }
            persistDraftImmediately(text, draftId = null)
            _events.emit(UiEvent.OpenEditor)
        }
    }

    fun onTextChanged(newValue: TextFieldValue) {
        val oldValue = _editorState.value.value
        val textChanged = newValue.text != oldValue.text

        if (textChanged) {
            val now = System.currentTimeMillis()
            if (oldValue.text.isNotEmpty() &&
                (now - lastUndoPushTime > 700L || kotlin.math.abs(newValue.text.length - oldValue.text.length) > 1)
            ) {
                pushUndoSnapshot(oldValue)
                lastUndoPushTime = now
            } else if (oldValue.text.isEmpty() && undoStack.isEmpty()) {
                pushUndoSnapshot(oldValue)
                lastUndoPushTime = now
            }
            redoStack.clear()
        }

        _editorState.update {
            it.copy(
                value = newValue,
                charCount = TextMetrics.charCount(newValue.text),
                wordCount = TextMetrics.wordCount(newValue.text),
                lineCount = TextMetrics.lineCount(newValue.text),
                recoveredBannerVisible = if (textChanged) false else it.recoveredBannerVisible,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }

        if (textChanged) {
            scheduleSilentSave(newValue.text)
        }
    }

    private fun scheduleSilentSave(content: String) {
        if (!settings.value.liveCopyEnabled) return
        autoSaveJob?.cancel()
        if (content.isEmpty() || content == lastSavedEditorContent) {
            firstUnsavedEditorChangeAt = 0L
            return
        }
        val now = System.currentTimeMillis()
        if (firstUnsavedEditorChangeAt == 0L) {
            firstUnsavedEditorChangeAt = now
        }
        val elapsed = now - firstUnsavedEditorChangeAt
        if (elapsed >= MAX_WAIT_FLUSH_MS) {
            firstUnsavedEditorChangeAt = 0L
            autoSaveJob = viewModelScope.launch {
                val saved = persistDraftImmediately(content, _editorState.value.activeDraftId)
                if (saved) {
                    _editorState.update {
                        it.copy(
                            lastSavedAt = System.currentTimeMillis(),
                            saveFlashCounter = it.saveFlashCounter + 1,
                        )
                    }
                }
            }
            return
        }

        val waitMs = minOf(DEBOUNCE_DELAY_MS, MAX_WAIT_FLUSH_MS - elapsed)
        autoSaveJob = viewModelScope.launch {
            delay(waitMs)
            firstUnsavedEditorChangeAt = 0L
            val saved = persistDraftImmediately(content, _editorState.value.activeDraftId)
            if (saved) {
                _editorState.update {
                    it.copy(
                        lastSavedAt = System.currentTimeMillis(),
                        saveFlashCounter = it.saveFlashCounter + 1,
                    )
                }
            }
        }
    }

    fun persistOnPause() {
        autoSaveJob?.cancel()
        firstUnsavedEditorChangeAt = 0L
        val current = _editorState.value
        if (current.value.text.isEmpty() || current.value.text == lastSavedEditorContent) return
        if (settings.value.autoSaveEnabled && settings.value.liveCopyEnabled) {
            viewModelScope.launch {
                persistDraftImmediately(current.value.text, current.activeDraftId)
            }
        }
    }

    private suspend fun persistDraftImmediately(content: String, draftId: Long?): Boolean {
        if (content.isEmpty() && draftId == null) return false
        if (content == lastSavedEditorContent && draftId != null) return false
        val savedId = draftRepository.saveActiveDraft(draftId, content) ?: return false
        lastSavedEditorContent = content
        firstUnsavedEditorChangeAt = 0L
        _editorState.update { it.copy(activeDraftId = savedId) }
        return true
    }

    fun dismissRecoveredBanner() {
        _editorState.update { it.copy(recoveredBannerVisible = false) }
    }

    fun refreshClipboardPreview() {
        val clip = clipboardHelper.readCurrentText()
        _editorState.update { it.copy(currentClipboardPreview = clip) }
    }

    fun manualCopy() {
        val text = _editorState.value.value.text
        if (text.isEmpty()) return
        val ok = clipboardHelper.copyText(
            text = text,
            markSensitive = settings.value.markClipSensitive,
        )
        if (ok) {
            _editorState.update {
                it.copy(
                    lastSavedAt = System.currentTimeMillis(),
                    saveFlashCounter = it.saveFlashCounter + 1,
                    currentClipboardPreview = text,
                )
            }
            emitHaptic()
        }
    }

    fun copyArbitraryText(text: String) {
        if (text.isEmpty()) return
        val ok = clipboardHelper.copyText(
            text = text,
            markSensitive = settings.value.markClipSensitive,
        )
        if (ok) {
            _editorState.update {
                it.copy(
                    currentClipboardPreview = text,
                    lastSavedAt = System.currentTimeMillis(),
                    saveFlashCounter = it.saveFlashCounter + 1,
                )
            }
            emitHaptic()
        }
    }

    fun pasteFromClipboard() {
        val clip = clipboardHelper.readCurrentText()
        if (clip.isNullOrEmpty()) return
        val current = _editorState.value.value
        val start = current.selection.min.coerceIn(0, current.text.length)
        val end = current.selection.max.coerceIn(start, current.text.length)
        val merged = current.text.substring(0, start) + clip + current.text.substring(end)
        val cursor = start + clip.length
        pushUndoSnapshot(current)
        onTextChanged(TextFieldValue(merged, TextRange(cursor)))
        emitHaptic()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _editorState.value.value
        redoStack.addLast(current)
        val prev = undoStack.removeLast()
        _editorState.update {
            it.copy(
                value = prev,
                charCount = TextMetrics.charCount(prev.text),
                wordCount = TextMetrics.wordCount(prev.text),
                lineCount = TextMetrics.lineCount(prev.text),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleSilentSave(prev.text)
        emitHaptic()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _editorState.value.value
        undoStack.addLast(current)
        val next = redoStack.removeLast()
        _editorState.update {
            it.copy(
                value = next,
                charCount = TextMetrics.charCount(next.text),
                wordCount = TextMetrics.wordCount(next.text),
                lineCount = TextMetrics.lineCount(next.text),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleSilentSave(next.text)
        emitHaptic()
    }

    fun saveSnapshotNow() {
        val text = _editorState.value.value.text
        if (text.isBlank()) return
        viewModelScope.launch {
            val savedId = draftRepository.saveActiveDraft(_editorState.value.activeDraftId, text) ?: return@launch
            lastSavedEditorContent = text
            _editorState.update {
                it.copy(
                    activeDraftId = savedId,
                    lastSavedAt = System.currentTimeMillis(),
                    saveFlashCounter = it.saveFlashCounter + 1,
                )
            }
            emitHaptic()
        }
    }

    fun startNewDraft() {
        val current = _editorState.value.value.text
        viewModelScope.launch {
            if (current.isNotBlank()) {
                draftRepository.saveActiveDraft(_editorState.value.activeDraftId, current)
            }
            draftRepository.startNewDraftSession()
            lastSavedEditorContent = null
            firstUnsavedEditorChangeAt = 0L
            undoStack.clear()
            redoStack.clear()
            autoSaveJob?.cancel()
            _editorState.update {
                it.copy(
                    value = TextFieldValue(""),
                    activeDraftId = null,
                    charCount = 0,
                    wordCount = 0,
                    lineCount = 1,
                    recoveredBannerVisible = false,
                    canUndo = false,
                    canRedo = false,
                )
            }
            if (!settings.value.protectClipboardOnClear) {
                clipboardHelper.clearClipboard()
                _editorState.update { it.copy(currentClipboardPreview = null) }
            }
            emitHaptic()
        }
    }

    fun shareCurrentText() {
        val text = _editorState.value.value.text
        if (text.isBlank()) return
        _events.tryEmit(UiEvent.ShareText(text))
    }

    fun shareText(text: String) {
        if (text.isBlank()) return
        _events.tryEmit(UiEvent.ShareText(text))
    }

    fun openDraftInEditor(draft: DraftEntity) {
        viewModelScope.launch {
            val selected = draftRepository.selectDraftAsActive(draft.id) ?: draft
            lastSavedEditorContent = selected.content
            firstUnsavedEditorChangeAt = 0L
            undoStack.clear()
            redoStack.clear()
            val tfv = TextFieldValue(selected.content, TextRange(selected.content.length))
            updateEditorValueState(tfv, activeDraftId = selected.id, showRecovered = false)
            emitHaptic()
        }
    }

    fun saveClipboardToHistory() {
        val clip = clipboardHelper.readCurrentText()
        if (clip.isNullOrBlank()) return
        viewModelScope.launch {
            draftRepository.saveSnapshot(clip, markActive = false)
            emitHaptic()
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onFilterChanged(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun toggleDraftPinned(draft: DraftEntity) {
        viewModelScope.launch {
            draftRepository.togglePinned(draft.id, !draft.isPinned)
            emitHaptic()
        }
    }

    fun deleteDraft(draft: DraftEntity) {
        viewModelScope.launch {
            draftRepository.deleteDraft(draft.id)
            if (_editorState.value.activeDraftId == draft.id) {
                _editorState.update { it.copy(activeDraftId = null) }
            }
            _events.emit(UiEvent.UndoDelete(draft))
        }
    }

    fun restoreDeletedDraft(draft: DraftEntity) {
        viewModelScope.launch {
            draftRepository.restoreDraft(draft)
        }
    }

    fun clearUnpinnedHistory() {
        viewModelScope.launch {
            draftRepository.deleteUnpinnedInactiveDrafts()
            emitHaptic()
        }
    }

    // Settings mutations
    fun selectLanguage(language: AppLanguage, markSelected: Boolean = true) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language, markSelected = markSelected)
            emitHaptic()
        }
    }

    fun refreshAccessibilityStatus(context: Context) {
        val enabled = CopyNevisAccessibilityService.isServiceEnabled(context)
        _isAccessibilityEnabled.value = enabled
        if (enabled) {
            StatusNotificationHelper.cancelServiceStoppedAlert(context)
            viewModelScope.launch {
                preferencesRepository.setWasServicePreviouslyEnabled(true)
            }
        }
    }

    fun setGlobalServiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setGlobalServiceEnabled(enabled)
            emitHaptic()
        }
    }

    fun setRetentionPeriod(period: RetentionPeriod) {
        viewModelScope.launch {
            preferencesRepository.setRetentionPeriod(period)
            if (period.durationMillis > 0L) {
                draftRepository.deleteExpiredDrafts(period.durationMillis)
            }
            emitHaptic()
        }
    }

    fun setIgnorePasswordFields(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setIgnorePasswordFields(enabled)
            emitHaptic()
        }
    }

    fun addExcludedPackage(pkg: String) {
        val clean = pkg.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            preferencesRepository.addExcludedPackage(clean)
            emitHaptic()
        }
    }

    fun removeExcludedPackage(pkg: String) {
        viewModelScope.launch {
            preferencesRepository.removeExcludedPackage(pkg)
            emitHaptic()
        }
    }

    fun setStatusNotificationEnabled(enabled: Boolean, context: Context) {
        viewModelScope.launch {
            preferencesRepository.setStatusNotificationEnabled(enabled)
            if (enabled) {
                val strings = stringsFor(settings.value.appLanguage)
                StatusNotificationHelper.showOrUpdate(
                    context = context,
                    title = strings.notifTitle,
                    subtitle = strings.notifIdleSubtitle,
                    copyActionLabel = strings.notifCopyLast,
                    canCopyLast = CopyNevisAccessibilityService.lastCapturedTextSnapshot.isNotBlank(),
                )
            } else {
                StatusNotificationHelper.cancel(context)
            }
            emitHaptic()
        }
    }

    fun toggleLiveCopy(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setLiveCopyEnabled(enabled)
            emitHaptic()
        }
    }

    fun setAutoSaveEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoSaveEnabled(enabled) }
    }

    fun setProtectClipboardOnClear(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setProtectClipboardOnClear(enabled) }
    }

    fun setMarkClipSensitive(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setMarkClipSensitive(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticsEnabled(enabled) }
    }

    fun setEditorFontSize(sizeSp: Float) {
        viewModelScope.launch { preferencesRepository.setEditorFontSizeSp(sizeSp) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun cycleTextDirection() {
        val next = when (settings.value.textDirectionMode) {
            TextDirectionMode.RTL -> TextDirectionMode.LTR
            TextDirectionMode.LTR -> TextDirectionMode.AUTO
            TextDirectionMode.AUTO -> TextDirectionMode.RTL
        }
        viewModelScope.launch {
            preferencesRepository.setTextDirectionMode(next)
            emitHaptic()
        }
    }

    fun setTextDirection(mode: TextDirectionMode) {
        viewModelScope.launch { preferencesRepository.setTextDirectionMode(mode) }
    }

    private fun updateEditorValueState(
        value: TextFieldValue,
        activeDraftId: Long?,
        showRecovered: Boolean,
    ) {
        _editorState.update {
            it.copy(
                value = value,
                activeDraftId = activeDraftId,
                charCount = TextMetrics.charCount(value.text),
                wordCount = TextMetrics.wordCount(value.text),
                lineCount = TextMetrics.lineCount(value.text),
                recoveredBannerVisible = showRecovered,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                isInitialized = true,
            )
        }
    }

    private fun pushUndoSnapshot(snapshot: TextFieldValue) {
        if (undoStack.lastOrNull()?.text == snapshot.text) return
        undoStack.addLast(snapshot)
        while (undoStack.size > maxHistoryDepth) {
            undoStack.removeFirst()
        }
    }

    private fun emitHaptic() {
        if (settings.value.hapticsEnabled) {
            _events.tryEmit(UiEvent.TriggerHaptic)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CopyNevisViewModel(
                draftRepository = container.draftRepository,
                preferencesRepository = container.userPreferences,
                clipboardHelper = container.clipboardHelper,
            ) as T
        }
    }

    private companion object {
        const val DEBOUNCE_DELAY_MS = 400L
        const val MAX_WAIT_FLUSH_MS = 1_000L
    }
}
