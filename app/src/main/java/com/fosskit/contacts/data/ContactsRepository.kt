package com.fosskit.contacts.data

import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

class ContactsRepository(private val context: Context) {

    private val contentResolver: ContentResolver = context.contentResolver

    /**
     * Emits Unit whenever the Android Contacts database changes.
     */
    fun observeContactsChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        contentResolver.registerContentObserver(
            ContactsContract.Contacts.CONTENT_URI,
            true,
            observer
        )
        awaitClose {
            contentResolver.unregisterContentObserver(observer)
        }
    }

    suspend fun loadContacts(
        sortOrder: SortOrder,
        deduplicate: Boolean
    ): List<ContactItem> = withContext(Dispatchers.IO) {
        val phoneMap = loadPrimaryPhones()
        val rawList = mutableListOf<ContactItem>()

        val projection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
            ContactsContract.Contacts.STARRED
        )

        contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
            val lookupIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY)
            val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            val photoIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)
            val starredIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.STARRED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIdx)
                val lookupKey = cursor.getString(lookupIdx).orEmpty()
                val displayName = cursor.getString(nameIdx)?.trim().orEmpty()
                val primaryPhone = phoneMap[id].orEmpty()

                if (displayName.isBlank() && primaryPhone.isBlank()) continue

                val resolvedName = displayName.ifBlank { primaryPhone }
                val nameParts = resolvedName.split(" ", limit = 2)
                val firstName = nameParts.getOrElse(0) { resolvedName }
                val lastName = nameParts.getOrElse(1) { "" }

                rawList.add(
                    ContactItem(
                        id = id,
                        lookupKey = lookupKey,
                        displayName = resolvedName,
                        firstName = firstName,
                        lastName = lastName,
                        primaryPhone = primaryPhone,
                        photoUri = cursor.getString(photoIdx),
                        isStarred = cursor.getInt(starredIdx) == 1
                    )
                )
            }
        }

        val processed = if (deduplicate) {
            rawList.distinctBy { contact ->
                val normalizedName = contact.displayName.lowercase().replace(Regex("\\s+"), " ").trim()
                val digitsOnly = contact.primaryPhone.filter { it.isDigit() }
                val last10 = if (digitsOnly.length > 10) digitsOnly.takeLast(10) else digitsOnly
                "$normalizedName|$last10"
            }
        } else {
            rawList
        }

        when (sortOrder) {
            SortOrder.FIRST_NAME -> processed.sortedBy { it.displayName.lowercase() }
            SortOrder.LAST_NAME -> processed.sortedBy {
                (it.lastName.ifBlank { it.firstName }).lowercase()
            }
        }
    }

    private fun loadPrimaryPhones(): Map<Long, String> {
        val map = HashMap<Long, String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            null
        )?.use { cursor ->
            val contactIdIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val numberIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val contactId = cursor.getLong(contactIdIdx)
                if (!map.containsKey(contactId)) {
                    val number = cursor.getString(numberIdx)?.trim().orEmpty()
                    if (number.isNotBlank()) {
                        map[contactId] = number
                    }
                }
            }
        }
        return map
    }

    suspend fun setStarred(contactId: Long, starred: Boolean) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0)
        }
        contentResolver.update(
            ContactsContract.Contacts.CONTENT_URI,
            values,
            "${ContactsContract.Contacts._ID} = ?",
            arrayOf(contactId.toString())
        )
    }

    suspend fun getContactDetail(contactId: Long): ContactDetail? = withContext(Dispatchers.IO) {
        var displayName = ""
        var lookupKey = ""
        var photoUri: String? = null
        var isStarred = false

        val contactProjection = arrayOf(
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.PHOTO_URI,
            ContactsContract.Contacts.STARRED
        )

        var found = false
        contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            contactProjection,
            "${ContactsContract.Contacts._ID} = ?",
            arrayOf(contactId.toString()),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                found = true
                lookupKey = cursor.getString(0).orEmpty()
                displayName = cursor.getString(1).orEmpty()
                photoUri = cursor.getString(2)
                isStarred = cursor.getInt(3) == 1
            }
        }
        if (!found) return@withContext null

        var firstName = ""
        var lastName = ""
        val phones = mutableListOf<ContactPhone>()
        val emails = mutableListOf<ContactEmail>()
        var birthday = ""
        var note = ""

        val dataProjection = arrayOf(
            ContactsContract.Data.MIMETYPE,
            ContactsContract.Data.DATA1,
            ContactsContract.Data.DATA2,
            ContactsContract.Data.DATA3
        )

        contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            dataProjection,
            "${ContactsContract.Data.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val mime = cursor.getString(0) ?: continue
                val data1 = cursor.getString(1)?.trim().orEmpty()
                val data2 = cursor.getString(2)?.trim().orEmpty()
                val data3 = cursor.getString(3)?.trim().orEmpty()

                when (mime) {
                    ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE -> {
                        if (firstName.isBlank()) firstName = data2
                        if (lastName.isBlank()) lastName = data3
                    }
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE -> {
                        if (data1.isNotBlank()) {
                            val type = data2.toIntOrNull()
                                ?: ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                            val label = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                                context.resources,
                                type,
                                data3
                            ).toString()
                            val normalizedNew = data1.filter { it.isDigit() }.let {
                                if (it.length > 10) it.takeLast(10) else it
                            }
                            val isDuplicate = phones.any { existing ->
                                val normalizedExisting = existing.number.filter { it.isDigit() }.let {
                                    if (it.length > 10) it.takeLast(10) else it
                                }
                                if (normalizedNew.isNotEmpty() && normalizedExisting.isNotEmpty()) {
                                    normalizedNew == normalizedExisting
                                } else {
                                    existing.number == data1
                                }
                            }
                            if (!isDuplicate) {
                                phones.add(ContactPhone(number = data1, type = type, label = label))
                            }
                        }
                    }
                    ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE -> {
                        if (data1.isNotBlank()) {
                            val type = data2.toIntOrNull()
                                ?: ContactsContract.CommonDataKinds.Email.TYPE_HOME
                            val label = ContactsContract.CommonDataKinds.Email.getTypeLabel(
                                context.resources,
                                type,
                                data3
                            ).toString()
                            if (emails.none { it.address.equals(data1, ignoreCase = true) }) {
                                emails.add(ContactEmail(address = data1, type = type, label = label))
                            }
                        }
                    }
                    ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE -> {
                        val eventType = data2.toIntOrNull()
                        if (eventType == ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY && data1.isNotBlank()) {
                            birthday = data1
                        }
                    }
                    ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE -> {
                        if (data1.isNotBlank()) note = data1
                    }
                }
            }
        }

        if (firstName.isBlank() && lastName.isBlank() && displayName.isNotBlank()) {
            val parts = displayName.split(" ", limit = 2)
            firstName = parts.getOrElse(0) { displayName }
            lastName = parts.getOrElse(1) { "" }
        }

        ContactDetail(
            id = contactId,
            lookupKey = lookupKey,
            displayName = displayName.ifBlank { listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ") },
            firstName = firstName,
            lastName = lastName,
            phones = phones,
            emails = emails,
            birthday = birthday,
            note = note,
            photoUri = photoUri,
            isStarred = isStarred
        )
    }

    suspend fun saveContact(
        contactId: Long,
        firstName: String,
        lastName: String,
        phones: List<String>,
        emails: List<String>,
        birthday: String,
        note: String
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val cleanPhones = phones.map { it.trim() }.filter { it.isNotBlank() }
        val cleanEmails = emails.map { it.trim() }.filter { it.isNotBlank() }
        val cleanBirthday = birthday.trim()
        val cleanNote = note.trim()

        val ops = ArrayList<ContentProviderOperation>()

        if (contactId <= 0L) {
            // Create new offline local contact
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build()
            )
            addDataInsertOps(
                ops = ops,
                rawContactId = null,
                firstName = cleanFirst,
                lastName = cleanLast,
                phones = cleanPhones,
                emails = cleanEmails,
                birthday = cleanBirthday,
                note = cleanNote
            )
        } else {
            val rawContactId = findRawContactId(contactId) ?: return@withContext false

            // Clear managed data rows for this raw contact before re-inserting
            val managedMimes = listOf(
                ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE
            )
            for (mime in managedMimes) {
                ops.add(
                    ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                        .withSelection(
                            "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                            arrayOf(rawContactId.toString(), mime)
                        )
                        .build()
                )
            }
            ops.add(
                ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                    .withSelection(
                        "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ? AND ${ContactsContract.CommonDataKinds.Event.TYPE} = ?",
                        arrayOf(
                            rawContactId.toString(),
                            ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
                            ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString()
                        )
                    )
                    .build()
            )

            addDataInsertOps(
                ops = ops,
                rawContactId = rawContactId,
                firstName = cleanFirst,
                lastName = cleanLast,
                phones = cleanPhones,
                emails = cleanEmails,
                birthday = cleanBirthday,
                note = cleanNote
            )
        }

        runCatching {
            contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            true
        }.getOrDefault(false)
    }

    private fun addDataInsertOps(
        ops: ArrayList<ContentProviderOperation>,
        rawContactId: Long?,
        firstName: String,
        lastName: String,
        phones: List<String>,
        emails: List<String>,
        birthday: String,
        note: String
    ) {
        fun newDataInsert(): ContentProviderOperation.Builder {
            val builder = ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
            return if (rawContactId == null) {
                builder.withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
            } else {
                builder.withValue(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
            }
        }

        if (firstName.isNotBlank() || lastName.isNotBlank()) {
            ops.add(
                newDataInsert()
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
                    )
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME, firstName)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME, lastName)
                    .build()
            )
        }

        phones.forEach { number ->
            ops.add(
                newDataInsert()
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                    )
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, number)
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.TYPE,
                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                    )
                    .build()
            )
        }

        emails.forEach { address ->
            ops.add(
                newDataInsert()
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE
                    )
                    .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, address)
                    .withValue(
                        ContactsContract.CommonDataKinds.Email.TYPE,
                        ContactsContract.CommonDataKinds.Email.TYPE_HOME
                    )
                    .build()
            )
        }

        if (birthday.isNotBlank()) {
            ops.add(
                newDataInsert()
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE
                    )
                    .withValue(ContactsContract.CommonDataKinds.Event.START_DATE, birthday)
                    .withValue(
                        ContactsContract.CommonDataKinds.Event.TYPE,
                        ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY
                    )
                    .build()
            )
        }

        if (note.isNotBlank()) {
            ops.add(
                newDataInsert()
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE
                    )
                    .withValue(ContactsContract.CommonDataKinds.Note.NOTE, note)
                    .build()
            )
        }
    }

    private fun findRawContactId(contactId: Long): Long? {
        contentResolver.query(
            ContactsContract.RawContacts.CONTENT_URI,
            arrayOf(ContactsContract.RawContacts._ID),
            "${ContactsContract.RawContacts.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) return cursor.getLong(0)
        }
        return null
    }

    suspend fun deleteContact(contactId: Long): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val deleted = contentResolver.delete(
                ContactsContract.RawContacts.CONTENT_URI,
                "${ContactsContract.RawContacts.CONTACT_ID} = ?",
                arrayOf(contactId.toString())
            )
            deleted > 0
        }.getOrDefault(false)
    }
}