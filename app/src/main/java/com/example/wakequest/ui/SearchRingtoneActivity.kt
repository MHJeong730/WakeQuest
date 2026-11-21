package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.wakequest.R
import com.example.wakequest.api.RetrofitClient
import com.example.wakequest.api.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SearchRingtoneActivity : AppCompatActivity() {

    private lateinit var inputSearch: EditText
    private lateinit var progressBar: ProgressBar
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: TrackAdapter
    private var exoPlayer: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search_ringtone)

        inputSearch = findViewById(R.id.inputSearch)
        progressBar = findViewById(R.id.progressBar)
        recyclerView = findViewById(R.id.recyclerViewTracks)

        val btnBack = findViewById<ImageView>(R.id.btnBack)
        btnBack.setOnClickListener { finish() }

        val btnSave = findViewById<TextView>(R.id.btnSave)
        btnSave.setOnClickListener {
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
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun setupSearch() {
        inputSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val query = inputSearch.text.toString().trim()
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
        progressBar.visibility = View.VISIBLE
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Call iTunes API
                val response = RetrofitClient.instance.searchTracks(term = query)
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    // Filter out tracks without audio preview
                    val validTracks = response.results.filter { it.previewUrl != null }
                    adapter.submitList(validTracks)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    Toast.makeText(this@SearchRingtoneActivity, "Search failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun onTrackPlayToggle(track: Track) {
        // Toggle play/pause if clicking the same track
        if (adapter.playingTrackId == track.trackId) {
            exoPlayer?.pause()
            adapter.setPlayingTrack(null)
            return
        }

        // Play new track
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
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    private fun initializePlayer() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_ALARM)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true) // `true` ensures Audio Focus is managed automatically
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        exoPlayer?.release()
        exoPlayer = null
    }
}