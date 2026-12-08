package com.example.plantpal.ui.doctor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.plantpal.domain.DiagnosedCause
import com.example.plantpal.domain.Symptom
import com.example.plantpal.domain.SymptomDiagnosis
import com.example.plantpal.domain.SymptomGuide

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlantDoctorScreen(
    onNavigateBack: () -> Unit,
    onAskAi: () -> Unit,
    viewModel: PlantDoctorViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val isMissing = state is DoctorUiState.NotFound
    LaunchedEffect(isMissing) {
        if (isMissing) onNavigateBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Plant Doctor") },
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
        val content = state as? DoctorUiState.Content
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "What is wrong with ${content.plantName}?",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Choose what you see. The causes are sorted using this plant's watering and fertilizing history.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Symptom.entries.forEach { symptom ->
                        FilterChip(
                            selected = symptom in content.selected,
                            onClick = { viewModel.toggle(symptom) },
                            label = { Text(SymptomGuide.infoFor(symptom).title) }
                        )
                    }
                }

                if (content.diagnoses.isEmpty()) {
                    Text(
                        text = "No symptom selected yet.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    content.diagnoses.forEach { DiagnosisCard(it) }
                }

                OutlinedButton(
                    onClick = onAskAi,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) { Text("Not sure? Ask the AI assistant") }

                Text(
                    text = "This is a guide, not a professional diagnosis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DiagnosisCard(diagnosis: SymptomDiagnosis) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(diagnosis.info.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = diagnosis.info.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            diagnosis.causes.forEach { CauseItem(it) }
        }
    }
}

@Composable
private fun CauseItem(item: DiagnosedCause) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // "Likely:" is written out, so the meaning does not depend on the color alone.
        Text(
            text = if (item.isLikely) "Likely: ${item.source.cause}" else item.source.cause,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (item.isLikely) FontWeight.Bold else null,
            color = if (item.isLikely) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
        item.evidence?.let {
            Text(
                text = "From your care history: $it",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "What to do: ${item.source.fix}",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}