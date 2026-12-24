# Gymbo

An Android fitness tracker for workouts, personal records, food and body stats. No account and no ads, and it works fully offline.

Built with Kotlin and Jetpack Compose.

## Screenshots

| Home | Workouts | Personal records |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home.png" width="240" alt="Home screen with section cards, streak, BMI, calorie and protein rings, and an activity heatmap"> | <img src="docs/screenshots/workout.png" width="240" alt="A Push day workout listing exercises with weight, sets and reps"> | <img src="docs/screenshots/records.png" width="240" alt="Bench press record with a progress graph and a list of exercises"> |

| Diet | Personal stats | Light mode, teal theme |
| :---: | :---: | :---: |
| <img src="docs/screenshots/diet.png" width="240" alt="Food logged today measured against calorie and protein targets"> | <img src="docs/screenshots/stats.png" width="240" alt="Body weight graph, BMI, height, age, resting heart rate and VO2 max"> | <img src="docs/screenshots/light.png" width="240" alt="Home screen in light mode with the teal colour theme"> |

*Screenshots use sample data.*

## Features

- **Home:** daily streak, BMI, today's calories and protein, and a heatmap of the days you opened the app.
- **Workouts:** create your own workouts and plan the weight, sets and reps for each exercise, including bodyweight ones.
- **Personal records:** log sets for any exercise and see your best lift over time. Sets with different reps are compared by estimated one-rep max.
- **Diet:** daily calorie and protein targets for weight loss, maintenance or bulking, or set your own. Log food and re-add recent items quickly.
- **Personal stats:** track weight, resting heart rate and VO2 max, with BMI and a body fat estimate.
- **Settings:** light, dark and AMOLED black modes, eight colour themes, kg or lb, kcal or kJ, and a Monday or Sunday week start.

## Getting started

You need Android Studio with the Android 37 SDK platform, and a device or emulator running Android 7.0 (API 24) or newer.

```bash
git clone https://github.com/rynhardt406-spec/Gym-.git
cd Gym-
```

Open the folder in Android Studio and press **Run**, or install from the command line with a device connected:

```bash
./gradlew installDebug
```

The command line needs JDK 17 or newer, and the SDK location set in `ANDROID_HOME` or `local.properties`.

Run the unit tests with:

```bash
./gradlew testDebugUnitTest
```

## Project structure

```
app/src/main/java/com/example/myapplication/
├── MainActivity.kt   App entry point and navigation
├── data/             Models, calculations, view models and on-device storage
└── ui/
    ├── home/         Home screen, widgets and profile sheet
    ├── workouts/     Workout planner
    ├── records/      Personal records and graphs
    ├── diet/         Targets and food log
    ├── stats/        Body stats
    ├── settings/     Settings
    ├── components/   Shared UI and charts
    └── theme/        Colours, type and icons
```

## How the numbers are worked out

| Value | Method |
| --- | --- |
| Estimated one-rep max | Epley formula, with reps capped at 12 |
| Calories | Mifflin–St Jeor BMR × activity level, adjusted for your goal |
| Protein | 1.6–2.2 g per kg of body weight, or 1.8–2.4 g/kg for weight loss |
| BMI | WHO bands for adults, CDC BMI-for-age percentiles for ages 2–19 |
| Body fat | Deurenberg formula, from BMI, age and sex |

These are estimates for general information, not medical advice.

## Privacy

Gymbo doesn't request internet access, and it stores your data on your phone. If Android's system backup is turned on, the app's data may be included in that backup.
