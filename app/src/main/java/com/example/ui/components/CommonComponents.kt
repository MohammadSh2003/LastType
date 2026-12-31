package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.service.GlobalCaptureStatus
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LivePulseEmerald
import com.example.ui.theme.PausedAmber
import com.example.ui.util.formatRelativeTime
import com.example.ui.util.toLocalizedDigits

@Composable
fun EncryptionErrorBanner(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("encryption_error_banner"),
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = s.encryptionErrorTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = s.encryptionErrorBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f),
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_encryption_error_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = s.dismissErrorDesc,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun GlobalServiceBannerCard(
    isAccessibilityEnabled: Boolean,
    wasPreviouslyEnabled: Boolean,
    isGlobalToggleOn: Boolean,
    captureStatus: GlobalCaptureStatus,
    onRequestEnableService: () -> Unit,
    onToggleGlobalEnabled: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val activeAndRunning = isAccessibilityEnabled && isGlobalToggleOn
    val isKilledState = !isAccessibilityEnabled && wasPreviouslyEnabled

    val accentColor by animateColorAsState(
        targetValue = when {
            activeAndRunning -> LivePulseEmerald
            isKilledState -> MaterialTheme.colorScheme.error
            isAccessibilityEnabled -> PausedAmber
            else -> MaterialTheme.colorScheme.tertiary
        },
        label = "global_accent",
    )

    val containerColor by animateColorAsState(
        targetValue = when {
            activeAndRunning -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)
            isKilledState -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.68f)
            isAccessibilityEnabled -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
            else -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
        },
        label = "global_container",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_service_banner_card"),
        color = containerColor,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(accentColor.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when {
                            activeAndRunning -> Icons.Rounded.CheckCircle
                            isAccessibilityEnabled -> Icons.Rounded.PauseCircle
                            else -> Icons.Rounded.WarningAmber
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            activeAndRunning -> s.globalActiveTitle
                            isKilledState -> s.globalKilledTitle
                            isAccessibilityEnabled -> s.globalPausedTitle
                            else -> s.globalInactiveTitle
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isKilledState) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Text(
                        text = when {
                            activeAndRunning && captureStatus.lastSourceAppLabel != null && captureStatus.lastCapturedAt != null -> {
                                "${s.lastCapturePrefix} ${captureStatus.lastSourceAppLabel} • ${formatRelativeTime(captureStatus.lastCapturedAt, s.language)} (${captureStatus.lastCapturedLength.toLocalizedDigits(s.language)})"
                            }

                            activeAndRunning -> s.globalActiveDefaultDesc
                            isKilledState -> s.globalKilledDesc
                            isAccessibilityEnabled -> s.globalPausedDesc
                            else -> s.globalInactiveDesc
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isKilledState) {
                            MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                if (isAccessibilityEnabled) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = isGlobalToggleOn,
                        onCheckedChange = onToggleGlobalEnabled,
                        modifier = Modifier.testTag("global_service_switch"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!isAccessibilityEnabled) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onRequestEnableService,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("enable_accessibility_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessibilityNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = s.globalEnableCta,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    if (isKilledState) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenAppSettings)
                                .testTag("open_app_settings_button"),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = s.openAppSettingsCta,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenAccessibilitySettings)
                            .testTag("manage_accessibility_button"),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = s.globalManageCta,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (captureStatus.sessionCapturedCount > 0) {
                        Text(
                            text = "${captureStatus.sessionCapturedCount.toLocalizedDigits(s.language)} ${s.syncCountSuffix}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AccessibilityDisclosureDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    titleOverride: String? = null,
    bodyOverride: String? = null,
    confirmLabelOverride: String? = null,
    dismissLabelOverride: String? = null,
) {
    val s = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.AccessibilityNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = titleOverride ?: s.disclosureTitle,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = bodyOverride ?: s.disclosureBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("disclosure_confirm_button"),
            ) {
                Text(confirmLabelOverride ?: s.disclosureConfirm)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("disclosure_cancel_button"),
            ) {
                Text(dismissLabelOverride ?: s.cancel)
            }
        },
    )
}

@Composable
fun LiveStatusPill(
    isLiveEnabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_scale",
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_alpha",
    )

    val dotColor by animateColorAsState(
        targetValue = if (isLiveEnabled) LivePulseEmerald else PausedAmber,
        label = "dot_color",
    )

    val containerColor by animateColorAsState(
        targetValue = if (isLiveEnabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
        },
        label = "pill_container",
    )

    val contentColor by animateColorAsState(
        targetValue = if (isLiveEnabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onTertiaryContainer
        },
        label = "pill_content",
    )

    val labelText = if (isLiveEnabled) s.statusSilentOn else s.statusSilentOff

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onToggle)
            .testTag("live_sync_toggle_pill")
            .semantics { contentDescription = labelText },
        color = containerColor,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(
            width = 1.dp,
            color = dotColor.copy(alpha = 0.35f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isLiveEnabled) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .scale(pulseScale)
                            .alpha(pulseAlpha)
                            .background(dotColor, CircleShape),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(dotColor, CircleShape),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}
