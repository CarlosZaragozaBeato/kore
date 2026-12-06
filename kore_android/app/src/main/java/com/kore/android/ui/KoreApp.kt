package com.kore.android.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Museum
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.kore.android.session.SessionUiState
import com.kore.android.session.SuuntoUiState
import com.kore.android.suunto.SuuntoCredentials
import com.kore.session.ActivityInput
import com.kore.session.MuseumEntryInput
import com.kore.session.PersonalBestInput
import com.kore.session.ShoeInput
import com.kore.session.activities
import com.kore.session.museumEntries
import com.kore.session.personalBests
import com.kore.session.shoes
import com.kore.session.unlinkedActivities

private enum class Destination(val label: String, val icon: ImageVector) {
    Home("Inicio", Icons.Rounded.Home),
    Museum("Museo", Icons.Rounded.Museum),
    Records("Marcas", Icons.Rounded.EmojiEvents),
    Shoes("Zapatillas", Icons.AutoMirrored.Rounded.DirectionsRun),
    Settings("Ajustes", Icons.Rounded.Settings),
}

private val bottomDestinations = Destination.entries.filter { it != Destination.Settings }

@Composable
fun KoreApp(
    state: SessionUiState,
    suuntoState: SuuntoUiState,
    onCreateSession: (String) -> Unit,
    onAddShoe: (ShoeInput) -> Unit,
    onUpdateShoe: (String, ShoeInput) -> Unit,
    onRetireShoe: (String) -> Unit,
    onRemoveShoe: (String) -> Unit,
    onAddShoeKilometers: (String, Double) -> Unit,
    onRemoveShoeKilometers: (String, String) -> Unit,
    onAddActivity: (ActivityInput) -> Unit,
    onRemoveUnlinkedActivities: () -> Unit,
    onAddMuseumEntry: (MuseumEntryInput) -> Unit,
    onUpdateMuseumEntry: (String, MuseumEntryInput) -> Unit,
    onRemoveMuseumEntry: (String) -> Unit,
    onAddMuseumMedia: (String) -> Unit,
    onAddPersonalBest: (PersonalBestInput) -> Unit,
    onUpdatePersonalBest: (String, PersonalBestInput) -> Unit,
    onRemovePersonalBest: (String) -> Unit,
    onSaveSuuntoCredentials: (SuuntoCredentials) -> Unit,
    onSynchronizeSuuntoDate: (String) -> Unit,
    onDisconnectSuunto: () -> Unit,
    onImportSession: () -> Unit,
    onExportSession: () -> Unit,
) {
    var destination by rememberSaveable { mutableStateOf(Destination.Home) }
    var demoMode by rememberSaveable { mutableStateOf(false) }

    if (state == SessionUiState.Loading) {
        LoadingScreen()
        return
    }
    if (state == SessionUiState.Empty && !demoMode) {
        WelcomeScreen(
            onCreate = onCreateSession,
            onImport = onImportSession,
            onExploreDemo = { demoMode = true },
        )
        return
    }
    val realSession = when (state) {
        is SessionUiState.Ready -> state.session
        is SessionUiState.Error -> state.session
        else -> null
    }
    val profileLabel = realSession?.profileLabel ?: "Carlos"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                bottomDestinations.forEach { item ->
                    NavigationBarItem(
                        selected = destination == item,
                        onClick = { destination = item },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        when (destination) {
            Destination.Home -> HomeScreen(
                profileLabel = profileLabel,
                padding = padding,
                demo = realSession == null,
                shoes = realSession?.shoes().orEmpty(),
                onAddKilometers = onAddShoeKilometers,
                onOpenSettings = { destination = Destination.Settings },
            )
            Destination.Museum -> MuseumScreen(
                padding = padding,
                activities = realSession?.activities(),
                entries = realSession?.museumEntries(),
                shoes = realSession?.shoes().orEmpty(),
                onAddActivity = onAddActivity,
                onAddMuseumEntry = onAddMuseumEntry,
                onUpdateMuseumEntry = onUpdateMuseumEntry,
                onRemoveMuseumEntry = onRemoveMuseumEntry,
                onAddMuseumMedia = onAddMuseumMedia,
                suuntoState = suuntoState,
                onImportSuuntoDate = onSynchronizeSuuntoDate,
            )
            Destination.Records -> RecordsScreen(
                padding = padding,
                records = realSession?.personalBests(),
                activities = realSession?.activities().orEmpty(),
                museumEntries = realSession?.museumEntries().orEmpty(),
                onAddPersonalBest = onAddPersonalBest,
                onUpdatePersonalBest = onUpdatePersonalBest,
                onRemovePersonalBest = onRemovePersonalBest,
                suuntoState = suuntoState,
                onImportSuuntoDate = onSynchronizeSuuntoDate,
            )
            Destination.Shoes -> ShoesScreen(
                padding = padding,
                shoes = realSession?.shoes(),
                onAddShoe = onAddShoe,
                onUpdateShoe = onUpdateShoe,
                onRetireShoe = onRetireShoe,
                onRemoveShoe = onRemoveShoe,
                onAddKilometers = onAddShoeKilometers,
                onRemoveKilometers = onRemoveShoeKilometers,
            )
            Destination.Settings -> SettingsScreen(
                padding = padding,
                hasRealSession = realSession != null,
                activityCount = realSession?.activities().orEmpty().size,
                removableActivityCount = realSession?.unlinkedActivities().orEmpty().size,
                onImportSession = onImportSession,
                onExportSession = onExportSession,
                demo = realSession == null,
                onCreateArchive = {
                    demoMode = false
                    destination = Destination.Home
                },
                suuntoState = suuntoState,
                onSaveSuuntoCredentials = onSaveSuuntoCredentials,
                onDisconnectSuunto = onDisconnectSuunto,
                onRemoveUnlinkedActivities = onRemoveUnlinkedActivities,
            )
        }
    }
}
