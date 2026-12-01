package com.example.playlist_maker.presentation.search

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.example.playlist_maker.R
import com.example.playlist_maker.domain.models.Track

class TrackAdapter(
    private val onTrackClick: (Track) -> Unit,
    private val onTrackLongClick: ((Track) -> Boolean)? = null
) : RecyclerView.Adapter<TrackAdapter.TrackViewHolder>() {

    private var tracks: List<Track> = emptyList()

    @SuppressLint("NotifyDataSetChanged")
    fun setTracks(newTracks: List<Track>) {
        tracks = newTracks
        notifyDataSetChanged()
    }

    class TrackViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val trackImage: ImageView = view.findViewById(R.id.trackImage)
        private val trackTime: TextView = view.findViewById(R.id.trackTime)
        private val trackName: TextView = view.findViewById(R.id.trackName)
        private val trackArtistName: TextView = view.findViewById(R.id.trackArtistTime)

        fun bind(
            track: Track,
            onTrackClick: (Track) -> Unit,
            onTrackLongClick: ((Track) -> Boolean)?
        ) {
            trackName.text = track.trackName
            trackArtistName.text = "${track.artistName} • "
            trackTime.text = track.trackTime

            val cornerRadiusPx =
                itemView.resources.getDimensionPixelSize(R.dimen.track_image_corner_radius)

            Glide.with(itemView.context)
                .load(track.artworkUrl100)
                .placeholder(R.drawable.placeholder)
                .fallback(R.drawable.placeholder)
                .error(R.drawable.placeholder)
                .transform(RoundedCorners(cornerRadiusPx))
                .into(trackImage)

            itemView.setOnClickListener { onTrackClick(track) }
            itemView.setOnLongClickListener {
                onTrackLongClick?.invoke(track) ?: false
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrackViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_track, parent, false)
        return TrackViewHolder(view)
    }

    override fun onBindViewHolder(holder: TrackViewHolder, position: Int) {
        holder.bind(tracks[position], onTrackClick, onTrackLongClick)
    }

    override fun getItemCount(): Int = tracks.size
}
