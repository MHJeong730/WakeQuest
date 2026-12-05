package com.example.wakequest.mission

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import android.widget.Toast
import com.example.wakequest.R
import com.example.wakequest.ring.RingSession
import com.example.wakequest.ui.SuccessActivity

/** 미션 실행 화면들이 공통으로 쓰는 것: 설정값 전달, 테스트 모드, 성공 처리, 볼륨 키 차단. */
object MissionHost {
    const val EXTRA_TARGET = "EXTRA_MISSION_TARGET"
    const val EXTRA_LEVEL = "EXTRA_MISSION_LEVEL"
    const val EXTRA_TEST_MODE = "EXTRA_MISSION_TEST_MODE"

    fun intentFor(
        context: Context,
        type: MissionType,
        target: Int,
        level: Int,
        testMode: Boolean = false
    ): Intent = Intent(context, type.activityClass)
        .putExtra(EXTRA_TARGET, target)
        .putExtra(EXTRA_LEVEL, level)
        .putExtra(EXTRA_TEST_MODE, testMode)

    fun target(activity: Activity, type: MissionType): Int =
        MissionCatalog.effectiveTarget(type, activity.intent.getIntExtra(EXTRA_TARGET, 0))

    fun level(activity: Activity): Int = activity.intent.getIntExtra(EXTRA_LEVEL, 1)

    fun isTestMode(activity: Activity): Boolean = activity.intent.getBooleanExtra(EXTRA_TEST_MODE, false)

    /** 미션 성공: 테스트면 안내 후 닫고, 실제 알람이면 성공 화면으로 간다. */
    fun complete(activity: Activity, type: MissionType) {
        if (isTestMode(activity)) {
            Toast.makeText(activity, R.string.mission_test_passed, Toast.LENGTH_SHORT).show()
        } else {
            activity.startActivity(
                Intent(activity, SuccessActivity::class.java)
                    .putExtra(SuccessActivity.EXTRA_COMPLETED_MISSION, type.id)
            )
        }
        activity.finish()
    }

    /** 알람이 울리는 중에는 볼륨 키를 무시한다. true면 키를 소비한 것. */
    fun consumeVolumeKey(activity: Activity, keyCode: Int): Boolean {
        if (isTestMode(activity) || !RingSession.state.value.active) return false
        return keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_MUTE
    }
}
