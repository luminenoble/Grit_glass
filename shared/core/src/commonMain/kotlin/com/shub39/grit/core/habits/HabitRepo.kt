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
package com.shub39.grit.core.habits

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * Habits live in the same library as tasks: they are backed up, imported and synced with it
 * ([com.shub39.grit.core.tasks.TaskRepo.exportSnapshot] / `replaceData`).
 */
interface HabitRepo {
    /** Every habit in order, suspended ones included. */
    fun getHabitsFlow(): Flow<List<Habit>>

    suspend fun getHabits(): List<Habit>

    /** Creates (id 0, appended) or edits a habit. Its record ([Habit.doneOn]) is kept as stored. */
    suspend fun upsertHabit(habit: Habit): Long

    suspend fun deleteHabit(id: Long)

    /** Puts every habit in the order of [ids], which must name each habit once. */
    suspend fun reorderHabits(ids: List<Long>)

    /** Records [day] as done or not done for the habit. */
    suspend fun setHabitDone(id: Long, day: LocalDate, done: Boolean)
}
