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
package com.shub39.grit.shared.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shub39.grit.core.interfaces.*
import com.shub39.grit.core.now
import com.shub39.grit.core.tasks.*
import com.shub39.grit.shared.ui.task.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.koin.core.annotation.*

@KoinViewModel
class TasksViewModel(
    @Provided private val repo: TaskRepo,
    @Provided private val scheduler: AlarmScheduler,
    @Provided private val datastore: SettingsDatastore,
) : ViewModel() {
    private val writeLock = Mutex()
    private var pendingWrites = 0
    private val mutable = MutableStateFlow(TaskState())
    val state = mutable.asStateFlow()

    init {
        viewModelScope.launch {
            // Only query while the Task page is shown; the last snapshot stays for returning drafts.
            mutable.subscriptionCount
                .map { it > 0 }
                .distinctUntilChanged()
                .collectLatest { visible ->
                    if (visible) {
                        val today = LocalDate.now()
                        mutable.update { it.copy(today = today) }
                        startDay(today)
                        repo.getTasksFlow().collect { data ->
                            mutable.update { old ->
                                old.copy(
                                    tasks = data,
                                    currentCategory =
                                        data.keys.firstOrNull { it.id == old.currentCategory?.id }
                                            ?: data.keys.firstOrNull(),
                                )
                            }
                        }
                    }
                }
        }
        viewModelScope.launch {
            combine(datastore.getIs24Hr(), datastore.getWallSettingsFlow()) { hours, wall ->
                    hours to wall
                }
                .collect { (hours, wall) ->
                    mutable.update { it.copy(is24Hour = hours, wall = wall) }
                }
        }
        viewModelScope.launch { repo.getTasks().forEach { scheduler.schedule(it) } }
    }

    /**
     * First showing of the app on a new day: yesterday's Today list goes back to its categories,
     * silently. Nothing is counted and nothing is marked late. Only tasks put on Today before the
     * day began leave it, so a rerun (an interrupted start, a library synced in from a device that
     * already started its day) keeps today's picks. Then every open task whose deadline is due
     * ([dueForToday]) joins Today, again without counting as work, so tomorrow's start takes it
     * off and puts it back while it is still due. It runs to the end even when the page is left
     * meanwhile, so the day is never cleared without being recorded.
     */
    private suspend fun startDay(today: LocalDate) =
        withContext(NonCancellable) {
            try {
                val last = datastore.getLastOpenedOn()
                if (last == today) return@withContext
                if (last != null && last < today)
                    repo.clearToday(today.atStartOfDayIn(TimeZone.currentSystemDefault()))
                val thresholds = datastore.getWallSettingsFlow().first().thresholds
                repo.addToToday(dueForToday(repo.getTasks(), today, thresholds))
                datastore.setLastOpenedOn(today)
            } catch (_: Exception) {
                // Retried the next time the app is shown.
            }
        }

    fun onAction(action: TaskAction) {
        if (action is TaskAction.DismissArchived) {
            mutable.update { it.copy(archived = null) }
            return
        }
        if (action is TaskAction.ClearError) {
            mutable.update { it.copy(error = null) }
            return
        }
        if (action is TaskAction.ChangeCategory) {
            mutable.update { it.copy(currentCategory = action.category, isTodayView = false) }
            return
        }
        if (action is TaskAction.SelectTodayView) {
            mutable.update { it.copy(isTodayView = true) }
            return
        }
        val isReorder = action is TaskAction.ReorderTasks || action is TaskAction.ReorderCategories
        if (mutable.value.saving && !isReorder) return
        pendingWrites++
        mutable.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            writeLock.withLock {
                try {
                    when (action) {
                        is TaskAction.UpsertTask -> {
                            val before =
                                mutable.value.allTasks.firstOrNull { it.id == action.task.id }
                            val id = repo.upsertTask(action.task)
                            // Completing archives the task at once; offer to take it back.
                            if (action.task.isCompleted && before?.isCompleted == false)
                                mutable.update { it.copy(archived = action.task.copy(id = id)) }
                            action.onSaved?.invoke()
                        }
                        is TaskAction.UndoArchive -> {
                            val archived = mutable.value.archived
                            mutable.update { it.copy(archived = null) }
                            archived
                                ?.let { repo.getTaskById(it.id) }
                                ?.let { repo.upsertTask(it.copy(isCompleted = false)) }
                        }
                        is TaskAction.AddCategory -> {
                            val id = repo.upsertCategory(action.category)
                            mutable.update {
                                it.copy(
                                    currentCategory =
                                        repo.getCategories().firstOrNull { c -> c.id == id },
                                    isTodayView = false,
                                )
                            }
                            action.onSaved?.invoke()
                        }
                        is TaskAction.DeleteTask -> {
                            repo.deleteTask(action.task)
                            action.onDeleted?.invoke()
                        }
                        is TaskAction.DeleteCategory -> repo.deleteCategory(action.category)
                        is TaskAction.DeleteTasks ->
                            repo.deleteTasks(mutable.value.completedTasks.map { it.id })
                        is TaskAction.ReorderCategories ->
                            repo.reorderCategories(
                                action.mapping.sortedBy { it.first }.map { it.second.id }
                            )
                        is TaskAction.ReorderTasks -> {
                            // Hidden completed items retain their slots; each category is
                            // independently
                            // ordered.
                            action.mapping
                                .groupBy { it.second.categoryId }
                                .forEach { (categoryId, mapping) ->
                                    val existing =
                                        repo
                                            .getTasks()
                                            .filter { it.categoryId == categoryId }
                                            .sortedBy { it.orderIndex }
                                            .map { it.id }
                                    val requested =
                                        mapping.sortedBy { it.first }.map { it.second.id }
                                    require(
                                        requested.distinct().size == requested.size &&
                                            requested.all { it in existing }
                                    )
                                    val selected = requested.toSet()
                                    val iterator = requested.iterator()
                                    repo.reorderTasks(
                                        categoryId,
                                        existing.map { if (it in selected) iterator.next() else it },
                                    )
                                }
                        }
                        else -> Unit
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    mutable.update { it.copy(error = e.message ?: "Could not save. Please try again") }
                } finally {
                    pendingWrites--
                    mutable.update { it.copy(saving = pendingWrites > 0) }
                }
            }
        }
    }
}
