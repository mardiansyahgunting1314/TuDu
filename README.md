<img src="app/src/main/ic_launcher-playstore.png" width="96" alt="TuDu icon">

# TuDu

TuDu is a to-do app for Android phones and tablets. It works completely offline: no account, no login and no internet permission.

<p>
  <img src="docs/intro.png" width="200" alt="Introduction screen">
  <img src="docs/home.png" width="200" alt="Task list">
  <img src="docs/new-task.png" width="200" alt="New task form">
  <img src="docs/home-dark.png" width="200" alt="Task list in dark mode">
</p>

<img src="docs/tablet.png" width="820" alt="Task list on a tablet in landscape">

## Features

- Add, edit, complete and delete tasks, with undo after deleting
- Due dates, priorities and notes
- Tasks grouped into Overdue, Today, Upcoming, No due date and Done
- Search, filters and overall progress
- Layouts for phones and tablets, in portrait and landscape
- Indonesian and English, switchable in the introduction and on the About page
- Light and dark mode

## Privacy

TuDu doesn't use the internet. If Android backup is on for your device, Android may save a copy of your tasks to your Google Account.

*Bahasa Indonesia:* TuDu tidak memakai internet. Jika backup Android di perangkatmu aktif, Android dapat menyimpan salinan tugasmu ke akun Google-mu.

## Install

1. Download the APK from the [Releases page](https://github.com/mardiansyahgunting1314/TuDu/releases).
2. Open it on your device and allow installing from this source when Android asks.

Requires Android 6.0 or newer.

## Build

Requires JDK 17 and the Android SDK (API 34).

```bash
sh gradlew :app:assembleDebug
sh gradlew :app:testDebugUnitTest
```

The screen tests write pictures of the app to `app/build/screenshots`.

## License

Open source under the [MIT license](LICENSE).

Made by [Mardiansyah Gunting](https://github.com/mardiansyahgunting1314).
