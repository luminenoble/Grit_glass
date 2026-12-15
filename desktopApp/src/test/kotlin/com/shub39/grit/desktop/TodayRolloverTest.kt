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
package com.shub39.grit.desktop

import com.shub39.grit.core.settings.backup.TaskBackup
import com.shub39.grit.core.tasks.Category
import com.shub39.grit.core.tasks.SnapshotTaskRepo
import com.shub39.grit.core.tasks.Task
import com.shub39.grit.core.tasks.WallThresholds
import com.shub39.grit.core.tasks.dueForToday
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayRolloverTest {
    @Test
    fun clearingTodayKeepsTasksPutThereSinceTheDayBegan() = runBlocking {
        val now = Clock.System.now()
        val dayStart = now - 2.hours
        fun task(id: Long, touched: Instant, today: Boolean) =
            Task(
                id = id,
                categoryId = 1,
                title = "t$id",
                orderIndex = id.toInt() - 1,
                isToday = today,
                createdAt = touched,
                updatedAt = touched,
                lastTouchedAt = touched,
            )
        val repo =
            SnapshotTaskRepo(
                TaskBackup(
                    TaskBackup.FORMAT,
                    TaskBackup.VERSION,
                    now,
                    listOf(Category(id = 1, name = "Work", createdAt = now - 48.hours)),
                    listOf(
                        task(1, now - 30.hours, today = true), // yesterday's pick
                        task(2, now - 1.hours, today = true), // picked today
                        task(3, now - 30.hours, today = false),
                    ),
                )
            )

        repo.clearToday(dayStart)
        // A second run on the same day (interrupted start, synced-in library) changes nothing.
        repo.clearToday(dayStart)

        val tasks = repo.getTasks().associateBy { it.id }
        assertFalse(tasks.getValue(1).isToday)
        assertTrue(tasks.getValue(2).isToday)
        assertFalse(tasks.getValue(3).isToday)
        // Leaving Today is not work on the task.
        assertEquals(now - 30.hours, tasks.getValue(1).lastTouchedAt)
    }

    @Test
    fun dueTasksJoinTodayWithoutCountingAsWork() = runBlocking {
        val now = Clock.System.now()
        val today = LocalDate(2026, 12, 15)
        fun task(id: Long, deadline: LocalDate?, today: Boolean = false, done: Boolean = false) =
            Task(
                id = id,
                categoryId = 1,
                title = "t$id",
                orderIndex = id.toInt() - 1,
                isToday = today,
                deadline = deadline,
                isCompleted = done,
                completedAt = if (done) now - 48.hours else null,
                createdAt = now - 48.hours,
                updatedAt = now - 48.hours,
                lastTouchedAt = now - 48.hours,
            )
        val tasks =
            listOf(
                task(1, LocalDate(2026, 12, 16)), // due tomorrow: within a = 1
                task(2, LocalDate(2026, 12, 10)), // passed
                task(3, LocalDate(2026, 12, 20)), // soon, not due
                task(4, null),
                task(5, LocalDate(2026, 12, 15), done = true),
                task(6, LocalDate(2026, 12, 15), today = true), // already on Today
                task(7, LocalDate(2026, 12, 15)).copy(isSomeday = true),
                task(8, LocalDate(2026, 12, 15)).copy(hiddenUntil = LocalDate(2026, 12, 18)),
            )
        assertEquals(listOf(1L, 2L), dueForToday(tasks, today, WallThresholds()))
        assertEquals(listOf(1L, 2L, 3L), dueForToday(tasks, today, WallThresholds(a = 5, b = 7, c = 30)))

        val repo =
            SnapshotTaskRepo(
                TaskBackup(
                    TaskBackup.FORMAT,
                    TaskBackup.VERSION,
                    now,
                    listOf(Category(id = 1, name = "Work", createdAt = now - 48.hours)),
                    tasks,
                )
            )
        repo.addToToday(listOf(1L, 2L))
        val after = repo.getTasks().associateBy { it.id }
        assertTrue(after.getValue(1).isToday && after.getValue(2).isToday)
        assertFalse(after.getValue(3).isToday)
        assertEquals(now - 48.hours, after.getValue(1).lastTouchedAt)
        // Not work, so the next day's start takes them off again.
        repo.clearToday(now - 1.hours)
        assertFalse(repo.getTasks().first { it.id == 1L }.isToday)
    }
}
