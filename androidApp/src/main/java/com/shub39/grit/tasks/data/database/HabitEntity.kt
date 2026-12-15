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
package com.shub39.grit.tasks.data.database

import androidx.room3.*
import kotlin.time.Instant

@Entity(tableName = "habits", indices = [Index(value = ["orderIndex"])])
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    @ColumnInfo(defaultValue = "") val description: String,
    /** "#RRGGBB" or a comma-separated gradient; null is the default colour. */
    val titleColor: String?,
    val orderIndex: Int,
    /** Days of the week it is due: bit 0 Monday … bit 6 Sunday. */
    val days: Int,
    val isSuspended: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** One day a habit was done; [date] is ISO `yyyy-MM-dd`, so it also sorts as text. */
@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "date"],
    foreignKeys =
        [
            ForeignKey(
                entity = HabitEntity::class,
                parentColumns = ["id"],
                childColumns = ["habitId"],
                onDelete = ForeignKey.CASCADE,
            )
        ],
)
data class HabitLogEntity(val habitId: Long, val date: String)

data class HabitWithLogs(
    @Embedded val habit: HabitEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["habitId"]) val logs: List<HabitLogEntity>,
)
