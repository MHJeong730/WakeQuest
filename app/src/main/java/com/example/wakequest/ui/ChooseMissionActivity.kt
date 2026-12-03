package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivityChooseMissionBinding
import com.example.wakequest.mission.MissionCatalog
import com.example.wakequest.mission.MissionType

class ChooseMissionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChooseMissionBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChooseMissionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        bindMission(binding.itemShakeMission, MissionType.SHAKE)
        bindMission(binding.itemWalkMission, MissionType.WALK)
        bindMission(binding.itemLightMission, MissionType.LIGHT)
        bindMission(binding.itemFlipMission, MissionType.FLIP)
    }

    /** 센서가 없는 미션은 흐리게 표시하고 선택하지 못하게 한다. */
    private fun bindMission(item: View, type: MissionType) {
        val available = MissionCatalog.hasSensors(this, type)
        item.alpha = if (available) 1f else 0.4f
        item.setOnClickListener {
            if (available) {
                returnSelectedMission(type.id, getString(type.titleRes))
            } else {
                Toast.makeText(this, R.string.mission_unavailable, Toast.LENGTH_SHORT).show()
            }
        }

        binding.itemScanMission.setOnClickListener {
            returnSelectedMission("SCAN", "Scan a code")
        }
    }

    private fun returnSelectedMission(missionId: String, missionName: String) {
        val resultIntent = Intent()
        resultIntent.putExtra("EXTRA_MISSION_ID", missionId)
        resultIntent.putExtra("EXTRA_MISSION_NAME", missionName)
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }
}
