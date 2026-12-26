package com.fosskit.contacts.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class VcfManager(
    private val context: Context,
    private val repository: ContactsRepository
) {

    suspend fun exportToVcf(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val contacts = repository.loadContacts(
                sortOrder = SortOrder.FIRST_NAME,
                deduplicate = false
            )
            val sb = StringBuilder()
            var exportedCount = 0

            for (item in contacts) {
                val detail = repository.getContactDetail(item.id) ?: continue
                sb.appendLine("BEGIN:VCARD")
                sb.appendLine("VERSION:3.0")
                sb.appendLine("N:${escapeVcf(detail.lastName)};${escapeVcf(detail.firstName)};;;")
                sb.appendLine("FN:${escapeVcf(detail.displayName)}")
                detail.phones.forEach { phone ->
                    sb.appendLine("TEL;TYPE=CELL:${phone.number}")
                }
                detail.emails.forEach { email ->
                    sb.appendLine("EMAIL;TYPE=HOME:${email.address}")
                }
                if (detail.birthday.isNotBlank()) {
                    sb.appendLine("BDAY:${detail.birthday}")
                }
                if (detail.note.isNotBlank()) {
                    sb.appendLine("NOTE:${escapeVcf(detail.note)}")
                }
                sb.appendLine("END:VCARD")
                exportedCount++
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: error("Could not open file for writing")

            exportedCount
        }
    }

    suspend fun importFromVcf(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val rawText = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Could not read file")

            // Unfold folded vCard lines (CRLF or LF followed by space/tab)
            val unfolded = rawText.replace(Regex("\r?\n[ \t]"), "")
            val lines = unfolded.lines()

            var inCard = false
            var firstName = ""
            var lastName = ""
            var fullName = ""
            val phones = mutableListOf<String>()
            val emails = mutableListOf<String>()
            var birthday = ""
            var note = ""
            var importedCount = 0

            fun resetCard() {
                firstName = ""
                lastName = ""
                fullName = ""
                phones.clear()
                emails.clear()
                birthday = ""
                note = ""
            }

            for (rawLine in lines) {
                val line = rawLine.trim()
                when {
                    line.equals("BEGIN:VCARD", ignoreCase = true) -> {
                        inCard = true
                        resetCard()
                    }
                    line.equals("END:VCARD", ignoreCase = true) && inCard -> {
                        inCard = false
                        if (firstName.isBlank() && lastName.isBlank() && fullName.isNotBlank()) {
                            val parts = fullName.split(" ", limit = 2)
                            firstName = parts.getOrElse(0) { fullName }
                            lastName = parts.getOrElse(1) { "" }
                        }
                        if (firstName.isNotBlank() || lastName.isNotBlank() || phones.isNotEmpty() || emails.isNotEmpty()) {
                            val saved = repository.saveContact(
                                contactId = -1L,
                                firstName = firstName,
                                lastName = lastName,
                                phones = phones.toList(),
                                emails = emails.toList(),
                                birthday = birthday,
                                note = note
                            )
                            if (saved) importedCount++
                        }
                    }
                    inCard -> {
                        val colonIdx = line.indexOf(':')
                        if (colonIdx <= 0) continue
                        val keyPart = line.substring(0, colonIdx).uppercase()
                        val valuePart = unescapeVcf(line.substring(colonIdx + 1).trim())
                        val baseKey = keyPart.substringBefore(';')

                        when (baseKey) {
                            "FN" -> if (valuePart.isNotBlank()) fullName = valuePart
                            "N" -> {
                                val parts = valuePart.split(";")
                                lastName = parts.getOrElse(0) { "" }.trim()
                                firstName = parts.getOrElse(1) { "" }.trim()
                            }
                            "TEL" -> if (valuePart.isNotBlank()) phones.add(valuePart)
                            "EMAIL" -> if (valuePart.isNotBlank()) emails.add(valuePart)
                            "BDAY" -> if (valuePart.isNotBlank()) birthday = valuePart
                            "NOTE" -> if (valuePart.isNotBlank()) note = valuePart
                        }
                    }
                }
            }

            importedCount
        }
    }

    private fun escapeVcf(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace(";", "\\;")
            .replace(",", "\\,")
    }

    private fun unescapeVcf(value: String): String {
        return value
            .replace("\\n", "\n")
            .replace("\\N", "\n")
            .replace("\\;", ";")
            .replace("\\,", ",")
            .replace("\\\\", "\\")
    }
}