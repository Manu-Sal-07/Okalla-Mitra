package com.okallamitra.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.okallamitra.app.features.payments.ui.TestCheckout
import com.okallamitra.app.ui.navigation.AppNavHost
import com.okallamitra.app.ui.theme.OkallaMitraTheme
import com.razorpay.PaymentResultListener
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity(), PaymentResultListener {

    // Razorpay reports to the activity that opened it. Either way the server checks what really happened.
    override fun onPaymentSuccess(paymentId: String?) = TestCheckout.closed()
    override fun onPaymentError(code: Int, message: String?) = TestCheckout.closed()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The default style follows the phone's dark mode, which put white icons on this light-only app.
        // Screens with a dark top switch the icons themselves (see StatusBarIcons).
        val light = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = light, navigationBarStyle = light)
        setContent {
            OkallaMitraTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavHost()
                }
            }
        }
    }
}
