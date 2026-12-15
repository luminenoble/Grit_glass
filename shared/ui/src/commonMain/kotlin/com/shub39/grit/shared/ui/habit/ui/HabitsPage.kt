/*
 * Copyright (C) 2026  Shubham Gorai
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.shub39.grit.shared.ui.habit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shub39.grit.core.habits.Habit
import com.shub39.grit.core.habits.habitDaysLabel
import com.shub39.grit.core.toFormattedString
import com.shub39.grit.shared.ui.LocalWindowSizeClass
import com.shub39.grit.shared.ui.components.ExpressiveSwitch
import com.shub39.grit.shared.ui.components.GritDialog
import com.shub39.grit.shared.ui.components.PageFill
import com.shub39.grit.shared.ui.components.TitleColorRow
import com.shub39.grit.shared.ui.components.glass.GlassAlertDialog
import com.shub39.grit.shared.ui.components.glass.GlassButton
import com.shub39.grit.shared.ui.components.glass.GlassButtonStyle
import com.shub39.grit.shared.ui.components.glass.GlassFab
import com.shub39.grit.shared.ui.components.glass.GlassIconButton
import com.shub39.grit.shared.ui.components.groupedItemShape
import com.shub39.grit.shared.ui.habit.HabitAction
import com.shub39.grit.shared.ui.habit.HabitState
import com.shub39.grit.shared.ui.theme.GlassMetrics
import com.shub39.grit.shared.ui.theme.GlassTier
import com.shub39.grit.shared.ui.theme.GlassTokens
import com.shub39.grit.shared.ui.theme.GritRadius
import com.shub39.grit.shared.ui.theme.LocalFloatingBarInset
import com.shub39.grit.shared.ui.theme.flexFontEmphasis
import com.shub39.grit.shared.ui.theme.glassSource
import com.shub39.grit.shared.ui.theme.glassSurface
import com.shub39.grit.shared.ui.theme.parseAccentColor
import com.shub39.grit.shared.ui.theme.withTitleColor
import com.shub39.grit.shared.ui.theme.rememberGlassBackdrop
import com.shub39.grit.shared.ui.theme.withoutFontPadding
import grit.shared.ui.generated.resources.Res
import grit.shared.ui.generated.resources.add
import grit.shared.ui.generated.resources.arrow_back
import grit.shared.ui.generated.resources.arrow_forward
import grit.shared.ui.generated.resources.check
import grit.shared.ui.generated.resources.drag_indicator
import grit.shared.ui.generated.resources.reorder
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.yearMonth
import org.jetbrains.compose.resources.vectorResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private val DayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

/**
 * The Habit tab (docs/项目概览.md §3): every habit with the last seven days ticked or not, today's
 * column last. Tapping a day records it as done or takes the tick back; tapping a habit opens its
 * whole record month by month, from where it is edited. Reorder mode lists every habit in one
 * column to drag into the order the page and the widget use.
 */
