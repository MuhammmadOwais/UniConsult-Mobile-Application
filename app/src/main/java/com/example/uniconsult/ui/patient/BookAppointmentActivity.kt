package com.example.uniconsult.ui.patient

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.MainActivity
import com.example.uniconsult.R
import com.example.uniconsult.data.model.AppointmentModel
import com.example.uniconsult.data.repository.AppointmentRepository
import com.example.uniconsult.databinding.ActivityBookAppointmentBinding
import com.google.android.material.chip.Chip
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class BookAppointmentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBookAppointmentBinding
    private val appointmentRepository = AppointmentRepository()
    private val db = FirebaseFirestore.getInstance()

    private var doctorUid: String? = null
    private var doctorName: String = ""
    private var selectedDate: String = ""
    private var loadedSlotsList = listOf<Map<String, Any>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookAppointmentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        doctorUid = intent.getStringExtra("DOCTOR_UID")
        doctorName = intent.getStringExtra("DOCTOR_NAME") ?: "Doctor"

        binding.ivBack.setOnClickListener {
            finish()
        }

        // Initialize with today's date
        val calendar = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        selectedDate = sdf.format(calendar.time)

        // Set up Calendar listener
        binding.calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            selectedDate = String.format(Locale.US, "%d-%02d-%02d", year, month + 1, dayOfMonth)
            loadAvailableSlots()
        }

        binding.btnConfirmBooking.setOnClickListener {
            confirmBooking()
        }

        // Load slots for today on start
        loadAvailableSlots()
    }

    private fun loadAvailableSlots() {
        val docId = doctorUid ?: return
        binding.cgTimeSlots.removeAllViews()

        lifecycleScope.launch {
            try {
                val docRef = db.collection("doctors").document(docId)
                    .collection("slots").document(selectedDate)
                val snapshot = docRef.get().await()

                if (snapshot.exists()) {
                    val slots = snapshot.get("slots") as? List<Map<String, Any>> ?: emptyList()
                    loadedSlotsList = slots

                    var count = 0
                    for (slot in slots) {
                        val available = slot["available"] as? Boolean ?: false
                        if (available) {
                            val time = slot["time"] as? String ?: ""
                            val chip = Chip(this@BookAppointmentActivity).apply {
                                text = time
                                isCheckable = true
                                setChipBackgroundColorResource(R.color.white)
                                setTextColor(resources.getColor(R.color.textColor, null))
                            }
                            binding.cgTimeSlots.addView(chip)
                            count++
                        }
                    }

                    if (count == 0) {
                        showNoSlotsMessage()
                    }
                } else {
                    loadedSlotsList = emptyList()
                    showNoSlotsMessage()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@BookAppointmentActivity, "Failed to load slots: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showNoSlotsMessage() {
        val chip = Chip(this).apply {
            text = "No available slots on this date"
            isCheckable = false
            isEnabled = false
        }
        binding.cgTimeSlots.addView(chip)
    }

    private fun confirmBooking() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val docId = doctorUid ?: return

        val selectedChipId = binding.cgTimeSlots.checkedChipId
        if (selectedChipId == View.NO_ID) {
            Toast.makeText(this, "Please select a time slot.", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedChip = binding.cgTimeSlots.findViewById<Chip>(selectedChipId)
        val selectedTime = selectedChip.text.toString()
        val reason = binding.etVisitReason.text?.toString()?.trim() ?: ""

        if (reason.isEmpty()) {
            binding.etVisitReason.error = "Reason for visit is required"
            return
        }

        // Find the slot map
        val matchedSlot = loadedSlotsList.firstOrNull { it["time"] == selectedTime }
        if (matchedSlot == null) {
            Toast.makeText(this, "Selected slot is invalid.", Toast.LENGTH_SHORT).show()
            return
        }

        val slotId = (matchedSlot["slotId"] as? Number)?.toInt() ?: 1

        binding.btnConfirmBooking.isEnabled = false
        binding.btnConfirmBooking.text = "Booking..."

        lifecycleScope.launch {
            try {
                // Fetch fresh copy of slots to prevent race condition
                val docRef = db.collection("doctors").document(docId)
                    .collection("slots").document(selectedDate)
                val snapshot = docRef.get().await()

                if (!snapshot.exists()) {
                    throw Exception("Time slots no longer available.")
                }

                val slots = snapshot.get("slots") as? List<Map<String, Any>> ?: emptyList()
                val freshMatchedSlot = slots.firstOrNull { (it["slotId"] as? Number)?.toInt() == slotId }
                val available = freshMatchedSlot?.get("available") as? Boolean ?: false

                if (!freshMatchedSlot.isNullOrEmpty() && freshMatchedSlot != null && !available) {
                    Toast.makeText(this@BookAppointmentActivity, "This slot was just booked by another patient.", Toast.LENGTH_LONG).show()
                    binding.btnConfirmBooking.isEnabled = true
                    binding.btnConfirmBooking.text = "Confirm Booking"
                    loadAvailableSlots()
                    return@launch
                }

                // Update the slot availability to false
                val updatedSlots = slots.map { slot ->
                    val sId = (slot["slotId"] as? Number)?.toInt()
                    if (sId == slotId) {
                        slot.toMutableMap().apply { put("available", false) }
                    } else {
                        slot
                    }
                }

                docRef.update("slots", updatedSlots).await()

                // Book the appointment
                val appointment = AppointmentModel(
                    patientId = uid,
                    doctorId = docId,
                    doctorName = doctorName,
                    date = selectedDate,
                    time = selectedTime,
                    status = "Upcoming",
                    tokenNumber = slotId,
                    reason = reason
                )

                val success = appointmentRepository.bookAppointment(appointment)
                binding.btnConfirmBooking.isEnabled = true
                binding.btnConfirmBooking.text = "Confirm Booking"

                if (success) {
                    Toast.makeText(this@BookAppointmentActivity, "Booking Confirmed! Token #$slotId generated.", Toast.LENGTH_LONG).show()
                    val intent = Intent(this@BookAppointmentActivity, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                    startActivity(intent)
                    finish()
                } else {
                    // Rollback slot availability if booking failed
                    val rollbackSlots = slots.map { slot ->
                        val sId = (slot["slotId"] as? Number)?.toInt()
                        if (sId == slotId) {
                            slot.toMutableMap().apply { put("available", true) }
                        } else {
                            slot
                        }
                    }
                    docRef.update("slots", rollbackSlots).await()
                    Toast.makeText(this@BookAppointmentActivity, "Booking failed. Try again.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                binding.btnConfirmBooking.isEnabled = true
                binding.btnConfirmBooking.text = "Confirm Booking"
                Toast.makeText(this@BookAppointmentActivity, "Error booking appointment: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
