package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.TextDirectionMode
import com.example.data.preferences.UserSettings
import com.example.service.GlobalCaptureStatus
import com.example.ui.EditorUiState
import com.example.ui.components.GlobalServiceBannerCard
import com.example.ui.components.LiveStatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LivePulseEmerald
import com.example.ui.theme.VazirmatnFamily
import com.example.ui.util.containsRtlFirstChar
import com.example.ui.util.formatClockTime
import com.example.ui.util.toLocalizedDigits

@Composable
fun EditorScreen(
    uiState: EditorUiState,
    settings: UserSettings,
    isAccessibilityEnabled: Boolean,
    captureStatus: GlobalCaptureStatus,
    onRequestEnableService: () -> Unit,
    onToggleGlobalEnabled: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onTextChanged: (TextFieldValue) -> Unit,
    onToggleLiveCopy: () -> Unit,
    onDismissRecoveredBanner: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onSaveSnapshot: () -> Unit,
    onNewDraft: () -> Unit,
    onCycleDirection: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val flashAlpha = remember { Animatable(0f) }

    LaunchedEffect(uiState.saveFlashCounter) {
        if (uiState.saveFlashCounter > 0) {
            flashAlpha.snapTo(1f)
            flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 700))
        }
    }

    val effectiveIsRtl = when (settings.textDirectionMode) {
        TextDirectionMode.RTL -> true
        TextDirectionMode.LTR -> false
        TextDirectionMode.AUTO -> {
            if (uiState.value.text.isBlank()) {
                s.language == AppLanguage.FA
            } else {
                containsRtlFirstChar(uiState.value.text)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Top Brand & Silent Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = if (s.language == AppLanguage.FA) "LastType" else {
                                if (settings.liveCopyEnabled) s.appTaglineLive else s.appTaglinePaused
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = if (s.language == AppLanguage.FA) 13.sp else 11.sp,
                                lineHeight = 16.sp,
                                letterSpacing = if (s.language == AppLanguage.FA) 0.4.sp else 0.sp,
                            ),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                LiveStatusPill(
                    isLiveEnabled = settings.liveCopyEnabled,
                    onToggle = onToggleLiveCopy,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Global Service Status Banner (no settings mode boxes on home screen!)
            GlobalServiceBannerCard(
                isAccessibilityEnabled = isAccessibilityEnabled,
                wasPreviouslyEnabled = settings.wasServicePreviouslyEnabled,
                isGlobalToggleOn = settings.globalServiceEnabled && settings.liveCopyEnabled,
                captureStatus = captureStatus,
                onRequestEnableService = onRequestEnableService,
                onToggleGlobalEnabled = onToggleGlobalEnabled,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onOpenAppSettings = onOpenAppSettings,
            )

            // Recovery Banner
            AnimatedVisibility(
                visible = uiState.recoveredBannerVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = s.recoveredBanner,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissRecoveredBanner,
                            modifier = Modifier.testTag("dismiss_recovered_banner"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = s.dismissRecoveredDesc,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Clean Paper Sheet Editor Canvas
            val borderColor by animateColorAsState(
                targetValue = if (settings.liveCopyEnabled && flashAlpha.value > 0.05f) {
                    LivePulseEmerald.copy(alpha = 0.3f + 0.6f * flashAlpha.value)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                label = "sheet_border",
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 1.dp,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, borderColor),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        if (settings.liveCopyEnabled) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .alpha(0.28f + 0.72f * flashAlpha.value)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.primary,
                                                LivePulseEmerald,
                                                MaterialTheme.colorScheme.primary,
                                            )
                                        )
                                    ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MetricPill(label = "${uiState.charCount.toLocalizedDigits(s.language)} ${s.metricChars}")
                            MetricPill(label = "${uiState.wordCount.toLocalizedDigits(s.language)} ${s.metricWords}")
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val savedAt = uiState.lastSavedAt
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (savedAt != null && settings.liveCopyEnabled) {
                                    LivePulseEmerald
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                },
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = when {
                                    !settings.liveCopyEnabled -> s.syncOffLabel
                                    savedAt != null -> "${s.savedSilentLabel} ${formatClockTime(savedAt, s.language)}"
                                    else -> s.readyToTypeLabel
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    )

                    val fieldLayoutDirection = if (effectiveIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    CompositionLocalProvider(LocalLayoutDirection provides fieldLayoutDirection) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                        ) {
                            if (uiState.value.text.isEmpty()) {
                                Text(
                                    text = s.editorPlaceholder,
                                    style = TextStyle(
                                        fontFamily = VazirmatnFamily,
                                        fontSize = settings.editorFontSizeSp.sp,
                                        lineHeight = (settings.editorFontSizeSp * 1.65f).sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        textDirection = if (effectiveIsRtl) TextDirection.Rtl else TextDirection.Ltr,
                                    ),
                                )
                            }

                            BasicTextField(
                                value = uiState.value,
                                onValueChange = onTextChanged,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("live_editor_input"),
                                textStyle = TextStyle(
                                    fontFamily = VazirmatnFamily,
                                    fontSize = settings.editorFontSizeSp.sp,
                                    lineHeight = (settings.editorFontSizeSp * 1.65f).sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textDirection = if (effectiveIsRtl) TextDirection.Rtl else TextDirection.Ltr,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            )
                        }
                    }

                    if (uiState.value.text.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${uiState.lineCount.toLocalizedDigits(s.language)} ${s.metricLines} • ${s.savedLocalSuffix}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            )
                            Text(
                                text = when (settings.textDirectionMode) {
                                    TextDirectionMode.RTL -> s.dirRtl
                                    TextDirectionMode.LTR -> s.dirLtr
                                    TextDirectionMode.AUTO -> s.dirAuto
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Action Toolbar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    ToolbarActionButton(
                        icon = Icons.Rounded.ContentCopy,
                        label = s.actionCopy,
                        emphasized = true,
                        testTag = "editor_copy_button",
                        onClick = onCopy,
                    )
                    ToolbarActionButton(
                        icon = Icons.Rounded.ContentPaste,
                        label = s.actionPaste,
                        testTag = "editor_paste_button",
                        onClick = onPaste,
                    )
                    ToolbarActionButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        label = s.actionUndo,
                        enabled = uiState.canUndo,
                        testTag = "editor_undo_button",
                        onClick = onUndo,
                    )
                    ToolbarActionButton(
                        icon = Icons.AutoMirrored.Rounded.Redo,
                        label = s.actionRedo,
                        enabled = uiState.canRedo,
                        testTag = "editor_redo_button",
                        onClick = onRedo,
                    )
                    ToolbarActionButton(
                        icon = Icons.Rounded.BookmarkAdd,
                        label = s.actionSave,
                        enabled = uiState.value.text.isNotBlank(),
                        testTag = "editor_save_button",
                        onClick = onSaveSnapshot,
                    )
                    ToolbarActionButton(
                        icon = Icons.Rounded.NoteAdd,
                        label = s.actionNew,
                        testTag = "editor_new_draft_button",
                        onClick = onNewDraft,
                    )
                    ToolbarActionButton(
                        icon = when (settings.textDirectionMode) {
                            TextDirectionMode.RTL -> Icons.AutoMirrored.Rounded.FormatAlignRight
                            TextDirectionMode.LTR -> Icons.AutoMirrored.Rounded.FormatAlignLeft
                            TextDirectionMode.AUTO -> Icons.Rounded.SwapHoriz
                        },
                        label = s.actionDirection,
                        testTag = "editor_direction_button",
                        onClick = onCycleDirection,
                    )
                    ToolbarActionButton(
                        icon = Icons.Rounded.Share,
                        label = s.actionShare,
                        enabled = uiState.value.text.isNotBlank(),
                        testTag = "editor_share_button",
                        onClick = onShare,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun MetricPill(label: String) {
    Box(
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = CircleShape,
            )
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun ToolbarActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true,
    emphasized: Boolean = false,
) {
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        emphasized -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val bgColor = if (emphasized && enabled) MaterialTheme.colorScheme.primary else Color.Transparent

    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
            .semantics { contentDescription = label },
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(19.dp),
            )
            if (emphasized) {
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                )
            }
        }
    }
}
