package com.example.assistenteperitomobile.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.assistenteperitomobile.domain.CalendarEventItem
import com.example.assistenteperitomobile.domain.PeritoCategoryDefinition
import com.example.assistenteperitomobile.domain.resolveEventCategoryVisuals
import com.example.assistenteperitomobile.theme.AppSpacing
import com.example.assistenteperitomobile.theme.LocalPeritoSemanticColors
import com.example.assistenteperitomobile.theme.tabular
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Schermata Agenda Visiva: visualizza i sopralluoghi e le udienze in ordine cronologico
 * con gerarchia luminanza Material 3, promemoria nativi, undo eliminazione e avvio Google Maps.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgendaVisivaScreen(
    uiState: PeritoUiState,
    viewModel: PeritoViewModel,
    onRequestCalendarPerm: () -> Unit,
    onDirectVoiceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = LocalPeritoSemanticColors.current
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember(context) { PeritoMotionTokens.areAnimationsEnabled(context) }
    var rescheduleEventId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCalendarAccountDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.hasCalendarPermission) {
        if (!uiState.hasCalendarPermission) {
            showCalendarAccountDialog = false
        }
    }

    val eventToReschedule = remember(
        rescheduleEventId,
        uiState.todayEvents,
        uiState.tomorrowEvents,
        uiState.upcomingEvents
    ) {
        rescheduleEventId?.let { targetId ->
            uiState.todayEvents.firstOrNull { it.id == targetId }
                ?: uiState.tomorrowEvents.firstOrNull { it.id == targetId }
                ?: uiState.upcomingEvents.firstOrNull { it.id == targetId }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshAllData()
    }

    val today = remember(uiState.todayEvents, uiState.tomorrowEvents, uiState.upcomingEvents) { LocalDate.now() }
    val dayAfterTomorrow = remember(today) { today.plusDays(2) }
    val endOfWeek = remember(today) {
        today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
    }

    // Giorni rimanenti della settimana corrente (da dopodomani fino a domenica corrente)
    val remainingWeekDays = remember(today, endOfWeek) {
        val list = mutableListOf<LocalDate>()
        var d = dayAfterTomorrow
        while (!d.isAfter(endOfWeek)) {
            list.add(d)
            d = d.plusDays(1)
        }
        list
    }
    val remainingWeekDaysIso = remember(remainingWeekDays) {
        remainingWeekDays.map { it.toString() }.toSet()
    }

    // Settimana successiva (da Lunedì a Domenica della prossima settimana)
    val nextWeekStart = remember(endOfWeek) { endOfWeek.plusDays(1) }
    val nextWeekEnd = remember(nextWeekStart) { nextWeekStart.plusDays(6) }
    val nextWeekStartIso = remember(nextWeekStart) { nextWeekStart.toString() }
    val nextWeekEndIso = remember(nextWeekEnd) { nextWeekEnd.toString() }

    val dayFormatter = remember {
        DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)
    }
    val nextWeekRangeLabel = remember(nextWeekStart, nextWeekEnd) {
        val f = DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)
        "Da ${f.format(nextWeekStart)} a ${f.format(nextWeekEnd)}"
    }

    val otherEvents = remember(uiState.upcomingEvents, uiState.todayEvents, uiState.tomorrowEvents) {
        uiState.upcomingEvents.filter { ev ->
            !uiState.todayEvents.any { it.id == ev.id } && !uiState.tomorrowEvents.any { it.id == ev.id }
        }
    }

    val currentWeekEvents = remember(otherEvents, remainingWeekDaysIso) {
        otherEvents.filter { it.startIso.take(10) in remainingWeekDaysIso }
    }

    val nextWeekEvents = remember(otherEvents, nextWeekStartIso, nextWeekEndIso) {
        otherEvents.filter {
            val d = it.startIso.take(10)
            d >= nextWeekStartIso && d <= nextWeekEndIso
        }
    }

    val laterEvents = remember(otherEvents, nextWeekEndIso) {
        otherEvents.filter { it.startIso.take(10) > nextWeekEndIso }
    }

    var lastPendingUndoTitle by remember { mutableStateOf("") }
    LaunchedEffect(uiState.pendingUndoEvent) {
        uiState.pendingUndoEvent?.let { lastPendingUndoTitle = it.titolo }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header separato tramite luminanza surfaceContainerLow (senza BorderStroke)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                        ) {
                            Text(
                                text = "Agenda Sopralluoghi",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val todayCount = uiState.todayEvents.size
                            Text(
                                text = when (todayCount) {
                                    0 -> "Nessun sopralluogo per oggi"
                                    1 -> "1 sopralluogo in programma oggi"
                                    else -> "$todayCount sopralluoghi in programma oggi"
                                },
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = if (todayCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (todayCount > 0) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                        ) {
                            val coroutineScope = rememberCoroutineScope()
                            val refreshRotation = remember { Animatable(0f) }
                            val refreshInteraction = remember { MutableInteractionSource() }
                            val voiceInteraction = remember { MutableInteractionSource() }

                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    coroutineScope.launch {
                                        refreshRotation.animateTo(
                                            targetValue = refreshRotation.value + 360f,
                                            animationSpec = if (animationsEnabled) {
                                                tween(
                                                    durationMillis = 480,
                                                    easing = FastOutSlowInEasing
                                                )
                                            } else {
                                                snap()
                                            }
                                        )
                                    }
                                    viewModel.refreshAllData()
                                },
                                interactionSource = refreshInteraction,
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .size(48.dp)
                                    .emilPressScale(refreshInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Aggiorna Agenda",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer { rotationZ = refreshRotation.value }
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    onDirectVoiceClick()
                                },
                                interactionSource = voiceInteraction,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .emilPressScale(voiceInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(AppSpacing.Tight))
                                Text(
                                    text = "Detta Impegno",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(AppSpacing.Tight))

                    if (!uiState.hasCalendarPermission) {
                        val permActionInteraction = remember { MutableInteractionSource() }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semantic.warningSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = semantic.onWarningSoft,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (!uiState.hasNativeCalendarPermission) {
                                            "Permessi mancanti. Salvataggio locale."
                                        } else {
                                            "Calendario scollegato. Salvataggio locale."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.onWarningSoft
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                        if (!uiState.hasNativeCalendarPermission) {
                                            onRequestCalendarPerm()
                                        } else {
                                            viewModel.connectCalendar()
                                        }
                                    },
                                    interactionSource = permActionInteraction,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .emilPressScale(permActionInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                                ) {
                                    Text(
                                        text = if (!uiState.hasNativeCalendarPermission) "Attiva" else "Collega",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = semantic.onWarningSoft,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else {
                        val accountInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                rescheduleEventId = null
                                showCalendarAccountDialog = true
                            },
                            interactionSource = accountInteraction,
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .emilPressScale(accountInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FilterList,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Account:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val accountLabel = remember(uiState.aiConfig.selectedCalendarName, uiState.aiConfig.selectedCalendarAccount) {
                                        val name = uiState.aiConfig.selectedCalendarName
                                        val acc = uiState.aiConfig.selectedCalendarAccount
                                        when {
                                            name == null -> "Tutti gli account"
                                            acc.isNullOrBlank() || acc.equals(name, ignoreCase = true) -> name
                                            else -> "$name ($acc)"
                                        }
                                    }
                                    Text(
                                        text = accountLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                Text(
                                    text = "Cambia ▾",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            val allAgendaEmpty = uiState.todayEvents.isEmpty() &&
                uiState.tomorrowEvents.isEmpty() &&
                currentWeekEvents.isEmpty() &&
                nextWeekEvents.isEmpty() &&
                laterEvents.isEmpty()

            if (allAgendaEmpty) {
                PeritoEmptyErrorState(
                    icon = Icons.Default.CalendarMonth,
                    title = "Agenda libera",
                    subtitle = "Nessun sopralluogo o udienza in programma.",
                    actionLabel = "Detta Impegno",
                    onAction = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onDirectVoiceClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                val bottomContentPadding = if (uiState.pendingUndoEvent != null) {
                    AppSpacing.Macro + AppSpacing.Medium
                } else {
                    AppSpacing.Default
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = AppSpacing.Default,
                        top = AppSpacing.Default,
                        end = AppSpacing.Default,
                        bottom = bottomContentPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.Default)
                ) {
                    // Sezione OGGI
                    item(key = "header_today") {
                        SectionHeaderBadge(
                            title = "OGGI",
                            count = uiState.todayEvents.size,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                        )
                    }

                    if (uiState.todayEvents.isEmpty()) {
                        item(key = "empty_today") {
                            EmptyEventPlaceholder(
                                message = "Nessun impegno o sopralluogo fissato per oggi.",
                                modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                            )
                        }
                    } else {
                        items(uiState.todayEvents, key = { "today_${it.id}" }) { ev ->
                            AgendaEventCard(
                                event = ev,
                                isToday = true,
                                onOpenMap = {
                                    viewModel.calendarRepo.launchGoogleMaps(context, ev.luogo)
                                },
                                onReschedule = { rescheduleEventId = ev.id },
                                onDelete = { viewModel.deleteCalendarEvent(ev) },
                                formattedTitle = viewModel.formatEventReference(ev),
                                categories = uiState.aiConfig.categories,
                                modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                            )
                        }
                    }

                    // Sezione DOMANI
                    item(key = "header_tomorrow") {
                        SectionHeaderBadge(
                            title = "DOMANI",
                            count = uiState.tomorrowEvents.size,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                        )
                    }

                    if (uiState.tomorrowEvents.isEmpty()) {
                        item(key = "empty_tomorrow") {
                            EmptyEventPlaceholder(
                                message = "Nessun sopralluogo programmato per domani.",
                                modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                            )
                        }
                    } else {
                        items(uiState.tomorrowEvents, key = { "tomorrow_${it.id}" }) { ev ->
                            AgendaEventCard(
                                event = ev,
                                isToday = false,
                                onOpenMap = {
                                    viewModel.calendarRepo.launchGoogleMaps(context, ev.luogo)
                                },
                                onReschedule = { rescheduleEventId = ev.id },
                                onDelete = { viewModel.deleteCalendarEvent(ev) },
                                formattedTitle = viewModel.formatEventReference(ev),
                                categories = uiState.aiConfig.categories,
                                modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                            )
                        }
                    }

                    // Sezione QUESTA SETTIMANA • GIORNI RIMANENTI
                    if (remainingWeekDays.isNotEmpty()) {
                        item(key = "header_this_week") {
                            SectionHeaderBadge(
                                title = "QUESTA SETTIMANA • GIORNI RIMANENTI",
                                count = currentWeekEvents.size,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                            )
                        }

                        remainingWeekDays.forEach { day ->
                            val dayIso = day.toString()
                            val dayLabel = dayFormatter.format(day).replaceFirstChar { it.uppercase(Locale.ITALIAN) }
                            val dayEvents = currentWeekEvents.filter { it.startIso.take(10) == dayIso }

                            item(key = "day_header_$dayIso") {
                                DaySubHeaderBadge(
                                    dayLabel = dayLabel,
                                    eventCount = dayEvents.size,
                                    modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                                )
                            }

                            if (dayEvents.isEmpty()) {
                                item(key = "day_empty_$dayIso") {
                                    EmptyDaySlotPlaceholder(
                                        dayName = dayLabel,
                                        modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                                    )
                                }
                            } else {
                                items(dayEvents, key = { "week_${dayIso}_${it.id}" }) { ev ->
                                    AgendaEventCard(
                                        event = ev,
                                        isToday = false,
                                        onOpenMap = {
                                            viewModel.calendarRepo.launchGoogleMaps(context, ev.luogo)
                                        },
                                        onReschedule = { rescheduleEventId = ev.id },
                                        onDelete = { viewModel.deleteCalendarEvent(ev) },
                                        formattedTitle = viewModel.formatEventReference(ev),
                                        categories = uiState.aiConfig.categories,
                                        modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                                    )
                                }
                            }
                        }
                    }

                    // Sezione SETTIMANA SUCCESSIVA
                    item(key = "header_next_week") {
                        Column(
                            modifier = (if (animationsEnabled) Modifier.animateItem() else Modifier)
                                .padding(top = AppSpacing.Micro),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                        ) {
                            SectionHeaderBadge(
                                title = "SETTIMANA SUCCESSIVA",
                                count = nextWeekEvents.size,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "$nextWeekRangeLabel • Tocca per espandere i dettagli",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (nextWeekEvents.isEmpty()) {
                        item(key = "empty_next_week") {
                            EmptyEventPlaceholder(
                                message = "Nessun sopralluogo programmato per la settimana successiva ($nextWeekRangeLabel).",
                                modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                            )
                        }
                    } else {
                        items(nextWeekEvents, key = { "next_week_${it.id}" }) { ev ->
                            NextWeekExpandableEventCard(
                                event = ev,
                                onOpenMap = {
                                    viewModel.calendarRepo.launchGoogleMaps(context, ev.luogo)
                                },
                                onReschedule = { rescheduleEventId = ev.id },
                                onDelete = { viewModel.deleteCalendarEvent(ev) },
                                formattedTitle = viewModel.formatEventReference(ev),
                                categories = uiState.aiConfig.categories,
                                modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                            )
                        }
                    }

                    // Impegni oltre la settimana successiva
                    if (laterEvents.isNotEmpty()) {
                        item(key = "header_later") {
                            SectionHeaderBadge(
                                title = "SUCCESSIVI • OLTRE LA SETTIMANA SUCCESSIVA",
                                count = laterEvents.size,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                            )
                        }

                        items(laterEvents, key = { "later_${it.id}" }) { ev ->
                            AgendaEventCard(
                                event = ev,
                                isToday = false,
                                onOpenMap = {
                                    viewModel.calendarRepo.launchGoogleMaps(context, ev.luogo)
                                },
                                onReschedule = { rescheduleEventId = ev.id },
                                onDelete = { viewModel.deleteCalendarEvent(ev) },
                                formattedTitle = viewModel.formatEventReference(ev),
                                categories = uiState.aiConfig.categories,
                                modifier = if (animationsEnabled) Modifier.animateItem() else Modifier
                            )
                        }
                    }
                }
            }
        }

        // Banner Undo animato per eliminazione evento
        AnimatedVisibility(
            visible = uiState.pendingUndoEvent != null,
            enter = PeritoMotionTokens.modalEnter(animationsEnabled),
            exit = PeritoMotionTokens.modalExit(animationsEnabled),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(AppSpacing.Default)
        ) {
            val undoTitle = uiState.pendingUndoEvent?.titolo ?: lastPendingUndoTitle
            val undoInteraction = remember { MutableInteractionSource() }
            val dismissInteraction = remember { MutableInteractionSource() }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shadowElevation = AppSpacing.Tight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = AppSpacing.Default, end = AppSpacing.Tight, top = AppSpacing.Tight, bottom = AppSpacing.Tight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Impegno rimosso: $undoTitle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            viewModel.undoDeleteCalendarEvent()
                        },
                        interactionSource = undoInteraction,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .emilPressScale(undoInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                    ) {
                        Text(
                            text = "Annulla",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            viewModel.dismissPendingUndoEvent()
                        },
                        interactionSource = dismissInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .emilPressScale(dismissInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Chiudi avviso annulla",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showCalendarAccountDialog && uiState.hasCalendarPermission && eventToReschedule == null) {
        SelectCalendarAccountDialog(
            availableCalendars = uiState.availableCalendars,
            selectedCalendarId = uiState.aiConfig.selectedCalendarId,
            onSelectCalendar = { viewModel.selectSystemCalendar(it) },
            onDismiss = { showCalendarAccountDialog = false }
        )
    }

    eventToReschedule?.let { ev ->
        RescheduleAppointmentDialog(
            event = ev,
            availableCategories = uiState.aiConfig.categories,
            onDismiss = { rescheduleEventId = null },
            onConfirm = { newTitle, newCategory, newStartIso, newEndIso, newNotes ->
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                viewModel.updateCalendarEvent(
                    event = ev,
                    newTitle = newTitle,
                    newCategory = newCategory,
                    newStartIso = newStartIso,
                    newEndIso = newEndIso,
                    newNotes = newNotes,
                    notifyInChat = true
                )
                rescheduleEventId = null
            }
        )
    }
}

@Composable
fun SectionHeaderBadge(
    title: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val semantic = LocalPeritoSemanticColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
        modifier = modifier.padding(vertical = AppSpacing.Micro)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            ),
            color = color
        )
        Surface(
            shape = CircleShape,
            color = if (color == MaterialTheme.colorScheme.primary) semantic.brandSoft else color.copy(alpha = 0.14f),
            modifier = Modifier.defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro)
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
        }
    }
}

/**
 * Card compatta ed espandibile per gli appuntamenti della settimana successiva.
 * - Default: compresso, mostra orario, giorno, categoria e titolo sintetico (max 2 righe).
 * - Al tap: espansione animata con `AnimatedVisibility` + rotazione chevron su `graphicsLayer`,
 *   rivelando cliente, note, indirizzo completo, Google Maps e azioni Modifica/Elimina.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NextWeekExpandableEventCard(
    event: CalendarEventItem,
    onOpenMap: () -> Unit,
    onReschedule: () -> Unit,
    onDelete: () -> Unit,
    formattedTitle: String? = null,
    categories: List<PeritoCategoryDefinition> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = LocalPeritoSemanticColors.current
    val animationsEnabled = remember(context) { PeritoMotionTokens.areAnimationsEnabled(context) }
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = if (animationsEnabled) PeritoMotionTokens.snappySpring else snap(),
        label = "next_week_chevron_rot"
    )

    val startTime = event.startIso.drop(11).take(5)
    val endTime = event.endIso.drop(11).take(5)
    val dateIso = event.startIso.take(10)
    val dateLabel = remember(dateIso) {
        runCatching {
            val d = LocalDate.parse(dateIso)
            d.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ITALIAN))
                .replaceFirstChar { it.uppercase(Locale.ITALIAN) }
        }.getOrDefault(dateIso)
    }

    val (catEmoji, catName) = remember(event.categoria, event.titolo, categories) {
        resolveEventCategoryVisuals(event.categoria, event.titolo, categories)
    }

    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            isExpanded = !isExpanded
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = if (isExpanded) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .emilPressScale(interactionSource, pressedScale = PeritoMotionTokens.PRESS_SCALE)
            .animateContentSize(
                animationSpec = if (animationsEnabled) PeritoMotionTokens.contentSizeSpring else snap()
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.Default)
        ) {
            // RIGA PRINCIPALE (Sintetica - Sempre Visibile)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(32.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(4.dp)
                        )
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isExpanded) {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            Text(
                                text = "$dateLabel • $startTime-$endTime",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semantic.brandSoft
                        ) {
                            Text(
                                text = "$catEmoji $catName",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro)
                            )
                        }
                    }

                    Text(
                        text = formattedTitle ?: event.titolo,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Chevron rotante senza reflow di layout (GPU graphicsLayer)
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Comprimi dettagli" else "Espandi tutti i dettagli",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // DETTAGLI COMPLETI (AnimatedVisibility)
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
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(AppSpacing.Default))

                    val hasCliente = event.cliente.isNotBlank() &&
                        event.cliente != "Cliente" &&
                        !event.cliente.equals(event.titolo, ignoreCase = true) &&
                        !event.cliente.equals(event.categoria, ignoreCase = true)
                    val hasNote = event.note.isNotBlank()

                    if (hasCliente || hasNote) {
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)) {
                            if (hasCliente) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Cliente: ${event.cliente}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (hasNote) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = event.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(AppSpacing.Default))
                    }

                    // Indirizzo e Google Maps
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = event.luogo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (event.luogo.isNotBlank() && event.luogo != "Da definire") {
                            val mapsInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    onOpenMap()
                                },
                                interactionSource = mapsInteraction,
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .emilPressScale(mapsInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Map,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Google Maps",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(AppSpacing.Default))

                    // Pulsanti Azione Modifica ed Elimina
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val editInteraction = remember { MutableInteractionSource() }
                        val deleteInteraction = remember { MutableInteractionSource() }

                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                onReschedule()
                            },
                            interactionSource = editInteraction,
                            contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .emilPressScale(editInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(AppSpacing.Micro))
                            Text(
                                text = "Modifica",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(Modifier.width(AppSpacing.Tight))

                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Reject)
                                onDelete()
                            },
                            interactionSource = deleteInteraction,
                            contentPadding = PaddingValues(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .emilPressScale(deleteInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(AppSpacing.Micro))
                            Text(
                                text = "Elimina",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgendaEventCard(
    event: CalendarEventItem,
    isToday: Boolean,
    onOpenMap: () -> Unit,
    onReschedule: () -> Unit,
    onDelete: () -> Unit,
    formattedTitle: String? = null,
    categories: List<PeritoCategoryDefinition> = emptyList(),
    modifier: Modifier = Modifier
) {
    val semantic = LocalPeritoSemanticColors.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val startTime = event.startIso.drop(11).take(5)
    val endTime = event.endIso.drop(11).take(5)
    val dateLabel = event.startIso.take(10)

    val (catEmoji, catName) = remember(event.categoria, event.titolo, categories) {
        resolveEventCategoryVisuals(event.categoria, event.titolo, categories)
    }

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            onReschedule()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = if (isToday) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .emilPressScale(interactionSource, pressedScale = PeritoMotionTokens.PRESS_SCALE)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.Default),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(48.dp)
                    .background(
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(4.dp)
                    )
            )

            Spacer(Modifier.width(AppSpacing.Tight))

            Column(modifier = Modifier.weight(1f)) {
                // GRUPPO 1: Orario + Azioni + Categoria + Titolo (spazi interni 4-8dp)
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Micro)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlowRow(
                            modifier = Modifier.weight(1f, fill = false),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.Micro),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "$startTime - $endTime",
                                    style = MaterialTheme.typography.titleMedium.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (!isToday) {
                                Text(
                                    text = "($dateLabel)",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                        ) {
                            val editInteraction = remember { MutableInteractionSource() }
                            val deleteInteraction = remember { MutableInteractionSource() }

                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    onReschedule()
                                },
                                interactionSource = editInteraction,
                                modifier = Modifier
                                    .size(48.dp)
                                    .emilPressScale(editInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Modifica orario",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Reject)
                                    onDelete()
                                },
                                interactionSource = deleteInteraction,
                                modifier = Modifier
                                    .size(48.dp)
                                    .emilPressScale(deleteInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Rimuovi appuntamento",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = semantic.brandSoft
                    ) {
                        Text(
                            text = "$catEmoji $catName",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro)
                        )
                    }

                    Text(
                        text = formattedTitle ?: event.titolo,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // GRUPPO 2: Metadata (Cliente + Note) separato >= 2x (16dp)
                val hasCliente = event.cliente.isNotBlank() &&
                    event.cliente != "Cliente" &&
                    !event.cliente.equals(event.titolo, ignoreCase = true) &&
                    !event.cliente.equals(event.categoria, ignoreCase = true)
                val hasNote = event.note.isNotBlank()

                if (hasCliente || hasNote) {
                    Spacer(Modifier.height(AppSpacing.Default))
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Micro)) {
                        if (hasCliente) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = event.cliente,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (hasNote) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = event.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // GRUPPO 3: Luogo, Google Maps e Promemoria (separazione >= 2x = 16dp)
                Spacer(Modifier.height(AppSpacing.Default))

                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.Tight),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = event.luogo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (event.luogo.isNotBlank() && event.luogo != "Da definire") {
                            val mapsInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    onOpenMap()
                                },
                                interactionSource = mapsInteraction,
                                shape = RoundedCornerShape(8.dp),
                                color = if (isToday) {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .emilPressScale(mapsInteraction, pressedScale = PeritoMotionTokens.PRESS_SCALE)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Map,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Google Maps",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Micro)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = semantic.success,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Promemoria automatici attivi (24h, 1h, 30m prima)",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = semantic.success
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DaySubHeaderBadge(
    dayLabel: String,
    eventCount: Int,
    modifier: Modifier = Modifier
) {
    val semantic = LocalPeritoSemanticColors.current
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = AppSpacing.Tight, bottom = AppSpacing.Micro),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.Micro),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
        ) {
            Icon(
                imageVector = Icons.Default.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = dayLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (eventCount > 0) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = semantic.brandSoft
            ) {
                Text(
                    text = if (eventCount == 1) "1 sopralluogo" else "$eventCount sopralluoghi",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = AppSpacing.Tight, vertical = AppSpacing.Micro)
                )
            }
        } else {
            Text(
                text = "Libero",
                style = MaterialTheme.typography.labelSmall,
                color = semantic.labelTertiary
            )
        }
    }
}

@Composable
fun EmptyDaySlotPlaceholder(
    dayName: String,
    modifier: Modifier = Modifier
) {
    val semantic = LocalPeritoSemanticColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.Default, vertical = AppSpacing.Tight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Tight)
        ) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = semantic.labelTertiary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Nessun sopralluogo programmato per $dayName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EmptyEventPlaceholder(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(AppSpacing.Default)
        )
    }
}
