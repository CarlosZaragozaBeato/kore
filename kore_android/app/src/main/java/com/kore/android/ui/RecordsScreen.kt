package com.kore.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Museum
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kore.session.MuseumEntry
import com.kore.session.PersonalBestInput
import com.kore.session.RunnerActivity
import com.kore.session.RunnerPersonalBest
import com.kore.android.session.SuuntoUiState
import java.util.Locale

@Composable
fun RecordsScreen(
    padding: PaddingValues,
    records: List<RunnerPersonalBest>?,
    activities: List<RunnerActivity>,
    museumEntries: List<MuseumEntry>,
    onAddPersonalBest: (PersonalBestInput) -> Unit,
    onUpdatePersonalBest: (String, PersonalBestInput) -> Unit,
    onRemovePersonalBest: (String) -> Unit,
    suuntoState: SuuntoUiState,
    onImportSuuntoDate: (String) -> Unit,
) {
    if (records == null) {
        DemoRecords(padding)
        return
    }
    val current = records.groupBy { it.distanceMeters }.values
        .mapNotNull { group -> group.minByOrNull { it.durationMillis } }
        .sortedBy { it.distanceMeters }
    var showForm by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<RunnerPersonalBest?>(null) }
    var deletingRecord by remember { mutableStateOf<RunnerPersonalBest?>(null) }
    var selectedDistance by remember { mutableStateOf<Double?>(null) }
    val historyDistance = selectedDistance ?: current.firstOrNull()?.distanceMeters
    val history = records.filter { it.distanceMeters == historyDistance }.sortedByDescending { it.achievedAt }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Marcas personales", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                    Text("La mejor de hoy y todas las que te trajeron hasta aquí.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { showAddMenu = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Añadir")
                }
            }
        }
        if (current.isEmpty()) {
            item {
                KoreCard(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = .12f)) {
                    Text("Registra tu primera referencia", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Puede ser una carrera oficial, un entrenamiento, una estimación o una entrada manual.")
                    Button(onClick = { showAddMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("Añadir marca") }
                }
            }
        } else {
            item { SectionTitle("Mejores tiempos", "${current.size} distancias") }
            items(current.size) { index ->
                val record = current[index]
                val previous = records.filter { it.distanceMeters == record.distanceMeters && it.id != record.id }
                    .minByOrNull { it.durationMillis }
                CurrentRecordCard(
                    record = record,
                    previous = previous,
                    onEdit = { editingRecord = record },
                    onDelete = { deletingRecord = record },
                )
            }
            item {
                SectionTitle("Cronología")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    current.take(4).forEach { record ->
                        FilterChip(
                            selected = record.distanceMeters == historyDistance,
                            onClick = { selectedDistance = record.distanceMeters },
                            label = { Text(distanceLabel(record.distanceMeters)) },
                        )
                    }
                }
            }
            item {
                KoreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    history.forEach { record ->
                        TimelineEntry(
                            record = record,
                            current = record.id == current.find { it.distanceMeters == historyDistance }?.id,
                            onEdit = { editingRecord = record },
                            onDelete = { deletingRecord = record },
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        RecordForm(
            record = null,
            activities = activities,
            museumEntries = museumEntries,
            onDismiss = { showForm = false },
            onSave = { onAddPersonalBest(it); showForm = false },
        )
    }
    editingRecord?.let { record ->
        RecordForm(
            record = record,
            activities = activities,
            museumEntries = museumEntries,
            onDismiss = { editingRecord = null },
            onSave = { onUpdatePersonalBest(record.id, it); editingRecord = null },
        )
    }
    if (showAddMenu) {
        RecordAddSheet(
            suuntoState = suuntoState,
            onImportSuuntoDate = onImportSuuntoDate,
            onManual = { showAddMenu = false; showForm = true },
            onDismiss = { showAddMenu = false },
        )
    }
    deletingRecord?.let { record ->
        AlertDialog(
            onDismissRequest = { deletingRecord = null },
            title = { Text("¿Eliminar ${distanceLabel(record.distanceMeters)}?") },
            text = { Text("La marca desaparecerá de la cronología. La actividad y el recuerdo vinculados se conservarán.") },
            confirmButton = { TextButton(onClick = { onRemovePersonalBest(record.id); deletingRecord = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { deletingRecord = null }) { Text("Cancelar") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordAddSheet(
    suuntoState: SuuntoUiState,
    onImportSuuntoDate: (String) -> Unit,
    onManual: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Añadir marca", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            Text("Puedes cargar una fecha para vincular su actividad o guardar una referencia manual.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            SuuntoDayImportCard(
                configured = suuntoState.configured,
                syncing = suuntoState.syncing,
                message = suuntoState.message,
                onImportDate = onImportSuuntoDate,
            )
            Button(onClick = onManual, modifier = Modifier.fillMaxWidth()) { Text("Crear marca") }
        }
    }
}

@Composable
private fun CurrentRecordCard(record: RunnerPersonalBest, previous: RunnerPersonalBest?, onEdit: () -> Unit, onDelete: () -> Unit) {
    val improvement = previous?.let { it.durationMillis - record.durationMillis }?.takeIf { it > 0 }
    KoreCard(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = .09f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(6.dp))
                Text(distanceLabel(record.distanceMeters), fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimary)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = "Editar") }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Eliminar") }
        }
        Text(durationLabel(record.durationMillis), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                paceLabel(record),
                modifier = Modifier.background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(record.achievedAt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            improvement?.let {
                Text(
                    "−${durationLabel(it)}",
                    modifier = Modifier.background(MaterialTheme.colorScheme.tertiary.copy(alpha = .16f), RoundedCornerShape(20.dp)).padding(horizontal = 9.dp, vertical = 5.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(evidenceLabel(record.evidenceType), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (record.museumEntryId != null) {
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Rounded.Museum, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(4.dp))
                Text("En el Museo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        record.notes?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordForm(
    record: RunnerPersonalBest?,
    activities: List<RunnerActivity>,
    museumEntries: List<MuseumEntry>,
    onDismiss: () -> Unit,
    onSave: (PersonalBestInput) -> Unit,
) {
    val initialDistance = when (record?.distanceMeters) {
        5_000.0 -> "5K"
        10_000.0 -> "10K"
        21_097.5 -> "21,1K"
        42_195.0 -> "42,2K"
        null -> "5K"
        else -> "Otra"
    }
    var distanceOption by remember { mutableStateOf(initialDistance) }
    var customDistance by remember { mutableStateOf(record?.distanceMeters?.div(1_000)?.toString().orEmpty()) }
    var time by remember { mutableStateOf(record?.durationMillis?.let(::durationLabel).orEmpty()) }
    var date by remember { mutableStateOf(record?.achievedAt) }
    var evidence by remember { mutableStateOf(record?.evidenceType ?: "manual") }
    var activityId by remember { mutableStateOf(record?.activityId) }
    var museumEntryId by remember { mutableStateOf(record?.museumEntryId) }
    var notes by remember { mutableStateOf(record?.notes.orEmpty()) }
    val distance = when (distanceOption) {
        "5K" -> 5_000.0
        "10K" -> 10_000.0
        "21,1K" -> 21_097.5
        "42,2K" -> 42_195.0
        else -> customDistance.replace(',', '.').toDoubleOrNull()?.times(1_000)
    }
    val duration = parseDurationMillis(time)
    val valid = distance != null && distance > 0 && duration != null && duration > 0 && date != null

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 36.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Text(if (record == null) "Nueva marca" else "Editar marca", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text("Solo distancia, tiempo y fecha son obligatorios.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Text("Distancia", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("5K", "10K", "21,1K", "42,2K").forEach { option ->
                        FilterChip(selected = distanceOption == option, onClick = { distanceOption = option }, label = { Text(option) })
                    }
                }
                FilterChip(selected = distanceOption == "Otra", onClick = { distanceOption = "Otra" }, label = { Text("Otra distancia") })
                if (distanceOption == "Otra") {
                    OutlinedTextField(customDistance, { customDistance = it }, label = { Text("Distancia km") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            }
            item {
                OutlinedTextField(time, { time = it }, label = { Text("Tiempo · MM:SS o HH:MM:SS") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
            item { DateSelectionButton(date, { date = it }, Modifier.fillMaxWidth(), "Fecha de la marca") }
            item {
                Text("Evidencia", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "official_race" to "Carrera oficial",
                        "training" to "Entrenamiento",
                        "estimate" to "Estimación",
                        "manual" to "Manual",
                    ).forEach { (value, label) ->
                        FilterChip(selected = evidence == value, onClick = { evidence = value }, label = { Text(label) })
                    }
                }
            }
            if (museumEntries.isNotEmpty()) {
                item {
                    Text("Pieza del Museo (opcional)", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        museumEntries.forEach { entry ->
                            FilterChip(
                                selected = museumEntryId == entry.id,
                                onClick = {
                                    val selecting = museumEntryId != entry.id
                                    museumEntryId = if (selecting) entry.id else null
                                    activityId = if (selecting) entry.activityId else null
                                    if (selecting) {
                                        distanceOption = recordDistanceOption(entry.distanceMeters)
                                        customDistance = (entry.distanceMeters / 1_000).toString()
                                        time = durationLabel(entry.durationSeconds * 1_000L)
                                        date = entry.date
                                        evidence = "training"
                                    }
                                },
                                label = { Text(entry.title) },
                            )
                        }
                    }
                }
            }
            if (activities.isNotEmpty()) {
                item {
                    Text("Actividad (opcional)", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activities.take(8).forEach { activity ->
                            FilterChip(
                                selected = activityId == activity.id,
                                onClick = {
                                    val selecting = activityId != activity.id
                                    activityId = if (selecting) activity.id else null
                                    museumEntryId = null
                                    if (selecting) {
                                        distanceOption = recordDistanceOption(activity.distanceMeters)
                                        customDistance = (activity.distanceMeters / 1_000).toString()
                                        time = durationLabel(activity.durationSeconds * 1_000L)
                                        date = activity.date
                                        evidence = "training"
                                    }
                                },
                                label = { Text("${activity.date} · ${activity.title}") },
                            )
                        }
                    }
                }
            }
            item { OutlinedTextField(notes, { notes = it }, label = { Text("Notas") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
            item {
                Button(
                    onClick = { onSave(PersonalBestInput(distance!!, duration!!, date!!, evidence, activityId, museumEntryId, notes.ifBlank { null })) },
                    enabled = valid,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (record == null) "Guardar marca" else "Guardar cambios") }
            }
        }
    }
}

@Composable
private fun TimelineEntry(record: RunnerPersonalBest, current: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(if (current) 13.dp else 9.dp).background(if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(durationLabel(record.durationMillis), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(evidenceLabel(record.evidenceType), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(record.achievedAt, style = MaterialTheme.typography.labelSmall)
        IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = "Editar") }
        IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Eliminar") }
    }
}

@Composable
private fun DemoRecords(padding: PaddingValues) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item { DemoBadge(); Text("Marcas personales", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black) }
        item { SectionTitle("Marcas actuales", "Demostración") }
        items(MockData.currentBests.size) { index ->
            val pb = MockData.currentBests[index]
            KoreCard {
                Text(pb.distance, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text(pb.time, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text("${pb.pace} · ${pb.date}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun parseDurationMillis(text: String): Long? {
    val parts = text.trim().split(':').map { it.toLongOrNull() ?: return null }
    if (parts.size !in 2..3 || parts.any { it < 0 }) return null
    val hours = if (parts.size == 3) parts[0] else 0
    val minutes = if (parts.size == 3) parts[1] else parts[0]
    val seconds = parts.last()
    if (minutes >= 60 || seconds >= 60) return null
    return (hours * 3_600 + minutes * 60 + seconds) * 1_000
}

private fun distanceLabel(meters: Double): String = when {
    meters == 5_000.0 -> "5K"
    meters == 10_000.0 -> "10K"
    meters == 21_097.5 -> "21,1K"
    meters == 42_195.0 -> "42,2K"
    else -> String.format(Locale.getDefault(), "%.2fK", meters / 1_000)
}

private fun recordDistanceOption(meters: Double): String = when (meters) {
    5_000.0 -> "5K"
    10_000.0 -> "10K"
    21_097.5 -> "21,1K"
    42_195.0 -> "42,2K"
    else -> "Otra"
}

private fun durationLabel(millis: Long): String {
    val totalSeconds = millis / 1_000
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}

private fun paceLabel(record: RunnerPersonalBest): String {
    val secondsPerKm = (record.durationMillis / 1_000.0 / (record.distanceMeters / 1_000.0)).toLong()
    return "%d:%02d/km".format(secondsPerKm / 60, secondsPerKm % 60)
}

private fun evidenceLabel(type: String): String = when (type) {
    "official_race" -> "Carrera oficial"
    "training" -> "Entrenamiento"
    "estimate" -> "Estimación"
    else -> "Manual"
}
