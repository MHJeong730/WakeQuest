package com.example.wakequest.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.MainActivity
import com.example.wakequest.databinding.ActivitySuccessBinding
import com.example.wakequest.ring.AlarmRingService

class SuccessActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySuccessBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        turnOnScreenAndShowOnLock()
        binding = ActivitySuccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 미션 성공 → 울림 서비스가 소리를 끄고 정확한 미션·스누즈 횟수로 기록한다.
        // (회전 등으로 다시 만들어질 때는 보내지 않음. 울리는 알람이 없으면 아무것도 기록하지 않음.)
        if (savedInstanceState == null) {
            AlarmRingService.complete(this, intent.getStringExtra(EXTRA_COMPLETED_MISSION))
        }

        binding.btnDone.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    companion object {
        const val EXTRA_COMPLETED_MISSION = "EXTRA_COMPLETED_MISSION"
    }
}
