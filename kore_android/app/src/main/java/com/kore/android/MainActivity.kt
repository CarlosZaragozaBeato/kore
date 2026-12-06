package com.kore.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kore.android.session.SessionViewModel
import com.kore.android.ui.KoreApp
import com.kore.android.ui.KoreTheme

class MainActivity : ComponentActivity() {
    private val sessionViewModel: SessionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by sessionViewModel.state.collectAsStateWithLifecycle()
            val suuntoState by sessionViewModel.suuntoState.collectAsStateWithLifecycle()
            var pendingMuseumEntryId by rememberSaveable { mutableStateOf<String?>(null) }
            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri -> uri?.let(sessionViewModel::importSession) }
            val exportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json"),
            ) { uri -> uri?.let(sessionViewModel::exportSession) }
            val mediaLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenMultipleDocuments(),
            ) { uris ->
                pendingMuseumEntryId?.let { entryId -> sessionViewModel.addMuseumMedia(entryId, uris) }
                pendingMuseumEntryId = null
            }

            KoreTheme {
                KoreApp(
                    state = state,
                    suuntoState = suuntoState,
                    onCreateSession = sessionViewModel::create,
                    onAddShoe = sessionViewModel::addShoe,
                    onUpdateShoe = sessionViewModel::updateShoe,
                    onRetireShoe = sessionViewModel::retireShoe,
                    onRemoveShoe = sessionViewModel::removeShoe,
                    onAddShoeKilometers = sessionViewModel::addShoeKilometers,
                    onRemoveShoeKilometers = sessionViewModel::removeShoeKilometers,
                    onAddActivity = sessionViewModel::addActivity,
                    onRemoveUnlinkedActivities = sessionViewModel::removeUnlinkedActivities,
                    onAddMuseumEntry = sessionViewModel::addMuseumEntry,
                    onUpdateMuseumEntry = sessionViewModel::updateMuseumEntry,
                    onRemoveMuseumEntry = sessionViewModel::removeMuseumEntry,
                    onAddMuseumMedia = { entryId ->
                        pendingMuseumEntryId = entryId
                        mediaLauncher.launch(arrayOf("image/*", "video/*"))
                    },
                    onAddPersonalBest = sessionViewModel::addPersonalBest,
                    onUpdatePersonalBest = sessionViewModel::updatePersonalBest,
                    onRemovePersonalBest = sessionViewModel::removePersonalBest,
                    onSaveSuuntoCredentials = sessionViewModel::saveSuuntoCredentials,
                    onSynchronizeSuuntoDate = sessionViewModel::synchronizeSuuntoDate,
                    onDisconnectSuunto = sessionViewModel::disconnectSuunto,
                    onImportSession = {
                        importLauncher.launch(arrayOf("application/json", "text/plain"))
                    },
                    onExportSession = { exportLauncher.launch("Kore.kore.json") },
                )
            }
        }
    }
}
