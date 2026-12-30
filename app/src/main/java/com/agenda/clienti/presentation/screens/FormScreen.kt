@file:OptIn(ExperimentalMaterial3Api::class)

package com.agenda.clienti.presentation.screens

import android.Manifest
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.domain.model.Client
import com.agenda.clienti.presentation.viewmodel.AppointmentViewModel
import com.agenda.clienti.presentation.viewmodel.ClientViewModel
import com.agenda.clienti.sms.CalendarLinks
import com.agenda.clienti.sms.ConfirmationSmsSender
import com.agenda.clienti.sms.TemplateManager
import com.agenda.clienti.utils.PhoneUtils
import com.agenda.clienti.utils.SettingsPreferences
import com.agenda.clienti.utils.getContactInfo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

fun computeEasterDate(year: Int): Pair<Int, Int> {
    val a = year % 19
    val b = year / 100
    val c = year % 100
    val d = b / 4
    val e = b % 4
    val f = (b + 8) / 25
    val g = (b - f + 1) / 3
    val h = (19 * a + b - d - g + 15) % 30
    val i = c / 4
    val k = c % 4
    val l = (32 + 2 * e + 2 * i - h - k) % 7
    val m = (a + 11 * h + 22 * l) / 451
    val month = (h + l - 7 * m + 114) / 31
    val day = ((h + l - 7 * m + 114) % 31) + 1
    return Pair(month, day)
}

fun isItalianHoliday(day: Int, month: Int, year: Int): Boolean {
    val easter = computeEasterDate(year)
    val easterMonth = easter.first
    val easterDay = easter.second
    val easterMonthAdjusted = easterMonth - 1
    val calendar = Calendar.getInstance().apply {
        set(year, easterMonthAdjusted, easterDay)
        add(Calendar.DAY_OF_MONTH, 1)
    }
    val easterMondayMonth = calendar.get(Calendar.MONTH)
    val easterMondayDay = calendar.get(Calendar.DAY_OF_MONTH)

    val holidays = listOf(
        Pair(0, 1),
        Pair(0, 6),
        Pair(easterMonthAdjusted, easterDay),
        Pair(easterMondayMonth, easterMondayDay),
        Pair(3, 25),
        Pair(4, 1),
        Pair(5, 2),
        Pair(7, 15),
        Pair(9, 4),
        Pair(10, 1),
        Pair(11, 8),
        Pair(11, 25),
        Pair(11, 26)
    )
    return holidays.any { it.first == month && it.second == day }
}

@Composable
fun getCalendarDayColor(day: Int, month: Int, year: Int, selectedDay: Int): Color {
    if (day == selectedDay) return MaterialTheme.colorScheme.primary

    val cal = Calendar.getInstance().apply { set(year, month, day) }
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)

    return if (dayOfWeek == Calendar.SUNDAY || isItalianHoliday(day, month, year)) {
        MaterialTheme.colorScheme.error
    } else if (dayOfWeek == Calendar.SATURDAY) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurface
    }
}

