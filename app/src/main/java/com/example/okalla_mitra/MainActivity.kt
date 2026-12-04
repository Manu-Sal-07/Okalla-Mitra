package com.example.okalla_mitra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.okalla_mitra.ui.navigation.AppNavHost
import com.example.okalla_mitra.ui.theme.OkallaMitraTheme

import com.razorpay.PaymentResultWithDataListener
import com.razorpay.PaymentData
import com.example.okalla_mitra.features.payments.data.PaymentResultListenerBus
import com.example.okalla_mitra.features.payments.data.PaymentEvent
import javax.inject.Inject
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity(), PaymentResultWithDataListener {

    @Inject
    lateinit var paymentBus: PaymentResultListenerBus

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.razorpay.Checkout.preload(applicationContext)
        enableEdgeToEdge()
        setContent {
            OkallaMitraTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppNavHost(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        android.util.Log.d("RazorpayCheckout", "PAYMENT_STEP_4 = Razorpay Success Callback: $razorpayPaymentId")
        if (razorpayPaymentId != null) {
            paymentBus.postResult(PaymentEvent.Success(razorpayPaymentId, paymentData))
        }
    }

    override fun onPaymentError(code: Int, description: String?, paymentData: PaymentData?) {
        android.util.Log.e("RazorpayCheckout", "PAYMENT_STEP_5 = Razorpay Failure Callback: code=$code, desc=$description")
        paymentBus.postResult(PaymentEvent.Error(code, description ?: "Payment failed", paymentData))
    }
}