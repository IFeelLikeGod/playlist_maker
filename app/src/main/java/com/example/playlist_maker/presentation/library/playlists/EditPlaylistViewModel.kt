package com.example.playlist_maker.presentation.library.playlists

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.playlist_maker.domain.db.PlaylistsInteractor
import com.example.playlist_maker.domain.models.Playlist
import kotlinx.coroutines.launch

class EditPlaylistViewModel(
    playlistsInteractor: PlaylistsInteractor,
    private val playlistId: Long
) : NewPlaylistViewModel(playlistsInteractor) {

    private var currentPlaylist: Playlist? = null

    private val _playlistLiveData = MutableLiveData<Playlist>()
    val playlistLiveData: LiveData<Playlist> get() = _playlistLiveData

    init {
        loadPlaylist()
    }

    private fun loadPlaylist() {
        viewModelScope.launch {
            playlistsInteractor.getPlaylistById(playlistId).collect { playlist ->
                if (playlist != null) {
                    currentPlaylist = playlist
                    _playlistLiveData.postValue(playlist)
                }
            }
        }
    }


    fun updatePlaylist(
        name: String,
        description: String?,
        coverPath: String?,
        onSuccess: () -> Unit,
        onError: (Throwable) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val playlistToUpdate = currentPlaylist
                    ?: throw IllegalStateException("Плейлист не загружен")

                val updatedPlaylist = playlistToUpdate.copy(
                    name = name,
                    description = description,
                    coverPath = coverPath ?: playlistToUpdate.coverPath
                )

                playlistsInteractor.createPlaylist(updatedPlaylist)

                onSuccess()

            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e)
            }
        }
    }

}
