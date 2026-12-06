package com.eventboard.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.eventboard.app.R
import com.eventboard.app.data.EventPost
import com.eventboard.app.databinding.ItemEventBinding
import com.eventboard.app.util.ImageCodec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EventAdapter(private val onEditClick: ((EventPost) -> Unit)? = null) :
    RecyclerView.Adapter<EventAdapter.EventViewHolder>() {
    private val items = mutableListOf<EventPost>()

    fun submitList(newItems: List<EventPost>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder =
        EventViewHolder(ItemEventBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) = holder.bind(items[position])
    override fun getItemCount(): Int = items.size

    inner class EventViewHolder(private val binding: ItemEventBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(event: EventPost) = with(binding) {
            eventTitle.text = event.eventTitle
            category.text = root.context.getString(R.string.category_format, event.category)
            eventDate.text = root.context.getString(R.string.event_date_format, event.eventDate)
            usernameAndDate.text = root.context.getString(
                R.string.by_user_on_date,
                event.username,
                event.createdAt?.toDate()?.let(::formatDate) ?: root.context.getString(R.string.just_now)
            )
            description.text = event.description
            if (event.eventImageBase64.isNotBlank()) ImageCodec.loadDataUri(eventImage, event.eventImageBase64)
            else eventImage.setImageResource(android.R.drawable.ic_menu_report_image)
            editButton.isVisible = onEditClick != null
            editButton.setOnClickListener { onEditClick?.invoke(event) }
        }
    }

    private fun formatDate(date: Date): String = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault()).format(date)
}
