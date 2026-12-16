package com.example.assistenteperitomobile.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.assistenteperitomobile.domain.AiEngineConfig
import com.example.assistenteperitomobile.domain.CategoryReferenceFormat
import com.example.assistenteperitomobile.domain.PeritoCategoryDefinition
import com.example.assistenteperitomobile.domain.PeritoEventCategory
import com.example.assistenteperitomobile.theme.AppSpacing
import com.example.assistenteperitomobile.theme.LocalPeritoSemanticColors
import com.example.assistenteperitomobile.theme.opticalTrim
import com.example.assistenteperitomobile.theme.tabular
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Schermata di personalizzazione delle informazioni da visualizzare nel riferimento
 * per ciascuna categoria di appuntamento (accessibile dalle Impostazioni).
 */
@Composable
fun CategoryReferenceSettingsContent(
    config: AiEngineConfig,
    onUpdateFormat: (categoryId: String, format: CategoryReferenceFormat) -> Unit,
    onResetDefaults: () -> Unit,
    onAddCategory: ((name: String, emoji: String, defaultTitle: String, keywords: List<String>) -> Unit)? = null,
    onUpdateCategory: ((id: String, name: String, emoji: String, defaultTitle: String, keywords: List<String>) -> Unit)? = null,
    onDeleteCategory: ((id: String) -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalPeritoSemanticColors.current
    val haptic = LocalHapticFeedback.current
    var expandedCategoryId by rememberSaveable { mutableStateOf<String?>(PeritoEventCategory.UNIONCASA.id) }
    var isCreatingCategory by rememberSaveable { mutableStateOf(false) }
    var categoryToEditId by rememberSaveable { mutableStateOf<String?>(null) }
    var categoryToDeleteId by rememberSaveable { mutableStateOf<String?>(null) }

    val categoryToEdit = remember(categoryToEditId, config.categories) {
        categoryToEditId?.let { id -> config.categories.firstOrNull { it.id == id } }
    }
    val categoryToDelete = remember(categoryToDeleteId, config.categories) {
        categoryToDeleteId?.let { id -> config.categories.firstOrNull { it.id == id } }
    }

    val backInteraction = remember { MutableInteractionSource() }
    val addCategoryInteraction = remember { MutableInteractionSource() }
    val resetInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Bar separata tramite contrasto superficie + spacing
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Tight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onBack()
                    },
                    interactionSource = backInteraction,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .emilPressScale(backInteraction)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Torna alle Impostazioni",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(AppSpacing.Tight))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Formato Riferimento Categorie",
                        style = MaterialTheme.typography.titleMedium.opticalTrim().copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(AppSpacing.Micro))
                    Text(
                        text = "Gestisci categorie e formato dei titoli in agenda",
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.labelTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Descrizione contestuale
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(AppSpacing.Default)
        ) {
            Text(
                text = "Tocca una categoria per espanderla e configurare gli elementi del titolo. Puoi aggiungere nuove categorie personalizzate con parole chiave dedicate che l’IA riconoscerà nei messaggi vocali e scritti.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Lista Categorie a Schede Accordion
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.Default),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
            contentPadding = PaddingValues(bottom = AppSpacing.Medium)
        ) {
            // Card Aggiungi Nuova Categoria
            item {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        categoryToEditId = null
                        categoryToDeleteId = null
                        isCreatingCategory = true
                    },
                    interactionSource = addCategoryInteraction,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .emilPressScale(addCategoryInteraction)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Default),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(AppSpacing.Tight))
                        Text(
                            text = "Nuova Categoria Personalizzata",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            items(config.categories, key = { it.id }) { category ->
                val format = config.categoryFormats[category.id] ?: CategoryReferenceFormat()
                val isExpanded = expandedCategoryId == category.id

                CategoryAccordionCard(
                    category = category,
                    format = format,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        expandedCategoryId = if (isExpanded) null else category.id
                    },
                    onUpdateFormat = { newFormat ->
                        onUpdateFormat(category.id, newFormat)
                    },
                    onEditCategory = {
                        isCreatingCategory = false
                        categoryToDeleteId = null
                        categoryToEditId = category.id
                    },
                    onDeleteCategory = {
                        isCreatingCategory = false
                        categoryToEditId = null
                        categoryToDeleteId = category.id
                    }
                )
            }

            // Pulsante di Ripristino
            item {
                Spacer(modifier = Modifier.height(AppSpacing.Tight))
                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Reject)
                        onResetDefaults()
                    },
                    interactionSource = resetInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .emilPressScale(resetInteraction),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.Tight))
                    Text(
                        text = "Ripristina Formati Predefiniti per Tutte le Categorie",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }

    if (isCreatingCategory) {
        AddEditCategoryDialog(
            categoryToEdit = null,
            onDismiss = { isCreatingCategory = false },
            onSave = { name, emoji, defTitle, kws ->
                onAddCategory?.invoke(name, emoji, defTitle, kws)
                isCreatingCategory = false
            }
        )
    }

    if (categoryToEdit != null) {
        AddEditCategoryDialog(
            categoryToEdit = categoryToEdit,
            onDismiss = { categoryToEditId = null },
            onSave = { name, emoji, defTitle, kws ->
                onUpdateCategory?.invoke(categoryToEdit.id, name, emoji, defTitle, kws)
                categoryToEditId = null
            }
        )
    }

    if (categoryToDelete != null) {
        DeleteCategoryDialog(
            category = categoryToDelete,
            onDismiss = { categoryToDeleteId = null },
            onConfirmDelete = {
                onDeleteCategory?.invoke(categoryToDelete.id)
                categoryToDeleteId = null
            }
        )
    }
}

