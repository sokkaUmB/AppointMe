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

**App Android per la Gestione Appuntamenti con Promemoria SMS Automatici, Sync Calendario e CRM Clienti**

[![Scarica APK](https://img.shields.io/badge/Scarica_APK-v3.5.0-22c55e.svg?logo=android&logoColor=white)](https://github.com/sokkaUmB/AppointMe/releases/latest)
[![Piattaforma](https://img.shields.io/badge/Android-8.0%2B_(API_26--34)-3ddc84.svg?logo=android&logoColor=white)](#-download-e-installazione-apk)
[![Stack](https://img.shields.io/badge/Stack-Kotlin_%C2%B7_Jetpack_Compose_%C2%B7_Room-7f52ff.svg)](#-stack-tecnico-e-architettura)
[![Licenza: CC BY-NC 4.0](https://img.shields.io/badge/Licenza-CC_BY--NC_4.0-red.svg)](LICENSE.md)
[![Supporta su Revolut](https://img.shields.io/badge/Supporta-Revolut-0075eb.svg?logo=revolut&logoColor=white)](https://revolut.me/sokkapkd)
[![Autore](https://img.shields.io/badge/Autore-sokkaUmB-lightgrey.svg)](#-autore-e-copyright)

<br>

📲 **Ultimo APK:** [**Scarica AppointMe v3.5.0**](https://github.com/sokkaUmB/AppointMe/releases/latest)  
🌐 **Leggi in altre lingue:** [🇬🇧 **English**](README.md)

</div>

---

## 📑 Indice

- [📱 Panoramica](#-panoramica)
- [✨ Funzionalità Principali](#-funzionalità-principali)
  - [📅 Calendario Interattivo e Giorni Non Lavorativi](#-calendario-interattivo-e-giorni-non-lavorativi)
  - [💬 Promemoria SMS Automatici e Manuali](#-promemoria-sms-automatici-e-manuali)
  - [📲 SMS di Conferma Immediata (Google Calendar + iPhone ICS)](#-sms-di-conferma-immediata-google-calendar--iphone-ics)
  - [👥 CRM Clienti, Statistiche e Ricerca Globale](#-crm-clienti-statistiche-e-ricerca-globale)
  - [💾 Backup e Ripristino JSON Transazionale](#-backup-e-ripristino-json-transazionale)
- [📦 Download e Installazione APK](#-download-e-installazione-apk)
- [🚀 Compilazione dai Sorgenti](#-compilazione-dai-sorgenti)
- [☁️ Setup Apps Script (`.ics` per iPhone)](#️-setup-apps-script-ics-per-iphone)
- [🛠️ Stack Tecnico e Architettura](#️-stack-tecnico-e-architettura)
- [📁 Struttura del Progetto](#-struttura-del-progetto)
- [👤 Autore e Copyright](#-autore-e-copyright)
- [☕ Supporta il Progetto](#-supporta-il-progetto)
- [📄 Licenza](#-licenza)
- [⚠️ Disclaimer](#️-disclaimer)

---

## 📱 Panoramica

**AppointMe** (`com.agenda.clienti`) è un'app Android sviluppata in **Kotlin** e **Jetpack Compose (Material 3)** pensata per professionisti, studi e attività che gestiscono appuntamenti direttamente dal proprio smartphone.

Unisce calendario visivo, rubrica clienti e un **motore nativo per promemoria SMS** (`AlarmManager` + `SmsManager`) con link di conferma immediata per Android (Google Calendar) e iPhone (Apple Calendar `.ics` tramite Google Apps Script) — senza dipendere da servizi SMS esterni a pagamento.

---

## ✨ Funzionalità Principali

### 📅 Calendario Interattivo e Giorni Non Lavorativi

- **Vista Mensile e Giornaliera**: Navigazione fluida con mantenimento della data selezionata durante la creazione e la modifica degli appuntamenti.
- **Festività Nazionali Italiane**: Evidenziazione in rosso delle festività italiane (incluso il 4 ottobre — San Francesco).
- **Giorni Non Lavorativi Personalizzati**: Finestra dedicata per configurare e gestire chiusure straordinarie e giorni di riposo.
- **Notifiche Utente Configurabili**: Canale dedicato con suono di notifica personalizzabile.

---

### 💬 Promemoria SMS Automatici e Manuali

- **Invio Programmato tramite `AlarmManager`**: Utilizza `setAlarmClock` (con fallback automatico `setWindow` per dispositivi MIUI 12+) e invio scaglionato per batch.
- **Doppio Promemoria**: Supporta sia il promemoria standard sia un **promemoria anticipato** configurabile (es. 5 giorni prima), con rischedulazione automatica allo spostamento di data o orario.
- **Template Dinamici**: Messaggi personalizzabili con variabili dinamiche come `{month}`.
- **Invio Manuale SMS**: Invio singolo con anteprima oppure invio massivo per l'intera giornata (cadenza di 4 secondi).
- **Conferma Cancellazione**: Dialoghi interattivi per scegliere se inviare l'SMS di disdetta/spostamento in caso di modifica o eliminazione.

---

### 📲 SMS di Conferma Immediata (Google Calendar + iPhone ICS)

- **Android / Google Calendar**: Link diretto a Google Calendar senza alcuna configurazione esterna.
- **iPhone / Apple Calendar**: Generazione al volo di un file `.ics` tramite **Google Apps Script** (`apps_script/Code.gs`), importabile su Apple Calendar con promemoria alle 8:30.
- **Privacy**: Lo script non memorizza alcun dato; i dettagli dell'appuntamento viaggiano nei parametri URL e vengono convertiti al momento della richiesta.

---

### 👥 CRM Clienti, Statistiche e Ricerca Globale

- **Gestione Clienti**: Importazione dai contatti (`READ_CONTACTS`), rilevamento duplicati e validazione dei numeri di telefono.
- **Ricerca Globale**: Ricerca istantanea su appuntamenti e clienti.
- **Statistiche**: Riepilogo degli appuntamenti suddivisi per tipologia di servizio.
- **Onboarding Opzionale**: Guide integrate per la configurazione iniziale e i permessi.

---

### 💾 Backup e Ripristino JSON Transazionale

- **Esportazione/Importazione Locale**: Salvataggio in chiaro in `/Android/data/com.agenda.clienti/files/`.
- **Integrità dei Dati**: Ripristino atomico tramite `Room.withTransaction`.

---

## 📦 Download e Installazione APK

Gli APK già compilati sono disponibili nella sezione [**GitHub Releases**](https://github.com/sokkaUmB/AppointMe/releases/latest):

1. Scarica **`AppointMe-v3.5.0.apk`** dall'[ultima release](https://github.com/sokkaUmB/AppointMe/releases/latest).
2. Apri il file `.apk` sul tuo smartphone Android (**Android 8.0 Oreo / API 26** o superiore).
3. Se richiesto, consenti l'installazione da origini sconosciute per il browser o il file manager usato.
4. Concedi i permessi richiesti (**SMS**, **Contatti**, **Notifiche**, **Sveglie esatte** ed esenzione dall'**Ottimizzazione batteria** per garantire l'invio puntuale dei promemoria).

---

## 🚀 Compilazione dai Sorgenti

```mermaid
flowchart LR
    A["1. Clona il Repository"] --> B["2. Compila APK Debug"]
    B --> C["3. Esegui Unit Test"]
    C --> D["4. Installa via ADB"]
```

### Prerequisiti
- **JDK 17**
- **Android SDK** (`compileSdk = 34`, `minSdk = 26`, `targetSdk = 34`)

### Comandi

```bash
# Clona il repository
git clone https://github.com/sokkaUmB/AppointMe.git
cd AppointMe

# Compila l'APK di debug
./gradlew assembleDebug

# Esegui gli unit test
./gradlew testDebugUnitTest

# Installa direttamente su un dispositivo collegato via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

L'APK compilato verrà generato in:
`app/build/outputs/apk/debug/app-debug.apk`

---

## ☁️ Setup Apps Script (`.ics` per iPhone)

Per abilitare il link `.ics` compatibile con iPhone negli SMS di conferma, pubblica il file `apps_script/Code.gs` su Google Apps Script.  
Consulta [`apps_script/ISTRUZIONI.md`](apps_script/ISTRUZIONI.md) per la guida passo-passo (~10 minuti).

---

## 🛠️ Stack Tecnico e Architettura

- **Linguaggio & UI**: Kotlin + Jetpack Compose + Material 3
- **Database**: Room (`DB v6`, migrazioni `4 → 5`, `5 → 6`, schemi esportati in `app/schemas/`)
- **Preferenze**: Jetpack DataStore Preferences
- **Scheduling & SMS**: `AlarmManager` (`setAlarmClock` + fallback MIUI), `SmsManager` (compatibile API 31+), `WorkManager`
- **Serializzazione**: Gson

---

## 📁 Struttura del Progetto

```
AppointMe/
├── app/
│   ├── build.gradle.kts        # Configurazione modulo app (v3.5.0)
│   ├── schemas/                # Schemi Room esportati
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   └── java/com/agenda/clienti/
│       │       ├── data/       # Entity Room, DAO, Database e BackupManager
│       │       ├── notifications/ # Canali di notifica e receiver
│       │       ├── presentation/  # Schermate Compose e dialoghi
│       │       ├── service/    # BootReceiver e helper di sistema
│       │       ├── sms/        # AlarmReceiver, SmsManager e schedulazione
│       │       └── utils/      # DataStore preferences e utilità
│       ├── test/               # Unit test JUnit4 & Mockito
│       └── androidTest/        # Test strumentati su dispositivo
├── apps_script/
│   ├── Code.gs                 # Google Apps Script generatore .ics per iPhone
│   └── ISTRUZIONI.md           # Istruzioni per il deploy
├── build.gradle.kts            # Configurazione Gradle principale
├── settings.gradle.kts         # Impostazioni moduli Gradle
├── LICENSE.md                  # Licenza CC BY-NC 4.0
├── README.md                   # Documentazione in inglese
└── README.it.md                # Documentazione in italiano (questo file)
```

---

## 👤 Autore e Copyright

- **Autore e Sviluppatore**: **sokkaUmB**
- **Repository**: [https://github.com/sokkaUmB/AppointMe](https://github.com/sokkaUmB/AppointMe)

---

## ☕ Supporta il Progetto

Se **AppointMe** ti è utile e vuoi supportare lo sviluppo continuo dell'app, puoi offrirmi un caffè tramite Revolut:

👉 **[Supporta su Revolut (revolut.me/sokkapkd)](https://revolut.me/sokkapkd)**

*(Supporta Apple Pay, Google Pay, Revolut e tutte le principali carte di credito/debito).*

---

## 📄 Licenza

Questo progetto è distribuito sotto licenza **Creative Commons Attribution-NonCommercial 4.0 International Public License** ([`CC BY-NC 4.0`](LICENSE.md)).

```
Sei libero di:
- Condividere — riprodurre, distribuire e comunicare al pubblico il materiale
- Modificare — remixare, trasformare il materiale e basarti su di esso

Alle seguenti condizioni:
- Attribuzione — Devi riconoscere una menzione di paternità adeguata a sokkaUmB.
- Non Commerciale — Non puoi usare il materiale per scopi commerciali.
```

---

## ⚠️ Disclaimer

*AppointMe è un progetto open-source indipendente sviluppato da **sokkaUmB**. L'invio di SMS tramite il proprio dispositivo può essere soggetto alle tariffe del proprio operatore telefonico.*
