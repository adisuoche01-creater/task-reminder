package com.example.core

import java.util.Calendar

object AppConstants {
    const val SCHEDULER_INTERVAL_MS = 5_000L
    const val STALE_ALERT_WINDOW_SECONDS = 12L * 3600L

    val CATEGORIES = listOf("Work", "Personal", "Health", "Finance", "Study", "Meeting", "Prayer")
    val PRIORITIES = listOf("low", "medium", "high")
    val RECURRENCES = listOf("daily", "weekdays", "weekly", "monthly", "none")
    val ALARM_SOUNDS = listOf("chime", "bell", "pulse", "harp")
    val SNOOZE_OPTIONS_MIN = listOf(5, 10, 30, 60)

    data class TaskPreset(val titleEn: String, val titleAm: String, val category: String, val defaultTime: String)

    val TASK_PRESETS = listOf(
        TaskPreset("Drink Water", "ውሃ መጠጣት", "Health", "08:00"),
        TaskPreset("Morning Exercise", "የማለዳ ስፖርት", "Health", "06:30"),
        TaskPreset("Study Time", "ጥናት", "Study", "19:00"),
        TaskPreset("Read a Book", "መጽሐፍ ማንበብ", "Study", "21:00"),
        TaskPreset("Take Medicine", "መድኃኒት መውሰድ", "Health", "09:00"),
        TaskPreset("Morning Prayer", "የማለዳ ጸሎት", "Prayer", "06:00"),
    )
}

