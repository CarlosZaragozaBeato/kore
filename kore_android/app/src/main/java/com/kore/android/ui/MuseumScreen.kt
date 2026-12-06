package com.kore.android.ui

import android.graphics.BitmapFactory
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Museum
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.kore.session.ActivityInput
import com.kore.session.MuseumEntry
import com.kore.session.MuseumEntryInput
import com.kore.session.RunnerActivity
import com.kore.session.RunnerShoe
import com.kore.session.MuseumMedia
import com.kore.session.ActivityRoutePoint
import com.kore.session.ActivityPaceSample
import com.kore.session.ActivityLap
import com.kore.session.ActivityKilometer
import com.kore.session.ActivityHeartRateSample
import com.kore.android.session.SuuntoUiState
import java.io.File
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun MuseumScreen(
    padding: PaddingValues,
    activities: List<RunnerActivity>?,
    entries: List<MuseumEntry>?,
    shoes: List<RunnerShoe>,
    onAddActivity: (ActivityInput) -> Unit,
    onAddMuseumEntry: (MuseumEntryInput) -> Unit,
    onUpdateMuseumEntry: (String, MuseumEntryInput) -> Unit,
    onRemoveMuseumEntry: (String) -> Unit,
    onAddMuseumMedia: (String) -> Unit,
    suuntoState: SuuntoUiState,
    onImportSuuntoDate: (String) -> Unit,
) {
    if (activities == null || entries == null) {
        DemoMuseum(padding)
        return
    }
    val archivedActivityIds = entries.mapTo(mutableSetOf()) { it.activityId }
    val candidates = activities.filterNot { it.id in archivedActivityIds }.sortedByDescending { it.date }
    var showAddMenu by remember { mutableStateOf(false) }
    var showActivityForm by remember { mutableStateOf(false) }
    var selectedActivity by remember { mutableStateOf<RunnerActivity?>(null) }
    var selectedEntry by remember { mutableStateOf<MuseumEntry?>(null) }
    var editingEntry by remember { mutableStateOf<MuseumEntry?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Museo", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                    Text("Sesiones que merecen ser recordadas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { showAddMenu = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Añadir")
                }
            }
        }
        if (entries.isNotEmpty()) {
            item { SectionTitle("Tu colección", "${entries.size} recuerdos") }
            items(entries.size) { index ->
                val entry = entries.sortedByDescending { it.date }[index]
                RealMuseumCard(entry, shoes, index == 0) { selectedEntry = entry }
            }
        } else {
            item {
                KoreCard(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = .12f)) {
                    Text("El Museo todavía está vacío", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Pulsa Añadir para cargar un día de Suunto, registrar una actividad o elegir una ya cargada.")
                    Button(onClick = { showAddMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("Añadir al Museo") }
                }
            }
        }
    }

    if (showAddMenu) {
        MuseumAddSheet(
            candidates = candidates,
            suuntoState = suuntoState,
            onImportSuuntoDate = onImportSuuntoDate,
            onManual = { showAddMenu = false; showActivityForm = true },
            onSelect = { showAddMenu = false; selectedActivity = it },
            onDismiss = { showAddMenu = false },
        )
    }

    if (showActivityForm) {
        ActivityForm(
            onDismiss = { showActivityForm = false },
            onSave = { onAddActivity(it); showActivityForm = false },
        )
    }
    selectedActivity?.let { activity ->
        MuseumEntryForm(
            activity = activity,
            entry = null,
            shoes = shoes,
            onDismiss = { selectedActivity = null },
            onSave = { onAddMuseumEntry(it); selectedActivity = null },
        )
    }
    editingEntry?.let { entry ->
        val activity = activities.find { it.id == entry.activityId }
        if (activity != null) {
            MuseumEntryForm(
                activity = activity,
                entry = entry,
                shoes = shoes,
                onDismiss = { editingEntry = null },
                onSave = { onUpdateMuseumEntry(entry.id, it); editingEntry = null },
            )
        }
    }
    selectedEntry?.let { entry ->
        val currentEntry = entries.find { it.id == entry.id } ?: entry
        MuseumDetailSheet(
            entry = currentEntry,
            activity = activities.find { it.id == currentEntry.activityId },
            shoe = shoes.find { it.id == currentEntry.shoeId },
            onAddMedia = { onAddMuseumMedia(currentEntry.id) },
            onEdit = { selectedEntry = null; editingEntry = currentEntry },
            onDelete = { onRemoveMuseumEntry(currentEntry.id); selectedEntry = null },
            onDismiss = { selectedEntry = null },
        )
    }
}

