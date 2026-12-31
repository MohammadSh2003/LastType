package com.example.service

import com.example.data.preferences.UserSettings
import com.example.security.SensitiveTextGuard
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class PendingSaveRequest(
    val text: String,
    val sourcePackage: String,
    val sourceAppLabel: String,
    val sessionKey: String,
    val generation: Long,
)

/**
 * Manages debounce/max-wait saving, atomic cleanup of partial sensitive drafts across
 * database/memory/notification, and synchronous final flushing before service destruction.
 */
class CaptureSessionController(
    private val scope: CoroutineScope,
    private val flushDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val saveDraft: suspend (draftId: Long?, content: String, sourcePackage: String, sourceAppLabel: String) -> Long?,
    private val deleteDraft: suspend (draftId: Long) -> Unit,
    private val onMemorySnapshotChanged: (text: String, markSensitive: Boolean) -> Unit,
    private val onStatusUpdated: (GlobalCaptureStatus) -> Unit,
    private val onNotificationSync: (settings: UserSettings, status: GlobalCaptureStatus, force: Boolean) -> Unit,
    private val onNotificationClearForSensitive: (settings: UserSettings) -> Unit,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val debounceDelayMs: Long = DEBOUNCE_DELAY_MS,
    private val maxWaitFlushMs: Long = MAX_WAIT_FLUSH_MS,
    private val destroyFlushTimeoutMs: Long = DESTROY_FLUSH_TIMEOUT_MS,
) {
    private val stateLock = Any()
    private val dbMutex = Mutex()

    private var status: GlobalCaptureStatus = GlobalCaptureStatus(isServiceConnected = true)
    private var lastPackageName: String? = null
    private var lastSessionKey: String? = null
    private var lastCapturedText: String = ""
    private var activeDraftIdForField: Long? = null
    private var sessionGeneration: Long = 1L
    private val sensitiveAbortedGenerations = mutableSetOf<Long>()

    private var firstUnsavedChangeAt: Long = 0L
    private var pendingSave: PendingSaveRequest? = null
    private var autoSaveJob: Job? = null
    private var cleanupJob: Job? = null
    private var inFlightSaveJob: Job? = null

    fun setServiceConnected(connected: Boolean) {
        val snapshot = synchronized(stateLock) {
            status = status.copy(isServiceConnected = connected)
            status
        }
        onStatusUpdated(snapshot)
    }

    fun currentStatus(): GlobalCaptureStatus = synchronized(stateLock) { status }

    fun onWindowChanged(pkg: String, ownPackageName: String) {
        if (pkg.isBlank() || pkg == ownPackageName) return
        val shouldSwitch = synchronized(stateLock) { pkg != lastPackageName }
        if (!shouldSwitch) return

        flushPendingAsync()
        synchronized(stateLock) {
            lastPackageName = pkg
            lastSessionKey = null
            activeDraftIdForField = null
            sessionGeneration++
        }
    }

    fun onTextEvent(
        sourcePkg: String,
        ownPackageName: String,
        appLabel: String,
        windowId: Int,
        viewId: String?,
        capturedText: String,
        isSensitiveMetadata: Boolean,
        settings: UserSettings,
    ) {
        if (sourcePkg.isBlank() || sourcePkg == ownPackageName) return
        if (settings.excludedPackages.contains(sourcePkg)) return

        val sessionKey = "$sourcePkg:$windowId:${viewId ?: "field"}"

        if (settings.ignorePasswordFields && isSensitiveMetadata) {
            handleSensitiveDetected(settings, sessionKey)
            return
        }

        if (capturedText.isEmpty()) return

        if (settings.ignorePasswordFields && SensitiveTextGuard.looksLikeSensitiveContent(capturedText)) {
            handleSensitiveDetected(settings, sessionKey)
            return
        }

        val shouldSkipDuplicate = synchronized(stateLock) {
            capturedText == lastCapturedText && sourcePkg == lastPackageName
        }
        if (shouldSkipDuplicate) return

        var previousToFlush: PendingSaveRequest? = null
        var previousDraftId: Long? = null
        val activeGen: Long
        val updatedStatus: GlobalCaptureStatus

        synchronized(stateLock) {
            if (sessionKey != lastSessionKey) {
                previousToFlush = pendingSave
                previousDraftId = activeDraftIdForField
                pendingSave = null
                firstUnsavedChangeAt = 0L
                autoSaveJob?.cancel()
                autoSaveJob = null

                lastSessionKey = sessionKey
                activeDraftIdForField = null
                lastPackageName = sourcePkg
                sessionGeneration++
            }
            activeGen = sessionGeneration
            lastCapturedText = capturedText
            status = status.copy(
                isServiceConnected = true,
                lastSourcePackage = sourcePkg,
                lastSourceAppLabel = appLabel,
                lastCapturedAt = clock(),
                lastCapturedLength = capturedText.length,
                sessionCapturedCount = status.sessionCapturedCount + 1,
            )
            updatedStatus = status
        }

        if (previousToFlush != null) {
            launchSave(previousToFlush!!, previousDraftId)
        }

        onMemorySnapshotChanged(capturedText, settings.markClipSensitive)
        onStatusUpdated(updatedStatus)

        if (settings.autoSaveEnabled) {
            scheduleVaultSave(
                PendingSaveRequest(
                    text = capturedText,
                    sourcePackage = sourcePkg,
                    sourceAppLabel = appLabel,
                    sessionKey = sessionKey,
                    generation = activeGen,
                )
            )
        }

        onNotificationSync(settings, updatedStatus, false)
    }

    private fun handleSensitiveDetected(settings: UserSettings, incomingSessionKey: String) {
        val draftIdToDelete: Long?
        val updatedStatus: GlobalCaptureStatus

        synchronized(stateLock) {
            autoSaveJob?.cancel()
            autoSaveJob = null
            pendingSave = null
            firstUnsavedChangeAt = 0L

            val abortedGen = sessionGeneration
            sensitiveAbortedGenerations.add(abortedGen)
            sessionGeneration++

            draftIdToDelete = if (lastSessionKey == incomingSessionKey || lastSessionKey != null) {
                activeDraftIdForField
            } else {
                null
            }
            activeDraftIdForField = null
            lastCapturedText = ""
            lastSessionKey = incomingSessionKey

            status = status.copy(
                lastSourcePackage = null,
                lastSourceAppLabel = null,
                lastCapturedAt = null,
                lastCapturedLength = 0,
                lastSkippedPasswordAt = clock(),
            )
            updatedStatus = status
        }

        onMemorySnapshotChanged("", settings.markClipSensitive)
        onStatusUpdated(updatedStatus)
        onNotificationClearForSensitive(settings)

        if (draftIdToDelete != null) {
            cleanupJob = scope.launch(flushDispatcher + NonCancellable) {
                dbMutex.withLock {
                    deleteDraft(draftIdToDelete)
                }
            }
        }
    }

    private fun scheduleVaultSave(request: PendingSaveRequest) {
        val flushNow: Boolean
        val waitMs: Long

        synchronized(stateLock) {
            pendingSave = request
            val now = clock()
            if (firstUnsavedChangeAt == 0L) {
                firstUnsavedChangeAt = now
            }
            val elapsed = now - firstUnsavedChangeAt
            autoSaveJob?.cancel()

            if (elapsed >= maxWaitFlushMs) {
                flushNow = true
                waitMs = 0L
                autoSaveJob = null
            } else {
                flushNow = false
                waitMs = minOf(debounceDelayMs, maxWaitFlushMs - elapsed)
            }
        }

        if (flushNow) {
            flushPendingAsync()
        } else {
            val scheduledJob = scope.launch {
                delay(waitMs)
                val toSave = synchronized(stateLock) {
                    val req = pendingSave ?: return@launch
                    pendingSave = null
                    firstUnsavedChangeAt = 0L
                    autoSaveJob = null
                    req
                }
                val draftIdSnapshot = synchronized(stateLock) {
                    if (toSave.generation == sessionGeneration) activeDraftIdForField else null
                }
                executeSaveLocked(toSave, draftIdSnapshot)
            }
            synchronized(stateLock) {
                autoSaveJob = scheduledJob
            }
        }
    }

    fun flushPendingAsync() {
        val requestAndId = drainPendingForFlush() ?: return
        launchSave(requestAndId.first, requestAndId.second)
    }

    /**
     * Synchronously drains any pending save and waits for in-flight writes/cleanups before
     * the service scope is cancelled in onDestroy(). Uses [flushDispatcher] so cancellation
     * of [scope] cannot drop the final save.
     */
    fun flushBeforeDestroy() {
        val requestAndId = drainPendingForFlush()
        runBlocking(flushDispatcher) {
            withTimeoutOrNull(destroyFlushTimeoutMs) {
                withContext(NonCancellable) {
                    if (requestAndId != null) {
                        executeSaveLocked(requestAndId.first, requestAndId.second)
                    } else {
                        // Ensure any in-flight save or sensitive delete finishes before teardown
                        dbMutex.withLock { }
                    }
                }
            }
        }
    }

    suspend fun awaitIdle() {
        autoSaveJob?.join()
        inFlightSaveJob?.join()
        cleanupJob?.join()
        dbMutex.withLock { }
    }

    private fun drainPendingForFlush(): Pair<PendingSaveRequest, Long?>? = synchronized(stateLock) {
        autoSaveJob?.cancel()
        autoSaveJob = null
        val req = pendingSave ?: return@synchronized null
        pendingSave = null
        firstUnsavedChangeAt = 0L
        if (req.generation in sensitiveAbortedGenerations) return@synchronized null
        val draftIdSnapshot = if (req.generation == sessionGeneration) activeDraftIdForField else null
        req to draftIdSnapshot
    }

    private fun launchSave(request: PendingSaveRequest, draftIdSnapshot: Long?) {
        val job = scope.launch(flushDispatcher) {
            executeSaveLocked(request, draftIdSnapshot)
        }
        synchronized(stateLock) {
            inFlightSaveJob = job
        }
    }

    private suspend fun executeSaveLocked(request: PendingSaveRequest, draftIdSnapshot: Long?) {
        dbMutex.withLock {
            val alreadyAborted = synchronized(stateLock) {
                request.generation in sensitiveAbortedGenerations
            }
            if (alreadyAborted) return

            val savedId = saveDraft(
                draftIdSnapshot,
                request.text,
                request.sourcePackage,
                request.sourceAppLabel,
            ) ?: return

            val abortedDuringSave = synchronized(stateLock) {
                val aborted = request.generation in sensitiveAbortedGenerations
                if (!aborted && request.generation == sessionGeneration) {
                    activeDraftIdForField = savedId
                }
                aborted
            }

            if (abortedDuringSave) {
                deleteDraft(savedId)
            }
        }
    }

    companion object {
        const val DEBOUNCE_DELAY_MS = 400L
        const val MAX_WAIT_FLUSH_MS = 1_000L
        const val DESTROY_FLUSH_TIMEOUT_MS = 2_000L
    }
}