@Composable
fun HabitsPage(state: HabitState, onAction: (HabitAction) -> Unit) = PageFill {
    val windowSizeClass = LocalWindowSizeClass.current
    val wide = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    // The add button floats over the list and samples it.
    val backdrop = rememberGlassBackdrop()
    /** The habit in the editor; id 0 is a new one. */
    var editing by remember { mutableStateOf<Habit?>(null) }
    /** The habit whose record is open, read live from [state] so ticks show at once. */
    var viewingId by remember { mutableStateOf<Long?>(null) }
    var reordering by remember { mutableStateOf(false) }
    if (reordering && state.habits.size < 2) reordering = false

    Column(
        modifier =
            Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .glassSource(backdrop),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HabitsTopBar(state, scrollBehavior, reordering) { reordering = it }

        if (reordering) {
            ReorderList(state.habits, onAction)
            return@Column
        }

        LazyColumn(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = 12.dp,
                    top = 8.dp,
                    end = 12.dp,
                    bottom = LocalFloatingBarInset.current + GlassMetrics.Primary + 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (state.habits.isEmpty())
                item {
                    Text(
                        "A habit is something you do again and again. Pick the days it is due; " +
                            "the Habits widget lists it on those days, and every day you tick it " +
                            "off is kept.",
                        Modifier.padding(16.dp),
                        color = GlassTokens.SecondaryText,
                    )
                }
            group("Today", state.dueToday, state, onAction) { viewingId = it.id }
            group(
                "Other days",
                state.running.filter { !it.isDueOn(state.today) },
                state,
                onAction,
            ) {
                viewingId = it.id
            }
            group("Suspended", state.suspended, state, onAction) { viewingId = it.id }
        }
    }

    AnimatedVisibility(
        visible = editing == null && !reordering,
        modifier =
            Modifier.align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp + LocalFloatingBarInset.current)
                .then(if (wide) Modifier.navigationBarsPadding() else Modifier),
        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
    ) {
        GlassFab(
            icon = vectorResource(Res.drawable.add),
            contentDescription = "Add habit",
            onClick = { editing = Habit(title = "") },
            backdrop = backdrop,
            label = if (state.habits.isEmpty() || wide) "Add habit" else null,
        )
    }

    state.habits.firstOrNull { it.id == viewingId }?.let { habit ->
        HabitHistory(
            habit = habit,
            today = state.today,
            onSetDone = { day, done -> onAction(HabitAction.SetDone(habit, day, done)) },
            onEdit = {
                viewingId = null
                editing = habit
            },
            onDismiss = { viewingId = null },
        )
    }

    editing?.let { habit ->
        HabitEditor(
            habit = habit,
            saving = state.saving,
            onDismiss = { editing = null },
            onSave = { onAction(HabitAction.Upsert(it) { editing = null }) },
            onDelete =
                if (habit.id == 0L) null
                else {
                    {
                        onAction(HabitAction.Delete(habit))
                        editing = null
                    }
                },
        )
    }

    state.error?.let { error ->
        GlassAlertDialog(
            onDismissRequest = { onAction(HabitAction.ClearError) },
            title = { Text("Something went wrong") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = { onAction(HabitAction.ClearError) }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun HabitsTopBar(
    state: HabitState,
    scrollBehavior: TopAppBarScrollBehavior,
    reordering: Boolean,
    onReorderToggle: (Boolean) -> Unit,
) {
    Box(Modifier.fillMaxWidth()) {
        // Glass fades in as content scrolls under the bar; at rest the bar is clear.
        Box(
            Modifier.matchParentSize()
                .graphicsLayer { alpha = scrollBehavior.state.overlappedFraction }
                .glassSurface(GlassTier.Regular, RectangleShape, shadow = false)
        )
        LargeFlexibleTopAppBar(
            colors =
                TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            scrollBehavior = scrollBehavior,
            title = { Text("Habits", fontFamily = flexFontEmphasis()) },
            subtitle = {
                val due = state.dueToday
                Text(
                    when {
                        reordering -> "Drag to set the order"
                        due.isEmpty() -> "Nothing due today"
                        else -> "${due.count { it.isDoneOn(state.today) }}/${due.size} done today"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassTokens.SecondaryText,
                )
            },
            actions = {
                if (state.habits.size > 1)
                    GlassIconButton(
                        icon = vectorResource(Res.drawable.reorder),
                        contentDescription = "Reorder",
                        onClick = { onReorderToggle(!reordering) },
                        checked = reordering,
                        modifier = Modifier.padding(end = 12.dp),
                    )
            },
        )
    }
}

private fun LazyListScope.group(
    title: String,
    habits: List<Habit>,
    state: HabitState,
    onAction: (HabitAction) -> Unit,
    onEdit: (Habit) -> Unit,
) {
    if (habits.isEmpty()) return
    item(key = "header $title") {
        Text(
            title,
            Modifier.padding(start = 8.dp, top = 16.dp, bottom = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            color = GlassTokens.SecondaryText,
        )
    }
    itemsIndexed(habits, key = { _, it -> "$title ${it.id}" }) { index, habit ->
        HabitCard(
            habit = habit,
            today = state.today,
            index = index,
            count = habits.size,
            onEdit = { onEdit(habit) },
            onSetDone = { day, done -> onAction(HabitAction.SetDone(habit, day, done)) },
        )
    }
}

/**
 * Paper card in the Task page's style. A suspended habit settles into the deeper beige, loses its
 * shadow and cannot be ticked until it is resumed.
 */
@Composable
private fun HabitCard(
    habit: Habit,
    today: LocalDate,
    index: Int,
    count: Int,
    onEdit: () -> Unit,
    onSetDone: (LocalDate, Boolean) -> Unit,
) {
    val shape = groupedItemShape(index = index, count = count, endRadius = GritRadius.xl)
    val suspended = habit.isSuspended
    val accent = habitAccent(habit)
    Column(
        Modifier.fillMaxWidth()
            .glassSurface(
                GlassTier.Content,
                shape,
                tint = if (suspended) GlassTokens.Settled else null,
                shadow = !suspended,
            )
            .clip(shape)
            .clickable(onClick = onEdit)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        HabitHeading(habit, MaterialTheme.typography.titleMedium.withoutFontPadding())
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (back in 6 downTo 0) {
                val day = today.minus(back, DateTimeUnit.DAY)
                DayTick(
                    day = day,
                    accent = accent,
                    isToday = back == 0,
                    done = habit.isDoneOn(day),
                    due = habit.isDueOn(day),
                    enabled = !suspended,
                    onToggle = { onSetDone(day, it) },
                )
            }
        }
    }
}

/**
 * One day of the week strip: the weekday letter over a circle that is filled when the habit was
 * done, ringed when it was due, and a faint dot otherwise. Any day can be ticked.
 */
@Composable
private fun DayTick(
    day: LocalDate,
    accent: Color,
    isToday: Boolean,
    done: Boolean,
    due: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Column(
        Modifier.clip(DayTickShape)
            .toggleable(
                value = done,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onToggle,
            )
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            DayLetters[day.dayOfWeek.isoDayNumber - 1],
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (isToday) MaterialTheme.colorScheme.onSurface else GlassTokens.SecondaryText,
        )
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.size(30.dp)
                .then(
                    when {
                        done -> Modifier.background(accent, CircleShape)
                        due ->
                            Modifier.border(
                                if (isToday) 2.dp else 1.5.dp,
                                if (isToday) MaterialTheme.colorScheme.onSurface
                                else GlassTokens.SecondaryText.copy(alpha = 0.5f),
                                CircleShape,
                            )
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                done ->
                    Icon(
                        vectorResource(Res.drawable.check),
                        contentDescription = null,
                        tint = onAccent(accent),
                        modifier = Modifier.size(18.dp),
                    )
                !due ->
                    Box(
                        Modifier.size(5.dp)
                            .background(GlassTokens.SecondaryText.copy(alpha = 0.35f), CircleShape)
                    )
            }
        }
    }
}

private val DayTickShape = RoundedCornerShape(GritRadius.sm)

@Composable
private fun HabitEditor(
    habit: Habit,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var title by remember(habit.id) { mutableStateOf(habit.title) }
    var description by remember(habit.id) { mutableStateOf(habit.description) }
    var color by remember(habit.id) { mutableStateOf(habit.titleColor) }
    var days by remember(habit.id) { mutableStateOf(habit.days.toSet()) }
    var suspended by remember(habit.id) { mutableStateOf(habit.isSuspended) }
    var confirmDelete by remember(habit.id) { mutableStateOf(false) }
    val valid = title.isNotBlank() && days.isNotEmpty()

    GritDialog(onDismissRequest = onDismiss) {
        Text(
            if (habit.id == 0L) "New habit" else "Edit habit",
            Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = flexFontEmphasis()),
        )
        // The form scrolls on short screens; the buttons below stay in view.
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                enabled = !saving,
                singleLine = true,
                placeholder = { Text("Habit") },
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                enabled = !saving,
                label = { Text("Description") },
                minLines = 2,
                maxLines = 4,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            TitleColorRow(
                label = "Color",
                value = color,
                default = MaterialTheme.colorScheme.onSurface,
                onChange = { color = it },
                enabled = !saving,
            )
            Text(
                "Due on " + if (days.isEmpty()) "no day yet" else habitDaysLabel(days.toList()),
                Modifier.fillMaxWidth().padding(top = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = GlassTokens.SecondaryText,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (day in 1..7) {
                    val selected = day in days
                    Box(
                        Modifier.size(38.dp)
                            .then(
                                if (selected)
                                    Modifier.glassSurface(
                                        GlassTier.Thin,
                                        CircleShape,
                                        tint = GlassTokens.Raised,
                                        tintAlpha = GlassTokens.RaisedAlpha,
                                    )
                                else Modifier.border(1.dp, GlassTokens.Hairline, CircleShape)
                            )
                            .clip(CircleShape)
                            .toggleable(
                                value = selected,
                                enabled = !saving,
                                role = Role.Checkbox,
                                onValueChange = { days = if (it) days + day else days - day },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            DayLetters[day - 1],
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color =
                                if (selected) MaterialTheme.colorScheme.onSurface
                                else GlassTokens.SecondaryText,
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Suspend", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Off the widget until you turn this off. Its record is kept.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassTokens.SecondaryText,
                    )
                }
                ExpressiveSwitch(checked = suspended, onCheckedChange = { suspended = it })
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onDelete != null)
                GlassButton(
                    onClick = { confirmDelete = true },
                    enabled = !saving,
                    style = GlassButtonStyle.Danger,
                ) {
                    Text("Delete")
                }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDismiss) { Text("Cancel") }
            GlassButton(
                onClick = {
                    onSave(
                        habit.copy(
                            title = title.trim(),
                            description = description.trim(),
                            titleColor = color,
                            days = days.sorted(),
                            isSuspended = suspended,
                        )
                    )
                },
                enabled = valid && !saving,
                style = GlassButtonStyle.Prominent,
            ) {
                Text("Save")
            }
        }
    }

    if (confirmDelete && onDelete != null)
        GlassAlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete “${habit.title}”?") },
            text = { Text("Every day recorded for it is deleted too.") },
            confirmButton = {
                TextButton(onClick = onDelete) { Text("Delete", color = GlassTokens.Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
}

/** Done days are filled with the habit's colour (a gradient's first stop), else the done green. */
private fun habitAccent(habit: Habit): Color = parseAccentColor(habit.titleColor) ?: GlassTokens.Done

/** Check marks and day numbers on an [accent] fill. */
private fun onAccent(accent: Color): Color =
    if (accent.luminance() > 0.55f) Color.Black.copy(alpha = 0.78f) else Color.White

/** Title in the habit's colour, its description, then its days; dimmed while suspended. */
@Composable
private fun HabitHeading(
    habit: Habit,
    titleStyle: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier,
) {
    val suspended = habit.isSuspended
    Column(modifier) {
        Text(
            habit.title,
            style =
                titleStyle.withTitleColor(
                    habit.titleColor,
                    MaterialTheme.colorScheme.onSurface,
                    alpha = if (suspended) 0.62f else 1f,
                ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (habit.description.isNotEmpty())
            Text(
                habit.description,
                Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = GlassTokens.SecondaryText,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        Text(
            habitDaysLabel(habit.days) + if (suspended) " · Suspended" else "",
            Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = GlassTokens.SecondaryText,
        )
    }
}

/**
 * Every habit in its stored order, dragged by the handle or by a long press. The order is saved
 * when a drag ends; the page groups keep it, and so does the widget.
 */
@Composable
private fun ReorderList(habits: List<Habit>, onAction: (HabitAction) -> Unit) {
    val listState = rememberLazyListState()
    var order by remember(habits) { mutableStateOf(habits) }
    val reorderState =
        rememberReorderableLazyListState(listState) { from, to ->
            order = order.toMutableList().apply { add(to.index, removeAt(from.index)) }
        }
    val save = {
        if (order.map { it.id } != habits.map { it.id })
            onAction(HabitAction.Reorder(order.map { it.id }))
    }
    LazyColumn(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
        state = listState,
        contentPadding =
            PaddingValues(
                start = 12.dp,
                top = 8.dp,
                end = 12.dp,
                bottom = LocalFloatingBarInset.current + 24.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        itemsIndexed(order, key = { _, it -> it.id }) { index, habit ->
            ReorderableItem(reorderState, key = habit.id) {
                val shape =
                    groupedItemShape(index = index, count = order.size, endRadius = GritRadius.xl)
                Row(
                    Modifier.fillMaxWidth()
                        .glassSurface(
                            GlassTier.Content,
                            shape,
                            tint = if (habit.isSuspended) GlassTokens.Settled else null,
                            shadow = !habit.isSuspended,
                        )
                        .clip(shape)
                        .longPressDraggableHandle(onDragStopped = { save() })
                        .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HabitHeading(
                        habit,
                        MaterialTheme.typography.titleMedium.withoutFontPadding(),
                        Modifier.weight(1f),
                    )
                    Icon(
                        vectorResource(Res.drawable.drag_indicator),
                        contentDescription = "Drag",
                        modifier =
                            Modifier.draggableHandle(onDragStopped = { save() }).padding(8.dp),
                    )
                }
            }
        }
    }
}

/**
 * A habit's whole record, one month at a time from the month it was created (or first ticked) to
 * this one. Any past day or today can be ticked or unticked, unless the habit is suspended.
 */
@Composable
fun HabitHistory(
    habit: Habit,
    today: LocalDate,
    onSetDone: (LocalDate, Boolean) -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val created = habit.createdAt.toLocalDateTime(TimeZone.currentSystemDefault()).date
    val since = habit.doneOn.minOrNull()
    val first = minOf(created, since ?: created, today).yearMonth
    val last = today.yearMonth
    var month by remember(habit.id) { mutableStateOf(last) }
    val accent = habitAccent(habit)
    val doneDays = remember(habit.doneOn) { habit.doneOn.toSet() }

    GritDialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HabitHeading(
                habit,
                MaterialTheme.typography.headlineSmall.copy(fontFamily = flexFontEmphasis()),
                Modifier.fillMaxWidth(),
            )
            Text(
                when (val total = doneDays.size) {
                    0 -> "Not done yet"
                    1 -> "Done 1 day, on ${since?.toFormattedString()}"
                    else -> "Done $total days since ${since?.toFormattedString()}"
                },
                Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = vectorResource(Res.drawable.arrow_back),
                    contentDescription = "Previous month",
                    onClick = { month = month.minus(1, DateTimeUnit.MONTH) },
                    enabled = month > first,
                )
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(month.toFormattedString(), style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${doneDays.count { it.yearMonth == month }} done",
                        style = MaterialTheme.typography.labelMedium,
                        color = GlassTokens.SecondaryText,
                    )
                }
                GlassIconButton(
                    icon = vectorResource(Res.drawable.arrow_forward),
                    contentDescription = "Next month",
                    onClick = { month = month.plus(1, DateTimeUnit.MONTH) },
                    enabled = month < last,
                )
            }
            MonthGrid(
                month = month,
                habit = habit,
                doneDays = doneDays,
                today = today,
                accent = accent,
                onSetDone = onSetDone,
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDismiss) { Text("Close") }
            GlassButton(onClick = onEdit, style = GlassButtonStyle.Prominent) { Text("Edit") }
        }
    }
}

/**
 * One month as a Monday-first grid. A done day is filled with [accent], a due day is ringed, other
 * days are plain; days after [today] are faint and cannot be ticked.
 */
@Composable
private fun MonthGrid(
    month: YearMonth,
    habit: Habit,
    doneDays: Set<LocalDate>,
    today: LocalDate,
    accent: Color,
    onSetDone: (LocalDate, Boolean) -> Unit,
) {
    val firstDay = month.firstDay
    val lead = firstDay.dayOfWeek.isoDayNumber - 1
    val cells = lead + month.numberOfDays
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            for (letter in DayLetters)
                Text(
                    letter,
                    Modifier.weight(1f).padding(bottom = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassTokens.SecondaryText,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
        }
        for (week in 0 until (cells + 6) / 7) {
            Row(Modifier.fillMaxWidth()) {
                for (column in 0 until 7) {
                    val index = week * 7 + column - lead
                    if (index !in 0 until month.numberOfDays) {
                        Spacer(Modifier.weight(1f))
                        continue
                    }
                    val day = firstDay.plus(index, DateTimeUnit.DAY)
                    val done = day in doneDays
                    val due = habit.isDueOn(day)
                    val future = day > today
                    val isToday = day == today
                    Box(
                        Modifier.weight(1f)
                            .aspectRatio(1f)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .then(
                                when {
                                    done -> Modifier.background(accent, CircleShape)
                                    due && !future ->
                                        Modifier.border(
                                            if (isToday) 2.dp else 1.dp,
                                            if (isToday) MaterialTheme.colorScheme.onSurface
                                            else GlassTokens.SecondaryText.copy(alpha = 0.5f),
                                            CircleShape,
                                        )
                                    isToday ->
                                        Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.onSurface,
                                            CircleShape,
                                        )
                                    else -> Modifier
                                }
                            )
                            .toggleable(
                                value = done,
                                enabled = !future && !habit.isSuspended,
                                role = Role.Checkbox,
                                onValueChange = { onSetDone(day, it) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            day.day.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isToday || done) FontWeight.Bold else FontWeight.Normal,
                            color =
                                when {
                                    done -> onAccent(accent)
                                    future -> GlassTokens.SecondaryText.copy(alpha = 0.4f)
                                    due -> MaterialTheme.colorScheme.onSurface
                                    else -> GlassTokens.SecondaryText
                                },
                        )
                    }
                }
            }
        }
    }
}
