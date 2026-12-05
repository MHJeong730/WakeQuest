package com.example.wakequest.ui

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivityMathMissionBinding
import com.example.wakequest.mission.MissionHost
import com.example.wakequest.mission.MissionType

/** 백업 미션: 두 자리 수 덧셈 3문제. 센서 미션을 할 수 없거나 설정한 시간이 지나면 사용한다. */
class MathMissionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMathMissionBinding
    private val viewModel: MathMissionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        turnOnScreenAndShowOnLock()
        binding = ActivityMathMissionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnCheck.setOnClickListener { checkAnswer() }
        binding.inputAnswer.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                checkAnswer()
                true
            } else {
                false
            }
        }
        render()
    }

    private fun checkAnswer() {
        val answer = binding.inputAnswer.text?.toString()?.trim()?.toIntOrNull()
        if (!viewModel.submit(answer)) {
            binding.layoutAnswer.error = getString(R.string.math_wrong)
            return
        }
        binding.layoutAnswer.error = null
        binding.inputAnswer.text?.clear()
        if (viewModel.isComplete) {
            startActivity(
                Intent(this, SuccessActivity::class.java)
                    .putExtra(SuccessActivity.EXTRA_COMPLETED_MISSION, MissionType.MATH.id)
            )
            finish()
        } else {
            render()
        }
    }

    private fun render() {
        val problem = viewModel.current
        binding.textProblem.text = getString(R.string.math_problem, problem.left, problem.right)
        binding.textProgress.text = getString(
            R.string.math_progress, viewModel.solvedCount + 1, MathMissionViewModel.TOTAL
        )
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean =
        MissionHost.consumeVolumeKey(this, keyCode) || super.onKeyDown(keyCode, event)
}
