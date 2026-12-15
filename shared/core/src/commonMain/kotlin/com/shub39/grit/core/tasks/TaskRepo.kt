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
package com.shub39.grit.core.tasks

import com.shub39.grit.core.settings.backup.TaskBackup
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

interface TaskRepo {
    fun getCategoriesFlow(): Flow<List<Category>>

    fun getTasksFlow(): Flow<Map<Category, List<Task>>>

    fun getCompletedTasksFlow(): Flow<List<Task>>

    suspend fun getTasks(): List<Task>

    suspend fun getTaskById(id: Long): Task?

    suspend fun getCategories(): List<Category>

    suspend fun upsertTask(task: Task): Long

    suspend fun deleteTask(task: Task)

    suspend fun deleteTasks(ids: List<Long>)

    suspend fun deleteAllTasks()

    suspend fun upsertCategory(category: Category): Long

    suspend fun deleteCategory(category: Category)

    suspend fun deleteAllCategories()

    /**
     * Takes off Today every task last worked on before [before] (putting a task on Today counts as
     * work on it), without counting as work. Tasks put on Today since then stay, so running it
     * again on the same day, or after another device's library came in, never empties a fresh
     * Today.
     */
    suspend fun clearToday(before: Instant)

    /**
     * Puts these open tasks on Today without counting as work, so the next day's [clearToday]
     * takes them off again. The day's start uses it for tasks whose deadline is due.
     */
    suspend fun addToToday(ids: List<Long>)

    suspend fun reorderTasks(categoryId: Long, ids: List<Long>)

    suspend fun reorderCategories(ids: List<Long>)

    suspend fun upsertSection(section: Section): Long

    suspend fun deleteSection(id: Long)

    suspend fun exportSnapshot(): TaskBackup

    suspend fun replaceData(backup: TaskBackup)
}
