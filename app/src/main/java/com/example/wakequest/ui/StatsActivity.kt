package com.example.wakequest.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.MainActivity
import com.example.wakequest.R
import com.example.wakequest.data.StatsRepository
import com.example.wakequest.databinding.ActivityStatsBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class StatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        binding.btnShare.setOnClickListener {
            shareStatsImage()
        }

        // Setup Bottom Navigation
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
        lifecycleScope.launch(Dispatchers.IO) {
            val summary = StatsRepository(applicationContext).getStatsSummary()
            withContext(Dispatchers.Main) {
                binding.textStreakCount.text = "${summary.streakCount} Days 🔥"
                binding.textTotalWakeups.text = summary.totalWakeups.toString()
                binding.textFavMission.text = summary.favoriteMission
                binding.textAvgTime.text = summary.avgTime
                binding.textSnoozeRate.text = summary.snoozeRate
            }
        }
    }

    private fun shareStatsImage() {
        // Create a bitmap from the ScrollView containing stats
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

        // Save bitmap to cache directory
        try {
            val cachePath = File(cacheDir, "images")
            cachePath.mkdirs()
            val file = File(cachePath, "wakequest_stats.png")
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()

            // Get URI using FileProvider
            val contentUri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)

            // Create share intent
            val shareText = "🔥 WakeQuest Stats: ${binding.textStreakCount.text} | Total Wakeups: ${binding.textTotalWakeups.text} #WakeQuest"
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
}