package com.example.uniconsult.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class DoctorRepository {
    private val db = FirebaseFirestore.getInstance()
    private val queuesCollection = db.collection("queues")
    private val usersCollection = db.collection("users")

    suspend fun updateCurrentQueueToken(doctorId: String, tokenNumber: Int): Boolean {
        return try {
            queuesCollection.document(doctorId).set(
                mapOf("currentToken" to tokenNumber)
            ).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun saveSchedule(doctorId: String, isAvailable: Boolean, startTime: String, endTime: String): Boolean {
        return try {
            // Save to a subcollection or just update the user doc. 
            // We'll update the user doc for simplicity in this prototype.
            usersCollection.document(doctorId).update(
                mapOf(
                    "isAvailable" to isAvailable,
                    "startTime" to startTime,
                    "endTime" to endTime
                )
            ).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
