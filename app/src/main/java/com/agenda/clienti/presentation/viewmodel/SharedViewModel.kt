package com.agenda.clienti.presentation.viewmodel

import androidx.lifecycle.ViewModel

class SharedViewModel : ViewModel() {
    var clientName: String = ""
    var clientPhone: String = ""
    var selectedDate: Long = 0L
}
