package com.example.wakequest.ui

import androidx.lifecycle.ViewModel
import kotlin.random.Random

/** 백업 미션의 문제와 진행 상황 (화면 회전에도 유지). */
class MathMissionViewModel : ViewModel() {

    data class Problem(val left: Int, val right: Int) {
        val answer: Int get() = left + right
    }

    val problems: List<Problem> = List(TOTAL) { Problem(Random.nextInt(10, 100), Random.nextInt(10, 100)) }

    var solvedCount: Int = 0
        private set

    val isComplete: Boolean get() = solvedCount >= TOTAL
    val current: Problem get() = problems[solvedCount.coerceAtMost(TOTAL - 1)]

    /** 정답이면 다음 문제로 넘어가고 true. */
    fun submit(answer: Int?): Boolean {
        if (isComplete || answer != current.answer) return false
        solvedCount++
        return true
    }

    companion object {
        const val TOTAL = 3
    }
}
