package com.agenda.clienti.presentation.screens.calendar

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.sms.DirectSmsSender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun BatchSmsDialog(
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    selectedDayAppointments: List<Appointment>,
    dateFormat: SimpleDateFormat,
    timeFormat: SimpleDateFormat,
    context: Context,
    scope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
    onDismiss: () -> Unit
) {
    var isBatchSending by remember { mutableStateOf(false) }
    var batchSendingProgress by remember { mutableStateOf("") }
    var sendOnlyPending by remember { mutableStateOf(true) }

    val selectedCal = Calendar.getInstance().apply {
        set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val validAppointments = selectedDayAppointments.filter { it.isValidPhone() }
    val pendingCount = validAppointments.count { !it.reminderSent }
    val alreadySentCount = validAppointments.count { it.reminderSent }

    val targetAppointments = if (sendOnlyPending) {
        validAppointments.filter { !it.reminderSent }
    } else {
        validAppointments
    }

    AlertDialog(
        onDismissRequest = {
            if (!isBatchSending) {
                onDismiss()
            }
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
                text = "Promemoria SMS del giorno",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Data: ${dateFormat.format(selectedCal.time)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "In attesa: $pendingCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (pendingCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Già inviati: $alreadySentCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                HorizontalDivider()

                if (isBatchSending) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = batchSendingProgress,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Pausa di 4 secondi tra un SMS e l'altro per proteggere la rete...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Destinatari selezionati:",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        targetAppointments.take(5).forEach { app ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "• ${timeFormat.format(Date(app.dataOra))} - ${app.clientName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                if (app.reminderSent) {
                                    Text(
                                        text = "(inviato)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (targetAppointments.size > 5) {
                            Text(
                                text = "... e altri ${targetAppointments.size - 5} clienti",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (alreadySentCount > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { sendOnlyPending = !sendOnlyPending }
                            ) {
                                Checkbox(
                                    checked = sendOnlyPending,
                                    onCheckedChange = { sendOnlyPending = it }
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Invia solo a chi non l'ha ancora ricevuto",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isBatchSending) {
                Button(
                    enabled = targetAppointments.isNotEmpty(),
                    onClick = {
                        isBatchSending = true
                        scope.launch {
                            var successCount = 0
                            val total = targetAppointments.size
                            for ((index, app) in targetAppointments.withIndex()) {
                                batchSendingProgress = "Invio a ${app.clientName} (${index + 1}/$total)..."
                                val success = DirectSmsSender.sendReminder(
                                    context = context,
                                    appointmentId = app.id,
                                    forceSend = !sendOnlyPending
                                )
                                if (success) {
                                    successCount++
                                }
                                if (index < total - 1) {
                                    delay(4000L)
                                }
                            }
                            isBatchSending = false
                            onDismiss()
                            snackbarHostState.showSnackbar("Completato: $successCount di $total SMS inviati")
                        }
                    }
                ) {
                    Text("Invia (${targetAppointments.size} SMS)")
                }
            }
        },
        dismissButton = {
            if (!isBatchSending) {
                TextButton(onClick = onDismiss) {
                    Text("Annulla")
                }
            }
        }
    )
}
