package com.agenda.clienti.presentation.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenda.clienti.data.database.AppointmentDatabase
import com.agenda.clienti.data.repository.AppointmentRepositoryImpl
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.domain.repository.AppointmentRepository
import com.agenda.clienti.notifications.UserNotificationScheduler
import com.agenda.clienti.sms.SmsScheduler
import com.agenda.clienti.sms.CancellationSmsSender
import com.agenda.clienti.sms.TemplateManager
import com.agenda.clienti.sms.ReminderTimeLogic
import com.agenda.clienti.sms.MoveSmsLogic
import com.agenda.clienti.utils.SettingsPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class AppointmentViewModel(private val application: Application) : ViewModel() {

    private val repository: AppointmentRepository = AppointmentRepositoryImpl(
        AppointmentDatabase.getInstance(application).appointmentDao()
    )
    private val smsScheduler = SmsScheduler(application)
    private val cancellationSmsSender = CancellationSmsSender(application)
    private val userNotificationScheduler = UserNotificationScheduler(application)
    private val settingsPreferences = SettingsPreferences(application)

    private val _uiState = MutableStateFlow(AppointmentUiState())
    val uiState: StateFlow<AppointmentUiState> = _uiState.asStateFlow()

    private val _pendingConfirmAppointment = MutableStateFlow<Appointment?>(null)
    val pendingConfirmAppointment: StateFlow<Appointment?> = _pendingConfirmAppointment.asStateFlow()

    private val _pendingConfirmMessage = MutableStateFlow("")
    val pendingConfirmMessage: StateFlow<String> = _pendingConfirmMessage.asStateFlow()

    fun setPendingConfirm(appointment: Appointment, message: String) {
        _pendingConfirmAppointment.value = appointment
        _pendingConfirmMessage.value = message
    }

    fun clearPendingConfirm() {
        _pendingConfirmAppointment.value = null
        _pendingConfirmMessage.value = ""
    }

    val appointments = repository.getAll().stateIn(
        scope = viewModelScope,
        started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            appointments.collect {
                if (_uiState.value.isLoading) {
                    _uiState.update { state -> state.copy(isLoading = false) }
                }
            }
        }
    }

    fun refreshAppointments() {
        _uiState.update { it.copy(isLoading = true, error = null) }
    }

    fun addAppointment(appointment: Appointment) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, error = null) }
                Log.d("AppViewModel", "🆕 addAppointment: ${appointment.clientName} con templateId=${appointment.templateId}")
                val appointmentToSave = if (appointment.id.isEmpty()) {
                    appointment.copy(id = java.util.UUID.randomUUID().toString())
                } else {
                    appointment
                }
                val result = repository.insert(appointmentToSave)
                if (result.isSuccess) {
                    Log.d("AppViewModel", "✅ Appuntamento salvato, programmo SMS...")
                    scheduleReminder(appointmentToSave)
                    scheduleUserNotification(appointmentToSave)
                    _uiState.update { it.copy(error = null, success = true) }
                } else {
                    Log.d("AppViewModel", "❌ Errore salvataggio: ${result.exceptionOrNull()?.message}")
                    _uiState.update { it.copy(error = result.exceptionOrNull()?.message ?: "Errore durante il salvataggio", isLoading = false) }
                }
            } catch (e: Exception) {
                Log.d("AppViewModel", "❌ Eccezione: ${e.message}")
                _uiState.update { it.copy(error = e.message ?: "Errore durante il salvataggio", isLoading = false) }
            }
        }
    }

    fun updateAppointment(appointment: Appointment, oldDataOra: Long = appointment.dataOra) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, error = null) }
                if (appointment.id.isEmpty()) {
                    _uiState.update { it.copy(error = "ID appuntamento non valido", isLoading = false) }
                    return@launch
                }
                
                val updated = appointment.copy(lastModified = System.currentTimeMillis())
                val result = repository.update(updated)
                
                if (result.isSuccess) {
                    smsScheduler.cancelReminder(updated.id)
                    userNotificationScheduler.cancelFor(updated.id)

                    val dateChanged = oldDataOra != updated.dataOra
                    if (dateChanged || !updated.earlyReminderSent) {
                        repository.resetEarlyReminderSent(updated.id)
                    }
                    val effectiveAppointment = if (dateChanged) {
                        updated.copy(earlyReminderSent = false, earlyReminderSentAt = null)
                    } else updated

                    val autoMoveSmsEnabled = settingsPreferences.autoMoveSmsEnabled.first()

                    when (MoveSmsLogic.decide(
                        effectiveAppointment.reminderSent, dateChanged, autoMoveSmsEnabled
                    )) {
                        MoveSmsLogic.MoveSmsAction.CancelAndRebook -> {
                            cancellationSmsSender.send(effectiveAppointment, oldDataOra)
                            repository.resetReminderSent(effectiveAppointment.id)

                            if (ReminderTimeLogic.shouldSendImmediateReminder(
                                    effectiveAppointment.dataOra, System.currentTimeMillis()
                                )
                            ) {
                                val sent = sendImmediateReminder(effectiveAppointment)
                                if (sent) {
                                    repository.markReminderSentAt(effectiveAppointment.id, System.currentTimeMillis())
                                }
                                scheduleReminder(effectiveAppointment.copy(reminderSent = sent, reminderSentAt = if (sent) System.currentTimeMillis() else null))
                            } else {
                                scheduleReminder(effectiveAppointment.copy(reminderSent = false, reminderSentAt = null))
                            }
                        }
                        MoveSmsLogic.MoveSmsAction.RebookOnly -> {
                            scheduleReminder(effectiveAppointment.copy(reminderSent = false, reminderSentAt = null))
                        }
                        MoveSmsLogic.MoveSmsAction.ScheduleNormal -> {
                            scheduleReminder(effectiveAppointment)
                        }
                        MoveSmsLogic.MoveSmsAction.None -> {
                            // Se la data dell'appuntamento non è cambiata ma è stato modificato l'anticipo o altre impostazioni,
                            // riprogrammiamo comunque per aggiornare l'allarme anticipato o standard
                            scheduleReminder(effectiveAppointment)
                        }
                    }

                    scheduleUserNotification(updated)
                    _uiState.update { it.copy(error = null, success = true) }
                } else {
                    _uiState.update { it.copy(error = result.exceptionOrNull()?.message ?: "Errore durante l'aggiornamento", isLoading = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Errore durante l'aggiornamento", isLoading = false) }
            }
        }
    }

    fun deleteAppointment(id: String) {
        android.util.Log.d("AppointmentViewModel", "deleteAppointment id=$id")
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, error = null) }
                smsScheduler.cancelReminder(id)
                userNotificationScheduler.cancelFor(id)

                val appointment = repository.getById(id)
                if (appointment != null && appointment.reminderSent) {
                    cancellationSmsSender.send(appointment, appointment.dataOra)
                }

                val result = repository.delete(id)
                android.util.Log.d("AppointmentViewModel", "deleteAppointment result=$result id=$id")
                if (result.isSuccess) {
                    smsScheduler.rescheduleAllFuture()
                    _uiState.update { it.copy(error = null, isLoading = false) }
                } else {
                    _uiState.update { it.copy(error = result.exceptionOrNull()?.message ?: "Errore durante l'eliminazione", isLoading = false) }
                }
            } catch (e: Exception) {
                android.util.Log.d("AppointmentViewModel", "deleteAppointment exception=${e.message} id=$id")
                _uiState.update { it.copy(error = e.message ?: "Errore durante l'eliminazione", isLoading = false) }
            }
        }
    }

    fun restoreAppointment(appointment: Appointment) {
        android.util.Log.d("AppointmentViewModel", "restoreAppointment id=${appointment.id} title=${appointment.title}")
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, error = null) }
                val result = repository.insert(appointment)
                android.util.Log.d("AppointmentViewModel", "restoreAppointment result=$result id=${appointment.id}")
                if (result.isSuccess) {
                    scheduleUserNotification(appointment)
                    _uiState.update { it.copy(error = null, isLoading = false) }
                } else {
                    _uiState.update { it.copy(error = result.exceptionOrNull()?.message ?: "Errore durante il ripristino", isLoading = false) }
                }
            } catch (e: Exception) {
                android.util.Log.d("AppointmentViewModel", "restoreAppointment exception=${e.message} id=${appointment.id}")
                _uiState.update { it.copy(error = e.message ?: "Errore durante il ripristino", isLoading = false) }
            }
        }
    }

    private suspend fun scheduleReminder(appointment: Appointment) {
        try {
            Log.d("AppViewModel", "📅 scheduleReminder per ${appointment.clientName}")
            smsScheduler.scheduleReminder(appointment)
            Log.d("AppViewModel", "✅ SMS programmato!")
        } catch (e: Exception) {
            Log.d("AppViewModel", "❌ Errore programmazione SMS: ${e.message}")
            android.util.Log.e("AppointmentViewModel", "Errore durante la programmazione SMS", e)
        }
    }

    private suspend fun sendImmediateReminder(appointment: Appointment): Boolean {
        return try {
            val templateManager = TemplateManager(application)
            val template = templateManager.getTemplateById(appointment.templateId)
            val message = templateManager.substituteVariables(template, appointment)

            val smsManager = getSmsManager()
            val parts = smsManager.divideMessage(message)
            smsManager.sendMultipartTextMessage(
                appointment.clientPhone, null, parts, null, null
            )

            com.agenda.clienti.notifications.NotificationHelper(application)
                .showSmsSentNotification(appointment.clientSmsName)
            true
        } catch (e: Exception) {
            Log.e("AppViewModel", "Errore SMS immediato: ${e.message}")
            false
        }
    }

    private fun getSmsManager(): android.telephony.SmsManager {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            application.getSystemService(android.telephony.SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            android.telephony.SmsManager.getDefault()
        } ?: throw IllegalStateException("SmsManager non disponibile")
    }

    private suspend fun scheduleUserNotification(appointment: Appointment) {
        try {
            userNotificationScheduler.scheduleFor(appointment)
        } catch (e: Exception) {
            android.util.Log.e("AppointmentViewModel", "Errore programmazione notifica utente", e)
        }
    }

    fun clearSuccess() {
        _uiState.update { it.copy(success = false) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    data class AppointmentUiState(
        val isLoading: Boolean = false,
        val error: String? = null,
        val success: Boolean = false
    )
}
