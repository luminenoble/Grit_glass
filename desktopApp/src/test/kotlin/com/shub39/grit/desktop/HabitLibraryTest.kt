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

import com.shub39.grit.core.habits.Habit
import com.shub39.grit.core.habits.habitDaysFromMask
import com.shub39.grit.core.habits.habitDaysLabel
import com.shub39.grit.core.habits.habitDaysToMask
import com.shub39.grit.core.settings.backup.TaskBackup
import com.shub39.grit.core.sync.lastChange
import com.shub39.grit.core.tasks.Category
import com.shub39.grit.core.tasks.SnapshotTaskRepo
import com.shub39.grit.core.tasks.Task
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class HabitLibraryTest {
    private val monday = LocalDate(2026, 12, 14)

    @Test
    fun habitsAreDueOnTheirDaysUnlessSuspended() {
        val weekdays = Habit(title = "Run", days = listOf(1, 2, 3, 4, 5))
        assertTrue(weekdays.isActiveOn(monday))
        assertFalse(weekdays.isActiveOn(LocalDate(2026, 12, 19))) // Saturday
        assertFalse(weekdays.copy(isSuspended = true).isActiveOn(monday))
        assertEquals("Weekdays", habitDaysLabel(weekdays.days))
        assertEquals("Mon, Wed, Sun", habitDaysLabel(listOf(7, 1, 3)))
        assertEquals(listOf(1, 3, 7), habitDaysFromMask(habitDaysToMask(listOf(7, 1, 3))))
    }

    @Test
    fun doneDaysAreRecordedAndKeptAcrossEdits() = runBlocking {
        val repo = SnapshotTaskRepo()
        val a = repo.upsertHabit(Habit(title = "  Read  "))
        val b = repo.upsertHabit(Habit(title = "Stretch", days = listOf(6, 7)))
        repo.setHabitDone(a, monday, true)
        repo.setHabitDone(a, monday, true) // twice is once
        repo.setHabitDone(a, monday.plusDays(-1), true)
        repo.setHabitDone(a, monday.plusDays(-1), false)

        val read = repo.getHabits().first { it.id == a }
        assertEquals("Read", read.title)
        assertEquals(listOf(monday), read.doneOn)

        // Editing (suspending) keeps the record; a stale record in the edit is ignored.
        repo.upsertHabit(read.copy(isSuspended = true, doneOn = emptyList()))
        assertEquals(listOf(monday), repo.getHabits().first { it.id == a }.doneOn)
        assertTrue(repo.getHabits().first { it.id == a }.isSuspended)

        repo.deleteHabit(a)
        assertEquals(listOf(b), repo.getHabits().map { it.id })
        assertEquals(0, repo.getHabits().single().orderIndex)
    }

    @Test
    fun habitsTravelWithTheLibrary() = runBlocking {
        val repo = SnapshotTaskRepo()
        val id = repo.upsertHabit(Habit(title = "Read"))
        repo.setHabitDone(id, monday, true)
        val backup = repo.exportSnapshot()
        assertEquals(TaskBackup.VERSION, backup.formatVersion)
        assertEquals(backup.habits.single().updatedAt, backup.lastChange())

        val decoded = TaskBackup.decode(TaskBackup.json.encodeToString(backup))
        assertEquals(listOf(monday), decoded.habits.single().doneOn)

        val other = SnapshotTaskRepo()
        other.replaceData(decoded)
        assertEquals(listOf(monday), other.getHabits().single().doneOn)
        // New habits after an import never reuse an imported id.
        assertEquals(id + 1, other.upsertHabit(Habit(title = "Walk")))
    }

    @Test
    fun versionTwoBackupsStillImport() {
        val v2 =
            """
            {"format":"grit_glass","formatVersion":2,"exportedAt":"2026-11-21T08:00:00Z",
             "categories":[{"id":1,"name":"Work","orderIndex":0,"createdAt":"2026-11-01T08:00:00Z","updatedAt":"2026-11-01T08:00:00Z"}],
             "tasks":[]}
            """
        val backup = TaskBackup.decode(v2)
        assertEquals(TaskBackup.VERSION, backup.formatVersion)
        assertTrue(backup.habits.isEmpty())
    }

    @Test
    fun versionThreeHabitsImportWithoutDescriptionOrColour() {
        val v3 =
            """
            {"format":"grit_glass","formatVersion":3,"exportedAt":"2026-12-15T08:00:00Z",
             "categories":[],"tasks":[],
             "habits":[{"id":1,"title":"Read","orderIndex":0,"days":[1,2,3,4,5,6,7],"isSuspended":false,
               "createdAt":"2026-12-01T08:00:00Z","updatedAt":"2026-12-14T08:00:00Z","doneOn":["2026-12-14"]}]}
            """
        val habit = TaskBackup.decode(v3).habits.single()
        assertEquals("", habit.description)
        assertEquals(null, habit.titleColor)
        assertEquals(listOf(monday), habit.doneOn)
    }

    @Test
    fun descriptionAndColourAreKeptAndChecked() = runBlocking {
        val repo = SnapshotTaskRepo()
        val id =
            repo.upsertHabit(
                Habit(title = "Read", description = "  20 pages  ", titleColor = "#336699,#AA3322")
            )
        val saved = repo.getHabits().single()
        assertEquals("20 pages", saved.description)
        assertEquals("#336699,#AA3322", saved.titleColor)
        val decoded = TaskBackup.decode(TaskBackup.json.encodeToString(repo.exportSnapshot()))
        assertEquals(saved, decoded.habits.single())
        try {
            repo.upsertHabit(saved.copy(titleColor = "blue"))
            fail("Saved a malformed colour")
        } catch (_: IllegalArgumentException) {}
        assertEquals("#336699,#AA3322", repo.getHabits().single { it.id == id }.titleColor)
    }

    @Test
    fun habitsKeepTheOrderTheyAreGiven() = runBlocking {
        val repo = SnapshotTaskRepo()
        val a = repo.upsertHabit(Habit(title = "A"))
        val b = repo.upsertHabit(Habit(title = "B"))
        val c = repo.upsertHabit(Habit(title = "C"))
        val untouched = repo.getHabits().first { it.id == b }
        repo.reorderHabits(listOf(c, b, a))
        assertEquals(listOf(c, b, a), repo.getHabits().map { it.id })
        assertEquals(listOf(0, 1, 2), repo.getHabits().map { it.orderIndex })
        // Only the habits that moved count as changed.
        assertEquals(untouched, repo.getHabits().first { it.id == b })
        // An order that leaves one out or names one twice is refused.
        for (bad in listOf(listOf(c, b), listOf(c, b, b))) {
            try {
                repo.reorderHabits(bad)
                fail("Took $bad")
            } catch (_: IllegalArgumentException) {}
        }
        assertEquals(listOf(c, b, a), repo.getHabits().map { it.id })
    }

    @Test
    fun habitsNeedATitleAndADay() = runBlocking {
        val repo = SnapshotTaskRepo()
        for (bad in listOf(Habit(title = " "), Habit(title = "Run", days = emptyList()))) {
            try {
                repo.upsertHabit(bad)
                fail("Saved $bad")
            } catch (_: IllegalArgumentException) {}
        }
        assertTrue(repo.getHabits().isEmpty())
    }

    @Test
    fun clearingCategoriesKeepsHabits() = runBlocking {
        val repo =
            SnapshotTaskRepo(
                TaskBackup(
                    TaskBackup.FORMAT,
                    TaskBackup.VERSION,
                    kotlin.time.Clock.System.now(),
                    listOf(Category(id = 1, name = "Work")),
                    listOf(Task(id = 1, categoryId = 1, title = "t")),
                    listOf(Habit(id = 1, title = "Read")),
                )
            )
        repo.deleteAllCategories()
        assertEquals(1, repo.getHabits().size)
    }

    private fun LocalDate.plusDays(days: Int) = plus(days, DateTimeUnit.DAY)
}
