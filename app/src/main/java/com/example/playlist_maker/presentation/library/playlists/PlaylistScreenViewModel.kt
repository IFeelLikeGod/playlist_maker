package com.example.playlist_maker.presentation.library.playlists

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import com.example.playlist_maker.domain.db.PlaylistsInteractor
import com.example.playlist_maker.domain.models.Playlist
import com.example.playlist_maker.domain.models.Track
import com.example.playlist_maker.domain.sharing.usecase.SharingInteractor
import kotlinx.coroutines.launch

data class PlaylistScreenState(
    val playlist: Playlist,
    val tracks: List<Track>,
    val totalDurationMinutes: Int
)

class PlaylistScreenViewModel(
    private val playlistsInteractor: PlaylistsInteractor,
    private val sharingInteractor: SharingInteractor,
    private val playlistId: Long
) : ViewModel() {

    private val _stateLiveData = MutableLiveData<PlaylistScreenState>()
    val stateLiveData: LiveData<PlaylistScreenState> get() = _stateLiveData

    init {
        loadPlaylistDetails()
    }

    private fun loadPlaylistDetails() {
        viewModelScope.launch {
            playlistsInteractor.getPlaylistById(playlistId).collect { playlist ->
                if (playlist != null) {
                    val tracks = playlistsInteractor.getPlaylistTracks(playlist.trackIds)
                    val totalDuration = calculateTotalDurationMinutes(tracks)
                    _stateLiveData.postValue(
                        PlaylistScreenState(
                            playlist = playlist,
                            tracks = tracks,
                            totalDurationMinutes = totalDuration
                        )
                    )
                }
            }
        }
    }

    private fun calculateTotalDurationMinutes(tracks: List<Track>): Int {
        var totalSeconds = 0L
        for (track in tracks) {
            val parts = track.trackTime.split(":")
            if (parts.size == 2) {
                val minutes = parts[0].toLongOrNull() ?: 0L
                val seconds = parts[1].toLongOrNull() ?: 0L
                totalSeconds += minutes * 60 + seconds
            } else {
                val timeMs = track.trackTime.toLongOrNull()
                if (timeMs != null) {
                    totalSeconds += timeMs / 1000
                }
            }
        }
        return (totalSeconds / 60).toInt()
    }

    fun deleteTrack(trackId: Long) {
        viewModelScope.launch {
            playlistsInteractor.deleteTrackFromPlaylist(playlistId, trackId)
        }
    }


    fun deletePlaylist(
        onSuccess: () -> Unit,
        onError: (Throwable) -> Unit
    ) {
        viewModelScope.launch {
            try {
                playlistsInteractor.deletePlaylist(playlistId)
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e)
            }
        }
    }


    fun sharePlaylist(shareText: String) {
        sharingInteractor.sharePlaylist(shareText)
    }
}