@Composable
private fun RouteCard(points: List<ActivityRoutePoint>, kilometers: List<ActivityKilometer>) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val markerColor = MaterialTheme.colorScheme.tertiary
    val inactive = MaterialTheme.colorScheme.outlineVariant
    var activeKilometer by remember(kilometers) { mutableIntStateOf(0) }
    var playing by remember(kilometers) { mutableStateOf(false) }
    val kilometer = kilometers.getOrNull(activeKilometer)
    val targetDistance = kilometer?.let { (it.index - 1) * 1_000.0 + it.distanceMeters }
    val activeRouteIndex = targetDistance?.let { target ->
        points.indices.minByOrNull { index -> kotlin.math.abs((points[index].distanceMeters ?: 0.0) - target) }
    } ?: 0

    LaunchedEffect(playing, kilometers) {
        while (playing && kilometers.isNotEmpty()) {
            delay(1_150)
            if (activeKilometer < kilometers.lastIndex) activeKilometer++ else playing = false
        }
    }

    KoreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Map, contentDescription = null, tint = primary)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Recorrido por kilómetro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Reproduce la ruta y sus métricas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = {
                    if (!playing && activeKilometer == kilometers.lastIndex) activeKilometer = 0
                    playing = !playing
                },
                enabled = kilometers.isNotEmpty(),
            ) {
                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(5.dp))
                Text(if (playing) "Pausa" else "Play")
            }
        }
        kilometer?.let { KilometerPlaybackCard(it) }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = .06f)),
        ) {
            val minLat = points.minOf { it.latitude }
            val maxLat = points.maxOf { it.latitude }
            val minLon = points.minOf { it.longitude }
            val maxLon = points.maxOf { it.longitude }
            val latRange = (maxLat - minLat).takeIf { it > 0.000001 } ?: 0.000001
            val lonRange = (maxLon - minLon).takeIf { it > 0.000001 } ?: 0.000001
            val padding = 18.dp.toPx()
            fun offset(point: ActivityRoutePoint) = androidx.compose.ui.geometry.Offset(
                x = padding + ((point.longitude - minLon) / lonRange).toFloat() * (size.width - 2 * padding),
                y = size.height - padding - ((point.latitude - minLat) / latRange).toFloat() * (size.height - 2 * padding),
            )
            val fullPath = Path()
            val progressPath = Path()
            points.forEachIndexed { index, point ->
                val location = offset(point)
                if (index == 0) {
                    fullPath.moveTo(location.x, location.y)
                    progressPath.moveTo(location.x, location.y)
                } else {
                    fullPath.lineTo(location.x, location.y)
                    if (index <= activeRouteIndex) progressPath.lineTo(location.x, location.y)
                }
            }
            drawPath(fullPath, inactive, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round))
            drawPath(progressPath, primary, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(primary, 6.dp.toPx(), offset(points.first()))
            drawCircle(secondary, 6.dp.toPx(), offset(points.last()))
            points.getOrNull(activeRouteIndex)?.let { point ->
                drawCircle(Color.White, 10.dp.toPx(), offset(point))
                drawCircle(markerColor, 7.dp.toPx(), offset(point))
            }
        }
        Text(
            if (kilometers.isEmpty()) "Vuelve a cargar el día para generar estadísticas por kilómetro." else "Kilómetro ${activeKilometer + 1} de ${kilometers.size}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun KilometerPlaybackCard(kilometer: ActivityKilometer) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("KM ${kilometer.index}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.weight(1f))
            Text(kilometer.paceSecondsPerKm?.let(::paceText) ?: "—", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PlaybackMetric("Ascenso", "+${kilometer.ascentMeters} m", Modifier.weight(1f))
            PlaybackMetric("Descenso", "−${kilometer.descentMeters} m", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PlaybackMetric("Desnivel neto", signedMeters(kilometer.netElevationMeters), Modifier.weight(1f))
            PlaybackMetric("FC media", kilometer.averageHeartRate?.let { "$it ppm" } ?: "—", Modifier.weight(1f))
        }
    }
}

