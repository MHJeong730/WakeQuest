package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivityChooseMissionBinding
import com.example.wakequest.mission.MissionCatalog
import com.example.wakequest.mission.MissionHost
import com.example.wakequest.mission.MissionType

/** 미션 선택 → 미션 설정(목표·감도·테스트) → 새 알람 화면으로 결과 전달. */
class ChooseMissionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChooseMissionBinding
    private var currentMissionId: String? = null
    private var currentTarget = 0
    private var currentLevel = 1

    private val settingsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val data = result.data ?: return@registerForActivityResult
        val missionId = data.getStringExtra(MissionSettingsActivity.EXTRA_MISSION_ID)
            ?: return@registerForActivityResult
        setResult(
            Activity.RESULT_OK,
            Intent()
                .putExtra(EXTRA_MISSION_ID, missionId)
                .putExtra(EXTRA_MISSION_NAME, MissionCatalog.displayName(this, missionId))
                .putExtra(MissionHost.EXTRA_TARGET, data.getIntExtra(MissionHost.EXTRA_TARGET, 0))
                .putExtra(MissionHost.EXTRA_LEVEL, data.getIntExtra(MissionHost.EXTRA_LEVEL, 1))
        )
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChooseMissionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        currentMissionId = intent.getStringExtra(EXTRA_MISSION_ID)
        currentTarget = intent.getIntExtra(MissionHost.EXTRA_TARGET, 0)
        currentLevel = intent.getIntExtra(MissionHost.EXTRA_LEVEL, 1)

        binding.btnBack.setOnClickListener { finish() }

        bindMission(binding.itemShakeMission, MissionType.SHAKE)
        bindMission(binding.itemWalkMission, MissionType.WALK)
        bindMission(binding.itemLightMission, MissionType.LIGHT)
        bindMission(binding.itemFlipMission, MissionType.FLIP)

        binding.itemScanMission.setOnClickListener {
            val resultIntent = Intent()
                .putExtra(EXTRA_MISSION_ID, MissionType.SCAN.id)
                .putExtra(EXTRA_MISSION_NAME, MissionCatalog.displayName(this, MissionType.SCAN.id))
            setResult(Activity.RESULT_OK, resultIntent)
            finish()
        }
    }

    /** 센서가 없는 미션은 흐리게 표시하고 선택하지 못하게 한다. */
    private fun bindMission(item: View, type: MissionType) {
        val available = MissionCatalog.hasSensors(this, type)
        item.alpha = if (available) 1f else 0.4f
        item.setOnClickListener {
            if (available) {
                openSettings(type)
            } else {
                Toast.makeText(this, R.string.mission_unavailable, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** 같은 미션을 다시 고르면 지금 값으로, 다른 미션이면 기본값으로 설정 화면을 연다. */
    private fun openSettings(type: MissionType) {
        val same = type.id == currentMissionId
        settingsLauncher.launch(
            Intent(this, MissionSettingsActivity::class.java)
                .putExtra(MissionSettingsActivity.EXTRA_MISSION_ID, type.id)
                .putExtra(MissionHost.EXTRA_TARGET, if (same) currentTarget else 0)
                .putExtra(MissionHost.EXTRA_LEVEL, if (same) currentLevel else 1)
        )
    }

    companion object {
        const val EXTRA_MISSION_ID = "EXTRA_MISSION_ID"
        const val EXTRA_MISSION_NAME = "EXTRA_MISSION_NAME"
    }
}