@Composable
private fun DeleteCategoryDialog(
    category: PeritoCategoryDefinition,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember(context) { PeritoMotionTokens.areAnimationsEnabled(context) }
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    val confirmInteraction = remember { MutableInteractionSource() }
    val dismissInteraction = remember { MutableInteractionSource() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = PeritoMotionTokens.modalEnter(animationsEnabled),
            exit = PeritoMotionTokens.modalExit(animationsEnabled)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 480.dp)
                    .imePadding()
                    .padding(vertical = AppSpacing.Medium)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(AppSpacing.Medium),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.Default)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                    ) {
                        Text(text = "⚠️", fontSize = 20.sp)
                        Text(
                            text = "Elimina Categoria",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "Sei sicuro di voler eliminare la categoria “${category.displayName}”? Questa operazione rimuoverà la categoria e le sue impostazioni di formato.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight, Alignment.End)
                    ) {
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                onDismiss()
                            },
                            interactionSource = dismissInteraction,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .emilPressScale(dismissInteraction)
                        ) {
                            Text("Annulla", color = MaterialTheme.colorScheme.onSurface)
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Reject)
                                onConfirmDelete()
                            },
                            interactionSource = confirmInteraction,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .emilPressScale(confirmInteraction)
                        ) {
                            Text(
                                text = "Elimina Categoria",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onError
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dialog modale per creare o modificare una categoria (nome, icona, prefisso predefinito, parole chiave).
 */
@Composable
fun AddEditCategoryDialog(
    categoryToEdit: PeritoCategoryDefinition?,
    onDismiss: () -> Unit,
    onSave: (name: String, emoji: String, defaultTitle: String, keywords: List<String>) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalPeritoSemanticColors.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val animationsEnabled = remember(context) { PeritoMotionTokens.areAnimationsEnabled(context) }

    val editKey = categoryToEdit?.id
    var name by rememberSaveable(editKey) { mutableStateOf(categoryToEdit?.displayName ?: "") }
    var emoji by rememberSaveable(editKey) { mutableStateOf(categoryToEdit?.emoji ?: "⚡") }
    var prefix by rememberSaveable(editKey) { mutableStateOf(categoryToEdit?.defaultPrefix ?: "") }
    var keywordsInput by rememberSaveable(editKey) { mutableStateOf(categoryToEdit?.keywords?.joinToString(", ") ?: "") }
    var prefixEditedManually by rememberSaveable(editKey) { mutableStateOf(categoryToEdit != null) }
    var nameTouched by rememberSaveable(editKey) { mutableStateOf(false) }
    var nameError by rememberSaveable(editKey) { mutableStateOf<String?>(null) }
    var nameHadFocus by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val submitGuard = remember { SubmitIdempotencyGuard() }
    val shakeOffset = remember { Animatable(0f) }
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }

    val nameFocusRequester = remember { FocusRequester() }
    val prefixFocusRequester = remember { FocusRequester() }
    val keywordsFocusRequester = remember { FocusRequester() }

    val saveInteraction = remember { MutableInteractionSource() }
    val cancelInteraction = remember { MutableInteractionSource() }

    val isEditing = categoryToEdit != null

    fun submitForm() {
        if (isSubmitting) return
        val validation = UiFormValidators.validateCategoryForm(name)
        if (validation.hasErrors) {
            nameTouched = true
            nameError = validation.nameError
            haptic.performHapticFeedback(HapticFeedbackType.Reject)
            coroutineScope.launch {
                PeritoMotionTokens.triggerErrorShake(shakeOffset, animationsEnabled)
            }
            return
        }
        val guardKey = "category_save_${editKey ?: "new"}"
        if (!submitGuard.tryAcquireWithCooldown(guardKey, 600L)) {
            return
        }
        isSubmitting = true
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        val kws = keywordsInput.split(",")
            .map { it.trim().lowercase(Locale.ITALIAN) }
            .filter { it.isNotBlank() }
        onSave(
            name.trim(),
            emoji.trim().ifBlank { "📌" },
            prefix.trim().ifBlank { name.trim() },
            kws
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = PeritoMotionTokens.modalEnter(animationsEnabled),
            exit = PeritoMotionTokens.modalExit(animationsEnabled)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 520.dp)
                    .imePadding()
                    .padding(vertical = AppSpacing.Medium)
                    .graphicsLayer { translationX = shakeOffset.value }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(AppSpacing.Medium),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.Default)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                    ) {
                        Text(text = if (emoji.isNotBlank()) emoji else "🏷️", fontSize = 22.sp)
                        Text(
                            text = if (isEditing) "Modifica Categoria" else "Nuova Categoria",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = if (isEditing) {
                            "Personalizza il nome, l’icona, il prefisso di default e le parole chiave usate dall’IA per riconoscere questa categoria nei messaggi vocali e scritti."
                        } else {
                            "Crea una nuova categoria per la tua agenda. L’assistente IA la userà automaticamente per categorizzare e formattare gli appuntamenti quando riconosce le parole chiave."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.labelTertiary
                    )

                    // Row: Emoji + Nome
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                    ) {
                        OutlinedTextField(
                            value = emoji,
                            onValueChange = { emoji = it.take(4) },
                            label = { Text("Icona") },
                            modifier = Modifier.weight(0.28f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(
                                onNext = { nameFocusRequester.requestFocus() }
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )

                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                if (nameTouched || nameError != null) {
                                    nameError = UiFormValidators.validateCategoryForm(it).nameError
                                }
                                if (!isEditing && !prefixEditedManually) {
                                    prefix = it
                                }
                            },
                            label = { Text("Nome Categoria *") },
                            placeholder = { Text("es. Sanatoria, APE") },
                            isError = nameError != null,
                            supportingText = nameError?.let { err ->
                                { Text(text = err, color = MaterialTheme.colorScheme.error) }
                            },
                            modifier = Modifier
                                .weight(0.72f)
                                .focusRequester(nameFocusRequester)
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) {
                                        nameHadFocus = true
                                    } else if (nameHadFocus) {
                                        nameTouched = true
                                        nameError = UiFormValidators.validateCategoryForm(name).nameError
                                    }
                                },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { prefixFocusRequester.requestFocus() }
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }

                    // Prefisso Titolo Predefinito
                    OutlinedTextField(
                        value = prefix,
                        onValueChange = {
                            prefix = it
                            prefixEditedManually = true
                        },
                        label = { Text("Prefisso Titolo Predefinito") },
                        placeholder = { Text("es. Sopralluogo APE, Pratica Sanatoria") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(prefixFocusRequester),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { keywordsFocusRequester.requestFocus() }
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )

                    // Parole Chiave per IA
                    OutlinedTextField(
                        value = keywordsInput,
                        onValueChange = { keywordsInput = it },
                        label = { Text("Parole Chiave IA (separate da virgola)") },
                        placeholder = { Text("es. ape, energetica, 110, attestato") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(keywordsFocusRequester),
                        minLines = 2,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                submitForm()
                            }
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight, Alignment.End)
                    ) {
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                onDismiss()
                            },
                            interactionSource = cancelInteraction,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .emilPressScale(cancelInteraction)
                        ) {
                            Text("Annulla", color = MaterialTheme.colorScheme.onSurface)
                        }

                        Button(
                            onClick = { submitForm() },
                            enabled = !isSubmitting,
                            interactionSource = saveInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .emilPressScale(saveInteraction)
                        ) {
                            Text(
                                text = if (isEditing) "Salva Modifiche" else "Crea Categoria",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Singola scheda Accordion per configurare il formato di una categoria con Live Preview.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryAccordionCard(
    category: PeritoCategoryDefinition,
    format: CategoryReferenceFormat,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onUpdateFormat: (CategoryReferenceFormat) -> Unit,
    onEditCategory: (() -> Unit)? = null,
    onDeleteCategory: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = LocalPeritoSemanticColors.current
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember(context) { PeritoMotionTokens.areAnimationsEnabled(context) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = if (animationsEnabled) PeritoMotionTokens.snappySpring else snap(),
        label = "chevronRotation"
    )

    val editInteraction = remember { MutableInteractionSource() }
    val deleteInteraction = remember { MutableInteractionSource() }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 2.dp else 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Intestazione Card cliccabile per espandere/collassare
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onToggleExpand()
                    }
                    .padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Emoji / Icona Categoria
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = category.emoji, fontSize = 18.sp)
                }

                Spacer(modifier = Modifier.width(AppSpacing.Tight))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.displayName,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Pillole riassuntive dei campi attivi nello stato compresso (FlowRow: zero overflow al 200% font scale)
                    FlowRow(
                        modifier = Modifier.padding(top = AppSpacing.Micro),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                    ) {
                        if (format.showTime) FormatMiniBadge("🕒 Orario")
                        if (format.showType) FormatMiniBadge("🏷️ Tipo")
                        if (format.showSubject) FormatMiniBadge("👤 Soggetto")
                        if (format.showPlace) FormatMiniBadge("📍 Luogo")
                        if (format.showNotes) FormatMiniBadge("📝 Note")
                        if (!format.showTime && !format.showType && !format.showSubject && !format.showPlace && !format.showNotes) {
                            FormatMiniBadge("Minimo", isMuted = true)
                        }
                    }
                }

                // Icone Azione: Modifica & Elimina (>= 48dp touch target)
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onEditCategory?.invoke()
                    },
                    interactionSource = editInteraction,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .emilPressScale(editInteraction)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Modifica categoria",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (!category.isSystem) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onDeleteCategory?.invoke()
                        },
                        interactionSource = deleteInteraction,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .emilPressScale(deleteInteraction)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Elimina categoria",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Chevron rotante con animazione GPU allineato a 48dp
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Comprimi" else "Espandi",
                        tint = semantic.labelTertiary
                    )
                }
            }

            // Corpo espanso animato con controlli interattivi e anteprima live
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = AppSpacing.Default,
                            end = AppSpacing.Default,
                            top = AppSpacing.Micro,
                            bottom = AppSpacing.Default
                        )
                ) {
                    if (category.keywords.isNotEmpty()) {
                        Text(
                            text = "Parole chiave IA: ${category.keywords.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.labelTertiary
                        )
                        Spacer(modifier = Modifier.height(AppSpacing.Tight))
                    }

                    Text(
                        text = "Elementi da includere nel titolo:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = semantic.labelTertiary
                    )

                    Spacer(modifier = Modifier.height(AppSpacing.Tight))

                    // 5 Chip Interattivi (🕒 Orario, 🏷️ Tipo, 👤 Soggetto, 📍 Luogo, 📝 Note)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                    ) {
                        ToggleFieldChip(
                            label = "🕒 Orario",
                            checked = format.showTime,
                            onToggle = { onUpdateFormat(format.copy(showTime = !format.showTime)) }
                        )
                        ToggleFieldChip(
                            label = "🏷️ Tipo",
                            checked = format.showType,
                            onToggle = { onUpdateFormat(format.copy(showType = !format.showType)) }
                        )
                        ToggleFieldChip(
                            label = "👤 Soggetto / Agenzia",
                            checked = format.showSubject,
                            onToggle = { onUpdateFormat(format.copy(showSubject = !format.showSubject)) }
                        )
                        ToggleFieldChip(
                            label = "📍 Luogo",
                            checked = format.showPlace,
                            onToggle = { onUpdateFormat(format.copy(showPlace = !format.showPlace)) }
                        )
                        ToggleFieldChip(
                            label = "📝 Note",
                            checked = format.showNotes,
                            onToggle = { onUpdateFormat(format.copy(showNotes = !format.showNotes)) }
                        )
                    }

                    Spacer(modifier = Modifier.height(AppSpacing.Default))

                    // Pulsanti di Preset Rapidi in FlowRow (zero overflow al 200% font scale)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                    ) {
                        Text(
                            text = "Preset:",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.labelTertiary,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )

                        PresetButton(label = "Tutti") {
                            onUpdateFormat(
                                format.copy(
                                    showTime = true,
                                    showType = true,
                                    showSubject = true,
                                    showPlace = true,
                                    showNotes = true
                                )
                            )
                        }

                        PresetButton(label = "Standard") {
                            onUpdateFormat(
                                format.copy(
                                    showTime = false,
                                    showType = true,
                                    showSubject = true,
                                    showPlace = true,
                                    showNotes = false
                                )
                            )
                        }

                        PresetButton(label = "Minimale") {
                            onUpdateFormat(
                                format.copy(
                                    showTime = false,
                                    showType = true,
                                    showSubject = true,
                                    showPlace = false,
                                    showNotes = false
                                )
                            )
                        }

                        PresetButton(label = "Solo Soggetto") {
                            onUpdateFormat(
                                format.copy(
                                    showTime = false,
                                    showType = false,
                                    showSubject = true,
                                    showPlace = false,
                                    showNotes = false
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(AppSpacing.Default))

                    // Box Anteprima Live in stile Card Agenda (surfaceContainerHigh dentro card surface)
                    CategoryLivePreviewBox(
                        category = category,
                        format = format
                    )
                }
            }
        }
    }
}

