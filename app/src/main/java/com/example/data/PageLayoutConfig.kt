package com.example.data

import kotlinx.serialization.Serializable

@Serializable
enum class PageKey(val label: String) {
    SANCTUARY("Sanctuary"),
    MONK_VIEW("Monk View"),
    DISCIPLINE("Discipline"),
    BODY("Body"),
    MIND("Mind"),
    PATH("Path")
}

@Serializable
enum class BoxSize(val label: String, val paddingDp: Int, val minHeightDp: Int) {
    SMALL("S", 10, 0),
    MEDIUM("M", 16, 0),
    LARGE("L", 22, 196);

    fun next(): BoxSize = when (this) {
        SMALL -> MEDIUM
        MEDIUM -> LARGE
        LARGE -> SMALL
    }
}

@Serializable
enum class BoxWidth(val label: String) {
    FULL("Full"),
    HALF("Half");

    fun toggle(): BoxWidth = if (this == FULL) HALF else FULL
}

@Serializable
enum class CustomBoxKind(val label: String, val subtitle: String) {
    TEXT("Calm Note", "Intention, quote, or reminder"),
    CHECKLIST("Checklist", "Custom tickable items"),
    COUNTER("Counter", "Tally with daily target"),
    HABIT_PICK("Selected Habits", "Pick habits to show here")
}

@Serializable
data class CustomCheckItem(
    val id: String,
    val text: String,
    val checked: Boolean = false
)

@Serializable
data class BoxConfig(
    val id: String,
    val customKind: CustomBoxKind? = null,
    val customTitle: String? = null,
    val size: BoxSize = BoxSize.MEDIUM,
    val width: BoxWidth = BoxWidth.FULL,
    val hiddenOptions: Set<String> = emptySet(),
    val customText: String = "",
    val customItems: List<CustomCheckItem> = emptyList(),
    val counterValue: Int = 0,
    val counterTarget: Int = 10,
    val selectedHabitIds: Set<Long> = emptySet()
) {
    fun shows(optionKey: String): Boolean = optionKey !in hiddenOptions
}

@Serializable
data class PageLayoutsPayload(
    val pages: Map<String, List<BoxConfig>> = emptyMap()
)

data class BoxOptionDef(
    val key: String,
    val label: String
)

data class BuiltInBoxSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val defaultSize: BoxSize = BoxSize.MEDIUM,
    val options: List<BoxOptionDef> = emptyList()
)

