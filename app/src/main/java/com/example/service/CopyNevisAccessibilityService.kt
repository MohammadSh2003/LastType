package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.InputType
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import com.example.CopyNevisApp
import com.example.data.preferences.UserSettings
import com.example.security.SensitiveTextGuard
import com.example.ui.i18n.stringsFor
import com.example.ui.util.toLocalizedDigits
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class GlobalCaptureStatus(
    val isServiceConnected: Boolean = false,
    val lastSourcePackage: String? = null,
    val lastSourceAppLabel: String? = null,
    val lastCapturedAt: Long? = null,
    val lastCapturedLength: Int = 0,
    val sessionCapturedCount: Int = 0,
    val lastSkippedPasswordAt: Long? = null,
)

private data class FieldSnapshot(
    val text: String?,
    val isSensitive: Boolean,
    val viewId: String?,
)

/**
 * Always operates silently (no sounds, no popup overlays, no automatic clipboard toast spam).
 * Delegates capture, sensitive partial cleanup, and safe teardown flushing to [CaptureSessionController].
 */
class CopyNevisAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var currentSettings: UserSettings = UserSettings()

    @Volatile
    private var stoppedAlertSent: Boolean = false

    private var lastNotificationUpdateAt: Long = 0L
    private var lastCleanupAt: Long = 0L

    private val app by lazy { application as CopyNevisApp }

    private val controller: CaptureSessionController by lazy {
        CaptureSessionController(
            scope = serviceScope,
            flushDispatcher = Dispatchers.IO,
            saveDraft = { draftId, content, sourcePkg, appLabel ->
                app.container.draftRepository.saveExternalCapturedDraft(
                    currentDraftId = draftId,
                    content = content,
                    sourcePackage = sourcePkg,
                    sourceAppLabel = appLabel,
                )
            },
            deleteDraft = { draftId ->
                app.container.draftRepository.deleteDraft(draftId)
            },
            onMemorySnapshotChanged = { text, markSensitive ->
                lastCapturedTextSnapshot = text
                lastMarkSensitiveFlag = markSensitive
            },
            onStatusUpdated = { updated ->
                _status.value = updated
            },
            onNotificationSync = { settings, captureStatus, force ->
                syncStatusNotification(settings, captureStatus, force)
            },
            onNotificationClearForSensitive = { settings ->
                clearSensitiveFromNotification(settings)
            },
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        stoppedAlertSent = false
        StatusNotificationHelper.cancelServiceStoppedAlert(this)
        controller.setServiceConnected(true)
        serviceScope.launch {
            app.container.userPreferences.setWasServicePreviouslyEnabled(true)
            app.container.userPreferences.settingsFlow.collectLatest { settings ->
                currentSettings = settings
                lastMarkSensitiveFlag = settings.markClipSensitive
                maybeRunRetentionCleanup(settings)
                syncStatusNotification(settings, controller.currentStatus(), force = true)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val settings = currentSettings
        if (!settings.globalServiceEnabled || !settings.liveCopyEnabled) return

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val pkg = event.packageName?.toString().orEmpty()
                controller.onWindowChanged(pkg = pkg, ownPackageName = packageName)
            }

            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> handleTextChanged(event, settings)
        }
    }

    private fun handleTextChanged(event: AccessibilityEvent, settings: UserSettings) {
        val sourcePkg = event.packageName?.toString().orEmpty()
        if (sourcePkg.isBlank() || sourcePkg == packageName) return
        if (settings.excludedPackages.contains(sourcePkg)) return

        val snapshot = inspectEventNode(event)
        val capturedText = snapshot.text?.takeIf { it.isNotEmpty() }
            ?: event.text.joinToString(separator = "").trimEnd('\u0000')
        val appLabel = resolveAppLabel(sourcePkg)

        controller.onTextEvent(
            sourcePkg = sourcePkg,
            ownPackageName = packageName,
            appLabel = appLabel,
            windowId = event.windowId,
            viewId = snapshot.viewId,
            capturedText = capturedText,
            isSensitiveMetadata = snapshot.isSensitive,
            settings = settings,
        )

        maybeRunRetentionCleanup(settings)
    }

    private fun inspectEventNode(event: AccessibilityEvent): FieldSnapshot {
        val node = try {
            event.source
        } catch (_: Throwable) {
            null
        }
        if (node == null) {
            return FieldSnapshot(
                text = null,
                isSensitive = event.isPassword,
                viewId = null,
            )
        }
        return try {
            val viewId = node.viewIdResourceName
            val hint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                node.hintText?.toString()
            } else {
                null
            }
            val contentDesc = node.contentDescription?.toString()

            val isSensitive = event.isPassword ||
                node.isPassword ||
                isPasswordInputType(node.inputType) ||
                SensitiveTextGuard.hasSensitiveMetadata(viewId, hint, contentDesc)

            val editableText = if (!isSensitive && node.isEditable) {
                node.text?.toString()?.takeIf { it.isNotEmpty() }
            } else {
                null
            }

            FieldSnapshot(
                text = editableText,
                isSensitive = isSensitive,
                viewId = viewId,
            )
        } catch (_: Throwable) {
            FieldSnapshot(text = null, isSensitive = event.isPassword, viewId = null)
        } finally {
            recycleSafely(node)
        }
    }

    private fun isPasswordInputType(inputType: Int): Boolean {
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val isTextPassword = inputClass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            )
        val isNumberPassword = inputClass == InputType.TYPE_CLASS_NUMBER &&
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        return isTextPassword || isNumberPassword
    }

    private fun maybeRunRetentionCleanup(settings: UserSettings) {
        val durationMillis = settings.retentionPeriod.durationMillis
        if (durationMillis <= 0L) return
        val now = System.currentTimeMillis()
        if (now - lastCleanupAt < CLEANUP_INTERVAL_MS) return
        lastCleanupAt = now
        serviceScope.launch {
            app.container.draftRepository.deleteExpiredDrafts(durationMillis)
        }
    }

    private fun clearSensitiveFromNotification(settings: UserSettings) {
        lastNotificationUpdateAt = 0L
        if (!settings.statusNotificationEnabled || !settings.globalServiceEnabled || !settings.liveCopyEnabled) {
            StatusNotificationHelper.cancel(this)
            return
        }
        val strings = stringsFor(settings.appLanguage)
        StatusNotificationHelper.showOrUpdate(
            context = this,
            title = strings.notifTitle,
            subtitle = strings.notifIdleSubtitle,
            copyActionLabel = strings.notifCopyLast,
            canCopyLast = false,
        )
    }

    private fun syncStatusNotification(
        settings: UserSettings,
        captureStatus: GlobalCaptureStatus,
        force: Boolean,
    ) {
        if (!settings.statusNotificationEnabled || !settings.globalServiceEnabled || !settings.liveCopyEnabled) {
            StatusNotificationHelper.cancel(this)
            return
        }
        val now = System.currentTimeMillis()
        if (!force && now - lastNotificationUpdateAt < 1_500L) {
            return
        }
        lastNotificationUpdateAt = now

        val strings = stringsFor(settings.appLanguage)
        val subtitle = if (captureStatus.lastSourceAppLabel != null && captureStatus.lastCapturedLength > 0) {
            "${strings.notifLastPrefix} ${captureStatus.lastSourceAppLabel} (${captureStatus.lastCapturedLength.toLocalizedDigits(settings.appLanguage)})"
        } else {
            strings.notifIdleSubtitle
        }
        StatusNotificationHelper.showOrUpdate(
            context = this,
            title = strings.notifTitle,
            subtitle = subtitle,
            copyActionLabel = strings.notifCopyLast,
            canCopyLast = lastCapturedTextSnapshot.isNotBlank(),
        )
    }

    private fun maybeNotifyServiceStopped() {
        if (stoppedAlertSent) return
        val settings = currentSettings
        if (settings.wasServicePreviouslyEnabled && settings.globalServiceEnabled && settings.liveCopyEnabled) {
            stoppedAlertSent = true
            val strings = stringsFor(settings.appLanguage)
            StatusNotificationHelper.showServiceStoppedAlert(
                context = this,
                title = strings.serviceStoppedNotifTitle,
                subtitle = strings.serviceStoppedNotifBody,
            )
        }
    }

    private fun recycleSafely(node: AccessibilityNodeInfo?) {
        if (node == null) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                @Suppress("DEPRECATION")
                node.recycle()
            } catch (_: Throwable) {
                // Ignore recycle errors from invalidated nodes
            }
        }
    }

    private fun resolveAppLabel(pkg: String): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(pkg, 0)
            }
            packageManager.getApplicationLabel(info).toString().ifBlank { pkg }
        } catch (_: Throwable) {
            pkg.substringAfterLast('.').ifBlank { pkg }
        }
    }

    override fun onInterrupt() {
        controller.flushPendingAsync()
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        controller.flushBeforeDestroy()
        StatusNotificationHelper.cancel(this)
        controller.setServiceConnected(false)
        maybeNotifyServiceStopped()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        // Synchronously complete any pending/in-flight write BEFORE cancelling serviceScope
        controller.flushBeforeDestroy()
        StatusNotificationHelper.cancel(this)
        controller.setServiceConnected(false)
        maybeNotifyServiceStopped()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CLEANUP_INTERVAL_MS = 3_600_000L

        @Volatile
        var lastCapturedTextSnapshot: String = ""
            private set

        @Volatile
        var lastMarkSensitiveFlag: Boolean = false
            private set

        private val _status = MutableStateFlow(GlobalCaptureStatus())
        val status: StateFlow<GlobalCaptureStatus> = _status.asStateFlow()

        fun isServiceEnabled(context: Context): Boolean {
            val expectedComponent = ComponentName(context, CopyNevisAccessibilityService::class.java)
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            val enabledList = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            if (enabledList?.any {
                    it.resolveInfo?.serviceInfo?.let { info ->
                        info.packageName == expectedComponent.packageName &&
                            info.name == expectedComponent.className
                    } == true
                } == true
            ) {
                return true
            }
            return runCatching {
                val enabledServices = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                ) ?: return@runCatching false
                val flattened = expectedComponent.flattenToString()
                val shortFlattened = expectedComponent.flattenToShortString()
                enabledServices.split(':').any {
                    it.equals(flattened, ignoreCase = true) ||
                        it.equals(shortFlattened, ignoreCase = true)
                }
            }.getOrDefault(false)
        }
    }
}
