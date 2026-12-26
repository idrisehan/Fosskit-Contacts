package com.fosskit.contacts.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fosskit.contacts.data.ContactsRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactEditScreen(
    contactId: Long,
    initialPhone: String,
    initialName: String,
    repository: ContactsRepository,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val isEditing = contactId > 0L

    var firstName by remember { mutableStateOf(initialName) }
    var lastName by remember { mutableStateOf("") }
    val phones = remember { mutableStateListOf(initialPhone) }
    val emails = remember { mutableStateOf(listOf("")) }
    var birthday by remember { mutableStateOf("") }
    var showBirthdayPicker by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(contactId) {
        if (isEditing) {
            val detail = repository.getContactDetail(contactId)
            if (detail != null) {
                firstName = detail.firstName
                lastName = detail.lastName
                phones.clear()
                if (detail.phones.isNotEmpty()) {
                    phones.addAll(detail.phones.map { it.number })
                } else {
                    phones.add("")
                }
                emails.value = if (detail.emails.isNotEmpty()) {
                    detail.emails.map { it.address }
                } else {
                    listOf("")
                }
                birthday = detail.birthday
                note = detail.note
            }
        }
    }

    val canSave = !isSaving && (
            firstName.isNotBlank() ||
                    lastName.isNotBlank() ||
                    phones.any { it.isNotBlank() } ||
                    emails.value.any { it.isNotBlank() }
            )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Edit Contact" else "New Contact",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.Close, contentDescription = "Cancel")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            isSaving = true
                            scope.launch {
                                val ok = repository.saveContact(
                                    contactId = contactId,
                                    firstName = firstName,
                                    lastName = lastName,
                                    phones = phones.toList(),
                                    emails = emails.value,
                                    birthday = birthday,
                                    note = note
                                )
                                isSaving = false
                                if (ok) onSaved()
                            }
                        },
                        enabled = canSave,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Save")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            OutlinedTextField(
                value = firstName,
                onValueChange = { firstName = it },
                label = { Text("First name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = lastName,
                onValueChange = { lastName = it },
                label = { Text("Last name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Phone",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            phones.forEachIndexed { index, phoneValue ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = phoneValue,
                        onValueChange = { phones[index] = it },
                        label = { Text("Phone ${index + 1}") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                    if (phones.size > 1) {
                        IconButton(onClick = { phones.removeAt(index) }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remove phone")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            TextButton(onClick = { phones.add("") }) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("Add phone")
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Email",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            emails.value.forEachIndexed { index, emailValue ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = emailValue,
                        onValueChange = { updated ->
                            emails.value = emails.value.toMutableList().also { it[index] = updated }
                        },
                        label = { Text("Email ${index + 1}") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.weight(1f)
                    )
                    if (emails.value.size > 1) {
                        IconButton(
                            onClick = {
                                emails.value = emails.value.toMutableList().also { it.removeAt(index) }
                            }
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remove email")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            TextButton(onClick = { emails.value = emails.value + "" }) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("Add email")
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = birthday,
                onValueChange = { birthday = it },
                label = { Text("Birthday (YYYY-MM-DD)") },
                singleLine = true,
                trailingIcon = {
                    Row {
                        if (birthday.isNotBlank()) {
                            IconButton(onClick = { birthday = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear birthday")
                            }
                        }
                        IconButton(onClick = { showBirthdayPicker = true }) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = "Pick birthday")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Notes") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showBirthdayPicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showBirthdayPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            birthday = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .format(DateTimeFormatter.ISO_LOCAL_DATE)
                        }
                        showBirthdayPicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBirthdayPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}