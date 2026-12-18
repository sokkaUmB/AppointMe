# AppointMe

<div align="center">

```
     /\                              _       _   __  __       
    /  \   _ __  _ __   ___  (_) _ __ | |_  |  \/  | ___  
   / /\ \ | '_ \| '_ \ / _ \ | || '_ \| __| | |\/| |/ _ \ 
  / ____ \| |_) | |_) | (_) || || | | | |_  | |  | |  __/ 
 /_/    \_\ .__/| .__/ \___/ |_||_| |_|\__| |_|  |_|\___| 
          | |   | |                                       
          |_|   |_|                                       
```

**Smart Android Appointment Manager with Automated SMS Reminders, Calendar Sync & Client CRM**

[![Download APK](https://img.shields.io/badge/Download_APK-v3.5.0-22c55e.svg?logo=android&logoColor=white)](https://github.com/sokkaUmB/AppointMe/releases/latest)
[![Platform](https://img.shields.io/badge/Android-8.0%2B_(API_26--34)-3ddc84.svg?logo=android&logoColor=white)](#-download--install-apk)
[![Stack](https://img.shields.io/badge/Stack-Kotlin_%C2%B7_Jetpack_Compose_%C2%B7_Room-7f52ff.svg)](#-tech-stack--architecture)
[![License: CC BY-NC 4.0](https://img.shields.io/badge/License-CC_BY--NC_4.0-red.svg)](LICENSE.md)
[![Support via Revolut](https://img.shields.io/badge/Support-Revolut-0075eb.svg?logo=revolut&logoColor=white)](https://revolut.me/sokkapkd)
[![Author](https://img.shields.io/badge/Author-sokkaUmB-lightgrey.svg)](#-author--copyright)

<br>

📲 **Latest APK:** [**Download AppointMe v3.5.0**](https://github.com/sokkaUmB/AppointMe/releases/latest)  
🌐 **Read in other languages:** [🇮🇹 **Italiano**](README.it.md)

</div>

---

## 📑 Table of Contents

- [📱 Overview](#-overview)
- [✨ Key Features](#-key-features)
  - [📅 Interactive Calendar & Non-Working Days](#-interactive-calendar--non-working-days)
  - [💬 Automated & Manual SMS Reminders](#-automated--manual-sms-reminders)
  - [📲 Instant Confirmation SMS (Google Calendar + iPhone ICS)](#-instant-confirmation-sms-google-calendar--iphone-ics)
  - [👥 Client CRM, Statistics & Global Search](#-client-crm-statistics--global-search)
  - [💾 Transactional JSON Backup & Restore](#-transactional-json-backup--restore)
- [📦 Download & Install APK](#-download--install-apk)
- [🚀 Build from Source](#-build-from-source)
- [☁️ Apps Script Setup (iPhone `.ics`)](#️-apps-script-setup-iphone-ics)
- [🛠️ Tech Stack & Architecture](#️-tech-stack--architecture)
- [📁 Project Structure](#-project-structure)
- [👤 Author & Copyright](#-author--copyright)
- [☕ Support the Project](#-support-the-project)
- [📄 License](#-license)
- [⚠️ Disclaimer](#️-disclaimer)

---

## 📱 Overview

**AppointMe** (`com.agenda.clienti`) is an Android application built with **Kotlin** and **Jetpack Compose (Material 3)** for professionals, studios, and freelancers who manage client appointments directly from their phone.

It combines a visual calendar, client management, and a reliable **native SMS reminder engine** (`AlarmManager` + `SmsManager`) with instant calendar confirmation links for both Android (Google Calendar) and iPhone (Apple Calendar `.ics` via Google Apps Script) — without relying on paid third-party SMS gateways.

---

## ✨ Key Features

### 📅 Interactive Calendar & Non-Working Days

- **Monthly & Day Views**: Smooth date navigation preserving selected dates across appointment creation and editing.
- **Italian National Holidays**: Built-in Italian holiday highlighting in red (including October 4 — San Francesco).
- **Custom Non-Working Days**: Dedicated dialog to mark and manage custom closing days and holidays.
- **Configurable User Notifications**: Dedicated notification channels with customizable alert sounds.

---

### 💬 Automated & Manual SMS Reminders

- **Scheduled Reminders via `AlarmManager`**: Uses `setAlarmClock` (with automatic `setWindow` fallback for MIUI 12+ devices) and staggered batch scheduling.
- **Dual Reminder System**: Supports both a standard reminder and a configurable **early reminder** (e.g., 5 days before the appointment), with automatic rescheduling if the appointment date or reminder time changes.
- **Dynamic Templates**: Customizable SMS templates supporting dynamic placeholders such as `{month}`.
- **Manual SMS Sending**: Send a single SMS with live preview or trigger bulk SMS sending for an entire day (4-second cadence).
- **Cancellation Confirmations**: Interactive confirmation dialogs to optionally notify clients via SMS when rescheduling or deleting an appointment.

---

### 📲 Instant Confirmation SMS (Google Calendar + iPhone ICS)

- **Android / Google Calendar**: Generates a direct Google Calendar link requiring zero external setup.
- **iPhone / Apple Calendar**: Generates a dynamic `.ics` calendar file via an optional **Google Apps Script** web endpoint (`apps_script/Code.gs`) so Apple Calendar imports the event with the 8:30 AM reminder intact.
- **Privacy-First**: The Apps Script stores no data — appointment details are passed via URL parameters and converted to iCalendar on the fly.

---

### 👥 Client CRM, Statistics & Global Search

- **Client Management**: Import from phone contacts (`READ_CONTACTS`), detect duplicates, and validate phone numbers.
- **Global Search**: Instant search across all appointments and clients.
- **Service Statistics**: Breakdown of appointments grouped by service type.
- **Optional Onboarding**: Guided walkthroughs for first-time setup and permissions.

---

### 💾 Transactional JSON Backup & Restore

- **Local JSON Export/Import**: Saves backups under `/Android/data/com.agenda.clienti/files/`.
- **Atomic Restores**: Uses `Room.withTransaction` to guarantee data consistency during restore operations.

---

## 📦 Download & Install APK

Pre-built APKs are published on the [**GitHub Releases**](https://github.com/sokkaUmB/AppointMe/releases/latest) page:

1. Download **`AppointMe-v3.5.0.apk`** from the [latest release](https://github.com/sokkaUmB/AppointMe/releases/latest).
2. Open the `.apk` file on your Android device (**Android 8.0 Oreo / API 26** or higher).
3. If prompted, allow installation from unknown sources for your browser/file manager.
4. Grant the requested permissions (**SMS**, **Contacts**, **Notifications**, and **Exact Alarms** / **Battery Optimization exemption** for reliable background reminders).

---

## 🚀 Build from Source

```mermaid
flowchart LR
    A["1. Clone Repository"] --> B["2. Build Debug APK"]
    B --> C["3. Run Unit Tests"]
    C --> D["4. Install via ADB"]
```

### Prerequisites
- **JDK 17**
- **Android SDK** (`compileSdk = 34`, `minSdk = 26`, `targetSdk = 34`)

### Commands

```bash
# Clone the repository
git clone https://github.com/sokkaUmB/AppointMe.git
cd AppointMe

# Build the debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Install directly onto a connected Android device via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The compiled APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## ☁️ Apps Script Setup (iPhone `.ics`)

To enable the iPhone `.ics` calendar link inside confirmation SMS messages, deploy the included `apps_script/Code.gs` file on Google Apps Script.  
See [`apps_script/ISTRUZIONI.md`](apps_script/ISTRUZIONI.md) for the step-by-step (~10 minute) setup guide.

---

## 🛠️ Tech Stack & Architecture

- **Language & UI**: Kotlin + Jetpack Compose + Material 3
- **Database**: Room (`DB v6`, migrations `4 → 5`, `5 → 6`, exported schemas in `app/schemas/`)
- **Preferences**: Jetpack DataStore Preferences
- **Scheduling & SMS**: `AlarmManager` (`setAlarmClock` + MIUI fallback), `SmsManager` (API 31+ compatible), `WorkManager`
- **Serialization**: Gson

---

## 📁 Project Structure

```
AppointMe/
├── app/
│   ├── build.gradle.kts        # Android app module configuration (v3.5.0)
│   ├── schemas/                # Exported Room database schemas
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   └── java/com/agenda/clienti/
│       │       ├── data/       # Room entities, DAOs, database & backup manager
│       │       ├── notifications/ # Notification channels & receivers
│       │       ├── presentation/  # Compose screens & dialogs
│       │       ├── service/    # BootReceiver & background helpers
│       │       ├── sms/        # AlarmReceiver, SmsManager & scheduling logic
│       │       └── utils/      # DataStore preferences & utilities
│       ├── test/               # JUnit4 & Mockito unit tests
│       └── androidTest/        # Instrumented device tests
├── apps_script/
│   ├── Code.gs                 # Google Apps Script .ics generator for iPhone
│   └── ISTRUZIONI.md           # Deployment instructions
├── build.gradle.kts            # Root Gradle configuration
├── settings.gradle.kts         # Gradle project settings
├── LICENSE.md                  # CC BY-NC 4.0 license
├── README.md                   # English documentation (this file)
└── README.it.md                # Italian documentation
```

---

## 👤 Author & Copyright

- **Author & Developer**: **sokkaUmB**
- **Repository**: [https://github.com/sokkaUmB/AppointMe](https://github.com/sokkaUmB/AppointMe)

---

## ☕ Support the Project

If you find **AppointMe** useful and would like to support its ongoing development, you can buy me a coffee via Revolut:

👉 **[Support via Revolut (revolut.me/sokkapkd)](https://revolut.me/sokkapkd)**

*(Supports Apple Pay, Google Pay, Revolut, and all major debit/credit cards worldwide).*

---

## 📄 License

This project is licensed under the **Creative Commons Attribution-NonCommercial 4.0 International Public License** ([`CC BY-NC 4.0`](LICENSE.md)).

```
You are free to:
- Share — copy and redistribute the material in any medium or format
- Adapt — remix, transform, and build upon the material

Under the following terms:
- Attribution — You must give appropriate credit to sokkaUmB.
- NonCommercial — You may not use the material for commercial purposes.
```

---

## ⚠️ Disclaimer

*AppointMe is an independent open-source project developed by **sokkaUmB**. Standard carrier SMS charges may apply depending on your mobile plan when sending SMS reminders directly from your device.*
