package com.agenda.clienti.presentation.screens.form.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun TimeConflictDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    onChangeTime: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("⚠️ Conflitto orario") },
        text = {
            Text("Esiste già un appuntamento a quest'ora. Vuoi comunque inserirlo?")
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Sì, inserisci")
            }
        },
        dismissButton = {
            TextButton(onClick = onChangeTime) {
                Text("No, modifica ora")
            }
        }
    )
}
