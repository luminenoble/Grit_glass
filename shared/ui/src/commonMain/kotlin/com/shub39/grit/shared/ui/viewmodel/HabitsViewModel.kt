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
import com.shub39.grit.core.habits.HabitRepo
import com.shub39.grit.core.now
import com.shub39.grit.shared.ui.habit.HabitAction
import com.shub39.grit.shared.ui.habit.HabitState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
class HabitsViewModel(@Provided private val repo: HabitRepo) : ViewModel() {
    private val writeLock = Mutex()
    private var pendingWrites = 0
    private val mutable = MutableStateFlow(HabitState())
    val state = mutable.asStateFlow()

    init {
        viewModelScope.launch {
            // Only query while the page is shown.
            mutable.subscriptionCount
                .map { it > 0 }
                .distinctUntilChanged()
                .collectLatest { visible ->
                    if (visible) {
                        mutable.update { it.copy(today = LocalDate.now()) }
                        repo.getHabitsFlow().collect { habits ->
                            mutable.update { it.copy(habits = habits) }
                        }
                    }
                }
        }
    }

    fun onAction(action: HabitAction) {
        if (action is HabitAction.ClearError) {
            mutable.update { it.copy(error = null) }
            return
        }
        pendingWrites++
        mutable.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            writeLock.withLock {
                try {
                    when (action) {
                        is HabitAction.Upsert -> {
                            repo.upsertHabit(action.habit)
                            action.onSaved?.invoke()
                        }
                        is HabitAction.Delete -> repo.deleteHabit(action.habit.id)
                        is HabitAction.Reorder -> repo.reorderHabits(action.ids)
                        is HabitAction.SetSuspended ->
                            repo.upsertHabit(action.habit.copy(isSuspended = action.suspended))
                        is HabitAction.SetDone ->
                            repo.setHabitDone(action.habit.id, action.day, action.done)
                        HabitAction.ClearError -> Unit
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
