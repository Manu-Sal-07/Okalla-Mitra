package com.example.okalla_mitra.ui.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Otp : Screen("otp/{phone}") {
        fun createRoute(phone: String) = "otp/$phone"
    }
    object RoleSelection : Screen("role_selection")
    object FarmerProfileInput : Screen("farmer_profile_input")
    object LabourerProfileInput : Screen("labourer_profile_input")
    object Dashboard : Screen("dashboard")
}
