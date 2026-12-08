package com.example.plantpal.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.plantpal.data.CareLog
import com.example.plantpal.data.CareType
import com.example.plantpal.data.remote.CareInfoResult
import com.example.plantpal.domain.CareStatus
import com.example.plantpal.ui.common.PlantPhoto
import com.example.plantpal.ui.common.careText
import com.example.plantpal.ui.common.label
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
private const val MAX_HISTORY = 20

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantDetailScreen(
    onNavigateBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenDoctor: (Long) -> Unit,
    onOpenChat: (Long) -> Unit,
    viewModel: PlantDetailViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val careInfo by viewModel.careInfo.collectAsStateWithLifecycle()
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    // The plant is gone (deleted here or in the edit screen): leave this screen.
    val isMissing = state is PlantDetailUiState.NotFound
    LaunchedEffect(isMissing) {
        if (isMissing) onNavigateBack()
    }

    val content = state as? PlantDetailUiState.Content

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(content?.plant?.name ?: "Plant") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { innerPadding ->
        if (content == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            DetailContent(
                content = content,
                careInfo = careInfo,
                onEdit = { onEdit(content.plant.id) },
                onOpenDoctor = { onOpenDoctor(content.plant.id) },
                onOpenChat = { onOpenChat(content.plant.id) },
                onDelete = { showDeleteDialog = true },
                onRetryCareInfo = viewModel::retryCareInfo,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    if (showDeleteDialog && content != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete plant?") },
            text = { Text("${content.plant.name} and its care history will be removed permanently.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.delete()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DetailContent(
    content: PlantDetailUiState.Content,
    careInfo: CareInfoResult?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenDoctor: () -> Unit,
    onOpenChat: () -> Unit,
    onRetryCareInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val plant = content.plant

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PlantPhoto(
            path = plant.photoPath,
            contentDescription = if (plant.photoPath != null) "Photo of ${plant.name}" else null,
            targetSidePx = 800,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(16.dp))
        )

        Text(
            text = plant.lightNeed.label(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScheduleRow(
                    title = "Watering",
                    intervalDays = plant.wateringIntervalDays,
                    status = content.waterStatus,
                    type = CareType.WATER
                )
                ScheduleRow(
                    title = "Fertilizing",
                    intervalDays = plant.fertilizingIntervalDays,
                    status = content.fertilizeStatus,
                    type = CareType.FERTILIZE
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onOpenDoctor,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) { Text("Plant Doctor") }
            OutlinedButton(
                onClick = onOpenChat,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) { Text("Ask AI") }
        }

        ClimateSection()

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onEdit,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) { Text("Edit") }
            OutlinedButton(
                onClick = onDelete,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) { Text("Delete") }
        }

        CareInfoSection(
            plantName = plant.name,
            info = careInfo,
            onRetry = onRetryCareInfo
        )

        HistorySection(history = content.history)
    }
}

@Composable
private fun ScheduleRow(
    title: String,
    intervalDays: Int,
    status: CareStatus,
    type: CareType
) {
    val color = when {
        status.isOverdue -> MaterialTheme.colorScheme.error
        status.isDueToday -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column {
        Text(
            text = "$title · every $intervalDays ${if (intervalDays == 1) "day" else "days"}",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "${status.careText(type)} (${status.nextDate.format(dateFormatter)})",
            style = MaterialTheme.typography.bodyLarge,
            color = color,
            fontWeight = if (status.daysLeft <= 0) FontWeight.Bold else null
        )
    }
}

@Composable
private fun HistorySection(history: List<CareLog>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Care history", style = MaterialTheme.typography.titleLarge)

        if (history.isEmpty()) {
            Text(
                text = "No care recorded yet. Use the Watered and Fertilized buttons on the plant list.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            history.take(MAX_HISTORY).forEach { log ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (log.type == CareType.WATER) "Watered" else "Fertilized",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = log.date.format(dateFormatter),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (history.size > MAX_HISTORY) {
                Text(
                    text = "… and ${history.size - MAX_HISTORY} earlier entries",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CareInfoSection(
    plantName: String,
    info: CareInfoResult?,
    onRetry: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Care info", style = MaterialTheme.typography.titleLarge)

        when (info) {
            null -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Loading from Wikipedia…", style = MaterialTheme.typography.bodyMedium)
            }

            is CareInfoResult.Found -> {
                val uriHandler = LocalUriHandler.current
                Text(info.title, style = MaterialTheme.typography.titleMedium)
                info.description?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(info.extract, style = MaterialTheme.typography.bodyMedium)
                info.pageUrl?.let { url ->
                    TextButton(
                        onClick = { uriHandler.openUri(url) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Read more on Wikipedia") }
                }
                Text(
                    text = "Source: Wikipedia (CC BY-SA)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            CareInfoResult.NotFound -> Text(
                text = "No Wikipedia article found for \"$plantName\". Try renaming the plant to its common name, for example \"Basil\" or \"Monstera\".",
                style = MaterialTheme.typography.bodyMedium
            )

            CareInfoResult.Offline -> {
                Text(
                    text = "You seem to be offline. Care info needs an internet connection.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Try again")
                }
            }

            CareInfoResult.Failed -> {
                Text(
                    text = "Could not load care info. Please try again later.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Try again")
                }
            }
        }
    }
}