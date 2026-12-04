package com.okallamitra.app.ui.navigation

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.okallamitra.app.features.jobs.ui.CreateJobViewModel
import com.okallamitra.app.features.jobs.ui.JobFeedViewModel
import com.okallamitra.app.features.jobs.ui.FarmerJobsViewModel
import com.okallamitra.app.features.applications.ui.LabourerApplicationsViewModel
import com.okallamitra.app.features.applications.ui.FarmerApplicantsViewModel
import com.okallamitra.app.features.notifications.ui.NotificationViewModel
import com.okallamitra.app.features.contracts.ui.ContractViewModel
import com.okallamitra.app.features.notifications.fcm.FcmTokenManager
import com.okallamitra.app.features.profile.ui.FarmerProfileScreen
import com.okallamitra.app.features.profile.ui.FarmerProfileViewModel
import com.okallamitra.app.features.profile.ui.LabourerProfileScreen
import com.okallamitra.app.features.profile.ui.LabourerProfileViewModel
import com.okallamitra.app.ui.theme.MintGreen
import com.okallamitra.app.ui.theme.PrimaryGreen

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
        modifier = modifier
    ) {
        composable(Screen.Splash.route) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .background(MintGreen, shape = MaterialTheme.shapes.small),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Agriculture,
                            contentDescription = "Splash Logo",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    val err = sessionError
                    if (err == null) {
                        CircularProgressIndicator(color = PrimaryGreen)
                    } else {
                        Text(text = err, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = routeToSession) { Text("ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ / Retry") }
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
                onNavigateBack = { navController.popBackStack() },
                // Routing after success is handled once, below, by routeAfterSignIn().
                onNavigateToRoleSelection = {},
                onNavigateToDashboard = {}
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
            val createJobViewModel: CreateJobViewModel = hiltViewModel()
            val jobFeedViewModel: JobFeedViewModel = hiltViewModel()
            val farmerJobsViewModel: FarmerJobsViewModel = hiltViewModel()
            val labourerApplicationsViewModel: LabourerApplicationsViewModel = hiltViewModel()
            val farmerApplicantsViewModel: FarmerApplicantsViewModel = hiltViewModel()
            val notificationViewModel: NotificationViewModel = hiltViewModel()
            val contractViewModel: ContractViewModel = hiltViewModel()
            val deleteAccountViewModel: com.okallamitra.app.features.account.ui.DeleteAccountViewModel = hiltViewModel()
            DashboardScreen(
                dashboardViewModel = dashboardViewModel,
                createJobViewModel = createJobViewModel,
                jobFeedViewModel = jobFeedViewModel,
                farmerJobsViewModel = farmerJobsViewModel,
                labourerApplicationsViewModel = labourerApplicationsViewModel,
                farmerApplicantsViewModel = farmerApplicantsViewModel,
                notificationViewModel = notificationViewModel,
                contractViewModel = contractViewModel,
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
