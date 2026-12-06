package com.eventboard.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

data class UserProfile(
    val uid: String,
    val username: String,
    val usernameLowercase: String,
    val email: String
)

data class EventPost(
    val id: String = "",
    val uid: String = "",
    val username: String = "",
    val eventTitle: String = "",
    val eventTitleLowercase: String = "",
    val category: String = "",
    val categoryLowercase: String = "",
    val eventDate: String = "",
    val description: String = "",
    val eventImageBase64: String = "",
    val createdAt: Timestamp? = null
) {
    companion object {
        fun fromDocument(document: DocumentSnapshot): EventPost? {
            val uid = document.getString("uid") ?: return null
            return EventPost(
                id = document.id,
                uid = uid,
                username = document.getString("username") ?: "member",
                eventTitle = document.getString("eventTitle") ?: "",
                eventTitleLowercase = document.getString("eventTitleLowercase") ?: "",
                category = document.getString("category") ?: "",
                categoryLowercase = document.getString("categoryLowercase") ?: "",
                eventDate = document.getString("eventDate") ?: "",
                description = document.getString("description") ?: "",
                eventImageBase64 = document.getString("eventImageBase64") ?: "",
                createdAt = document.getTimestamp("createdAt")
            )
        }
    }
}
