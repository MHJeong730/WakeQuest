package com.example.wakequest

import android.content.Context
import com.example.wakequest.data.SettingsRepository
import com.example.wakequest.ring.AlarmRingService
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 로그인/로그아웃 때 해야 하는 예약 정리와 설정 동기화를 한곳에 모은다. */
object AuthSession {

    /** 로그인 직후: 게스트 알람 예약 해제 + 계정 설정 동기화. 반환 후 호출자가 메인 스레드에서 테마를 적용한다. */
    suspend fun onSignedIn(context: Context) {
        val app = context.applicationContext
        withContext(Dispatchers.IO) {
            AlarmScheduler(app).cancelAll(null)
            SettingsRepository(app).syncCloudSettings()
        }
    }

    /** 로그아웃: 계정 알람 예약 해제 → 로그아웃 → 게스트 알람 재예약. */
    suspend fun signOut(context: Context, uid: String) {
        val app = context.applicationContext
        withContext(Dispatchers.IO) { AlarmScheduler(app).cancelAll(uid) }
        AlarmRingService.stopForOwner(app, uid)   // 그 계정의 알람이 울리고 있으면 끈다
        FirebaseAuth.getInstance().signOut()
        withContext(Dispatchers.IO) { AlarmScheduler(app).rescheduleAll(null) }
    }
}