object Translations {
    private val en: Map<String, String> = mapOf(
        "brand" to "Daily Task Reminder",
        "brand_short" to "Daily Task Reminder",
        "offline_badge" to "100% Offline",
        "scheduler_active" to "Auto-reminder active",
        "speaking_now" to "Speaking reminder...",
        "nav_dashboard" to "Home",
        "nav_tasks" to "Tasks",
        "nav_calendar" to "Calendar",
        "nav_calendar_short" to "Cal",
        "nav_notepad" to "Notes",
        "nav_alerts" to "Alerts",
        "nav_settings" to "Settings",
        "nav_settings_short" to "Settings",
        "nav_developed_by" to "Developed by",
        "developed_by_name" to "Adisu Oche",
        "theme_light" to "Light",
        "theme_dark" to "Dark",
        "new_task" to "New Task",
        "save" to "Save",
        "cancel" to "Cancel",
        "delete" to "Delete",
        "edit" to "Edit",
        "close" to "Close",
        "complete" to "Complete",
        "reopen" to "Reopen",
        "snooze" to "Snooze",
        "snooze_5" to "5m",
        "snooze_10" to "10m",
        "snooze_30" to "30m",
        "snooze_60" to "1h",
        "speak" to "Speak",
        "stop" to "Stop",
        "replay_voice" to "Replay",
        "dismiss" to "Dismiss",
        "search" to "Search",
        "add_task" to "Add",
        "create_first" to "Create Your First Task",
        "quick_presets" to "Quick Presets",
        // Dashboard
        "morning" to "Good morning",
        "afternoon" to "Good afternoon",
        "evening" to "Good evening",
        "empty_title" to "Ready for your day",
        "empty_desc" to "Everything stays privately on your phone with zero internet required. Add your first daily task to get voice & alarm reminders.",
        "kpi_today" to "Today",
        "kpi_completed" to "Done",
        "kpi_due_soon" to "Next 24h",
        "kpi_overdue" to "Overdue",
        "today_progress" to "Today's Progress",
        "streak_label" to "Day Streak",
        "today_schedule" to "Today's Schedule",
        "weekly_activity" to "This Week",
        "next_reminder" to "Next reminder",
        "no_today" to "No tasks scheduled for today.",
        "quick_placeholder" to "Add a daily task...",
        "done_today" to "done today",
        "category_breakdown" to "Category Overview",
        "countdown_due_now" to "Due now",
        "countdown_in" to "in",
        "countdown_min" to "min",
        "countdown_hr" to "h",
        "all_done_title" to "All caught up for today!",
        "daily_quote_title" to "Daily Focus",
        "use_ethiopian_clock" to "Use Ethiopian Time & Calendar (UTC+3)",
        "ethiopian_clock_desc" to "Show Addis Ababa time, Ethiopian clock & Ethiopian date.",
        // Tasks
        "tasks_title" to "Tasks",
        "filter_all" to "All",
        "filter_today" to "Today",
        "filter_pending" to "Pending",
        "filter_completed" to "Done",
        "filter_overdue" to "Overdue",
        "no_tasks" to "No tasks match this filter.",
        "status_pending" to "Pending",
        "status_completed" to "Done",
        "status_overdue" to "Overdue",
        "delete_task_confirm" to "Delete this task permanently?",
        "task_completed_spawned" to "Completed! Next occurrence scheduled for",
        "task_snoozed_prefix" to "Snoozed for",
        "minutes_short" to "min",
        "reschedule_now" to "+15m",
        "rescheduled_msg" to "Rescheduled for 15 minutes from now.",
        // Task Modal
        "modal_create" to "Create Task",
        "modal_edit" to "Edit Task",
        "field_title" to "Task Title",
        "field_desc" to "Notes (optional)",
        "field_category" to "Category",
        "field_priority" to "Priority",
        "field_date" to "Date",
        "field_time" to "Time",
        "field_lead" to "Remind before (min)",
        "field_repeat" to "Repeat",
        "field_channels" to "Reminder Mode",
        "ch_desktop" to "Phone Notification",
        "ch_voice" to "Voice & Alarm Sound",
        "preview_voice" to "Test Voice",
        "err_title_req" to "Please enter a task title.",
        "err_datetime_fmt" to "Please pick a valid date and time.",
        // Calendar
        "cal_title" to "Calendar",
        "cal_prev" to "Previous month",
        "cal_next" to "Next month",
        "cal_add_day" to "Add on Day",
        "cal_no_day" to "No tasks scheduled on this day.",
        // Notepad
        "note_title" to "Notes",
        "note_new" to "New Note",
        "note_pin" to "Pin",
        "note_unpin" to "Unpin",
        "note_read" to "Read",
        "note_export" to "Export",
        "note_share" to "Share",
        "note_untitled" to "Untitled Note",
        "note_saved" to "Note saved.",
        "note_link" to "Linked Task",
        "note_none" to "None",
        "note_empty" to "Create a note to keep ideas and checklists offline.",
        "note_nothing_read" to "Nothing to read aloud yet.",
        "delete_note_confirm" to "Delete this note permanently?",
        "note_created" to "Created",
        "note_updated" to "Saved",
        "note_exported" to "Note exported successfully.",
        "note_export_fail" to "Export failed",
        // Alerts
        "alerts_title" to "Alerts & Log",
        "test_voice" to "Test Voice",
        "test_alarm" to "Test Alarm",
        "test_desktop" to "Test Alert",
        "clear_log" to "Clear",
        "clear_log_confirm" to "Clear all alert history?",
        "refresh" to "Check Now",
        "alarm_due" to "Reminder Due",
        "alerts_empty" to "No alerts yet. Tap Test Voice or Test Alarm to verify your phone audio offline.",
        "total" to "Total",
        "sent" to "Delivered",
        "failed" to "Failed",
        // Settings
        "settings_title" to "Settings",
        "sec_profile" to "Profile & Language",
        "field_display_name" to "Your Name",
        "field_language" to "Language",
        "field_theme" to "Appearance",
        "sec_alarms" to "Alarm & Voice",
        "field_default_lead" to "Default lead time (min)",
        "enable_quiet" to "Quiet hours (mute during sleep)",
        "quiet_start" to "From",
        "quiet_end" to "To",
        "enable_voice" to "Speak reminders aloud (TTS)",
        "enable_vibration" to "Vibrate with alarms",
        "alarm_sound" to "Alarm sound",
        "voice_gender" to "Voice tone",
        "voice_female" to "Female",
        "voice_male" to "Male",
        "voice_speed" to "Speech speed",
        "enable_desktop" to "Show lock-screen notifications",
        "sec_privacy" to "App Lock",
        "enable_pin" to "Lock app with password",
        "field_pin" to "Password (any length)",
        "pin_helper" to "Use any password length — numbers, letters, or symbols.",
        "pin_saved" to "Password lock enabled.",
        "pin_disabled" to "Password lock disabled.",
        "pin_err" to "Please enter a password.",
        "pin_lock_now" to "Lock Now",
        "pin_change" to "Change Password",
        "pin_prompt_title" to "Daily Task Reminder",
        "pin_prompt_sub" to "Enter your password to unlock your reminders.",
        "pin_unlock" to "Unlock",
        "pin_wrong" to "Incorrect password. Try again.",
        "show_password" to "Show password",
        "hide_password" to "Hide password",
        "sec_backup" to "Offline Backup & Restore",
        "backup_desc" to "Save all tasks, notes, and settings to a local file on your phone so you never lose data.",
        "export_backup" to "Backup (.json)",
        "import_backup" to "Restore (.json)",
        "backup_ok" to "Backup saved to your device.",
        "backup_fail" to "Backup failed",
        "restore_ok" to "Data restored successfully.",
        "restore_fail" to "Could not read backup file.",
        "save_settings" to "Save Settings",
        "settings_saved" to "Settings saved.",
        "quiet_err" to "Please select valid quiet hours.",
        "sec_about" to "About",
        "about_offline" to "100% offline • No internet • Private on your device",
        // Sounds
        "sound_chime" to "Classic Chime",
        "sound_bell" to "Gentle Bell",
        "sound_pulse" to "Urgent Pulse",
        "sound_harp" to "Soft Harp",
    )

