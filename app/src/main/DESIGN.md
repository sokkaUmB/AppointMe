---
name: AppointMe
description: Agenda Android Material 3 per professionisti e piccoli studi con promemoria SMS nativi e dati locali.
colors:
  iris-primary: "#6650a4"
  lavanda-primary-dark: "#d0bcff"
  ardesia-secondary: "#625b71"
  ardesia-secondary-dark: "#ccc2dc"
  malva-tertiary: "#7d5260"
  rosa-tertiary-dark: "#efb8c8"
  carta-surface: "#fffbfe"
  grafite-surface-dark: "#1c1b1f"
  surface-variant: "#e7e0ec"
  surface-variant-dark: "#49454f"
  primary-container: "#eaddff"
  secondary-container: "#e8def8"
  tertiary-container: "#f8e4e0"
  surface-container-low: "#f7f2fa"
  surface-container-high: "#e9e5ec"
  verde-conferma: "#4caf50"
  ambra-attesa: "#ff9800"
  grigio-inattivo: "#9e9e9e"
typography:
  headline-medium:
    fontFamily: "Roboto, sans-serif"
    fontSize: "28sp"
    fontWeight: 400
    lineHeight: 1.29
    letterSpacing: "0em"
  headline-small:
    fontFamily: "Roboto, sans-serif"
    fontSize: "24sp"
    fontWeight: 400
    lineHeight: 1.33
    letterSpacing: "0em"
  title-large:
    fontFamily: "Roboto, sans-serif"
    fontSize: "22sp"
    fontWeight: 400
    lineHeight: 1.27
    letterSpacing: "0em"
  title-medium:
    fontFamily: "Roboto, sans-serif"
    fontSize: "16sp"
    fontWeight: 500
    lineHeight: 1.5
    letterSpacing: "0.01em"
  title-small:
    fontFamily: "Roboto, sans-serif"
    fontSize: "14sp"
    fontWeight: 500
    lineHeight: 1.43
    letterSpacing: "0.007em"
  body-large:
    fontFamily: "Roboto, sans-serif"
    fontSize: "16sp"
    fontWeight: 400
    lineHeight: 1.5
    letterSpacing: "0.03em"
  body-medium:
    fontFamily: "Roboto, sans-serif"
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: 1.43
    letterSpacing: "0.018em"
  body-small:
    fontFamily: "Roboto, sans-serif"
    fontSize: "12sp"
    fontWeight: 400
    lineHeight: 1.33
    letterSpacing: "0.033em"
  label-large:
    fontFamily: "Roboto, sans-serif"
    fontSize: "14sp"
    fontWeight: 500
    lineHeight: 1.43
    letterSpacing: "0.007em"
  label-medium:
    fontFamily: "Roboto, sans-serif"
    fontSize: "12sp"
    fontWeight: 500
    lineHeight: 1.33
    letterSpacing: "0.042em"
  label-small:
    fontFamily: "Roboto, sans-serif"
    fontSize: "11sp"
    fontWeight: 500
    lineHeight: 1.45
    letterSpacing: "0.045em"
rounded:
  badge: "6dp"
  sm: "8dp"
  chip: "10dp"
  md: "12dp"
  card: "16dp"
spacing:
  xs: "4dp"
  sm: "8dp"
  compact: "10dp"
  md: "12dp"
  lg: "16dp"
  xl: "32dp"
