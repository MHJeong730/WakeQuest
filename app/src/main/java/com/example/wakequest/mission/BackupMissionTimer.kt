package com.example.wakequest.mission

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.example.wakequest.ui.BackupMissionExecutionActivity

object BackupMissionTimer {

    private val handler = Handler(Looper.getMainLooper())
    private var currentAlarmId: Int? = null
    private var timerRunnable: Runnable? = null

    fun start(context: Context, alarmId: Int, delayMinutes: Int) {
        if (currentAlarmId == alarmId && timerRunnable != null) {
            return
        }

        cancel()

        currentAlarmId = alarmId
        val delayMs = delayMinutes * 60 * 1000L

        val runnable = Runnable {
            val intent = Intent(context.applicationContext, BackupMissionExecutionActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.applicationContext.startActivity(intent)
            cancel()
        }

        timerRunnable = runnable
        handler.postDelayed(runnable, delayMs)
    }

    fun cancel() {
        timerRunnable?.let { handler.removeCallbacks(it) }
        timerRunnable = null
        currentAlarmId = null
    }
}
