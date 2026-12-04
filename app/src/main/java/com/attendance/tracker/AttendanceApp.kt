package com.attendance.tracker

import android.app.Application
import com.attendance.tracker.data.local.AppearancePreferences
import com.attendance.tracker.data.remote.SupabaseProvider
import com.attendance.tracker.data.repository.AuthRepository

class AttendanceApp : Application() {
    val appearancePreferences: AppearancePreferences by lazy {
        AppearancePreferences(this)
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(SupabaseProvider.client)
    }
}