components:
  card-surface:
    backgroundColor: "{colors.surface-container-low}"
    textColor: "{colors.grafite-surface-dark}"
    rounded: "{rounded.card}"
    padding: "16dp"
  button-primary:
    backgroundColor: "{colors.iris-primary}"
    textColor: "{colors.carta-surface}"
    typography: "{typography.label-large}"
    rounded: "{rounded.card}"
    padding: "10dp 16dp"
  button-outlined:
    backgroundColor: "{colors.carta-surface}"
    textColor: "{colors.iris-primary}"
    typography: "{typography.label-large}"
    rounded: "{rounded.sm}"
    padding: "10dp 16dp"
  badge-sms-sent:
    backgroundColor: "{colors.verde-conferma}"
    textColor: "{colors.carta-surface}"
    typography: "{typography.label-small}"
    rounded: "{rounded.sm}"
    padding: "4dp 8dp"
  badge-sms-pending:
    backgroundColor: "{colors.ambra-attesa}"
    textColor: "{colors.carta-surface}"
    typography: "{typography.label-small}"
    rounded: "{rounded.sm}"
    padding: "4dp 8dp"
  badge-sms-unsent:
    backgroundColor: "{colors.grigio-inattivo}"
    textColor: "{colors.carta-surface}"
    typography: "{typography.label-small}"
    rounded: "{rounded.sm}"
    padding: "4dp 8dp"
  input-outlined:
    backgroundColor: "{colors.carta-surface}"
    textColor: "{colors.grafite-surface-dark}"
    typography: "{typography.body-large}"
    rounded: "{rounded.sm}"
    padding: "12dp 16dp"
---

# Design System: AppointMe

## Overview

**Creative North Star: "L'Agenda da Banco"**

AppointMe è costruita come un'agenda da banco quotidiana: ordinata, leggibile a colpo d'occhio e immediatamente azionabile con una mano durante il lavoro in studio. L'interfaccia segue rigorosamente la grammatica **Material Design 3** nativa di Android, evitando decorazioni superflue, ombre pesanti o controlli in stile iOS.

La gerarchia visiva si appoggia su una stratificazione morbida: superfici chiare o scure a seconda del tema di sistema (con supporto `auto`, `light` e `dark` gestito da `ThemeManager`), schede con angoli arrotondati da 16dp ed elevazione minima da 1dp. Su Android 12+ il **Dynamic Color (Material You)** adatta automaticamente i ruoli cromatici allo sfondo dell'utente, mantenendo come fallback statico una palette viola istituzionale equilibrata.

Gli stati operativi più critici — l'invio effettivo degli SMS di conferma e promemoria — sono resi espliciti attraverso badge cromatici ad alto contrasto che permettono di verificare lo stato della giornata senza aprire ogni singolo appuntamento.

**Key Characteristics:**
- Linguaggio **Material 3 nativo** con supporto Dynamic Color su Android 12+ e tema scuro di prima classe (`ThemeManager`: `auto` / `light` / `dark`).
- **Stratificazione morbida**: card da `16dp` con elevazione leggera (`1dp`) e padding interno generoso (`16dp`), senza ombre drammatiche.
- **Chiarezza operativa**: gerarchia tipografica Roboto basata sui ruoli Material (`bodySmall`, `bodyMedium`, `titleSmall`, `headlineSmall`) e unità scalabili `sp`.
- **Stati SMS inequivocabili**: verde per confermato/inviato, ambra per in attesa/programmato, grigio per non ancora inviato.

## Colors

Il sistema cromatico affianca una palette viola Material 3 equilibrata ("Iris Istituzionale" su tema chiaro, "Lavanda Notturno" su tema scuro) al Dynamic Color di Android 12+, riservando colori semantici netti esclusivamente allo stato degli SMS.

### Primary
- **Iris Istituzionale** (`#6650a4`): colore primario statico su tema chiaro per azioni principali, pulsanti pieni, controlli attivi e link testuali di rilievo.
- **Lavanda Notturno** (`#d0bcff`): variante primaria ad alta leggibilità su tema scuro per mantenere contrasto e gerarchia su fondo grafite.
- **Primary Container** (`#eaddff`): contenitore tonale morbido per evidenziazioni attive e sfondi di elementi selezionati in tema chiaro.

### Secondary
- **Ardesia Secondario** (`#625b71`): supporto cromatico neutro-freddo per azioni secondarie e testi di contesto su tema chiaro.
- **Ardesia Chiaro Dark** (`#ccc2dc`): variante secondaria su tema scuro.
- **Secondary Container** (`#e8def8`): sfondo tonale per chip e contenitori di supporto in tema chiaro.

