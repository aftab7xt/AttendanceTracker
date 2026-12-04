package com.attendance.tracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.attendance.tracker.data.model.AppearanceSettings
import com.attendance.tracker.ui.auth.AuthScreen
import com.attendance.tracker.ui.auth.AuthViewModel
import com.attendance.tracker.ui.auth.OnboardingScreen
import com.attendance.tracker.ui.auth.SessionGateState
import com.attendance.tracker.ui.components.Animations
import com.attendance.tracker.ui.components.Defaults
import com.attendance.tracker.ui.main.MainShellScreen
import com.attendance.tracker.ui.theme.AttendanceTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as AttendanceApp

        setContent {
            val appearance by app.appearancePreferences.settings.collectAsStateWithLifecycle(
                initialValue = AppearanceSettings()
            )
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.Factory(app.authRepository)
            )
            val gateState by authViewModel.gateState.collectAsStateWithLifecycle()
            val authForm by authViewModel.authForm.collectAsStateWithLifecycle()
            val onboardingForm by authViewModel.onboardingForm.collectAsStateWithLifecycle()
            val isSigningOut by authViewModel.isSigningOut.collectAsStateWithLifecycle()

            AttendanceTrackerTheme(appearance = appearance) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AnimatedContent(
                        targetState = gateState,
                        transitionSpec = Animations.fadeCrossfade(),
                        label = "session_gate"
                    ) { state ->
                        when (state) {
                            SessionGateState.Loading -> FullScreenLoading()

                            is SessionGateState.Misconfigured -> FullScreenError(
                                title = "Setup Required",
                                message = state.message
                            )

                            SessionGateState.Unauthenticated -> AuthScreen(
                                state = authForm,
                                onEmailChange = authViewModel::onEmailChanged,
                                onPasswordChange = authViewModel::onPasswordChanged,
                                onSubmit = authViewModel::submitAuth,
                                onToggleMode = authViewModel::toggleAuthMode
                            )

                            is SessionGateState.ProfileLoadError -> FullScreenError(
                                title = "Connection Error",
                                message = state.message,
                                onRetry = authViewModel::retryProfileLoad,
                                onSignOut = authViewModel::signOut
                            )

                            is SessionGateState.NeedsOnboarding -> OnboardingScreen(
                                email = state.email,
                                state = onboardingForm,
                                isSigningOut = isSigningOut,
                                onNameChange = authViewModel::onOnboardingNameChanged,
                                onHouseSelect = authViewModel::onOnboardingHouseSelected,
                                onSemesterSelect = authViewModel::onOnboardingSemesterSelected,
                                onBranchChange = authViewModel::onOnboardingBranchChanged,
                                onRetryHouses = authViewModel::retryLoadHouses,
                                onSubmit = authViewModel::submitOnboarding,
                                onSignOut = authViewModel::signOut
                            )

                            is SessionGateState.Ready -> MainShellScreen(
                                email = state.email,
                                profile = state.profile,
                                isSigningOut = isSigningOut,
                                onSignOut = authViewModel::signOut
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenLoading() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun FullScreenError(
    title: String,
    message: String,
    onRetry: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(Defaults.SpaceExtraLarge),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                Button(onClick = onRetry) {
                    Text("Retry")
                }
            }
            if (onSignOut != null) {
                OutlinedButton(onClick = onSignOut) {
                    Text("Sign Out")
                }
            }
        }
    }
}
