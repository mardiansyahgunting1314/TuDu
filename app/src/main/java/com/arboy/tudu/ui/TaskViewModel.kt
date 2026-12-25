package com.arboy.tudu.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arboy.tudu.data.AppDatabase
import com.arboy.tudu.data.Days
import com.arboy.tudu.data.Filter
import com.arboy.tudu.data.Priority
import com.arboy.tudu.data.Row
import com.arboy.tudu.data.Task
import com.arboy.tudu.data.TaskList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeState(
    val rows: List<Row>,
    val done: Int,
    val total: Int,
    val filter: Filter,
    val searching: Boolean
)

class TaskViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).tasks()

    private val filter = MutableStateFlow(Filter.ALL)
    private val query = MutableStateFlow("")
    private val today = MutableStateFlow(Days.today())

    /** Null until the first load finishes, so the empty state doesn't flash on start. */
    val state: StateFlow<HomeState?> =
        combine(dao.observe(), filter, query, today) { tasks, filter, query, today ->
            HomeState(
                rows = TaskList.rows(tasks, filter, query, today),
                done = tasks.count { it.isDone },
                total = tasks.size,
                filter = filter,
                searching = query.isNotBlank()
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setFilter(value: Filter) { filter.value = value }
    fun setQuery(value: String) { query.value = value }

    /** The app may stay open past midnight. */
    fun refreshToday() { today.value = Days.today() }

    suspend fun find(id: Long): Task? = dao.get(id)

    fun create(title: String, notes: String, dueDay: Long?, priority: Priority) = save(
        Task(title = title, notes = notes, dueDay = dueDay, priority = priority)
    )

    fun save(task: Task) { viewModelScope.launch { dao.save(task) } }
    fun delete(task: Task) { viewModelScope.launch { dao.delete(task.id) } }
    fun clearCompleted() { viewModelScope.launch { dao.deleteCompleted() } }

    fun setDone(task: Task, done: Boolean) {
        viewModelScope.launch {
            dao.setCompletedAt(task.id, if (done) System.currentTimeMillis() else null)
        }
    }
}
