# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

Professionisti autonomi e piccoli studi in Italia (es. barbieri, estetisti, studi medici o consulenti) che gestiscono l'agenda appuntamenti e i rapporti con i clienti direttamente dal proprio smartphone Android, senza dipendere da un gestionale desktop o da servizi cloud a pagamento.

## Product Purpose

AppointMe (`com.agenda.clienti`) permette di gestire appuntamenti, rubrica clienti e promemoria SMS automatici/manuali da un unico dispositivo Android. Il successo significa ridurre gli appuntamenti dimenticati, velocizzare la conferma verso il cliente (anche su iPhone tramite `.ics` e su Android tramite Google Calendar) e mantenere il controllo totale sui propri dati in locale.

## Positioning

A differenza delle agende basate su abbonamenti cloud o gateway SMS di terze parti, AppointMe invia promemoria e conferme direttamente tramite la SIM del telefono (`SmsManager` + `AlarmManager`), mantenendo tutti i dati sul dispositivo (Room + backup JSON locale) e integrando convenzioni e festività italiane.

## Operating Context

- Uso quotidiano da smartphone Android (Android 8.0 / API 26 fino a targetSdk 34) durante il lavoro in studio o in mobilità.
- Flussi principali: consultazione vista mensile/giornaliera, creazione/modifica/spostamento/cancellazione appuntamenti con gestione conflitti e giorni non lavorativi, invio SMS di conferma immediata e promemoria (singoli o massivi), importazione contatti dalla rubrica, ricerca globale, consultazione statistiche per servizio, esportazione PDF e backup/ripristino JSON transazionale.
- Integrazione opzionale con Google Apps Script (`apps_script/Code.gs`) per generare al volo file `.ics` per Apple Calendar senza memorizzare dati su server esterni.
- Dispositivi eterogenei, incluse ROM con gestione aggressiva di batteria e sveglie (es. fallback `setWindow` su MIUI 12+).

## Capabilities and Constraints

- **Architettura esistente**: Kotlin, Jetpack Compose (Material 3), Room (DB v6), Jetpack DataStore Preferences, `AlarmManager`, `SmsManager`, `WorkManager`, Gson.
- **Invio SMS nativo**: Zero servizi SMS esterni a pagamento; l'invio avviene tramite la SIM del dispositivo (soggetto al piano tariffario dell'operatore). Supporto doppio promemoria (standard + anticipato configurabile) e template dinamici (es. `{month}`).
- **Privacy e dati locali**: Tutti i dati restano sul dispositivo (`android:allowBackup="false"`, backup JSON esplicito in locale con ripristino atomico). Nessun backend proprietario.
- **Contesto italiano**: Lingua e template in italiano, festività nazionali italiane evidenziate (incluso il 4 ottobre, San Francesco) e giorni non lavorativi personalizzabili.
- **Permessi critici**: `SEND_SMS`, `READ_CONTACTS`, `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `WAKE_LOCK`.
- **Vincoli legali/licenza**: Licenza `CC BY-NC 4.0` (attribuzione a `sokkaUmB`, uso non commerciale).

## Brand Commitments

- **Nome prodotto**: `AppointMe` (package `com.agenda.clienti`).
- **Autore / Repository**: `sokkaUmB` (`https://github.com/sokkaUmB/AppointMe`).
- **Voce e lingua**: Italiana, chiara, diretta e orientata all'uso pratico quotidiano.
- **Licenza**: Creative Commons Attribution-NonCommercial 4.0 (`CC BY-NC 4.0`).

## Evidence on Hand

- Codice sorgente Android completo in `app/src/main/java/com/agenda/clienti/` (schermate: `CalendarScreen`, `ClientListScreen`, `DetailScreen`, `FormScreen`, `OnboardingScreen`, `SearchScreen`, `SettingsScreen`, `StatisticsScreen`, `BackupManagementScreen` e dialoghi associati).
- Documentazione di progetto in `README.it.md` e `README.md` (radice del repository `/home/neo/Documenti/agenda-clienti-interrompe`).
- Google Apps Script per link `.ics` iPhone in `apps_script/Code.gs` e `apps_script/ISTRUZIONI.md`.
- Risorse grafiche icona app in `app/src/main/res/drawable/` e `mipmap-*`.
- Assenze da non inventare: nessuna testimonianza cliente, metrica di adozione o prezzo commerciale presente nel repository.

## Product Principles

1. **Zero costi ricorrenti e indipendenza**: Nessuna dipendenza obbligatoria da servizi SMS a pagamento o backend proprietari.
2. **Privacy e controllo locale**: I dati dei clienti restano sullo smartphone del professionista, con backup/ripristino espliciti e atomici.
3. **Affidabilità operativa su Android**: Promemoria puntuali, gestione esplicita dei permessi e rischedulazione automatica quando un appuntamento cambia.
4. **Aderenza al contesto italiano**: Calendario, festività, formattazione e template di comunicazione parlano la lingua e le abitudini degli studi in Italia.

## Accessibility & Inclusion

Nessun requisito specifico ulteriore oltre alle buone pratiche standard di accessibilità Android (leggibilità, contrasto, aree di tocco adeguate e supporto RTL già abilitato nel manifest).
