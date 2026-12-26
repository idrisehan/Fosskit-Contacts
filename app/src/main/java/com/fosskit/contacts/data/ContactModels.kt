package com.fosskit.contacts.data

data class ContactItem(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val firstName: String = "",
    val lastName: String = "",
    val primaryPhone: String = "",
    val photoUri: String? = null,
    val isStarred: Boolean = false
)

data class ContactPhone(
    val number: String,
    val type: Int,
    val label: String
)

data class ContactEmail(
    val address: String,
    val type: Int,
    val label: String
)

data class ContactDetail(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val firstName: String = "",
    val lastName: String = "",
    val phones: List<ContactPhone> = emptyList(),
    val emails: List<ContactEmail> = emptyList(),
    val birthday: String = "",
    val note: String = "",
    val photoUri: String? = null,
    val isStarred: Boolean = false
)