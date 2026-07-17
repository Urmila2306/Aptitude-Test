package com.example

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkRequest
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.screens.*
import com.example.viewmodel.AppScreen
import com.example.viewmodel.TestViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TestViewModel by viewModels()
    private var connectivityManager: ConnectivityManager? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            super.onAvailable(network)
            viewModel.setOnlineStatus(true)
        }

        override fun onLost(network: Network) {
            super.onLost(network)
            viewModel.setOnlineStatus(false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Setup real-time internet connectivity status monitoring
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        try {
            val request = NetworkRequest.Builder().build()
            connectivityManager?.registerNetworkCallback(request, networkCallback)
        } catch (e: Exception) {
            // Fallback if not permitted or failed
            viewModel.setOnlineStatus(true)
        }

        setContent {
            MyApplicationTheme {
                val currentScreen by viewModel.currentScreen.collectAsState()

                // High-Security: Disable screenshots and screen recording when active exam is running
                LaunchedEffect(currentScreen) {
                    if (currentScreen == AppScreen.EXAM_ACTIVE) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = {
                                fadeIn() togetherWith fadeOut()
                            },
                            label = "ScreenNavigator"
                        ) { screen ->
                            when (screen) {
                                AppScreen.LOGIN -> {
                                    LoginScreen(
                                        viewModel = viewModel,
                                        onNavigateToRegister = { viewModel.navigateTo(AppScreen.REGISTER) },
                                        onNavigateToAdmin = { viewModel.navigateTo(AppScreen.ADMIN_LOGIN) }
                                    )
                                }
                                AppScreen.REGISTER -> {
                                    RegisterScreen(
                                        viewModel = viewModel,
                                        onNavigateToLogin = { viewModel.navigateTo(AppScreen.LOGIN) }
                                    )
                                }
                                AppScreen.INSTRUCTIONS -> {
                                    InstructionsScreen(viewModel = viewModel)
                                }
                                AppScreen.EXAM_ACTIVE -> {
                                    ExamScreen(viewModel = viewModel)
                                }
                                AppScreen.RESULT_SUMMARY -> {
                                    ResultScreen(viewModel = viewModel)
                                }
                                AppScreen.ADMIN_LOGIN -> {
                                    AdminLoginScreen(
                                        viewModel = viewModel,
                                        onNavigateBack = { viewModel.navigateTo(AppScreen.LOGIN) }
                                    )
                                }
                                AppScreen.ADMIN_DASHBOARD -> {
                                    AdminScreen(viewModel = viewModel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (e: Exception) {
            // Ignored
        }
    }
}
