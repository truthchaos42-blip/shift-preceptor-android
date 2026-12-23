package com.traos.shiftpreceptor.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.traos.shiftpreceptor.data.PhiViolationException
import com.traos.shiftpreceptor.data.PreceptorRubricEngine
import com.traos.shiftpreceptor.data.SyntheticScenarioCatalog
import com.traos.shiftpreceptor.data.ZeroPhiGuard
import com.traos.shiftpreceptor.model.AttemptRecord
import com.traos.shiftpreceptor.model.PreceptorUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PreceptorViewModel : ViewModel() {

    private val scenarios = SyntheticScenarioCatalog.scenarios

    private val _uiState = MutableStateFlow(
        PreceptorUiState(
            scenarios = scenarios,
            selectedScenarioId = scenarios.firstOrNull()?.id.orEmpty(),
        )
    )
    val uiState: StateFlow<PreceptorUiState> = _uiState.asStateFlow()

    fun selectScenario(scenarioId: String) {
        _uiState.update { state ->
            state.copy(
                selectedScenarioId = scenarioId,
                latestGrade = null,
                errorMessage = null,
            )
        }
    }

    fun updateTraineeInput(text: String) {
        val phi = ZeroPhiGuard.inspect(text)
        _uiState.update { state ->
            state.copy(
                traineeInput = text,
                phiCheck = phi,
                errorMessage = null,
            )
        }
    }

    fun insertSbarTemplate() {
        val room = _uiState.value.selectedScenario?.wingRoom ?: "A-Wing Rm 104"
        val template = buildString {
            appendLine("S: $room — ")
            appendLine("B: MAR/order context — ")
            appendLine("A: Safety risk / hold decision — ")
            append("R: Request RN/pharmacy action — ")
        }
        updateTraineeInput(template)
    }

    fun toggleStrictOnDeviceOnly() {
        _uiState.update { it.copy(strictOnDeviceOnly = !it.strictOnDeviceOnly) }
    }

    fun submitForGrading() {
        val snapshot = _uiState.value
        val scenario = snapshot.selectedScenario ?: return
        val draft = snapshot.traineeInput.trim()

        if (draft.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Enter your SBAR response before grading.") }
            return
        }

        val phi = ZeroPhiGuard.inspect(draft)
        if (!phi.clean) {
            _uiState.update {
                it.copy(
                    phiCheck = phi,
                    errorMessage = "Zero-PHI Guard blocked submission. Remove personal identifiers and use anonymized wing/room codes.",
                )
            }
            return
        }

        _uiState.update { it.copy(isGrading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val grade = withContext(Dispatchers.Default) {
                    PreceptorRubricEngine.gradeResponse(
                        scenario = scenario,
                        traineeResponse = draft,
                        strictOnDeviceOnly = snapshot.strictOnDeviceOnly,
                    )
                }
                val record = AttemptRecord(
                    id = "${scenario.id}-${System.currentTimeMillis()}",
                    scenarioId = scenario.id,
                    scenarioTitle = scenario.title,
                    wingRoom = scenario.wingRoom,
                    traineeInput = draft,
                    grade = grade,
                    timestampMs = System.currentTimeMillis(),
                )
                _uiState.update { state ->
                    val updatedHistory = (listOf(record) + state.history).distinctBy { it.id }.take(15)
                    state.copy(
                        isGrading = false,
                        latestGrade = grade,
                        history = updatedHistory,
                    )
                }
            } catch (phiEx: PhiViolationException) {
                _uiState.update {
                    it.copy(isGrading = false, errorMessage = phiEx.message)
                }
            } catch (exc: Exception) {
                _uiState.update {
                    it.copy(isGrading = false, errorMessage = exc.message ?: "Grading failed.")
                }
            }
        }
    }
}
