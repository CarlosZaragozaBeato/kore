package com.kore.android.session

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kore.session.SessionDocument
import com.kore.session.ActivityInput
import com.kore.session.MuseumEntryInput
import com.kore.session.PersonalBestInput
import com.kore.session.ShoeInput
import com.kore.session.addShoe
import com.kore.session.addActivity
import com.kore.session.unlinkedActivities
import com.kore.session.removeUnlinkedActivities
import com.kore.session.addMuseumEntry
import com.kore.session.addMuseumMedia
import com.kore.session.updateMuseumEntry
import com.kore.session.removeMuseumEntry
import com.kore.session.addPersonalBest
import com.kore.session.updatePersonalBest
import com.kore.session.removePersonalBest
import com.kore.session.retireShoe
import com.kore.session.removeShoe
import com.kore.session.updateShoe
import com.kore.session.addShoeKilometers
import com.kore.session.removeShoeKilometers
import com.kore.session.SuuntoWorkoutAdapter
import com.kore.session.importActivities
import com.kore.session.addActivityDetails
import com.kore.session.FitWorkoutParser
import com.kore.android.suunto.SecureSuuntoStore
import com.kore.android.suunto.SuuntoApiClient
import com.kore.android.suunto.SuuntoCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

sealed interface SessionUiState {
    data object Loading : SessionUiState
    data object Empty : SessionUiState
    data class Ready(val session: SessionDocument, val message: String? = null) : SessionUiState
    data class Error(val message: String, val session: SessionDocument? = null) : SessionUiState
}

data class SuuntoUiState(
    val configured: Boolean,
    val syncing: Boolean = false,
    val message: String? = null,
    val lastWorkoutCount: Int? = null,
)

class SessionViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AndroidSessionRepository(application)
    private val mutableState = MutableStateFlow<SessionUiState>(SessionUiState.Loading)
    private val mutationMutex = Mutex()
    private val suuntoStore = SecureSuuntoStore(application)
    private val suuntoClient = SuuntoApiClient(suuntoStore)
    private val mutableSuuntoState = MutableStateFlow(SuuntoUiState(suuntoStore.isConfigured()))

    val state: StateFlow<SessionUiState> = mutableState.asStateFlow()
    val suuntoState: StateFlow<SuuntoUiState> = mutableSuuntoState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            mutableState.value = SessionUiState.Loading
            mutableState.value = runCatching { repository.loadActive() }
                .fold(
                    onSuccess = { session ->
                        session?.let { SessionUiState.Ready(it) } ?: SessionUiState.Empty
                    },
                    onFailure = { error ->
                        SessionUiState.Error(error.message ?: "No se pudo abrir la sesión")
                    },
                )
        }
    }

    fun create(label: String) {
        viewModelScope.launch {
            mutableState.value = SessionUiState.Loading
            mutableState.value = runCatching { repository.create(label) }
                .fold(
                    onSuccess = { SessionUiState.Ready(it, "Sesión creada") },
                    onFailure = { error ->
                        SessionUiState.Error(error.message ?: "No se pudo crear la sesión")
                    },
                )
        }
    }

    fun importSession(uri: Uri) {
        viewModelScope.launch {
            val retained = currentSession()
            mutableState.value = SessionUiState.Loading
            mutableState.value = runCatching { repository.importFrom(uri) }
                .fold(
                    onSuccess = { SessionUiState.Ready(it, "Sesión importada") },
                    onFailure = { error ->
                        SessionUiState.Error(
                            error.message ?: "No se pudo importar la sesión",
                            retained,
                        )
                    },
                )
        }
    }

    fun exportSession(uri: Uri) {
        val session = currentSession() ?: return
        viewModelScope.launch {
            mutableState.value = runCatching {
                repository.exportTo(uri, session)
                session
            }.fold(
                onSuccess = { SessionUiState.Ready(it, "Sesión exportada") },
                onFailure = { error ->
                    SessionUiState.Error(error.message ?: "No se pudo exportar la sesión", session)
                },
            )
        }
    }

    fun addShoe(input: ShoeInput) = mutateSession("Zapatilla guardada") { addShoe(input) }

    fun updateShoe(id: String, input: ShoeInput) =
        mutateSession("Zapatilla actualizada") { updateShoe(id, input) }

    fun retireShoe(id: String) = mutateSession("Zapatilla movida al histórico") { retireShoe(id) }

    fun removeShoe(id: String) = mutateSession("Zapatilla eliminada") { removeShoe(id) }

    fun addShoeKilometers(id: String, kilometers: Double) =
        mutateSession("Kilometraje actualizado") { addShoeKilometers(id, kilometers) }

    fun removeShoeKilometers(id: String, entryId: String) =
        mutateSession("Carga eliminada") { removeShoeKilometers(id, entryId) }

    fun addActivity(input: ActivityInput) =
        mutateSession("Actividad guardada") { addActivity(input) }

    fun removeUnlinkedActivities() {
        viewModelScope.launch {
            mutationMutex.withLock {
                val session = currentSession() ?: return@withLock
                val removable = session.unlinkedActivities()
                if (removable.isEmpty()) {
                    mutableState.value = SessionUiState.Ready(session, "No hay actividades sin vincular")
                    return@withLock
                }
                runCatching {
                    val updated = session.removeUnlinkedActivities()
                    repository.save(updated)
                    repository.deleteActivityFiles(removable.mapNotNull { it.details?.fitPath })
                    updated
                }.onSuccess {
                    mutableState.value = SessionUiState.Ready(it, "${removable.size} actividades eliminadas")
                }.onFailure {
                    mutableState.value = SessionUiState.Error(it.message ?: "No se pudieron eliminar las actividades", session)
                }
            }
        }
    }

    fun addMuseumEntry(input: MuseumEntryInput) =
        mutateSession("Sesión incorporada al Museo") { addMuseumEntry(input) }

    fun updateMuseumEntry(id: String, input: MuseumEntryInput) =
        mutateSession("Recuerdo actualizado") { updateMuseumEntry(id, input) }

    fun removeMuseumEntry(id: String) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val session = currentSession() ?: return@withLock
                runCatching {
                    val updated = session.removeMuseumEntry(id)
                    repository.save(updated)
                    repository.deleteMuseumMedia(id)
                    updated
                }.onSuccess { mutableState.value = SessionUiState.Ready(it, "Recuerdo eliminado") }
                    .onFailure { mutableState.value = SessionUiState.Error(it.message ?: "No se pudo eliminar", session) }
            }
        }
    }

    fun addMuseumMedia(entryId: String, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val session = currentSession() ?: return@launch
            runCatching {
                val media = repository.importMuseumMedia(entryId, uris)
                mutationMutex.withLock {
                    val latest = currentSession() ?: session
                    latest.addMuseumMedia(entryId, media).also { repository.save(it) }
                }
            }.onSuccess { updated ->
                mutableState.value = SessionUiState.Ready(updated, "Multimedia añadida al Museo")
            }.onFailure { error ->
                mutableState.value = SessionUiState.Error(error.message ?: "No se pudo añadir la multimedia", session)
            }
        }
    }

    fun addPersonalBest(input: PersonalBestInput) =
        mutateSession("Marca personal guardada") { addPersonalBest(input) }

    fun updatePersonalBest(id: String, input: PersonalBestInput) =
        mutateSession("Marca actualizada") { updatePersonalBest(id, input) }

    fun removePersonalBest(id: String) = mutateSession("Marca eliminada") { removePersonalBest(id) }

    fun saveSuuntoCredentials(credentials: SuuntoCredentials) {
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { suuntoStore.save(credentials) } }
                .onSuccess { mutableSuuntoState.value = SuuntoUiState(true, message = "Credenciales cifradas en el dispositivo") }
                .onFailure { error ->
                    mutableSuuntoState.value = SuuntoUiState(
                        configured = suuntoStore.isConfigured(),
                        message = error.message ?: "No se pudo configurar Suunto",
                    )
                }
        }
    }

    fun disconnectSuunto() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { suuntoStore.clear() }
            mutableSuuntoState.value = SuuntoUiState(false, message = "Credenciales de Suunto eliminadas")
        }
    }

    fun synchronizeSuuntoDate(dateText: String) {
        val session = currentSession() ?: return
        if (mutableSuuntoState.value.syncing) return
        val date = runCatching { LocalDate.parse(dateText) }.getOrElse {
            mutableSuuntoState.value = mutableSuuntoState.value.copy(message = "La fecha seleccionada no es válida")
            return
        }
        viewModelScope.launch {
            mutableSuuntoState.value = mutableSuuntoState.value.copy(syncing = true, message = "Cargando $date…")
            runCatching {
                val result = withContext(Dispatchers.IO) {
                    suuntoClient.synchronizeDate(suuntoStore.load(), date)
                }
                val imports = result.pages.flatMap { page -> SuuntoWorkoutAdapter.parsePage(page) }
                var detailCount = 0
                var detailFailures = result.fitFailureCount
                val updated = mutationMutex.withLock {
                    val latest = currentSession() ?: session
                    var enriched = latest.importActivities(imports)
                    result.fitFiles.forEach { (workoutKey, bytes) ->
                        runCatching {
                            val fitPath = repository.saveActivityFit("suunto", workoutKey, bytes)
                            val details = FitWorkoutParser.parse(bytes, fitPath)
                            enriched = enriched.addActivityDetails("suunto", workoutKey, details)
                            detailCount++
                        }.onFailure { detailFailures++ }
                    }
                    repository.save(enriched)
                    enriched
                }
                Triple(updated, result.workoutCount, detailCount to detailFailures)
            }.onSuccess { (updated, count, detailResult) ->
                val (details, failures) = detailResult
                mutableState.value = SessionUiState.Ready(updated, "Actividades de $date cargadas")
                mutableSuuntoState.value = SuuntoUiState(
                    configured = true,
                    message = buildString {
                        append("$count entrenamientos · $details con detalle FIT")
                        if (failures > 0) append(" · $failures sin detalle")
                    },
                    lastWorkoutCount = count,
                )
            }.onFailure { error ->
                mutableSuuntoState.value = SuuntoUiState(
                    configured = suuntoStore.isConfigured(),
                    message = error.message ?: "No se pudo sincronizar Suunto",
                )
            }
        }
    }

    private fun mutateSession(message: String, mutation: SessionDocument.() -> SessionDocument) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val session = currentSession() ?: return@withLock
                try {
                    val updated = session.mutation()
                    repository.save(updated)
                    mutableState.value = SessionUiState.Ready(updated, message)
                } catch (error: Exception) {
                    mutableState.value = SessionUiState.Error(
                        error.message ?: "No se pudo actualizar la sesión",
                        session,
                    )
                }
            }
        }
    }

    private fun currentSession(): SessionDocument? = when (val state = mutableState.value) {
        is SessionUiState.Ready -> state.session
        is SessionUiState.Error -> state.session
        else -> null
    }
}
