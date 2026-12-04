package com.example.okalla_mitra

import com.example.okalla_mitra.features.applications.data.model.JobApplication
import com.example.okalla_mitra.features.contracts.data.model.Contract
import org.junit.Assert.assertEquals
import org.junit.Test

class ContractRulesTest {

    @Test
    fun payableAmount_isWageTimesDays() {
        val c = Contract(agreedWage = 500.0, durationDays = 3, totalAmount = 1500.0)
        assertEquals(1500.0, c.payableAmount(), 0.001)
    }

    @Test
    fun payableAmount_fallsBackForLegacyContractsWithoutTotal() {
        // Contracts created before v0.2 have no totalAmount stored.
        val legacy = Contract(agreedWage = 450.0, durationDays = 2, totalAmount = 0.0)
        assertEquals(900.0, legacy.payableAmount(), 0.001)
    }

    @Test
    fun payableAmount_neverUsesZeroDays() {
        val c = Contract(agreedWage = 400.0, durationDays = 0)
        assertEquals(400.0, c.payableAmount(), 0.001)
    }

    @Test
    fun applicationId_isDeterministicPerJobAndLabourer() {
        assertEquals("job42_uidA", JobApplication.idFor("job42", "uidA"))
        assertEquals(JobApplication.idFor("j", "u"), JobApplication.idFor("j", "u"))
    }
}
