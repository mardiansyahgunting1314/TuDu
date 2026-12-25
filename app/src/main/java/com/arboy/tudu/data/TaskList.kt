package com.arboy.tudu.data

enum class Filter { ALL, TODAY, UPCOMING, DONE }

enum class Section { OVERDUE, TODAY, UPCOMING, NO_DATE, DONE }

sealed interface Row {
    data class Header(val section: Section, val count: Int) : Row
    data class Item(val task: Task, val section: Section) : Row
}

/** Decides which tasks are visible, in which section and in which order. */
object TaskList {
    fun sectionOf(task: Task, today: Long): Section = when {
        task.isDone -> Section.DONE
        task.dueDay == null -> Section.NO_DATE
        task.dueDay < today -> Section.OVERDUE
        task.dueDay == today -> Section.TODAY
        else -> Section.UPCOMING
    }

    fun rows(tasks: List<Task>, filter: Filter, query: String, today: Long): List<Row> {
        val text = query.trim()
        val visible = when (filter) {
            Filter.ALL -> Section.entries
            Filter.TODAY -> listOf(Section.OVERDUE, Section.TODAY)
            Filter.UPCOMING -> listOf(Section.UPCOMING)
            Filter.DONE -> listOf(Section.DONE)
        }
        val groups = tasks
            .filter { it.title.contains(text, true) || it.notes.contains(text, true) }
            .groupBy { sectionOf(it, today) }

        return visible.flatMap { section ->
            val items = groups[section].orEmpty().sortedWith(orderFor(section))
            if (items.isEmpty()) emptyList()
            else listOf(Row.Header(section, items.size)) + items.map { Row.Item(it, section) }
        }
    }

    private fun orderFor(section: Section): Comparator<Task> =
        if (section == Section.DONE) compareByDescending { it.completedAt }
        else compareBy<Task> { it.dueDay ?: Long.MAX_VALUE }
            .thenByDescending { it.priority }
            .thenBy { it.createdAt }
}
