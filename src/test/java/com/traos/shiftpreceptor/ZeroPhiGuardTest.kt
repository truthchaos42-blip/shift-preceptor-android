package com.traos.shiftpreceptor

import com.traos.shiftpreceptor.data.ZeroPhiGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZeroPhiGuardTest {

    @Test
    fun `allows anonymized wing and room labels`() {
        val sample = "S: A-Wing Rm 104 refused morning apixaban 5 mg. B: MAR shows BID dosing. A: New bruising. R: Notify Charge Nurse."
        val res = ZeroPhiGuard.inspect(sample)
        assertTrue("Expected anonymized room text to pass, got ${res.findings}", res.clean)
    }

    @Test
    fun `blocks SSN and phone numbers`() {
        val sample = "Resident in A-Wing Rm 104 SSN 123-45-6789 call 970-555-0199"
        val res = ZeroPhiGuard.inspect(sample)
        assertFalse(res.clean)
        val categories = res.findings.map { it.category }
        assertTrue("SSN" in categories)
        assertTrue("Phone Number" in categories)
    }

    @Test
    fun `blocks titled full names and MRN labels`() {
        val sample = "Mrs. Evelyn Vance MRN: 884210 had a fall in B-Wing Rm 201."
        val res = ZeroPhiGuard.inspect(sample)
        assertFalse(res.clean)
        val categories = res.findings.map { it.category }
        assertTrue("Titled Full Name" in categories)
        assertTrue("MRN / DOB / Resident Label" in categories)
    }
}