@Composable
fun FormScreen(
    navController: NavController,
    appointmentId: String? = null,
    initialDate: Long = System.currentTimeMillis(),
    initialClientName: String = "",
    initialClientPhone: String = "",
    appointmentViewModel: AppointmentViewModel,
    clientViewModel: ClientViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appointments by appointmentViewModel.appointments.collectAsState()
    val uiState by appointmentViewModel.uiState.collectAsState()
    val clients by clientViewModel.clients.collectAsState()
    val selectedClient by clientViewModel.selectedClient.collectAsState()
    val templateManager = remember { TemplateManager(context) }

    // ========== STATO APPUNTAMENTO IN MODIFICA ==========
    val editingAppointment = appointmentId?.let { id ->
        appointments.find { it.id == id }
    }

    // ========== STATO DEL FORM ==========
    var clientName by remember { mutableStateOf(editingAppointment?.clientName ?: initialClientName) }
    var clientSmsName by remember { mutableStateOf(editingAppointment?.clientSmsName ?: initialClientName) }
    var clientPhone by remember { mutableStateOf(editingAppointment?.clientPhone ?: initialClientPhone) }
    var note by remember { mutableStateOf(editingAppointment?.note ?: "") }
    var selectedDate by remember { mutableStateOf(editingAppointment?.dataOra ?: initialDate) }
    var reminderMinutes by remember { mutableStateOf(editingAppointment?.reminderMinutesBefore ?: 1440) }
    var reminderInputText by remember { mutableStateOf(reminderMinutes.toString()) }
    var defaultReminderMinutes by remember { mutableStateOf(1440) }
    var defaultReminderMinutesLoaded by remember { mutableStateOf(false) }

    val settingsPreferences = remember { SettingsPreferences(context) }
    val nonWorkingDays by settingsPreferences.nonWorkingDays.collectAsState(initial = emptySet())
    var isFixedTimeMode by remember { mutableStateOf(false) }
    var fixedHour by remember { mutableStateOf(10) }
    var fixedMinute by remember { mutableStateOf(0) }
    var showTimePickerDialog by remember { mutableStateOf(false) }

    // ========== OVERRIDE REMINDER PER-APPUNTAMENTO ==========
    var reminderModeOverride by remember { mutableStateOf<String?>(null) }
    var customFixedHour by remember { mutableStateOf(10) }
    var customFixedMinute by remember { mutableStateOf(0) }

    // ========== PROMEMORIA ANTICIPATO (5 GIORNI PRIMA) ==========
    var earlyReminderEnabled by remember { mutableStateOf(false) }
    var earlyReminderDate by remember { mutableStateOf<Long?>(null) }
    var isEarlyDateManuallySet by remember { mutableStateOf(false) }
    var showEarlyDatePicker by remember { mutableStateOf(false) }
    var showEarlyTimePicker by remember { mutableStateOf(false) }

    // ========== CARICA MODALITÀ REMINDER DALLE IMPOSTAZIONI ==========
    LaunchedEffect(Unit) {
        try {
            isFixedTimeMode = settingsPreferences.reminderMode.first()
            fixedHour = settingsPreferences.fixedHour.first()
            fixedMinute = settingsPreferences.fixedMinute.first()
            defaultReminderMinutes = settingsPreferences.defaultReminderMinutes.first()
            if (editingAppointment == null && !defaultReminderMinutesLoaded) {
                reminderMinutes = defaultReminderMinutes
                reminderInputText = reminderMinutes.toString()
                defaultReminderMinutesLoaded = true
            }
            // Inizializza override per-appuntamento
            if (editingAppointment != null) {
                reminderModeOverride = editingAppointment.reminderModeOverride
                customFixedHour = editingAppointment.customFixedHour ?: fixedHour
                customFixedMinute = editingAppointment.customFixedMinute ?: fixedMinute
            } else {
                reminderModeOverride = null
                customFixedHour = fixedHour
                customFixedMinute = fixedMinute
            }
        } catch (e: Exception) {
            // Usa valori di default
        }
    }

    // ========== TEMPLATE ==========
    var templateList by remember { mutableStateOf(emptyList<Pair<Int, String>>()) }
    var selectedTemplateId by remember { mutableStateOf(editingAppointment?.templateId ?: 1) }
    var selectedTemplateText by remember { mutableStateOf("") }
    val defaultTemplateText = "Ciao {smsName}, ti ricordo l'appuntamento di domani, {day} {dayNumber} {month} alle ore {time}. 😊"
    var showTemplateBottomSheet by remember { mutableStateOf(false) }

    // ========== DROPDOWN CLIENTI ==========
    var showClientDropdown by remember { mutableStateOf(false) }
    var filteredClients by remember { mutableStateOf(emptyList<Client>()) }

    // ========== PICKER ==========
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showConflictDialog by remember { mutableStateOf(false) }
    var pendingTimeSelection by remember { mutableStateOf<Long?>(null) }
    var isTimeManuallySet by remember { mutableStateOf(false) }
    var showDuplicateClientDialog by remember { mutableStateOf(false) }
    var showRescheduleConfirmDialog by remember { mutableStateOf(false) }
    var pendingRescheduleAppointment by remember { mutableStateOf<Appointment?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    // ========== SMS DI CONFERMA CON LINK CALENDARIO ==========
    val pendingConfirmAppointment by appointmentViewModel.pendingConfirmAppointment.collectAsState()
    val pendingConfirmMessage by appointmentViewModel.pendingConfirmMessage.collectAsState()
    val confirmationSmsSender = remember { ConfirmationSmsSender(context) }

    val isEdit = appointmentId != null

    // ========== CARICA TEMPLATE ==========
    LaunchedEffect(Unit) {
        try {
            val templatesMap = templateManager.getTemplates().first()
            templateList = templatesMap.toList().sortedBy { it.first }

            // Aggiorna il testo del template selezionato
            var found = false
            for (item in templateList) {
                if (item.first == selectedTemplateId) {
                    selectedTemplateText = item.second
                    found = true
                    break
                }
            }
            if (!found && templateList.isNotEmpty()) {
                selectedTemplateText = templateList[0].second
                selectedTemplateId = templateList[0].first
            } else if (templateList.isEmpty()) {
                selectedTemplateText = defaultTemplateText
            }
        } catch (e: Exception) {
            selectedTemplateText = defaultTemplateText
        }
    }

    // ========== SE IN MODIFICA, CARICA I DATI ==========
    LaunchedEffect(editingAppointment?.id) {
        val appointment = editingAppointment
        if (appointment != null) {
            // Ripopoliamo i campi quando i dati dell'appuntamento sono disponibili.
            // Gestisce il caso in cui la form si è composta prima che lo StateFlow emettesse
            // i dati: senza questo, i campi resterebbero vuoti e al salvataggio si
            // sovrascriverebbe l'appuntamento originale con valori vuoti/parziali.
            clientName = appointment.clientName
            clientSmsName = appointment.clientSmsName
            clientPhone = appointment.clientPhone
            note = appointment.note ?: ""
            selectedDate = appointment.dataOra
            reminderMinutes = appointment.reminderMinutesBefore
            reminderModeOverride = appointment.reminderModeOverride
            customFixedHour = appointment.customFixedHour ?: fixedHour
            customFixedMinute = appointment.customFixedMinute ?: fixedMinute
            earlyReminderEnabled = appointment.earlyReminderEnabled
            earlyReminderDate = appointment.earlyReminderDate ?: appointment.computeDefaultEarlyReminderTime()
            isEarlyDateManuallySet = appointment.earlyReminderDate != null

            val savedTemplateId = appointment.templateId
            selectedTemplateId = savedTemplateId

            var found = false
            for (item in templateList) {
                if (item.first == savedTemplateId) {
                    selectedTemplateText = item.second
                    found = true
                    break
                }
            }
            if (!found && templateList.isNotEmpty()) {
                selectedTemplateText = templateList[0].second
            }
        }
    }

    // ========== AGGIORNA REMINDER TEXT ==========
    LaunchedEffect(reminderMinutes) {
        reminderInputText = reminderMinutes.toString()
    }

    // Funzione helper per verificare il conflitto (da usare prima di essere chiamata)
    fun checkConflict(checkTime: Long, dayAppointments: List<Appointment>): Boolean {
        for (appointment in dayAppointments) {
            val diff = checkTime - appointment.dataOra
            if (Math.abs(diff) < 60 * 60 * 1000) {
                return true
            }
        }
        return false
    }

    // Funzione per verificare se il cliente ha già un appuntamento nello stesso giorno
    fun checkDuplicateClient(phone: String, date: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = date }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val day = cal.get(Calendar.DAY_OF_MONTH)

        return appointments.any { appointment ->
            // Se è in modifica, escludi l'appuntamento corrente
            if (isEdit && editingAppointment != null && appointment.id == editingAppointment.id) return@any false
            val appCal = Calendar.getInstance().apply { timeInMillis = appointment.dataOra }
            appCal.get(Calendar.YEAR) == year &&
            appCal.get(Calendar.MONTH) == month &&
            appCal.get(Calendar.DAY_OF_MONTH) == day &&
            appointment.clientPhone == phone
        }
    }

    // Funzione per salvare l'appuntamento
    fun salvaAppuntamento() {
        if (!PhoneUtils.isValidPhone(clientPhone)) {
            // Mostra un messaggio di errore se il numero non è valido
            Toast.makeText(context, "Numero di telefono non valido", Toast.LENGTH_SHORT).show()
            return
        }

        if (isEdit) {
            val base = editingAppointment
            if (base == null) {
                Toast.makeText(context, "Dati non ancora caricati, riprova", Toast.LENGTH_SHORT).show()
                return
            }
            val dateChanged = base.dataOra != selectedDate
            val targetEarlyDate = if (earlyReminderEnabled) {
                earlyReminderDate ?: Appointment(
                    title = "", clientName = "", clientSmsName = "", clientPhone = "", dataOra = selectedDate
                ).computeDefaultEarlyReminderTime()
            } else null
            val earlyDateChanged = base.earlyReminderDate != targetEarlyDate
            val earlyEnabledChanged = base.earlyReminderEnabled != earlyReminderEnabled
            val shouldResetEarlyReminder = (dateChanged || earlyDateChanged || earlyEnabledChanged) && earlyReminderEnabled

            val updatedAppointment = base.copy(
                clientName = clientName,
                clientSmsName = clientSmsName,
                clientPhone = clientPhone,
                dataOra = selectedDate,
                note = note.takeIf { it.isNotBlank() },
                reminderMinutesBefore = reminderMinutes,
                templateId = selectedTemplateId,
                lastModified = System.currentTimeMillis(),
                reminderModeOverride = reminderModeOverride,
                customFixedHour = if (reminderModeOverride == "fixed") customFixedHour else null,
                customFixedMinute = if (reminderModeOverride == "fixed") customFixedMinute else null,
                earlyReminderEnabled = earlyReminderEnabled,
                earlyReminderDate = targetEarlyDate,
                earlyReminderSent = if (shouldResetEarlyReminder) false else base.earlyReminderSent,
                earlyReminderSentAt = if (shouldResetEarlyReminder) null else base.earlyReminderSentAt
            )

            val canSendRescheduleSms = dateChanged && base.isValidPhone() && base.dataOra > System.currentTimeMillis()
            if (canSendRescheduleSms) {
                pendingRescheduleAppointment = updatedAppointment
                showRescheduleConfirmDialog = true
                return
            }

            appointmentViewModel.updateAppointment(updatedAppointment, base.dataOra, sendCancellationSms = false)
            navController.previousBackStackEntry?.savedStateHandle?.set("selected_date_millis", updatedAppointment.dataOra)
            navController.navigateUp()
        } else {
            val earlyTime = if (earlyReminderEnabled) {
                earlyReminderDate ?: Appointment(
                    title = "", clientName = "", clientSmsName = "", clientPhone = "", dataOra = selectedDate
                ).computeDefaultEarlyReminderTime()
            } else null

            val newAppointment = Appointment(
                title = "Appuntamento con $clientName",
                clientName = clientName,
                clientSmsName = clientSmsName,
                clientPhone = clientPhone,
                dataOra = selectedDate,
                note = note.takeIf { it.isNotBlank() },
                reminderMinutesBefore = reminderMinutes,
                templateId = selectedTemplateId,
                reminderModeOverride = reminderModeOverride,
                customFixedHour = if (reminderModeOverride == "fixed") customFixedHour else null,
                customFixedMinute = if (reminderModeOverride == "fixed") customFixedMinute else null,
                earlyReminderEnabled = earlyReminderEnabled,
                earlyReminderDate = earlyTime
            )
            appointmentViewModel.addAppointment(newAppointment)

            // Se l'SMS di conferma è attivo, proponi il dialog invece di uscire subito
            scope.launch {
                val enabled = try {
                    settingsPreferences.confirmSmsEnabled.first()
                } catch (e: Exception) {
                    false
                }
                if (enabled) {
                    val reminderHour = settingsPreferences.confirmReminderHour.first()
                    val reminderMinute = settingsPreferences.confirmReminderMinute.first()
                    val icsBase = settingsPreferences.confirmIcsBaseUrl.first()
                    val service = settingsPreferences.confirmEventService.first()
                    val googleLink = CalendarLinks.googleCalendarLink(
                        newAppointment, service
                    )
                    val icsLink = CalendarLinks.icsScriptUrl(
                        icsBase, newAppointment, reminderHour, reminderMinute, service
                    )
                    val message = CalendarLinks.buildConfirmationMessage(
                        newAppointment, googleLink, icsLink
                    )
                    appointmentViewModel.setPendingConfirm(newAppointment, message)
                } else {
                    navController.previousBackStackEntry?.savedStateHandle?.set("selected_date_millis", newAppointment.dataOra)
                    navController.navigateUp()
                }
            }
        }
    }

    // ========== SUGGERIMENTO ORARIO AUTOMATICO ==========
    LaunchedEffect(selectedDate, appointments) {
        // Se l'utente ha modificato manualmente l'ora, non sovrascrivere
        if (isTimeManuallySet) return@LaunchedEffect

        if (!isEdit) {
            val calendar = Calendar.getInstance().apply { timeInMillis = selectedDate }
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            // Filtra gli appuntamenti dello stesso giorno (escludendo l'appuntamento corrente se in modifica)
            val dayAppointments = appointments.filter { appointment ->
                if (isEdit && editingAppointment != null && appointment.id == editingAppointment.id) return@filter false
                val appCal = Calendar.getInstance().apply { timeInMillis = appointment.dataOra }
                appCal.get(Calendar.YEAR) == year &&
                appCal.get(Calendar.MONTH) == month &&
                appCal.get(Calendar.DAY_OF_MONTH) == day
            }.sortedBy { it.dataOra }

            // Se non ci sono appuntamenti → suggerisci 09:00
            if (dayAppointments.isEmpty()) {
                calendar.set(Calendar.HOUR_OF_DAY, 9)
                calendar.set(Calendar.MINUTE, 0)
                selectedDate = calendar.timeInMillis
            } else {
                // Cerca la prima ora libera a partire dalle 9:00
                // Un appuntamento è valido se l'ora proposta è almeno 60 minuti dopo l'ultimo appuntamento
                // Prendi l'ultimo appuntamento (quello più recente)
                val lastAppointment = dayAppointments.last()
                val lastCal = Calendar.getInstance().apply { timeInMillis = lastAppointment.dataOra }
                val lastHour = lastCal.get(Calendar.HOUR_OF_DAY)
                val lastMinute = lastCal.get(Calendar.MINUTE)

                // Calcola l'ora successiva (last + 60 minuti)
                var suggestedHour: Int
                var suggestedMinute: Int

                // Aggiungi 60 minuti
                var totalMinutes = lastHour * 60 + lastMinute + 60
                if (totalMinutes >= 24 * 60) {
                    totalMinutes = 9 * 60 // Se supera mezzanotte, torna alle 9
                }
                suggestedHour = totalMinutes / 60
                suggestedMinute = totalMinutes % 60

                // Arrotonda alla mezz'ora più vicina
                if (suggestedMinute > 0 && suggestedMinute <= 30) {
                    suggestedMinute = 30
                } else if (suggestedMinute > 30) {
                    suggestedHour += 1
                    suggestedMinute = 0
                }

                // Se l'ora suggerita è oltre le 23, torna alle 9
                if (suggestedHour >= 23) {
                    suggestedHour = 9
                    suggestedMinute = 0
                }

                calendar.set(Calendar.HOUR_OF_DAY, suggestedHour)
                calendar.set(Calendar.MINUTE, suggestedMinute)
                selectedDate = calendar.timeInMillis

                // Verifica se l'ora suggerita è già occupata (conflitto con un altro appuntamento)
                val conflict = checkConflict(selectedDate, dayAppointments)
                if (conflict) {
                    // Cerca il prossimo slot libero
                    var foundAlternative = false
                    for (hour in suggestedHour..22) {
                        for (minute in listOf(0, 30)) {
                            if (hour == suggestedHour && minute == suggestedMinute) continue
                            val checkTime = Calendar.getInstance().apply {
                                set(Calendar.HOUR_OF_DAY, hour)
                                set(Calendar.MINUTE, minute)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.timeInMillis

                            if (!checkConflict(checkTime, dayAppointments)) {
                                calendar.set(Calendar.HOUR_OF_DAY, hour)
                                calendar.set(Calendar.MINUTE, minute)
                                selectedDate = calendar.timeInMillis
                                foundAlternative = true
                                break
                            }
                        }
                        if (foundAlternative) break
                    }
                }
            }
        }
    }

    // ========== FILTRO CLIENTI ==========
    LaunchedEffect(clientName) {
        if (clientName.isNotBlank()) {
            filteredClients = clients.filter {
                it.name.startsWith(clientName, ignoreCase = true)
            }.take(10)
            showClientDropdown = filteredClients.isNotEmpty()
        } else {
            filteredClients = emptyList()
            showClientDropdown = false
        }
    }

    // ========== OSSERVA CLIENTE SELEZIONATO ==========
    LaunchedEffect(selectedClient) {
        selectedClient?.let { client ->
            clientName = client.name
            clientSmsName = client.smsName
            clientPhone = client.phone
            showClientDropdown = false
            // Consuma il cliente selezionato per evitare che venga riutilizzato
            clientViewModel.consumeSelectedClient()
        }
    }

    val presetReminders = listOf(
        Pair(240, "4 ore"),
        Pair(480, "8 ore"),
        Pair(720, "12 ore"),
        Pair(1440, "24 ore")
    )

    // ========== SELEZIONE CONTATTI ==========
    val contactPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            data?.data?.let { contactUri ->
                getContactInfo(context.contentResolver, contactUri)?.let { (name, phone) ->
                    clientName = name
                    clientSmsName = name
                    clientPhone = PhoneUtils.enforcePhoneLimit(phone)
                    showClientDropdown = false
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        }
    }

    val selectedDateIso = remember(selectedDate) {
        SettingsPreferences.timestampToIsoDate(selectedDate)
    }
    val isSelectedDateNonWorking = selectedDateIso in nonWorkingDays
    val isBlockedByNonWorkingDay = isSelectedDateNonWorking && (
        !isEdit ||
            editingAppointment == null ||
            SettingsPreferences.timestampToIsoDate(editingAppointment.dataOra) != selectedDateIso
        )

    val isFormValid = clientName.isNotBlank() &&
                      clientSmsName.isNotBlank() &&
                      clientPhone.isNotBlank() &&
                      selectedDate > 0 &&
                      !isBlockedByNonWorkingDay

    // ========== UI ==========
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isEdit) Icons.Default.Edit else Icons.Default.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isEdit) {
                                if (editingAppointment != null) "Modifica: ${editingAppointment.clientName}"
                                else "Modifica Appuntamento"
                            } else "Nuovo Appuntamento",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    if (isEdit && editingAppointment != null) {
                        IconButton(
                            onClick = {
                                showDeleteConfirmDialog = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Elimina",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!isFormValid && (!isEdit || editingAppointment != null)) {
                        Text(
                            text = if (isBlockedByNonWorkingDay) {
                                "Scegli un giorno lavorativo per salvare"
                            } else {
                                "Compila i campi obbligatori (*) per salvare"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            if (checkDuplicateClient(clientPhone, selectedDate)) {
                                showDuplicateClientDialog = true
                            } else {
                                salvaAppuntamento()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        enabled = isFormValid && !uiState.isLoading && (!isEdit || editingAppointment != null)
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(if (isEdit && editingAppointment != null) "Aggiorna" else "Salva")
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ========== CLIENTE ==========
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Informazioni cliente",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                OutlinedTextField(
                    value = clientName,
                    onValueChange = {
                        clientName = it
                        val matched = clients.find { c -> c.name.equals(it, ignoreCase = true) }
                        if (matched != null) {
                            clientPhone = PhoneUtils.enforcePhoneLimit(matched.phone)
                            clientSmsName = matched.smsName
                        } else if (it.isBlank()) {
                            clientPhone = ""
                            clientSmsName = ""
                        }
                    },
                    label = { Text("Nome Cliente *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        Row {
                            IconButton(
                                onClick = {
                                    navController.navigate("clients_select/${System.currentTimeMillis()}")
                                }
                            ) {
                                Icon(Icons.Default.People, contentDescription = "Rubrica clienti app")
                            }
                            IconButton(
                                onClick = {
                                    if (ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.READ_CONTACTS
                                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                    ) {
                                        val intent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
                                        contactPickerLauncher.launch(intent)
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Contacts, contentDescription = "Rubrica Android")
                            }
                        }
                    }
                )

                OutlinedTextField(
                    value = clientSmsName,
                    onValueChange = { clientSmsName = it },
                    label = { Text("Nome per SMS *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Sms,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    supportingText = {
                        Text(
                            text = "Nome breve da usare nei messaggi SMS",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )

                if (showClientDropdown && filteredClients.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        LazyColumn {
                            items(filteredClients) { client ->
                                ListItem(
                                    headlineContent = { Text(client.name) },
                                    supportingContent = {
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Phone,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(client.phone, style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (client.smsName != client.name) {
                                                Text(
                                                    text = "SMS: ${client.smsName}",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.clickable {
                                        clientName = client.name
                                        clientPhone = client.phone
                                        clientSmsName = client.smsName
                                        showClientDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                // ========== TELEFONO ==========
                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { clientPhone = PhoneUtils.enforcePhoneLimit(it) },
                    label = { Text("Telefono *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = !PhoneUtils.isValidPhone(clientPhone) && clientPhone.isNotBlank(),
                    supportingText = {
                        if (!PhoneUtils.isValidPhone(clientPhone) && clientPhone.isNotBlank()) {
                            Text(
                                text = "Inserisci 9–10 cifre (es. 3331234567 o +393331234567)",
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Text(
                                text = "Inserisci un numero di telefono valido",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )

                // ========== NOTE ==========
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (opzionale)") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Notes,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    minLines = 3
                )
            }
            }

            // ========== DATA E ORA ==========
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Data e ora",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            onClick = { showDatePicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Data",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = SimpleDateFormat("dd/MM/yyyy", Locale.ITALIAN)
                                            .format(Date(selectedDate)),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Modifica data",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                isTimeManuallySet = true
                                showTimePicker = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Ora",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = SimpleDateFormat("HH:mm", Locale.ITALIAN)
                                            .format(Date(selectedDate)),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Modifica ora",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (isSelectedDateNonWorking) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EventBusy,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBlockedByNonWorkingDay) {
                                        "Giorno non lavorativo: scegli un'altra data per salvare"
                                    } else {
                                        "Attenzione: questo giorno è impostato come non lavorativo"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            // ========== PROMEMORIA SMS ==========
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Promemoria SMS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Modalità invio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = reminderModeOverride == null,
                            onClick = { reminderModeOverride = null },
                            label = { Text("Default app", maxLines = 1) }
                        )
                        FilterChip(
                            selected = reminderModeOverride == "fixed",
                            onClick = { reminderModeOverride = "fixed" },
                            label = { Text("Orario fisso", maxLines = 1) }
                        )
                        FilterChip(
                            selected = reminderModeOverride == "minutes_before",
                            onClick = { reminderModeOverride = "minutes_before" },
                            label = { Text("Minuti prima", maxLines = 1) }
                        )
                    }

                    when (reminderModeOverride) {
                        null -> {
                            if (isFixedTimeMode) {
                                Text(
                                    text = "Usa impostazioni app: SMS alle ${String.format("%02d:%02d", fixedHour, fixedMinute)} del giorno prima",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            } else {
                                Text(
                                    text = "Usa impostazioni app: ${reminderMinutes} minuti prima",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        "fixed" -> {
                            Text(
                                text = "Invio SMS alle ${String.format("%02d:%02d", customFixedHour, customFixedMinute)} del giorno prima dell'appuntamento",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            OutlinedButton(
                                onClick = { showTimePickerDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.AccessTime, contentDescription = "Modifica ora")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Modifica orario promemoria")
                            }
                        }
                        "minutes_before" -> {
                            Text(
                                text = "Invia promemoria",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presetReminders.forEach { (minutes, label) ->
                                    FilterChip(
                                        selected = reminderMinutes == minutes,
                                        onClick = {
                                            reminderMinutes = minutes
                                            reminderInputText = minutes.toString()
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = reminderInputText,
                                    onValueChange = { newValue ->
                                        if (newValue.isEmpty()) {
                                            reminderInputText = ""
                                            reminderMinutes = 1
                                        } else {
                                            val value = newValue.toIntOrNull()
                                            if (value != null && value > 0) {
                                                reminderInputText = newValue
                                                reminderMinutes = value
                                            }
                                        }
                                    },
                                    label = { Text("Minuti") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )

                                Text(
                                    text = if (reminderMinutes >= 60) {
                                        val hours = reminderMinutes / 60
                                        val mins = reminderMinutes % 60
                                        if (mins == 0) "$hours ore" else "$hours ore e $mins minuti"
                                    } else {
                                        "$reminderMinutes minuti"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // ========== PROMEMORIA ANTICIPATO (SECONDO SMS) ==========
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Promemoria anticipato",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Invia un secondo SMS di remind qualche giorno prima",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = earlyReminderEnabled,
                            onCheckedChange = { enabled ->
                                earlyReminderEnabled = enabled
                                if (enabled && earlyReminderDate == null) {
                                    val dummy = Appointment(
                                        title = "", clientName = "", clientSmsName = "", clientPhone = "", dataOra = selectedDate
                                    )
                                    earlyReminderDate = dummy.computeDefaultEarlyReminderTime()
                                }
                            }
                        )
                    }

                    if (earlyReminderEnabled) {
                        HorizontalDivider()

                        val currentEarlyDate = earlyReminderDate ?: run {
                            val dummy = Appointment(
                                title = "", clientName = "", clientSmsName = "", clientPhone = "", dataOra = selectedDate
                            )
                            val t = dummy.computeDefaultEarlyReminderTime()
                            earlyReminderDate = t
                            t
                        }
                        val earlyDateStr = SimpleDateFormat("EEE dd MMM yyyy", Locale.ITALIAN).format(Date(currentEarlyDate))
                            .replaceFirstChar { it.titlecase(Locale.ITALIAN) }
                        val earlyTimeStr = SimpleDateFormat("HH:mm", Locale.ITALIAN).format(Date(currentEarlyDate))

                        Text(
                            text = "Data e ora programmata:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showEarlyDatePicker = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(earlyDateStr, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }

                            OutlinedButton(
                                onClick = { showEarlyTimePicker = true },
                                modifier = Modifier.width(110.dp)
                            ) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(earlyTimeStr, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        val now = System.currentTimeMillis()
                        if (currentEarlyDate <= now) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Attenzione: la data/ora impostata è già passata! Il promemoria anticipato non verrà inviato se non la sposti nel futuro.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        } else if (currentEarlyDate >= selectedDate) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Attenzione: il promemoria anticipato è impostato dopo l'orario dell'appuntamento!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Verrà inviato con il Template #2 dedicato ai promemoria anticipati.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // ========== SELEZIONE TEMPLATE SMS ==========
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Message,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Template SMS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = selectedTemplateText.take(50) + if (selectedTemplateText.length > 50) "..." else "",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { showTemplateBottomSheet = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cambia template")
                    }
                }
            }

            if (showTemplateBottomSheet) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                
                ModalBottomSheet(
                    onDismissRequest = { showTemplateBottomSheet = false },
                    sheetState = sheetState
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Seleziona template",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        
                        templateList.forEach { (id, template) ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedTemplateId = id
                                        selectedTemplateText = template
                                        showTemplateBottomSheet = false
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selectedTemplateId == id)
                                        MaterialTheme.colorScheme.primaryContainer
                                    else
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Template #$id",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selectedTemplateId == id)
                                                MaterialTheme.colorScheme.primary
                                            else
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = template,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2
                                        )
                                    }
                                    if (selectedTemplateId == id) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Selezionato",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ========== ERRORE ==========
            val errorMessage = uiState.error
            if (errorMessage != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = errorMessage,
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }

    // ========== DATE PICKER ==========
    if (showDatePicker) {
        val calendar = Calendar.getInstance().apply { timeInMillis = selectedDate }
        DateOnlyPickerDialog(
            onDismissRequest = { showDatePicker = false },
            onDateSelected = { year, month, day ->
                calendar.set(year, month, day)
                val newDate = calendar.timeInMillis
                selectedDate = newDate
                isTimeManuallySet = false // Reset quando si cambia data

                // Aggiorna proporzionalmente il promemoria anticipato sulla nuova data
                // solo se non impostato manualmente o se la data manuale supera la nuova data appuntamento
                if (earlyReminderEnabled) {
                    val prevEarly = earlyReminderDate
                    val earlyHour = if (prevEarly != null) {
                        Calendar.getInstance().apply { timeInMillis = prevEarly }.get(Calendar.HOUR_OF_DAY)
                    } else 10
                    val earlyMinute = if (prevEarly != null) {
                        Calendar.getInstance().apply { timeInMillis = prevEarly }.get(Calendar.MINUTE)
                    } else 0

                    if (!isEarlyDateManuallySet || (prevEarly != null && prevEarly >= newDate)) {
                        val dummy = Appointment(
                            title = "", clientName = "", clientSmsName = "", clientPhone = "", dataOra = newDate
                        )
                        val defaultEarly = dummy.computeDefaultEarlyReminderTime()
                        val newEarlyCal = Calendar.getInstance().apply {
                            timeInMillis = defaultEarly
                            set(Calendar.HOUR_OF_DAY, earlyHour)
                            set(Calendar.MINUTE, earlyMinute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        earlyReminderDate = newEarlyCal.timeInMillis
                        if (prevEarly != null && prevEarly >= newDate) {
                            isEarlyDateManuallySet = false
                        }
                    }
                }

                showDatePicker = false
            },
            initialYear = calendar.get(Calendar.YEAR),
            initialMonth = calendar.get(Calendar.MONTH),
            initialDay = calendar.get(Calendar.DAY_OF_MONTH),
            nonWorkingDays = nonWorkingDays
        )
    }

    // ========== TIME PICKER ==========
    if (showTimePicker) {
        val calendar = Calendar.getInstance().apply { timeInMillis = selectedDate }
        val timePickerState = rememberTimePickerState(
            initialHour = calendar.get(Calendar.HOUR_OF_DAY),
            initialMinute = calendar.get(Calendar.MINUTE),
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Seleziona orario")
                    Text(
                        text = String.format("%02d:%02d", timePickerState.hour, timePickerState.minute),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        calendar.set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        calendar.set(Calendar.MINUTE, timePickerState.minute)
                        val newTime = calendar.timeInMillis

                        // Controlla se l'ora selezionata manualmente è in conflitto
                        val newCal = Calendar.getInstance().apply { timeInMillis = newTime }
                        val year = newCal.get(Calendar.YEAR)
                        val month = newCal.get(Calendar.MONTH)
                        val day = newCal.get(Calendar.DAY_OF_MONTH)

                        val dayAppointments = appointments.filter { appointment ->
                            if (isEdit && editingAppointment != null && appointment.id == editingAppointment.id) return@filter false
                            val appCal = Calendar.getInstance().apply { timeInMillis = appointment.dataOra }
                            appCal.get(Calendar.YEAR) == year &&
                            appCal.get(Calendar.MONTH) == month &&
                            appCal.get(Calendar.DAY_OF_MONTH) == day
                        }

                        val conflict = checkConflict(newTime, dayAppointments)

                        if (conflict) {
                            pendingTimeSelection = newTime
                            showConflictDialog = true
                            isTimeManuallySet = true // Quando l'utente seleziona un'ora, diventa manuale
                            showTimePicker = false
                        } else {
                            selectedDate = newTime
                            isTimeManuallySet = true
                            showTimePicker = false
                        }
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Annulla")
                }
            }
        )
    }

    // ========== EARLY DATE PICKER ==========
    if (showEarlyDatePicker) {
        val currentEarly = earlyReminderDate ?: Appointment(
            title = "", clientName = "", clientSmsName = "", clientPhone = "", dataOra = selectedDate
        ).computeDefaultEarlyReminderTime()
        val earlyCal = Calendar.getInstance().apply { timeInMillis = currentEarly }

        DateOnlyPickerDialog(
            onDismissRequest = { showEarlyDatePicker = false },
            onDateSelected = { year, month, day ->
                earlyCal.set(Calendar.YEAR, year)
                earlyCal.set(Calendar.MONTH, month)
                earlyCal.set(Calendar.DAY_OF_MONTH, day)
                earlyReminderDate = earlyCal.timeInMillis
                isEarlyDateManuallySet = true
                showEarlyDatePicker = false
            },
            initialYear = earlyCal.get(Calendar.YEAR),
            initialMonth = earlyCal.get(Calendar.MONTH),
            initialDay = earlyCal.get(Calendar.DAY_OF_MONTH)
        )
    }

    // ========== EARLY TIME PICKER ==========
    if (showEarlyTimePicker) {
        val currentEarly = earlyReminderDate ?: Appointment(
            title = "", clientName = "", clientSmsName = "", clientPhone = "", dataOra = selectedDate
        ).computeDefaultEarlyReminderTime()
        val earlyCal = Calendar.getInstance().apply { timeInMillis = currentEarly }
        val earlyTimePickerState = rememberTimePickerState(
            initialHour = earlyCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = earlyCal.get(Calendar.MINUTE),
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { showEarlyTimePicker = false },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Orario promemoria anticipato")
                    Text(
                        text = String.format("%02d:%02d", earlyTimePickerState.hour, earlyTimePickerState.minute),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = earlyTimePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        earlyCal.set(Calendar.HOUR_OF_DAY, earlyTimePickerState.hour)
                        earlyCal.set(Calendar.MINUTE, earlyTimePickerState.minute)
                        earlyCal.set(Calendar.SECOND, 0)
                        earlyCal.set(Calendar.MILLISECOND, 0)
                        earlyReminderDate = earlyCal.timeInMillis
                        showEarlyTimePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEarlyTimePicker = false }) {
                    Text("Annulla")
                }
            }
        )
    }

    // ========== TIME PICKER PER ORARIO FISSO SUL GIORNO PRIMA ==========
    if (showTimePickerDialog) {
        val isCustom = reminderModeOverride == "fixed"
        val timePickerState = rememberTimePickerState(
            initialHour = if (isCustom) customFixedHour else fixedHour,
            initialMinute = if (isCustom) customFixedMinute else fixedMinute,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            title = { Text("Orario promemoria SMS") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (isCustom) {
                            customFixedHour = timePickerState.hour
                            customFixedMinute = timePickerState.minute
                        } else {
                            fixedHour = timePickerState.hour
                            fixedMinute = timePickerState.minute
                            scope.launch {
                                settingsPreferences.setFixedTime(fixedHour, fixedMinute)
                            }
                        }
                        showTimePickerDialog = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePickerDialog = false }) {
                    Text("Annulla")
                }
            }
        )
    }

    // ========== DIALOG CONFLITTO ORARIO ==========
    if (showConflictDialog) {
        com.agenda.clienti.presentation.screens.form.dialogs.TimeConflictDialog(
            onDismiss = {
                showConflictDialog = false
                pendingTimeSelection = null
                isTimeManuallySet = true
            },
            onConfirm = {
                pendingTimeSelection?.let { newTime ->
                    selectedDate = newTime
                    pendingTimeSelection = null
                    showConflictDialog = false
                    isTimeManuallySet = true
                }
            },
            onChangeTime = {
                showConflictDialog = false
                pendingTimeSelection = null
                isTimeManuallySet = true
                showTimePicker = true
            }
        )
    }

    // ========== DIALOG CLIENTE DUPLICATO ==========
    if (showDuplicateClientDialog) {
        com.agenda.clienti.presentation.screens.form.dialogs.DuplicateClientDialog(
            clientName = clientName,
            onDismiss = { showDuplicateClientDialog = false },
            onConfirm = {
                showDuplicateClientDialog = false
                salvaAppuntamento()
            }
        )
    }

    // ========== DIALOG SMS DI CONFERMA ==========
    if (pendingConfirmAppointment != null) {
        val appointment = pendingConfirmAppointment!!
        var isSendingConfirm by remember { mutableStateOf(false) }
        com.agenda.clienti.presentation.screens.form.dialogs.ImmediateConfirmSmsDialog(
            appointment = appointment,
            message = pendingConfirmMessage,
            isSending = isSendingConfirm,
            onDismiss = {
                appointmentViewModel.clearPendingConfirm()
                navController.previousBackStackEntry?.savedStateHandle?.set("selected_date_millis", appointment.dataOra)
                navController.navigateUp()
            },
            onSend = {
                isSendingConfirm = true
                scope.launch {
                    val result = confirmationSmsSender.send(appointment, pendingConfirmMessage)
                    if (result is ConfirmationSmsSender.SendResult.Error) {
                        Toast.makeText(
                            context,
                            "SMS non inviato: ${result.reason}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    appointmentViewModel.clearPendingConfirm()
                    navController.previousBackStackEntry?.savedStateHandle?.set("selected_date_millis", appointment.dataOra)
                    navController.navigateUp()
                }
            }
        )
    }

    // ========== DIALOG SPOSTAMENTO APPUNTAMENTO ==========
    if (showRescheduleConfirmDialog && pendingRescheduleAppointment != null && editingAppointment != null) {
        val apptToUpdate = pendingRescheduleAppointment!!
        val oldTime = editingAppointment.dataOra
        com.agenda.clienti.presentation.screens.form.dialogs.RescheduleAppointmentDialog(
            oldDataOra = oldTime,
            newDataOra = apptToUpdate.dataOra,
            clientName = apptToUpdate.clientName,
            onConfirmWithSms = {
                appointmentViewModel.updateAppointment(apptToUpdate, oldTime, sendCancellationSms = true)
                showRescheduleConfirmDialog = false
                navController.previousBackStackEntry?.savedStateHandle?.set("selected_date_millis", apptToUpdate.dataOra)
                navController.navigateUp()
            },
            onConfirmWithoutSms = {
                appointmentViewModel.updateAppointment(apptToUpdate, oldTime, sendCancellationSms = false)
                showRescheduleConfirmDialog = false
                navController.previousBackStackEntry?.savedStateHandle?.set("selected_date_millis", apptToUpdate.dataOra)
                navController.navigateUp()
            },
            onDismiss = {
                showRescheduleConfirmDialog = false
            }
        )
    }

    // ========== DIALOG ELIMINAZIONE APPUNTAMENTO ==========
    if (showDeleteConfirmDialog && editingAppointment != null) {
        val apptToDelete = editingAppointment
        com.agenda.clienti.presentation.screens.form.dialogs.DeleteAppointmentDialog(
            clientName = apptToDelete.clientName,
            dataOra = apptToDelete.dataOra,
            isFuture = apptToDelete.dataOra > System.currentTimeMillis(),
            hasPhone = apptToDelete.isValidPhone(),
            onConfirmWithSms = {
                showDeleteConfirmDialog = false
                appointmentViewModel.deleteAppointment(apptToDelete.id, sendCancellationSms = true)
                navController.navigateUp()
            },
            onConfirmWithoutSms = {
                showDeleteConfirmDialog = false
                appointmentViewModel.deleteAppointment(apptToDelete.id, sendCancellationSms = false)
                navController.navigateUp()
            },
            onDismiss = {
                showDeleteConfirmDialog = false
            }
        )
    }
}

@Composable
fun DateOnlyPickerDialog(
    onDismissRequest: () -> Unit,
    onDateSelected: (year: Int, month: Int, day: Int) -> Unit,
    initialYear: Int,
    initialMonth: Int,
    initialDay: Int,
    nonWorkingDays: Set<String> = emptySet()
) {
    var year by remember { mutableStateOf(initialYear) }
    var month by remember { mutableStateOf(initialMonth) }
    var day by remember { mutableStateOf(initialDay) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Seleziona data") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { year-- }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Anno precedente")
                    }
                    Text("$year", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp))
                    IconButton(onClick = { year++ }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Anno successivo")
                    }
                }

                val monthNames = listOf("Gen", "Feb", "Mar", "Apr", "Mag", "Giu", "Lug", "Ago", "Set", "Ott", "Nov", "Dic")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (month > 0) month-- else { month = 11; year-- }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mese precedente")
                    }
                    Text("${monthNames[month]} $year", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp))
                    IconButton(onClick = {
                        if (month < 11) month++ else { month = 0; year++ }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Mese successivo")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val cal = Calendar.getInstance().apply { set(year, month, 1) }
                val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val firstDay = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("L", "M", "M", "G", "V", "S", "D").forEach { d ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(d, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                val days = mutableListOf<Int?>()
                repeat(firstDay) { days.add(null) }
                for (i in 1..daysInMonth) { days.add(i) }

                while (days.size % 7 != 0) {
                    days.add(null)
                }

                days.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { d ->
                            if (d == null) {
                                Box(modifier = Modifier.weight(1f))
                            } else {
                                val dateIso = SettingsPreferences.toIsoDate(year, month, d)
                                val isNonWorking = dateIso in nonWorkingDays
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (isNonWorking) {
                                                Modifier.background(
                                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                                                    RoundedCornerShape(6.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    TextButton(
                                        onClick = { onDateSelected(year, month, d) },
                                        enabled = !isNonWorking,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = getCalendarDayColor(d, month, year, day),
                                            disabledContentColor = MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                                        )
                                    ) {
                                        Text(
                                            text = d.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            textDecoration = if (isNonWorking) {
                                                androidx.compose.ui.text.style.TextDecoration.LineThrough
                                            } else {
                                                null
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDateSelected(year, month, day) }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Annulla")
            }
        }
    )
}