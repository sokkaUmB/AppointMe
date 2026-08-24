# SMS di conferma — link iPhone (ICS) con Google Apps Script

L'SMS di conferma contiene due link:
- **Android/Google**: link diretto a Google Calendar (nessun setup)
- **iPhone**: link a un file `.ics` generato al volo da questo Apps Script
  (Apple Calendar lo importa rispettando il promemoria alle 8:30)

Lo script **non memorizza alcun dato**: i dettagli dell'appuntamento viaggiano
nei parametri dell'URL e vengono convertiti in iCalendar al momento della richiesta.

## Setup (una tantum, ~10 minuti)

1. Vai su **https://script.google.com** con il tuo account Google
2. Clicca **Nuovo progetto**
3. Cancella il contenuto dell'editor e incolla tutto il contenuto di `Code.gs`
4. **Salva** (icona dischetto, nome a piacere es. "AppointMe ICS")
5. Clicca **Distribuisci → Nuova distribuzione**
6. Sull'ingranaggio/descrizione scegli tipo **App web**
   - **Esegui come**: Me
   - **Chi ha accesso**: Chiunque
7. Clicca **Distribuisci** e autorizza (Google mostrerà avvisi standard:
   "App non verificata" → Impostazioni avanzate → Vai al progetto — è il tuo script)
8. **Copia l'URL** che termina con `/exec`
9. Incollalo nell'app: **Impostazioni → SMS di conferma immediata → URL Apps Script**

## Verifica

Apri nel browser un URL di prova (sostituisci il tuo URL):

```
https://script.google.com/macros/s/XXXX/exec?title=Prova&start=20260926T153000&end=20260926T163000&reminder=08:30&description=Test
```

Deve scaricare/aprire un file `.ics` con l'evento alle 15:30 e il promemoria alle 8:30.

## Note

- L'URL dello script è lungo (~130 caratteri): l'SMS di conferma è quindi un
  messaggio multiplo (2-3 parti) e può avere un costo maggiore
- Se lasci il campo vuoto nelle impostazioni, l'SMS conterrà solo il link
  Google Calendar
- Quota gratuita Apps Script: ampiamente sufficiente per un'attività
