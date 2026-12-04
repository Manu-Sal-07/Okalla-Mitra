package com.example.okalla_mitra.features.payments.data

import com.razorpay.PaymentData
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PaymentResultListenerBus @Inject constructor() {
    private val _paymentResult = MutableSharedFlow<PaymentEvent>(extraBufferCapacity = 1)
    val paymentResult: SharedFlow<PaymentEvent> = _paymentResult.asSharedFlow()

    fun postResult(event: PaymentEvent) {
        _paymentResult.tryEmit(event)
    }
}

sealed interface PaymentEvent {
    data class Success(val razorpayPaymentId: String, val paymentData: PaymentData?) : PaymentEvent
    data class Error(val code: Int, val description: String, val paymentData: PaymentData?) : PaymentEvent
}
