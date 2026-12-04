package com.attendance.tracker.domain

import com.attendance.tracker.data.model.Profile

data class BranchSuggestion(
    val code: String,
    val label: String
)

/**
 * Shared academic validation and domain rules kept 1:1 with `/Users/aftab/ams/src/utils/academic.ts`
 * and `/Users/aftab/ams/src/app/signup/actions.ts`.
 */
object AcademicRules {
    const val GIFT_DOMAIN = "gift.edu.in"
    const val MAX_PROFILE_FIELD_LENGTH = 100
    val SEMESTERS: List<Int> = (1..10).toList()

    val BRANCH_SUGGESTIONS: List<BranchSuggestion> = listOf(
        BranchSuggestion("CSE", "Computer Science & Engineering"),
        BranchSuggestion("ECE", "Electronics & Communication Engineering"),
        BranchSuggestion("EEE", "Electrical & Electronics Engineering"),
        BranchSuggestion("EE", "Electrical Engineering"),
        BranchSuggestion("CIVIL", "Civil Engineering"),
        BranchSuggestion("MECH", "Mechanical Engineering"),
        BranchSuggestion("IT", "Information Technology"),
        BranchSuggestion("AIML", "Artificial Intelligence & Machine Learning"),
        BranchSuggestion("AIDS", "Artificial Intelligence & Data Science"),
        BranchSuggestion("CSBS", "Computer Science & Business Systems"),
        BranchSuggestion("CSD", "Computer Science & Design"),
        BranchSuggestion("CYBER SECURITY", "Cyber Security"),
        BranchSuggestion("DATA SCIENCE", "Data Science"),
        BranchSuggestion("AEROSPACE", "Aerospace Engineering"),
        BranchSuggestion("AUTOMOBILE", "Automobile Engineering"),
        BranchSuggestion("BIOTECH", "Biotechnology"),
        BranchSuggestion("CHEMICAL", "Chemical Engineering"),
        BranchSuggestion("INSTRUMENTATION", "Instrumentation & Control Engineering"),
        BranchSuggestion("METALLURGY", "Metallurgical Engineering"),
        BranchSuggestion("MINING", "Mining Engineering"),
        BranchSuggestion("PRODUCTION", "Production Engineering"),
        BranchSuggestion("ROBOTICS", "Robotics & Automation"),
        BranchSuggestion("TEXTILE", "Textile Engineering"),
        BranchSuggestion("BCA", "Bachelor of Computer Applications"),
        BranchSuggestion("MCA", "Master of Computer Applications"),
        BranchSuggestion("BBA", "Bachelor of Business Administration"),
        BranchSuggestion("MBA", "Master of Business Administration"),
        BranchSuggestion("B.SC", "Bachelor of Science"),
        BranchSuggestion("M.SC", "Master of Science"),
        BranchSuggestion("B.COM", "Bachelor of Commerce"),
        BranchSuggestion("B.ARCH", "Bachelor of Architecture"),
        BranchSuggestion("B.PHARM", "Bachelor of Pharmacy")
    )

    private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    fun normalizeEmail(email: String): String = email.trim().lowercase()

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(normalizeEmail(email))

    fun isGiftEmail(email: String?): Boolean {
        if (email.isNullOrBlank()) return false
        val parts = email.trim().lowercase().split('@')
        return parts.size == 2 && parts[1] == GIFT_DOMAIN
    }

    fun isProfileOnboarded(profile: Profile?, email: String? = null): Boolean {
        if (profile == null || profile.onboardingCompleted != true) return false
        val effectiveEmail = email ?: profile.email
        val requiresHouse = isGiftEmail(effectiveEmail)
        val sem = profile.semester ?: return false
        return !profile.name.isNullOrBlank() &&
            sem in 1..12 &&
            !profile.branch.isNullOrBlank() &&
            (!requiresHouse || !profile.house.isNullOrBlank())
    }
}