@Composable
private fun PlaybackMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PaceChartCard(samples: List<ActivityPaceSample>) {
    val fastColor = MaterialTheme.colorScheme.secondary
    val slowColor = MaterialTheme.colorScheme.tertiary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val minPace = samples.minOf { it.paceSecondsPerKm }
    val maxPace = samples.maxOf { it.paceSecondsPerKm }.coerceAtLeast(minPace + 1)
    val maxDistance = samples.maxOf { it.distanceMeters }.coerceAtLeast(1.0)
    var selectedIndex by remember(samples) { mutableStateOf<Int?>(null) }
    var playing by remember(samples) { mutableStateOf(false) }
    val selected = selectedIndex?.let(samples::getOrNull)

    LaunchedEffect(playing, samples) {
        if (playing && selectedIndex == null) selectedIndex = 0
        while (playing && samples.isNotEmpty()) {
            delay(90)
            val current = selectedIndex ?: 0
            if (current < samples.lastIndex) selectedIndex = current + 1 else playing = false
        }
    }

    KoreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Evolución del ritmo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Coral: más intensidad · cian: más suave", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = {
                if (!playing && selectedIndex == samples.lastIndex) selectedIndex = 0
                playing = !playing
            }) {
                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(if (playing) "Pausa" else "Play")
            }
        }
        Text(
            selected?.let { "${formatDistance(it.distanceMeters)} · ${paceText(it.paceSecondsPerKm)}" }
                ?: "${paceText(minPace)}–${paceText(maxPace)} · desliza para inspeccionar",
            color = if (selected == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.tertiary,
            fontWeight = if (selected == null) FontWeight.Normal else FontWeight.Bold,
        )
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(samples) {
                    detectTapGestures { position -> selectedIndex = paceSampleAt(samples, position.x, size.width) }
                }
                .pointerInput(samples) {
                    detectDragGestures(
                        onDragStart = { position -> selectedIndex = paceSampleAt(samples, position.x, size.width) },
                        onDrag = { change, _ -> selectedIndex = paceSampleAt(samples, change.position.x, size.width) },
                    )
                },
        ) {
            repeat(4) { index ->
                val y = size.height * index / 3f
                drawLine(grid, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), 1.dp.toPx())
            }
            samples.zipWithNext().forEach { (start, end) ->
                val startX = (start.distanceMeters / maxDistance).toFloat() * size.width
                val startY = ((start.paceSecondsPerKm - minPace).toFloat() / (maxPace - minPace)) * size.height
                val endX = (end.distanceMeters / maxDistance).toFloat() * size.width
                val endY = ((end.paceSecondsPerKm - minPace).toFloat() / (maxPace - minPace)) * size.height
                val intensity = 1f - ((end.paceSecondsPerKm - minPace).toFloat() / (maxPace - minPace)).coerceIn(0f, 1f)
                drawLine(lerp(slowColor, fastColor, intensity), androidx.compose.ui.geometry.Offset(startX, startY), androidx.compose.ui.geometry.Offset(endX, endY), 4.dp.toPx(), StrokeCap.Round)
            }
            selectedIndex?.let { index ->
                samples.getOrNull(index)?.let { sample ->
                    val x = (sample.distanceMeters / maxDistance).toFloat() * size.width
                    val y = ((sample.paceSecondsPerKm - minPace).toFloat() / (maxPace - minPace)) * size.height
                    val intensity = 1f - ((sample.paceSecondsPerKm - minPace).toFloat() / (maxPace - minPace)).coerceIn(0f, 1f)
                    val markerColor = lerp(slowColor, fastColor, intensity)
                    drawLine(markerColor.copy(alpha = .5f), androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), 1.dp.toPx())
                    drawCircle(Color.White, 8.dp.toPx(), androidx.compose.ui.geometry.Offset(x, y))
                    drawCircle(markerColor, 5.dp.toPx(), androidx.compose.ui.geometry.Offset(x, y))
                }
            }
        }
        Text("Rápido arriba · lento abajo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HeartRateChartCard(samples: List<ActivityHeartRateSample>) {
    val lowColor = MaterialTheme.colorScheme.primary
    val highColor = MaterialTheme.colorScheme.secondary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val minBpm = samples.minOf { it.beatsPerMinute }
    val maxBpm = samples.maxOf { it.beatsPerMinute }.coerceAtLeast(minBpm + 1)
    val maxDistance = samples.maxOf { it.distanceMeters }.coerceAtLeast(1.0)
    var selectedIndex by remember(samples) { mutableStateOf<Int?>(null) }
    var playing by remember(samples) { mutableStateOf(false) }
    val selected = selectedIndex?.let(samples::getOrNull)

    LaunchedEffect(playing, samples) {
        if (playing && selectedIndex == null) selectedIndex = 0
        while (playing && samples.isNotEmpty()) {
            delay(90)
            val current = selectedIndex ?: 0
            if (current < samples.lastIndex) selectedIndex = current + 1 else playing = false
        }
    }

    KoreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Evolución de frecuencia cardiaca", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Mayor pulso, mayor intensidad de color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = {
                if (!playing && selectedIndex == samples.lastIndex) selectedIndex = 0
                playing = !playing
            }) {
                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(if (playing) "Pausa" else "Play")
            }
        }
        Text(
            selected?.let { "${formatDistance(it.distanceMeters)} · ${it.beatsPerMinute} ppm" }
                ?: "$minBpm–$maxBpm ppm · desliza para inspeccionar",
            color = if (selected == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.secondary,
            fontWeight = if (selected == null) FontWeight.Normal else FontWeight.Bold,
        )
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(samples) {
                    detectTapGestures { position -> selectedIndex = heartRateSampleAt(samples, position.x, size.width) }
                }
                .pointerInput(samples) {
                    detectDragGestures(
                        onDragStart = { position -> selectedIndex = heartRateSampleAt(samples, position.x, size.width) },
                        onDrag = { change, _ -> selectedIndex = heartRateSampleAt(samples, change.position.x, size.width) },
                    )
                },
        ) {
            repeat(4) { index ->
                val y = size.height * index / 3f
                drawLine(grid, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), 1.dp.toPx())
            }
            samples.zipWithNext().forEach { (start, end) ->
                val startX = (start.distanceMeters / maxDistance).toFloat() * size.width
                val startY = size.height - ((start.beatsPerMinute - minBpm).toFloat() / (maxBpm - minBpm)) * size.height
                val endX = (end.distanceMeters / maxDistance).toFloat() * size.width
                val endY = size.height - ((end.beatsPerMinute - minBpm).toFloat() / (maxBpm - minBpm)) * size.height
                val intensity = ((end.beatsPerMinute - minBpm).toFloat() / (maxBpm - minBpm)).coerceIn(0f, 1f)
                drawLine(lerp(lowColor, highColor, intensity), androidx.compose.ui.geometry.Offset(startX, startY), androidx.compose.ui.geometry.Offset(endX, endY), 4.dp.toPx(), StrokeCap.Round)
            }
            selectedIndex?.let { index ->
                samples.getOrNull(index)?.let { sample ->
                    val x = (sample.distanceMeters / maxDistance).toFloat() * size.width
                    val y = size.height - ((sample.beatsPerMinute - minBpm).toFloat() / (maxBpm - minBpm)) * size.height
                    val intensity = ((sample.beatsPerMinute - minBpm).toFloat() / (maxBpm - minBpm)).coerceIn(0f, 1f)
                    val markerColor = lerp(lowColor, highColor, intensity)
                    drawLine(markerColor.copy(alpha = .5f), androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), 1.dp.toPx())
                    drawCircle(Color.White, 8.dp.toPx(), androidx.compose.ui.geometry.Offset(x, y))
                    drawCircle(markerColor, 5.dp.toPx(), androidx.compose.ui.geometry.Offset(x, y))
                }
            }
        }
        Text("Pulso bajo abajo · pulso alto arriba", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LapsCard(laps: List<ActivityLap>) {
    val manualLaps = laps.filter { it.trigger == "manual" }
    val autoLaps = laps.filterNot { it.trigger == "manual" }
    KoreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Vueltas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${autoLaps.size} automáticas · ${manualLaps.size} manuales", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (autoLaps.isNotEmpty()) {
            Label("Autolaps")
            autoLaps.forEach { lap -> LapItem(lap, manual = false) }
        }
        if (manualLaps.isNotEmpty()) {
            Label("Laps manuales")
            manualLaps.forEach { lap -> LapItem(lap, manual = true) }
        }
    }
}

