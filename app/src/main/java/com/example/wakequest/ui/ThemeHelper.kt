package com.example.wakequest.ui

import androidx.appcompat.app.AppCompatDelegate

/**
 * 테마 적용은 반드시 메인 스레드에서 이 함수로만 한다.
 * 현재 모드와 같으면 아무것도 하지 않아 불필요한 화면 재생성이 생기지 않는다.
 */
object ThemeHelper {
    fun apply(isDark: Boolean) {
        val mode = if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        if (AppCompatDelegate.getDefaultNightMode() != mode) {
            AppCompatDelegate.setDefaultNightMode(mode)
        }
    }
}
