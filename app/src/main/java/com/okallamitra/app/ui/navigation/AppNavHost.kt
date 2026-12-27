package com.okallamitra.app.ui.navigation

import com.okallamitra.app.i18n.tr
import android.app.Activity
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.okallamitra.app.features.auth.ui.AuthState
import com.okallamitra.app.features.auth.ui.AuthViewModel
import com.okallamitra.app.features.auth.ui.OtpScreen
import com.okallamitra.app.features.auth.ui.PhoneInputScreen
import com.okallamitra.app.features.auth.ui.ProfileSaveState
import com.okallamitra.app.features.auth.ui.RoleSelectionScreen
import com.okallamitra.app.features.dashboard.ui.DashboardScreen
import com.okallamitra.app.features.dashboard.ui.DashboardViewModel
import com.okallamitra.app.features.notifications.ui.NotificationViewModel
import com.okallamitra.app.features.notifications.fcm.FcmTokenManager
import com.okallamitra.app.features.profile.ui.FarmerProfileScreen
import com.okallamitra.app.features.profile.ui.FarmerProfileViewModel
import com.okallamitra.app.features.profile.ui.LabourerProfileScreen
import com.okallamitra.app.features.profile.ui.LabourerProfileViewModel
import com.okallamitra.app.ui.components.AppButton
import com.okallamitra.app.ui.components.BrandMark
import com.okallamitra.app.ui.components.ButtonKind
import com.okallamitra.app.ui.components.Glide
import com.okallamitra.app.ui.components.StatusBarIcons
import com.okallamitra.app.ui.theme.PrimaryGreen
import com.okallamitra.app.ui.theme.SurfaceWhite
import androidx.compose.ui.text.style.TextAlign

