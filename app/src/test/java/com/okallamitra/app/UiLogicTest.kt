package com.okallamitra.app

import com.okallamitra.app.i18n.englishLabel
import com.okallamitra.app.features.contracts.data.model.Contract
import com.okallamitra.app.ui.components.initialsOf
import com.okallamitra.app.ui.components.rupees
import com.okallamitra.app.ui.components.skyGradeAt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiLogicTest {
    @Test
    fun everyUnfinishedContractWaitsForExactlyOneSide() {
        val order = listOf(
            Contract.STATUS_ACTIVE, Contract.STATUS_COMPLETION_REQUESTED, Contract.STATUS_PAYMENT_PENDING,
            Contract.STATUS_PAID, Contract.STATUS_COMPLETED
        )
        order.forEachIndexed { stage, status ->
            val contract = Contract(contractStatus = status)
            assertEquals(stage, contract.stagesDone())
            val waiting = listOf(true, false).count { contract.isWaitingFor(farmer = it) }
            assertEquals(status, if (status == Contract.STATUS_COMPLETED) 0 else 1, waiting)
        }
        assertTrue(Contract(contractStatus = Contract.STATUS_PAYMENT_PENDING).isWaitingFor(farmer = true))
        assertFalse(Contract(contractStatus = Contract.STATUS_CANCELLED).isWaitingFor(farmer = true))
    }

    @Test
    fun whiteTextIsReadableOnTheSkyAtAnyHour() {
        for (step in 0..96) {
            val sky: Color = skyGradeAt(step / 4f).skyTop
            val contrast = 1.05f / (sky.luminance() + 0.05f)
            assertTrue("hour ${step / 4f}: $contrast", contrast >= 4.5f)
        }
    }

    @Test
    fun formatsMoneyAndInitials() {
        assertEquals("₹650", rupees(650.0))
        assertEquals("₹1,20,000", rupees(120000.0))
        assertEquals("RG", initialsOf(" Ravi Gowda Patil"))
        assertEquals("", initialsOf(""))
    }

    @Test
    fun englishStatusesReadAsWords() {
        val shown = listOf("OPEN", "PAYMENT_PENDING", "UPI", "CASH", "2 Days", "Harvesting").map(::englishLabel)
        assertEquals(listOf("Open", "Payment due", "UPI", "Cash", "2 Days", "Harvesting"), shown)
    }
}
