
package com.example.playlist_maker.presentation.library.playlists

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.example.playlist_maker.R
import com.example.playlist_maker.databinding.FragmentPlaylistScreenBinding
import com.example.playlist_maker.domain.models.Playlist
import com.example.playlist_maker.domain.models.Track
import com.example.playlist_maker.presentation.search.TrackAdapter
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.gson.Gson
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

class PlaylistScreenFragment : Fragment() {

    private var _binding: FragmentPlaylistScreenBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PlaylistScreenViewModel by viewModel {
        parametersOf(requireArguments().getLong(ARG_PLAYLIST_ID))
    }

    private var trackAdapter: TrackAdapter? = null
    private var latestState: PlaylistScreenState? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlaylistScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.ivBack.setOnClickListener {
            findNavController().navigateUp()
        }

        val menuBottomSheetBehavior =
            BottomSheetBehavior.from(binding.menuBottomSheet).apply {
                state = BottomSheetBehavior.STATE_HIDDEN
            }

        menuBottomSheetBehavior.addBottomSheetCallback(
            object : BottomSheetBehavior.BottomSheetCallback() {

                override fun onStateChanged(bottomSheet: View, newState: Int) {
                    val currentBinding = _binding ?: return

                    currentBinding.overlay.isVisible =
                        newState != BottomSheetBehavior.STATE_HIDDEN
                }

                override fun onSlide(bottomSheet: View, slideOffset: Float) {
                    _binding?.overlay?.alpha = (slideOffset + 1f) / 2f
                }
            }
        )

        binding.overlay.setOnClickListener {
            menuBottomSheetBehavior.state =
                BottomSheetBehavior.STATE_HIDDEN
        }

        binding.ivMore.setOnClickListener {
            menuBottomSheetBehavior.state =
                BottomSheetBehavior.STATE_COLLAPSED
        }

        binding.ivShare.setOnClickListener {
            latestState?.let { state ->
                onShareClicked(state)
            }
        }

        binding.tvMenuShare.setOnClickListener {
            menuBottomSheetBehavior.state =
                BottomSheetBehavior.STATE_HIDDEN

            latestState?.let { state ->
                onShareClicked(state)
            }
        }

        // Редактирование плейлиста
        binding.tvMenuEdit.setOnClickListener {
            val state = latestState ?: return@setOnClickListener

            menuBottomSheetBehavior.state =
                BottomSheetBehavior.STATE_HIDDEN

            val bundle = Bundle().apply {
                putLong(
                    EditPlaylistFragment.ARG_PLAYLIST_ID,
                    state.playlist.id
                )
            }

            val navController = findNavController()

            if (navController.currentDestination?.id ==
                R.id.playlistScreenFragment
            ) {
                navController.navigate(
                    R.id.action_playlistScreenFragment_to_editPlaylistFragment,
                    bundle
                )
            }
        }

        // Удаление плейлиста
        binding.tvMenuDelete.setOnClickListener {
            menuBottomSheetBehavior.state =
                BottomSheetBehavior.STATE_HIDDEN

            latestState?.let { state ->
                showDeletePlaylistDialog(state.playlist)
            }
        }

        trackAdapter = TrackAdapter(
            onTrackClick = { track ->
                val bundle = Bundle().apply {
                    putString("track", Gson().toJson(track))
                }

                findNavController().navigate(
                    R.id.action_playlistScreenFragment_to_audioPlayerFragment,
                    bundle
                )
            },
            onTrackLongClick = { track ->
                showDeleteTrackDialog(track.trackId)
                true
            }
        )

        binding.rvTracks.adapter = trackAdapter