private const val TRAVEL_MS = 380

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Splash.route
) {
    val authViewModel: AuthViewModel = hiltViewModel()
    val authState by authViewModel.authState.collectAsState()
    val profileSaveState by authViewModel.profileSaveState.collectAsState()
    val sessionError by authViewModel.sessionError.collectAsState()
    val context = LocalContext.current

    // Single place that decides where a freshly signed-in user goes (manual OTP or auto-verification).
    fun routeAfterSignIn(success: AuthState.Success) {
        val route = when {
            success.isNewUser -> Screen.RoleSelection.route
            success.profileCompleted -> Screen.Dashboard.route
            success.role.lowercase() == "farmer" -> Screen.FarmerProfileInput.route
            else -> Screen.LabourerProfileInput.route
        }
        navController.navigate(route) {
            popUpTo(Screen.Login.route) { inclusive = true }
        }
    }

    val routeToSession: () -> Unit = {
        authViewModel.checkSessionAndRoute(
            onNavigateToDashboard = {
                navController.navigate(Screen.Dashboard.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            },
            onNavigateToRoleSelection = {
                navController.navigate(Screen.RoleSelection.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            },
            onNavigateToFarmerProfile = {
                navController.navigate(Screen.FarmerProfileInput.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            },
            onNavigateToLabourerProfile = {
                navController.navigate(Screen.LabourerProfileInput.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            },
            onNavigateToLogin = {
                navController.navigate(Screen.Login.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            }
        )
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        // The splash dissolves; every other page slides in from the side it is reached from.
        enterTransition = {
            if (initialState.destination.route == Screen.Splash.route) fadeIn(tween(400))
            else slideIntoContainer(SlideDirection.Start, tween(TRAVEL_MS, easing = Glide)) + fadeIn(tween(200))
        },
        exitTransition = {
            if (initialState.destination.route == Screen.Splash.route) fadeOut(tween(400))
            else slideOutOfContainer(SlideDirection.Start, tween(TRAVEL_MS, easing = Glide)) { it / 4 } + fadeOut(tween(TRAVEL_MS))
        },
        popEnterTransition = { slideIntoContainer(SlideDirection.End, tween(TRAVEL_MS, easing = Glide)) { it / 4 } + fadeIn(tween(TRAVEL_MS)) },
        popExitTransition = { slideOutOfContainer(SlideDirection.End, tween(TRAVEL_MS, easing = Glide)) + fadeOut(tween(200, 150)) }
    ) {
        composable(Screen.Splash.route) {
            StatusBarIcons(dark = false)
            // Picks up where the system splash ends: same green, same logo.
            Column(
                modifier = Modifier.fillMaxSize().background(PrimaryGreen),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                BrandMark(120.dp)
                val err = sessionError
                AnimatedVisibility(err != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                        Text(err.orEmpty(), color = SurfaceWhite, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(16.dp))
                        AppButton(tr("ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ", "Retry"), onClick = routeToSession, kind = ButtonKind.Soft)
                    }
                }
            }

            LaunchedEffect(Unit) { routeToSession() }
        }

        composable(Screen.Login.route) {
            PhoneInputScreen(
                authState = authState,
                onSendOtp = { phone ->
                    val activity = context as? Activity
                    if (activity != null) {
                        authViewModel.sendOtp(phone, activity)
                    }
                },
                onNavigateToOtp = { phone ->
                    navController.navigate(Screen.Otp.createRoute(phone))
                }
            )
            // Auto-verification can sign the user in before they ever reach the OTP screen.
            LaunchedEffect(authState) {
                (authState as? AuthState.Success)?.let { routeAfterSignIn(it) }
            }
        }

        composable(
            route = Screen.Otp.route,
            arguments = listOf(navArgument("phone") { type = NavType.StringType })
        ) { backStackEntry ->
            val phone = backStackEntry.arguments?.getString("phone") ?: ""
            OtpScreen(
                phoneNumber = phone,
                authState = authState,
                onVerifyOtp = { otpCode ->
                    authViewModel.verifyOtp(otpCode)
                },
                onResendOtp = {
                    val activity = context as? Activity
                    if (activity != null) {
                        authViewModel.sendOtp(phone, activity)
                    }
                },
                onNavigateBack = { navController.popBackStack() }
            )

            LaunchedEffect(authState) {
                (authState as? AuthState.Success)?.let { routeAfterSignIn(it) }
            }
        }

        composable(Screen.RoleSelection.route) {
            RoleSelectionScreen(
                profileSaveState = profileSaveState,
                onSaveRole = { role ->
                    authViewModel.saveUserProfile(role = role)
                },
                onNavigateToProfile = { role ->
                    val route = if (role.lowercase() == "farmer") {
                        Screen.FarmerProfileInput.route
                    } else {
                        Screen.LabourerProfileInput.route
                    }
                    navController.navigate(route) {
                        popUpTo(Screen.RoleSelection.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.FarmerProfileInput.route) {
            val farmerViewModel: FarmerProfileViewModel = hiltViewModel()
            FarmerProfileScreen(
                viewModel = farmerViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToDashboard = {
                    // Editing from the Profile tab: go back to the existing dashboard.
                    if (!navController.popBackStack(Screen.Dashboard.route, false)) {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.FarmerProfileInput.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Screen.LabourerProfileInput.route) {
            val labourerViewModel: LabourerProfileViewModel = hiltViewModel()
            LabourerProfileScreen(
                viewModel = labourerViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToDashboard = {
                    // Editing from the Profile tab: go back to the existing dashboard.
                    if (!navController.popBackStack(Screen.Dashboard.route, false)) {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.LabourerProfileInput.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Screen.Dashboard.route) {
            val dashboardViewModel: DashboardViewModel = hiltViewModel()
            val notificationViewModel: NotificationViewModel = hiltViewModel()
            val deleteAccountViewModel: com.okallamitra.app.features.account.ui.DeleteAccountViewModel = hiltViewModel()
            DashboardScreen(
                dashboardViewModel = dashboardViewModel,
                notificationViewModel = notificationViewModel,
                deleteAccountViewModel = deleteAccountViewModel,
                onEditProfile = {
                    val role = dashboardViewModel.userProfile?.role?.lowercase()
                    navController.navigate(
                        if (role == "farmer") Screen.FarmerProfileInput.route else Screen.LabourerProfileInput.route
                    )
                },
                onAccountDeleted = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Dashboard.route) { inclusive = true }
                    }
                },
                onLogout = {
                    dashboardViewModel.onLogout()
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Dashboard.route) { inclusive = true }
                    }
                }
            )
        }
    }
}
