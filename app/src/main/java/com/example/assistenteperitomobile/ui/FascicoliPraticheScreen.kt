package com.example.assistenteperitomobile.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.assistenteperitomobile.domain.ArchivedDocument
import com.example.assistenteperitomobile.domain.Fascicolo
import com.example.assistenteperitomobile.domain.FascicoloStato
import com.example.assistenteperitomobile.theme.AppSpacing
import com.example.assistenteperitomobile.theme.LocalPeritoSemanticColors
import com.example.assistenteperitomobile.theme.tabular
import kotlinx.coroutines.launch

/**
 * Schermata di Gestione Fascicoli / Pratiche per il Perito Tecnico.
 * Raggruppa perizie, foto di sopralluogo, documenti e appuntamenti per singola commessa/sinistro.
 */
@Composable
fun FascicoliPraticheScreen(
    uiState: PeritoUiState,
    viewModel: PeritoViewModel,
    onOpenInAppCamera: () -> Unit,
    onPickDocumentClick: () -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember(context) { PeritoMotionTokens.areAnimationsEnabled(context) }
    var selectedFilter by rememberSaveable { mutableStateOf<FascicoloStato?>(null) }
    var showNewFascicoloDialog by rememberSaveable { mutableStateOf(false) }
    var expandedFascicoloId by rememberSaveable { mutableStateOf<String?>(null) }

    val filteredList = remember(uiState.fascicoli, selectedFilter) {
        if (selectedFilter == null) {
            uiState.fascicoli
        } else {
            uiState.fascicoli.filter { it.stato == selectedFilter }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = AppSpacing.Default,
                        vertical = if (showHeader) AppSpacing.Default else AppSpacing.Tight
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showHeader) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Fascicoli & Pratiche",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${uiState.fascicoli.size} commesse registrate nello studio",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = "${uiState.fascicoli.size} commesse registrate",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    NuovoFascicoloButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            showNewFascicoloDialog = true
                        }
                    )
                }

                Spacer(Modifier.height(AppSpacing.Tight))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                ) {
                    FascicoloFilterChip(
                        selected = selectedFilter == null,
                        label = "Tutti (${uiState.fascicoli.size})",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            selectedFilter = null
                        }
                    )

                    FascicoloStato.entries.forEach { stato ->
                        val count = remember(uiState.fascicoli, stato) {
                            uiState.fascicoli.count { it.stato == stato }
                        }
                        FascicoloFilterChip(
                            selected = selectedFilter == stato,
                            label = "${stato.label} ($count)",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                selectedFilter = if (selectedFilter == stato) null else stato
                            }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(AppSpacing.Tight))

        if (filteredList.isEmpty()) {
            PeritoEmptyErrorState(
                icon = Icons.Default.Folder,
                title = "Nessun fascicolo trovato",
                subtitle = "Crea una nuova pratica per iniziare.",
                actionLabel = "Crea Fascicolo",
                onAction = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    showNewFascicoloDialog = true
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("empty_state_create_fascicolo_btn")
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(AppSpacing.Default),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.Default)
            ) {
                items(filteredList, key = { it.id }) { fascicolo ->
                    val isExpanded = expandedFascicoloId == fascicolo.id
                    val docsForThisFascicolo = remember(uiState.archivedDocuments, fascicolo.id) {
                        uiState.archivedDocuments.filter { it.fascicoloId == fascicolo.id }
                    }

                    FascicoloCard(
                        fascicolo = fascicolo,
                        documents = docsForThisFascicolo,
                        isExpanded = isExpanded,
                        onCardClick = {
                            expandedFascicoloId = if (isExpanded) null else fascicolo.id
                        },
                        onAddPhoto = {
                            viewModel.selectFascicoloFilter(fascicolo.id)
                            onOpenInAppCamera()
                        },
                        onAttachDoc = {
                            viewModel.selectFascicoloFilter(fascicolo.id)
                            onPickDocumentClick()
                        },
                        onToggleStato = {
                            val nextStato = when (fascicolo.stato) {
                                FascicoloStato.APERTO -> FascicoloStato.IN_CORSO
                                FascicoloStato.IN_CORSO -> FascicoloStato.CHIUSO
                                FascicoloStato.CHIUSO -> FascicoloStato.IN_CORSO
                            }
                            viewModel.updateFascicoloStato(fascicolo.id, nextStato)
                        },
                        onOpenDoc = { doc ->
                            val intent = viewModel.archiveRepo.createShareOrOpenIntent(doc, asShare = false)
                            if (intent != null) {
                                runCatching { context.startActivity(intent) }.onFailure {
                                    android.widget.Toast.makeText(context, "Nessuna app disponibile per aprire il file", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onShareDoc = { doc ->
                            val intent = viewModel.archiveRepo.createShareOrOpenIntent(doc, asShare = true)
                            if (intent != null) {
                                runCatching {
                                    context.startActivity(android.content.Intent.createChooser(intent, "Condividi ${doc.fileName}"))
                                }.onFailure {
                                    android.widget.Toast.makeText(context, "Impossibile condividere il file", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                    )
                }
            }
        }
    }

    if (showNewFascicoloDialog) {
        NewFascicoloDialog(
            onDismiss = { showNewFascicoloDialog = false },
            onConfirm = { cod, tit, cli, cont, ind, not ->
                viewModel.createNewFascicolo(cod, tit, cli, cont, ind, not)
                showNewFascicoloDialog = false
            }
        )
    }
}

@Composable
private fun FascicoloFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    FilterChip(
        selected = selected,
        onClick = onClick,
        interactionSource = interactionSource,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.tabular()
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .emilPressScale(interactionSource)
    )
}

@Composable
private fun NuovoFascicoloButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(AppSpacing.Tight),
        contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .emilPressScale(interactionSource)
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(AppSpacing.Micro))
        Text(
            text = "Nuovo Fascicolo",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun fascicoloStatoColors(stato: FascicoloStato): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (stato) {
        FascicoloStato.IN_CORSO -> scheme.primaryContainer to scheme.onPrimaryContainer
        FascicoloStato.APERTO -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        FascicoloStato.CHIUSO -> scheme.surfaceContainerHighest to scheme.onSurfaceVariant
    }
}

@Composable
fun FascicoloCard(
    fascicolo: Fascicolo,
    documents: List<ArchivedDocument>,
    isExpanded: Boolean,
    onCardClick: () -> Unit,
    onAddPhoto: () -> Unit,
    onAttachDoc: () -> Unit,
    onToggleStato: () -> Unit,
    onOpenDoc: (ArchivedDocument) -> Unit,
    onShareDoc: (ArchivedDocument) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = LocalPeritoSemanticColors.current
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember(context) { PeritoMotionTokens.areAnimationsEnabled(context) }
    val cardInteraction = remember { MutableInteractionSource() }
    val statoInteraction = remember { MutableInteractionSource() }
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = if (animationsEnabled) PeritoMotionTokens.snappySpring else snap(),
        label = "fascicolo_chevron_rotation"
    )

    val (statoContainer, statoContent) = fascicoloStatoColors(fascicolo.stato)

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            onCardClick()
        },
        interactionSource = cardInteraction,
        shape = RoundedCornerShape(AppSpacing.Default),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .emilPressScale(cardInteraction)
            .animateContentSize(
                animationSpec = if (animationsEnabled) PeritoMotionTokens.contentSizeSpring else snap()
            )
    ) {
        Column(modifier = Modifier.padding(AppSpacing.Default)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(AppSpacing.Tight),
                    color = semantic.brandSoft,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = fascicolo.codice,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.MiddleEllipsis,
                        modifier = Modifier.padding(
                            horizontal = AppSpacing.Tight,
                            vertical = AppSpacing.Micro
                        )
                    )
                }

                Spacer(Modifier.width(AppSpacing.Tight))

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .emilPressScale(statoInteraction)
                        .clip(RoundedCornerShape(AppSpacing.Default))
                        .clickable(
                            interactionSource = statoInteraction,
                            indication = ripple(),
                            role = Role.Button,
                            onClickLabel = "Cambia stato pratica"
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onToggleStato()
                        }
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Stato: ${fascicolo.stato.label}. Tocca per cambiare stato"
                        },
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Surface(
                        shape = RoundedCornerShape(AppSpacing.Default),
                        color = statoContainer
                    ) {
                        Text(
                            text = fascicolo.stato.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = statoContent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(
                                horizontal = AppSpacing.Tight,
                                vertical = AppSpacing.Micro
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(AppSpacing.Tight))

            Text(
                text = fascicolo.titolo,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(AppSpacing.Tight))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(AppSpacing.Micro))
                Text(
                    text = buildString {
                        append("Cliente: ")
                        append(fascicolo.cliente)
                        if (fascicolo.controparte.isNotBlank()) {
                            append(" • Controparte: ")
                            append(fascicolo.controparte)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (fascicolo.indirizzo.isNotBlank()) {
                Spacer(Modifier.height(AppSpacing.Micro))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(AppSpacing.Micro))
                    Text(
                        text = fascicolo.indirizzo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(AppSpacing.Tight))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${documents.size} file archiviati",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                ) {
                    Text(
                        text = if (isExpanded) "Comprimi" else "Dettagli & File",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = if (animationsEnabled) {
                    expandVertically(animationSpec = PeritoMotionTokens.contentSizeSpring) +
                        fadeIn(animationSpec = PeritoMotionTokens.gentleFade)
                } else {
                    EnterTransition.None
                },
                exit = if (animationsEnabled) {
                    shrinkVertically(animationSpec = PeritoMotionTokens.contentSizeSpring) +
                        fadeOut(animationSpec = PeritoMotionTokens.gentleFade)
                } else {
                    ExitTransition.None
                }
            ) {
                Column(modifier = Modifier.padding(top = AppSpacing.Default)) {
                    if (fascicolo.note.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(AppSpacing.Tight),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Note: ${fascicolo.note}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(AppSpacing.Tight)
                            )
                        }
                        Spacer(Modifier.height(AppSpacing.Tight))
                    }

                    val photoInteraction = remember { MutableInteractionSource() }
                    val attachInteraction = remember { MutableInteractionSource() }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                    ) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                onAddPhoto()
                            },
                            interactionSource = photoInteraction,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(AppSpacing.Tight),
                            contentPadding = PaddingValues(
                                horizontal = AppSpacing.Tight,
                                vertical = AppSpacing.Tight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .emilPressScale(photoInteraction)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(AppSpacing.Micro))
                            Text(
                                text = "Foto Sopralluogo",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                onAttachDoc()
                            },
                            interactionSource = attachInteraction,
                            shape = RoundedCornerShape(AppSpacing.Tight),
                            contentPadding = PaddingValues(
                                horizontal = AppSpacing.Tight,
                                vertical = AppSpacing.Tight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .emilPressScale(attachInteraction)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(AppSpacing.Micro))
                            Text(
                                text = "Allega File",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(AppSpacing.Default))

                    if (documents.isEmpty()) {
                        Text(
                            text = "Nessun documento collegato.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Documenti del Fascicolo:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(AppSpacing.Tight))

                        documents.forEach { doc ->
                            FascicoloDocumentRow(
                                doc = doc,
                                onOpen = { onOpenDoc(doc) },
                                onShare = { onShareDoc(doc) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FascicoloDocumentRow(
    doc: ArchivedDocument,
    onOpen: () -> Unit,
    onShare: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val openInteraction = remember(doc.id) { MutableInteractionSource() }
    val shareInteraction = remember(doc.id) { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.Micro),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
    ) {
        Icon(
            imageVector = Icons.Default.Description,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = doc.fileName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.MiddleEllipsis,
            modifier = Modifier.weight(1f)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onOpen()
                },
                interactionSource = openInteraction,
                contentPadding = PaddingValues(
                    horizontal = AppSpacing.Tight,
                    vertical = AppSpacing.Micro
                ),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .emilPressScale(openInteraction)
            ) {
                Text(
                    text = "Apri",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onShare()
                },
                interactionSource = shareInteraction,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .emilPressScale(shareInteraction)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Condividi",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun NewFascicoloDialog(
    onDismiss: () -> Unit,
    onConfirm: (codice: String, titolo: String, cliente: String, controparte: String, indirizzo: String, note: String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val animationsEnabled = remember(context) { PeritoMotionTokens.areAnimationsEnabled(context) }

    var codice by rememberSaveable { mutableStateOf("PRAT-${System.currentTimeMillis().toString().takeLast(4)}") }
    var titolo by rememberSaveable { mutableStateOf("") }
    var cliente by rememberSaveable { mutableStateOf("") }
    var controparte by rememberSaveable { mutableStateOf("") }
    var indirizzo by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }

    var codiceError by rememberSaveable { mutableStateOf<String?>(null) }
    var titoloError by rememberSaveable { mutableStateOf<String?>(null) }
    var clienteError by rememberSaveable { mutableStateOf<String?>(null) }
    var isSubmitting by rememberSaveable { mutableStateOf(false) }
    val submitGuard = remember { SubmitIdempotencyGuard() }

    val enterProgress = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(animationsEnabled) {
        if (animationsEnabled) {
            enterProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = PeritoMotionTokens.MODAL_ENTER_MS,
                    easing = PeritoMotionTokens.ModalEasing
                )
            )
        } else {
            enterProgress.snapTo(1f)
        }
    }

    fun attemptSubmit() {
        val errors = UiFormValidators.validateFascicoloForm(codice, titolo, cliente)
        codiceError = errors.codiceError
        titoloError = errors.titoloError
        clienteError = errors.clienteError

        if (errors.hasErrors) {
            haptic.performHapticFeedback(HapticFeedbackType.Reject)
            coroutineScope.launch {
                PeritoMotionTokens.triggerErrorShake(shakeOffset, animationsEnabled)
            }
            return
        }
        if (isSubmitting || !submitGuard.tryAcquire("create_fascicolo")) return
        isSubmitting = true
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        onConfirm(
            codice.trim(),
            titolo.trim(),
            cliente.trim(),
            controparte.trim(),
            indirizzo.trim(),
            note.trim()
        )
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(AppSpacing.Medium),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                .imePadding()
                .padding(vertical = AppSpacing.Medium)
                .graphicsLayer {
                    val p = enterProgress.value
                    val modalScale = PeritoMotionTokens.MODAL_INITIAL_SCALE +
                        (1f - PeritoMotionTokens.MODAL_INITIAL_SCALE) * p
                    scaleX = modalScale
                    scaleY = modalScale
                    alpha = p
                    translationX = shakeOffset.value.dp.toPx()
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(AppSpacing.Medium)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Nuovo Fascicolo / Pratica",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    val closeInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            if (!isSubmitting) {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                onDismiss()
                            }
                        },
                        enabled = !isSubmitting,
                        interactionSource = closeInteraction,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .emilPressScale(closeInteraction)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Chiudi",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(AppSpacing.Default))

                FascicoloFormField(
                    value = codice,
                    onValueChange = { updated ->
                        codice = updated
                        if (codiceError != null) {
                            codiceError = UiFormValidators.validateFascicoloForm(updated, titolo, cliente).codiceError
                        }
                    },
                    label = "Codice Pratica * (es. CTU-2026-01)",
                    errorMessage = codiceError,
                    imeAction = ImeAction.Next,
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    onBlur = {
                        codiceError = UiFormValidators.validateFascicoloForm(codice, titolo, cliente).codiceError
                    }
                )

                Spacer(Modifier.height(AppSpacing.Tight))

                FascicoloFormField(
                    value = titolo,
                    onValueChange = { updated ->
                        titolo = updated
                        if (titoloError != null) {
                            titoloError = UiFormValidators.validateFascicoloForm(codice, updated, cliente).titoloError
                        }
                    },
                    label = "Oggetto / Titolo Perizia *",
                    errorMessage = titoloError,
                    imeAction = ImeAction.Next,
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    onBlur = {
                        titoloError = UiFormValidators.validateFascicoloForm(codice, titolo, cliente).titoloError
                    }
                )

                Spacer(Modifier.height(AppSpacing.Tight))

                FascicoloFormField(
                    value = cliente,
                    onValueChange = { updated ->
                        cliente = updated
                        if (clienteError != null) {
                            clienteError = UiFormValidators.validateFascicoloForm(codice, titolo, updated).clienteError
                        }
                    },
                    label = "Cliente / Committente / Tribunale *",
                    errorMessage = clienteError,
                    imeAction = ImeAction.Next,
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    onBlur = {
                        clienteError = UiFormValidators.validateFascicoloForm(codice, titolo, cliente).clienteError
                    }
                )

                Spacer(Modifier.height(AppSpacing.Tight))

                FascicoloFormField(
                    value = controparte,
                    onValueChange = { controparte = it },
                    label = "Controparte / Compagnia (opzionale)",
                    imeAction = ImeAction.Next,
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                Spacer(Modifier.height(AppSpacing.Tight))

                FascicoloFormField(
                    value = indirizzo,
                    onValueChange = { indirizzo = it },
                    label = "Luogo / Indirizzo Rilievo o Perizia (opzionale)",
                    imeAction = ImeAction.Next,
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                Spacer(Modifier.height(AppSpacing.Tight))

                FascicoloFormField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Note / Memo periziali",
                    singleLine = false,
                    maxLines = 3,
                    imeAction = ImeAction.Done,
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            attemptSubmit()
                        }
                    )
                )

                Spacer(Modifier.height(AppSpacing.Medium))

                val confirmInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { attemptSubmit() },
                    enabled = !isSubmitting,
                    interactionSource = confirmInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(AppSpacing.Tight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .emilPressScale(confirmInteraction)
                        .testTag("btn_confirm_create_fascicolo")
                ) {
                    Text(
                        text = "Crea Fascicolo",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(AppSpacing.Tight))

                val cancelInteraction = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        if (!isSubmitting) {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onDismiss()
                        }
                    },
                    enabled = !isSubmitting,
                    interactionSource = cancelInteraction,
                    shape = RoundedCornerShape(AppSpacing.Tight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .emilPressScale(cancelInteraction)
                ) {
                    Text(
                        text = "Annulla",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun FascicoloFormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    imeAction: ImeAction,
    keyboardActions: KeyboardActions,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    onBlur: (() -> Unit)? = null
) {
    var hadFocus by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        maxLines = maxLines,
        isError = errorMessage != null,
        supportingText = errorMessage?.let { message ->
            { Text(text = message) }
        },
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        keyboardActions = keyboardActions,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary
        ),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    hadFocus = true
                } else if (hadFocus) {
                    onBlur?.invoke()
                }
            }
    )
}
