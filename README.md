# BirthdayReminder

A private, fully offline Android app for managing birthdays and never missing a celebration. Built with Kotlin and Jetpack Compose, all data stays on your device — no accounts, internet access, or unnecessary permissions.

## Download

Download the latest APK from the [GitHub Releases](https://github.com/merxzexv/EventReminder/releases) page, open it on your Android device, and install.

## Screenshots

| Onboarding (Welcome) | Onboarding (Bulk Add) | Home |
| :---: | :---: | :---: |
| <img src="screenshots/ss5.jpeg" width="220" alt="Onboarding Welcome" /> | <img src="screenshots/ss4.jpeg" width="220" alt="Onboarding Bulk Add" /> | <img src="screenshots/home.jpeg" width="220" alt="Home" /> |

| Calendar | People | Multi-Selection |
| :---: | :---: | :---: |
| <img src="screenshots/calendar.jpeg" width="220" alt="Calendar" /> | <img src="screenshots/people.jpeg" width="220" alt="People" /> | <img src="screenshots/multi%20selection.jpeg" width="220" alt="Multi-Selection" /> |

| Categories | Settings | Notification Settings |
| :---: | :---: | :---: |
| <img src="screenshots/categories.jpeg" width="220" alt="Categories" /> | <img src="screenshots/settings.jpeg" width="220" alt="Settings" /> | <img src="screenshots/notification%20settings.jpeg" width="220" alt="Notification Settings" /> |

## Key Features

- **Home & Calendar**: View today's birthdays, upcoming celebrations, and browse a monthly calendar.
- **People Management**: Search, sort, filter, and bulk-edit birthdays with ease.
- **Profile Pictures**: Add or manage photos using Android's native Photo Picker.
- **Custom Categories**: Create, customize, recolor, and assign multiple categories to people.
- **Flexible Reminders**: Set default reminder schedules and customize or mute reminders for individual people.
- **Custom Notification Sounds**: Choose built-in sounds, stay silent, or use your favorite device sounds.
- **Reliable Notifications**: Exact alarm scheduling with automatic rescheduling after device restarts and time changes.
- **Backup & Import**: Export JSON backups or CSV lists and restore data through files or pasted text with automatic format detection.
- **Appearance**: Light and Dark themes with Material You dynamic colors.

## Requirements

- **Device**: Android 8.0 (API 26) or higher
- **Build from Source**: Android Studio, JDK 11+, Android SDK (API 26+)

## Privacy

- **100% Offline**: No internet permission, analytics, telemetry, or cloud sync.
- **Local Storage Only**: Birthdays, categories, settings, and profile pictures remain stored privately on your device.
- **Minimal Permissions**: Uses Android's native Photo Picker and file picker without requesting camera or broad storage permissions.

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose (Material 3)
- **Architecture**: MVVM, Coroutines, `StateFlow`
- **Storage**: Local JSON storage, Jetpack DataStore
- **Notifications**: `AlarmManager`, `NotificationChannel`, `RingtoneManager`

## Build From Source

```bash
git clone https://github.com/merxzexv/EventReminder.git
```

Open the project in Android Studio, sync Gradle, and run it on an emulator or physical device.

## License

Licensed under the MIT License.
