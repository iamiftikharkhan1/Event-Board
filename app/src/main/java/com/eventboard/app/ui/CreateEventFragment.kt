package com.eventboard.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.eventboard.app.data.FirebaseRepository
import com.eventboard.app.databinding.FragmentCreateEventBinding
import com.eventboard.app.util.ImageCodec
import com.eventboard.app.util.show
import com.eventboard.app.util.textValue

class CreateEventFragment : Fragment() {
    private var _binding: FragmentCreateEventBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private var selectedEventImage: Uri? = null

    private val eventImagePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            persistReadPermission(it)
            selectedEventImage = it
            binding.eventImagePreview.setImageURI(it)
            binding.eventImageHint.text = "Event image selected"
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCreateEventBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.chooseEventImageButton.setOnClickListener { eventImagePicker.launch(arrayOf("image/*")) }
        binding.postButton.setOnClickListener { postEvent() }
    }

    private fun postEvent() {
        val title = binding.eventTitleInput.textValue()
        val category = binding.categoryInput.textValue()
        val eventDate = binding.eventDateInput.textValue()
        val description = binding.descriptionInput.textValue()
        listOf(binding.eventTitleInput, binding.categoryInput, binding.eventDateInput, binding.descriptionInput).forEach { it.error = null }
        when {
            title.length !in 2..60 -> binding.eventTitleInput.error = "Use 2–60 characters."
            category.length !in 2..30 -> binding.categoryInput.error = "Use 2–30 characters."
            eventDate.length !in 3..40 -> binding.eventDateInput.error = "Enter a date and time (3–40 characters)."
            description.length !in 10..1024 -> binding.descriptionInput.error = "Details must be 10–1024 characters."
            selectedEventImage == null -> binding.message.apply { text = "Choose one event image first."; show(true) }
            else -> {
                setLoading(true)
                ImageCodec.toSmallDataUri(requireContext(), selectedEventImage!!)
                    .onSuccess { imageData ->
                        repository.addEvent(title, category, eventDate, description, imageData) { result ->
                            if (!isAdded) return@addEvent
                            setLoading(false)
                            result.onSuccess {
                                binding.message.text = "Event shared!"
                                binding.message.show(true)
                                clearForm()
                                findNavController().popBackStack()
                            }.onFailure { error ->
                                binding.message.text = error.localizedMessage ?: "Could not share your event."
                                binding.message.show(true)
                            }
                        }
                    }.onFailure { error ->
                        setLoading(false)
                        binding.message.text = error.localizedMessage ?: "Could not prepare this image."
                        binding.message.show(true)
                    }
            }
        }
    }

    private fun clearForm() = with(binding) {
        eventTitleInput.editText?.text?.clear()
        categoryInput.editText?.text?.clear()
        eventDateInput.editText?.text?.clear()
        descriptionInput.editText?.text?.clear()
        selectedEventImage = null
        eventImagePreview.setImageResource(android.R.drawable.ic_menu_report_image)
        eventImageHint.text = "One event image is required"
    }

    private fun setLoading(loading: Boolean) {
        binding.postButton.isEnabled = !loading
        binding.chooseEventImageButton.isEnabled = !loading
        binding.progress.show(loading)
        if (loading) binding.message.show(false)
    }

    private fun persistReadPermission(uri: Uri) {
        try {
            requireContext().contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // Some providers do not support persistence; immediate read permission still works.
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
