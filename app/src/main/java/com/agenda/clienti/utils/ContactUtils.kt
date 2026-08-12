package com.agenda.clienti.utils

import android.content.ContentResolver
import android.net.Uri
import android.provider.ContactsContract

fun getContactInfo(contentResolver: ContentResolver, contactUri: Uri): Pair<String, String>? {
    var name: String? = null
    var phone: String? = null

    val projection = arrayOf(
        ContactsContract.Contacts._ID,
        ContactsContract.Contacts.DISPLAY_NAME
    )
    
    contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val id = cursor.getString(0)
            name = cursor.getString(1)
            
            if (!id.isNullOrEmpty()) {
                val phoneCursor = contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
                    arrayOf(id),
                    null
                )
                phoneCursor?.use { pc ->
                    if (pc.moveToFirst()) {
                        phone = pc.getString(0)?.replace(" ", "")
                    }
                }
            }
        }
    }
    
    return if (name != null && phone != null) Pair(name!!, phone!!) else null
}
