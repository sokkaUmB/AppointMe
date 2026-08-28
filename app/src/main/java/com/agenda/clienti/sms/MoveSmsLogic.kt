package com.agenda.clienti.sms

/**
 * Decisione pura (nessuna dipendenza Android) su cosa fare quando un appuntamento
 * viene spostato (modifica della data/ora) in relazione al promemoria SMS.
 */
object MoveSmsLogic {

    enum class MoveSmsAction {
        /** Promemoria già inviato, data cambiata e SMS automatici abilitati:
         *  SMS di annullamento + ri-gestione del promemoria (immediato se oggi/domani). */
        CancelAndRebook,

        /** Promemoria già inviato, data cambiata ma SMS automatici disabilitati:
         *  nessun SMS automatico; il promemoria resta programmato solo per le date
         *  oltre oggi/domani (per oggi/domani il trigger è già trascorso e nulla parte). */
        RebookOnly,

        /** Promemoria mai inviato: programmazione normale. */
        ScheduleNormal,

        /** Nessuna azione (promemoria già inviato e data invariata). */
        None
    }

    fun decide(
        reminderSent: Boolean,
        dateChanged: Boolean,
        autoMoveSmsEnabled: Boolean
    ): MoveSmsAction = when {
        !reminderSent -> MoveSmsAction.ScheduleNormal
        !dateChanged -> MoveSmsAction.None
        autoMoveSmsEnabled -> MoveSmsAction.CancelAndRebook
        else -> MoveSmsAction.RebookOnly
    }
}