/**
 * Chip cliccabile per attivare/disattivare un elemento informativo.
 */
@Composable
private fun ToggleFieldChip(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val chipShape = RoundedCornerShape(24.dp)

    Surface(
        shape = chipShape,
        color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = if (checked) 1.dp else 0.dp,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .emilPressScale(interactionSource)
            .clip(chipShape)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Checkbox,
                onValueChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onToggle()
                }
            )
            .semantics {
                selected = checked
                stateDescription = if (checked) "Attivo" else "Disattivo"
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro, Alignment.CenterHorizontally)
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Pulsante compatto per applicare un preset veloce di formattazione.
 */
@Composable
private fun PresetButton(
    label: String,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .emilPressScale(interactionSource)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

/**
 * Badge microscopico mostrato nella riga compressa.
 */
@Composable
private fun FormatMiniBadge(
    label: String,
    isMuted: Boolean = false
) {
    val semantic = LocalPeritoSemanticColors.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (isMuted) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        }
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = AppSpacing.Micro, vertical = AppSpacing.Micro),
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (isMuted) semantic.labelTertiary else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

/**
 * Box che mostra l’anteprima in tempo reale identica alla card dell’Agenda Visiva.
 */
@Composable
private fun CategoryLivePreviewBox(
    category: PeritoCategoryDefinition,
    format: CategoryReferenceFormat
) {
    val sampleSubject = when (category.id.lowercase()) {
        "unioncasa" -> "Unioncasa"
        "agenzia_orso" -> "Agenzia Orso"
        "ape" -> "Unioncasa"
        "sopralluogo" -> "Ing. Ferrari"
        "rilievo" -> "Geom. Bianchi"
        "tribunale" -> "Tribunale Civile"
        "comune" -> "Ufficio Tecnico"
        "riunione" -> "Arch. Neri"
        "cliente" -> "Dott. De Luca"
        "personale" -> ""
        else -> "Studio Associato"
    }
    val samplePlace = when (category.id.lowercase()) {
        "unioncasa" -> "Via Roma 14, Monza"
        "agenzia_orso" -> "Via Garibaldi 3, Milano"
        "tribunale" -> "Via Freguglia 1"
        "comune" -> "Piazza Scala 2"
        else -> "Via Dante 10"
    }
    val sampleNotes = when (category.id.lowercase()) {
        "tribunale" -> "Giuramento CTU R.G. 4102/2026"
        "unioncasa" -> "Stima immobile"
        "rilievo" -> "Rilievo scanner laser"
        "ape" -> "APE residenziale cl. E"
        else -> "Verifica fessurazioni"
    }

    val simulatedTitle = format.formatTitle(
        startTimeIso = "2026-10-22T10:30:00",
        categoryType = category.defaultPrefix,
        subject = sampleSubject,
        place = samplePlace,
        notes = sampleNotes
    )

    val semantic = LocalPeritoSemanticColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(AppSpacing.Default)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Anteprima in Agenda:",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            ) {
                Text(
                    text = "${category.emoji} ${category.displayName}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro)
                )
            }
        }

        Spacer(modifier = Modifier.height(AppSpacing.Micro))

        // Headline dell'appuntamento (Riferimento generato dinamicamente)
        Text(
            text = simulatedTitle,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(AppSpacing.Micro))

        // Dettaglio secondario visibile con cifre tabellari sull'orario
        Text(
            text = "📍 $samplePlace • 🕒 10:30 - 11:30",
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = semantic.labelTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