### Tertiary
- **Malva Terziario** (`#7d5260`): accento di bilanciamento per elementi distintivi o avvisi non bloccanti su tema chiaro.
- **Rosa Terziario Dark** (`#efb8c8`): variante terziaria su tema scuro.
- **Tertiary Container** (`#f8e4e0`): contenitore morbido per accenti caldi e richiami secondari in tema chiaro.

### Neutral
- **Carta Surface** (`#fffbfe`): sfondo principale e superficie base del tema chiaro.
- **Grafite Surface Dark** (`#1c1b1f`): sfondo principale e superficie base del tema scuro.
- **Surface Variant** (`#e7e0ec`): variante di superficie per separazioni leggere in tema chiaro.
- **Surface Variant Dark** (`#49454f`): variante di superficie su tema scuro.
- **Surface Container Low** (`#f7f2fa`): base tonale delle card e dei pannelli informativi raggruppati su tema chiaro.
- **Surface Container High** (`#e9e5ec`): superfici di livello intermedio con maggiore stacco tonale in tema chiaro.

### Stato SMS (Semantici)
- **Verde Conferma** (`#4caf50`): indica un SMS inviato o confermato (es. conferma immediata o promemoria eseguito in `DetailScreen.kt`).
- **Ambra Attesa** (`#ff9800`): indica un SMS programmato o in attesa di invio.
- **Grigio Inattivo** (`#9e9e9e`): indica un SMS di conferma non ancora inviato.

### Named Rules
**The Dynamic-First Rule.** Utilizza sempre i ruoli di `MaterialTheme.colorScheme` (`primary`, `surface`, `surfaceVariant`, `primaryContainer`, ecc.) per consentire a Material You (Android 12+) e al tema scuro di funzionare senza rotture. Gli hex statici (`#6650a4`, `#d0bcff`, ecc.) in `Theme.kt` valgono solo come fallback pre-Android 12.

**The Semantic SMS Rule.** Riserva `Verde Conferma` (`#4caf50`), `Ambra Attesa` (`#ff9800`) e `Grigio Inattivo` (`#9e9e9e`) esclusivamente agli indicatori di stato degli SMS: non impiegarli per decorare pulsanti generici o card informative.

## Typography

**Display / Body / Label Fonts:** Roboto (font di sistema Android tramite `Typography()` Material 3 predefinita), scelto per la massima leggibilità su schermi compatti, densità informativa pulita nei calendari e perfetto rispetto della scala carattere di sistema (`sp`).

### Hierarchy
- **Headline Medium** (400, `28sp`, line-height `1.29`): intestazioni di apertura principali (es. onboarding e sezioni principali).
- **Headline Small** (400, `24sp`, line-height `1.33`): titoli di sezione in evidenza e metriche/mesi principali (`CalendarScreen`, `StatisticsScreen`).
- **Title Large** (400, `22sp`, line-height `1.27`): titoli delle `TopAppBar` e intestazioni di schermata.
- **Title Medium** (500, `16sp`, line-height `1.5`): titoli di card, nomi cliente principali e intestazioni di dialogo.
- **Title Small** (500, `14sp`, line-height `1.43`): sottotitoli operativi, intestazioni di gruppo nei form e nelle impostazioni.
- **Body Large** (400, `16sp`, line-height `1.5`): testo inserito nei campi di input e contenuti principali leggibili.
- **Body Medium** (400, `14sp`, line-height `1.43`): descrizioni secondarie, riepiloghi appuntamento e voci di impostazione.
- **Body Small** (400, `12sp`, line-height `1.33`): ruolo più frequente nell'app (`91` occorrenze) per orari, note brevi, metadati di lista, testi di aiuto e dettagli compatti.
- **Label Large** (500, `14sp`, line-height `1.43`): etichette di pulsanti primari e azioni nei dialoghi.
- **Label Medium** (500, `12sp`, line-height `1.33`): etichette di chip, filtri e indicatori secondari.
- **Label Small** (500, `11sp`, line-height `1.45`): micro-etichette nei badge calendario, giorni settimana, anteprime SMS e grafici statistici.

