package com.traos.shiftpreceptor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.traos.shiftpreceptor.ui.PreceptorViewModel
import com.traos.shiftpreceptor.ui.ShiftPreceptorScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = colors) {
                val vm: PreceptorViewModel = viewModel()
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                ShiftPreceptorScreen(
                    state = uiState,
                    onSelectScenario = vm::selectScenario,
                    onUpdateInput = vm::updateTraineeInput,
                    onInsertTemplate = vm::insertSbarTemplate,
                    onToggleStrictMode = vm::toggleStrictOnDeviceOnly,
                    onSubmit = vm::submitForGrading,
                    onStartRapidDrill = { vm.startRapidDrill(60) },
                    onStopRapidDrill = vm::stopRapidDrill,
                    onDictatedText = vm::appendDictatedText,
                    onDictationError = vm::onDictationError,
                )
            }
        }
    }
}
