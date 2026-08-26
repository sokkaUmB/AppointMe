# AppointMe

App Android per la gestione di appuntamenti con promemoria SMS automatici e conferma ai clienti.

## Funzionalita

- **Calendario** con vista mensile e giorno
- **Promemoria SMS** automatici tramite AlarmManager (staggering per batch)
- **Notifiche utente** configurabili (canale con suono personalizzabile)
- **SMS di conferma** con link Google Calendar + ICS per iPhone (Apps Script)
- **Gestione clienti** con contatti, duplicati, validazione telefono
- **Backup/ripristino** JSON locale con transazionalita (Room withTransaction)
- **Statistica** appuntamenti per servizio
- **Ricerca** globale su appuntamenti e clienti
- **Onboarding** con guide opzionali

## Build

```bash
./gradlew assembleDebug
```

## Test

```bash
# Unit test (39 test)
./gradlew testDebugUnitTest

# Device test (6 test) — richiede device connesso
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e class com.agenda.clienti.sms.ScheduleReminderDeviceTest,com.agenda.clienti.notifications.UserNotificationSchedulerDeviceTest,com.agenda.clienti.BackupManagerRoundtripTest com.agenda.clienti.test/androidx.test.runner.AndroidJUnitRunner
adb uninstall com.agenda.clienti.test
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Apps Script (ICS per iPhone)

Vedi `apps_script/ISTRUZIONI.md` per il deployment dell'endpoint ICS su Google Apps Script.

## Stack

- Kotlin + Jetpack Compose + Material3
- Room (DB v6, migrations 4→5, 5→6)
- Hilt (rimosso, DI manuale via Application)
- AlarmManager (setAlarmClock + fallback MIUI)
- SmsManager API 31+ (SmsManager.getDefault() deprecato)
- WorkManager (solo per SMS fallback, non piu usato attivamente)

## Note tecniche

- `fallbackToDestructiveMigration()` mantenuto per sicurezza pre-v4
- `exportSchema = true` (JSON in app/schemas/)
- Alarm MIUI: `setAlarmClock` richiede `SCHEDULE_EXACT_ALARM` su MIUI 12, fallback a `setWindow`
- Backup in chiaro su `/Android/data/com.agenda.clienti/files/` (scelta consapevole)