*(Nota tecnica: alcune schermate come `StatisticsScreen.kt` e `FormScreen.kt` utilizzano ancora override puntuali `fontSize` da `11.sp`, `12.sp`, `20.sp` e `36.sp` per grandi contatori numerici ed etichette ultra-compatte.)*

### Named Rules
**The System Scale Rule.** Ogni testo deve usare unità `sp` e mapparsi a un ruolo di `MaterialTheme.typography` invece di dimensioni fisse in pixel, così l'app resta leggibile quando l'utente aumenta la scala caratteri di sistema (es. `1.3×`).

## Layout

L'app è progettata principalmente per smartphone Android in orientamento verticale (`portrait`), con navigazione affidata a `NavHost` (`MainActivity.kt`) tra: `CalendarScreen`, `FormScreen`, `DetailScreen`, `ClientListScreen`, `SearchScreen`, `StatisticsScreen`, `SettingsScreen`, `BackupManagementScreen` e `OnboardingScreen`.

- **Edge-to-edge:** `themes.xml` imposta `statusBarColor` e `navigationBarColor` trasparenti con gestione degli inset di sistema in Compose.
- **Ritmo di spaziatura osservato:**
  - `16dp` (`60` occorrenze): margine laterale e padding interno standard di schermate e card.
  - `12dp` (`8` occorrenze): spaziatura interna di blocchi compatti e righe dense.
  - `10dp` (`4` occorrenze): padding verticale/compatto di elementi secondari.
  - `8dp` / `4dp`: micro-spaziature tra badge, icone e testo.
  - `32dp` (`5` occorrenze): respiro ampio in stati vuoti e sezioni di onboarding.
- **Densità operativa:** le informazioni della giornata e dei moduli sono raggruppate in card verticali scorrevoli, privilegiando una scansione rapida dall'alto verso il basso.

## Elevation & Depth

AppointMe adotta una filosofia **stratificata morbida**: le superfici si distinguono attraverso lievi differenze tonali Material 3 e una minima ombra strutturale, evitando ombre diffuse pesanti o effetti vetro/glow.

**Elevation Vocabulary (osservata nel codice Compose):**
- **Level 1 (`defaultElevation = 1.dp`, `42` occorrenze):** elevazione standard di tutte le `Card` di contenuto (`FormScreen`, `SearchScreen`, `StatisticsScreen`, `BackupManagementScreen`, `OnboardingScreen`).
- **Level 2 (`tonalElevation = 2.dp` / `defaultElevation = 2.dp`):** superfici di appoggio e pannelli di supporto nell'onboarding e nei selettori.
- **Level 4 (`defaultElevation = 4.dp`, `4` occorrenze):** elementi flottanti o con maggiore priorità visiva rispetto allo sfondo.
- **Level 8 (`defaultElevation = 8.dp`, `1` occorrenza):** menu a tendina / suggerimenti autocomplete sopra il modulo (`FormScreen.kt`).

### Named Rules
**The Quiet Layering Rule.** Usa `1dp` come elevazione predefinita per tutte le card informative; riserva valori superiori (`4dp`–`8dp`) soltanto a dropdown, suggerimenti o overlay temporanei che si sovrappongono al contenuto.

## Shapes

La geometria combina angoli morbidi e rassicuranti sulle card principali con raggi più compatti sui controlli annidati, creando una chiara gerarchia contenitore-contenuto:

- **Card principali (`16dp`, `42` occorrenze):** angoli arrotondati ampi per tutte le schede di contenuto, sezioni form e pannelli statistiche.
- **Modali e blocchi intermedi (`12dp`, `6` occorrenze):** dialoghi secondari, contenitori annidati e riquadri informativi.
- **Chip e badge compatti (`10dp`, `5` occorrenze):** pulsanti/chip di scelta rapida e pill informative.
- **Input e azioni compatte (`8dp`, `5` occorrenze):** pulsanti secondari, campi compatti e badge di stato SMS.
- **Barre e indicatori calendario (`6dp`, `3` occorrenze):** celle giorno evidenziate nel selettore data (`FormScreen.kt`) e barre dei grafici (`StatisticsScreen.kt`).