        viewModel.stateLiveData.observe(viewLifecycleOwner) { state ->
            latestState = state
            renderState(state)
        }
    }

    private fun onShareClicked(state: PlaylistScreenState) {
        if (state.tracks.isEmpty()) {
            Toast.makeText(
                requireContext(),
                R.string.no_tracks_to_share,
                Toast.LENGTH_SHORT
            ).show()
        } else {
            val tracksText = resources.getQuantityString(
                R.plurals.tracks,
                state.playlist.tracksCount,
                state.playlist.tracksCount
            )

            val shareText = buildShareText(
                state.playlist,
                state.tracks,
                tracksText
            )

            viewModel.sharePlaylist(shareText)
        }
    }

    private fun buildShareText(
        playlist: Playlist,
        tracks: List<Track>,
        tracksText: String
    ): String {
        val builder = StringBuilder()

        builder.append(playlist.name).append("\n")

        if (!playlist.description.isNullOrBlank()) {
            builder.append(playlist.description).append("\n")
        }

        builder.append(tracksText).append("\n")

        tracks.forEachIndexed { index, track ->
            builder.append(
                "${index + 1}. ${track.artistName} - " +
                        "${track.trackName} (${track.trackTime})"
            )

            if (index < tracks.size - 1) {
                builder.append("\n")
            }
        }

        return builder.toString()
    }

    private fun showDeleteTrackDialog(trackId: Long) {
        MaterialAlertDialogBuilder(requireContext())
            .setMessage(R.string.delete_track_title)
            .setNegativeButton(R.string.no) { dialog, _ ->
                dialog.dismiss()
            }
            .setPositiveButton(R.string.yes) { dialog, _ ->
                viewModel.deleteTrack(trackId)
                dialog.dismiss()
            }
            .show()
    }

    private fun showDeletePlaylistDialog(playlist: Playlist) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_playlist)
            .setMessage(
                getString(
                    R.string.delete_playlist_message,
                    playlist.name
                )
            )
            .setNegativeButton(R.string.no) { dialog, _ ->
                dialog.dismiss()
            }
            .setPositiveButton(R.string.yes) { dialog, _ ->
                dialog.dismiss()

                // Удаляем плейлист и возвращаемся назад
                // только после завершения операции в базе данных.
                viewModel.deletePlaylist(
                    onSuccess = {
                        if (isAdded &&
                            findNavController().currentDestination?.id ==
                            R.id.playlistScreenFragment
                        ) {
                            findNavController().navigateUp()
                        }
                    },
                    onError = {
                        if (isAdded) {
                            Toast.makeText(
                                requireContext(),
                                "Не удалось удалить плейлист",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }
            .show()
    }

    private fun renderState(state: PlaylistScreenState) {
        val playlist = state.playlist

        binding.playlistName.text = playlist.name

        if (!playlist.description.isNullOrEmpty()) {
            binding.playlistDescription.isVisible = true
            binding.playlistDescription.text = playlist.description
        } else {
            binding.playlistDescription.isVisible = false
        }

        val minutesText = resources.getQuantityString(
            R.plurals.minutes,
            state.totalDurationMinutes,
            state.totalDurationMinutes
        )

        val tracksText = resources.getQuantityString(
            R.plurals.tracks,
            playlist.tracksCount,
            playlist.tracksCount
        )

        binding.playlistDetails.text = getString(
            R.string.playlist_details_template,
            minutesText,
            tracksText
        )

        Glide.with(this)
            .load(
                playlist.coverPath
                    ?.takeIf { it.isNotEmpty() }
                    ?: R.drawable.placeholder
            )
            .placeholder(R.drawable.placeholder)
            .fallback(R.drawable.placeholder)
            .error(R.drawable.placeholder)
            .centerCrop()
            .into(binding.ivPlaylistCover)

        // Заголовок BottomSheet
        binding.menuPlaylistHeader.tvPlaylistName.text = playlist.name
        binding.menuPlaylistHeader.tvTracksCount.text = tracksText

        Glide.with(this)
            .load(
                playlist.coverPath
                    ?.takeIf { it.isNotEmpty() }
                    ?: R.drawable.placeholder
            )
            .placeholder(R.drawable.placeholder)
            .fallback(R.drawable.placeholder)
            .error(R.drawable.placeholder)
            .centerCrop()
            .into(binding.menuPlaylistHeader.ivPlaylistCover)

        if (state.tracks.isEmpty()) {
            binding.tvEmptyTracks.isVisible = true
            binding.rvTracks.isVisible = false
        } else {
            binding.tvEmptyTracks.isVisible = false
            binding.rvTracks.isVisible = true
            trackAdapter?.setTracks(state.tracks)
        }
    }

    override fun onDestroyView() {
        binding.rvTracks.adapter = null
        trackAdapter = null
        latestState = null
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val ARG_PLAYLIST_ID = "playlistId"
    }
}
