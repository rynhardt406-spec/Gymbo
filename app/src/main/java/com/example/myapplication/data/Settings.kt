package com.example.myapplication.data

import android.content.Context

enum class ThemeMode { System, Light, Dark }
enum class WeightUnit { Kg, Lb }
enum class EnergyUnit { Kcal, Kj }

/** Accent colour for buttons and icons. Classic is the design system's lime/orange split. */
enum class ColorTheme { Purple, Blue, Pink, Teal, Orange, Lime, Classic, Random }

data class Settings(
    val name: String = "",
    val themeMode: ThemeMode = ThemeMode.Dark,
    val amoled: Boolean = false,
    val colorTheme: ColorTheme = ColorTheme.Purple,
    val weightUnit: WeightUnit = WeightUnit.Kg,
    val energyUnit: EnergyUnit = EnergyUnit.Kcal,
    val weekStartsSunday: Boolean = false,
    /** False until Settings has been opened once; drives the "set up your profile" prompt. */
    val settingsVisited: Boolean = false,
    val dietGoal: DietGoal = DietGoal.Maintain,
    val activity: ActivityLevel = ActivityLevel.Moderate,
)

/** Saves [Settings] in SharedPreferences on this device. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(): Settings {
        val d = Settings()
        return Settings(
            name = prefs.getString("name", d.name) ?: d.name,
            themeMode = enumOr(prefs.getString("theme", null), d.themeMode),
            amoled = prefs.getBoolean("amoled", d.amoled),
            colorTheme = enumOr(prefs.getString("color_theme", null), d.colorTheme),
            weightUnit = enumOr(prefs.getString("weight_unit", null), d.weightUnit),
            energyUnit = enumOr(prefs.getString("energy_unit", null), d.energyUnit),
            weekStartsSunday = prefs.getBoolean("week_starts_sunday", d.weekStartsSunday),
            settingsVisited = prefs.getBoolean("settings_visited", d.settingsVisited),
            dietGoal = enumOr(prefs.getString("diet_goal", null), d.dietGoal),
            activity = enumOr(prefs.getString("activity", null), d.activity),
        )
    }

    fun save(s: Settings) {
        prefs.edit()
            .putString("name", s.name)
            .putString("theme", s.themeMode.name)
            .putBoolean("amoled", s.amoled)
            .putString("color_theme", s.colorTheme.name)
            .putString("weight_unit", s.weightUnit.name)
            .putString("energy_unit", s.energyUnit.name)
            .putBoolean("week_starts_sunday", s.weekStartsSunday)
            .putBoolean("settings_visited", s.settingsVisited)
            .putString("diet_goal", s.dietGoal.name)
            .putString("activity", s.activity.name)
            .apply()
    }

    private inline fun <reified E : Enum<E>> enumOr(value: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == value } ?: default
}