## Components

Tutti i componenti principali derivano da **Material 3 Compose** (`androidx.compose.material3`).

- **Card di sezione (`Card`):** contenitore base dell'agenda. Angoli da `16dp`, elevazione `1dp`, padding interno `16dp`, superficie tonale Material 3 (`surfaceContainerLow` / `surface`). Usata in tutte le schermate principali (`CalendarScreen`, `FormScreen`, `DetailScreen`, `SearchScreen`, `StatisticsScreen`, `BackupManagementScreen`).
- **Top App Bar (`TopAppBar`):** barra superiore per il contesto di schermata, navigazione indietro e azioni rapide (ricerca, impostazioni, esportazione PDF). Rispetta il tasto Back di sistema.
- **Floating Action Button (`FloatingActionButton`):** azione primaria unica per aggiungere un nuovo appuntamento o cliente nelle schermate elenco/calendario.
- **Pulsanti (`Button`, `OutlinedButton`, `TextButton`):**
  - *Primary (`Button`):* riempito con `primary` (`#6650a4` / Dynamic Color) e testo ad alto contrasto (`onPrimary`), usato per salvataggio e conferme principali.
  - *Outlined (`OutlinedButton`):* bordo sottile e testo `primary` su superficie neutra, angoli `8dp`, usato per selettori data/ora e azioni alternative.
  - *Text (`TextButton`):* azioni secondarie o di chiusura nei dialoghi (`Annulla`, `Chiudi`).
- **Badge di stato SMS (`DetailScreen.kt`):** contenitori compatti con angoli da `8dp` e colore semantico pieno (`#4caf50` inviato, `#ff9800` in attesa, `#9e9e9e` non inviato) con testo chiaro `labelSmall` (`11sp`).
- **Campi di inserimento (`OutlinedTextField`):** input per nome cliente, numero di telefono, note e ricerca globale; etichetta chiara, bordo Material 3 e stati focus/errore gestiti nativamente.
- **Interruttori (`Switch`):** attivazione di promemoria automatici, promemoria anticipato e preferenze in `FormScreen` e `SettingsScreen`.
- **Dialoghi e Bottom Sheet (`AlertDialog`, `ModalBottomSheet`):** conferme critiche (eliminazione/spostamento appuntamento con SMS, conflitti di orario, duplicati cliente, giorni non lavorativi, invio SMS massivo, esportazione PDF).

## Do's and Don'ts

### Do:
- **Do** usare sempre i ruoli `MaterialTheme.colorScheme` e `MaterialTheme.typography` così il tema scuro, il Dynamic Color (Android 12+) e la scala carattere `sp` funzionano coerentemente su ogni schermata.
- **Do** mantenere le card principali con angoli da `16dp`, padding interno da `16dp` ed elevazione predefinita da `1dp`.
- **Do** riservare i colori semantici `#4caf50`, `#ff9800` e `#9e9e9e` agli stati SMS e garantire un'area di tocco minima di `48×48dp` sui controlli interattivi.
- **Do** utilizzare componenti nativi Material 3 (`AlertDialog`, `ModalBottomSheet`, `TopAppBar`, `FAB`, `Switch`) e rispettare sempre il gesto/tasto Back di sistema.
- **Do** applicare `windowInsets` coerenti (status bar, navigation bar, tastiera IME) dato lo stile edge-to-edge trasparente in `themes.xml`.

### Don't:
- **Don't** introdurre controlli o pattern visivi in stile iOS (switch Cupertino, dialoghi non Material, navigazione che ignora il Back Android).
- **Don't** applicare ombre pesanti (`> 1dp` sulle card normali) o decorazioni puramente estetiche che rallentano la lettura dell'agenda.
- **Don't** inserire nuovi colori esadecimali hardcoded nei componenti al posto dei ruoli di `colorScheme` (eccetto gli stati semantici SMS già definiti finché non vengono centralizzati nel tema).
- **Don't** usare dimensioni fisse in `px` per il testo o superare una singola azione primaria per `FloatingActionButton`.
