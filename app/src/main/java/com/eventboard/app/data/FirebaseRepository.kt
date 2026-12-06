package com.eventboard.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

/** A deliberately small Firestore repository: no Cloud Functions and no paid APIs. */
class FirebaseRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    fun createAccount(
        rawUsername: String,
        rawEmail: String,
        password: String,
        onDone: (Result<UserProfile>) -> Unit
    ) {
        val username = rawUsername.trim()
        val usernameLowercase = username.lowercase()
        val email = rawEmail.trim()
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val uid = authResult.user?.uid
                if (uid == null) {
                    onDone(Result.failure(IllegalStateException("Could not create your account.")))
                    return@addOnSuccessListener
                }
                val profile = UserProfile(uid, username, usernameLowercase, email)
                val usernameRef = db.collection("usernames").document(usernameLowercase)
                val userRef = db.collection("users").document(uid)
                db.runTransaction { transaction ->
                    if (transaction.get(usernameRef).exists()) {
                        throw FirebaseFirestoreException("That username is already in use.", FirebaseFirestoreException.Code.ABORTED)
                    }
                    transaction.set(usernameRef, mapOf("uid" to uid, "username" to usernameLowercase))
                    transaction.set(userRef, mapOf(
                        "uid" to uid,
                        "username" to username,
                        "usernameLowercase" to usernameLowercase,
                        "email" to email,
                        "createdAt" to FieldValue.serverTimestamp()
                    ))
                    profile
                }.addOnSuccessListener { onDone(Result.success(it)) }
                    .addOnFailureListener { error ->
                        auth.currentUser?.delete()
                        auth.signOut()
                        onDone(Result.failure(error))
                    }
            }
            .addOnFailureListener { onDone(Result.failure(it)) }
    }

    fun addEvent(
        eventTitle: String,
        category: String,
        eventDate: String,
        description: String,
        eventImageBase64: String,
        onDone: (Result<Unit>) -> Unit
    ) {
        val user = auth.currentUser
        if (user == null) {
            onDone(Result.failure(IllegalStateException("Please sign in again.")))
            return
        }
        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { userDoc ->
                val username = userDoc.getString("username")
                if (username.isNullOrBlank()) {
                    onDone(Result.failure(IllegalStateException("Your profile is missing. Please sign out and create the account again.")))
                    return@addOnSuccessListener
                }
                db.collection("events").document().set(mapOf(
                    "uid" to user.uid,
                    "username" to username,
                    "eventTitle" to eventTitle.trim(),
                    "eventTitleLowercase" to eventTitle.trim().lowercase(),
                    "category" to category.trim(),
                    "categoryLowercase" to category.trim().lowercase(),
                    "eventDate" to eventDate.trim(),
                    "description" to description.trim(),
                    "eventImageBase64" to eventImageBase64,
                    "createdAt" to FieldValue.serverTimestamp()
                )).addOnSuccessListener { onDone(Result.success(Unit)) }
                    .addOnFailureListener { onDone(Result.failure(it)) }
            }.addOnFailureListener { onDone(Result.failure(it)) }
    }

    fun listenToFeed(onChanged: (List<EventPost>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration =
        db.collection("events").orderBy("createdAt", Query.Direction.DESCENDING).limit(100)
            .addSnapshotListener { snapshots, error ->
                if (error != null) onError(error)
                else onChanged(snapshots?.documents?.mapNotNull { EventPost.fromDocument(it) }.orEmpty())
            }

    fun listenToMyEvents(uid: String, onChanged: (List<EventPost>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration =
        db.collection("events").whereEqualTo("uid", uid)
            .addSnapshotListener { snapshots, error ->
                if (error != null) onError(error)
                else onChanged(snapshots?.documents?.mapNotNull { EventPost.fromDocument(it) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }.orEmpty())
            }

    fun updateEvent(
        event: EventPost,
        eventTitle: String,
        category: String,
        eventDate: String,
        description: String,
        eventImageBase64: String,
        onDone: (Result<Unit>) -> Unit
    ) {
        val fields = mapOf(
            "eventTitle" to eventTitle.trim(),
            "eventTitleLowercase" to eventTitle.trim().lowercase(),
            "category" to category.trim(),
            "categoryLowercase" to category.trim().lowercase(),
            "eventDate" to eventDate.trim(),
            "description" to description.trim(),
            "eventImageBase64" to eventImageBase64,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("events").document(event.id).set(fields, SetOptions.merge())
            .addOnSuccessListener { onDone(Result.success(Unit)) }
            .addOnFailureListener { onDone(Result.failure(it)) }
    }

    fun deleteEvent(id: String, onDone: (Result<Unit>) -> Unit) {
        db.collection("events").document(id).delete()
            .addOnSuccessListener { onDone(Result.success(Unit)) }
            .addOnFailureListener { onDone(Result.failure(it)) }
    }
}
