package com.traos.shiftpreceptor.model

enum class ScenarioCategory(val label: String) {
    MED_PASS("Med Pass"),
    PRN_TRAP("PRN Safety"),
    SBAR_ESCALATION("SBAR Escalation"),
    SHIFT_HANDOFF("Shift Handoff"),
}

enum class InferenceBadge(val label: String) {
    ON_DEVICE_NANO("ONLY_ON_DEVICE · Gemini Nano"),
    OFFLINE_RUBRIC_ENGINE("OFFLINE_RUBRIC · Zero-Cloud Fallback"),
}

data class ClinicalScenario(
    val id: String,
    val title: String,
    val wingRoom: String,
    val category: ScenarioCategory,
    val difficulty: String,
    val shiftWindow: String,
    val chargeNursePrompt: String,
    val marContext: String,
    val requiredSafetyChecks: List<String>,
    val expectedKeywords: List<String>,
    val escalationRequired: Boolean,
    val modelSbarExample: String,
)

data class PhiFinding(
    val category: String,
    val matchPreview: String,
)

data class PhiCheckResult(
    val clean: Boolean,
    val findings: List<PhiFinding>,
)

data class SbarRubricGrade(
    val sbarCompletenessScore: Int,
    val fiveRightsScore: Int,
    val escalationSafetyScore: Int,
    val overallScore: Int,
    val passed: Boolean,
    val detectedStrengths: List<String>,
    val missedSafetyChecks: List<String>,
    val preceptorFeedback: String,
    val revisedSbarExample: String,
    val inferenceBadge: InferenceBadge,
    val rawJson: String,
    val engineNote: String? = null,
)

data class AttemptRecord(
    val id: String,
    val scenarioId: String,
    val scenarioTitle: String,
    val wingRoom: String,
    val traineeInput: String,
    val grade: SbarRubricGrade,
    val timestampMs: Long,
)

data class PreceptorUiState(
    val scenarios: List<ClinicalScenario> = emptyList(),
    val selectedScenarioId: String = "",
    val traineeInput: String = "",
    val phiCheck: PhiCheckResult = PhiCheckResult(clean = true, findings = emptyList()),
    val isGrading: Boolean = false,
    val strictOnDeviceOnly: Boolean = true,
    val latestGrade: SbarRubricGrade? = null,
    val errorMessage: String? = null,
    val history: List<AttemptRecord> = emptyList(),
    val rapidDrillActive: Boolean = false,
    val rapidDrillSecondsLeft: Int = 60,
    val rapidDrillElapsedSec: Int? = null,
) {
    val selectedScenario: ClinicalScenario?
        get() = scenarios.firstOrNull { it.id == selectedScenarioId } ?: scenarios.firstOrNull()
}
