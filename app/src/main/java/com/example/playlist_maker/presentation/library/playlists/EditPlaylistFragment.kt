
package com.example.playlist_maker.presentation.library.playlists

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.example.playlist_maker.R
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

class EditPlaylistFragment : NewPlaylistFragment() {

    override val viewModel: EditPlaylistViewModel by viewModel {
        parametersOf(requireArguments().getLong(ARG_PLAYLIST_ID))
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvTitle.text = getString(R.string.edit)
        binding.btnCreate.text = getString(R.string.save)

        viewModel.playlistLiveData.observe(viewLifecycleOwner) { playlist ->

            if (binding.etName.text.isNullOrEmpty()) {
                binding.etName.setText(playlist.name)
            }

            if (binding.etDescription.text.isNullOrEmpty() &&
                !playlist.description.isNullOrEmpty()
            ) {
                binding.etDescription.setText(playlist.description)
            }

            if (!playlist.coverPath.isNullOrEmpty() &&
                selectedCoverPath == null
            ) {
                selectedCoverPath = playlist.coverPath

                binding.ivCover.background = null
                binding.ivCover.scaleType =
                    android.widget.ImageView.ScaleType.CENTER_CROP

                Glide.with(this)
                    .load(playlist.coverPath)
                    .transform(RoundedCorners(8))
                    .placeholder(R.drawable.placeholder)
                    .error(R.drawable.placeholder)
                    .into(binding.ivCover)
            }
        }

        // Сохранение изменений
        binding.btnCreate.setOnClickListener {

            val name = binding.etName.text?.toString()?.trim() ?: ""
            val description = binding.etDescription.text
                ?.toString()
                ?.trim()

            if (name.isBlank()) {
                binding.etName.error = "Введите название плейлиста"
                return@setOnClickListener
            }

            binding.btnCreate.isEnabled = false

            viewModel.updatePlaylist(
                name = name,
                description = description,
                coverPath = selectedCoverPath,
                onSuccess = {
                    if (!isAdded) return@updatePlaylist

                    Toast.makeText(
                        requireContext(),
                        "Плейлист сохранён",
                        Toast.LENGTH_SHORT
                    ).show()

                    findNavController().navigateUp()
                },
                onError = {
                    if (!isAdded) return@updatePlaylist

                    binding.btnCreate.isEnabled = true

                    Toast.makeText(
                        requireContext(),
                        "Не удалось сохранить плейлист",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }
    }

    override fun confirmExitIfNeeded() {
        findNavController().navigateUp()
    }

    companion object {
        const val ARG_PLAYLIST_ID = "playlistId"
    }
}
