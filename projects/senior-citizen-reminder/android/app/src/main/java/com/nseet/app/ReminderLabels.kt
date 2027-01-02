package com.nseet.app

/** Text identity for every reminder, independent of its colour. */
object ReminderLabels {
    fun name(reminder: Reminder, lang: String): String {
        val task = reminder.task.trim()
        if (task.isNotEmpty()) return task
        val n = ReminderColors.displayNumber(reminder.colorSlot)
        return if (lang == "ar") "تذكير $n" else "Reminder $n"
    }

    fun text(reminder: Reminder, lang: String): String {
        val n = ReminderColors.displayNumber(reminder.colorSlot).toString()
        val task = name(reminder, lang)
        return if (task == "Reminder $n" || task == "تذكير $n") task else "$n · $task"
    }
}
