package com.example.wakequest.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.databinding.ActivityBackupMissionExecutionBinding
import kotlin.random.Random

class BackupMissionExecutionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBackupMissionExecutionBinding

    private var num1: Int = 0
    private var num2: Int = 0

    companion object {
        private const val KEY_NUM1 = "KEY_NUM1"
        private const val KEY_NUM2 = "KEY_NUM2"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBackupMissionExecutionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState != null) {
            num1 = savedInstanceState.getInt(KEY_NUM1, 10)
            num2 = savedInstanceState.getInt(KEY_NUM2, 10)
        } else {
            generateNewProblem()
        }

        updateProblemUI()

        binding.btnCheck.setOnClickListener {
            checkAnswer()
        }
    }

    private fun generateNewProblem() {
        num1 = Random.nextInt(10, 100) // 2-digit number (10..99)
        num2 = Random.nextInt(10, 100) // 2-digit number (10..99)
    }

    private fun updateProblemUI() {
        binding.textProblem.text = "$num1 + $num2 = ?"
    }

    private fun checkAnswer() {
        val userInput = binding.editAnswer.text.toString().trim()
        if (userInput.isEmpty()) return

        val userAns = userInput.toIntOrNull()
        val correctAnswer = num1 + num2

        if (userAns == correctAnswer) {
            val intent = Intent(this, SuccessActivity::class.java)
            startActivity(intent)
            finish()
        } else {
            binding.textFeedback.visibility = View.VISIBLE
            binding.textFeedback.text = "Not quite. Try this one."
            generateNewProblem()
            updateProblemUI()
            binding.editAnswer.setText("")
            binding.editAnswer.requestFocus()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_NUM1, num1)
        outState.putInt(KEY_NUM2, num2)
    }
}
