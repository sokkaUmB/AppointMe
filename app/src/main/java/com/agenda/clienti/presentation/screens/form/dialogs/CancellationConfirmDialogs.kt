package com.agenda.clienti.presentation.screens.form.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RescheduleAppointmentDialog(
    oldDataOra: Long,
    newDataOra: Long,
    clientName: String,
    onConfirmWithSms: () -> Unit,
    onConfirmWithoutSms: () -> Unit,
    onDismiss: () -> Unit
) {
    val dateFormat = SimpleDateFormat("EEEE d MMMM yyyy 'alle' HH:mm", Locale.ITALIAN)
    val oldFormatted = dateFormat.format(Date(oldDataOra)).replaceFirstChar { it.titlecase(Locale.ITALIAN) }
    val newFormatted = dateFormat.format(Date(newDataOra)).replaceFirstChar { it.titlecase(Locale.ITALIAN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.EditCalendar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Spostamento appuntamento",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Hai modificato l'orario per $clientName.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• Precedente: $oldFormatted\n• Nuovo: $newFormatted",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Vuoi inviare un SMS di annullamento per il vecchio orario?",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                Button(
                    onClick = onConfirmWithSms,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sposta e Invia SMS")
                }
                OutlinedButton(
                    onClick = onConfirmWithoutSms,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sposta senza SMS")
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Annulla")
                }
            }
        },
        dismissButton = {}
    )
}

@Composable
fun DeleteAppointmentDialog(
    clientName: String,
    dataOra: Long,
    isFuture: Boolean,
    hasPhone: Boolean,
    onConfirmWithSms: () -> Unit,
    onConfirmWithoutSms: () -> Unit,
    onDismiss: () -> Unit
) {
    val dateFormat = SimpleDateFormat("EEEE d MMMM yyyy 'alle' HH:mm", Locale.ITALIAN)
    val formattedDate = dateFormat.format(Date(dataOra)).replaceFirstChar { it.titlecase(Locale.ITALIAN) }
    val canSendSms = isFuture && hasPhone

    AlertDialog(
        onDismissRequest = onDismiss,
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
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Eliminare l'appuntamento di $clientName del $formattedDate?",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (canSendSms) {
                    Text(
                        text = "Vuoi inviare l'SMS di annullamento al cliente?",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                if (canSendSms) {
                    Button(
                        onClick = onConfirmWithSms,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Elimina e Invia SMS")
                    }
                    OutlinedButton(
                        onClick = onConfirmWithoutSms,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Elimina senza SMS")
                    }
                } else {
                    Button(
                        onClick = onConfirmWithoutSms,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Elimina")
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Annulla")
                }
            }
        },
        dismissButton = {}
    )
}
