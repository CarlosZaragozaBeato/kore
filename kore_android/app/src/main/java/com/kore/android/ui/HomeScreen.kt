package com.kore.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kore.session.RunnerShoe
import java.util.Locale

@Composable
fun HomeScreen(
    profileLabel: String,
    padding: PaddingValues,
    demo: Boolean,
    shoes: List<RunnerShoe>,
    onAddKilometers: (String, Double) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val activeShoes = shoes.filter { it.status != "retired" }.sortedByDescending { it.updatedAt }
    var addingKilometers by remember { mutableStateOf<RunnerShoe?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    if (demo) DemoBadge()
                    Text("Hola, $profileLabel", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                    Text("Tu rotación de hoy.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Abrir ajustes")
                }
            }
        }
        item { SectionTitle("Zapatillas activas", if (demo) "Demostración" else "${activeShoes.size} en rotación") }
        if (demo) {
            items(MockData.shoes.size) { index ->
                val shoe = MockData.shoes[index]
                KoreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(shoe.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${shoe.currentKm} km", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                    LinearProgressIndicator(
                        progress = { (shoe.currentKm.toFloat() / shoe.limitKm).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                    )
                    Text("${shoe.type} · límite ${shoe.limitKm} km", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else if (activeShoes.isEmpty()) {
            item {
                KoreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    Text("No tienes zapatillas activas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Da de alta la primera desde la sección Zapatillas.")
                }
            }
        } else {
            items(activeShoes.size) { index ->
                HomeShoeCard(activeShoes[index]) { addingKilometers = activeShoes[index] }
            }
        }
    }
    addingKilometers?.let { shoe ->
        AddKilometersSheet(
            shoe = shoe,
            onDismiss = { addingKilometers = null },
            onSave = { kilometers ->
                onAddKilometers(shoe.id, kilometers)
                addingKilometers = null
            },
        )
    }
}

@Composable
private fun HomeShoeCard(shoe: RunnerShoe, onAddKilometers: () -> Unit) {
    KoreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(shoe.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(shoe.type.replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("${homeKm(shoe.currentKm)} km", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
        }
        LinearProgressIndicator(
            progress = { (shoe.currentKm / shoe.limitKm).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Quedan ${homeKm((shoe.limitKm - shoe.currentKm).coerceAtLeast(0.0))} km hasta el límite",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onAddKilometers) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(5.dp))
                Text("Km")
            }
        }
    }
}

private fun homeKm(value: Double): String = java.text.DecimalFormat("0.##").format(value)
