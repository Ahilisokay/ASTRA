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
<img width="629" height="1280" alt="83f5a627-e7d7-449c-ad0f-eaa5200003d8" src="https://github.com/user-attachments/assets/0cde13ad-4883-4b2a-99d2-6d49ad791c1f" />
<img width="635" height="1280" alt="c4aef610-04fd-46bd-9462-b2fe7dbfb9be" src="https://github.com/user-attachments/assets/aeded43c-e34a-427b-8b53-01961cd392e4" />
<img width="1271" height="2569" alt="05b6960f-376f-4ebc-857f-432d4145d963" src="https://github.com/user-attachments/assets/2b336db2-b141-46af-b689-ed3c201c7265" />



