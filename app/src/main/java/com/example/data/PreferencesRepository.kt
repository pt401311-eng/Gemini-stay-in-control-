package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.monkDataStore: DataStore<Preferences> by preferencesDataStore(name = "life_of_monk_prefs")

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Stone"),
    SYSTEM("System")
}

enum class MonkScenicTheme(val label: String, val subtitle: String) {
    SADHNA_HILL("Sadhna Hill", "Mist & moss stillness"),
    SNOW_MOUNTAIN("Snow Mountain", "Monk in silent snow"),
    SEA_VIEW("Sea View", "Calm dawn ocean"),
    KOREAN_BLOSSOM("Pink Blossom", "Korean spring peaks")
}

data class MonkPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val scenicTheme: MonkScenicTheme = MonkScenicTheme.SADHNA_HILL,
    val monkViewActive: Boolean = false,
    val dailyFocusGoalMinutes: Int = 60,
    val waterGoalMl: Int = 2500,
    val hapticsEnabled: Boolean = true,
    val seededStarterData: Boolean = false,
    val pageLayouts: Map<PageKey, List<BoxConfig>> = emptyMap()
) {
    fun layoutFor(page: PageKey): List<BoxConfig> =
        pageLayouts[page] ?: PageLayoutDefaults.defaultLayout(page)
}

class PreferencesRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SCENIC_THEME = stringPreferencesKey("scenic_theme")
        val MONK_VIEW = booleanPreferencesKey("monk_view_active")
        val FOCUS_GOAL = intPreferencesKey("focus_goal_minutes")
        val WATER_GOAL = intPreferencesKey("water_goal_ml")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SEEDED = booleanPreferencesKey("seeded_starter_data")
        val PAGE_LAYOUTS = stringPreferencesKey("page_layouts_json")
    }

    val preferencesFlow: Flow<MonkPreferences> = context.monkDataStore.data.map { p ->
        val rawMode = p[Keys.THEME_MODE]
        val mode = ThemeMode.entries.firstOrNull { it.name == rawMode } ?: ThemeMode.DARK
        val rawScenic = p[Keys.SCENIC_THEME]
        val scenic = MonkScenicTheme.entries.firstOrNull { it.name == rawScenic } ?: MonkScenicTheme.SADHNA_HILL
        val decodedLayouts: Map<PageKey, List<BoxConfig>> = p[Keys.PAGE_LAYOUTS]?.let { raw ->
            runCatching {
                val payload = json.decodeFromString<PageLayoutsPayload>(raw)
                payload.pages.mapNotNull { (k, v) ->
                    val pk = PageKey.entries.firstOrNull { it.name == k } ?: return@mapNotNull null
                    pk to v
                }.toMap()
            }.getOrDefault(emptyMap())
        } ?: emptyMap()

        MonkPreferences(
            themeMode = mode,
            scenicTheme = scenic,
            monkViewActive = p[Keys.MONK_VIEW] ?: false,
            dailyFocusGoalMinutes = p[Keys.FOCUS_GOAL] ?: 60,
            waterGoalMl = p[Keys.WATER_GOAL] ?: 2500,
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            seededStarterData = p[Keys.SEEDED] ?: false,
            pageLayouts = decodedLayouts
        )
    }

    suspend fun getSnapshot(): MonkPreferences = preferencesFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.monkDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setScenicTheme(theme: MonkScenicTheme) {
        context.monkDataStore.edit { it[Keys.SCENIC_THEME] = theme.name }
    }

    suspend fun setMonkViewActive(active: Boolean) {
        context.monkDataStore.edit { it[Keys.MONK_VIEW] = active }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.monkDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setDailyGoals(focusMinutes: Int, waterMl: Int) {
        context.monkDataStore.edit {
            it[Keys.FOCUS_GOAL] = focusMinutes.coerceIn(15, 480)
            it[Keys.WATER_GOAL] = waterMl.coerceIn(1000, 6000)
        }
    }

    suspend fun updatePageLayout(page: PageKey, boxes: List<BoxConfig>) {
        context.monkDataStore.edit { prefs ->
            val currentMap = prefs[Keys.PAGE_LAYOUTS]?.let { raw ->
                runCatching { json.decodeFromString<PageLayoutsPayload>(raw).pages }.getOrDefault(emptyMap())
            } ?: emptyMap()
            val next = currentMap.toMutableMap().apply { put(page.name, boxes) }
            prefs[Keys.PAGE_LAYOUTS] = json.encodeToString(PageLayoutsPayload(next))
        }
    }

    suspend fun resetPageLayout(page: PageKey) {
        context.monkDataStore.edit { prefs ->
            val currentMap = prefs[Keys.PAGE_LAYOUTS]?.let { raw ->
                runCatching { json.decodeFromString<PageLayoutsPayload>(raw).pages }.getOrDefault(emptyMap())
            } ?: emptyMap()
            val next = currentMap.toMutableMap().apply { remove(page.name) }
            prefs[Keys.PAGE_LAYOUTS] = json.encodeToString(PageLayoutsPayload(next))
        }
    }

    suspend fun markSeeded() {
        context.monkDataStore.edit { it[Keys.SEEDED] = true }
    }
}
