# ✨ Astra — Personal Android App Discovery & Update Hub

Astra provides a simple way to search through a selected list of JSON-defined apps, check which apps are currently installed (on your phone) and then install (or upgrade) apps from GitHub Releases.
---

## Overview

Astra downloads a remote list of apps (defined in ‘apps.json’) and identifies the most recent GitHub release (and corresponding .apk file) for each. It then checks these against apps that are installed on your phone. When you select to install/upgrade any app(s), Astra downloads the corresponding APK file (storing it in its own local storage area) and uses FileProvider to transfer it to Androids’ package installer service for installation.
---

## Key Features

GitHub Release lookup – automatically finds the most recent GitHub release and .apk file for each app in the apps list.
Offline access – stores most recently downloaded apps list locally (in SharedPreferences). If there is no network connection then a pop-up message indicates that Astra is working offline.
Check installed apps / upgrades – compares versions of apps (from the remote list) with those installed on your phone. Tabs allow you to view All, Upgrades and Installed apps.
Astra upgrade notification – shows a fixed position pop-up at the top of the screen to notify you when a more recent version of Astra is present in the apps list (and available for upgrade).
Multi app upgrade queue – allows you to queue up several apps for upgrade. Should any upgrade encounters an error, Astra will continue to process subsequent queued upgrades. Any upgrade can be cancelled – and partially downloaded files removed – by simply tapping on it.
App information – provides details relating to each app including package name, installed version (compared to latest version), release details and a direct link to the apps GitHub Releases. This information is shown in a bottom sheet pop-up.
Dark Material 3 – created using Jetpack Compose and with a bespoke dark theme.
---

## Tech Stack

Language – Kotlin (2.0.21) (with target version Java 17)
UI – Jetpack Compose (compose-bom:2024.12.01), Material 3
Architecture – AndroidX ViewModel, StateFlow and lifecycle-runtime-compose
Async processing & networking – Kotlin Coroutines (kotlinx-coroutines-android), HttpURLConnection and org.json
Testing – JUnit 4
Android – minSdk 26 (Android 8.0+) targetSdk 34 compileSdk 35
---

## Installation (For Users)

Download the latest .apk file from the Releases section of this project.
Install the .apk on your Android phone.
If asked by Android to ‘Install unknown apps’, permit this (for both your browser/file management application and also for Astra – to enable installation of apps from the apps list).
---

## Building from Source (For Developers)

Clone this project and load into Android Studio (or build from the command line):
```bash
./gradlew assembleDebug
```
(Note – On Windows, use .\gradlew.bat assembleDebug instead.)
Run the unit tests using:
```bash
./gradlew testDebugUnitTest
```
.Create a keystore.properties file (in the projects top level directory) to provide details of your signing key (storeFile, storePassword, keyAlias and keyPassword) – note that this file is deliberately not included in source control (via .gitignore). Unsigned release builds (using ./gradlew assembleRelease) will function correctly without needing this file. For signed release builds however, you will need to define keystore details in keystore.properties.
---

## Privacy & Permissions

No analytics, monitoring or advertising is included within Astra. Permissions required by Astra (as defined in AndroidManifest.xml) are only used for the following purposes:

INTERNET – to download the remote apps list (apps.json), GitHub release details, app icons and .apk files.
REQUEST_INSTALL_PACKAGES – to enable Astra to transfer downloaded .apk files to Android’s package installer service for installation.
QUERY_ALL_PACKAGES – to locally query (using PackageManager) which apps from the apps list are installed on your phone, and to determine if upgrades are available for them. No information about installed apps is ever transmitted away from your phone.
---

## Screenshots

<p align="center">
  <img src="https://github.com/user-attachments/assets/8698ec27-a4d3-488e-8489-fab60bd0ccb6" width="250" alt="Astra Catalog Home" />
<img width="250" height="2564" alt="8f47a1ca-42c5-4aac-83f0-b267aebbc4fd" src="https://github.com/user-attachments/assets/9e01254d-af27-41aa-b9e3-82a21dd8bf39" />
  <img src="https://github.com/user-attachments/assets/7747fa96-a17f-464c-9365-d00d570b929d" width="250" alt="Astra App Details" />
</p>