object PageLayoutDefaults {
    val catalog: Map<PageKey, List<BuiltInBoxSpec>> = mapOf(
        PageKey.SANCTUARY to listOf(
            BuiltInBoxSpec(
                id = "banner",
                title = "Scenic Banner",
                subtitle = "Calm mountain/sea view header",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("overline", "Theme label"),
                    BoxOptionDef("quote", "Peaceful line")
                )
            ),
            BuiltInBoxSpec(
                id = "score",
                title = "Daily Monk Score",
                subtitle = "0–100 score ring & breakdown",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("ring", "Score ring"),
                    BoxOptionDef("breakdown", "Category scores"),
                    BoxOptionDef("summary", "Habits & water summary"),
                    BoxOptionDef("monk_button", "Enter Monk View button")
                )
            ),
            BuiltInBoxSpec(
                id = "sacred_task",
                title = "1 Sacred Task",
                subtitle = "Primary daily focus target",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("notes", "Task notes"),
                    BoxOptionDef("schedule", "Alarm/timer badge"),
                    BoxOptionDef("timer_btn", "Timer button"),
                    BoxOptionDef("alarm_btn", "Alarm button")
                )
            ),
            BuiltInBoxSpec(
                id = "quick_capture",
                title = "Quick Capture",
                subtitle = "Add tasks, habits, or notes",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("target_tabs", "Task / Habit / Note tabs"),
                    BoxOptionDef("schedule_btn", "Alarm & timer icon"),
                    BoxOptionDef("set_sacred_btn", "Set Sacred button")
                )
            ),
            BuiltInBoxSpec(
                id = "secondary_tasks",
                title = "Secondary Tasks",
                subtitle = "Daily task list",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("completed", "Show completed tasks"),
                    BoxOptionDef("schedule", "Alarm/timer badges"),
                    BoxOptionDef("timer_btn", "Timer buttons"),
                    BoxOptionDef("alarm_btn", "Alarm buttons"),
                    BoxOptionDef("promote_btn", "Promote to Sacred star")
                )
            ),
            BuiltInBoxSpec(
                id = "close_day",
                title = "Close Day Ritual",
                subtitle = "Carry forward & takeaway",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("takeaway", "Takeaway preview"),
                    BoxOptionDef("button", "Close Day button")
                )
            )
        ),
        PageKey.MONK_VIEW to listOf(
            BuiltInBoxSpec(
                id = "banner",
                title = "Scenic Banner",
                subtitle = "Calm horizon strip",
                defaultSize = BoxSize.SMALL,
                options = listOf(
                    BoxOptionDef("overline", "Theme label"),
                    BoxOptionDef("quote", "Peaceful line")
                )
            ),
            BuiltInBoxSpec(
                id = "sacred_task",
                title = "Today's Sacred Task",
                subtitle = "Single focus task",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(BoxOptionDef("notes", "Task notes"))
            ),
            BuiltInBoxSpec(
                id = "timer",
                title = "Active Timer",
                subtitle = "Focus & Box-Breathing timer",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("switcher", "Focus / Breathing switch"),
                    BoxOptionDef("presets", "Duration presets")
                )
            ),
            BuiltInBoxSpec(
                id = "checkins",
                title = "Core Daily Check-ins",
                subtitle = "Habits & body essentials",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("habits", "Daily habits"),
                    BoxOptionDef("water", "Water quick-add"),
                    BoxOptionDef("movement_sleep", "Movement & sleep summary")
                )
            ),
            BuiltInBoxSpec(
                id = "score",
                title = "Daily Monk Score",
                subtitle = "Score ring & parts",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("ring", "Score ring"),
                    BoxOptionDef("breakdown", "Category scores")
                )
            )
        ),
        PageKey.DISCIPLINE to listOf(
            BuiltInBoxSpec(
                id = "habits",
                title = "Positive Habits",
                subtitle = "Daily habits & 7-day bars",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("add_button", "Add Habit button"),
                    BoxOptionDef("streak", "Streak count"),
                    BoxOptionDef("history_bar", "7-day history strip")
                )
            ),
            BuiltInBoxSpec(
                id = "impulse",
                title = "Impulse Control",
                subtitle = "Abstinence & Pause & Reset",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("add_button", "Add Tracker button"),
                    BoxOptionDef("best_streak", "Best streak label"),
                    BoxOptionDef("reset_button", "Pause & Reset button")
                )
            ),
            BuiltInBoxSpec(
                id = "reset_log",
                title = "Recent Reset Reflections",
                subtitle = "Calm trigger journal",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(BoxOptionDef("notes", "Reflection notes"))
            )
        ),
        PageKey.BODY to listOf(
            BuiltInBoxSpec(
                id = "water",
                title = "Water",
                subtitle = "Hydration quick taps",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("percent", "Percent badge"),
                    BoxOptionDef("progress_bar", "Progress bar"),
                    BoxOptionDef("minus_btn", "-250 button")
                )
            ),
            BuiltInBoxSpec(
                id = "workout",
                title = "Workout / Walk",
                subtitle = "Movement minutes & note",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("note_field", "Activity note input"),
                    BoxOptionDef("presets", "+15/+30/+45 buttons")
                )
            ),
            BuiltInBoxSpec(
                id = "sleep",
                title = "Sleep",
                subtitle = "Hours & sleep quality",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(BoxOptionDef("quality", "Quality score"))
            ),
            BuiltInBoxSpec(
                id = "breathing",
                title = "Breathing Timer",
                subtitle = "Box & 4-7-8 pacing",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(BoxOptionDef("patterns", "Pattern selector"))
            ),
            BuiltInBoxSpec(
                id = "measurements",
                title = "Measurements",
                subtitle = "Weight & body metrics",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(BoxOptionDef("notes", "Measurement notes"))
            )
        ),
        PageKey.MIND to listOf(
            BuiltInBoxSpec(
                id = "timer",
                title = "Focus & Reading Timer",
                subtitle = "Study timer & link chips",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(BoxOptionDef("link_row", "Link Timer To chips"))
            ),
            BuiltInBoxSpec(
                id = "books",
                title = "Books & Courses",
                subtitle = "Active reading progress",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("author", "Author / source"),
                    BoxOptionDef("progress_bar", "Progress bar")
                )
            ),
            BuiltInBoxSpec(
                id = "skills",
                title = "Skills",
                subtitle = "Logged practice hours",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("quick_log", "+30m quick log"),
                    BoxOptionDef("progress_bar", "Progress bar")
                )
            ),
            BuiltInBoxSpec(
                id = "notes",
                title = "Notes",
                subtitle = "Instant searchable notes",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("search_bar", "Search input"),
                    BoxOptionDef("tags", "Note tags"),
                    BoxOptionDef("content", "Note body preview")
                )
            )
        ),
        PageKey.PATH to listOf(
            BuiltInBoxSpec(
                id = "life_summary",
                title = "Life Reflection & Lake",
                subtitle = "Insights, strengths, trajectory & next step",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("lake_art", "Slow lake 16:9 hero"),
                    BoxOptionDef("insights", "Card 1: Insights from data"),
                    BoxOptionDef("pillars", "Card 1: 4-pillar balance bars"),
                    BoxOptionDef("strengths", "Card 2: Strong points"),
                    BoxOptionDef("weaknesses", "Card 2: Weak points"),
                    BoxOptionDef("trajectory", "Card 3: Where life is leading"),
                    BoxOptionDef("next_step", "Card 4: Motivation & next step"),
                    BoxOptionDef("preview_tabs", "Scene preview chips")
                )
            ),
            BuiltInBoxSpec(
                id = "goals",
                title = "Goals",
                subtitle = "30/90/365-day goals",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("description", "Goal description"),
                    BoxOptionDef("progress_bar", "Progress bar"),
                    BoxOptionDef("adjust_buttons", "-10% / +10% buttons")
                )
            ),
            BuiltInBoxSpec(
                id = "wins",
                title = "Wins & Milestones",
                subtitle = "Recorded victories",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(BoxOptionDef("detail", "Win details"))
            ),
            BuiltInBoxSpec(
                id = "assessment",
                title = "Weekly Self-Assessment",
                subtitle = "Weekly check-in & history",
                defaultSize = BoxSize.MEDIUM,
                options = listOf(
                    BoxOptionDef("sliders", "Score sliders"),
                    BoxOptionDef("reflection", "Reflection inputs"),
                    BoxOptionDef("previous_weeks", "Previous weeks log")
                )
            )
        )
    )

    fun defaultLayout(page: PageKey): List<BoxConfig> =
        catalog[page].orEmpty().map { BoxConfig(id = it.id, size = it.defaultSize) }

    fun specFor(page: PageKey, boxId: String): BuiltInBoxSpec? =
        catalog[page]?.firstOrNull { it.id == boxId }

    fun titleFor(page: PageKey, box: BoxConfig): String =
        box.customTitle?.takeIf { it.isNotBlank() }
            ?: box.customKind?.label
            ?: specFor(page, box.id)?.title
            ?: box.id
}
