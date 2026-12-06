package com.eventboard.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.eventboard.app.data.EventPost
import com.eventboard.app.data.FirebaseRepository
import com.eventboard.app.databinding.FragmentMyEventsBinding
import com.eventboard.app.util.ImageCodec
import com.eventboard.app.util.show
import com.eventboard.app.util.textValue
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration

/** Editing happens in the top panel of this page, never on a separate screen. */
class MyEventsFragment : Fragment() {
    private var _binding: FragmentMyEventsBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private val adapter = EventAdapter(::openEditor)
    private var listener: ListenerRegistration? = null
    private var editingEvent: EventPost? = null
    private var replacementEventImage: Uri? = null

    private val imagePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            persistReadPermission(it)
            replacementEventImage = it
            binding.editEventImagePreview.setImageURI(it)
            binding.editEventImageHint.text = "New event image selected"
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMyEventsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.eventsList.layoutManager = LinearLayoutManager(requireContext())
        binding.eventsList.adapter = adapter
        binding.changeEventImageButton.setOnClickListener { imagePicker.launch(arrayOf("image/*")) }
        binding.saveButton.setOnClickListener { saveChanges() }
        binding.deleteButton.setOnClickListener { confirmDelete() }
        binding.cancelEditButton.setOnClickListener { closeEditor() }
        startListening()
    }

    private fun startListening() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        listener?.remove()
        binding.progress.show(true)
        listener = repository.listenToMyEvents(uid,
            onChanged = { events ->
                if (!isAdded) return@listenToMyEvents
                binding.progress.show(false)
                adapter.submitList(events)
                binding.emptyMessage.show(events.isEmpty())
            },
            onError = { error ->
                if (!isAdded) return@listenToMyEvents
                binding.progress.show(false)
                binding.errorMessage.text = error.localizedMessage ?: "Could not load your events."
                binding.errorMessage.show(true)
            }
        )
    }

    private fun openEditor(event: EventPost) = with(binding) {
        editingEvent = event
        replacementEventImage = null
        editPanel.show(true)
        editEventTitleInput.editText?.setText(event.eventTitle)
        editCategoryInput.editText?.setText(event.category)
        editEventDateInput.editText?.setText(event.eventDate)
        editDescriptionInput.editText?.setText(event.description)
        ImageCodec.loadDataUri(editEventImagePreview, event.eventImageBase64)
        editEventImageHint.text = "Keep current event image or choose a replacement"
        editPanel.requestFocus()
        scrollContainer.smoothScrollTo(0, 0)
    }

    private fun saveChanges() {
        val event = editingEvent ?: return
        val title = binding.editEventTitleInput.textValue()
        val category = binding.editCategoryInput.textValue()
        val eventDate = binding.editEventDateInput.textValue()
        val description = binding.editDescriptionInput.textValue()
        listOf(binding.editEventTitleInput, binding.editCategoryInput, binding.editEventDateInput, binding.editDescriptionInput).forEach { it.error = null }
        when {
            title.length !in 2..60 -> binding.editEventTitleInput.error = "Use 2–60 characters."
            category.length !in 2..30 -> binding.editCategoryInput.error = "Use 2–30 characters."
            eventDate.length !in 3..40 -> binding.editEventDateInput.error = "Enter a date and time (3–40 characters)."
            description.length !in 10..1024 -> binding.editDescriptionInput.error = "Details must be 10–1024 characters."
            else -> {
                setLoading(true)
                val imageResult = replacementEventImage?.let { ImageCodec.toSmallDataUri(requireContext(), it) }
                    ?: Result.success(event.eventImageBase64)
                imageResult.onSuccess { image ->
                    repository.updateEvent(event, title, category, eventDate, description, image) { result ->
                        if (!isAdded) return@updateEvent
                        setLoading(false)
                        result.onSuccess { closeEditor() }
                            .onFailure { showEditError(it.localizedMessage ?: "Could not save your changes.") }
                    }
                }.onFailure {
                    setLoading(false)
                    showEditError(it.localizedMessage ?: "Could not prepare this image.")
                }
            }
        }
    }

    private fun confirmDelete() {
        val event = editingEvent ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete event?")
            .setMessage("This will permanently remove this event and its details.")
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton("Delete") { _, _ ->
                setLoading(true)
                repository.deleteEvent(event.id) { result ->
                    if (!isAdded) return@deleteEvent
                    setLoading(false)
                    result.onSuccess { closeEditor() }
                        .onFailure { showEditError(it.localizedMessage ?: "Could not delete this event.") }
                }
            }.show()
    }

    private fun showEditError(message: String) {
        binding.editMessage.text = message
        binding.editMessage.show(true)
    }

    private fun closeEditor() = with(binding) {
        editingEvent = null
        replacementEventImage = null
        editPanel.show(false)
        editMessage.show(false)
    }

    private fun setLoading(loading: Boolean) {
        binding.saveButton.isEnabled = !loading
        binding.deleteButton.isEnabled = !loading
        binding.changeEventImageButton.isEnabled = !loading
        binding.progress.show(loading)
        if (loading) binding.editMessage.show(false)
    }

    override fun onStop() {
        listener?.remove()
        listener = null
        super.onStop()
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
