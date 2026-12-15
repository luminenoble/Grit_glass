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
package com.shub39.grit.shared.ui.habit

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.shub39.grit.core.habits.Habit
import com.shub39.grit.core.now
import kotlinx.datetime.LocalDate

@Stable
@Immutable
data class HabitState(
    val habits: List<Habit> = emptyList(),
    /** The day ticks are measured from; refreshed whenever the page is shown. */
    val today: LocalDate = LocalDate.now(),
    val saving: Boolean = false,
    val error: String? = null,
) {
    /** Not suspended, in order; the ones due today come first on the page. */
    val running: List<Habit>
        get() = habits.filter { !it.isSuspended }

    val suspended: List<Habit>
        get() = habits.filter { it.isSuspended }

    /** Due today and not suspended: what the widget lists. */
    val dueToday: List<Habit>
        get() = habits.filter { it.isActiveOn(today) }
}

sealed interface HabitAction {
    /** Creates (id 0) or edits a habit; [onSaved] runs once it is stored. */
    data class Upsert(val habit: Habit, val onSaved: (() -> Unit)? = null) : HabitAction

    data class Delete(val habit: Habit) : HabitAction

    /** Every habit's id in the new order. */
    data class Reorder(val ids: List<Long>) : HabitAction

    data class SetSuspended(val habit: Habit, val suspended: Boolean) : HabitAction

    data class SetDone(val habit: Habit, val day: LocalDate, val done: Boolean) : HabitAction

    data object ClearError : HabitAction
}
