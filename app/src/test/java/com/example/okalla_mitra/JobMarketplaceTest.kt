package com.example.okalla_mitra

import com.example.okalla_mitra.features.applications.data.model.JobApplication
import com.example.okalla_mitra.features.jobs.data.model.Job
import com.example.okalla_mitra.features.location.LocationUtils
import com.example.okalla_mitra.features.notifications.data.model.AppNotification
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.Date

class JobMarketplaceTest {

    @Test
    fun testJobModelDefaults() {
        val job = Job(
            title = "Tomato Transplanting",
            wagePerDay = 500.0,
            workersNeeded = 10
        )

        assertEquals("Tomato Transplanting", job.title)
        assertEquals(500.0, job.wagePerDay, 0.0001)
        assertEquals(10, job.workersNeeded)
        assertEquals(0, job.workersApplied)
        assertEquals("OPEN", job.status)
        assertNull(job.jobDate)
    }

    @Test
    fun testDistanceCalculationFallback() {
        // Coordinates for Vidhana Soudha, Bengaluru
        val lat1 = 12.9796
        val lon1 = 77.5906

        // Coordinates for Lalbagh Botanical Garden, Bengaluru (~3.3 km away)
        val lat2 = 12.9507
        val lon2 = 77.5844

        val distance = LocationUtils.calculateDistance(lat1, lon1, lat2, lon2)
        
        // Assert distance is approximately 3.3 km
        assertEquals(3.3, distance, 0.5)
    }

    @Test
    fun testJobDateVerification() {
        val calendar = Calendar.getInstance()
        
        // Set yesterday
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = calendar.time

        // Set tomorrow
        calendar.add(Calendar.DAY_OF_YEAR, 2)
        val tomorrow = calendar.time

        val today = Date()

        assertTrue(tomorrow.after(today))
        assertTrue(yesterday.before(today))
    }

    @Test
    fun testDuplicatePreventionLogic() {
        // Mock a list of existing applications
        val existingApps = listOf(
            JobApplication(applicationId = "1", jobId = "job_abc", labourerId = "labourer_123", status = "PENDING"),
            JobApplication(applicationId = "2", jobId = "job_xyz", labourerId = "labourer_999", status = "PENDING")
        )

        // Helper check for duplication
        fun isDuplicate(labourerId: String, jobId: String): Boolean {
            return existingApps.any { it.labourerId == labourerId && it.jobId == jobId }
        }

        // Assert duplicate triggers
        assertTrue(isDuplicate("labourer_123", "job_abc"))
        assertFalse(isDuplicate("labourer_123", "job_xyz"))
        assertFalse(isDuplicate("labourer_empty", "job_abc"))
    }

    @Test
    fun testJobFilledStateTransition() {
        var job = Job(
            jobId = "job_1",
            title = "Tomato Harvesting",
            workersNeeded = 3,
            workersApplied = 2,
            status = "OPEN"
        )

        // Simulate accepting an application
        var newAppliedCount = job.workersApplied + 1
        var newStatus = job.status
        if (newAppliedCount >= job.workersNeeded) {
            newStatus = "FILLED"
        }
        job = job.copy(workersApplied = newAppliedCount, status = newStatus)

        // Assert job is marked as FILLED
        assertEquals(3, job.workersApplied)
        assertEquals("FILLED", job.status)
    }

    @Test
    fun testAcceptRejectStateTransitions() {
        var app = JobApplication(
            applicationId = "app_1",
            jobId = "job_1",
            labourerId = "lab_1",
            status = JobApplication.STATUS_PENDING
        )

        // Test Acceptance
        app = app.copy(status = JobApplication.STATUS_ACCEPTED, updatedAt = Date())
        assertEquals(JobApplication.STATUS_ACCEPTED, app.status)

        // Test Rejection
        app = app.copy(status = JobApplication.STATUS_REJECTED, updatedAt = Date())
        assertEquals(JobApplication.STATUS_REJECTED, app.status)
    }

    // ===== Phase 5: Notification Tests =====

    @Test
    fun testNotificationModelDefaults() {
        val notif = AppNotification()

        assertEquals("", notif.notificationId)
        assertEquals("", notif.recipientId)
        assertEquals("", notif.senderId)
        assertEquals("", notif.type)
        assertEquals("", notif.title)
        assertEquals("", notif.message)
        assertFalse(notif.isRead)
        assertNull(notif.createdAt)
    }

    @Test
    fun testNotificationTypeConstants() {
        assertEquals("APPLICATION_RECEIVED", AppNotification.TYPE_APPLICATION_RECEIVED)
        assertEquals("APPLICATION_ACCEPTED", AppNotification.TYPE_APPLICATION_ACCEPTED)
        assertEquals("APPLICATION_REJECTED", AppNotification.TYPE_APPLICATION_REJECTED)
        assertEquals("JOB_FILLED", AppNotification.TYPE_JOB_FILLED)
    }

