package com.example.wakequest

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

/** 알람·미션에 필요한 권한 상태를 한곳에서 확인한다. */
object AlarmPermissions {

    fun exactAlarms(context: Context): Boolean = AlarmScheduler(context).canScheduleExact()

    fun notifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            granted(context, Manifest.permission.POST_NOTIFICATIONS)

    fun fullScreen(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    /** 쓰는 중에 울림 화면을 알림 대신 바로 띄우는 데 필요 */
    fun overlay(context: Context): Boolean = Settings.canDrawOverlays(context)

    /** 걷기 미션 */
    fun activityRecognition(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            granted(context, Manifest.permission.ACTIVITY_RECOGNITION)

    /** 없으면 알람이 안 울리거나 화면이 안 뜨는 권한 */
    fun criticalMissing(context: Context): Boolean =
        !exactAlarms(context) || !notifications(context) || !fullScreen(context)

    private fun granted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
