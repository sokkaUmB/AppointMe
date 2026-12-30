package com.agenda.clienti.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.ui.theme.SmsStatusColors

@Composable
fun SmsStatusBadge(
    label: String,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
fun AppointmentSmsStatusBadge(
    appointment: Appointment,
    modifier: Modifier = Modifier
) {
    val isSmsSent = appointment.reminderSent || appointment.confirmationSmsSent
    val isSmsScheduled = !isSmsSent && appointment.isValidPhone() && appointment.dataOra > System.currentTimeMillis()
    val (color, label) = when {
        isSmsSent -> SmsStatusColors.Sent to "Inviato"
        isSmsScheduled -> SmsStatusColors.Pending to "Attesa"
        else -> SmsStatusColors.Unsent to "Nessuno"
    }
    SmsStatusBadge(
        label = label,
        containerColor = color,
        modifier = modifier
    )
}
