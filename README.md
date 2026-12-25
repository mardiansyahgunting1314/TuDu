# TuDu

TuDu is an Android app planned for managing daily tasks. This repository contains the interface up to the login page: welcome, login and register screens with navigation between them. Authentication and task features are not implemented.

## About the project

This application is my first project. In it I tried to implement a relative layout. I only built TuDu up to the login page. In the future I will continue developing the application in a different project.

## Features

- Welcome screen with Login and Register buttons
- Login screen with email and password fields
- Register screen with full name, email, password and password confirmation fields
- Navigation between the three screens, including back icons
- Poppins font

## Download

APK file: https://drive.google.com/file/d/1T3AjIU9glPxT4dbEoxYvKyds9I6vsQJh/view?usp=share_link

## Prototype

Figma file: https://www.figma.com/file/baHfDAeLyvySRlXdYlirt1/Mobile-Design?node-id=0%3A1&t=4TsohUSTjC3k7xaL-1

![image](https://user-images.githubusercontent.com/74137303/210129006-73986657-f798-4e7f-8d28-f9dec1b599e5.png)

## Screenshots

### Splash screen

![image](https://user-images.githubusercontent.com/74137303/210129331-32bfbce1-9eb9-44fa-ac88-f9029cbd1bc7.png)

### Register screen

![image](https://user-images.githubusercontent.com/74137303/210129342-57d54abb-759d-44d5-b3c5-f468dc58042f.png)

### Login screen

![image](https://user-images.githubusercontent.com/74137303/210129356-2b4320b9-0fa3-4bde-b8d4-fb693ab0f04a.png)

## Tech stack

- Kotlin 1.7.20, with `kotlin-android-extensions` synthetics (deprecated)
- Android Gradle Plugin 7.3.1, Gradle 7.4
- XML layouts using RelativeLayout
- Material Components 1.7.0, AppCompat 1.5.1

## Requirements

- Android Studio with Android SDK 32
- A JDK supported by Android Gradle Plugin 7.3 (JDK 11)
- A device or emulator running Android 5.0 (API 21) or later

## Getting started

```bash
git clone https://github.com/mardiansyahgunting1314/TuDu.git
```

Open the `TuDu` folder in Android Studio, let Gradle sync, then run the `app` configuration.

## Project structure

```
app/src/main/
├── java/com/arboy/tudu/
│   ├── MainActivity.kt        # Welcome screen
│   ├── LoginActivity.kt
│   └── RegisterActivity.kt
└── res/                       # Layouts, images, fonts, colors
```

## Known issues

- The Login and Register submit buttons on the form screens do nothing.
- The second field on the login screen has the hint "Confirm Password" and does not mask input.
