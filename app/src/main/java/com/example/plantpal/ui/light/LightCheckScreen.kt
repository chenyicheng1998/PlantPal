package com.example.plantpal.ui.light

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.plantpal.domain.LightClassifier
import com.example.plantpal.domain.LightVerdict
import com.example.plantpal.ui.common.hint
import com.example.plantpal.ui.common.label
import com.example.plantpal.ui.common.message
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LightCheckScreen(
    onNavigateBack: () -> Unit,
    viewModel: LightCheckViewModel = viewModel()
) {
    val lux by viewModel.lux.collectAsStateWithLifecycle()
    val plants by viewModel.plants.collectAsStateWithLifecycle()
    val selectedPlantId by viewModel.selectedPlantId.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Light check") },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val currentLux = lux
            when {
                !viewModel.isSensorAvailable -> {
                    Text("No light sensor", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "This device has no light sensor. Try a real phone, or use the emulator's Virtual sensors panel.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }

                currentLux == null -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Waiting for the light sensor…", style = MaterialTheme.typography.bodyMedium)
                }

                else -> {
                    val spotLevel = LightClassifier.classify(currentLux)
                    Text("${currentLux.roundToInt()} lux", style = MaterialTheme.typography.displayMedium)
                    Spacer(modifier = Modifier.height(16.dp))
                    LightGauge(lux = currentLux, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(spotLevel.label(), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = spotLevel.hint(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (plants.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "Check this spot for a plant",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            plants.forEach { plant ->
                                FilterChip(
                                    selected = plant.id == selectedPlantId,
                                    onClick = { viewModel.onPlantSelected(plant.id) },
                                    label = { Text(plant.name) }
                                )
                            }
                        }

                        val selectedPlant = plants.firstOrNull { it.id == selectedPlantId }
                        if (selectedPlant != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            val verdict = LightClassifier.verdict(selectedPlant.lightNeed, currentLux)
                            val isGood = verdict == LightVerdict.GOOD
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isGood) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    },
                                    contentColor = if (isGood) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = verdict.message(
                                        plantName = selectedPlant.name,
                                        need = selectedPlant.lightNeed,
                                        spot = spotLevel
                                    ),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "Hold the phone where the plant will stand, with the screen facing the light.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Three equal parts (low, medium, bright) with a marker at the measured value. */
@Composable
private fun LightGauge(lux: Float, modifier: Modifier = Modifier) {
    val marker = LightClassifier.gaugeFraction(lux).coerceIn(0.02f, 0.98f)

    Column(modifier = modifier.semantics{
        contentDescription= "Light level gauge, ${lux.roundToInt()} lux"
    }) {
        Box(modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
            ) {
                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF8FA3B5)))
                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFE6C75C)))
                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFFF0B3)))
            }
            Row(modifier = Modifier.fillMaxSize()) {
                Spacer(modifier = Modifier.weight(marker))
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(Color.Black)
                        .border(1.dp, Color.White)
                )
                Spacer(modifier = Modifier.weight(1f - marker))
            }
        }
        Row(modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)) {
            listOf("Low", "Medium", "Bright").forEach { name ->
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}