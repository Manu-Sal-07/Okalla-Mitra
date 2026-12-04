package com.example.okalla_mitra.ui.navigation

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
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
import com.example.okalla_mitra.features.auth.ui.AuthState
import com.example.okalla_mitra.features.auth.ui.AuthViewModel
import com.example.okalla_mitra.features.auth.ui.OtpScreen
import com.example.okalla_mitra.features.auth.ui.PhoneInputScreen
import com.example.okalla_mitra.features.auth.ui.ProfileSaveState
import com.example.okalla_mitra.features.auth.ui.RoleSelectionScreen
import com.example.okalla_mitra.features.dashboard.ui.DashboardScreen
import com.example.okalla_mitra.features.dashboard.ui.DashboardViewModel
import com.example.okalla_mitra.features.jobs.ui.CreateJobViewModel
import com.example.okalla_mitra.features.jobs.ui.JobFeedViewModel
import com.example.okalla_mitra.features.jobs.ui.FarmerJobsViewModel
import com.example.okalla_mitra.features.applications.ui.LabourerApplicationsViewModel
import com.example.okalla_mitra.features.applications.ui.FarmerApplicantsViewModel
import com.example.okalla_mitra.features.notifications.ui.NotificationViewModel
import com.example.okalla_mitra.features.contracts.ui.ContractViewModel
import com.example.okalla_mitra.features.notifications.fcm.FcmTokenManager
import com.example.okalla_mitra.features.profile.ui.FarmerProfileScreen
import com.example.okalla_mitra.features.profile.ui.FarmerProfileViewModel
import com.example.okalla_mitra.features.profile.ui.LabourerProfileScreen
import com.example.okalla_mitra.features.profile.ui.LabourerProfileViewModel
import com.example.okalla_mitra.ui.theme.MintGreen
import com.example.okalla_mitra.ui.theme.PrimaryGreen

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Splash.route
) {
    val authViewModel: AuthViewModel = hiltViewModel()
    val authState by authViewModel.authState.collectAsState()
    val profileSaveState by authViewModel.profileSaveState.collectAsState()
    val context = LocalContext.current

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
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }

            LaunchedEffect(Unit) {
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
                onNavigateToRoleSelection = {
                    navController.navigate(Screen.RoleSelection.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToDashboard = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )

            // Direct routing reaction if verification succeeds but user exists and is incomplete/complete
            LaunchedEffect(authState) {
                if (authState is AuthState.Success) {
                    val successState = authState as AuthState.Success
                    if (successState.isNewUser) {
                        navController.navigate(Screen.RoleSelection.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    } else if (successState.profileCompleted) {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    } else {
                        val route = if (successState.role.lowercase() == "farmer") {
                            Screen.FarmerProfileInput.route
                        } else {
                            Screen.LabourerProfileInput.route
                        }
                        navController.navigate(route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    }
                }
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
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.FarmerProfileInput.route) { inclusive = true }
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
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.LabourerProfileInput.route) { inclusive = true }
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
            DashboardScreen(
                dashboardViewModel = dashboardViewModel,
                createJobViewModel = createJobViewModel,
                jobFeedViewModel = jobFeedViewModel,
                farmerJobsViewModel = farmerJobsViewModel,
                labourerApplicationsViewModel = labourerApplicationsViewModel,
                farmerApplicantsViewModel = farmerApplicantsViewModel,
                notificationViewModel = notificationViewModel,
                contractViewModel = contractViewModel,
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
