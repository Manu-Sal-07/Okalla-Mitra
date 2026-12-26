package com.okallamitra.app

import com.okallamitra.app.features.applications.data.model.JobApplication
import com.okallamitra.app.features.contracts.data.model.Contract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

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
    fun unpaidRating_opensSevenDaysAfterTheLaterOfRequestAndJobEnd() {
        fun day(n: Int) = Date(n * 86_400_000L)
        val c = Contract(contractStatus = Contract.STATUS_PAYMENT_PENDING, jobDate = day(10), durationDays = 3)
        assertNull(c.unpaidRatingFrom()) // work never reported done
        assertEquals(day(27), c.copy(workDoneAt = day(20)).unpaidRatingFrom())
        assertEquals(day(20), c.copy(workDoneAt = day(1)).unpaidRatingFrom())
        assertNull(c.copy(workDoneAt = day(20), contractStatus = Contract.STATUS_PAID).unpaidRatingFrom())
        assertNull(c.copy(workDoneAt = day(20), contractStatus = Contract.STATUS_COMPLETED).unpaidRatingFrom())
    }

    @Test
    fun applicationId_isDeterministicPerJobAndLabourer() {
        assertEquals("job42_uidA", JobApplication.idFor("job42", "uidA"))
        assertEquals(JobApplication.idFor("j", "u"), JobApplication.idFor("j", "u"))
    }
}
