package com.example.myapplication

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.CheckInStore
import com.example.myapplication.data.ProfilePhotoStore
import com.example.myapplication.data.Settings
import com.example.myapplication.data.SettingsStore
import com.example.myapplication.data.ThemeMode
import com.example.myapplication.ui.home.ComingSoonScreen
import com.example.myapplication.ui.home.HomeScreen
import com.example.myapplication.ui.home.ProfileSheet
import com.example.myapplication.ui.settings.SettingsScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents
import androidx.compose.runtime.mutableLongStateOf
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var checkInStore: CheckInStore
    private lateinit var settingsStore: SettingsStore
    private lateinit var photoStore: ProfilePhotoStore

    private var checkIns by mutableStateOf(emptyMap<String, Int>())
    private var settings by mutableStateOf(Settings())
    private var photo by mutableStateOf<ImageBitmap?>(null)

    /** Picks the colours for the Random theme: new on every launch, kept across rotation. */
    private var randomSeed by mutableLongStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        checkInStore = CheckInStore(this)
        settingsStore = SettingsStore(this)
        photoStore = ProfilePhotoStore(this)

        // A fresh launch counts as an open; a rotation (saved state present) does not.
        if (savedInstanceState == null) checkInStore.recordOpen()
        checkIns = checkInStore.counts()
        settings = settingsStore.load()
        randomSeed = savedInstanceState?.getLong(KEY_SEED) ?: Random.nextLong()
        lifecycleScope.launch {
            photo = withContext(Dispatchers.IO) { photoStore.load() }?.asImageBitmap()
        }

        setContent {
            val dark = when (settings.themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            // Status and navigation bar icons follow the app theme, not just the system.
            LaunchedEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            MyApplicationTheme(
                darkTheme = dark,
                amoled = settings.amoled,
                colorTheme = settings.colorTheme,
                randomSeed = randomSeed,
            ) {
                RepApp(
                    checkIns = checkIns,
                    settings = settings,
                    photo = photo,
                    onSettingsChange = ::updateSettings,
                    onPhotoPicked = ::savePhoto,
                    onRemovePhoto = ::removePhoto,
                    onClearHistory = ::clearHistory,
                    onShuffleColors = { randomSeed = Random.nextLong() },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_SEED, randomSeed)
    }

    // Coming back to the app from the background (same activity) is also an open.
    override fun onRestart() {
        super.onRestart()
        checkInStore.recordOpen()
        checkIns = checkInStore.counts()
    }

    private fun updateSettings(new: Settings) {
        settings = new
        settingsStore.save(new)
    }

    private fun savePhoto(uri: Uri) {
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) { photoStore.save(uri) }
            if (saved != null) photo = saved.asImageBitmap()
        }
    }

    private fun removePhoto() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { photoStore.delete() }
            photo = null
        }
    }

    private fun clearHistory() {
        checkInStore.clear()
        checkIns = checkInStore.counts()
    }

    private companion object {
        const val KEY_SEED = "random_seed"
    }
}

private enum class Destination { Home, Gym, Records, Diet, History, Settings }

@Composable
private fun RepApp(
    checkIns: Map<String, Int>,
    settings: Settings,
    photo: ImageBitmap?,
    onSettingsChange: (Settings) -> Unit,
    onPhotoPicked: (Uri) -> Unit,
    onRemovePhoto: () -> Unit,
    onClearHistory: () -> Unit,
    onShuffleColors: () -> Unit,
) {
    var destination by rememberSaveable { mutableStateOf(Destination.Home) }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = destination != Destination.Home) { destination = Destination.Home }
    val back = { destination = Destination.Home }

    // System photo picker: no storage permission needed.
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPhotoPicked(uri)
    }
    val launchPicker = {
        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val openSettings = {
        if (!settings.settingsVisited) onSettingsChange(settings.copy(settingsVisited = true))
        destination = Destination.Settings
    }

    val accents = RepTheme.accents
    when (destination) {
        Destination.Home -> HomeScreen(
            checkIns = checkIns,
            photo = photo,
            name = settings.name,
            showSetupHint = !settings.settingsVisited,
            weekStartsSunday = settings.weekStartsSunday,
            onProfile = { showProfile = true },
            onGym = { destination = Destination.Gym },
            onRecords = { destination = Destination.Records },
            onDiet = { destination = Destination.Diet },
            onHistory = { destination = Destination.History },
        )
        Destination.Gym -> ComingSoonScreen("Workouts", RepIcons.Dumbbell, accents.gym.ink, back)
        Destination.Records -> ComingSoonScreen("Personal records", RepIcons.Trophy, accents.records.ink, back)
        Destination.Diet -> ComingSoonScreen("Diet", RepIcons.Apple, accents.diet.ink, back)
        Destination.History -> ComingSoonScreen("History", RepIcons.History, accents.history.ink, back)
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
