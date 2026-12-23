package com.traos.shiftpreceptor

import com.traos.shiftpreceptor.ui.PreceptorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PreceptorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun appendDictatedTextAppendsCleanlyAndTriggersZeroPhiGuard() {
        val vm = PreceptorViewModel()
        vm.appendDictatedText("S: A-Wing Rm 104 BP 88/52.")
        assertTrue(vm.uiState.value.phiCheck.clean)
        assertEquals("S: A-Wing Rm 104 BP 88/52.", vm.uiState.value.traineeInput)

        vm.appendDictatedText("Patient SSN 123-45-6789 needs hold.")
        assertFalse(vm.uiState.value.phiCheck.clean)
        assertTrue(vm.uiState.value.traineeInput.contains("Patient SSN 123-45-6789"))
    }

    @Test
    fun rapidDrillStartCountdownStopAndScenarioResetWork() = runTest(testDispatcher) {
        val vm = PreceptorViewModel()
        vm.startRapidDrill(durationSec = 10)
        assertTrue(vm.uiState.value.rapidDrillActive)
        assertEquals(10, vm.uiState.value.rapidDrillSecondsLeft)
        assertNull(vm.uiState.value.rapidDrillElapsedSec)

        advanceTimeBy(3000L)
        runCurrent()
        assertEquals(7, vm.uiState.value.rapidDrillSecondsLeft)

        vm.stopRapidDrill()
        assertFalse(vm.uiState.value.rapidDrillActive)

        // Scenario switch resets timer state
        vm.startRapidDrill(durationSec = 60)
        assertTrue(vm.uiState.value.rapidDrillActive)
        val otherId = vm.uiState.value.scenarios.last().id
        vm.selectScenario(otherId)
        assertFalse(vm.uiState.value.rapidDrillActive)
        assertEquals(60, vm.uiState.value.rapidDrillSecondsLeft)
        assertNull(vm.uiState.value.rapidDrillElapsedSec)
    }
}
