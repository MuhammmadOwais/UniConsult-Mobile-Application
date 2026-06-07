package com.example.uniconsult.ui.patient

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.uniconsult.R
import com.example.uniconsult.data.model.AppointmentModel
import com.example.uniconsult.data.repository.AppointmentRepository
import com.example.uniconsult.databinding.ActivityQueueTrackerBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class QueueTrackerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQueueTrackerBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val appointmentRepository = AppointmentRepository()
    private var listenerRegistration: ListenerRegistration? = null

    private var activeAppointment: AppointmentModel? = null
    private var slotDuration: Int = 15 // Default fallback

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQueueTrackerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivBack.setOnClickListener {
            finish()
        }

        loadActiveAppointment()
    }

    private fun loadActiveAppointment() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(this, "Not authenticated", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        lifecycleScope.launch {
            try {
                // Find first upcoming appointment
                val appointments = appointmentRepository.getAppointmentsForPatient(uid)
                val upcoming = appointments.firstOrNull { it.status == "Upcoming" }

                if (upcoming != null) {
                    activeAppointment = upcoming
                    binding.tvYourToken.text = upcoming.tokenNumber.toString()
                    binding.tvDoctorName.text = upcoming.doctorName
                    
                    // Fetch doctor details (clinic & photo & slotDuration)
                    fetchDoctorMetadata(upcoming.doctorId)

                    // Setup real-time listener for the doctor's queue
                    setupQueueListener(upcoming.doctorId, upcoming.tokenNumber)
                } else {
                    Toast.makeText(this@QueueTrackerActivity, "No active upcoming appointments found.", Toast.LENGTH_LONG).show()
                    binding.tvYourToken.text = "--"
                    binding.tvCurrentToken.text = "--"
                    binding.tvPatientsAhead.text = "0"
                    binding.tvEstWaitTime.text = "--"
                    binding.tvDoctorName.text = "No Appointment"
                    binding.tvClinic.text = ""
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@QueueTrackerActivity, "Error loading queue info", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private suspend fun fetchDoctorMetadata(doctorId: String) {
        try {
            val docSnapshot = db.collection("doctors").document(doctorId).get().await()
            if (docSnapshot.exists()) {
                val clinic = docSnapshot.getString("clinicAddress") ?: "City Medical Clinic"
                binding.tvClinic.text = clinic
                slotDuration = docSnapshot.getLong("slotDuration")?.toInt() ?: 15
                
                // Fetch photo from user doc
                val userSnapshot = db.collection("users").document(doctorId).get().await()
                if (userSnapshot.exists()) {
                    val photoUrl = userSnapshot.getString("profilePhotoUrl") ?: ""
                    if (photoUrl.isNotEmpty()) {
                        Glide.with(this@QueueTrackerActivity)
                            .load(photoUrl)
                            .placeholder(R.mipmap.ic_launcher_round)
                            .into(binding.ivDoctorPhoto)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setupQueueListener(doctorId: String, yourToken: Int) {
        listenerRegistration?.remove()
        
        listenerRegistration = db.collection("queues").document(doctorId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w("QueueTracker", "Listen failed.", e)
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    val currentTokenVal = snapshot.getLong("currentToken")?.toInt() ?: 0
                    binding.tvCurrentToken.text = currentTokenVal.toString()

                    val patientsAhead = java.lang.Math.max(0, yourToken - currentTokenVal)
                    binding.tvPatientsAhead.text = patientsAhead.toString()

                    val estMinutes = patientsAhead * slotDuration
                    binding.tvEstWaitTime.text = "$estMinutes mins"

                    if (currentTokenVal == yourToken) {
                        Toast.makeText(this@QueueTrackerActivity, "It's your turn now! Please proceed to the clinic.", Toast.LENGTH_LONG).show()
                    }
                } else {
                    // No queue started yet by doctor
                    binding.tvCurrentToken.text = "0"
                    val patientsAhead = yourToken
                    binding.tvPatientsAhead.text = patientsAhead.toString()
                    val estMinutes = patientsAhead * slotDuration
                    binding.tvEstWaitTime.text = "$estMinutes mins"
                }
            }
    }

    override fun onDestroy() {
        super.onDestroy()
        listenerRegistration?.remove()
    }
}
