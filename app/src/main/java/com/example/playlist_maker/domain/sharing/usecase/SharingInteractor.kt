package com.example.playlist_maker.domain.sharing.usecase

interface SharingInteractor {
    fun shareApp()
    fun openTerms()
    fun openSupport()
    fun sharePlaylist(playlistText: String)
}