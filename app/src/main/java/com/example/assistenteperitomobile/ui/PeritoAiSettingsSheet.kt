package com.example.assistenteperitomobile.ui

import android.Manifest
import android.content.ClipData
import android.content.pm.PackageManager
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.assistenteperitomobile.data.DownloadableAiModel
import com.example.assistenteperitomobile.domain.CategoryReferenceFormat
import com.example.assistenteperitomobile.domain.PeritoEventCategory
import com.example.assistenteperitomobile.domain.StudioProfile
import com.example.assistenteperitomobile.theme.AppSpacing
import com.example.assistenteperitomobile.theme.LocalPeritoSemanticColors
import com.example.assistenteperitomobile.theme.tabular
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.util.Locale

private val EMAIL_PEC_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
private val PHONE_CHARS_REGEX = Regex("^[+0-9\\s().-]+$")

@Composable
fun AiEngineSettingsSheetContent(
    uiState: PeritoUiState,
    viewModel: PeritoViewModel,
    onRequestCalendarPerm: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val semanticColors = LocalPeritoSemanticColors.current
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember(context) { PeritoMotionTokens.areAnimationsEnabled(context) }

    var briefingEnabled by rememberSaveable(uiState.aiConfig.morningBriefingEnabled) {
        mutableStateOf(uiState.aiConfig.morningBriefingEnabled)
    }
    var briefingTime by rememberSaveable(uiState.aiConfig.morningBriefingTime) {
        mutableStateOf(uiState.aiConfig.morningBriefingTime.ifBlank { "08:30" })
    }
    var showManifestUrlEditor by rememberSaveable { mutableStateOf(false) }
    var editedManifestUrl by rememberSaveable(uiState.aiConfig.otaManifestUrl) {
        mutableStateOf(uiState.aiConfig.otaManifestUrl)
    }
    var showCalendarAccountDialog by rememberSaveable { mutableStateOf(false) }

    if (showCalendarAccountDialog) {
        SelectCalendarAccountDialog(
            availableCalendars = uiState.availableCalendars,
            selectedCalendarId = uiState.aiConfig.selectedCalendarId,
            onSelectCalendar = { viewModel.selectSystemCalendar(it) },
            onDismiss = { showCalendarAccountDialog = false }
        )
    }

    var expandedSections by rememberSaveable { mutableStateOf(setOf<String>()) }
    val toggleSection: (String) -> Unit = { key ->
        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
        expandedSections = if (expandedSections.contains(key)) expandedSections - key else expandedSections + key
    }

    var currentSubScreen by rememberSaveable { mutableStateOf("main") }
    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = currentSubScreen != "main") { progress: Flow<BackEventCompat> ->
        try {
            progress.collect { backEvent ->
                predictiveBackProgress = backEvent.progress
            }
            predictiveBackProgress = 0f
            currentSubScreen = "main"
        } catch (e: CancellationException) {
            predictiveBackProgress = 0f
            throw e
        }
    }

    AnimatedContent(
        targetState = currentSubScreen,
        transitionSpec = {
            if (!animationsEnabled) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val slideSpec = tween<IntOffset>(
                    durationMillis = PeritoMotionTokens.DIRECTIONAL_SLIDE_MS,
                    easing = PeritoMotionTokens.DirectionalSlideEasing
                )
                val fadeInSpec = tween<Float>(
                    durationMillis = PeritoMotionTokens.DIRECTIONAL_SLIDE_MS,
                    easing = PeritoMotionTokens.DirectionalSlideEasing
                )
                val fadeOutSpec = tween<Float>(
                    durationMillis = 220,
                    easing = PeritoMotionTokens.DirectionalSlideEasing
                )
                if (targetState == "category_formats") {
                    slideInHorizontally(animationSpec = slideSpec) { width -> width } + fadeIn(fadeInSpec) togetherWith
                        slideOutHorizontally(animationSpec = slideSpec) { width -> -width } + fadeOut(fadeOutSpec)
                } else {
                    slideInHorizontally(animationSpec = slideSpec) { width -> -width } + fadeIn(fadeInSpec) togetherWith
                        slideOutHorizontally(animationSpec = slideSpec) { width -> width } + fadeOut(fadeOutSpec)
                }
            }
        },
        label = "settings_subscreen_transition"
    ) { screen ->
        if (screen == "category_formats") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .graphicsLayer {
                        if (animationsEnabled) {
                            translationX = predictiveBackProgress * 120f
                            alpha = (1f - predictiveBackProgress * 0.28f).coerceIn(0.4f, 1f)
                        }
                    }
            ) {
                CategoryReferenceSettingsContent(
                    config = uiState.aiConfig,
                    onUpdateFormat = { catId, format ->
                        viewModel.updateCategoryReferenceFormat(catId, format)
                    },
                    onResetDefaults = {
                        viewModel.resetCategoryReferenceFormats()
                    },
                    onAddCategory = { name, emoji, defaultTitle, keywords ->
                        viewModel.addCustomCategory(name, emoji, defaultTitle, keywords)
                    },
                    onUpdateCategory = { id, name, emoji, defaultTitle, keywords ->
                        viewModel.updateCustomCategory(id, name, emoji, defaultTitle, keywords)
                    },
                    onDeleteCategory = { id ->
                        viewModel.deleteCustomCategory(id)
                    },
                    onBack = { currentSubScreen = "main" }
                )
            }
        } else {
            val closeInteraction = remember { MutableInteractionSource() }
            val customizeFormatsInteraction = remember { MutableInteractionSource() }
            val disconnectCalendarInteraction = remember { MutableInteractionSource() }
            val connectCalendarInteraction = remember { MutableInteractionSource() }
            val calendarRowInteraction = remember { MutableInteractionSource() }
            val changeCalendarInteraction = remember { MutableInteractionSource() }

            val debouncedClose = rememberDebouncedAction {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClose()
            }
            val debouncedConnectCalendar = rememberDebouncedAction {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onRequestCalendarPerm()
            }
            val debouncedDisconnectCalendar = rememberDebouncedAction {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                viewModel.disconnectCalendar()
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Default),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                        modifier = Modifier.weight(1f)
                    ) {
                        PeritoAiBrandEmblem(size = 36.dp, showOnlineBadge = false)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Impostazioni & Modelli IA",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "PeritoAI • Download in Background & Privacy",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = debouncedClose,
                        interactionSource = closeInteraction,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(48.dp)
                            .emilPressScale(closeInteraction)
                            .semantics { contentDescription = "Chiudi impostazioni" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = AppSpacing.Default,
                        end = AppSpacing.Default,
                        top = AppSpacing.Tight,
                        bottom = AppSpacing.Macro
                    ),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.Default)
                ) {
                    // TENDINA 1: PERSONALIZZAZIONE FORMATO RIFERIMENTO CATEGORIE
                    item(key = "tendina_category_formats") {
                        SettingsTendinaCard(
                            title = "🏷️ Formato Riferimento Categorie",
                            subtitle = "Personalizza cosa mostrare nel titolo per ogni categoria nell’agenda",
                            badgeText = "${uiState.aiConfig.categoryFormats.size} Categorie",
                            badgeColor = semanticColors.brandSoft,
                            badgeTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            isExpanded = expandedSections.contains("category_formats"),
                            onToggle = { toggleSection("category_formats") }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                            ) {
                                Text(
                                    text = "Configura l’ordine e la visibilità delle informazioni visualizzate nel riferimento degli appuntamenti (Orario, Tipo, Soggetto, Luogo, Note).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(AppSpacing.Default),
                                        verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                                    ) {
                                        PeritoEventCategory.values().take(4).forEach { cat ->
                                            val format = uiState.aiConfig.categoryFormats[cat.id] ?: CategoryReferenceFormat()
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${cat.emoji} ${cat.displayName}",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                val summaryParts = listOfNotNull(
                                                    if (format.showTime) "Orario" else null,
                                                    if (format.showSubject) "Soggetto" else null,
                                                    if (format.showPlace) "Luogo" else null
                                                )
                                                Text(
                                                    text = if (summaryParts.isEmpty()) "Solo tipo" else summaryParts.joinToString(" • "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                        currentSubScreen = "category_formats"
                                    },
                                    interactionSource = customizeFormatsInteraction,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .emilPressScale(customizeFormatsInteraction)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(AppSpacing.Tight))
                                    Text(
                                        text = "Personalizza Regole e Anteprima Completa",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // TENDINA 2: PROFILO STUDIO TECNICO
                    item(key = "tendina_studio_profile") {
                        StudioProfileSection(
                            studioProfile = uiState.aiConfig.studioProfile,
                            isExpanded = expandedSections.contains("studio_profile"),
                            onToggle = { toggleSection("studio_profile") },
                            onSaveProfile = { profile -> viewModel.updateStudioProfile(profile) }
                        )
                    }

                    // TENDINA 3: BRIEFING MATTUTINO QUOTIDIANO (Composable in PeritoAppScreens.kt per Milestone3 test contract)
                    item(key = "tendina_morning_briefing") {
                        MorningBriefingTendinaCard(
                            briefingEnabled = briefingEnabled,
                            briefingTime = briefingTime,
                            isExpanded = expandedSections.contains("morning_briefing"),
                            onToggle = { toggleSection("morning_briefing") },
                            onBriefingEnabledChange = { enabled ->
                                briefingEnabled = enabled
                                viewModel.updateAiConfig(
                                    uiState.aiConfig.copy(
                                        morningBriefingEnabled = enabled,
                                        morningBriefingTime = briefingTime
                                    )
                                )
                            },
                            onBriefingTimeChange = { formatted ->
                                briefingTime = formatted
                                viewModel.updateAiConfig(
                                    uiState.aiConfig.copy(
                                        morningBriefingEnabled = briefingEnabled,
                                        morningBriefingTime = formatted
                                    )
                                )
                            },
                            onTriggerTestBriefing = { viewModel.triggerTestMorningBriefing() }
                        )
                    }

                    // TENDINA 4: CALENDARIO GOOGLE & OUTLOOK
                    item(key = "tendina_calendar_sync") {
                        val isCalendarSyncActive = uiState.hasCalendarPermission && uiState.aiConfig.syncSystemCalendar
                        SettingsTendinaCard(
                            title = "📅 Calendario Google & Outlook",
                            subtitle = "Sincronizzazione bidirezionale col telefono e 3 promemoria automatici",
                            badgeText = if (isCalendarSyncActive) "✅ Attivo" else "Non collegato",
                            badgeColor = if (isCalendarSyncActive) semanticColors.successSoft else MaterialTheme.colorScheme.surfaceContainerHigh,
                            badgeTextColor = if (isCalendarSyncActive) semanticColors.onSuccessSoft else MaterialTheme.colorScheme.onSurfaceVariant,
                            isExpanded = expandedSections.contains("calendar_sync"),
                            onToggle = { toggleSection("calendar_sync") }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(AppSpacing.Default),
                                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Calendario Android / Google",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = when {
                                                    isCalendarSyncActive ->
                                                        "Sincronizzato con Google/Android Calendar (3 promemoria automatici)"
                                                    !uiState.hasNativeCalendarPermission ->
                                                        "Permessi non concessi • Tocca per sincronizzare col telefono"
                                                    else ->
                                                        "Scollegato • Modalità Agenda Locale attiva"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isCalendarSyncActive) {
                                            OutlinedButton(
                                                onClick = debouncedDisconnectCalendar,
                                                interactionSource = disconnectCalendarInteraction,
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                    .emilPressScale(disconnectCalendarInteraction)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.LinkOff,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                                Spacer(Modifier.width(AppSpacing.Micro))
                                                Text(
                                                    text = "Scollega",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        } else {
                                            Button(
                                                onClick = debouncedConnectCalendar,
                                                interactionSource = connectCalendarInteraction,
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                    .emilPressScale(connectCalendarInteraction)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Link,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onPrimary
                                                )
                                                Spacer(Modifier.width(AppSpacing.Micro))
                                                Text(
                                                    text = "Collega",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (isCalendarSyncActive) {
                                    Surface(
                                        onClick = { showCalendarAccountDialog = true },
                                        interactionSource = calendarRowInteraction,
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .emilPressScale(calendarRowInteraction)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(AppSpacing.Default),
                                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "🎯 Account Calendario Sincronizzato",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                val calendarLabel = remember(uiState.aiConfig.selectedCalendarName, uiState.aiConfig.selectedCalendarAccount) {
                                                    val name = uiState.aiConfig.selectedCalendarName
                                                    val acc = uiState.aiConfig.selectedCalendarAccount
                                                    when {
                                                        name == null -> "Tutti gli account (sincronizzazione globale)"
                                                        acc.isNullOrBlank() || acc.equals(name, ignoreCase = true) -> name
                                                        else -> "$name ($acc)"
                                                    }
                                                }
                                                Text(
                                                    text = calendarLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { showCalendarAccountDialog = true },
                                                interactionSource = changeCalendarInteraction,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                                contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                    .emilPressScale(changeCalendarInteraction)
                                            ) {
                                                Text(
                                                    text = "Cambia",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TENDINA 5: MIRROR PC & ARCHIVIO LOCALE
                    item(key = "tendina_pc_sync") {
                        SettingsTendinaCard(
                            title = "💻 Mirror PC & Archivio Locale",
                            subtitle = "Archivio Documents/Perizie_Archivio (6 Cartelle) per sincronizzazione PC",
                            badgeText = "📂 Mirror Attivo",
                            badgeColor = semanticColors.successSoft,
                            badgeTextColor = semanticColors.onSuccessSoft,
                            isExpanded = expandedSections.contains("pc_sync"),
                            onToggle = { toggleSection("pc_sync") }
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(AppSpacing.Default),
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                                ) {
                                    Text(
                                        text = "Cartella Archivio Locale:",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "/storage/emulated/0/Documents/Perizie_Archivio/",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(AppSpacing.Tight)
                                        )
                                    }
                                    Text(
                                        text = "Tutti i fascicoli, verbali e allegati fotografici sono salvati qui in formato standard aperto, pronti per essere sincronizzati in tempo reale con il computer dello studio tramite Syncthing (P2P zero-cloud), Microsoft OneDrive o Dropbox/Dropsync.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // TENDINA 6: MOTORE IA ON-DEVICE & MODELLI
                    item(key = "tendina_ai_models") {
                        SettingsTendinaCard(
                            title = "🧠 Motore IA & Modelli On-Device",
                            subtitle = "Download modelli GGUF e Whisper per elaborazione locale 100% confidenziale",
                            badgeText = if (uiState.isReasoningReady) "Reasoning Attivo" else "Pronto all’Uso",
                            badgeColor = if (uiState.isReasoningReady) semanticColors.successSoft else semanticColors.warningSoft,
                            badgeTextColor = if (uiState.isReasoningReady) semanticColors.onSuccessSoft else semanticColors.onWarningSoft,
                            isExpanded = expandedSections.contains("ai_models"),
                            onToggle = { toggleSection("ai_models") }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                            ) {
                                Text(
                                    text = "Il download avviene anche in background con notifica di avanzamento nella barra di stato Android. Puoi chiudere questa finestra e continuare a usare l’app mentre scarica:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                ModelDownloadCatalogList(
                                    uiState = uiState,
                                    viewModel = viewModel
                                )
                            }
                        }
                    }

                    // TENDINA 7: AGGIORNAMENTI IN-APP (OTA) (Composable in PeritoAppScreens.kt per Milestone3 test contract)
                    item(key = "tendina_ota_updates") {
                        UpdatesTendinaCard(
                            uiState = uiState,
                            isExpanded = expandedSections.contains("ota_updates"),
                            showManifestUrlEditor = showManifestUrlEditor,
                            editedManifestUrl = editedManifestUrl,
                            onToggle = { toggleSection("ota_updates") },
                            onToggleManifestEditor = { showManifestUrlEditor = !showManifestUrlEditor },
                            onEditedManifestUrlChange = { editedManifestUrl = it },
                            onToggleAutoCheckUpdates = { viewModel.toggleAutoCheckUpdates(it) },
                            onCheckForUpdates = { viewModel.checkForUpdates(silent = false) },
                            onStartUpdateDownloadAndInstall = { ctx -> viewModel.startUpdateDownloadAndInstall(ctx) },
                            onUpdateOtaManifestUrl = { url -> viewModel.updateOtaManifestUrl(url) },
                            onResetDefaultManifestUrl = { defaultUrl ->
                                editedManifestUrl = defaultUrl
                                viewModel.updateOtaManifestUrl(defaultUrl)
                            }
                        )
                    }

                    item(key = "settings_bottom_spacer") {
                        Spacer(Modifier.height(AppSpacing.Macro))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioProfileSection(
    studioProfile: StudioProfile,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onSaveProfile: (StudioProfile) -> Unit
) {
    val context = LocalContext.current
    val semanticColors = LocalPeritoSemanticColors.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val animationsEnabled = remember(context) { PeritoMotionTokens.areAnimationsEnabled(context) }

    var studioNameInput by rememberSaveable(studioProfile.studioName) {
        mutableStateOf(studioProfile.studioName)
    }
    var professionistaInput by rememberSaveable(studioProfile.professionistaNome) {
        mutableStateOf(studioProfile.professionistaNome)
    }
    var alboOrdineInput by rememberSaveable(studioProfile.alboIscrizione) {
        mutableStateOf(studioProfile.alboIscrizione)
    }
    var cittaInput by rememberSaveable(studioProfile.citta) {
        mutableStateOf(studioProfile.citta)
    }
    var recapitoInput by rememberSaveable(studioProfile.recapito) {
        mutableStateOf(studioProfile.recapito)
    }

    var studioNameError by rememberSaveable(studioProfile.studioName) { mutableStateOf<String?>(null) }
    var recapitoError by rememberSaveable(studioProfile.recapito) { mutableStateOf<String?>(null) }
    var isSavingProfile by remember { mutableStateOf(false) }
    var lastSaveTapMs by remember { mutableLongStateOf(0L) }
    val formShakeOffset = remember { Animatable(0f) }
    val saveInteraction = remember { MutableInteractionSource() }

    val isModified = studioNameInput != studioProfile.studioName ||
        professionistaInput != studioProfile.professionistaNome ||
        alboOrdineInput != studioProfile.alboIscrizione ||
        cittaInput != studioProfile.citta ||
        recapitoInput != studioProfile.recapito

    val submitProfile: () -> Unit = submit@{
        val now = SystemClock.elapsedRealtime()
        if (isSavingProfile || now - lastSaveTapMs < 600L) return@submit
        val nameErr = validateStudioName(studioNameInput)
        val recErr = validateRecapito(recapitoInput)
        studioNameError = nameErr
        recapitoError = recErr
        if (nameErr != null || recErr != null) {
            haptic.performHapticFeedback(HapticFeedbackType.Reject)
            coroutineScope.launch {
                PeritoMotionTokens.triggerErrorShake(formShakeOffset, animationsEnabled)
            }
            return@submit
        }
        if (!isModified) return@submit
        lastSaveTapMs = now
        isSavingProfile = true
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        focusManager.clearFocus()
        onSaveProfile(
            StudioProfile(
                studioName = studioNameInput.trim(),
                professionistaNome = professionistaInput.trim(),
                alboIscrizione = alboOrdineInput.trim(),
                citta = cittaInput.trim(),
                recapito = recapitoInput.trim()
            )
        )
        coroutineScope.launch {
            delay(600L)
            isSavingProfile = false
        }
    }

    SettingsTendinaCard(
        title = "🏛️ Profilo Studio Tecnico",
        subtitle = "Configura l’intestazione dello studio per fascicoli, perizie e barra superiore",
        badgeText = if (studioNameInput.isNotBlank()) "Personalizzato" else "Predefinito",
        badgeColor = semanticColors.brandSoft,
        badgeTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
        isExpanded = isExpanded,
        onToggle = onToggle
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = formShakeOffset.value }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.Default),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
            ) {
                StudioProfileTextField(
                    value = studioNameInput,
                    onValueChange = {
                        studioNameInput = it
                        if (studioNameError != null) studioNameError = validateStudioName(it)
                    },
                    label = "Nome Studio Tecnico *",
                    placeholder = "Es. Studio Tecnico Peritale",
                    errorText = studioNameError,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    onFocusLost = {
                        studioNameError = validateStudioName(studioNameInput)
                    }
                )

                StudioProfileTextField(
                    value = professionistaInput,
                    onValueChange = { professionistaInput = it },
                    label = "Professionista Responsabile",
                    placeholder = "Es. Geom. Mario Rossi",
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                StudioProfileTextField(
                    value = alboOrdineInput,
                    onValueChange = { alboOrdineInput = it },
                    label = "Albo / Ordine Professionale",
                    placeholder = "Es. Collegio Geometri Monza e Brianza",
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                StudioProfileTextField(
                    value = cittaInput,
                    onValueChange = { cittaInput = it },
                    label = "Città Sede Studio",
                    placeholder = "Es. Monza (MB)",
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                StudioProfileTextField(
                    value = recapitoInput,
                    onValueChange = {
                        recapitoInput = it
                        if (recapitoError != null) recapitoError = validateRecapito(it)
                    },
                    label = "Email / PEC / Telefono",
                    placeholder = "Es. studio@perizietecniche.it",
                    errorText = recapitoError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            submitProfile()
                        }
                    ),
                    onFocusLost = {
                        recapitoError = validateRecapito(recapitoInput)
                    }
                )

                Spacer(Modifier.height(AppSpacing.Micro))

                Button(
                    onClick = submitProfile,
                    interactionSource = saveInteraction,
                    enabled = isModified && !isSavingProfile,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .emilPressScale(saveInteraction)
                ) {
                    Text(
                        text = if (isSavingProfile) "Salvataggio..." else "💾 Salva Intestazione Studio",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioProfileTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    errorText: String? = null,
    onFocusLost: (() -> Unit)? = null
) {
    var hasBeenFocused by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        isError = errorText != null,
        supportingText = errorText?.let { err ->
            {
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    hasBeenFocused = true
                } else if (hasBeenFocused) {
                    onFocusLost?.invoke()
                }
            },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            cursorColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
fun ModelDownloadCatalogList(
    uiState: PeritoUiState,
    viewModel: PeritoViewModel
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val semanticColors = LocalPeritoSemanticColors.current
    val progress = uiState.downloadProgress
    val primaryModel = viewModel.modelDownloadManager.primaryReasoningModel
    val powerfulModel = viewModel.modelDownloadManager.powerfulReasoningModel
    val fixedModels = viewModel.modelDownloadManager.fixedTaskModels

    val allModels = remember(primaryModel, powerfulModel, fixedModels) {
        listOf(primaryModel, powerfulModel) + fixedModels
    }
    var modelPendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val modelPendingDelete = allModels.firstOrNull { it.id == modelPendingDeleteId }

    modelPendingDelete?.let { targetModel ->
        ModelDeleteConfirmationDialog(
            model = targetModel,
            onConfirmDelete = {
                viewModel.deleteDownloadedModel(targetModel)
                modelPendingDeleteId = null
            },
            onDismiss = { modelPendingDeleteId = null }
        )
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    var lastDownloadTapMs by remember { mutableLongStateOf(0L) }
    val ensureNotificationPermAndRun: (() -> Unit) -> Unit = { action ->
        val now = SystemClock.elapsedRealtime()
        if (!progress.isDownloading && now - lastDownloadTapMs >= 700L) {
            lastDownloadTapMs = now
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    runCatching { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                }
            }
            action()
        }
    }

    val downloadAllInteraction = remember { MutableInteractionSource() }
    val pauseInteraction = remember { MutableInteractionSource() }

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)) {
        val missingModels = uiState.missingModelsForActiveConfig
        val missingBytes = remember(missingModels) {
            missingModels.sumOf { it.expectedBytes }
        }
        val missingNames = remember(missingModels) {
            missingModels.joinToString(" + ") { it.title }
        }

        if (missingModels.isNotEmpty() && !progress.isDownloading) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Micro)) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        ensureNotificationPermAndRun {
                            viewModel.downloadAllMissingModels()
                        }
                    },
                    interactionSource = downloadAllInteraction,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .emilPressScale(downloadAllInteraction)
                ) {
                    Text(
                        text = "⬇️ Scarica Modelli Richiesti (${missingModels.size}) • ${viewModel.modelDownloadManager.formatByteSize(missingBytes)}",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Include: $missingNames",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = AppSpacing.Micro)
                )
            }
        }

        if (progress.isDownloading) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = semanticColors.brandSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(AppSpacing.Default)) {
                    val queueTag = if (progress.totalQueueCount > 1) {
                        " (${progress.currentQueueIndex}/${progress.totalQueueCount})"
                    } else ""
                    Text(
                        text = "⬇️ Download in Background$queueTag: ${progress.modelTitle}",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(AppSpacing.Micro))
                    Text(
                        text = "🔔 Notifica Android attiva: puoi chiudere questa finestra o mettere l’app in background.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(AppSpacing.Tight))
                    LinearProgressIndicator(
                        progress = { progress.progressFraction },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(AppSpacing.Tight))
                    val dlMb = String.format(Locale.ITALIAN, "%.1f", progress.downloadedBytes / (1024.0 * 1024.0))
                    val totMb = if (progress.totalBytes > 0) {
                        String.format(Locale.ITALIAN, "%.1f MB", progress.totalBytes / (1024.0 * 1024.0))
                    } else "..."
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${progress.progressPercent}% ($dlMb MB / $totMb)",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Reject)
                                viewModel.cancelModelDownload()
                            },
                            interactionSource = pauseInteraction,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .emilPressScale(pauseInteraction)
                        ) {
                            Text(
                                text = "Pausa",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        progress.error?.let { err ->
            Text(
                text = "⚠️ $err",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(AppSpacing.Micro))

        Text(
            text = "1️⃣ MOTORE DI REASONING (BASE 2B O POTENZIATO 4B)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Puoi selezionare la versione Base 2B (ultra-veloce e leggera) oppure sostituirla con la versione Potenziata 4B per deduzioni logiche e perizie complesse.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        DownloadableModelCard(
            model = primaryModel,
            isDownloaded = uiState.downloadedModelIds.contains(primaryModel.id),
            isActiveReasoning = uiState.aiConfig.reasoningModelId == primaryModel.id,
            isDownloading = progress.isDownloading,
            onDownload = {
                ensureNotificationPermAndRun {
                    viewModel.startModelDownload(primaryModel)
                }
            },
            onDelete = { modelPendingDeleteId = primaryModel.id },
            onSelectActive = { viewModel.selectActiveReasoningModel(primaryModel.id) }
        )

        DownloadableModelCard(
            model = powerfulModel,
            isDownloaded = uiState.downloadedModelIds.contains(powerfulModel.id),
            isActiveReasoning = uiState.aiConfig.reasoningModelId == powerfulModel.id,
            isDownloading = progress.isDownloading,
            onDownload = {
                ensureNotificationPermAndRun {
                    viewModel.startModelDownload(powerfulModel)
                }
            },
            onDelete = { modelPendingDeleteId = powerfulModel.id },
            onSelectActive = { viewModel.selectActiveReasoningModel(powerfulModel.id) }
        )

        Spacer(Modifier.height(AppSpacing.Tight))

        Text(
            text = "🎙️ TRASCRIZIONE VOCALE INTEGRATA IN-APP",
            style = MaterialTheme.typography.labelSmall,
            color = semanticColors.success,
            fontWeight = FontWeight.Bold
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, semanticColors.success.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(AppSpacing.Default)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎙️ TRASCRIZIONE VOCALE NATIVA",
                        style = MaterialTheme.typography.labelSmall,
                        color = semanticColors.success,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = semanticColors.successSoft
                    ) {
                        Text(
                            text = "0 MB • Integrato",
                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontFamily = FontFamily.Monospace),
                            color = semanticColors.onSuccessSoft,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro)
                        )
                    }
                }
                Spacer(Modifier.height(AppSpacing.Micro))
                Text(
                    text = "Google Speech Service In-App",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(AppSpacing.Micro))
                Text(
                    text = "Integrato direttamente nel registratore vocale: salva l’audio originale .wav della voce dell’utente e genera la trascrizione del testo in tempo reale.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(AppSpacing.Micro))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(AppSpacing.Default)) {
                Text(
                    text = "📄 OCR Documentale & Visione Foto Rilievi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(AppSpacing.Micro))
                Text(
                    text = "Google ML Kit Text Recognition integrato nativamente: zero download aggiuntivi richiesti (risparmiati oltre 2 GB di spazio), elaborazione istantanea di PDF, PEC .p7m e foto lesioni.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (fixedModels.isNotEmpty()) {
            Spacer(Modifier.height(AppSpacing.Tight))
            Text(
                text = "⚡ DECISION MODEL ON-DEVICE (RIZZO FLOW)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            fixedModels.forEach { fixedModel ->
                DownloadableModelCard(
                    model = fixedModel,
                    isDownloaded = uiState.downloadedModelIds.contains(fixedModel.id),
                    isDownloading = progress.isDownloading,
                    onDownload = {
                        ensureNotificationPermAndRun {
                            viewModel.startModelDownload(fixedModel)
                        }
                    },
                    onDelete = { modelPendingDeleteId = fixedModel.id }
                )
            }
        }
    }
}

@Composable
private fun ModelDeleteConfirmationDialog(
    model: DownloadableAiModel,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember(context) { PeritoMotionTokens.areAnimationsEnabled(context) }

    val enterScale = remember(model.id) {
        Animatable(if (animationsEnabled) PeritoMotionTokens.MODAL_INITIAL_SCALE else 1f)
    }
    val enterAlpha = remember(model.id) {
        Animatable(if (animationsEnabled) 0f else 1f)
    }

    LaunchedEffect(model.id, animationsEnabled) {
        if (animationsEnabled) {
            launch {
                enterScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = PeritoMotionTokens.MODAL_ENTER_MS,
                        easing = PeritoMotionTokens.ModalEasing
                    )
                )
            }
            launch {
                enterAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = PeritoMotionTokens.MODAL_ENTER_MS,
                        easing = PeritoMotionTokens.ModalEasing
                    )
                )
            }
        } else {
            enterScale.snapTo(1f)
            enterAlpha.snapTo(1f)
        }
    }

    val confirmInteraction = remember { MutableInteractionSource() }
    val dismissInteraction = remember { MutableInteractionSource() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.graphicsLayer {
            scaleX = enterScale.value
            scaleY = enterScale.value
            alpha = enterAlpha.value
        },
        icon = {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(24.dp)
            )
        },
        title = {
            Text(
                text = "Elimina Modello IA",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = "Vuoi eliminare “${model.title}” (${model.sizeLabel}) dal dispositivo? Potrai riscaricarlo in qualsiasi momento.",
                style = MaterialTheme.typography.bodyMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Reject)
                    onConfirmDelete()
                },
                interactionSource = confirmInteraction,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .emilPressScale(confirmInteraction)
            ) {
                Text(
                    text = "Elimina Modello",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onError,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onDismiss()
                },
                interactionSource = dismissInteraction,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .emilPressScale(dismissInteraction)
            ) {
                Text(
                    text = "Annulla",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    )
}

@Composable
private fun DownloadableModelCard(
    model: DownloadableAiModel,
    isDownloaded: Boolean,
    isActiveReasoning: Boolean = false,
    isDownloading: Boolean = false,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    onSelectActive: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val haptic = LocalHapticFeedback.current
    val semanticColors = LocalPeritoSemanticColors.current
    val coroutineScope = rememberCoroutineScope()

    val copyInteraction = remember { MutableInteractionSource() }
    val downloadInteraction = remember { MutableInteractionSource() }
    val deleteInteraction = remember { MutableInteractionSource() }
    val activateInteraction = remember { MutableInteractionSource() }

    val debouncedActivate = rememberDebouncedAction {
        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onSelectActive?.invoke()
    }

    val cardBorder = when {
        isActiveReasoning && isDownloaded -> BorderStroke(1.5.dp, semanticColors.success)
        isActiveReasoning -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        isDownloaded -> BorderStroke(1.dp, semanticColors.success.copy(alpha = 0.6f))
        else -> null
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(AppSpacing.Default)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = model.roleBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (model.isPrimaryReasoning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isActiveReasoning) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "ATTIVO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro)
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = model.sizeLabel,
                        style = MaterialTheme.typography.labelSmall.tabular().copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro)
                    )
                }
            }

            Spacer(Modifier.height(AppSpacing.Micro))
            Text(
                text = model.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(AppSpacing.Micro))
            Text(
                text = model.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            model.suggestedOllamaTag?.let { tag ->
                Spacer(Modifier.height(AppSpacing.Tight))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🏷️ Versione suggerita:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                coroutineScope.launch {
                                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("PeritoAI", tag)))
                                }
                                Toast.makeText(context, "Copiato: $tag", Toast.LENGTH_SHORT).show()
                            },
                            interactionSource = copyInteraction,
                            modifier = Modifier
                                .size(48.dp)
                                .emilPressScale(copyInteraction)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copia versione",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(AppSpacing.Tight))

            if (model.isPrimaryReasoning) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!isDownloaded) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onDownload()
                                },
                                interactionSource = downloadInteraction,
                                enabled = !isDownloading,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .emilPressScale(downloadInteraction)
                            ) {
                                Text(
                                    text = "⬇️ Scarica (${model.sizeLabel})",
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isActiveReasoning) semanticColors.successSoft else MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Tight)
                                ) {
                                    Text(
                                        text = if (isActiveReasoning) "⭐ Modello Attivo in Uso" else "✅ File GGUF Scaricato",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isActiveReasoning) semanticColors.onSuccessSoft else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Reject)
                                    onDelete()
                                },
                                interactionSource = deleteInteraction,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = AppSpacing.Tight, vertical = AppSpacing.Tight),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .emilPressScale(deleteInteraction)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Elimina",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (!isActiveReasoning && onSelectActive != null) {
                        OutlinedButton(
                            onClick = debouncedActivate,
                            interactionSource = activateInteraction,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .emilPressScale(activateInteraction)
                        ) {
                            Text(
                                text = "⚡ Imposta come Modello Predefinito",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!isDownloaded) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onDownload()
                            },
                            interactionSource = downloadInteraction,
                            enabled = !isDownloading,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .emilPressScale(downloadInteraction)
                        ) {
                            Text(
                                text = "⬇️ Scarica (${model.sizeLabel})",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = MaterialTheme.colorScheme.onTertiary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Button(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Text(
                                text = "✅ Modello Scaricato",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Reject)
                                onDelete()
                            },
                            interactionSource = deleteInteraction,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = AppSpacing.Tight, vertical = AppSpacing.Tight),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .emilPressScale(deleteInteraction)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Elimina",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberDebouncedAction(
    cooldownMs: Long = 600L,
    onAction: () -> Unit
): () -> Unit {
    var lastTapMs by remember { mutableLongStateOf(0L) }
    val currentOnAction = rememberUpdatedState(onAction)
    return remember(cooldownMs) {
        {
            val now = SystemClock.elapsedRealtime()
            if (now - lastTapMs >= cooldownMs) {
                lastTapMs = now
                currentOnAction.value()
            }
        }
    }
}

private fun validateStudioName(value: String): String? =
    if (value.isBlank()) "Inserisci il nome dello studio" else null

private fun validateRecapito(value: String): String? {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return null
    if (trimmed.contains('@')) {
        return if (EMAIL_PEC_REGEX.matches(trimmed)) null else "Formato email o PEC non valido"
    }
    val digitsCount = trimmed.count { it.isDigit() }
    return if (PHONE_CHARS_REGEX.matches(trimmed) && digitsCount >= 6) {
        null
    } else {
        "Inserisci un’email, PEC o telefono valido"
    }
}
