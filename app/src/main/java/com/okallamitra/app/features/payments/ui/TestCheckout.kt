package com.okallamitra.app.features.payments.ui

import android.app.Activity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.okallamitra.app.i18n.tr
import com.razorpay.Checkout
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import javax.inject.Inject

/**
 * Razorpay's checkout in test mode. The server creates the order and asks Razorpay whether it was paid;
 * this class only opens the page, so nothing on the phone can mark a contract paid.
 */
class TestCheckout @Inject constructor(private val functions: FirebaseFunctions, private val auth: FirebaseAuth) {

    /** True once the server has recorded the payment, false if the farmer left without paying. */
    suspend fun pay(activity: Activity, contractId: String, title: String): Boolean {
        val order = call("startTestPayment", contractId)
        if (order["paid"] == true) return true   // paid earlier, but the app closed before hearing about it

        while (closed.tryReceive().isSuccess) Unit   // drop the result of an abandoned checkout
        Checkout().apply { setKeyID(order["keyId"] as String) }.open(activity, JSONObject().apply {
            put("name", "Okkala Mitra")
            put("description", title)
            put("order_id", order["orderId"])
            put("amount", order["amount"])
            put("currency", "INR")
            put("prefill", JSONObject().put("contact", auth.currentUser?.phoneNumber.orEmpty()))
            put("theme", JSONObject().put("color", "#025638"))
        })
        closed.receive()

        // Razorpay can take a moment to settle a payment after its page closes.
        repeat(3) {
            if (call("finishTestPayment", contractId)["paid"] == true) return true
            delay(1500)
        }
        return false
    }

    private suspend fun call(name: String, contractId: String): Map<*, *> = try {
        functions.getHttpsCallable(name).call(mapOf("contractId" to contractId)).await().data as Map<*, *>
    } catch (e: FirebaseFunctionsException) {
        throw IllegalStateException(tr("ಆನ್‌ಲೈನ್ ಪಾವತಿ ಈಗ ಲಭ್ಯವಿಲ್ಲ. ಸ್ವಲ್ಪ ಸಮಯದ ನಂತರ ಪ್ರಯತ್ನಿಸಿ.", "Online payment isn't available right now. Please try again later."), e)
    }

    companion object {
        private val closed = Channel<Unit>(Channel.CONFLATED)

        /** Called by MainActivity when the checkout page closes, paid or not. */
        fun closed() {
            closed.trySend(Unit)
        }
    }
}
