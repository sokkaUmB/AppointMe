package com.agenda.clienti.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index
import com.agenda.clienti.domain.model.Client
import java.util.UUID

@Entity(
    tableName = "clients",
    indices = [
        Index(value = ["name"], name = "idx_client_name_unique"),
        Index(value = ["phone"], name = "idx_client_phone_unique")
    ]
)
data class ClientEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val smsName: String,
    val phone: String,
    val createdAt: Long = System.currentTimeMillis(),
    val lastModified: Long = System.currentTimeMillis()
) {
    fun toDomain(): Client = Client(
        id = id,
        name = name,
        smsName = smsName,
        phone = phone,
        createdAt = createdAt,
        lastModified = lastModified
    )

    companion object {
        fun fromDomain(client: Client): ClientEntity = ClientEntity(
            id = client.id,
            name = client.name,
            smsName = client.smsName,
            phone = client.phone,
            createdAt = client.createdAt,
            lastModified = client.lastModified
        )
    }
}
