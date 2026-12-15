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

import com.shub39.grit.core.tasks.validateTitleColor
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.serialization.Serializable

/**
 * Something done again and again. It is due on some days of the week ([days]) and every day it
 * was done is recorded ([doneOn]); nothing else is counted. A suspended habit keeps its record
 * but is off the widget until it is resumed. [orderIndex] is the order the user set: the Habit
 * page and the widget list habits in it.
 */
@Serializable
data class Habit(
    val id: Long = 0,
    val title: String,
    val description: String = "",
    /** Same form as a task's title colour: "#RRGGBB" or a comma-separated gradient; null default. */
    val titleColor: String? = null,
    val orderIndex: Int = 0,
    /** ISO day numbers, 1 Monday … 7 Sunday, ascending: the days it is due and on the widget. */
    val days: List<Int> = EveryDay,
    /** Paused without a date: off the widget until resumed. */
    val isSuspended: Boolean = false,
    val createdAt: Instant = Clock.System.now(),
    val updatedAt: Instant = createdAt,
    /** Every day it was done, oldest first. Set through [HabitRepo.setHabitDone]. */
    val doneOn: List<LocalDate> = emptyList(),
) {
    fun isDueOn(day: LocalDate): Boolean = day.dayOfWeek.isoDayNumber in days

    /** Due on [day] and not suspended: listed on the widget that day. */
    fun isActiveOn(day: LocalDate): Boolean = !isSuspended && isDueOn(day)

    fun isDoneOn(day: LocalDate): Boolean = day in doneOn

    /**
     * Trimmed title and description, days and record sorted without repeats; fails on what may not
     * be stored.
     */
    fun normalized(): Habit {
        require(title.isNotBlank()) { "A habit has no title" }
        require(days.isNotEmpty() && days.all { it in 1..7 }) { "A habit needs at least one day" }
        validateTitleColor(titleColor)
        return copy(
            title = title.trim(),
            description = description.trim(),
            days = days.distinct().sorted(),
            doneOn = doneOn.distinct().sorted(),
        )
    }

    companion object {
        val EveryDay = (1..7).toList()
    }
}

/** [Habit.days] as a bit mask, bit 0 Monday … bit 6 Sunday, as the database keeps it. */
fun habitDaysToMask(days: List<Int>): Int = days.fold(0) { mask, day -> mask or (1 shl (day - 1)) }

fun habitDaysFromMask(mask: Int): List<Int> = (1..7).filter { mask and (1 shl (it - 1)) != 0 }

private val DayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

/** "Every day", "Weekdays", "Weekends" or the days named: "Mon, Wed, Fri". */
fun habitDaysLabel(days: List<Int>): String =
    when (days.distinct().sorted()) {
        Habit.EveryDay -> "Every day"
        listOf(1, 2, 3, 4, 5) -> "Weekdays"
        listOf(6, 7) -> "Weekends"
        else -> days.distinct().sorted().joinToString(", ") { DayNames[it - 1] }
    }
