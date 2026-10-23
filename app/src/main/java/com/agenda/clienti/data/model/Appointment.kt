package com.agenda.clienti.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index
import com.agenda.clienti.domain.model.Appointment
import java.util.UUID

@Entity(
    tableName = "appointments",
    indices = [
        Index(value = ["dataOra"], name = "idx_appointment_time"),
        Index(value = ["clientName"], name = "idx_client_name")
    ]
)
data class AppointmentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val clientName: String,
    val clientSmsName: String,
    val clientPhone: String,
    val dataOra: Long,
    val note: String? = null,
    val reminderMinutesBefore: Int = 1440,
    val templateId: Int = 1,
    val lastModified: Long = System.currentTimeMillis(),
    val reminderSent: Boolean = false,
    val reminderModeOverride: String? = null,
    val customFixedHour: Int? = null,
    val customFixedMinute: Int? = null,
    val confirmationSmsSent: Boolean = false,
    val reminderSentAt: Long? = null,
    val earlyReminderEnabled: Boolean = false,
    val earlyReminderDate: Long? = null,
    val earlyReminderSent: Boolean = false,
    val earlyReminderSentAt: Long? = null
) {
    fun toDomain(): Appointment = Appointment(
        id = id,
        title = title,
        clientName = clientName,
        clientSmsName = clientSmsName,
        clientPhone = clientPhone,
        dataOra = dataOra,
        note = note,
        reminderMinutesBefore = reminderMinutesBefore,
        templateId = templateId,
        lastModified = lastModified,
        reminderSent = reminderSent,
        reminderModeOverride = reminderModeOverride,
        customFixedHour = customFixedHour,
        customFixedMinute = customFixedMinute,
        confirmationSmsSent = confirmationSmsSent,
        reminderSentAt = reminderSentAt,
        earlyReminderEnabled = earlyReminderEnabled,
        earlyReminderDate = earlyReminderDate,
        earlyReminderSent = earlyReminderSent,
        earlyReminderSentAt = earlyReminderSentAt
    )

    companion object {
        fun fromDomain(appointment: Appointment): AppointmentEntity = AppointmentEntity(
            id = appointment.id.ifEmpty { UUID.randomUUID().toString() },
            title = appointment.title,
            clientName = appointment.clientName,
            clientSmsName = appointment.clientSmsName,
            clientPhone = appointment.clientPhone,
            dataOra = appointment.dataOra,
            note = appointment.note,
            reminderMinutesBefore = appointment.reminderMinutesBefore,
            templateId = appointment.templateId,
            lastModified = appointment.lastModified,
            reminderSent = appointment.reminderSent,
            reminderModeOverride = appointment.reminderModeOverride,
            customFixedHour = appointment.customFixedHour,
            customFixedMinute = appointment.customFixedMinute,
            confirmationSmsSent = appointment.confirmationSmsSent,
            reminderSentAt = appointment.reminderSentAt,
            earlyReminderEnabled = appointment.earlyReminderEnabled,
            earlyReminderDate = appointment.earlyReminderDate,
            earlyReminderSent = appointment.earlyReminderSent,
            earlyReminderSentAt = appointment.earlyReminderSentAt
        )
    }
}
