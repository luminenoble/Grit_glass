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
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Transaction
    @Query("SELECT * FROM habits ORDER BY orderIndex")
    fun getHabitsFlow(): Flow<List<HabitWithLogs>>

    @Transaction
    @Query("SELECT * FROM habits ORDER BY orderIndex")
    suspend fun getHabits(): List<HabitWithLogs>

    @Query("SELECT * FROM habits WHERE id = :id") suspend fun getById(id: Long): HabitEntity?

    @Query("SELECT id FROM habits ORDER BY orderIndex") suspend fun orderedIds(): List<Long>

    @Upsert suspend fun upsert(habit: HabitEntity): Long

    @Query("UPDATE habits SET orderIndex = :position, updatedAt = :time WHERE id = :id")
    suspend fun setOrder(id: Long, position: Int, time: Instant)

    @Query("UPDATE habits SET updatedAt = :time WHERE id = :id")
    suspend fun touch(id: Long, time: Instant)

    @Query("DELETE FROM habits WHERE id = :id") suspend fun delete(id: Long)

    @Query("DELETE FROM habits") suspend fun deleteAll()

    @Upsert suspend fun upsertLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :id AND date = :date")
    suspend fun deleteLog(id: Long, date: String)
}
