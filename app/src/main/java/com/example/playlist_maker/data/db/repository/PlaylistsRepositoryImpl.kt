package com.example.playlist_maker.data.db.repository

import com.example.playlist_maker.data.db.AppDatabase
import com.example.playlist_maker.data.db.TrackInPlaylistEntity
import com.example.playlist_maker.data.db.convertors.PlaylistDbConvertor
import com.example.playlist_maker.domain.db.PlaylistsRepository
import com.example.playlist_maker.domain.models.Playlist
import com.example.playlist_maker.domain.models.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlaylistsRepositoryImpl(
    private val appDatabase: AppDatabase,
    private val playlistDbConvertor: PlaylistDbConvertor
) : PlaylistsRepository {

    override suspend fun createPlaylist(playlist: Playlist) {
        appDatabase.playlistDao().insertPlaylist(playlistDbConvertor.map(playlist))
    }

    override suspend fun addTrackToPlaylist(playlist: Playlist, track: Track) {
        val updatedTrackIds = playlist.trackIds.toMutableList()
        if (!updatedTrackIds.contains(track.trackId)) {
            updatedTrackIds.add(track.trackId)
        }
        val updatedPlaylist = playlist.copy(
            trackIds = updatedTrackIds,
            tracksCount = updatedTrackIds.size
        )
        appDatabase.playlistDao().updatePlaylist(playlistDbConvertor.map(updatedPlaylist))

        val trackInPlaylistEntity = TrackInPlaylistEntity(
            trackId = track.trackId,
            trackName = track.trackName,
            artistName = track.artistName,
            trackTime = track.trackTime,
            artworkUrl100 = track.artworkUrl100,
            collectionName = track.collectionName,
            releaseDate = track.releaseDate,
            primaryGenreName = track.primaryGenreName,
            country = track.country,
            previewUrl = track.previewUrl
        )
        appDatabase.playlistDao().insertTrack(trackInPlaylistEntity)
    }

    override fun getPlaylists(): Flow<List<Playlist>> {
        return appDatabase.playlistDao().getPlaylists().map { entities ->
            entities.map { playlistDbConvertor.map(it) }
        }
    }

    override fun getPlaylistById(playlistId: Long): Flow<Playlist?> {
        return appDatabase.playlistDao().getPlaylistById(playlistId).map { entity ->
            entity?.let { playlistDbConvertor.map(it) }
        }
    }

    override suspend fun getPlaylistTracks(trackIds: List<Long>): List<Track> {
        if (trackIds.isEmpty()) return emptyList()
        val entities = appDatabase.playlistDao().getTracksInPlaylist(trackIds)
        val trackMap = entities.associateBy { it.trackId }
        return trackIds.mapNotNull { id ->
            trackMap[id]?.let { entity ->
                Track(
                    trackId = entity.trackId,
                    trackName = entity.trackName,
                    artistName = entity.artistName,
                    trackTime = entity.trackTime,
                    artworkUrl100 = entity.artworkUrl100,
                    collectionName = entity.collectionName,
                    releaseDate = entity.releaseDate,
                    primaryGenreName = entity.primaryGenreName,
                    country = entity.country,
                    previewUrl = entity.previewUrl
                )
            }
        }
    }

    override suspend fun deleteTrackFromPlaylist(playlistId: Long, trackId: Long) {
        val playlistEntity = appDatabase.playlistDao().getPlaylistByIdSingle(playlistId) ?: return
        val playlist = playlistDbConvertor.map(playlistEntity)

        val updatedTrackIds = playlist.trackIds.filter { it != trackId }
        val updatedPlaylist = playlist.copy(
            trackIds = updatedTrackIds,
            tracksCount = updatedTrackIds.size
        )
        appDatabase.playlistDao().updatePlaylist(playlistDbConvertor.map(updatedPlaylist))

        val allPlaylists = appDatabase.playlistDao().getAllPlaylistsSingle()
        val isTrackInAnyPlaylist = allPlaylists.any { entity ->
            val p = playlistDbConvertor.map(entity)
            p.trackIds.contains(trackId)
        }

        if (!isTrackInAnyPlaylist) {
            appDatabase.playlistDao().deleteTrackFromTable(trackId)
        }
    }

    override suspend fun deletePlaylist(playlistId: Long) {
        val playlistEntity = appDatabase.playlistDao().getPlaylistByIdSingle(playlistId) ?: return
        val playlist = playlistDbConvertor.map(playlistEntity)

        appDatabase.playlistDao().deletePlaylist(playlistId)

        val remainingPlaylists = appDatabase.playlistDao().getAllPlaylistsSingle()
        val remainingTrackIdsInUse = remainingPlaylists.flatMap { entity ->
            playlistDbConvertor.map(entity).trackIds
        }.toSet()

        playlist.trackIds.forEach { trackId ->
            if (!remainingTrackIdsInUse.contains(trackId)) {
                appDatabase.playlistDao().deleteTrackFromTable(trackId)
            }
        }
    }
}
