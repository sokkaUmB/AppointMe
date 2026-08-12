package com.agenda.clienti.domain.repository

import com.agenda.clienti.domain.model.Client
import kotlinx.coroutines.flow.Flow

interface ClientRepository {
    fun getAll(): Flow<List<Client>>
    suspend fun getById(id: String): Client?
    suspend fun search(query: String): List<Client>
    suspend fun insert(client: Client): Result<Unit>
    suspend fun update(client: Client): Result<Unit>
    suspend fun delete(id: String): Result<Unit>
}