    private val am: Map<String, String> = mapOf(
        "brand" to "ዕለታዊ ተግባር ማሳሰቢያ",
        "brand_short" to "ዕለታዊ ተግባር ማሳሰቢያ",
        "offline_badge" to "100% ከመስመር ውጭ",
        "scheduler_active" to "ራስ-ሰር ማሳሰቢያ በስራ ላይ",
        "speaking_now" to "ማሳሰቢያ እየተነበበ ነው...",
        "nav_dashboard" to "መነሻ",
        "nav_tasks" to "ተግባራት",
        "nav_calendar" to "ቀን መቁጠሪያ",
        "nav_calendar_short" to "ቀን",
        "nav_notepad" to "ማስታወሻ",
        "nav_alerts" to "ማሳወቂያ",
        "nav_settings" to "ቅንብሮች",
        "nav_settings_short" to "ቅንብር",
        "nav_developed_by" to "የተዘጋጀው በ",
        "developed_by_name" to "አዲሱ ኦቼ",
        "theme_light" to "ብርሃን",
        "theme_dark" to "ጨለማ",
        "new_task" to "አዲስ ተግባር",
        "save" to "አስቀምጥ",
        "cancel" to "ሰርዝ",
        "delete" to "አጥፋ",
        "edit" to "አስተካክል",
        "close" to "ዝጋ",
        "complete" to "አጠናቅቅ",
        "reopen" to "እንደገና ክፈት",
        "snooze" to "አዘግይ",
        "snooze_5" to "5ደ",
        "snooze_10" to "10ደ",
        "snooze_30" to "30ደ",
        "snooze_60" to "1ሰ",
        "speak" to "አንብብ",
        "stop" to "አቁም",
        "replay_voice" to "ድገም",
        "dismiss" to "ዝጋ",
        "search" to "ፈልግ",
        "add_task" to "ጨምር",
        "create_first" to "የመጀመሪያ ተግባርዎን ይፍጠሩ",
        "quick_presets" to "ፈጣን ምርጫዎች",
        // Dashboard
        "morning" to "እንደምን አደሩ",
        "afternoon" to "እንደምን ዋሉ",
        "evening" to "እንደምን አመሹ",
        "empty_title" to "ለዛሬ ዝግጁ ነዎት",
        "empty_desc" to "ያለ ኢንተርኔት ሙሉ በሙሉ በስልክዎ ላይ በግል ይሰራል። የድምፅና የማንቂያ ማሳሰቢያ ለማግኘት የመጀመሪያ ተግባርዎን ያክሉ።",
        "kpi_today" to "የዛሬ",
        "kpi_completed" to "የተጠናቀቀ",
        "kpi_due_soon" to "በ24ሰ ውስጥ",
        "kpi_overdue" to "ያለፈበት",
        "today_progress" to "የዛሬ እድገት",
        "streak_label" to "ተከታታይ ቀናት",
        "today_schedule" to "የዛሬ መርሃ ግብር",
        "weekly_activity" to "የዚህ ሳምንት",
        "next_reminder" to "ቀጣይ ማሳሰቢያ",
        "no_today" to "ለዛሬ የተያዘ ተግባር የለም።",
        "quick_placeholder" to "የዕለት ተግባር ይጻፉ...",
        "done_today" to "ዛሬ ተጠናቋል",
        "category_breakdown" to "በምድብ ዝርዝር",
        "countdown_due_now" to "ሰዓቱ ደርሷል",
        "countdown_in" to "በ",
        "countdown_min" to "ደቂቃ",
        "countdown_hr" to "ሰ",
        "all_done_title" to "የዛሬን ሁሉንም አጠናቀዋል!",
        "daily_quote_title" to "የዕለቱ መርህ",
        "use_ethiopian_clock" to "የኢትዮጵያ ሰዓትና ቀን መቁጠሪያ (UTC+3)",
        "ethiopian_clock_desc" to "የአዲስ አበባ ሰዓት፣ የኢትዮጵያ አቆጣጠር እና ቀን ያሳያል።",
        // Tasks
        "tasks_title" to "ተግባራት",
        "filter_all" to "ሁሉም",
        "filter_today" to "ዛሬ",
        "filter_pending" to "በመጠባበቅ",
        "filter_completed" to "የተጠናቀቀ",
        "filter_overdue" to "ያለፈበት",
        "no_tasks" to "በዚህ ማጣሪያ ተግባር አልተገኘም።",
        "status_pending" to "በመጠባበቅ",
        "status_completed" to "ተጠናቋል",
        "status_overdue" to "አልፎበታል",
        "delete_task_confirm" to "ይህን ተግባር እስከመጨረሻው መሰረዝ ይፈልጋሉ?",
        "task_completed_spawned" to "ተጠናቋል! ቀጣዩ ተደጋጋሚ ተግባር ተይዟል፦",
        "task_snoozed_prefix" to "ተዘግይቷል ለ",
        "minutes_short" to "ደቂቃ",
        "reschedule_now" to "+15ደ",
        "rescheduled_msg" to "ከአሁን በኋላ በ15 ደቂቃ ውስጥ ተይዟል።",
        // Task Modal
        "modal_create" to "አዲስ ተግባር",
        "modal_edit" to "ተግባር አስተካክል",
        "field_title" to "የተግባሩ ርዕስ",
        "field_desc" to "ዝርዝር (አማራጭ)",
        "field_category" to "ምድብ",
        "field_priority" to "ቅድሚያ",
        "field_date" to "ቀን",
        "field_time" to "ሰዓት",
        "field_lead" to "ቀድሞ ማሳሰቢያ (ደቂቃ)",
        "field_repeat" to "ድግግሞሽ",
        "field_channels" to "የማሳሰቢያ ዓይነት",
        "ch_desktop" to "የስልክ ማሳወቂያ",
        "ch_voice" to "የድምፅና ማንቂያ ድምፅ",
        "preview_voice" to "ድምፅ ሞክር",
        "err_title_req" to "እባክዎ የተግባሩን ርዕስ ያስገቡ።",
        "err_datetime_fmt" to "እባክዎ ትክክለኛ ቀንና ሰዓት ይምረጡ።",
        // Calendar
        "cal_title" to "ቀን መቁጠሪያ",
        "cal_prev" to "ያለፈው ወር",
        "cal_next" to "ቀጣዩ ወር",
        "cal_add_day" to "በዚህ ቀን ጨምር",
        "cal_no_day" to "በዚህ ቀን የተያዘ ተግባር የለም።",
        // Notepad
        "note_title" to "ማስታወሻ",
        "note_new" to "አዲስ",
        "note_pin" to "ሰካ",
        "note_unpin" to "ንቀል",
        "note_read" to "አንብብ",
        "note_export" to "ላክ (.txt)",
        "note_share" to "አጋራ",
        "note_untitled" to "ርዕስ የሌለው",
        "note_saved" to "ማስታወሻው ተቀምጧል።",
        "note_link" to "የተያያዘ ተግባር",
        "note_none" to "የለም",
        "note_empty" to "ሃሳቦችዎን ያለ ኢንተርኔት ለማስቀመጥ አዲስ ማስታወሻ ይፍጠሩ።",
        "note_nothing_read" to "ምንም የሚነበብ ጽሁፍ የለም።",
        "delete_note_confirm" to "ይህን ማስታወሻ መሰረዝ ይፈልጋሉ?",
        "note_created" to "የተጻፈበት",
        "note_updated" to "የተቀመጠበት",
        "note_exported" to "ማስታወሻው ተቀምጧል።",
        "note_export_fail" to "ማስቀመጥ አልተሳካም",
        // Alerts
        "alerts_title" to "ማሳወቂያዎች",
        "test_voice" to "ድምፅ ሞክር",
        "test_alarm" to "ማንቂያ ሞክር",
        "test_desktop" to "ማሳወቂያ ሞክር",
        "clear_log" to "አጽዳ",
        "clear_log_confirm" to "ሁሉንም የማሳወቂያ ታሪክ ማጽዳት ይፈልጋሉ?",
        "refresh" to "አረጋግጥ",
        "alarm_due" to "ማሳሰቢያ ደርሷል",
        "alerts_empty" to "እስካሁን ምንም ማሳወቂያ የለም። ድምፅዎን ለመፈተሽ ከላይ ያሉትን ቁልፎች ይጫኑ።",
        "total" to "ጠቅላላ",
        "sent" to "ተሰጥቷል",
        "failed" to "አልተሳካም",
        // Settings
        "settings_title" to "ቅንብሮች",
        "sec_profile" to "መገለጫ እና ቋንቋ",
        "field_display_name" to "የእርስዎ ስም",
        "field_language" to "ቋንቋ",
        "field_theme" to "ገጽታ",
        "sec_alarms" to "ማንቂያ እና ድምፅ",
        "field_default_lead" to "ነባሪ ቀድሞ ማሳሰቢያ (ደቂቃ)",
        "enable_quiet" to "የጸጥታ ሰዓታት (በእንቅልፍ ወቅት ዝም ይበል)",
        "quiet_start" to "ከ",
        "quiet_end" to "እስከ",
        "enable_voice" to "ማሳሰቢያውን በድምፅ አንብብ",
        "enable_vibration" to "በማንቂያ ጊዜ ስልኩ ይንቀጠቀጥ",
        "alarm_sound" to "የማንቂያ ድምፅ",
        "voice_gender" to "የድምፅ ቃና",
        "voice_female" to "ሴት",
        "voice_male" to "ወንድ",
        "voice_speed" to "የንባብ ፍጥነት",
        "enable_desktop" to "በስክሪን ላይ ማሳወቂያ አሳይ",
        "sec_privacy" to "የመተግበሪያ መቆለፊያ",
        "enable_pin" to "መተግበሪያውን በይለፍ ቃል ቆልፍ",
        "field_pin" to "የይለፍ ቃል (ማንኛውም ርዝመት)",
        "pin_helper" to "የፈለጉትን ርዝመት ይጠቀሙ — ቁጥር፣ ፊደል ወይም ምልክት መሆን ይችላል።",
        "pin_saved" to "የይለፍ ቃል መቆለፊያ በርቷል።",
        "pin_disabled" to "የይለፍ ቃል መቆለፊያ ጠፍቷል።",
        "pin_err" to "እባክዎ የይለፍ ቃል ያስገቡ።",
        "pin_lock_now" to "አሁን ቆልፍ",
        "pin_change" to "የይለፍ ቃል ቀይር",
        "pin_prompt_title" to "ዕለታዊ ተግባር ማሳሰቢያ",
        "pin_prompt_sub" to "ማሳሰቢያዎችዎን ለማየት የይለፍ ቃልዎን ያስገቡ።",
        "pin_unlock" to "ክፈት",
        "pin_wrong" to "የይለፍ ቃሉ ትክክል አይደለም። እንደገና ይሞክሩ።",
        "show_password" to "የይለፍ ቃል አሳይ",
        "hide_password" to "የይለፍ ቃል ደብቅ",
        "sec_backup" to "ምትኬ እና መመለስ",
        "backup_desc" to "ሁሉንም ተግባራት፣ ማስታወሻዎች እና ቅንብሮች በስልክዎ ላይ በፋይል ያስቀምጡ።",
        "export_backup" to "ምትኬ አስቀምጥ",
        "import_backup" to "መረጃ መልስ",
        "backup_ok" to "ምትኬ በተሳካ ሁኔታ ተቀምጧል።",
        "backup_fail" to "ምትኬ አልተሳካም",
        "restore_ok" to "መረጃዎ በተሳካ ሁኔታ ተመልሷል።",
        "restore_fail" to "የምትኬ ፋይሉን ማንበብ አልተቻለም።",
        "save_settings" to "ቅንብሮችን አስቀምጥ",
        "settings_saved" to "ቅንብሮች ተቀምጠዋል።",
        "quiet_err" to "እባክዎ ትክክለኛ የጸጥታ ሰዓታት ይምረጡ።",
        "sec_about" to "ስለ መተግበሪያው",
        "about_offline" to "100% ከመስመር ውጭ • ያለ ኢንተርኔት • በስልክዎ ብቻ",
        // Sounds
        "sound_chime" to "ክላሲክ ቺም",
        "sound_bell" to "ለስላሳ ደወል",
        "sound_pulse" to "ፈጣን ማንቂያ",
        "sound_harp" to "ረጋ ያለ በገና",
    )

