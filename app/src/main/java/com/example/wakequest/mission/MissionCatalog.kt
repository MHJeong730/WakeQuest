package com.example.wakequest.mission

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.example.wakequest.R
import com.example.wakequest.ui.FlipMissionExecutionActivity
import com.example.wakequest.ui.LightMissionExecutionActivity
import com.example.wakequest.ui.MathMissionActivity
import com.example.wakequest.ui.ScanMissionExecutionActivity
import com.example.wakequest.ui.ShakeMissionExecutionActivity
import com.example.wakequest.ui.WalkMissionExecutionActivity

/** 미션 ID와 표시 이름·실행 화면·필요 센서/권한·설정 선택지를 한곳에서 관리한다. */
enum class MissionType(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val activityClass: Class<out Activity>,
    val requiredSensors: List<Int>,
    val runtimePermission: String? = null,
    /** 목표 기본값 (흔들기 횟수 / 걸음 수 / lux / 엎어 둘 초 / 문제 수) */
    val defaultTarget: Int,
    /** 설정 화면에서 고를 수 있는 목표 값 */
    val targetOptions: List<Int>,
    /** 목표 값 표시 형식 (예: "%1$d shakes") */
    @StringRes val targetFormatRes: Int,
    /** 감도(Low/Medium/High)를 쓰는 미션인가 */
    val usesLevel: Boolean = false
) {
    SHAKE(
        "SHAKE", R.string.mission_shake, R.string.mission_shake_sub,
        ShakeMissionExecutionActivity::class.java,
        listOf(Sensor.TYPE_ACCELEROMETER),
        defaultTarget = 10, targetOptions = listOf(5, 10, 15, 20, 30),
        targetFormatRes = R.string.target_shakes, usesLevel = true
    ),
    WALK(
        "WALK", R.string.mission_walk, R.string.mission_walk_sub,
        WalkMissionExecutionActivity::class.java,
        listOf(Sensor.TYPE_STEP_COUNTER),
        runtimePermission = Manifest.permission.ACTIVITY_RECOGNITION,
        defaultTarget = 50, targetOptions = listOf(10, 20, 30, 50, 100),
        targetFormatRes = R.string.target_steps
    ),
    LIGHT(
        "LIGHT", R.string.mission_light, R.string.mission_light_sub,
        LightMissionExecutionActivity::class.java,
        listOf(Sensor.TYPE_LIGHT),
        defaultTarget = 100, targetOptions = listOf(30, 50, 100, 200, 300),
        targetFormatRes = R.string.target_lux
    ),
    FLIP(
        "FLIP", R.string.mission_flip, R.string.mission_flip_sub,
        FlipMissionExecutionActivity::class.java,
        listOf(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_PROXIMITY),
        defaultTarget = 3, targetOptions = listOf(1, 3, 5, 10),
        targetFormatRes = R.string.target_flip_seconds
    ),
    /** 백업 미션: 선택 화면에는 없다 */
    MATH(
        "MATH", R.string.mission_math, R.string.mission_math_sub,
        MathMissionActivity::class.java,
        emptyList(),
        defaultTarget = 3, targetOptions = listOf(3),
        targetFormatRes = R.string.target_problems
    ),
    SCAN(
        "SCAN", R.string.mission_scan, R.string.mission_scan_sub,
        ScanMissionExecutionActivity::class.java,
        emptyList(),
        runtimePermission = Manifest.permission.CAMERA,
        defaultTarget = 1, targetOptions = listOf(1),
        targetFormatRes = R.string.target_scan
    )
}

object MissionCatalog {

    /** 알 수 없는 ID나 옛 기록의 "Shake" 같은 값도 대소문자 무시로 찾는다. 없으면 SHAKE. */
    fun from(id: String?): MissionType =
        MissionType.entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MissionType.SHAKE

    fun displayName(context: Context, id: String?): String = context.getString(from(id).titleRes)

    /** 저장된 목표 값이 0(=기본)이면 미션 기본값을 쓴다. */
    fun effectiveTarget(type: MissionType, stored: Int): Int = if (stored > 0) stored else type.defaultTarget

    fun targetLabel(context: Context, type: MissionType, stored: Int): String =
        context.getString(type.targetFormatRes, effectiveTarget(type, stored))

    /** 새 알람 화면·알람 카드용: "Shake phone · 10 shakes" */
    fun configLabel(context: Context, missionId: String?, storedTarget: Int): String {
        val type = from(missionId)
        return context.getString(
            R.string.mission_config_label,
            context.getString(type.titleRes),
            targetLabel(context, type, storedTarget)
        )
    }

    /** 이 기기에 필요한 센서가 모두 있는가 (미션 선택 화면용). */
    fun hasSensors(context: Context, type: MissionType): Boolean {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        return type.requiredSensors.all { sensorManager.getDefaultSensor(it) != null }
    }

    /** 지금 바로 실행할 수 있는가 (울림 시점용: 센서 + 런타임 권한). 안 되면 백업 미션으로 대체한다. */
    fun canRunNow(context: Context, type: MissionType): Boolean {
        if (!hasSensors(context, type)) return false
        val permission = type.runtimePermission ?: return true
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}
