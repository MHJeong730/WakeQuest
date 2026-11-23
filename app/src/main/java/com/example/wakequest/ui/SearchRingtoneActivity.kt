package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.wakequest.api.RetrofitClient
import com.example.wakequest.api.Track
import com.example.wakequest.databinding.ActivitySearchRingtoneBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SearchRingtoneActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchRingtoneBinding
    private lateinit var adapter: TrackAdapter
    private var exoPlayer: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchRingtoneBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.btnSave.setOnClickListener {
            adapter.selectedTrackId?.let { trackId ->
                val track = adapter.getTrackById(trackId)
                if (track != null) {
                    returnSelectedTrack(track)
                }
            } ?: run {
                Toast.makeText(this, "Please select a ringtone first", Toast.LENGTH_SHORT).show()
            }
        }

        setupRecyclerView()
        setupSearch()
        initializePlayer()
    }

    private fun setupRecyclerView() {
        adapter = TrackAdapter(
            onTrackPlayToggle = { track -> onTrackPlayToggle(track) },
            onTrackSelect = { track -> onTrackSelected(track) }
        )
        binding.recyclerViewTracks.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewTracks.adapter = adapter
    }

    private fun setupSearch() {
        binding.inputSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val query = binding.inputSearch.text.toString().trim()
                if (query.isNotEmpty()) {
                    searchSongs(query)
                }
                true
            } else {
                false
            }
        }
    }

    private fun searchSongs(query: String) {
        binding.progressBar.visibility = View.VISIBLE
        
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val response = RetrofitClient.instance.searchTracks(term = query)
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    val validTracks = response.results.filter { it.previewUrl != null }
                    adapter.submitList(validTracks)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this@SearchRingtoneActivity, "Search failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun onTrackPlayToggle(track: Track) {
        if (adapter.playingTrackId == track.trackId) {
            exoPlayer?.pause()
            adapter.setPlayingTrack(null)
            return
        }

        track.previewUrl?.let { url ->
            playAudio(url)
            adapter.setPlayingTrack(track.trackId)
        }
    }
    
    private fun onTrackSelected(track: Track) {
        adapter.setSelectedTrack(track.trackId)
    }

    private fun playAudio(url: String) {
        exoPlayer?.apply {
            setMediaItem(MediaItem.fromUri(url))
            prepare()
            play()
        }
    }

    private fun returnSelectedTrack(track: Track) {
        val resultIntent = Intent()
        resultIntent.putExtra("EXTRA_RINGTONE_NAME", "${track.trackName} - ${track.artistName}")
        resultIntent.putExtra("EXTRA_RINGTONE_URL", track.previewUrl)
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }

    private fun initializePlayer() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .build()
    }

    override fun onStop() {
        super.onStop()
        exoPlayer?.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        exoPlayer?.release()
        exoPlayer = null
    }
}