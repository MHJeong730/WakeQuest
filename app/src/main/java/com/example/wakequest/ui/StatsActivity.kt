package com.example.wakequest.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.MainActivity
import com.example.wakequest.R
import com.example.wakequest.data.MissionCount
import com.example.wakequest.data.StatsRepository
import com.example.wakequest.data.StatsSnapshot
import com.example.wakequest.databinding.ActivityStatsBinding
import com.example.wakequest.databinding.ItemStatsMissionRowBinding
import com.example.wakequest.mission.MissionCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class StatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnShare.setOnClickListener { shareStatsImage() }

        binding.bottomNavigation.selectedItemId = R.id.nav_stats
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_alarms -> {
                    startActivity(Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    finish()
                    true
                }
                R.id.nav_stats -> true
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadStatsData()
    }

    private fun loadStatsData() {
        lifecycleScope.launch {
            val stats = withContext(Dispatchers.IO) { StatsRepository(applicationContext).getStatsSummary() }
            render(stats)
        }
    }

    private fun render(stats: StatsSnapshot) {
        binding.textStreakCount.text =
            resources.getQuantityString(R.plurals.stats_streak_days, stats.streakDays, stats.streakDays)
        binding.textTotalWakeups.text = stats.totalWakeups.toString()
        binding.textFavMission.text = stats.favoriteMissionId
            ?.let { MissionCatalog.displayName(this, it) }
            ?: getString(R.string.stats_none)
        binding.textAvgTime.text = stats.averageWakeMinuteOfDay
            ?.let { LocalTime.of(it / 60, it % 60).format(AVG_TIME_FORMAT) }
            ?: getString(R.string.stats_none)
        binding.textAvgMissionTime.text = stats.averageMissionSeconds
            ?.let { formatSeconds(it) }
            ?: getString(R.string.stats_none)
        binding.textSnoozeRate.text = getString(R.string.stats_percent, stats.snoozeRatePercent)
        renderWeek(stats.activeDaysThisWeek)
        renderMissionTimeChart(stats)
        renderMissionsByType(stats.missionsByType)
    }

    private fun renderWeek(activeDays: Set<DayOfWeek>) {
        val chips: List<Pair<TextView, DayOfWeek>> = listOf(
            binding.chipMon to DayOfWeek.MONDAY,
            binding.chipTue to DayOfWeek.TUESDAY,
            binding.chipWed to DayOfWeek.WEDNESDAY,
            binding.chipThu to DayOfWeek.THURSDAY,
            binding.chipFri to DayOfWeek.FRIDAY,
            binding.chipSat to DayOfWeek.SATURDAY,
            binding.chipSun to DayOfWeek.SUNDAY
        )
        chips.forEach { (chip, day) ->
            val active = day in activeDays
            // styles.xml의 DayChip.Active / DayChip.Inactive와 같은 색
            chip.backgroundTintList = ColorStateList.valueOf(
                getColor(if (active) R.color.wakequest_orange else R.color.chip_inactive_bg)
            )
            chip.setTextColor(getColor(if (active) R.color.white else R.color.text_secondary))
        }
    }

    private fun renderMissionTimeChart(stats: StatsSnapshot) {
        val days = stats.dailyMissionSeconds
        binding.chartMissionTime.setData(
            values = days.map { it.seconds },
            labels = days.map { it.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) },
            formatValue = { formatSeconds(it) }
        )
    }

    private fun renderMissionsByType(counts: List<MissionCount>) {
        val container = binding.layoutMissionsByType
        container.removeAllViews()
        binding.textMissionsEmpty.isVisible = counts.isEmpty()
        val max = counts.maxOfOrNull { it.count } ?: return
        counts.forEach { item ->
            val row = ItemStatsMissionRowBinding.inflate(layoutInflater, container, true)
            row.textMissionName.text = MissionCatalog.displayName(this, item.missionId)
            row.textMissionCount.text = item.count.toString()
            row.progressMission.max = max
            row.progressMission.progress = item.count
        }
    }

    private fun formatSeconds(seconds: Int): String =
        String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)

    /** 스크롤 위치·화면 높이와 상관없이 스탯 내용 전체를 한 장으로 그린다. */
    private fun shareStatsImage() {
        val content = binding.statsContentLayout
        if (content.width == 0 || content.height == 0) return
        val margin = binding.scrollViewStats.paddingTop   // 화면과 같은 여백(16dp)
        val bitmap = Bitmap.createBitmap(
            content.width + margin * 2,
            content.height + margin * 2,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        canvas.drawColor(getColor(R.color.background_light))
        canvas.translate(margin.toFloat(), margin.toFloat())
        content.draw(canvas)

        try {
            val cachePath = File(cacheDir, "images")
            cachePath.mkdirs()
            val file = File(cachePath, "wakequest_stats.png")
            FileOutputStream(file).use { stream -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream) }

            val contentUri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val shareText = "🔥 WakeQuest Stats: ${binding.textStreakCount.text} | " +
                "Total Wakeups: ${binding.textTotalWakeups.text} #WakeQuest"
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Share your WakeQuest Stats"))
        } catch (e: Exception) {
            Log.e("StatsActivity", "Failed to share stats image: ${e.message}", e)
            Toast.makeText(this, "Failed to share stats", Toast.LENGTH_SHORT).show()
        } finally {
            bitmap.recycle()
        }
    }

    companion object {
        private val AVG_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    }
}
