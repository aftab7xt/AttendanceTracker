package com.attendance.tracker.ui.auth

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attendance.tracker.data.model.House
import com.attendance.tracker.data.model.Profile
import com.attendance.tracker.data.remote.SupabaseProvider
import com.attendance.tracker.data.repository.AuthRepository
import com.attendance.tracker.data.repository.SignUpOutcome
import com.attendance.tracker.domain.AcademicRules
import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    LOGIN,
    SIGN_UP
}

@Immutable
data class AuthFormState(
    val mode: AuthMode = AuthMode.LOGIN,
    val email: String = "",
    val password: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val checkEmailNoticeFor: String? = null
)

@Immutable
data class OnboardingFormState(
    val name: String = "",
    val semester: Int? = null,
    val branch: String = "",
    val selectedHouse: String = "",
    val houses: List<House> = emptyList(),
    val isLoadingHouses: Boolean = false,
    val housesError: String? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

sealed interface SessionGateState {
    data object Loading : SessionGateState
    data class Misconfigured(val message: String) : SessionGateState
    data object Unauthenticated : SessionGateState
    data class ProfileLoadError(val userId: String, val email: String?, val message: String) : SessionGateState
    data class NeedsOnboarding(val userId: String, val email: String?) : SessionGateState
    data class Ready(val userId: String, val email: String?, val profile: Profile) : SessionGateState
}

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _gateState = MutableStateFlow<SessionGateState>(SessionGateState.Loading)
    val gateState: StateFlow<SessionGateState> = _gateState.asStateFlow()

    private val _authForm = MutableStateFlow(AuthFormState())
    val authForm: StateFlow<AuthFormState> = _authForm.asStateFlow()

    private val _onboardingForm = MutableStateFlow(OnboardingFormState())
    val onboardingForm: StateFlow<OnboardingFormState> = _onboardingForm.asStateFlow()

    private val _isSigningOut = MutableStateFlow(false)
    val isSigningOut: StateFlow<Boolean> = _isSigningOut.asStateFlow()

    init {
        if (!SupabaseProvider.isConfigured) {
            _gateState.value = SessionGateState.Misconfigured(
                "Missing SUPABASE_URL or SUPABASE_ANON_KEY in local.properties."
            )
        } else {
            observeSession()
        }
    }

    private fun observeSession() {
        viewModelScope.launch {
            authRepository.sessionStatus.collect { status ->
                when (status) {
                    SessionStatus.Initializing -> {
                        _gateState.value = SessionGateState.Loading
                    }

                    is SessionStatus.NotAuthenticated -> {
                        _onboardingForm.value = OnboardingFormState()
                        _gateState.value = SessionGateState.Unauthenticated
                    }

                    is SessionStatus.RefreshFailure -> {
                        when (status.cause) {
                            is RefreshFailureCause.NetworkError -> {
                                val userId = authRepository.currentUserId()
                                val email = authRepository.currentUserEmail()
                                if (userId != null) {
                                    _gateState.value = SessionGateState.ProfileLoadError(
                                        userId = userId,
                                        email = email,
                                        message = "Unable to refresh your session. Check your connection and retry."
                                    )
                                } else {
                                    _gateState.value = SessionGateState.Unauthenticated
                                }
                            }

                            is RefreshFailureCause.InternalServerError -> {
                                _gateState.value = SessionGateState.Unauthenticated
                            }
                        }
                    }

                    is SessionStatus.Authenticated -> {
                        val user = status.session.user
                        val userId = user?.id ?: authRepository.currentUserId()
                        val email = user?.email?.trim()?.lowercase() ?: authRepository.currentUserEmail()
                        if (userId == null) {
                            _gateState.value = SessionGateState.Unauthenticated
                        } else {
                            loadProfileAndGate(userId, email)
                        }
                    }
                }
            }
        }
    }

    private fun loadProfileAndGate(userId: String, email: String?) {
        viewModelScope.launch {
            if (_gateState.value !is SessionGateState.Ready) {
                _gateState.value = SessionGateState.Loading
            }
            val effectiveEmail = email
            val needsHouses = AcademicRules.isGiftEmail(effectiveEmail)
            val profileDeferred = async { authRepository.fetchProfile(userId) }
            val housesDeferred = if (needsHouses) async { authRepository.fetchHouses() } else null

            val profileResult = profileDeferred.await()
            profileResult.fold(
                onSuccess = { profile ->
                    val resolvedEmail = effectiveEmail ?: profile.email
                    if (AcademicRules.isProfileOnboarded(profile, resolvedEmail)) {
                        _gateState.value = SessionGateState.Ready(
                            userId = userId,
                            email = resolvedEmail,
                            profile = profile
                        )
                    } else {
                        val housesResult = if (AcademicRules.isGiftEmail(resolvedEmail)) {
                            housesDeferred?.await() ?: authRepository.fetchHouses()
                        } else {
                            null
                        }
                        _onboardingForm.value = OnboardingFormState(
                            name = profile.name.orEmpty(),
                            semester = profile.semester?.takeIf { it in AcademicRules.SEMESTERS },
                            branch = profile.branch.orEmpty(),
                            selectedHouse = profile.house.orEmpty(),
                            houses = housesResult?.getOrNull().orEmpty(),
                            housesError = housesResult?.exceptionOrNull()?.message
                        )
                        _gateState.value = SessionGateState.NeedsOnboarding(
                            userId = userId,
                            email = resolvedEmail
                        )
                    }
                },
                onFailure = { err ->
                    _gateState.value = SessionGateState.ProfileLoadError(
                        userId = userId,
                        email = effectiveEmail,
                        message = err.message ?: "Failed to load your account profile."
                    )
                }
            )
        }
    }

    fun retryProfileLoad() {
        val current = _gateState.value as? SessionGateState.ProfileLoadError ?: return
        loadProfileAndGate(current.userId, current.email)
    }

    fun onEmailChanged(value: String) {
        _authForm.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChanged(value: String) {
        _authForm.update { it.copy(password = value, errorMessage = null) }
    }

    fun toggleAuthMode() {
        _authForm.update { current ->
            current.copy(
                mode = if (current.mode == AuthMode.LOGIN) AuthMode.SIGN_UP else AuthMode.LOGIN,
                errorMessage = null,
                checkEmailNoticeFor = null
            )
        }
    }

    fun submitAuth() {
        val snapshot = _authForm.value
        if (snapshot.isSubmitting) return

        viewModelScope.launch {
            _authForm.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (snapshot.mode) {
                AuthMode.LOGIN -> {
                    val result = authRepository.signIn(snapshot.email, snapshot.password)
                    _authForm.update { state ->
                        result.fold(
                            onSuccess = {
                                state.copy(
                                    isSubmitting = false,
                                    password = "",
                                    errorMessage = null,
                                    checkEmailNoticeFor = null
                                )
                            },
                            onFailure = { err ->
                                state.copy(
                                    isSubmitting = false,
                                    errorMessage = err.message ?: "Unable to log in."
                                )
                            }
                        )
                    }
                }

                AuthMode.SIGN_UP -> {
                    val result = authRepository.signUp(snapshot.email, snapshot.password)
                    _authForm.update { state ->
                        result.fold(
                            onSuccess = { outcome ->
                                when (outcome) {
                                    is SignUpOutcome.NeedsEmailConfirmation -> state.copy(
                                        mode = AuthMode.LOGIN,
                                        email = outcome.email,
                                        password = "",
                                        isSubmitting = false,
                                        errorMessage = null,
                                        checkEmailNoticeFor = outcome.email
                                    )

                                    SignUpOutcome.SignedIn -> state.copy(
                                        isSubmitting = false,
                                        password = "",
                                        errorMessage = null,
                                        checkEmailNoticeFor = null
                                    )
                                }
                            },
                            onFailure = { err ->
                                state.copy(
                                    isSubmitting = false,
                                    errorMessage = err.message ?: "Unable to create account."
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    fun onOnboardingNameChanged(value: String) {
        _onboardingForm.update { it.copy(name = value.take(AcademicRules.MAX_PROFILE_FIELD_LENGTH), errorMessage = null) }
    }

    fun onOnboardingSemesterSelected(semester: Int) {
        _onboardingForm.update { it.copy(semester = semester, errorMessage = null) }
    }

    fun onOnboardingBranchChanged(value: String) {
        _onboardingForm.update { it.copy(branch = value.take(AcademicRules.MAX_PROFILE_FIELD_LENGTH), errorMessage = null) }
    }

    fun onOnboardingHouseSelected(houseName: String) {
        _onboardingForm.update { it.copy(selectedHouse = houseName, errorMessage = null) }
    }

    fun retryLoadHouses() {
        val form = _onboardingForm.value
        if (form.isLoadingHouses) return
        viewModelScope.launch {
            _onboardingForm.update { it.copy(isLoadingHouses = true, housesError = null) }
            val result = authRepository.fetchHouses()
            _onboardingForm.update { state ->
                result.fold(
                    onSuccess = { list -> state.copy(isLoadingHouses = false, houses = list, housesError = null) },
                    onFailure = { err -> state.copy(isLoadingHouses = false, housesError = err.message) }
                )
            }
        }
    }

    fun submitOnboarding() {
        val gate = _gateState.value as? SessionGateState.NeedsOnboarding ?: return
        val form = _onboardingForm.value
        if (form.isSubmitting) return

        viewModelScope.launch {
            _onboardingForm.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = authRepository.completeOnboarding(
                userId = gate.userId,
                email = gate.email,
                nameInput = form.name,
                semester = form.semester,
                branchInput = form.branch,
                houseInput = form.selectedHouse
            )
            result.fold(
                onSuccess = { updatedProfile ->
                    _onboardingForm.update { it.copy(isSubmitting = false, errorMessage = null) }
                    _gateState.value = SessionGateState.Ready(
                        userId = gate.userId,
                        email = gate.email ?: updatedProfile.email,
                        profile = updatedProfile
                    )
                },
                onFailure = { err ->
                    _onboardingForm.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Could not save your profile. Please try again."
                        )
                    }
                }
            )
        }
    }

    fun signOut() {
        if (_isSigningOut.value) return
        viewModelScope.launch {
            _isSigningOut.value = true
            authRepository.signOut()
            _isSigningOut.value = false
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
