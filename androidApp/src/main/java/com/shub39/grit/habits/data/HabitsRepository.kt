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
package com.shub39.grit.habits.data

import android.content.Context
import android.util.Log
import androidx.room3.withWriteTransaction
import com.shub39.grit.core.habits.Habit
import com.shub39.grit.core.habits.HabitRepo
import com.shub39.grit.core.tasks.validateReorder
import com.shub39.grit.tasks.data.database.HabitLogEntity
import com.shub39.grit.tasks.data.database.TaskDatabase
import com.shub39.grit.tasks.data.toHabit
import com.shub39.grit.tasks.data.toHabitEntity
import com.shub39.grit.widgets.WidgetUpdates
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import org.koin.core.annotation.Single

/** Habits in the task database; export and import go through the tasks repository. */
@Single(binds = [HabitRepo::class])
class HabitsRepository(private val context: Context, private val db: TaskDatabase) : HabitRepo {
    private val habits = db.habitDao()

    override fun getHabitsFlow() = habits.getHabitsFlow().map { hs -> hs.map { it.toHabit() } }

    override suspend fun getHabits() = habits.getHabits().map { it.toHabit() }

    /** Data has committed; a widget that fails to redraw is caught up on its next update. */
    private suspend fun refresh() {
        try {
            WidgetUpdates.habits(context)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("HabitsRepository", "Widget refresh failed", e)
        }
    }

    override suspend fun upsertHabit(habit: Habit): Long {
        val id =
            db.withWriteTransaction {
                val prepared = habit.normalized()
                val old = if (habit.id == 0L) null else habits.getById(habit.id)
                require(habit.id == 0L || old != null) { "The habit was deleted" }
                val now = Clock.System.now()
                val inserted =
                    habits.upsert(
                        prepared
                            .copy(
                                orderIndex = old?.orderIndex ?: habits.orderedIds().size,
                                createdAt = old?.createdAt ?: now,
                                updatedAt = now,
                            )
                            .toHabitEntity()
                    )
                if (old == null) inserted else habit.id
            }
        refresh()
        return id
    }

    override suspend fun deleteHabit(id: Long) {
        db.withWriteTransaction {
            habits.delete(id)
            val now = Clock.System.now()
            habits.orderedIds().forEachIndexed { i, rest -> habits.setOrder(rest, i, now) }
        }
        refresh()
    }

    override suspend fun reorderHabits(ids: List<Long>) {
        db.withWriteTransaction {
            val current = habits.orderedIds()
            validateReorder(current, ids)
            val now = Clock.System.now()
            ids.forEachIndexed { i, id -> if (current[i] != id) habits.setOrder(id, i, now) }
        }
        refresh()
    }

    override suspend fun setHabitDone(id: Long, day: LocalDate, done: Boolean) {
        db.withWriteTransaction {
            requireNotNull(habits.getById(id)) { "The habit was deleted" }
            if (done) habits.upsertLog(HabitLogEntity(id, day.toString()))
            else habits.deleteLog(id, day.toString())
            habits.touch(id, Clock.System.now())
        }
        refresh()
    }
}