    @Test
    fun testNotificationReadStateTransition() {
        val notif = AppNotification(
            notificationId = "notif_1",
            recipientId = "user_1",
            type = AppNotification.TYPE_APPLICATION_RECEIVED,
            title = "New Application",
            message = "Someone applied to your job",
            isRead = false
        )

        // Verify initially unread
        assertFalse(notif.isRead)

        // Simulate marking as read
        val readNotif = notif.copy(isRead = true)
        assertTrue(readNotif.isRead)

        // Verify other fields unchanged
        assertEquals(notif.notificationId, readNotif.notificationId)
        assertEquals(notif.title, readNotif.title)
    }

    @Test
    fun testContactSharingOnlyAfterAcceptance() {
        // Application in PENDING state — phone fields should be empty
        val pendingApp = JobApplication(
            applicationId = "app_1",
            jobId = "job_1",
            labourerId = "lab_1",
            farmerId = "farmer_1",
            status = JobApplication.STATUS_PENDING,
            farmerPhone = "",
            labourerPhone = ""
        )

        // Phone numbers must NOT be shared while PENDING
        assertTrue(pendingApp.farmerPhone.isBlank())
        assertTrue(pendingApp.labourerPhone.isBlank())

        // After acceptance, phone fields are populated
        val acceptedApp = pendingApp.copy(
            status = JobApplication.STATUS_ACCEPTED,
            farmerPhone = "+919876543210",
            labourerPhone = "+919876543211"
        )

        assertEquals(JobApplication.STATUS_ACCEPTED, acceptedApp.status)
        assertEquals("+919876543210", acceptedApp.farmerPhone)
        assertEquals("+919876543211", acceptedApp.labourerPhone)

        // Rejected app should not expose phone numbers
        val rejectedApp = pendingApp.copy(
            status = JobApplication.STATUS_REJECTED,
            farmerPhone = "",
            labourerPhone = ""
        )
        assertTrue(rejectedApp.farmerPhone.isBlank())
        assertTrue(rejectedApp.labourerPhone.isBlank())
    }

    @Test
    fun testNotificationCreationForAllTypes() {
        val types = listOf(
            AppNotification.TYPE_APPLICATION_RECEIVED,
            AppNotification.TYPE_APPLICATION_ACCEPTED,
            AppNotification.TYPE_APPLICATION_REJECTED,
            AppNotification.TYPE_JOB_FILLED
        )

        types.forEach { type ->
            val notif = AppNotification(
                recipientId = "user_1",
                senderId = "user_2",
                type = type,
                title = "Test Notification",
                message = "Test message for $type",
                createdAt = Date()
            )

            assertEquals(type, notif.type)
            assertEquals("user_1", notif.recipientId)
            assertNotNull(notif.createdAt)
            assertFalse(notif.isRead)
        }
    }    // ===== Phase 6A: Contract & Payment Tests =====

    @Test
    fun testContractModelDefaults() {
        val contract = com.example.okalla_mitra.features.contracts.data.model.Contract(
            jobId = "job_123",
            farmerId = "farmer_1",
            labourerId = "labourer_1",
            agreedWage = 600.0,
            jobTitle = "Onion Harvesting"
        )

        assertEquals("job_123", contract.jobId)
        assertEquals("farmer_1", contract.farmerId)
        assertEquals("labourer_1", contract.labourerId)
        assertEquals(600.0, contract.agreedWage, 0.0001)
        assertEquals("Onion Harvesting", contract.jobTitle)
        assertEquals(com.example.okalla_mitra.features.contracts.data.model.Contract.STATUS_ACTIVE, contract.contractStatus)
        assertFalse(contract.labourerCompletionRequested)
        assertFalse(contract.farmerApproved)
        assertEquals("", contract.paymentStatus)
        assertNull(contract.completionRequestedAt)
        assertNull(contract.farmerApprovedAt)
        assertNull(contract.paidAt)
    }

    @Test
    fun testPaymentModelDefaults() {
        val payment = com.example.okalla_mitra.features.payments.data.model.Payment(
            contractId = "contract_123",
            farmerId = "farmer_1",
            labourerId = "labourer_1",
            amount = 600.0
        )

        assertEquals("contract_123", payment.contractId)
        assertEquals("farmer_1", payment.farmerId)
        assertEquals("labourer_1", payment.labourerId)
        assertEquals(600.0, payment.amount, 0.0001)
        assertEquals(com.example.okalla_mitra.features.payments.data.model.Payment.STATUS_PENDING, payment.paymentStatus)
        assertEquals("", payment.transactionId)
        assertNull(payment.paidAt)
    }

