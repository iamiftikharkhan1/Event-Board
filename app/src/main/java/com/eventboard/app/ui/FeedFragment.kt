package com.eventboard.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.eventboard.app.data.EventPost
import com.eventboard.app.data.FirebaseRepository
import com.eventboard.app.databinding.FragmentFeedBinding
import com.eventboard.app.util.show
import com.google.firebase.firestore.ListenerRegistration

class FeedFragment : Fragment() {
    private var _binding: FragmentFeedBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private val adapter = EventAdapter()
    private var listener: ListenerRegistration? = null
    private var allEvents: List<EventPost> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentFeedBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.eventsList.layoutManager = LinearLayoutManager(requireContext())
        binding.eventsList.adapter = adapter
        binding.searchInput.editText?.addTextChangedListener { filter(it?.toString().orEmpty()) }
        binding.swipeRefresh.setOnRefreshListener { startListening() }
        startListening()
    }

    private fun startListening() {
        listener?.remove()
        binding.progress.show(true)
        binding.errorMessage.show(false)
        listener = repository.listenToFeed(
            onChanged = { events ->
                if (!isAdded) return@listenToFeed
                binding.progress.show(false)
                binding.swipeRefresh.isRefreshing = false
                allEvents = events
                filter(binding.searchInput.editText?.text?.toString().orEmpty())
            },
            onError = { error ->
                if (!isAdded) return@listenToFeed
                binding.progress.show(false)
                binding.swipeRefresh.isRefreshing = false
                binding.errorMessage.text = error.localizedMessage ?: "Could not load events. Check your connection."
                binding.errorMessage.show(true)
                binding.emptyMessage.show(allEvents.isEmpty())
            }
        )
    }

    // Case-insensitive client-side search avoids another query/index for this small free-tier project.
    private fun filter(query: String) {
        val normalized = query.trim().lowercase()
        val visible = if (normalized.isBlank()) allEvents else allEvents.filter {
            it.eventTitleLowercase.contains(normalized) || it.categoryLowercase.contains(normalized)
        }
        adapter.submitList(visible)
        binding.emptyMessage.text = if (normalized.isBlank()) "No events yet. Add the first one!" else "No matching event title or category."
        binding.emptyMessage.show(visible.isEmpty())
    }

    override fun onStop() {
        listener?.remove()
        listener = null
        super.onStop()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
