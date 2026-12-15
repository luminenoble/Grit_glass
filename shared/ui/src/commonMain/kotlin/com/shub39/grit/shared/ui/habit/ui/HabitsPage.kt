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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shub39.grit.core.habits.Habit
import com.shub39.grit.core.habits.habitDaysLabel
import com.shub39.grit.shared.ui.LocalWindowSizeClass
import com.shub39.grit.shared.ui.components.ExpressiveSwitch
import com.shub39.grit.shared.ui.components.GritDialog
import com.shub39.grit.shared.ui.components.PageFill
import com.shub39.grit.shared.ui.components.glass.GlassAlertDialog
import com.shub39.grit.shared.ui.components.glass.GlassButton
import com.shub39.grit.shared.ui.components.glass.GlassButtonStyle
import com.shub39.grit.shared.ui.components.glass.GlassFab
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
import com.shub39.grit.shared.ui.theme.rememberGlassBackdrop
import com.shub39.grit.shared.ui.theme.withoutFontPadding
import grit.shared.ui.generated.resources.Res
import grit.shared.ui.generated.resources.add
import grit.shared.ui.generated.resources.check
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.vectorResource

private val DayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

/**
 * The Habit tab (docs/项目概览.md §3): every habit with the last seven days ticked or not, today's
 * column last. Tapping a day records it as done or takes the tick back; tapping a habit edits it.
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

    Column(
        modifier =
            Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .glassSource(backdrop),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HabitsTopBar(state, scrollBehavior)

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
            group("Today", state.dueToday, state, onAction) { editing = it }
            group(
                "Other days",
                state.running.filter { !it.isDueOn(state.today) },
                state,
                onAction,
            ) {
                editing = it
            }
            group("Suspended", state.suspended, state, onAction) { editing = it }
        }
    }

    AnimatedVisibility(
        visible = editing == null,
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
private fun HabitsTopBar(state: HabitState, scrollBehavior: TopAppBarScrollBehavior) {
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
                    if (due.isEmpty()) "Nothing due today"
                    else "${due.count { it.isDoneOn(state.today) }}/${due.size} done today",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassTokens.SecondaryText,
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
        Text(
            habit.title,
            style = MaterialTheme.typography.titleMedium.withoutFontPadding(),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (suspended) 0.62f else 1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            habitDaysLabel(habit.days) + if (suspended) " · Suspended" else "",
            Modifier.padding(top = 2.dp),
            style = MaterialTheme.typography.labelMedium,
            color = GlassTokens.SecondaryText,
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (back in 6 downTo 0) {
                val day = today.minus(back, DateTimeUnit.DAY)
                DayTick(
                    day = day,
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
                        done -> Modifier.background(GlassTokens.Done, CircleShape)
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
                        tint = Color.White,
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