    @Test
    fun testContractWorkCompletionTransitions() {
        var contract = com.example.okalla_mitra.features.contracts.data.model.Contract(
            contractId = "contract_1",
            agreedWage = 600.0,
            contractStatus = com.example.okalla_mitra.features.contracts.data.model.Contract.STATUS_ACTIVE
        )

        // 1. Labourer requests completion
        contract = contract.copy(
            contractStatus = com.example.okalla_mitra.features.contracts.data.model.Contract.STATUS_COMPLETION_REQUESTED,
            labourerCompletionRequested = true,
            completionRequestedAt = java.util.Date()
        )

        assertEquals(com.example.okalla_mitra.features.contracts.data.model.Contract.STATUS_COMPLETION_REQUESTED, contract.contractStatus)
        assertTrue(contract.labourerCompletionRequested)
        assertNotNull(contract.completionRequestedAt)
        assertFalse(contract.farmerApproved)

        // 2. Farmer approves & pays
        contract = contract.copy(
            contractStatus = com.example.okalla_mitra.features.contracts.data.model.Contract.STATUS_PAYMENT_PENDING,
            farmerApproved = true,
            paymentStatus = "PENDING",
            farmerApprovedAt = java.util.Date()
        )

        assertEquals(com.example.okalla_mitra.features.contracts.data.model.Contract.STATUS_PAYMENT_PENDING, contract.contractStatus)
        assertTrue(contract.farmerApproved)
        assertEquals("PENDING", contract.paymentStatus)
        assertNotNull(contract.farmerApprovedAt)

        // 3. Atomically initialize payment doc (verified in repository, mocked here)
        val payment = com.example.okalla_mitra.features.payments.data.model.Payment(
            paymentId = "payment_1",
            contractId = contract.contractId,
            farmerId = contract.farmerId,
            labourerId = contract.labourerId,
            amount = contract.agreedWage,
            paymentStatus = com.example.okalla_mitra.features.payments.data.model.Payment.STATUS_PENDING
        )
        assertEquals(com.example.okalla_mitra.features.payments.data.model.Payment.STATUS_PENDING, payment.paymentStatus)

        // 4. Payment succeeds
        val updatedPayment = payment.copy(
            paymentStatus = com.example.okalla_mitra.features.payments.data.model.Payment.STATUS_SUCCESS,
            transactionId = "tx_12345",
            paidAt = java.util.Date()
        )
        
        contract = contract.copy(
            paymentStatus = "PAID",
            contractStatus = com.example.okalla_mitra.features.contracts.data.model.Contract.STATUS_PAID,
            paidAt = updatedPayment.paidAt
        )
        assertEquals(com.example.okalla_mitra.features.contracts.data.model.Contract.STATUS_PAID, contract.contractStatus)
        assertEquals("PAID", contract.paymentStatus)

        // Final transition to COMPLETED
        contract = contract.copy(
            contractStatus = com.example.okalla_mitra.features.contracts.data.model.Contract.STATUS_COMPLETED
        )
        assertEquals(com.example.okalla_mitra.features.contracts.data.model.Contract.STATUS_COMPLETED, contract.contractStatus)
        assertEquals("PAID", contract.paymentStatus)
        assertNotNull(contract.paidAt)
    }

    @Test
    fun testPaymentModelAndContractWithRazorpay() {
        val date = java.util.Date()
        val payment = com.example.okalla_mitra.features.payments.data.model.Payment(
            paymentId = "pay_123",
            contractId = "contract_123",
            jobId = "job_123",
            farmerId = "farmer_123",
            labourerId = "labourer_123",
            amount = 800.0,
            paymentStatus = com.example.okalla_mitra.features.payments.data.model.Payment.STATUS_FAILED,
            transactionId = "",
            razorpayPaymentId = "",
            failureReason = "Bad card details",
            createdAt = date,
            paidAt = null
        )

        assertEquals("pay_123", payment.paymentId)
        assertEquals("contract_123", payment.contractId)
        assertEquals("job_123", payment.jobId)
        assertEquals(800.0, payment.amount, 0.0001)
        assertEquals(com.example.okalla_mitra.features.payments.data.model.Payment.STATUS_FAILED, payment.paymentStatus)
        assertEquals("Bad card details", payment.failureReason)
        assertEquals(date, payment.createdAt)

        val contract = com.example.okalla_mitra.features.contracts.data.model.Contract(
            contractId = "contract_123",
            razorpayPaymentId = "pay_tx_123",
            transactionId = "pay_tx_123"
        )
        assertEquals("pay_tx_123", contract.razorpayPaymentId)
        assertEquals("pay_tx_123", contract.transactionId)
    }
}
