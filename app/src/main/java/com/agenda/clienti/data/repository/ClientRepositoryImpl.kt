package com.agenda.clienti.data.repository

import com.agenda.clienti.data.database.ClientDao
import com.agenda.clienti.data.model.ClientEntity
import com.agenda.clienti.domain.model.Client
import com.agenda.clienti.domain.repository.ClientRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first

class ClientRepositoryImpl(
    private val dao: ClientDao
) : ClientRepository {

    override fun getAll(): Flow<List<Client>> {
        return dao.getAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getById(id: String): Client? {
        return dao.getById(id)?.toDomain()
    }

    override suspend fun search(query: String): List<Client> {
        return if (query.isBlank()) {
            val entities = dao.getAll().first()
            entities.map { it.toDomain() }
        } else {
            val entities = dao.search(query)
            entities.map { it.toDomain() }
        }
    }

    override suspend fun insert(client: Client): Result<Unit> {
        return try {
            dao.insert(ClientEntity.fromDomain(client))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun update(client: Client): Result<Unit> {
        return try {
            val updated = client.copy(lastModified = System.currentTimeMillis())
            dao.update(ClientEntity.fromDomain(updated))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun delete(id: String): Result<Unit> {
        return try {
            dao.delete(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