@Composable
private fun LapItem(lap: ActivityLap, manual: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).background(
                    if (manual) MaterialTheme.colorScheme.secondary.copy(alpha = .16f) else MaterialTheme.colorScheme.primary.copy(alpha = .12f),
                    CircleShape,
                ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    lap.index.toString(),
                    fontWeight = FontWeight.Black,
                    color = if (manual) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(formatDistance(lap.distanceMeters), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                Text(formatDuration(lap.durationSeconds), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                if (manual) "MANUAL" else lap.trigger?.let(::lapTriggerLabel)?.uppercase() ?: "LAP",
                modifier = Modifier
                    .background(
                        if (manual) MaterialTheme.colorScheme.secondary.copy(alpha = .12f) else MaterialTheme.colorScheme.primary.copy(alpha = .10f),
                        RoundedCornerShape(16.dp),
                    )
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (manual) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LapMetric("Ritmo", lap.paceSecondsPerKm?.let(::paceText) ?: "—", Modifier.weight(1f))
            LapMetric("FC media", lap.averageHeartRate?.let { "$it" } ?: "—", Modifier.weight(1f))
            val netElevation = if (lap.ascentMeters != null || lap.descentMeters != null) {
                signedMeters((lap.ascentMeters ?: 0) - (lap.descentMeters ?: 0))
            } else "—"
            LapMetric("Desnivel", netElevation, Modifier.weight(1f))
        }
        val secondary = listOfNotNull(
            lap.maxHeartRate?.let { "FC máx. $it" },
            lap.averageCadence?.let { "Cadencia $it rpm" },
            lap.averagePower?.let { "Potencia $it W" },
            lap.ascentMeters?.let { "Ascenso +$it m" },
            lap.descentMeters?.let { "Descenso $it m" },
        )
        if (secondary.isNotEmpty()) {
            Text(secondary.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LapMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun MissingFitCard(title: String, message: String) {
    KoreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        Icon(Icons.Rounded.Map, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun paceText(seconds: Int): String = "%d:%02d/km".format(seconds / 60, seconds % 60)
private fun lapTriggerLabel(trigger: String): String = when (trigger) {
    "manual" -> "manual"
    "distance" -> "autolap distancia"
    "time" -> "autolap tiempo"
    "position_start" -> "posición inicial"
    "position_lap" -> "posición"
    "position_waypoint" -> "waypoint"
    "position_marked" -> "posición marcada"
    "session_end" -> "fin de sesión"
    "fitness_equipment" -> "intervalo"
    else -> trigger.replace('_', ' ')
}
private fun formatDecimal(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)
private fun signedMeters(value: Int): String = when {
    value > 0 -> "+$value m"
    value < 0 -> "−${kotlin.math.abs(value)} m"
    else -> "0 m"
}

private fun paceSampleAt(samples: List<ActivityPaceSample>, x: Float, width: Int): Int {
    if (samples.size <= 1 || width <= 0) return 0
    val maxDistance = samples.maxOf { it.distanceMeters }.coerceAtLeast(1.0)
    val target = (x / width).coerceIn(0f, 1f) * maxDistance
    return samples.indices.minBy { index -> kotlin.math.abs(samples[index].distanceMeters - target) }
}

private fun heartRateSampleAt(samples: List<ActivityHeartRateSample>, x: Float, width: Int): Int {
    if (samples.size <= 1 || width <= 0) return 0
    val maxDistance = samples.maxOf { it.distanceMeters }.coerceAtLeast(1.0)
    val target = (x / width).coerceIn(0f, 1f) * maxDistance
    return samples.indices.minBy { index -> kotlin.math.abs(samples[index].distanceMeters - target) }
}

@Composable
private fun MuseumHero(entry: MuseumEntry) {
    val shape = MaterialTheme.shapes.large
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(MaterialTheme.colorScheme.primary, Color(0xFF0041A8)),
                ),
            )
            .padding(22.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entry.motive.uppercase(),
                    modifier = Modifier.background(Color.White.copy(alpha = .18f), RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(Modifier.weight(1f))
                Text(entry.date, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = .8f))
            }
            Text(entry.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = Color.White)
            Text(
                entry.sport.replace('_', ' ').replaceFirstChar { it.uppercase() },
                color = Color.White.copy(alpha = .78f),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                MuseumHeroValue(formatDistance(entry.distanceMeters), "DISTANCIA", Modifier.weight(1f))
                MuseumHeroValue(formatDuration(entry.durationSeconds), "TIEMPO", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MuseumHeroValue(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = .72f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MuseumAddSheet(
    candidates: List<RunnerActivity>,
    suuntoState: SuuntoUiState,
    onImportSuuntoDate: (String) -> Unit,
    onManual: () -> Unit,
    onSelect: (RunnerActivity) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text("Añadir al Museo", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text("Carga solo lo que necesites y después elige qué merece conservarse.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                SuuntoDayImportCard(
                    configured = suuntoState.configured,
                    syncing = suuntoState.syncing,
                    message = suuntoState.message,
                    onImportDate = onImportSuuntoDate,
                )
            }
            item { OutlinedButton(onClick = onManual, modifier = Modifier.fillMaxWidth()) { Text("Registrar actividad manual") } }
            if (candidates.isNotEmpty()) {
                item { SectionTitle("Actividades cargadas", "${candidates.size} disponibles") }
                items(candidates.size) { index -> ActivityCandidateCard(candidates[index]) { onSelect(candidates[index]) } }
            }
        }
    }
}

@Composable
private fun ActivityCandidateCard(activity: RunnerActivity, onClick: () -> Unit) {
    KoreCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(activity.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${activity.date} · ${activity.sport.replaceFirstChar { it.uppercase() }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(formatDuration(activity.durationSeconds), fontWeight = FontWeight.Bold)
        }
        Text("${formatDistance(activity.distanceMeters)} · ${formatPace(activity)}", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text("Guardar en el Museo") }
    }
}

@Composable
private fun RealMuseumCard(entry: MuseumEntry, shoes: List<RunnerShoe>, featured: Boolean, onClick: () -> Unit) {
    val color = if (featured) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface
    val onColor = if (featured) Color.White else MaterialTheme.colorScheme.onSurface
    KoreCard(modifier = Modifier.clickable(onClick = onClick), containerColor = color) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).background(if (featured) Color.White else MaterialTheme.colorScheme.primary, CircleShape))
            Spacer(Modifier.width(9.dp))
            Text(entry.motive.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = onColor)
            Spacer(Modifier.weight(1f))
            Text(entry.date, style = MaterialTheme.typography.labelSmall, color = onColor.copy(alpha = .72f))
        }
        Text(entry.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = onColor)
        Text("${formatDistance(entry.distanceMeters)} · ${formatDuration(entry.durationSeconds)}", style = MaterialTheme.typography.titleMedium, color = onColor)
        Text(entry.story, color = onColor.copy(alpha = .9f))
        if (entry.tags.isNotEmpty()) Text(entry.tags.joinToString("  ") { "#$it" }, style = MaterialTheme.typography.bodySmall, color = onColor.copy(alpha = .72f))
        val shoe = shoes.find { it.id == entry.shoeId }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Link, contentDescription = null, tint = onColor, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(shoe?.let { "Actividad vinculada · ${it.name}" } ?: "Actividad vinculada", style = MaterialTheme.typography.bodySmall, color = onColor.copy(alpha = .72f))
        }
        Text("Abrir actividad completa", style = MaterialTheme.typography.labelLarge, color = onColor)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MuseumDetailSheet(
    entry: MuseumEntry,
    activity: RunnerActivity?,
    shoe: RunnerShoe?,
    onAddMedia: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    val details = activity?.details
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item { MuseumHero(entry) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MuseumMetric(Icons.Rounded.Speed, formatPaceValues(entry.distanceMeters, entry.durationSeconds), "ritmo medio", Modifier.weight(1f))
                    MuseumMetric(Icons.Rounded.Favorite, activity?.averageHeartRate?.let { "$it ppm" } ?: "—", "FC media", Modifier.weight(1f))
                }
            }
            item {
                KoreCard(containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = .10f)) {
                    Label("El recuerdo")
                    Text(entry.story, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    if (entry.tags.isNotEmpty()) Text(entry.tags.joinToString("  ") { "#$it" }, color = MaterialTheme.colorScheme.secondary)
                }
            }
            item { ActivityDetailsCard(activity, shoe) }
            item {
                if (details?.route?.isNotEmpty() == true) RouteCard(details.route, details.kilometers) else MissingFitCard("Ruta GPS", "Vuelve a cargar este día desde Suunto para recuperar el FIT; algunas actividades interiores no contienen GPS.")
            }
            if (details?.paceSamples?.isNotEmpty() == true) {
                item { PaceChartCard(details.paceSamples) }
            }
            if (details?.heartRateSamples?.isNotEmpty() == true) {
                item { HeartRateChartCard(details.heartRateSamples) }
            }
            if (details?.laps?.isNotEmpty() == true) {
                item { LapsCard(details.laps) }
            }
            item {
                KoreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Fotos y vídeos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (entry.media.isEmpty()) {
                        Text("Añade recuerdos visuales desde el selector de documentos de Android. Kore copiará los archivos a su almacenamiento privado.", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = onAddMedia, modifier = Modifier.fillMaxWidth()) { Text("Añadir fotos o vídeos") }
                }
            }
            items(entry.media.size) { index -> MuseumMediaView(entry.media[index]) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("Editar")
                    }
                    OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Delete, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("Eliminar")
                    }
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("¿Eliminar este recuerdo?") },
            text = { Text("Se eliminarán su relato y archivos multimedia. La actividad original seguirá guardada.") },
            confirmButton = { TextButton(onClick = onDelete) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun MuseumMediaView(media: MuseumMedia) {
    val context = LocalContext.current
    val file = remember(media.localPath) { File(context.filesDir, "media/${media.localPath}") }
    KoreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        Text(media.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (!file.exists()) {
            Text("El archivo local no está disponible.", color = MaterialTheme.colorScheme.error)
        } else if (media.type == "image") {
            val bitmap = remember(file.path) { decodeMuseumPreview(file) }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = media.displayName,
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    contentScale = ContentScale.Crop,
                )
            }
        } else {
            AndroidView(
                factory = { viewContext ->
                    VideoView(viewContext).apply {
                        setMediaController(MediaController(viewContext).also { it.setAnchorView(this) })
                        setVideoPath(file.path)
                    }
                },
                update = { view -> if (view.tag != file.path) { view.tag = file.path; view.setVideoPath(file.path) } },
                modifier = Modifier.fillMaxWidth().height(220.dp),
            )
        }
    }
}

