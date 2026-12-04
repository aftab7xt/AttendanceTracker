package com.attendance.tracker

import com.attendance.tracker.data.model.Profile
import com.attendance.tracker.domain.AcademicRules
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicRulesTest {

    @Test
    fun giftEmailDetectionMatchesCaseInsensitively() {
        assertTrue(AcademicRules.isGiftEmail("student@gift.edu.in"))
        assertTrue(AcademicRules.isGiftEmail("  AFTAB2026@GIFT.EDU.IN "))
        assertFalse(AcademicRules.isGiftEmail("student@gmail.com"))
        assertFalse(AcademicRules.isGiftEmail("student@sub.gift.edu.in"))
        assertFalse(AcademicRules.isGiftEmail(null))
    }

    @Test
    fun onboardedCheckRequiresHouseOnlyForGiftAccounts() {
        val nonGiftProfile = Profile(
            id = "u1",
            email = "alex@college.edu",
            name = "Alex",
            semester = 4,
            branch = "CSE",
            house = null,
            onboardingCompleted = true
        )
        assertTrue(AcademicRules.isProfileOnboarded(nonGiftProfile))

        val giftWithoutHouse = nonGiftProfile.copy(email = "alex@gift.edu.in", house = null)
        assertFalse(AcademicRules.isProfileOnboarded(giftWithoutHouse))

        val giftWithHouse = giftWithoutHouse.copy(house = "Gryffindor")
        assertTrue(AcademicRules.isProfileOnboarded(giftWithHouse))
    }

    @Test
    fun onboardedCheckRejectsIncompleteOrOutOfRangeProfiles() {
        val valid = Profile(
            id = "u2",
            email = "sam@example.edu",
            name = "Sam",
            semester = 1,
            branch = "ECE",
            onboardingCompleted = true
        )
        assertTrue(AcademicRules.isProfileOnboarded(valid))
        assertFalse(AcademicRules.isProfileOnboarded(valid.copy(onboardingCompleted = false)))
        assertFalse(AcademicRules.isProfileOnboarded(valid.copy(name = "   ")))
        assertFalse(AcademicRules.isProfileOnboarded(valid.copy(branch = "")))
        assertFalse(AcademicRules.isProfileOnboarded(valid.copy(semester = 0)))
        assertFalse(AcademicRules.isProfileOnboarded(valid.copy(semester = 13)))
    }
}
