package com.attendance.tracker.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode {
    @SerialName("system")
    SYSTEM,

    @SerialName("dark")
    DARK,

    @SerialName("light")
    LIGHT
}

@Serializable
data class AppearanceSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val cornerRadius: Int = 16,
    val blurAmount: Int = 24,
    val scale: Int = 100,
    val updatedAt: Long = 0L
)

@Serializable
data class Profile(
    val id: String,
    val email: String? = null,
    val name: String? = null,
    val role: String? = null,
    val house: String? = null,
    val semester: Int? = null,
    val branch: String? = null,
    @SerialName("onboarding_completed")
    val onboardingCompleted: Boolean? = null,
    @SerialName("dashboard_image_url")
    val dashboardImageUrl: String? = null
) {
    val isAdmin: Boolean get() = role == "admin"
    val firstName: String
        get() = name.orEmpty().trim().split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotEmpty() } ?: "Student"
}

@Serializable
data class ProfileOnboardingPayload(
    val name: String,
    val house: String?,
    val semester: Int,
    val branch: String,
    @SerialName("onboarding_completed")
    val onboardingCompleted: Boolean
)

@Serializable
data class House(
    val id: String,
    val name: String
)