private fun decodeMuseumPreview(file: File): android.graphics.Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (bounds.outWidth / sample > 1_600 || bounds.outHeight / sample > 1_600) sample *= 2
    return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
}

@Composable
private fun MuseumMetric(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, label: String, modifier: Modifier) {
    KoreCard(modifier = modifier, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ActivityDetailsCard(activity: RunnerActivity?, shoe: RunnerShoe?) {
    val details = activity?.details
    val metrics = buildList {
        activity?.elevationGainMeters?.let { add("Ascenso" to "$it m") }
        details?.totalDescentMeters?.let { add("Descenso" to "$it m") }
        details?.maxHeartRate?.let { add("FC máxima" to "$it ppm") }
        details?.calories?.let { add("Energía" to "$it kcal") }
        details?.averageCadence?.let { average -> add("Cadencia" to "$average rpm${details.maxCadence?.let { " / $it" }.orEmpty()}") }
        details?.averagePower?.let { average -> add("Potencia" to "$average W${details.maxPower?.let { " / $it" }.orEmpty()}") }
        if (details?.minAltitudeMeters != null || details?.maxAltitudeMeters != null) {
            add("Altitud" to "${details.minAltitudeMeters?.toInt() ?: "—"}–${details.maxAltitudeMeters?.toInt() ?: "—"} m")
        }
        details?.averageTemperatureCelsius?.let { add("Temperatura" to "${formatDecimal(it)} °C") }
    }
    KoreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Actividad", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    activity?.startedAt?.replace('T', ' ')?.removeSuffix("Z") ?: "Datos del recuerdo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                activity?.sourceType?.replaceFirstChar { it.uppercase() } ?: "Local",
                modifier = Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = .12f), RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
        metrics.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (label, value) -> ActivityDetailValue(label, value, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        shoe?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
                Text(it.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun ActivityDetailValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActivityForm(onDismiss: () -> Unit, onSave: (ActivityInput) -> Unit) {
    var title by remember { mutableStateOf("") }
    var sport by remember { mutableStateOf("running") }
    var date by remember { mutableStateOf<String?>(null) }
    var durationMinutes by remember { mutableStateOf("") }
    var distanceKm by remember { mutableStateOf("") }
    var elevation by remember { mutableStateOf("") }
    var heartRate by remember { mutableStateOf("") }
    val duration = durationMinutes.decimalOrNull()
    val distance = distanceKm.decimalOrNull()
    val elevationValue = elevation.toIntOrNull()
    val heartRateValue = heartRate.toIntOrNull()
    val valid = title.isNotBlank() && date != null && duration != null && duration > 0 &&
        distance != null && distance >= 0 && (elevation.isBlank() || elevationValue != null && elevationValue >= 0) &&
        (heartRate.isBlank() || heartRateValue != null && heartRateValue in 30..250)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 36.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Text("Registrar actividad", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text("Entrada manual en el modelo canónico de Kore", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item { OutlinedTextField(title, { title = it }, label = { Text("Nombre de la sesión") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
            item {
                Text("Deporte", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("running", "trail", "walking").forEach { option ->
                        FilterChip(selected = sport == option, onClick = { sport = option }, label = { Text(option.replaceFirstChar { it.uppercase() }) })
                    }
                }
            }
            item { DateSelectionButton(date, { date = it }, Modifier.fillMaxWidth(), "Fecha de la actividad") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(durationMinutes, { durationMinutes = it }, label = { Text("Duración min") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(distanceKm, { distanceKm = it }, label = { Text("Distancia km") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(elevation, { elevation = it }, label = { Text("Desnivel m") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(heartRate, { heartRate = it }, label = { Text("FC media") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }
            item {
                Button(
                    onClick = { onSave(ActivityInput(title, sport, date!!, (duration!! * 60).toInt(), distance!! * 1_000, elevationValue, heartRateValue)) },
                    enabled = valid,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Guardar actividad") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MuseumEntryForm(
    activity: RunnerActivity,
    entry: MuseumEntry?,
    shoes: List<RunnerShoe>,
    onDismiss: () -> Unit,
    onSave: (MuseumEntryInput) -> Unit,
) {
    var title by remember { mutableStateOf(entry?.title ?: activity.title) }
    var motive by remember { mutableStateOf(entry?.motive ?: "Memorable") }
    var story by remember { mutableStateOf(entry?.story.orEmpty()) }
    var tags by remember { mutableStateOf(entry?.tags?.joinToString(", ").orEmpty()) }
    var shoeId by remember { mutableStateOf(entry?.shoeId) }
    val valid = title.isNotBlank() && motive.isNotBlank() && story.isNotBlank()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 36.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Text(if (entry == null) "Crear recuerdo" else "Editar recuerdo", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text("${activity.date} · ${formatDistance(activity.distanceMeters)} · ${formatDuration(activity.durationSeconds)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item { OutlinedTextField(title, { title = it }, label = { Text("Título del recuerdo") }, modifier = Modifier.fillMaxWidth()) }
            item {
                Text("Motivo", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Memorable", "PB", "Carrera").forEach { option ->
                        FilterChip(selected = motive == option, onClick = { motive = option }, label = { Text(option) })
                    }
                }
            }
            item { OutlinedTextField(story, { story = it }, label = { Text("¿Por qué quieres recordarla?") }, modifier = Modifier.fillMaxWidth(), minLines = 4) }
            item { OutlinedTextField(tags, { tags = it }, label = { Text("Etiquetas separadas por comas") }, modifier = Modifier.fillMaxWidth()) }
            if (shoes.isNotEmpty()) {
                item {
                    Text("Zapatilla vinculada", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        shoes.forEach { shoe ->
                            FilterChip(selected = shoeId == shoe.id, onClick = { shoeId = if (shoeId == shoe.id) null else shoe.id }, label = { Text(shoe.name) })
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = { onSave(MuseumEntryInput(activity.id, title, motive, story, tags.split(','), shoeId)) },
                    enabled = valid,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (entry == null) "Incorporar al Museo" else "Guardar cambios") }
            }
        }
    }
}

@Composable
private fun DemoMuseum(padding: PaddingValues) {
    var filter by remember { mutableStateOf("Todas") }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DemoBadge()
                Text("Museo", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                Text("Sesiones que merecen ser recordadas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Todas", "PB", "Memorables").forEach { option ->
                    FilterChip(selected = filter == option, onClick = { filter = option }, label = { Text(option) })
                }
            }
        }
        items(MockData.museum.size) { index -> DemoMuseumCard(MockData.museum[index], index == 0) }
        item {
            KoreCard(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = .12f)) {
                Icon(Icons.Rounded.Museum, contentDescription = null)
                Text("El museo crece solo cuando tú decides", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Sin algoritmos seleccionando por ti: cada pieza tiene un motivo y una historia personal.")
            }
        }
    }
}

@Composable
private fun DemoMuseumCard(piece: MuseumPiece, featured: Boolean) {
    KoreCard(containerColor = if (featured) piece.color else MaterialTheme.colorScheme.surface) {
        Text(piece.badge, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (featured) Color.White else piece.color)
        Text(piece.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = if (featured) Color.White else MaterialTheme.colorScheme.onSurface)
        Text("${piece.distance} · ${piece.time}", style = MaterialTheme.typography.titleMedium, color = if (featured) Color.White else MaterialTheme.colorScheme.onSurface)
        Text(piece.story, color = if (featured) Color.White.copy(alpha = .9f) else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun String.decimalOrNull(): Double? = replace(',', '.').toDoubleOrNull()
private fun formatDistance(meters: Double): String = String.format(Locale.getDefault(), "%.2f km", meters / 1_000)
private fun formatDuration(seconds: Int): String = "%d:%02d:%02d".format(seconds / 3_600, (seconds % 3_600) / 60, seconds % 60)
private fun formatPace(activity: RunnerActivity): String {
    if (activity.distanceMeters <= 0) return "Sin ritmo"
    val secondsPerKm = (activity.durationSeconds / (activity.distanceMeters / 1_000)).toInt()
    return "%d:%02d/km".format(secondsPerKm / 60, secondsPerKm % 60)
}

private fun formatPaceValues(distanceMeters: Double, durationSeconds: Int): String {
    if (distanceMeters <= 0) return "—"
    val secondsPerKm = (durationSeconds / (distanceMeters / 1_000)).toInt()
    return "%d:%02d/km".format(secondsPerKm / 60, secondsPerKm % 60)
}
