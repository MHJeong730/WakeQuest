package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivityMissionSettingsBinding
import com.example.wakequest.mission.MissionCatalog
import com.example.wakequest.mission.MissionHost
import com.example.wakequest.mission.MissionType
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

/** 미션 목표 값과 감도를 고르고, 저장 전에 실제 미션 화면으로 시험해 볼 수 있는 공용 설정 화면. */
class MissionSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMissionSettingsBinding
    private lateinit var type: MissionType
    private var target = 0
    private var level = 1

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchTest()
        else Toast.makeText(this, R.string.msg_activity_permission_needed, Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMissionSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        type = MissionCatalog.from(intent.getStringExtra(EXTRA_MISSION_ID))
        val storedTarget = savedInstanceState?.getInt(KEY_TARGET) ?: intent.getIntExtra(MissionHost.EXTRA_TARGET, 0)
        target = MissionCatalog.effectiveTarget(type, storedTarget)
        if (target !in type.targetOptions) target = type.defaultTarget
        level = savedInstanceState?.getInt(KEY_LEVEL) ?: intent.getIntExtra(MissionHost.EXTRA_LEVEL, 1)

        binding.btnBack.setOnClickListener { finish() }
        binding.textTitle.text = getString(R.string.mission_settings_title, getString(type.titleRes))
        binding.textSubtitle.setText(type.subtitleRes)
        binding.textHint.setText(hintFor(type))

        bindChips(
            binding.chipGroupTarget,
            type.targetOptions.map { it to getString(type.targetFormatRes, it) },
            target
        ) {
            target = it
            renderSummary()
        }

        binding.textLevelTitle.isVisible = type.usesLevel
        binding.chipGroupLevel.isVisible = type.usesLevel
        if (type.usesLevel) {
            bindChips(
                binding.chipGroupLevel,
                listOf(
                    0 to getString(R.string.level_low),
                    1 to getString(R.string.level_medium),
                    2 to getString(R.string.level_high)
                ),
                level
            ) { level = it }
        }

        renderSummary()
        binding.btnTestMission.setOnClickListener { startTest() }
        binding.btnSaveMission.setOnClickListener { save() }
    }

    private fun renderSummary() {
        binding.textSummary.text = getString(type.targetFormatRes, target)
    }

    /** 선택지 칩을 만들고, 고른 값을 onSelect로 알려 준다 (하나만 선택). */
    private fun bindChips(
        group: ChipGroup,
        options: List<Pair<Int, String>>,
        selected: Int,
        onSelect: (Int) -> Unit
    ) {
        group.removeAllViews()
        val valueById = mutableMapOf<Int, Int>()
        var selectedId = View.NO_ID
        options.forEach { (value, label) ->
            val chip = layoutInflater.inflate(R.layout.item_mission_option_chip, group, false) as Chip
            chip.id = View.generateViewId()
            chip.text = label
            valueById[chip.id] = value
            if (value == selected) selectedId = chip.id
            group.addView(chip)
        }
        if (selectedId != View.NO_ID) group.check(selectedId)
        group.setOnCheckedStateChangeListener { _, checkedIds ->
            checkedIds.firstOrNull()?.let { id -> valueById[id]?.let(onSelect) }
        }
    }

    @StringRes
    private fun hintFor(type: MissionType): Int = when (type) {
        MissionType.WALK -> R.string.hint_walk
        MissionType.LIGHT -> R.string.hint_light
        MissionType.FLIP -> R.string.hint_flip
        else -> R.string.hint_shake
    }

    private fun startTest() {
        if (!MissionCatalog.hasSensors(this, type)) {
            Toast.makeText(this, R.string.mission_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        val permission = type.runtimePermission
        if (permission != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(permission)
            return
        }
        launchTest()
    }

    private fun launchTest() {
        startActivity(MissionHost.intentFor(this, type, target, level, testMode = true))
    }

    private fun save() {
        setResult(
            Activity.RESULT_OK,
            Intent()
                .putExtra(EXTRA_MISSION_ID, type.id)
                .putExtra(MissionHost.EXTRA_TARGET, target)
                .putExtra(MissionHost.EXTRA_LEVEL, level)
        )
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_TARGET, target)
        outState.putInt(KEY_LEVEL, level)
    }

    companion object {
        const val EXTRA_MISSION_ID = "EXTRA_MISSION_ID"
        private const val KEY_TARGET = "target"
        private const val KEY_LEVEL = "level"
    }
}
