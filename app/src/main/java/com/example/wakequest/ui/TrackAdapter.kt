package com.example.wakequest.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.wakequest.R
import com.example.wakequest.api.Track
import com.example.wakequest.databinding.ItemTrackBinding

class TrackAdapter(
    private val onTrackPlayToggle: (Track) -> Unit,
    private val onTrackSelect: (Track) -> Unit
) : RecyclerView.Adapter<TrackAdapter.TrackViewHolder>() {

    private var tracks: List<Track> = emptyList()
    var selectedTrackId: Long? = null
        private set
        
    var playingTrackId: Long? = null
        private set

    fun submitList(newTracks: List<Track>) {
        tracks = newTracks
        notifyDataSetChanged()
    }

    fun setSelectedTrack(trackId: Long) {
        selectedTrackId = trackId
        notifyDataSetChanged()
    }
    
    fun setPlayingTrack(trackId: Long?) {
        playingTrackId = trackId
        notifyDataSetChanged()
    }
    
    fun getTrackById(trackId: Long): Track? {
        return tracks.find { it.trackId == trackId }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrackViewHolder {
        val binding = ItemTrackBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TrackViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TrackViewHolder, position: Int) {
        holder.bind(tracks[position])
    }

    override fun getItemCount(): Int = tracks.size

    inner class TrackViewHolder(private val binding: ItemTrackBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(track: Track) {
            binding.textTrackName.text = track.trackName
            binding.textTrackName.isSelected = true // Enable marquee effect
            
            binding.textArtistName.text = track.artistName

            // Load Album Art using Glide
            Glide.with(binding.root.context)
                .load(track.artworkUrl100)
                .placeholder(R.color.divider_color) // optional placeholder
                .into(binding.imageAlbumArt)

            // Show checkmark if selected
            binding.iconSelected.visibility = if (track.trackId == selectedTrackId) View.VISIBLE else View.INVISIBLE

            // Change icon to PAUSE if currently playing, else PLAY
            if (track.trackId == playingTrackId) {
                binding.iconPlayPause.setImageResource(android.R.drawable.ic_media_pause)
            } else {
                binding.iconPlayPause.setImageResource(android.R.drawable.ic_media_play)
            }

            // Click play button to toggle audio
            binding.iconPlayPause.setOnClickListener {
                onTrackPlayToggle(track)
            }

            // Click the whole row to select the track
            binding.root.setOnClickListener {
                onTrackSelect(track)
            }
        }
    }
}