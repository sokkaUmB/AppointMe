package com.agenda.clienti.presentation.screens.form.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.agenda.clienti.domain.model.Appointment

@Composable
fun ImmediateConfirmSmsDialog(
    appointment: Appointment,
    message: String,
    isSending: Boolean,
    onDismiss: () -> Unit,
    onSend: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!isSending) {
                onDismiss()
            }
        },
        title = { Text("📨 Invia SMS di conferma?") },
        text = {
            Column {
                Text("Invia subito questo messaggio a ${appointment.clientName} (${appointment.clientPhone})?")
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                if (isSending) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Invio in corso…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSending,
                onClick = onSend
            ) {
                Text("Invia")
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSending,
                onClick = onDismiss
            ) {
                Text("Non inviare")
            }
        }
    )
}
