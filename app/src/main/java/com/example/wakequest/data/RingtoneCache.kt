package com.example.wakequest.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** iTunes 미리듣기 링톤을 기기에 저장해 두어, 알람 시각에 네트워크가 없어도 재생할 수 있게 한다. */
object RingtoneCache {
    private const val TAG = "RingtoneCache"

    private fun directory(context: Context): File =
        File(context.filesDir, "ringtones").apply { mkdirs() }

    fun fileFor(context: Context, syncId: String): File = File(directory(context), "$syncId.m4a")

    /** alarm.alarmId는 DB에 저장된 실제 ID여야 한다. 이미 받아 둔 파일이 있으면 아무것도 하지 않는다. */
    suspend fun ensureCached(context: Context, ownerUid: String?, alarm: Alarm) {
        val url = alarm.ringtoneUrl ?: return
        val current = alarm.ringtoneLocalPath?.let { File(it) }
        if (current != null && current.exists() && current.length() > 0) return

        withContext<Unit>(Dispatchers.IO) {
            val target = fileFor(context, alarm.syncId)
            val partial = File(target.parentFile, "${target.name}.part")
            try {
                val connection = URL(url).openConnection() as HttpURLConnection
                connection.connectTimeout = 10_000
                connection.readTimeout = 20_000
                try {
                    if (connection.responseCode !in 200..299) {
                        Log.w(TAG, "Download failed: HTTP ${connection.responseCode}")
                        return@withContext
                    }
                    connection.inputStream.use { input ->
                        partial.outputStream().use { output -> input.copyTo(output) }
                    }
                } finally {
                    connection.disconnect()
                }
                if (target.exists()) target.delete()
                if (!partial.renameTo(target)) {
                    Log.w(TAG, "Rename failed for ${target.name}")
                    return@withContext
                }
                AppDatabase.getDatabase(context, ownerUid).alarmDao()
                    .updateRingtoneLocalPath(alarm.alarmId, target.absolutePath)
                Log.d(TAG, "Cached ringtone for alarm ${alarm.alarmId}")
            } catch (e: Exception) {
                Log.w(TAG, "Ringtone download failed: ${e.message}", e)
                partial.delete()
            }
        }
    }

    /** 해당 소유자의 알람 중 아직 받지 않은 링톤을 모두 받는다. */
    suspend fun prefetchAll(context: Context, ownerUid: String?) {
        AppDatabase.getDatabase(context, ownerUid).alarmDao().getAllAlarm()
            .filter { it.ringtoneUrl != null }
            .forEach { ensureCached(context, ownerUid, it) }
    }

    fun deleteFile(path: String?) {
        if (path != null) File(path).delete()
    }

    fun deleteFor(context: Context, alarm: Alarm) {
        deleteFile(alarm.ringtoneLocalPath)
        fileFor(context, alarm.syncId).delete()
    }
}
