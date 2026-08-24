package com.agenda.clienti.sync

import android.content.Context
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class DriveService(private val context: Context) {

    suspend fun getFileMetadata(): Any? {
        return suspendCancellableCoroutine { continuation ->
            // Versione disabilitata - Google Drive non configurato
            continuation.resume(null)
        }
    }

    suspend fun downloadFile(file: Any): ByteArray {
        return suspendCancellableCoroutine { continuation ->
            // Versione disabilitata
            continuation.resume(ByteArray(0))
        }
    }

    suspend fun uploadFile(data: ByteArray, existingFile: Any? = null) {
        // Versione disabilitata - non fa nulla
        return
    }
}