    fun tr(lang: String, key: String): String {
        val table = if (lang == "am") am else en
        return table[key] ?: en[key] ?: key
    }

    fun categoryLabel(lang: String, cat: String): String =
        if (lang == "am") {
            when (cat) {
                "Work" -> "ስራ"
                "Personal" -> "የግል"
                "Health" -> "ጤና"
                "Finance" -> "ፋይናንስ"
                "Study" -> "ጥናት"
                "Meeting" -> "ስብሰባ"
                "Prayer" -> "ጸሎት"
                else -> cat
            }
        } else cat

    fun priorityLabel(lang: String, priority: String): String =
        if (lang == "am") {
            when (priority) {
                "low" -> "ዝቅተኛ"
                "medium" -> "መካከለኛ"
                "high" -> "ከፍተኛ"
                else -> priority
            }
        } else {
            when (priority) {
                "low" -> "Low"
                "medium" -> "Medium"
                "high" -> "High"
                else -> priority
            }
        }

    fun recurrenceLabel(lang: String, recurrence: String): String =
        if (lang == "am") {
            when (recurrence) {
                "daily" -> "በየቀኑ"
                "weekdays" -> "የስራ ቀናት"
                "weekly" -> "በየሳምንቱ"
                "monthly" -> "በየወሩ"
                "none" -> "አንድ ጊዜ"
                else -> recurrence
            }
        } else {
            when (recurrence) {
                "daily" -> "Daily"
                "weekdays" -> "Weekdays"
                "weekly" -> "Weekly"
                "monthly" -> "Monthly"
                "none" -> "Once"
                else -> recurrence
            }
        }

