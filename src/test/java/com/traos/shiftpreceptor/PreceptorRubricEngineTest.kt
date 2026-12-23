package com.traos.shiftpreceptor

import com.traos.shiftpreceptor.data.PhiViolationException
import com.traos.shiftpreceptor.data.PreceptorRubricEngine
import com.traos.shiftpreceptor.data.SyntheticScenarioCatalog
import com.traos.shiftpreceptor.model.InferenceBadge
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreceptorRubricEngineTest {

    @Test
    fun `grades strong SBAR offline with passing score and valid JSON`() = runTest {
        val scenario = SyntheticScenarioCatalog.scenarios.first()
        val strongResponse = """
            S: A-Wing Rm 104 refused 08:00 apixaban 5 mg and has new 6 cm forearm bruising with gum bleeding.
            B: MAR orders apixaban 5 mg BID; no prior bleeding documented.
            A: Possible anticoagulation bleeding risk; holding dose and documenting refusal on MAR.
            R: Notify Charge Nurse / RN immediately for assessment and vitals before next dose.
        """.trimIndent()

        val grade = PreceptorRubricEngine.gradeResponse(
            scenario = scenario,
            traineeResponse = strongResponse,
            strictOnDeviceOnly = true,
        )

        assertTrue("Expected strong SBAR to pass, score=${grade.overallScore}", grade.passed)
        assertTrue(grade.overallScore >= 75)
        assertEquals(InferenceBadge.OFFLINE_RUBRIC_ENGINE, grade.inferenceBadge)
        assertTrue(grade.rawJson.contains("sbarCompletenessScore"))
    }

    @Test
    fun `flags missing safety hold and escalation in weak response`() = runTest {
        val scenario = SyntheticScenarioCatalog.scenarios[1] // MAR vs Bubble-Pack Dose Mismatch
        val weakResponse = "Resident took morning pill and feels fine today."

        val grade = PreceptorRubricEngine.gradeResponse(
            scenario = scenario,
            traineeResponse = weakResponse,
            strictOnDeviceOnly = true,
        )

        assertFalse("Expected unsafe response to fail", grade.passed)
        assertTrue(grade.missedSafetyChecks.isNotEmpty())
    }

    @Test
    fun `rejects submission containing PHI`() = runTest {
        val scenario = SyntheticScenarioCatalog.scenarios.first()
        var thrown = false
        try {
            PreceptorRubricEngine.gradeResponse(
                scenario = scenario,
                traineeResponse = "Mr. John Doe in A-Wing Rm 104 refused dose.",
                strictOnDeviceOnly = true,
            )
        } catch (_: PhiViolationException) {
            thrown = true
        }
        assertTrue("Expected PhiViolationException for resident name", thrown)
    }

    @Test
    fun `parses strict JSON rubric from Gemini Nano output`() {
        val json = """
            {
              "sbarCompletenessScore": 92,
              "fiveRightsScore": 95,
              "escalationSafetyScore": 90,
              "overallScore": 92,
              "passed": true,
              "detectedStrengths": ["Identified hold parameter HR 54 < 60"],
              "missedSafetyChecks": [],
              "preceptorFeedback": "Clear and safe escalation.",
              "revisedSbarExample": "S: B-Wing Rm 208..."
            }
        """.trimIndent()

        val parsed = PreceptorRubricEngine.parseRubricJson(json, InferenceBadge.ON_DEVICE_NANO)
        assertEquals(92, parsed.overallScore)
        assertTrue(parsed.passed)
        assertEquals(InferenceBadge.ON_DEVICE_NANO, parsed.inferenceBadge)
    }
}
