package com.example.wakequest

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * 화면이 닫히거나 재생성돼도 끝까지 실행돼야 하는 짧은 백그라운드 작업(클라우드 쓰기, 링톤 다운로드)용 스코프.
 */
object AppScope {
    val io: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Firestore 쓰기는 오프라인이면 서버 응답을 무한히 기다린다. 이 시간이 지나면 기다리지 않고 넘어간다.
     * (쓰기 자체는 Firestore 로컬 큐에 남아 온라인이 되면 전송된다.)
     */
    const val CLOUD_TIMEOUT_MS = 5_000L
}
