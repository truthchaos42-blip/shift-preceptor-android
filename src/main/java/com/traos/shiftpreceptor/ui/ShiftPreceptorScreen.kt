package com.traos.shiftpreceptor.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.traos.shiftpreceptor.model.ClinicalScenario
import com.traos.shiftpreceptor.model.InferenceBadge
import com.traos.shiftpreceptor.model.PreceptorUiState
import com.traos.shiftpreceptor.model.SbarRubricGrade

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftPreceptorScreen(
    state: PreceptorUiState,
    onSelectScenario: (String) -> Unit,
    onUpdateInput: (String) -> Unit,
    onInsertTemplate: () -> Unit,
    onToggleStrictMode: () -> Unit,
    onSubmit: () -> Unit,
    onStartRapidDrill: () -> Unit = {},
    onStopRapidDrill: () -> Unit = {},
    onDictatedText: (String) -> Unit = {},
    onDictationError: (String) -> Unit = {},
) {
    val scrollState = rememberScrollState()
    val scenario = state.selectedScenario

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            if (spoken.isNotBlank()) {
                onDictatedText(spoken)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Shift Preceptor",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Zero-PHI Offline QMAP & SBAR Trainer",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    Surface(
                        color = Color(0xFF0E3A2F),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clickable(onClick = onToggleStrictMode),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "On-device privacy lock",
                                tint = Color(0xFF5CE1A5),
                                modifier = Modifier.height(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (state.strictOnDeviceOnly) "ONLY_ON_DEVICE" else "PREFER_ON_DEVICE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF5CE1A5),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Scenario Carousel (stable unique keys per AGENTS.md rule)
            Text(
                text = "Training Scenarios (${state.scenarios.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 8.dp),
            ) {
                items(items = state.scenarios, key = { it.id }) { item ->
                    ScenarioChipCard(
                        scenario = item,
                        selected = item.id == scenario?.id,
                        onClick = { onSelectScenario(item.id) },
                    )
                }
            }

            // 2. Charge Nurse / Preceptor Brief
            if (scenario != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${scenario.wingRoom} · ${scenario.shiftWindow}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = scenario.difficulty,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        Text(
                            text = scenario.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = scenario.chargeNursePrompt,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "MAR Context: ${scenario.marContext}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }

            // 3. Trainee SBAR Composer + Zero-PHI Shield + Rapid 60s Drill
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = state.rapidDrillActive,
                        onClick = { if (state.rapidDrillActive) onStopRapidDrill() else onStartRapidDrill() },
                        label = {
                            val mins = state.rapidDrillSecondsLeft / 60
                            val secs = state.rapidDrillSecondsLeft % 60
                            val formatted = "%d:%02d".format(mins, secs)
                            Text(if (state.rapidDrillActive) "Rapid Drill $formatted" else "Rapid 60s Drill")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = "Rapid handoff timer",
                                modifier = Modifier.height(18.dp),
                            )
                        },
                    )
                    if (state.rapidDrillElapsedSec != null && !state.rapidDrillActive) {
                        Surface(
                            color = Color(0xFF0E3A2F),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "Completed in ${state.rapidDrillElapsedSec}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF5CE1A5),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                                )
                                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                                putExtra(
                                    RecognizerIntent.EXTRA_PROMPT,
                                    "Speak anonymized SBAR handoff (no patient names/MRN)",
                                )
                            }
                            try {
                                speechLauncher.launch(intent)
                            } catch (_: ActivityNotFoundException) {
                                onDictationError("Offline speech recognition is unavailable on this device.")
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Dictate SBAR",
                            modifier = Modifier.height(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dictate")
                    }
                }

                AnimatedVisibility(visible = state.rapidDrillActive || state.rapidDrillSecondsLeft == 0) {
                    val progress = (state.rapidDrillSecondsLeft / 60f).coerceIn(0f, 1f)
                    val barColor = when {
                        state.rapidDrillSecondsLeft == 0 -> MaterialTheme.colorScheme.error
                        state.rapidDrillSecondsLeft < 15 -> Color(0xFFF59E0B)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            color = barColor,
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                        )
                        Text(
                            text = if (state.rapidDrillSecondsLeft == 0) {
                                "Time's up! Submit your anonymized SBAR now."
                            } else {
                                "Shift-change countdown: ${state.rapidDrillSecondsLeft}s remaining"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = barColor,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (state.phiCheck.clean) Icons.Default.Shield else Icons.Default.Warning,
                            contentDescription = "PHI status",
                            tint = if (state.phiCheck.clean) Color(0xFF10B981) else MaterialTheme.colorScheme.error,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.phiCheck.clean) {
                                "Zero-PHI Guard: Clean (Use wing/room codes)"
                            } else {
                                "PHI Detected: ${state.phiCheck.findings.joinToString { it.category }}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.phiCheck.clean) Color(0xFF10B981) else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    TextButton(onClick = onInsertTemplate) {
                        Text("Insert SBAR")
                    }
                }

                OutlinedTextField(
                    value = state.traineeInput,
                    onValueChange = onUpdateInput,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 5,
                    maxLines = 9,
                    isError = !state.phiCheck.clean,
                    label = { Text("Your SBAR & Medication Safety Action") },
                    placeholder = {
                        Text("S: A-Wing Rm 104...\nB: MAR order...\nA: Safety hold/risk...\nR: Escalation to RN...")
                    },
                )

                if (state.errorMessage != null) {
                    Text(
                        text = state.errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onSubmit,
                        enabled = !state.isGrading && state.phiCheck.clean,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (state.isGrading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.height(18.dp).width(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Grading Locally...")
                        } else {
                            Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Grade SBAR (Offline)")
                        }
                    }
                    OutlinedButton(onClick = { onUpdateInput("") }) {
                        Text("Clear")
                    }
                }
            }

            // 4. Strict JSON Rubric Scorecard
            if (state.latestGrade != null) {
                RubricScorecard(grade = state.latestGrade)
            }

            // 5. Recent Attempts History
            if (state.history.isNotEmpty()) {
                Text(
                    text = "Recent Practice Runs (${state.history.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                state.history.take(4).forEach { rec ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${rec.wingRoom} · ${rec.scenarioTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = rec.grade.inferenceBadge.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${rec.grade.overallScore}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (rec.grade.passed) Color(0xFF10B981) else MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ScenarioChipCard(
    scenario: ClinicalScenario,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    text = scenario.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = scenario.wingRoom,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
    )
}

@Composable
private fun RubricScorecard(grade: SbarRubricGrade) {
    var showRawJson by remember { mutableStateOf(false) }
    val passColor = if (grade.passed) Color(0xFF10B981) else Color(0xFFEF4444)

    Card(
        border = BorderStroke(1.dp, passColor.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (grade.passed) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = passColor,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (grade.passed) "PASSED (${grade.overallScore}/100)" else "NEEDS REVISION (${grade.overallScore}/100)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = passColor,
                    )
                }
                Text(
                    text = if (grade.inferenceBadge == InferenceBadge.ON_DEVICE_NANO) "NANO" else "OFFLINE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (grade.engineNote != null) {
                Text(
                    text = "${grade.inferenceBadge.label} — ${grade.engineNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ScoreBar("SBAR Completeness", grade.sbarCompletenessScore)
            ScoreBar("Five Rights Safety", grade.fiveRightsScore)
            ScoreBar("Escalation & Hold", grade.escalationSafetyScore)

            Text(
                text = grade.preceptorFeedback,
                style = MaterialTheme.typography.bodyMedium,
            )

            if (grade.detectedStrengths.isNotEmpty()) {
                Text("Strengths", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                grade.detectedStrengths.forEach { s ->
                    Text("• $s", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (grade.missedSafetyChecks.isNotEmpty()) {
                Text(
                    "Missed Safety Checks",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                )
                grade.missedSafetyChecks.forEach { m ->
                    Text("• $m", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }

            if (grade.revisedSbarExample.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Charge Nurse Model SBAR",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = grade.revisedSbarExample,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }

            TextButton(onClick = { showRawJson = !showRawJson }) {
                Text(if (showRawJson) "Hide Strict JSON Rubric" else "Inspect Strict JSON Rubric")
            }

            AnimatedVisibility(visible = showRawJson) {
                Text(
                    text = grade.rawJson,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun ScoreBar(label: String, score: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, style = MaterialTheme.typography.labelMedium)
            Text(text = "$score%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp),
        )
    }
}
