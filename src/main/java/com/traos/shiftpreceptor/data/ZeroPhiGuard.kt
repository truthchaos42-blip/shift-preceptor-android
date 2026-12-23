package com.traos.shiftpreceptor.data

import com.traos.shiftpreceptor.model.PhiCheckResult
import com.traos.shiftpreceptor.model.PhiFinding

/**
 * Deterministic Zero-PHI guard that blocks SSNs, phone numbers, emails, MRN/DOB labels,
 * and titled full names while permitting anonymized wing/room codes (e.g. A-Wing Rm 104).
 */
object ZeroPhiGuard {

    private val ssnRegex = Regex("""\b\d{3}-\d{2}-\d{4}\b""")
    private val phoneRegex = Regex("""(?<!\d)(?:\+?1[-.\s]?)?\(?\d{3}\)?[-.\s]?\d{3}[-.\s]?\d{4}(?!\d)""")
    private val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val mrnOrDobRegex = Regex("""(?i)\b(?:MRN|DOB|Date\s+of\s+Birth|Resident\s+Name)\s*[:=#]\s*[^\r\n,;]{2,}""")
    private val titledFullNameRegex = Regex("""\b(?:Mr|Mrs|Ms|Miss|Dr)\.?\s+[A-Z][a-z]{1,20}\s+[A-Z][a-z]{1,20}\b""")

    private val allowedTitlePrefixes = setOf("Nurse", "Preceptor", "Charge", "Wing", "Room")

    fun inspect(text: String): PhiCheckResult {
        val raw = text.trim()
        if (raw.isEmpty()) {
            return PhiCheckResult(clean = true, findings = emptyList())
        }

        val findings = mutableListOf<PhiFinding>()

        ssnRegex.findAll(raw).forEach { m ->
            findings.add(PhiFinding(category = "SSN", matchPreview = mask(m.value)))
        }
        phoneRegex.findAll(raw).forEach { m ->
            findings.add(PhiFinding(category = "Phone Number", matchPreview = mask(m.value)))
        }
        emailRegex.findAll(raw).forEach { m ->
            findings.add(PhiFinding(category = "Email Address", matchPreview = mask(m.value)))
        }
        mrnOrDobRegex.findAll(raw).forEach { m ->
            findings.add(PhiFinding(category = "MRN / DOB / Resident Label", matchPreview = mask(m.value)))
        }
        titledFullNameRegex.findAll(raw).forEach { m ->
            val words = m.value.split(Regex("""\s+"""))
            val secondWord = words.getOrNull(1).orEmpty()
            if (secondWord !in allowedTitlePrefixes) {
                findings.add(PhiFinding(category = "Titled Full Name", matchPreview = mask(m.value)))
            }
        }

        val unique = findings.distinctBy { "${it.category}:${it.matchPreview}" }
        return PhiCheckResult(clean = unique.isEmpty(), findings = unique)
    }

    private fun mask(value: String): String {
        val trimmed = value.trim()
        return if (trimmed.length <= 4) "****" else "${trimmed.take(2)}***${trimmed.takeLast(2)}"
    }
}