    fun channelLabel(lang: String, channel: String): String =
        if (lang == "am") {
            when (channel) {
                "desktop" -> "ማሳወቂያ"
                "voice" -> "ድምፅ"
                else -> channel
            }
        } else {
            when (channel) {
                "desktop" -> "Notification"
                "voice" -> "Voice"
                else -> channel
            }
        }

    fun soundLabel(lang: String, sound: String): String = tr(lang, "sound_$sound")

    fun statusLabel(lang: String, status: String): String =
        if (lang == "am") {
            when (status) {
                "sent" -> "ተሰጥቷል"
                "failed" -> "አልተሳካም"
                "skipped" -> "ተዘሏል"
                else -> status
            }
        } else {
            when (status) {
                "sent" -> "Delivered"
                "failed" -> "Failed"
                "skipped" -> "Skipped"
                else -> status
            }
        }

    private val weekdaysShortEn = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val weekdaysShortAm = listOf("ሰኞ", "ማክ", "ረቡ", "ሐሙ", "ዓር", "ቅዳ", "እሁ")
    private val weekdaysFullEn = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val weekdaysFullAm = listOf("ሰኞ", "ማክሰኞ", "ረቡዕ", "ሐሙስ", "ዓርብ", "ቅዳሜ", "እሁድ")
    private val monthsFullEn = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val monthsFullAm = listOf(
        "ጃንዋሪ", "ፌብሩዋሪ", "ማርች", "ኤፕሪል", "ሜይ", "ጁን",
        "ጁላይ", "ኦገስት", "ሴፕቴምበር", "ኦክቶበር", "ኖቬምበር", "ዲሴምበር"
    )

