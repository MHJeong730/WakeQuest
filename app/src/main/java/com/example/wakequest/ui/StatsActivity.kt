package com.example.wakequest.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.MainActivity
import com.example.wakequest.R
import com.example.wakequest.data.StatsRepository
import com.example.wakequest.data.StatsSnapshot
import com.example.wakequest.databinding.ActivityStatsBinding
import com.example.wakequest.mission.MissionCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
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
        binding.textSnoozeRate.text = getString(R.string.stats_percent, stats.snoozeRatePercent)
        renderWeek(stats.activeDaysThisWeek)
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

    private fun shareStatsImage() {
        val view = binding.scrollViewStats
        val bitmap = Bitmap.createBitmap(view.width, view.getChildAt(0).height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bg = view.background
        if (bg != null) {
            bg.draw(canvas)
        } else {
            canvas.drawColor(getColor(R.color.background_light))
        }
        view.draw(canvas)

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
            android.util.Log.e("StatsActivity", "Failed to share stats image: ${e.message}", e)
            android.widget.Toast.makeText(this, "Failed to share stats", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private val AVG_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    }
}
