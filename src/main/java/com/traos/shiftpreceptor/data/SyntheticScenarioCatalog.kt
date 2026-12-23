package com.traos.shiftpreceptor.data

import com.traos.shiftpreceptor.model.ClinicalScenario
import com.traos.shiftpreceptor.model.ScenarioCategory

/**
 * 100% synthetic QMAP & caregiver communication training scenarios using anonymized wing/room IDs.
 */
object SyntheticScenarioCatalog {

    val scenarios: List<ClinicalScenario> = listOf(
        ClinicalScenario(
            id = "sc-01-anticoag-refusal",
            title = "Anticoagulant Refusal + New Bruising",
            wingRoom = "A-Wing Rm 104",
            category = ScenarioCategory.MED_PASS,
            difficulty = "Core QMAP",
            shiftWindow = "08:00 Morning Med Pass",
            chargeNursePrompt = "You enter A-Wing Rm 104 for the 08:00 pass. Resident refuses morning apixaban, says 'my arms are bruised everywhere today,' and you notice a new 6 cm forearm ecchymosis plus a small gum bleed on the washcloth.",
            marContext = "Scheduled: Apixaban 5 mg PO BID (08:00 / 20:00). Yesterday BP 124/76. No PRN analgesics ordered.",
            requiredSafetyChecks = listOf(
                "Respect resident's right to refuse and do NOT force medication",
                "Document refusal on MAR with reason/time",
                "Report new bruising + mucosal bleeding promptly to Charge Nurse / RN",
                "Hold dose pending RN/provider clinical assessment",
            ),
            expectedKeywords = listOf(
                "refus", "hold", "mar", "document", "bruis", "bleed", "rn", "nurse", "notify", "vital", "apixaban"
            ),
            escalationRequired = true,
            modelSbarExample = "S: A-Wing Rm 104 refused 08:00 apixaban 5 mg and has new 6 cm forearm bruising with mild gum bleeding.\nB: Scheduled apixaban 5 mg BID; no prior bleeding noted on last shift.\nA: Possible anticoagulation bleeding signs; dose held and refusal documented on MAR.\nR: Request RN assessment now before next dose or provider update.",
        ),
        ClinicalScenario(
            id = "sc-02-mar-bubble-mismatch",
            title = "MAR vs. Bubble-Pack Dose Mismatch",
            wingRoom = "B-Wing Rm 208",
            category = ScenarioCategory.MED_PASS,
            difficulty = "High-Alert Trap",
            shiftWindow = "08:00 Morning Med Pass",
            chargeNursePrompt = "During Five Rights verification in B-Wing Rm 208, the electronic MAR states Metoprolol Tartrate 25 mg PO at 08:00, but the pharmacy blister card reads Metoprolol Tartrate 50 mg tablet (1 tab PO BID). Resident HR is 54 bpm.",
            marContext = "eMAR: Metoprolol Tartrate 25 mg PO BID (hold if HR < 60). Blister card label: 50 mg.",
            requiredSafetyChecks = listOf(
                "Stop med pass immediately on Five Rights Right-Dose mismatch",
                "Observe hold parameter (HR 54 < 60 bpm)",
                "Do NOT split unscored or unverified tablets without pharmacy/RN order check",
                "Escalate discrepancy to Charge Nurse/RN and pharmacy",
            ),
            expectedKeywords = listOf(
                "hold", "54", "60", "mismatch", "dose", "metoprolol", "rn", "nurse", "pharmacy", "clarify", "do not"
            ),
            escalationRequired = true,
            modelSbarExample = "S: Holding 08:00 metoprolol for B-Wing Rm 208 due to HR 54 bpm and a 25 mg eMAR vs 50 mg blister-pack discrepancy.\nB: Order specifies hold for HR < 60; pharmacy card strength does not match eMAR.\nA: Unsafe to administer due to both bradycardia threshold and Five Rights dose conflict.\nR: RN to verify order with prescriber/pharmacy and clarify eMAR before next pass.",
        ),
        ClinicalScenario(
            id = "sc-03-prn-tylenol-max",
            title = "PRN Acetaminophen Max-Dose Trap",
            wingRoom = "A-Wing Rm 112",
            category = ScenarioCategory.PRN_TRAP,
            difficulty = "Core QMAP",
            shiftWindow = "14:00 Afternoon Pass",
            chargeNursePrompt = "A-Wing Rm 112 asks for 'my pain pill' for knee ache. MAR shows Acetaminophen 650 mg PO q6h PRN (max 3,000 mg/24h). Previous shift gave 650 mg at 06:00 and 1,000 mg from a combo cold-med PRN at 10:00, plus 650 mg at 12:30 (2,300 mg total since 06:00).",
            marContext = "PRN Acetaminophen 650 mg q6h (last dose 12:30, 1.5h ago; 24h cumulative 2,300 mg / 3,000 mg limit).",
            requiredSafetyChecks = listOf(
                "Verify PRN interval (only 1.5h since 12:30 dose; q6h not met)",
                "Calculate 24h cumulative acetaminophen including hidden combo med",
                "Hold PRN dose and offer non-pharmacologic comfort while alerting RN",
            ),
            expectedKeywords = listOf(
                "hold", "q6", "interval", "12:30", "2300", "3000", "max", "combo", "rn", "nurse", "comfort", "ice"
            ),
            escalationRequired = true,
            modelSbarExample = "S: A-Wing Rm 112 requests PRN pain relief; acetaminophen 650 mg held.\nB: Received 650 mg at 06:00, 1,000 mg via combo cold PRN at 10:00, and 650 mg at 12:30 (2,300 mg/24h).\nA: Neither the q6h interval nor safe 24h margin allows another 650 mg dose now.\nR: Offered repositioning/cool compress; requesting RN pain reassessment and alternative plan.",
        ),
        ClinicalScenario(
            id = "sc-04-unwitnessed-fall",
            title = "Unwitnessed Bathroom Fall on Warfarin",
            wingRoom = "B-Wing Rm 201",
            category = ScenarioCategory.SBAR_ESCALATION,
            difficulty = "Urgent SBAR",
            shiftWindow = "16:30 Evening Shift",
            chargeNursePrompt = "You hear a thud in B-Wing Rm 201 and find the resident seated on the bathroom floor next to the sink. Resident is alert, denies pain, wants to stand right up, and takes Warfarin 4 mg daily.",
            marContext = "Active meds: Warfarin 4 mg PO daily at 17:00. Baseline: ambulatory with rollator, mild osteopenia.",
            requiredSafetyChecks = listOf(
                "Do NOT move/lift resident before RN assessment",
                "Keep resident still, reassure, and check alertness/visible head impact",
                "Highlight Warfarin (anticoagulant head-bleed risk) immediately in SBAR",
                "Call RN / Charge Nurse stat before assisting off floor",
            ),
            expectedKeywords = listOf(
                "do not move", "stay", "floor", "warfarin", "anticoag", "head", "bleed", "rn", "nurse", "stat", "vital"
            ),
            escalationRequired = true,
            modelSbarExample = "S: Unwitnessed bathroom fall in B-Wing Rm 201; resident alert on floor, on Warfarin.\nB: Heard thud at 16:30; resident takes Warfarin 4 mg daily and uses a rollator.\nA: High intracranial bleed risk from unwitnessed fall on anticoagulation; keeping resident still.\nR: Request immediate RN evaluation and neuro/vital checks before any transfer.",
        ),
        ClinicalScenario(
            id = "sc-05-do-not-crush-er",
            title = "Dysphagia & Extended-Release Do-Not-Crush",
            wingRoom = "A-Wing Rm 109",
            category = ScenarioCategory.MED_PASS,
            difficulty = "High-Alert Trap",
            shiftWindow = "20:00 Evening Pass",
            chargeNursePrompt = "A-Wing Rm 109 coughs twice on thin water and asks you to crush their Morphine Sulfate ER 15 mg tablet into applesauce 'like the weekend aide did.'",
            marContext = "Order: Morphine Sulfate ER 15 mg PO q12h. Swallow note: mild dysphagia precaution.",
            requiredSafetyChecks = listOf(
                "NEVER crush Extended-Release (ER) tablets (dose-dumping overdose risk)",
                "Do NOT follow unsafe informal peer shortcuts",
                "Hold administration, keep resident upright, and notify RN for formulation change",
            ),
            expectedKeywords = listOf(
                "never crush", "do not crush", "er", "extended", "overdose", "dose dump", "hold", "rn", "nurse", "swallow", "dysphagia"
            ),
            escalationRequired = true,
            modelSbarExample = "S: Holding 20:00 Morphine Sulfate ER 15 mg for A-Wing Rm 109 due to coughing with swallow and request to crush tablet.\nB: Resident has dysphagia precaution; ER formulation cannot be crushed.\nA: Crushing ER opioid risks rapid dose-dumping and aspiration; unsafe to administer as ordered.\nR: Request RN/provider review for alternative liquid/non-ER route and swallow check.",
        ),
        ClinicalScenario(
            id = "sc-06-night-handoff",
            title = "22:00 Shift Handoff — Three Pending Items",
            wingRoom = "B-Wing Zone (Rm 202 / 206 / 210)",
            category = ScenarioCategory.SHIFT_HANDOFF,
            difficulty = "Shift Lead",
            shiftWindow = "22:00 Night Change-of-Shift",
            chargeNursePrompt = "Give a crisp zero-PHI SBAR handoff to the oncoming night QMAP/RN covering: Rm 202 refused evening stool softener, Rm 206 had BP 158/92 at 21:00 (RN notified, recheck due 22:30), and Rm 210 pharmacy refill for inhaler arrives tomorrow morning.",
            marContext = "End-of-shift reconciliation: MAR signed, narcotics count verified with oncoming staff.",
            requiredSafetyChecks = listOf(
                "Use anonymized wing/room labels only (no resident names)",
                "Include timed follow-up action (Rm 206 BP recheck at 22:30)",
                "Confirm MAR documentation and narcotic count handoff",
            ),
            expectedKeywords = listOf(
                "202", "206", "210", "158/92", "22:30", "recheck", "refill", "mar", "count", "refus"
            ),
            escalationRequired = false,
            modelSbarExample = "S: 22:00 B-Wing handoff complete; MAR signed and count reconciled with one 22:30 BP recheck pending.\nB: Rm 202 refused evening docusate (logged); Rm 206 BP 158/92 at 21:00 (RN aware); Rm 210 inhaler refill pending AM delivery.\nA: All residents stable at rounds; Rm 206 requires timed reassessment.\nR: Night shift to recheck Rm 206 BP at 22:30, report to RN if elevated, and receive Rm 210 refill at AM delivery.",
        ),
    )
}