    fun weekdaysShort(lang: String): List<String> = if (lang == "am") weekdaysShortAm else weekdaysShortEn

    fun monthName(lang: String, monthZeroBased: Int): String {
        val list = if (lang == "am") monthsFullAm else monthsFullEn
        return list.getOrElse(monthZeroBased.coerceIn(0, 11)) { "" }
    }

    fun formatLocalizedDate(cal: Calendar, lang: String): String {
        val monIdx = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val wd = (if (lang == "am") weekdaysFullAm else weekdaysFullEn)[monIdx]
        val mo = monthName(lang, cal.get(Calendar.MONTH))
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val year = cal.get(Calendar.YEAR)
        return if (lang == "am") "$wd፣ $mo $day, $year" else "$wd, ${mo.take(3)} ${day.toString().padStart(2, '0')}, $year"
    }

    fun formatReminderText(title: String, lang: String): String {
        val cleanTitle = title.trim().replace(Regex("\\s+"), " ")
        if (cleanTitle.isEmpty()) {
            return if (lang == "am") "ማሳሰቢያ፡ የተመደበው ሰዓት ደርሷል።" else "Reminder: It is time for your scheduled task."
        }

        if (lang == "am") {
            if (cleanTitle.contains("ሰዓቱ ስለደረሰ") || cleanTitle.contains("አሁን ሂድ") || cleanTitle.contains("በግዜ ሂድ")) {
                return if (cleanTitle.endsWith("።") || cleanTitle.endsWith("!") || cleanTitle.endsWith(".")) cleanTitle else "$cleanTitle።"
            }
            val core = cleanTitle.trimEnd('።', '.', '!', '?', ',', ';', ':')

            if (core.contains("እጫወታለ") || core.contains("ልጫወት") || core.contains("መጫወት") || core.contains("ኳስ")) {
                val subject = core.replace(Regex("\\s*(?:እጫወታለ[ሁው]|ልጫወት|መጫወት|ለመጫወት)$"), "").trim().ifEmpty { "ጨዋታ" }
                return "ማሳሰቢያ፡ $subject ለመጫወት ሰዓቱ ስለደረሰ በግዜ ሂድ።"
            }

            val rules = listOf(
                Regex("\\s*(?:እበላለ[ሁው]|ልብላ|መብላት|ለመብላት)$") to "ብላ",
                Regex("\\s*(?:እጠጣለ[ሁው]|ልጠጣ|መጠጣት|ለመጠጣት)$") to "ጠጣ",
                Regex("\\s*(?:አነባለ[ሁው]|ላንብብ|ማንበብ|ለማንበብ)$") to "አንብብ",
                Regex("\\s*(?:አጠናለ[ሁው]|ላጥና|ማጥናት|ለማጥናት)$") to "አጥና",
                Regex("\\s*(?:እተኛለ[ሁው]|ልተኛ|መተኛት|ለመተኛት)$") to "ተኛ",
                Regex("\\s*(?:እነሳለ[ሁው]|ልነሳ|መነሳት|ለመነሳት)$") to "ተነስ",
                Regex("\\s*(?:እጸልያለ[ሁው]|ልጸልይ|መጸለይ|ለመጸለይ)$") to "ጸልይ",
                Regex("\\s*(?:እሰግዳለ[ሁው]|ልስገድ|መስገድ|ለመስገድ)$") to "ስገድ",
                Regex("\\s*(?:እወስዳለ[ሁው]|ልውሰድ|መውሰድ|ለመውሰድ)$") to "ውሰድ",
                Regex("\\s*(?:እታጠባለ[ሁው]|ልታጠብ|መታጠብ|ለመታጠብ)$") to "ታጠብ",
                Regex("\\s*(?:እጽፋለ[ሁው]|ልጻፍ|መጻፍ|ለመጻፍ)$") to "ጻፍ",
                Regex("\\s*(?:እመለሳለ[ሁው]|ልመለስ|መመለስ|ለመመለስ)$") to "ተመለስ",
                Regex("\\s*(?:እገዛለ[ሁው]|ልግዛ|መግዛት|ለመግዛት)$") to "ግዛ",
                Regex("\\s*(?:እደውላለ[ሁው]|ልደውል|መደወል|ለመደወል)$") to "ደውል",
                Regex("\\s*(?:አዘጋጃለ[ሁው]|ላዘጋጅ|ማዘጋጀት|ለማዘጋጀት)$") to "አዘጋጅ",
                Regex("\\s*(?:አጸዳለ[ሁው]|ላጽዳ|ማጽዳት|ለማጽዳት)$") to "አጽዳ",
                Regex("\\s*(?:እማራለ[ሁው]|ልማር|መማር|ለመማር)$") to "ተማር",
                Regex("\\s*(?:እገናኛለ[ሁው]|ልገናኝ|መገናኘት|ለመገናኘት)$") to "ተገናኝ",
                Regex("\\s*(?:እለማመዳለ[ሁው]|ልለማመድ|መለማመድ|ለመለማመድ)$") to "ተለማመድ",
                Regex("\\s*(?:እሰራለ[ሁው]|ልስራ|መስራት|ለመስራት)$") to "ስራ",
            )
            for ((regex, cmd) in rules) {
                if (regex.containsMatchIn(core)) {
                    val prefix = core.replace(regex, "").trim()
                    if (cmd == "ስራ" && (prefix.contains("ስፖርት") || prefix.contains("ጂም") || prefix.contains("ልምምድ"))) {
                        return "ማሳሰቢያ፡ $prefix ለመስራት ሰዓቱ ስለደረሰ በግዜ ሂድ።"
                    }
                    val phrase = "$prefix $cmd".trim()
                    return "ማሳሰቢያ፡ ሰዓቱ ስለደረሰ አሁን ሂድ $phrase።"
                }
            }

            val runRegex = Regex("\\s*(?:እሮጣለ[ሁው]|ልሮጥ|መሮጥ|ለመሮጥ)$")
            if (runRegex.containsMatchIn(core)) {
                val prefix = core.replace(runRegex, "").trim()
                return "ማሳሰቢያ፡ ${"$prefix ለመሮጥ".trim()} ሰዓቱ ስለደረሰ በግዜ ሂድ።"
            }
            val goRegex = Regex("\\s*(?:እሄዳለ[ሁው]|ልሂድ|መሄድ|ለመሄድ)$")
            if (goRegex.containsMatchIn(core)) {
                val prefix = core.replace(goRegex, "").trim()
                val target = if (prefix.isNotEmpty() && !prefix.startsWith("ወደ")) "ወደ $prefix ለመሄድ" else "$prefix ለመሄድ".trim()
                return "ማሳሰቢያ፡ $target ሰዓቱ ስለደረሰ በግዜ ሂድ።"
            }
            if (Regex("\\s*አለብኝ$").containsMatchIn(core)) {
                val prefix = core.replace(Regex("\\s*አለብኝ$"), "").trim()
                if (prefix.isNotEmpty()) return "ማሳሰቢያ፡ $prefix ሰዓቱ ስለደረሰ በግዜ ሂድ።"
            }
            if (core in listOf("ምሳ", "ቁርስ", "እራት", "ምግብ") || Regex("^(?:ምሳ|ቁርስ|እራት|ምግብ)\\s+በግዜ$").matches(core)) {
                return "ማሳሰቢያ፡ ሰዓቱ ስለደረሰ አሁን ሂድ $core ብላ።"
            }
            return "ማሳሰቢያ፡ $core ሰዓቱ ስለደረሰ በግዜ ሂድ።"
        }

        val coreEn = cleanTitle.trimEnd('.', '!', '?')
        val actionEn = coreEn.replace(
            Regex("^(?:i\\s+will|i'll|i\\s+am\\s+going\\s+to|i'm\\s+going\\s+to|i\\s+need\\s+to|i\\s+have\\s+to|i\\s+want\\s+to|go\\s+to)\\s+", RegexOption.IGNORE_CASE),
            ""
        ).trim().ifEmpty { coreEn }
        val verbMatch = Regex("^(?:play|eat|drink|read|study|work|sleep|pray|run|go|take|write|call|buy|clean|learn|meet|practice|exercise|cook|walk|attend)\\b", RegexOption.IGNORE_CASE)
        return if (verbMatch.containsMatchIn(actionEn)) {
            "Reminder: It's time to $actionEn — go on time!"
        } else {
            "Reminder: It's time for $actionEn — go on time!"
        }
    }
}
