package com.arboy.tudu

import com.arboy.tudu.data.Days
import com.arboy.tudu.data.Filter
import com.arboy.tudu.data.Priority
import com.arboy.tudu.data.Row
import com.arboy.tudu.data.Section
import com.arboy.tudu.data.Task
import com.arboy.tudu.data.TaskList
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class TaskListTest {
    private val today = 20_000 * Days.DAY

    private fun task(
        title: String, due: Long? = null, priority: Priority = Priority.MEDIUM,
        done: Long? = null, notes: String = ""
    ) = Task(
        title = title, notes = notes, dueDay = due, priority = priority,
        createdAt = 0, completedAt = done
    )

    private fun titles(rows: List<Row>) = rows.filterIsInstance<Row.Item>().map { it.task.title }

    private val tasks = listOf(
        task("later", today + 3 * Days.DAY),
        task("none"),
        task("today low", today, Priority.LOW),
        task("today high", today, Priority.HIGH),
        task("late", today - Days.DAY),
        task("done late", today - Days.DAY, done = 5, notes = "Buy MILK")
    )

    @Test
    fun `all tasks are grouped by urgency and sorted by priority`() {
        val rows = TaskList.rows(tasks, Filter.ALL, "", today)
        assertEquals(
            Section.entries.toList(), rows.filterIsInstance<Row.Header>().map { it.section }
        )
        assertEquals(
            listOf("late", "today high", "today low", "later", "none", "done late"), titles(rows)
        )
    }

    @Test
    fun `today filter includes overdue but not finished tasks`() {
        assertEquals(
            listOf("late", "today high", "today low"),
            titles(TaskList.rows(tasks, Filter.TODAY, "", today))
        )
    }

    @Test
    fun `search ignores case and looks in notes`() {
        assertEquals(listOf("done late"), titles(TaskList.rows(tasks, Filter.ALL, " milk ", today)))
    }

    @Test
    fun `today follows the local calendar, not UTC`() {
        // 1 Jan 2025 02:00 in Jakarta is still 31 Dec in UTC.
        val now = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            clear()
            set(2025, Calendar.JANUARY, 1, 2, 0)
        }
        assertEquals("2025-01-01", Days.format(Days.today(now), "yyyy-MM-dd"))
    }
}
