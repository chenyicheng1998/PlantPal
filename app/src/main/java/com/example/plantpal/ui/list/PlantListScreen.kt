package com.example.plantpal.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.plantpal.data.CareType
import com.example.plantpal.domain.CareStatus
import com.example.plantpal.ui.common.PlantPhoto
import com.example.plantpal.ui.common.careText
import com.example.plantpal.ui.common.label
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantListScreen(
    onAddPlant: () -> Unit,
    onPlantClick: (Long) -> Unit,
    onOpenLightCheck: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: PlantListViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My plants") },
                actions = {
                    IconButton(onClick = onOpenLightCheck) {
                        Text(
                            text = "☀️",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { contentDescription = "Light check" }
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Text(
                            text = "⚙️",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { contentDescription = "Settings" }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddPlant) {
                Icon(Icons.Default.Add, contentDescription = "Add plant")
            }
        }
    ) { innerPadding ->
        when (val state = uiState) {
            PlantListUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            is PlantListUiState.Success -> {
                if (state.items.isEmpty()) {
                    EmptyState(onAddPlant = onAddPlant, modifier = Modifier.padding(innerPadding))
                } else {
                    PlantList(
                        plantItems = state.items,
                        onPlantClick = onPlantClick,
                        onWatered = viewModel::onWatered,
                        onFertilized = viewModel::onFertilized,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlantList(
    plantItems: List<PlantListItem>,
    onPlantClick: (Long) -> Unit,
    onWatered: (Long) -> Unit,
    onFertilized: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items = plantItems, key = { it.plant.id }) { item ->
            PlantCard(
                item = item,
                onClick = { onPlantClick(item.plant.id) },
                onWatered = { onWatered(item.plant.id) },
                onFertilized = { onFertilized(item.plant.id) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlantCard(
    item: PlantListItem,
    onClick: () -> Unit,
    onWatered: () -> Unit,
    onFertilized: () -> Unit
) {
    val plant = item.plant
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlantPhoto(
                    path = plant.photoPath,
                    contentDescription = if (plant.photoPath != null) "Photo of ${plant.name}" else null,
                    targetSidePx = 256,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = plant.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Water every ${plant.wateringIntervalDays} " +
                                "${dayWord(plant.wateringIntervalDays)} · Fertilize every " +
                                "${plant.fertilizingIntervalDays} ${dayWord(plant.fertilizingIntervalDays)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = plant.lightNeed.label(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            CareRow(
                statusText = item.waterStatus.careText(CareType.WATER),
                status = item.waterStatus,
                buttonText = if (item.wateredToday) "Watered today" else "Watered",
                buttonEnabled = !item.wateredToday,
                buttonDescription = if (item.wateredToday) {
                    "${plant.name} was watered today"
                } else {
                    "Mark ${plant.name} as watered"
                },
                onClick = onWatered
            )
            CareRow(
                statusText = item.fertilizeStatus.careText(CareType.FERTILIZE),
                status = item.fertilizeStatus,
                buttonText = if (item.fertilizedToday) "Fertilized today" else "Fertilized",
                buttonEnabled = !item.fertilizedToday,
                buttonDescription = if (item.fertilizedToday) {
                    "${plant.name} was fertilized today"
                } else {
                    "Mark ${plant.name} as fertilized"
                },
                onClick = onFertilized
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = lastCareText("Last watered", item.lastWatered),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = lastCareText("Last fertilized", item.lastFertilized),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CareRow(
    statusText: String,
    status: CareStatus,
    buttonText: String,
    buttonEnabled: Boolean,
    buttonDescription: String,
    onClick: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyLarge,
            color = statusColor(status),
            fontWeight = if (status.daysLeft <= 0) FontWeight.Bold else null,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        FilledTonalButton(
            onClick = onClick,
            enabled = buttonEnabled,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics { contentDescription = buttonDescription }
        ) {
            Text(buttonText)
        }
    }
}

private fun dayWord(days: Int): String = if (days == 1) "day" else "days"

private fun lastCareText(label: String, date: LocalDate?): String =
    if (date == null) "$label: not yet" else "$label ${date.format(dateFormatter)}"

@Composable
private fun statusColor(status: CareStatus): Color = when {
    status.isOverdue -> MaterialTheme.colorScheme.error
    status.isDueToday -> MaterialTheme.colorScheme.secondary
    else -> MaterialTheme.colorScheme.onSurface
}

@Composable
private fun EmptyState(onAddPlant: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Decorative emoji, hidden from screen readers.
        Text(
            text = "🌱",
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.clearAndSetSemantics { }
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "No plants yet", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Add your first plant to start taking care of it.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onAddPlant) {
            Text("Add your first plant")
        }
    }
}