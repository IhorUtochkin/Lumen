# Lumen

Lumen is an Android habit and wellness tracker with a small firefly called Lumi. Lumi glows brighter the more habits you keep, gets sleepy when your room goes dark, and cheers when everything for the day is done.

Built with Kotlin and Jetpack Compose for the Year 3 Mobile Application Development module.

- Clickable prototype (Figma): [open the prototype](https://www.figma.com/proto/wSDKIlf3QrvCl4Al4n3Via/Lumen-%E2%80%93-Design?node-id=25-156&page-id=2%3A6&starting-point-node-id=25%3A156&scaling=scale-down)
- Minimum Android version: 8.0 (API 26), target API 37

## Features

| Area | What it does |
| --- | --- |
| Onboarding | First launch only. Pick starter habits (Drink water, Walk 8,000 steps, Read 10 pages and more) and allow step counting. |
| Today | Habits scheduled today with progress, streaks and a one-tap check button. A live steps card when the step counter is on. Lumi's mood follows your progress and the light around you. |
| Habits (CRUD) | Create, read, update and delete habits: name, icon, category, daily target, unit, repeat days, reminder on/off. Delete asks first. |
| Habit detail | Stats, a month calendar of done / missed days, recent check-ins with photos, moods and notes. |
| Photo check-in | CameraX viewfinder, front/back camera, gallery import through the Photo Picker, mood and a note. |
| Insights | Week, month and all-time completion, best streak, check-in count, a bar chart and a per-habit list. |
| Settings | Theme (System, Light, Dark, Adaptive), daily reminder and time, sensor switches, background check with "Run now", delete all data. Saved with DataStore. |
| Motion | The check button fills, draws its tick and throws sparks. Counts and stats roll to new values, Lumi floats with a pulsing glow, and Lumi's messages fade in word by word. Confetti bursts when the last habit of the day is done, form errors shake, and scrolling screens fade at their edges. |

Every screen has a portrait and a landscape layout (navigation bar in portrait, navigation rail in landscape), and works in light and dark theme.

## Sensors

- **Step counter** (`TYPE_STEP_COUNTER`). Steps since the last reading are added to today's tally, which is saved in DataStore. Habits that track steps get one sensor check-in per day that updates as you walk, so a "Walk 8,000 steps" habit ticks itself off. Needs the Activity recognition permission on Android 10 and later.
- **Light sensor** (`TYPE_LIGHT`). The Adaptive theme turns dark below 20 lux and light again above 40 lux, so it doesn't flicker near the threshold. In low light Lumi gets sleepy and suggests winding down. Settings shows the live lux reading.

Both sensors are optional (`required="false"`). If a phone has no such sensor, Settings and Onboarding say so and the app keeps working.

## Background work

WorkManager runs a daily check at the reminder time (default 8:00 PM, only when the battery is not low). If any habits with reminders are still open, Lumi posts a notification listing them. Settings shows when the check last ran and how many habits were open, and "Run now" starts it straight away. Notifications need the Notifications permission on Android 13 and later.

## Architecture

- Single activity, Jetpack Compose with Material 3, type-safe Navigation Compose routes.
- MVVM: each screen has a ViewModel exposing a `StateFlow` UI state, a stateful `XScreen` and a stateless `XContent` composable that the tests drive directly.
- Repository pattern with manual dependency injection through `AppContainer`.
- Room database (version 2, auto-migration from 1) for habits and check-ins; DataStore Preferences for settings and the step tally.

```
data/        repositories, stats calculator
  local/       Room database, DAOs, converters
  model/       Habit, CheckIn and stats types
  reminders/   WorkManager worker, scheduler, notification
  sensors/     step counter, light sensor, permissions
  settings/    DataStore settings
ui/
  today/ habit/ checkin/ insights/ settings/ onboarding/
  components/  Lumi, progress ring, shared parts
  navigation/  routes and NavHost
  theme/       colours and type
```

## Tech stack

Kotlin 2.2, Jetpack Compose (BOM 2026.02.01) and Material 3, Navigation Compose 2.10, Lifecycle and ViewModel 2.11, Room 2.8, DataStore 1.3, WorkManager 2.12, CameraX 1.6, Coil 3.4, Coroutines and Flow 1.10.

## Testing

- **Unit tests (JVM), 129 tests:** ViewModels (with fake repositories and a test dispatcher), stats and insights calculators, step tally, light thresholds, sensor repository, reminder check.
- **Instrumented tests, 87 tests:** Room DAOs and repository, the 1 to 2 database migration, DataStore, WorkManager scheduling, and Compose UI tests for every screen.

```
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

## Build and run

1. Open the project in Android Studio and let Gradle sync.
2. Run the `app` configuration on a phone or an emulator.
3. On the emulator, the light sensor can be changed in Extended controls > Virtual sensors. The emulator has no step counter, so steps need a real phone.

## Known limitations

- Steps are counted while the app is open. Steps taken while it is closed are added at the next reading, and they count for that day.
- The daily reminder uses a periodic WorkManager job, so it can arrive a little after the set time, and it waits while the battery is low.
- A photo taken just before the app is closed without saving stays in the app's private storage.

## Credits

- Fonts: [Fredoka](https://fonts.google.com/specimen/Fredoka) and [Nunito Sans](https://fonts.google.com/specimen/Nunito+Sans), SIL Open Font License 1.1.
- Icons: [Material Symbols Rounded](https://fonts.google.com/icons), Apache License 2.0.
- Colour scheme generated with Material Theme Builder.
- Lumi the firefly is an original character designed for this project. The launcher icon artwork was generated with OpenAI's image model from the Lumi design.

## Author

Ihor Utochkin
