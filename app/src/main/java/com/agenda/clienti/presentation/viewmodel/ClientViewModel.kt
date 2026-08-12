package com.agenda.clienti.presentation.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenda.clienti.data.database.AppointmentDatabase
import com.agenda.clienti.data.repository.ClientRepositoryImpl
import com.agenda.clienti.domain.model.Client
import com.agenda.clienti.domain.repository.ClientRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ClientViewModel(application: Application) : ViewModel() {

    private val repository: ClientRepository = ClientRepositoryImpl(
        AppointmentDatabase.getInstance(application).clientDao()
    )

    private val _uiState = MutableStateFlow(ClientUiState())
    val uiState: StateFlow<ClientUiState> = _uiState.asStateFlow()

    val clients = repository.getAll().stateIn(
        scope = viewModelScope,
        started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _searchResults = MutableStateFlow<List<Client>>(emptyList())
    val searchResults: StateFlow<List<Client>> = _searchResults.asStateFlow()
    
    // Stato per il cliente selezionato dalla rubrica interna
    private val _selectedClient = MutableStateFlow<Client?>(null)
    val selectedClient: StateFlow<Client?> = _selectedClient.asStateFlow()

    fun selectClient(client: Client) {
        _selectedClient.value = client
    }

    fun consumeSelectedClient(): Client? {
        val client = _selectedClient.value
        _selectedClient.value = null
        return client
    }

    fun addClient(client: Client) {
        viewModelScope.launch {
            if (!client.isValid()) {
                _uiState.update { it.copy(error = "Dati cliente non validi") }
                return@launch
            }
            repository.insert(client)
            _uiState.update { it.copy(error = null) }
        }
    }

    fun updateClient(client: Client) {
        viewModelScope.launch {
            repository.update(client)
        }
    }

    fun deleteClient(id: String) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }

    fun searchClients(query: String) {
        viewModelScope.launch {
            val results = repository.search(query)
            _searchResults.value = results
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    data class ClientUiState(
        val isLoading: Boolean = false,
        val error: String? = null
    )
}
