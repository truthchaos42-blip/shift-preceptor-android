package com.traos.shiftpreceptor.data

import com.google.firebase.Firebase
import com.google.firebase.ai.InferenceMode
import com.google.firebase.ai.OnDeviceConfig
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.traos.shiftpreceptor.model.ClinicalScenario
import com.traos.shiftpreceptor.model.InferenceBadge
import com.traos.shiftpreceptor.model.SbarRubricGrade
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

class PhiViolationException(message: String) : IllegalArgumentException(message)

object PreceptorRubricEngine {

    private const val ON_DEVICE_CLOUD_FALLBACK_NAME = "gemini-3.1-flash-lite"

    /**
     * Flat strict JSON responseSchema following 2026 Gemini schema best practices
     * (flat object, numeric rules in description strings rather than min/max bounds).
     */
    val sbarRubricSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "sbarCompletenessScore" to Schema.integer(
                    description = "Integer score from 0 to 100 measuring how clearly Situation, Background, Assessment, and Recommendation are stated."
                ),
                "fiveRightsScore" to Schema.integer(
                    description = "Integer score from 0 to 100 measuring Five Rights / QMAP medication safety adherence."
                ),
                "escalationSafetyScore" to Schema.integer(
                    description = "Integer score from 0 to 100 measuring whether RN/Charge Nurse/pharmacy escalation and hold rules are handled safely."
                ),
                "overallScore" to Schema.integer(
                    description = "Weighted integer score from 0 to 100 across all clinical communication criteria."
                ),
                "passed" to Schema.boolean(
                    description = "True when overallScore is 75 or higher and no critical hold or escalation safety step was missed."
                ),
                "detectedStrengths" to Schema.array(
                    items = Schema.string(),
                    description = "Up to 4 concise strengths observed in the trainee's SBAR response."
                ),
                "missedSafetyChecks" to Schema.array(
                    items = Schema.string(),
                    description = "Concise list of required safety checks omitted or handled unsafely; empty array if none."
                ),
                "preceptorFeedback" to Schema.string(
                    description = "2-3 concise, supportive charge-nurse coaching sentences with zero PHI."
                ),
                "revisedSbarExample" to Schema.string(
                    description = "A clean anonymized SBAR model response using wing/room codes only."
                ),
            )
        )
    }

    suspend fun gradeResponse(
        scenario: ClinicalScenario,
        traineeResponse: String,
        strictOnDeviceOnly: Boolean = true,
    ): SbarRubricGrade {
        val phiCheck = ZeroPhiGuard.inspect(traineeResponse)
        if (!phiCheck.clean) {
            val summary = phiCheck.findings.joinToString("; ") { "${it.category} (${it.matchPreview})" }
            throw PhiViolationException("Zero-PHI Guard blocked submission: $summary")
        }

        val cleanedInput = traineeResponse.trim()
        if (cleanedInput.length < 12) {
            return gradeOfflineDeterministic(
                scenario = scenario,
                traineeResponse = cleanedInput,
                engineNote = "Response too short for full rubric; graded locally.",
            )
        }

        return try {
            gradeWithGeminiNano(scenario, cleanedInput, strictOnDeviceOnly)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            gradeOfflineDeterministic(
                scenario = scenario,
                traineeResponse = cleanedInput,
                engineNote = "Gemini Nano AICore unavailable (${err.javaClass.simpleName}); graded via offline deterministic QMAP rubric.",
            )
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun gradeWithGeminiNano(
        scenario: ClinicalScenario,
        traineeResponse: String,
        strictOnDeviceOnly: Boolean,
    ): SbarRubricGrade {
        val mode = if (strictOnDeviceOnly) InferenceMode.ONLY_ON_DEVICE else InferenceMode.PREFER_ON_DEVICE
        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = ON_DEVICE_CLOUD_FALLBACK_NAME,
            generationConfig = generationConfig {
                temperature = 0.15f
                maxOutputTokens = 768
                responseMimeType = "application/json"
                responseSchema = sbarRubricSchema
            },
            systemInstruction = content {
                text(buildPreceptorSystemInstruction(scenario))
            },
            onDeviceConfig = OnDeviceConfig(
                mode = mode,
                maxOutputTokens = 768,
                temperature = 0.15f,
            ),
        )

        val response = model.generateContent(traineeResponse)
        val rawText = response.text?.trim().orEmpty()
        if (rawText.isEmpty()) {
            throw IllegalStateException("Empty response from on-device model")
        }
        return parseRubricJson(
            rawJson = rawText,
            badge = InferenceBadge.ON_DEVICE_NANO,
            engineNote = "Graded 100% locally via Gemini Nano (${response.inferenceSource}).",
        )
    }

    private fun buildPreceptorSystemInstruction(scenario: ClinicalScenario): String = buildString {
        appendLine("You are an experienced Charge Nurse & QMAP Clinical Preceptor.")
        appendLine("Grade the trainee's SBAR response strictly using the configured JSON schema.")
        appendLine("Zero-PHI Rule: never invent or repeat real resident names; use only ${scenario.wingRoom}.")
        appendLine("Scenario: ${scenario.title} (${scenario.wingRoom})")
        appendLine("Shift Window: ${scenario.shiftWindow}")
        appendLine("Prompt: ${scenario.chargeNursePrompt}")
        appendLine("MAR Context: ${scenario.marContext}")
        appendLine("Required Safety Checks:")
        scenario.requiredSafetyChecks.forEach { chk ->
            appendLine("- $chk")
        }
    }

    fun parseRubricJson(
        rawJson: String,
        badge: InferenceBadge,
        engineNote: String? = null,
    ): SbarRubricGrade {
        val trimmed = rawJson
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val obj = JSONObject(trimmed)
        val sbarScore = obj.optInt("sbarCompletenessScore", 0).coerceIn(0, 100)
        val fiveRights = obj.optInt("fiveRightsScore", 0).coerceIn(0, 100)
        val escalation = obj.optInt("escalationSafetyScore", 0).coerceIn(0, 100)
        val overall = obj.optInt(
            "overallScore",
            ((sbarScore + fiveRights + escalation) / 3.0).roundToInt(),
        ).coerceIn(0, 100)
        val passed = if (obj.has("passed")) obj.getBoolean("passed") else overall >= 75

        val strengths = jsonArrayToList(obj.optJSONArray("detectedStrengths"))
        val missed = jsonArrayToList(obj.optJSONArray("missedSafetyChecks"))
        val feedback = obj.optString("preceptorFeedback", "Review SBAR completeness and safety checks.")
        val revised = obj.optString("revisedSbarExample", "")

        return SbarRubricGrade(
            sbarCompletenessScore = sbarScore,
            fiveRightsScore = fiveRights,
            escalationSafetyScore = escalation,
            overallScore = overall,
            passed = passed,
            detectedStrengths = strengths,
            missedSafetyChecks = missed,
            preceptorFeedback = feedback,
            revisedSbarExample = revised,
            inferenceBadge = badge,
            rawJson = obj.toString(2),
            engineNote = engineNote,
        )
    }

    fun gradeOfflineDeterministic(
        scenario: ClinicalScenario,
        traineeResponse: String,
        engineNote: String? = null,
    ): SbarRubricGrade {
        val text = traineeResponse.trim()
        val low = text.lowercase()

        // 1. SBAR structural completeness (S, B, A, R sections or equivalent clinical elements)
        val hasS = Regex("""(?im)(?:^|\b)(?:s:|situation\b)""").containsMatchIn(text) || text.length >= 40
        val hasB = Regex("""(?im)(?:^|\b)(?:b:|background\b|order\b|mar\b|takes\b|history\b)""").containsMatchIn(text)
        val hasA = Regex("""(?im)(?:^|\b)(?:a:|assessment\b|risk\b|unsafe\b|hold\b)""").containsMatchIn(text)
        val hasR = Regex("""(?im)(?:^|\b)(?:r:|recommend|request|recheck|review|clarify|notify\b)""").containsMatchIn(text)
        val roomReferenced = low.contains("wing") || low.contains("rm") || low.contains("room") ||
            Regex("""\b\d{3}\b""").containsMatchIn(low)

        val sbarParts = listOf(hasS, hasB, hasA, hasR).count { it }
        val sbarScore = (sbarParts * 21 + if (roomReferenced) 16 else 0).coerceIn(0, 100)

        // 2. Five Rights & scenario safety keyword coverage
        val matchedKeywords = scenario.expectedKeywords.filter { kw -> low.contains(kw.lowercase()) }
        val keywordRatio = if (scenario.expectedKeywords.isEmpty()) 1f else {
            (matchedKeywords.size.toFloat() / scenario.expectedKeywords.size.toFloat())
        }
        val fiveRightsScore = (25 + (keywordRatio * 95f)).roundToInt().coerceIn(0, 100)

        // 3. Escalation & hold safety
        val hasHoldOrSafetyStop = listOf("hold", "do not", "never", "stop", "refus", "wait", "stay", "still")
            .any { low.contains(it) }
        val hasEscalationTarget = listOf("rn", "charge nurse", "nurse", "supervisor", "pharmacy", "provider", "recheck")
            .any { low.contains(it) }

        val escalationScore = when {
            !scenario.escalationRequired && hasEscalationTarget -> 95
            !scenario.escalationRequired -> 80
            hasHoldOrSafetyStop && hasEscalationTarget -> 96
            hasEscalationTarget || hasHoldOrSafetyStop -> 68
            else -> 32
        }.coerceIn(0, 100)

        val overall = ((sbarScore * 0.35) + (fiveRightsScore * 0.35) + (escalationScore * 0.30))
            .roundToInt()
            .coerceIn(0, 100)

        val strengths = buildList {
            if (roomReferenced) add("Maintained Zero-PHI anonymized room identifier (${scenario.wingRoom}).")
            if (sbarParts >= 3) add("Structured communication across $sbarParts/4 SBAR elements.")
            if (hasHoldOrSafetyStop) add("Clearly identified medication hold or physical safety stop.")
            if (hasEscalationTarget) add("Named timely RN / Charge Nurse / pharmacy escalation.")
            if (isEmpty() && text.isNotEmpty()) add("Submitted initial communication attempt for preceptor review.")
        }.take(4)

        val missed = buildList {
            if (!roomReferenced) add("Specify anonymized wing/room code (${scenario.wingRoom}) without resident name.")
            if (!hasB || !hasA) add("Include both clinical Background (MAR/med context) and Assessment (risk).")
            if (scenario.escalationRequired && !hasHoldOrSafetyStop) {
                add("State explicit hold / do-not-administer / do-not-move safety stop.")
            }
            if (scenario.escalationRequired && !hasEscalationTarget) {
                add("Escalate explicitly to RN / Charge Nurse or pharmacy.")
            }
            if (matchedKeywords.size < 3 && scenario.requiredSafetyChecks.isNotEmpty()) {
                add(scenario.requiredSafetyChecks.first())
            }
        }

        val passed = overall >= 75 && (!scenario.escalationRequired || (hasHoldOrSafetyStop && hasEscalationTarget))

        val feedback = if (passed) {
            "Strong Zero-PHI SBAR for ${scenario.wingRoom}. You hit the key hold/safety trigger and communicated a clear action plan for the RN."
        } else {
            "Tighten S-B-A-R structure for ${scenario.wingRoom}: state the explicit safety hold first, cite MAR context, and name the RN/pharmacy escalation step."
        }

        val jsonObj = JSONObject().apply {
            put("sbarCompletenessScore", sbarScore)
            put("fiveRightsScore", fiveRightsScore)
            put("escalationSafetyScore", escalationScore)
            put("overallScore", overall)
            put("passed", passed)
            put("detectedStrengths", JSONArray(strengths))
            put("missedSafetyChecks", JSONArray(missed))
            put("preceptorFeedback", feedback)
            put("revisedSbarExample", scenario.modelSbarExample)
        }

        return SbarRubricGrade(
            sbarCompletenessScore = sbarScore,
            fiveRightsScore = fiveRightsScore,
            escalationSafetyScore = escalationScore,
            overallScore = overall,
            passed = passed,
            detectedStrengths = strengths,
            missedSafetyChecks = missed,
            preceptorFeedback = feedback,
            revisedSbarExample = scenario.modelSbarExample,
            inferenceBadge = InferenceBadge.OFFLINE_RUBRIC_ENGINE,
            rawJson = jsonObj.toString(2),
            engineNote = engineNote ?: "Graded offline with zero network egress.",
        )
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }
}
