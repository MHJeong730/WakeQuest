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

/** 미션 ID와 표시 이름·실행 화면·필요 센서/권한을 한곳에서 관리한다. 화면 문구로 미션을 구분하지 않는다. */
enum class MissionType(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val activityClass: Class<out Activity>,
    val requiredSensors: List<Int>,
    val runtimePermission: String? = null
) {
    SHAKE(
        "SHAKE", R.string.mission_shake, R.string.mission_shake_sub,
        ShakeMissionExecutionActivity::class.java,
        listOf(Sensor.TYPE_ACCELEROMETER)
    ),
    WALK(
        "WALK", R.string.mission_walk, R.string.mission_walk_sub,
        WalkMissionExecutionActivity::class.java,
        listOf(Sensor.TYPE_STEP_COUNTER),
        runtimePermission = Manifest.permission.ACTIVITY_RECOGNITION
    ),
    LIGHT(
        "LIGHT", R.string.mission_light, R.string.mission_light_sub,
        LightMissionExecutionActivity::class.java,
        listOf(Sensor.TYPE_LIGHT)
    ),
    FLIP(
        "FLIP", R.string.mission_flip, R.string.mission_flip_sub,
        FlipMissionExecutionActivity::class.java,
        listOf(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_PROXIMITY)
    ),
    MATH(
        "MATH", R.string.mission_math, R.string.mission_math_sub,
        MathMissionActivity::class.java,
        emptyList()
    ),
    SCAN(
        "SCAN", R.string.mission_scan, R.string.mission_scan_sub,
        ScanMissionExecutionActivity::class.java,
        emptyList()
    )
}

object MissionCatalog {

    /** 알 수 없는 ID나 옛 기록의 "Shake" 같은 값도 대소문자 무시로 찾는다. 없으면 SHAKE. */
    fun from(id: String?): MissionType =
        MissionType.entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MissionType.SHAKE

    fun displayName(context: Context, id: String?): String = context.getString(from(id).titleRes)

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
