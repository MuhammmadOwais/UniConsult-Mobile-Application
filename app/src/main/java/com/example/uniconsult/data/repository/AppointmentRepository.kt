package com.example.uniconsult.data.repository

import com.example.uniconsult.data.model.AppointmentModel
import com.example.uniconsult.data.model.UserModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class AppointmentRepository {
    private val db = FirebaseFirestore.getInstance()
    private val appointmentsCollection = db.collection("appointments")
    private val usersCollection = db.collection("users")

    suspend fun getDoctors(): List<UserModel> {
        return try {
            val snapshot = usersCollection
                .whereEqualTo("role", "doctor")
                .whereEqualTo("profileComplete", true)
                .get()
                .await()
            snapshot.toObjects(UserModel::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun getDoctorDetails(doctorId: String): Map<String, Any>? {
        return try {
            val doc = db.collection("doctors").document(doctorId).get().await()
            if (doc.exists()) doc.data else null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun bookAppointment(appointment: AppointmentModel): Boolean {
        return try {
            val docRef = appointmentsCollection.document()
            val newAppointment = appointment.copy(id = docRef.id)
            docRef.set(newAppointment).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun getAppointmentsForPatient(patientId: String): List<AppointmentModel> {
        return try {
            val snapshot = appointmentsCollection
                .whereEqualTo("patientId", patientId)
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .await()
            snapshot.toObjects(AppointmentModel::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun getUpcomingAppointmentsForDoctor(doctorId: String): List<AppointmentModel> {
        return try {
            val snapshot = appointmentsCollection
                .whereEqualTo("doctorId", doctorId)
                .whereEqualTo("status", "Upcoming")
                .orderBy("tokenNumber", Query.Direction.ASCENDING)
                .get()
                .await()
            snapshot.toObjects(AppointmentModel::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun completeAppointment(appointmentId: String, diagnosis: String, medicines: String, notes: String): Boolean {
        return try {
            appointmentsCollection.document(appointmentId).update(
                mapOf(
                    "status" to "Completed",
                    "diagnosis" to diagnosis,
                    "medicines" to medicines,
                    "notes" to notes
                )
            ).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
