package com.attendance.tracker.data.repository

import com.attendance.tracker.data.model.House
import com.attendance.tracker.data.model.Profile
import com.attendance.tracker.data.model.ProfileOnboardingPayload
import com.attendance.tracker.data.remote.SupabaseProvider
import com.attendance.tracker.domain.AcademicRules
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.StateFlow

sealed interface SignUpOutcome {
    data class NeedsEmailConfirmation(val email: String) : SignUpOutcome
    data object SignedIn : SignUpOutcome
}

class AuthRepository(
    private val supabase: SupabaseClient = SupabaseProvider.client
) {
    val sessionStatus: StateFlow<SessionStatus>
        get() = supabase.auth.sessionStatus

    fun currentUserEmail(): String? =
        supabase.auth.currentUserOrNull()?.email?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

    fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    suspend fun signIn(emailInput: String, password: String): Result<Unit> = runCatching {
        val email = AcademicRules.normalizeEmail(emailInput)
        if (!AcademicRules.isValidEmail(email)) {
            throw IllegalArgumentException("Please enter a valid email address.")
        }
        if (password.isEmpty()) {
            throw IllegalArgumentException("Please enter your password.")
        }

        supabase.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }.recoverCatching { throw mapAuthError(it) }

    suspend fun signUp(emailInput: String, password: String): Result<SignUpOutcome> = runCatching {
        val email = AcademicRules.normalizeEmail(emailInput)
        if (!AcademicRules.isValidEmail(email)) {
            throw IllegalArgumentException("Please enter a valid email address.")
        }
        if (password.isEmpty()) {
            throw IllegalArgumentException("Please enter a password.")
        }

        val user = supabase.auth.signUpWith(Email) {
            this.email = email
            this.password = password
        }

        // Supabase returns an obfuscated user with empty identities when email already exists
        if (user != null && user.identities?.isEmpty() == true) {
            throw IllegalStateException("This email is already registered. Please log in instead.")
        }

        if (supabase.auth.currentSessionOrNull() == null) {
            SignUpOutcome.NeedsEmailConfirmation(email)
        } else {
            SignUpOutcome.SignedIn
        }
    }.recoverCatching { throw mapAuthError(it) }

    suspend fun fetchProfile(userId: String): Result<Profile> = runCatching {
        supabase.postgrest
            .from("profiles")
            .select {
                filter { eq("id", userId) }
            }
            .decodeSingle<Profile>()
    }.recoverCatching { throw mapDataError(it, "Could not load your profile.") }

    suspend fun fetchHouses(): Result<List<House>> = runCatching {
        supabase.postgrest
            .from("houses")
            .select {
                order("name", Order.ASCENDING)
            }
            .decodeList<House>()
    }.recoverCatching { throw mapDataError(it, "Could not load available houses.") }

    suspend fun completeOnboarding(
        userId: String,
        email: String?,
        nameInput: String,
        semester: Int?,
        branchInput: String,
        houseInput: String?
    ): Result<Profile> = runCatching {
        val trimmedName = nameInput.trim()
        val trimmedBranch = branchInput.trim()
        val trimmedHouse = houseInput?.trim().orEmpty()

        if (trimmedName.isEmpty()) {
            throw IllegalArgumentException("Please enter your full name.")
        }
        if (trimmedName.length > AcademicRules.MAX_PROFILE_FIELD_LENGTH) {
            throw IllegalArgumentException("Name must be ${AcademicRules.MAX_PROFILE_FIELD_LENGTH} characters or fewer.")
        }
        if (semester == null || semester !in AcademicRules.SEMESTERS) {
            throw IllegalArgumentException("Please select a valid semester (1–10).")
        }
        if (trimmedBranch.isEmpty()) {
            throw IllegalArgumentException("Please enter your branch.")
        }
        if (trimmedBranch.length > AcademicRules.MAX_PROFILE_FIELD_LENGTH) {
            throw IllegalArgumentException("Branch must be ${AcademicRules.MAX_PROFILE_FIELD_LENGTH} characters or fewer.")
        }

        val validatedHouse: String? = if (AcademicRules.isGiftEmail(email)) {
            if (trimmedHouse.isEmpty()) {
                throw IllegalArgumentException("Please select your House.")
            }
            val match = supabase.postgrest
                .from("houses")
                .select {
                    filter { eq("name", trimmedHouse) }
                }
                .decodeSingleOrNull<House>()
                ?: throw IllegalArgumentException("Selected House is invalid.")
            match.name
        } else {
            null
        }

        supabase.postgrest
            .from("profiles")
            .update(
                ProfileOnboardingPayload(
                    name = trimmedName,
                    house = validatedHouse,
                    semester = semester,
                    branch = trimmedBranch,
                    onboardingCompleted = true
                )
            ) {
                filter { eq("id", userId) }
                select()
            }
            .decodeSingle<Profile>()
    }.recoverCatching { throw mapDataError(it, "Could not save your profile. Please try again.") }

    suspend fun signOut(): Result<Unit> = runCatching {
        supabase.auth.signOut()
    }.recoverCatching { throw mapAuthError(it) }

    private fun mapAuthError(error: Throwable): Throwable {
        if (error is IllegalArgumentException || error is IllegalStateException) return error
        if (error is HttpRequestException) {
            return IllegalStateException("Network error. Please check your internet connection and try again.")
        }
        if (error is AuthRestException) {
            val description = error.errorDescription.ifBlank { error.message.orEmpty() }
            val normalized = description.lowercase()
            if (normalized.contains("already registered") || normalized.contains("user already exists")) {
                return IllegalStateException("This email is already registered. Please log in instead.")
            }
            return IllegalStateException(description.ifBlank { "Authentication failed." })
        }
        if (error is RestException) {
            return IllegalStateException(error.message ?: "Authentication failed.")
        }
        return IllegalStateException(error.message ?: "Something went wrong. Please try again.")
    }

    private fun mapDataError(error: Throwable, fallback: String): Throwable {
        if (error is IllegalArgumentException || error is IllegalStateException) return error
        if (error is HttpRequestException) {
            return IllegalStateException("Network error. Please check your internet connection and try again.")
        }
        if (error is RestException) {
            return IllegalStateException(error.description ?: error.message ?: fallback)
        }
        return IllegalStateException(error.message ?: fallback)
    }
}
