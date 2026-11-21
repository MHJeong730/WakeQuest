package com.example.wakequest.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.wakequest.R
import com.example.wakequest.api.Track

class TrackAdapter(
    private val onTrackClick: (Track) -> Unit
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

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrackViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_track, parent, false)
        return TrackViewHolder(view)
    }

    override fun onBindViewHolder(holder: TrackViewHolder, position: Int) {
        holder.bind(tracks[position])
    }

    override fun getItemCount(): Int = tracks.size

    inner class TrackViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val textTrackName: TextView = itemView.findViewById(R.id.textTrackName)
        private val textArtistName: TextView = itemView.findViewById(R.id.textArtistName)
        private val iconSelected: ImageView = itemView.findViewById(R.id.iconSelected)
        private val iconPlayPause: ImageView = itemView.findViewById(R.id.iconPlayPause)

        fun bind(track: Track) {
            textTrackName.text = track.trackName
            textArtistName.text = track.artistName

            // Show checkmark if selected
            iconSelected.visibility = if (track.trackId == selectedTrackId) View.VISIBLE else View.INVISIBLE

            // Change icon to PAUSE if currently playing, else PLAY
            if (track.trackId == playingTrackId) {
                iconPlayPause.setImageResource(android.R.drawable.ic_media_pause)
            } else {
                iconPlayPause.setImageResource(android.R.drawable.ic_media_play)
            }

            itemView.setOnClickListener {
                onTrackClick(track)
            }
        }
    }
}