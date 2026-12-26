package com.fosskit.contacts

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.fosskit.contacts.data.PreferencesManager
import com.fosskit.contacts.data.UserPreferences
import com.fosskit.contacts.ui.navigation.ExternalLaunchRequest
import com.fosskit.contacts.ui.navigation.FosskitNavGraph
import com.fosskit.contacts.ui.theme.FosskitContactsTheme

class MainActivity : ComponentActivity() {

    private var pendingExternalRequest by mutableStateOf<ExternalLaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        pendingExternalRequest = parseExternalIntent(intent)
        val preferencesManager = PreferencesManager(applicationContext)

        setContent {
            val preferences by preferencesManager.preferencesFlow.collectAsState(
                initial = UserPreferences()
            )

            FosskitContactsTheme(
                themeMode = preferences.themeMode,
                accentPalette = preferences.accentPalette
            ) {
                FosskitNavGraph(
                    preferences = preferences,
                    preferencesManager = preferencesManager,
                    externalRequest = pendingExternalRequest,
                    onExternalRequestHandled = { pendingExternalRequest = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingExternalRequest = parseExternalIntent(intent)
    }

    private fun parseExternalIntent(intent: Intent?): ExternalLaunchRequest? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_VIEW -> {
                val id = resolveContactId(intent.data) ?: return null
                ExternalLaunchRequest.ViewContact(id)
            }
            Intent.ACTION_EDIT -> {
                val id = resolveContactId(intent.data) ?: return null
                ExternalLaunchRequest.EditContact(id)
            }
            Intent.ACTION_INSERT, Intent.ACTION_INSERT_OR_EDIT -> {
                val phone = intent.getStringExtra(ContactsContract.Intents.Insert.PHONE).orEmpty()
                val name = intent.getStringExtra(ContactsContract.Intents.Insert.NAME).orEmpty()
                ExternalLaunchRequest.InsertContact(phone = phone, name = name)
            }
            else -> null
        }
    }

    private fun resolveContactId(uri: Uri?): Long? {
        if (uri == null) return null
        // Handles standard content://com.android.contacts/contacts/{id} URIs
        uri.lastPathSegment?.toLongOrNull()?.let { return it }

        // Fallback for lookup URIs (content://com.android.contacts/contacts/lookup/...)
        return runCatching {
            val lookupUri = ContactsContract.Contacts.lookupContact(contentResolver, uri)
            lookupUri?.lastPathSegment?.toLongOrNull()
        }.getOrNull()
    }
}