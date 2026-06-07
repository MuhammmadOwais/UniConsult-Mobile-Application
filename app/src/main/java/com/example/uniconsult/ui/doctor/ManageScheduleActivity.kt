package com.example.uniconsult.ui.doctor

import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.R
import com.example.uniconsult.databinding.ActivityManageScheduleBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ManageScheduleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityManageScheduleBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var selectedDate: String = ""
    private var startHour = 9
    private var startMinute = 0
    private var endHour = 17
    private var endMinute = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityManageScheduleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivBack.setOnClickListener {
            finish()
        }

        // Initialize selectedDate to today
        val calendar = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        selectedDate = sdf.format(calendar.time)

        binding.calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            selectedDate = String.format(Locale.US, "%d-%02d-%02d", year, month + 1, dayOfMonth)
            loadExistingScheduleForDate()
        }

        setupTimePickers()

        binding.btnSaveSchedule.setOnClickListener {
            saveScheduleForDate()
        }

        loadExistingScheduleForDate()
    }

    private fun setupTimePickers() {
        binding.etStartTime.setOnClickListener {
            TimePickerDialog(this, { _, hourOfDay, minute ->
                startHour = hourOfDay
                startMinute = minute
                binding.etStartTime.setText(String.format(Locale.US, "%02d:%02d", hourOfDay, minute))
                binding.tilStartTime.error = null
            }, startHour, startMinute, true).show()
        }

        binding.etEndTime.setOnClickListener {
            TimePickerDialog(this, { _, hourOfDay, minute ->
                endHour = hourOfDay
                endMinute = minute
                binding.etEndTime.setText(String.format(Locale.US, "%02d:%02d", hourOfDay, minute))
                binding.tilEndTime.error = null
            }, endHour, endMinute, true).show()
        }
    }

    private fun loadExistingScheduleForDate() {
        val uid = auth.currentUser?.uid ?: return
        lifecycleScope.launch {
            try {
                val docRef = db.collection("doctors").document(uid)
                    .collection("slots").document(selectedDate)
                val snapshot = docRef.get().await()

                if (snapshot.exists()) {
                    val slots = snapshot.get("slots") as? List<Map<String, Any>> ?: emptyList()
                    binding.switchAvailable.isChecked = slots.isNotEmpty()
                    if (slots.isNotEmpty()) {
                        val firstSlot = slots.first()["time"]?.toString() ?: "09:00"
                        val lastSlot = slots.last()["time"]?.toString() ?: "17:00"
                        binding.etStartTime.setText(firstSlot)
                        binding.etEndTime.setText(lastSlot)
                        
                        // Parse hours
                        val firstParts = firstSlot.split(":")
                        if (firstParts.size == 2) {
                            startHour = firstParts[0].toIntOrNull() ?: 9
                            startMinute = firstParts[1].toIntOrNull() ?: 0
                        }
                        val lastParts = lastSlot.split(":")
                        if (lastParts.size == 2) {
                            endHour = lastParts[0].toIntOrNull() ?: 17
                            endMinute = lastParts[1].toIntOrNull() ?: 0
                        }
                    }
                } else {
                    // Default values
                    binding.switchAvailable.isChecked = true
                    binding.etStartTime.setText("09:00")
                    binding.etEndTime.setText("17:00")
                    startHour = 9
                    startMinute = 0
                    endHour = 17
                    endMinute = 0
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun saveScheduleForDate() {
        val uid = auth.currentUser?.uid ?: return
        val isAvailable = binding.switchAvailable.isChecked
        val startTimeStr = binding.etStartTime.text.toString().trim()
        val endTimeStr = binding.etEndTime.text.toString().trim()

        if (isAvailable) {
            val startMin = startHour * 60 + startMinute
            val endMin = endHour * 60 + endMinute
            if (startMin >= endMin) {
                binding.tilEndTime.error = "End time must be after start time"
                return
            }
        }

        binding.btnSaveSchedule.isEnabled = false
        binding.btnSaveSchedule.text = "Saving..."

        lifecycleScope.launch {
            try {
                val docRef = db.collection("doctors").document(uid)
                    .collection("slots").document(selectedDate)

                if (!isAvailable) {
                    // Doctor is unavailable on this date, clear all slots
                    docRef.set(mapOf("slots" to emptyList<Map<String, Any>>())).await()
                } else {
                    // Fetch doctor's default slot duration
                    val docSnapshot = db.collection("doctors").document(uid).get().await()
                    val durationVal = docSnapshot.getLong("slotDuration")?.toInt() ?: 15

                    // Generate slots for this date
                    val slotsList = mutableListOf<Map<String, Any>>()
                    var currentMin = startHour * 60 + startMinute
                    val endMin = endHour * 60 + endMinute
                    var slotId = 1
                    while (currentMin + durationVal <= endMin) {
                        val hour = currentMin / 60
                        val min = currentMin % 60
                        val timeStr = String.format(Locale.US, "%02d:%02d", hour, min)
                        slotsList.add(
                            mapOf(
                                "slotId" to slotId++,
                                "time" to timeStr,
                                "available" to true
                            )
                        )
                        currentMin += durationVal
                    }
                    docRef.set(mapOf("slots" to slotsList)).await()
                }

                Toast.makeText(this@ManageScheduleActivity, "Schedule updated successfully!", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                e.printStackTrace()
                binding.btnSaveSchedule.isEnabled = true
                binding.btnSaveSchedule.text = "Save Schedule"
                Toast.makeText(this@ManageScheduleActivity, "Failed to save schedule: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
