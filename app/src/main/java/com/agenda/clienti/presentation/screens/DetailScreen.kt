package com.agenda.clienti.presentation.screens

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.presentation.viewmodel.AppointmentViewModel
import com.agenda.clienti.sms.CalendarLinks
import com.agenda.clienti.sms.ConfirmationSmsSender
import com.agenda.clienti.utils.SettingsPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    navController: NavController,
    appointmentId: String,
    viewModel: AppointmentViewModel
) {
    val appointments by viewModel.appointments.collectAsState()
    val appointment = appointments.find { it.id == appointmentId }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settingsPreferences = remember { SettingsPreferences(context) }
    val isFixedTimeMode by settingsPreferences.reminderMode.collectAsState(initial = false)
    val fixedHour by settingsPreferences.fixedHour.collectAsState(initial = 10)
    val fixedMinute by settingsPreferences.fixedMinute.collectAsState(initial = 0)

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSingleSmsConfirm by remember { mutableStateOf(false) }
    var isSendingReminder by remember { mutableStateOf(false) }
    var smsPreviewText by remember { mutableStateOf("") }

    var showEarlySmsConfirm by remember { mutableStateOf(false) }
    var isSendingEarlyReminder by remember { mutableStateOf(false) }
    var earlySmsPreviewText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dettaglio Appuntamento") },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    if (appointment != null) {
                        IconButton(onClick = {
                            navController.navigate("form/edit/$appointmentId")
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Modifica")
                        }
                    }
                    IconButton(onClick = {
                        showDeleteConfirm = true
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Elimina")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (appointment == null) {

            val iconPulse by rememberInfiniteTransition(label = "detail_empty_pulse").animateFloat(
                initialValue = 1f,
                targetValue = 1.1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulse"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp).graphicsLayer { scaleX = iconPulse; scaleY = iconPulse },
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Appuntamento non trovato",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ===== TITLE =====
                Text(
                    text = appointment.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                // ===== INFO CARD =====
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DetailInfoRow(
                            icon = Icons.Default.Person,
                            label = "Cliente",
                            value = appointment.clientName
                        )
                        HorizontalDivider()
                        DetailInfoRow(
                            icon = Icons.Default.Call,
                            label = "Telefono",
                            value = appointment.clientPhone,
                            valueColor = MaterialTheme.colorScheme.primary,
                            onClick = {
                                if (appointment.clientPhone.isNotBlank()) {
                                    val intent = Intent(Intent.ACTION_DIAL).apply {
                                        data = Uri.parse("tel:${appointment.clientPhone}")
                                    }
                                    context.startActivity(intent)
                                } else {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Nessun numero di telefono")
                                    }
                                }
                            }
                        )
                        HorizontalDivider()
                        DetailInfoRow(
                            icon = Icons.Default.CalendarToday,
                            label = "Data",
                            value = appointment.getFormattedDate()
                        )
                        if (!appointment.note.isNullOrBlank()) {
                            HorizontalDivider()
                            DetailInfoRow(
                                icon = Icons.AutoMirrored.Filled.Notes,
                                label = "Note",
                                value = appointment.note!!
                            )
                        }
                    }
                }

                // ===== REMINDER CARD =====
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Promemoria SMS",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (appointment.reminderSent) {
                                AssistChip(
                                    onClick = {},
                                    label = { Text("Inviato") },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = Color(0xFF4CAF50),
                                        labelColor = Color.White
                                    ),
                                    modifier = Modifier.height(24.dp)
                                )
                            } else {
                                AssistChip(
                                    onClick = {},
                                    label = { Text("In attesa") },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = Color(0xFFFF9800),
                                        labelColor = Color.White
                                    ),
                                    modifier = Modifier.height(24.dp)
                                )
                            }
                            Text(
                                text = if (appointment.reminderSent && appointment.reminderSentAt != null) {
                                    val cal = java.util.Calendar.getInstance().apply { timeInMillis = appointment.reminderSentAt }
                                    val dayName = when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
                                        java.util.Calendar.MONDAY -> "LUNEDI"
                                        java.util.Calendar.TUESDAY -> "MARTEDI"
                                        java.util.Calendar.WEDNESDAY -> "MERCOLEDI"
                                        java.util.Calendar.THURSDAY -> "GIOVEDI"
                                        java.util.Calendar.FRIDAY -> "VENERDI"
                                        java.util.Calendar.SATURDAY -> "SABATO"
                                        java.util.Calendar.SUNDAY -> "DOMENICA"
                                        else -> ""
                                    }
                                    val time = java.text.SimpleDateFormat("HH:mm", java.util.Locale.ITALIAN).format(java.util.Date(appointment.reminderSentAt))
                                    "Inviato $dayName alle $time"
                                } else {
                                    when (appointment.reminderModeOverride) {
                                        "fixed" -> "Alle ${String.format("%02d:%02d", appointment.customFixedHour ?: fixedHour, appointment.customFixedMinute ?: fixedMinute)} del giorno prima"
                                        "minutes_before" -> "${appointment.reminderMinutesBefore} minuti prima"
                                        else -> if (isFixedTimeMode) {
                                            "Alle ${String.format("%02d:%02d", fixedHour, fixedMinute)} del giorno prima (impostazioni app)"
                                        } else {
                                            "${appointment.reminderMinutesBefore} minuti prima (impostazioni app)"
                                        }
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            enabled = !isSendingReminder && appointment.isValidPhone(),
                            onClick = {
                                scope.launch {
                                    val templateManager = com.agenda.clienti.sms.TemplateManager(context)
                                    val template = templateManager.getTemplateById(appointment.templateId)
                                    smsPreviewText = templateManager.substituteVariables(template, appointment)
                                    showSingleSmsConfirm = true
                                }
                            }
                        ) {
                            Text(
                                if (appointment.reminderSent) "Reinvia promemoria adesso"
                                else "Invia promemoria adesso"
                            )
                        }
                    }
                }

                // ===== PROMEMORIA ANTICIPATO (SECONDO SMS) CARD =====
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Promemoria Anticipato",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = appointment.earlyReminderEnabled,
                                onCheckedChange = { enabled ->
                                    val updated = appointment.copy(
                                        earlyReminderEnabled = enabled,
                                        earlyReminderDate = if (enabled && appointment.earlyReminderDate == null) {
                                            appointment.computeDefaultEarlyReminderTime()
                                        } else appointment.earlyReminderDate,
                                        earlyReminderSent = if (enabled && !appointment.earlyReminderEnabled) false else appointment.earlyReminderSent,
                                        earlyReminderSentAt = if (enabled && !appointment.earlyReminderEnabled) null else appointment.earlyReminderSentAt
                                    )
                                    viewModel.updateAppointment(updated, appointment.dataOra)
                                }
                            )
                        }

                        if (appointment.earlyReminderEnabled) {
                            val scheduledTime = appointment.earlyReminderDate ?: appointment.computeDefaultEarlyReminderTime()
                            val scheduledDateStr = java.text.SimpleDateFormat("EEEE dd MMMM yyyy 'alle' HH:mm", java.util.Locale.ITALIAN)
                                .format(java.util.Date(scheduledTime))
                                .replaceFirstChar { it.titlecase(java.util.Locale.ITALIAN) }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (appointment.earlyReminderSent) {
                                    AssistChip(
                                        onClick = {},
                                        label = { Text("Inviato") },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = Color(0xFF4CAF50),
                                            labelColor = Color.White
                                        ),
                                        modifier = Modifier.height(24.dp)
                                    )
                                } else {
                                    AssistChip(
                                        onClick = {},
                                        label = { Text("In attesa") },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = Color(0xFFFF9800),
                                            labelColor = Color.White
                                        ),
                                        modifier = Modifier.height(24.dp)
                                    )
                                }

                                Text(
                                    text = if (appointment.earlyReminderSent && appointment.earlyReminderSentAt != null) {
                                        val time = java.text.SimpleDateFormat("dd/MM 'alle' HH:mm", java.util.Locale.ITALIAN).format(java.util.Date(appointment.earlyReminderSentAt))
                                        "Inviato il $time"
                                    } else {
                                        "Previsto: $scheduledDateStr"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Button(
                                enabled = !isSendingEarlyReminder && appointment.isValidPhone(),
                                onClick = {
                                    scope.launch {
                                        val templateManager = com.agenda.clienti.sms.TemplateManager(context)
                                        val template = templateManager.getTemplateById(2)
                                        earlySmsPreviewText = templateManager.substituteVariables(template, appointment)
                                        showEarlySmsConfirm = true
                                    }
                                }
                            ) {
                                Text(
                                    if (appointment.earlyReminderSent) "Reinvia anticipo adesso"
                                    else "Invia anticipo adesso"
                                )
                            }
                        } else {
                            Text(
                                text = "Non attivo per questo appuntamento. Attivalo per inviare un secondo SMS con Template #2 qualche giorno prima.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // ===== SMS DI CONFERMA CARD =====
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "SMS di conferma",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(if (appointment.confirmationSmsSent) "Inviato" else "Non inviato")
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (appointment.confirmationSmsSent) Color(0xFF4CAF50) else Color(0xFF9E9E9E),
                                    labelColor = Color.White
                                ),
                                modifier = Modifier.height(24.dp)
                            )
                        }

                        var isResending by remember { mutableStateOf(false) }
                        Button(
                            enabled = !isResending,
                            onClick = {
                                isResending = true
                                scope.launch {
                                    try {
                                        val reminderHour = settingsPreferences.confirmReminderHour.first()
                                        val reminderMinute = settingsPreferences.confirmReminderMinute.first()
                                        val icsBase = settingsPreferences.confirmIcsBaseUrl.first()
                                        val service = settingsPreferences.confirmEventService.first()
                                        val googleLink = CalendarLinks.googleCalendarLink(
                                            appointment, service
                                        )
                                        val icsLink = CalendarLinks.icsScriptUrl(
                                            icsBase, appointment, reminderHour, reminderMinute, service
                                        )
                                        val message = CalendarLinks.buildConfirmationMessage(
                                            appointment, googleLink, icsLink
                                        )
                                        val result = ConfirmationSmsSender(context)
                                            .send(appointment, message)
                                        snackbarHostState.showSnackbar(
                                            when (result) {
                                                is ConfirmationSmsSender.SendResult.Success ->
                                                    "SMS di conferma inviato a ${appointment.clientName}"
                                                is ConfirmationSmsSender.SendResult.Error ->
                                                    "SMS non inviato: ${result.reason}"
                                            }
                                        )
                                    } finally {
                                        isResending = false
                                    }
                                }
                            }
                        ) {
                            Text(
                                if (appointment.confirmationSmsSent) "Reinvia SMS di conferma"
                                else "Invia SMS di conferma"
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog di conferma eliminazione appuntamento
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = "Elimina appuntamento",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "Sei sicuro di voler eliminare questo appuntamento? Questa azione non può essere annullata.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAppointment(appointmentId)
                        scope.launch {
                            snackbarHostState.showSnackbar("Appuntamento eliminato")
                        }
                        showDeleteConfirm = false
                        navController.navigateUp()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Elimina")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Annulla")
                }
            }
        )
    }

    // Dialog di conferma invio singolo SMS promemoria
    if (showSingleSmsConfirm && appointment != null) {
        AlertDialog(
            onDismissRequest = {
                if (!isSendingReminder) showSingleSmsConfirm = false
            },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = if (appointment.reminderSent) "Reinvia promemoria SMS" else "Invia promemoria SMS",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Destinatario: ${appointment.clientName} (${appointment.clientPhone})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Anteprima testo:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(
                            text = smsPreviewText,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSendingReminder,
                    onClick = {
                        isSendingReminder = true
                        scope.launch {
                            val success = com.agenda.clienti.sms.DirectSmsSender.sendReminder(
                                context = context,
                                appointmentId = appointment.id,
                                forceSend = true
                            )
                            isSendingReminder = false
                            showSingleSmsConfirm = false
                            snackbarHostState.showSnackbar(
                                if (success) "Promemoria SMS inviato con successo a ${appointment.clientName}"
                                else "Errore durante l'invio dell'SMS"
                            )
                        }
                    }
                ) {
                    Text("Conferma e Invia")
                }
            },
            dismissButton = {
                if (!isSendingReminder) {
                    TextButton(onClick = { showSingleSmsConfirm = false }) {
                        Text("Annulla")
                    }
                }
            }
        )
    }

    // Dialog di conferma invio singolo SMS promemoria anticipato
    if (showEarlySmsConfirm && appointment != null) {
        AlertDialog(
            onDismissRequest = {
                if (!isSendingEarlyReminder) showEarlySmsConfirm = false
            },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = if (appointment.earlyReminderSent) "Reinvia SMS anticipato" else "Invia SMS anticipato",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Destinatario: ${appointment.clientName} (${appointment.clientPhone})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Anteprima testo (Template #2):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(
                            text = earlySmsPreviewText,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSendingEarlyReminder,
                    onClick = {
                        isSendingEarlyReminder = true
                        scope.launch {
                            val success = com.agenda.clienti.sms.DirectSmsSender.sendEarlyReminder(
                                context = context,
                                appointmentId = appointment.id,
                                forceSend = true
                            )
                            isSendingEarlyReminder = false
                            showEarlySmsConfirm = false
                            snackbarHostState.showSnackbar(
                                if (success) "Promemoria anticipato inviato con successo a ${appointment.clientName}"
                                else "Errore durante l'invio dell'SMS anticipato"
                            )
                        }
                    }
                ) {
                    Text("Conferma e Invia")
                }
            },
            dismissButton = {
                if (!isSendingEarlyReminder) {
                    TextButton(onClick = { showEarlySmsConfirm = false }) {
                        Text("Annulla")
                    }
                }
            }
        )
    }
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val modifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable(onClick = onClick)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}
