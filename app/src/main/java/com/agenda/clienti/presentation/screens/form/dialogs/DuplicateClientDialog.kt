package com.agenda.clienti.presentation.screens.form.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun DuplicateClientDialog(
    clientName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("⚠️ Cliente già presente") },
        text = {
            Text("Il cliente $clientName ha già un appuntamento in questa data. Vuoi comunque inserirlo?")
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Sì, inserisci")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("No, annulla")
            }
        }
    )
}
