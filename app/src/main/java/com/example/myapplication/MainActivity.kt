package com.example.myapplication

import com.example.myapplication.data.BodyStatsViewModel
import com.example.myapplication.data.bmiResult
import com.example.myapplication.data.dailyTargets
import com.example.myapplication.ui.home.DietToday
import com.example.myapplication.ui.stats.StatsScreen
import com.example.myapplication.ui.diet.DietScreen
import com.example.myapplication.data.FoodLogViewModel
import com.example.myapplication.data.PersonalRecordsViewModel
import com.example.myapplication.ui.records.PersonalRecordsScreen
import com.example.myapplication.data.WorkoutsViewModel
import com.example.myapplication.ui.workouts.WorkoutsScreen
import kotlinx.coroutines.delay
import java.util.Calendar
import com.example.myapplication.ui.theme.LightRepColors
import com.example.myapplication.ui.theme.DarkRepColors
import com.example.myapplication.ui.theme.AmoledRepColors
import com.example.myapplication.data.dayKey
import com.example.myapplication.data.ProfilePhotoViewModel
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.graphics.toArgb
import androidx.activity.viewModels
import android.os.SystemClock
import android.os.Build
import android.graphics.drawable.ColorDrawable
import android.content.res.Configuration
import android.app.UiModeManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.CheckInStore
import com.example.myapplication.data.Settings
import com.example.myapplication.data.SettingsStore
import com.example.myapplication.data.ThemeMode
import com.example.myapplication.ui.home.HomeScreen
import com.example.myapplication.ui.home.ProfileSheet
import com.example.myapplication.ui.settings.SettingsScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import androidx.compose.runtime.mutableLongStateOf
import kotlin.random.Random
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var checkInStore: CheckInStore
    private lateinit var settingsStore: SettingsStore
    private val photoModel: ProfilePhotoViewModel by viewModels()
    private val recordsModel: PersonalRecordsViewModel by viewModels()
    private val statsModel: BodyStatsViewModel by viewModels()
    private val foodModel: FoodLogViewModel by viewModels()
    private val workoutsModel: WorkoutsViewModel by viewModels()

    private var checkIns by mutableStateOf(emptyMap<String, Int>())
    private var settings by mutableStateOf(Settings())

    /** Today's date key. Updated on resume and at midnight so the header and heatmap roll over. */
    private var today by mutableStateOf(todayKey())

    /** Day of the last recorded open, so the first time the app is in front on a new day counts. */
    private var lastRecordedDay: String? = null

    /** When the app last left the screen, to tell a real return from a quick unlock. */
    private var stoppedAt = 0L

    /** True while our own photo picker is showing; coming back from it isn't a new open. */
    private var pickerOpen = false

    /** Picks the colours for the Random theme: new on every launch, kept across rotation. */
    private var randomSeed by mutableLongStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        checkInStore = CheckInStore(this)
        settingsStore = SettingsStore(this)
        settings = settingsStore.load()
        // The system persists this; re-applying the same value on a cold start is a no-op.
        if (savedInstanceState == null) applyNightMode(settings.themeMode)

        // A fresh launch counts as an open; a rotation (saved state present) does not.
        if (savedInstanceState == null) {
            recordOpen()
        } else {
            lastRecordedDay = savedInstanceState.getString(KEY_LAST_DAY)
            checkIns = checkInStore.counts()
        }
        randomSeed = savedInstanceState?.getLong(KEY_SEED) ?: Random.nextLong()

        // Edge-to-edge and the window colour are set before the first frame, from the saved
        // theme, so there's no flash of the wrong background or system bars.
        applySystemBars(isDark(settings.themeMode, systemDark()))

        // While the app is on screen, roll over to the new day at midnight. Checked at least
        // once a minute rather than with one long wait, so a clock or time zone change while
        // the app is open is caught too (the home rings show today's food from this).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(minOf(millisUntilMidnight() + 1_000, 60_000L))
                    onNewDayIfNeeded()
                }
            }
        }

        setContent {
            val dark = isDark(settings.themeMode, isSystemInDarkTheme())
            // Later theme changes (from Settings) update the bars and window colour too.
            LaunchedEffect(dark, settings.amoled) { applySystemBars(dark) }
            MyApplicationTheme(
                darkTheme = dark,
                amoled = settings.amoled,
                colorTheme = settings.colorTheme,
                randomSeed = randomSeed,
            ) {
                RepApp(
                    checkIns = checkIns,
                    settings = settings,
                    today = today,
                    photo = photoModel.photo,
                    records = recordsModel,
                    stats = statsModel,
                    food = foodModel,
                    workouts = workoutsModel,
                    onSettingsChange = ::updateSettings,
                    onPickerLaunched = { pickerOpen = true },
                    onPhotoPicked = { uri ->
                        pickerOpen = false
                        if (uri != null) photoModel.save(uri)
                    },
                    onRemovePhoto = photoModel::remove,
                    onClearHistory = ::clearHistory,
                    onShuffleColors = { randomSeed = Random.nextLong() },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_SEED, randomSeed)
        outState.putString(KEY_LAST_DAY, lastRecordedDay)
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = SystemClock.elapsedRealtime()
    }

    // Coming back after real time away counts as a new open. Returning from our own photo
    // picker, or a quick screen-off/unlock, does not.
    override fun onRestart() {
        super.onRestart()
        val away = SystemClock.elapsedRealtime() - stoppedAt
        if (!pickerOpen && away >= MIN_AWAY_MS) recordOpen()
    }

    override fun onResume() {
        super.onResume()
        onNewDayIfNeeded()
    }

    /** Records the first open of a new day (e.g. the app was left open past midnight). */
    private fun onNewDayIfNeeded() {
        val now = todayKey()
        if (now != today) today = now
        if (lastRecordedDay != now) recordOpen()
    }

    private fun recordOpen() {
        checkInStore.recordOpen()
        lastRecordedDay = todayKey()
        today = lastRecordedDay!!
        checkIns = checkInStore.counts()
    }

    private fun updateSettings(new: Settings) {
        val modeChanged = new.themeMode != settings.themeMode
        settings = new
        settingsStore.save(new)
        if (modeChanged) applyNightMode(new.themeMode)
    }

    private fun systemDark(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun applySystemBars(dark: Boolean) {
        val style = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        val bg = when {
            !dark -> LightRepColors.bg
            settings.amoled -> AmoledRepColors.bg
            else -> DarkRepColors.bg
        }
        window.setBackgroundDrawable(ColorDrawable(bg.toArgb()))
    }

    /**
     * On Android 12+, tells the system which mode the app uses so the launch screen
     * (drawn before any app code runs) already has the right background colour.
     */
    private fun applyNightMode(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val manager = getSystemService(UiModeManager::class.java) ?: return
        val wanted = when (mode) {
            ThemeMode.System -> UiModeManager.MODE_NIGHT_AUTO
            ThemeMode.Light -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.Dark -> UiModeManager.MODE_NIGHT_YES
        }
        manager.setApplicationNightMode(wanted)
    }

    private fun clearHistory() {
        checkInStore.clear()
        checkIns = checkInStore.counts()
    }

    private companion object {
        const val KEY_SEED = "random_seed"
        const val KEY_LAST_DAY = "last_recorded_day"

        /** Time away after which coming back counts as a new open. */
        const val MIN_AWAY_MS = 5 * 60 * 1000L
    }
}

private fun todayKey(): String = dayKey(Calendar.getInstance())

private fun isDark(mode: ThemeMode, systemDark: Boolean) = when (mode) {
    ThemeMode.System -> systemDark
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

private fun millisUntilMidnight(): Long {
    val now = Calendar.getInstance()
    val midnight = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    return midnight.timeInMillis - now.timeInMillis
}

private enum class Destination { Home, Gym, Records, Diet, Stats, Settings }

@Composable
private fun RepApp(
    checkIns: Map<String, Int>,
    settings: Settings,
    today: String,
    photo: ImageBitmap?,
    records: PersonalRecordsViewModel,
    stats: BodyStatsViewModel,
    food: FoodLogViewModel,
    workouts: WorkoutsViewModel,
    onSettingsChange: (Settings) -> Unit,
    onPickerLaunched: () -> Unit,
    onPhotoPicked: (Uri?) -> Unit,
    onRemovePhoto: () -> Unit,
    onClearHistory: () -> Unit,
    onShuffleColors: () -> Unit,
) {
    var destination by rememberSaveable { mutableStateOf(Destination.Home) }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    // Personal stats can be opened from Diet; Back then returns there instead of Home.
    var statsReturnsTo by rememberSaveable { mutableStateOf(Destination.Home) }
    BackHandler(enabled = destination != Destination.Home) {
        destination = if (destination == Destination.Stats) statsReturnsTo else Destination.Home
    }
    val back = { destination = Destination.Home }

    // System photo picker: no storage permission needed.
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        onPhotoPicked(uri)
    }
    val launchPicker = {
        onPickerLaunched()
        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val openSettings = {
        if (!settings.settingsVisited) onSettingsChange(settings.copy(settingsVisited = true))
        destination = Destination.Settings
    }

    // The latest settings, for callbacks that can run later than the screen that made them
    // (e.g. Undo on a snackbar): copying a stale [settings] would undo any change made since.
    val currentSettings by rememberUpdatedState(settings)
    when (destination) {
        Destination.Home -> HomeScreen(
            checkIns = checkIns,
            today = today,
            photo = photo,
            name = settings.name,
            showSetupHint = !settings.settingsVisited,
            weekStartsSunday = settings.weekStartsSunday,
            bmi = stats.stats.bmiResult(),
            diet = run {
                val eaten = food.on(today)
                val goals = dailyTargets(stats.stats, settings.dietGoal, settings.activity, settings.customKcal, settings.customProteinG)
                DietToday(
                    eatenKcal = eaten.sumOf { it.kcal },
                    proteinG = eaten.sumOf { it.proteinG ?: 0.0 },
                    calories = goals.calories,
                    protein = goals.protein,
                    energyUnit = settings.energyUnit,
                )
            },
            onProfile = { showProfile = true },
            onGym = { destination = Destination.Gym },
            onRecords = { destination = Destination.Records },
            onDiet = { destination = Destination.Diet },
            onStats = {
                statsReturnsTo = Destination.Home
                destination = Destination.Stats
            },
        )
        Destination.Gym -> WorkoutsScreen(workouts, records.exercises.map { it.name }, settings.weightUnit, back)
        Destination.Records -> PersonalRecordsScreen(records, settings.weightUnit, back)
        Destination.Diet -> DietScreen(
            stats = stats.stats,
            goal = settings.dietGoal,
            activity = settings.activity,
            weightUnit = settings.weightUnit,
            energyUnit = settings.energyUnit,
            onGoal = { onSettingsChange(settings.copy(dietGoal = it)) },
            onActivity = { onSettingsChange(settings.copy(activity = it)) },
            customKcal = settings.customKcal,
            customProteinG = settings.customProteinG,
            onCustomGoal = { kcal, g -> onSettingsChange(currentSettings.copy(customKcal = kcal, customProteinG = g)) },
            onOpenStats = {
                statsReturnsTo = Destination.Diet
                destination = Destination.Stats
            },
            food = food,
            today = today,
            onBack = back,
        )
        Destination.Stats -> StatsScreen(stats, settings.weightUnit) { destination = statsReturnsTo }
        Destination.Settings -> SettingsScreen(
            settings = settings,
            photo = photo,
            onChange = onSettingsChange,
            onPickPhoto = launchPicker,
            onRemovePhoto = onRemovePhoto,
            onClearHistory = onClearHistory,
            onShuffleColors = onShuffleColors,
            onBack = back,
        )
    }

    if (showProfile && destination == Destination.Home) {
        ProfileSheet(
            photo = photo,
            name = settings.name,
            showSetupHint = !settings.settingsVisited,
            onPickPhoto = launchPicker,
            onRemovePhoto = onRemovePhoto,
            onOpenSettings = openSettings,
            onDismiss = { showProfile = false },
        )
    }
}
