package com.fosskit.contacts.ui.navigation

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fosskit.contacts.data.ContactItem
import com.fosskit.contacts.data.ContactsRepository
import com.fosskit.contacts.data.PreferencesManager
import com.fosskit.contacts.data.UserPreferences
import com.fosskit.contacts.ui.screens.AboutSettingsScreen
import com.fosskit.contacts.ui.screens.AppearanceSettingsScreen
import com.fosskit.contacts.ui.screens.BackupSettingsScreen
import com.fosskit.contacts.ui.screens.ContactDetailScreen
import com.fosskit.contacts.ui.screens.ContactEditScreen
import com.fosskit.contacts.ui.screens.DisplaySettingsScreen
import com.fosskit.contacts.ui.screens.MainTabsScreen
import com.fosskit.contacts.ui.screens.SettingsScreen

object Routes {
    const val MAIN_TABS = "main_tabs"
    const val CONTACT_DETAIL = "contact_detail/{contactId}"
    const val CONTACT_EDIT = "contact_edit?contactId={contactId}&phone={phone}&name={name}"
    const val SETTINGS = "settings"
    const val SETTINGS_APPEARANCE = "settings/appearance"
    const val SETTINGS_DISPLAY = "settings/display"
    const val SETTINGS_BACKUP = "settings/backup"
    const val SETTINGS_ABOUT = "settings/about"

    fun contactDetail(contactId: Long) = "contact_detail/$contactId"

    fun contactEdit(
        contactId: Long = -1L,
        phone: String = "",
        name: String = ""
    ): String {
        val encodedPhone = Uri.encode(phone)
        val encodedName = Uri.encode(name)
        return "contact_edit?contactId=$contactId&phone=$encodedPhone&name=$encodedName"
    }
}

sealed class ExternalLaunchRequest {
    data class ViewContact(val contactId: Long) : ExternalLaunchRequest()
    data class EditContact(val contactId: Long) : ExternalLaunchRequest()
    data class InsertContact(val phone: String = "", val name: String = "") : ExternalLaunchRequest()
}

@Composable
fun FosskitNavGraph(
    preferences: UserPreferences,
    preferencesManager: PreferencesManager,
    externalRequest: ExternalLaunchRequest?,
    onExternalRequestHandled: () -> Unit
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val repository = remember(context) { ContactsRepository(context.applicationContext) }
    var contacts by remember { mutableStateOf<List<ContactItem>>(emptyList()) }
    var hasLoadedContacts by remember { mutableStateOf(false) }

    LaunchedEffect(externalRequest) {
        when (externalRequest) {
            is ExternalLaunchRequest.ViewContact -> {
                navController.navigate(Routes.contactDetail(externalRequest.contactId))
                onExternalRequestHandled()
            }
            is ExternalLaunchRequest.EditContact -> {
                navController.navigate(Routes.contactEdit(contactId = externalRequest.contactId))
                onExternalRequestHandled()
            }
            is ExternalLaunchRequest.InsertContact -> {
                navController.navigate(
                    Routes.contactEdit(
                        phone = externalRequest.phone,
                        name = externalRequest.name
                    )
                )
                onExternalRequestHandled()
            }
            null -> Unit
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.MAIN_TABS,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        composable(Routes.MAIN_TABS) {
            MainTabsScreen(
                preferences = preferences,
                repository = repository,
                contacts = contacts,
                hasLoaded = hasLoadedContacts,
                onContactsLoaded = { loaded ->
                    contacts = loaded
                    hasLoadedContacts = true
                },
                onContactClick = { contactId ->
                    navController.navigate(Routes.contactDetail(contactId))
                },
                onAddContact = {
                    navController.navigate(Routes.contactEdit())
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(
            route = Routes.CONTACT_DETAIL,
            arguments = listOf(navArgument("contactId") { type = NavType.LongType })
        ) { backStackEntry ->
            val contactId = backStackEntry.arguments?.getLong("contactId") ?: -1L
            ContactDetailScreen(
                contactId = contactId,
                repository = repository,
                onBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate(Routes.contactEdit(contactId = id)) }
            )
        }

        composable(
            route = Routes.CONTACT_EDIT,
            arguments = listOf(
                navArgument("contactId") { type = NavType.LongType; defaultValue = -1L },
                navArgument("phone") { type = NavType.StringType; defaultValue = "" },
                navArgument("name") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val contactId = backStackEntry.arguments?.getLong("contactId") ?: -1L
            val phone = backStackEntry.arguments?.getString("phone").orEmpty()
            val name = backStackEntry.arguments?.getString("name").orEmpty()
            ContactEditScreen(
                contactId = contactId,
                initialPhone = phone,
                initialName = name,
                repository = repository,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenAppearance = { navController.navigate(Routes.SETTINGS_APPEARANCE) },
                onOpenDisplay = { navController.navigate(Routes.SETTINGS_DISPLAY) },
                onOpenBackup = { navController.navigate(Routes.SETTINGS_BACKUP) },
                onOpenAbout = { navController.navigate(Routes.SETTINGS_ABOUT) }
            )
        }

        composable(Routes.SETTINGS_APPEARANCE) {
            AppearanceSettingsScreen(
                preferences = preferences,
                preferencesManager = preferencesManager,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS_DISPLAY) {
            DisplaySettingsScreen(
                preferences = preferences,
                preferencesManager = preferencesManager,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS_BACKUP) {
            BackupSettingsScreen(
                repository = repository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS_ABOUT) {
            AboutSettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}