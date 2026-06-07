package com.example.uniconsult.ui.auth

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.R
import com.example.uniconsult.databinding.ActivityDoctorProfileSetupBinding
import com.example.uniconsult.ui.doctor.DoctorDashboardActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class DoctorProfileSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDoctorProfileSetupBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var selectedImageUri: Uri? = null
    private var startHour = 9
    private var startMinute = 0
    private var endHour = 17
    private var endMinute = 0

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            binding.ivProfilePhoto.setImageURI(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDoctorProfileSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Not authenticated", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupPhotoPicker()
        setupDropdowns()
        setupTimePickers()
        setupInputWatchers()

        binding.btnSaveProfile.setOnClickListener {
            saveDoctorProfile(currentUser.uid)
        }
    }

    private fun setupPhotoPicker() {
        binding.cvProfilePhoto.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }
    }

    private fun setupDropdowns() {
        val cities = arrayOf("Karachi", "Lahore", "Islamabad", "Rawalpindi", "Faisalabad", "Multan", "Peshawar", "Quetta", "Sialkot", "Gujranwala")
        val cityAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, cities)
        binding.etCity.setAdapter(cityAdapter)

        val durations = arrayOf("10 minutes", "15 minutes", "20 minutes", "30 minutes")
        val durationAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, durations)
        binding.etDuration.setAdapter(durationAdapter)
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

    private fun setupInputWatchers() {
        binding.etBio.doAfterTextChanged { binding.tilBio.error = null }
        binding.etExperience.doAfterTextChanged { binding.tilExperience.error = null }
        binding.etQualifications.doAfterTextChanged { binding.tilQualifications.error = null }
        binding.etClinicAddress.doAfterTextChanged { binding.tilClinicAddress.error = null }
        binding.etCity.doAfterTextChanged { binding.tilCity.error = null }
        binding.etDuration.doAfterTextChanged { binding.tilDuration.error = null }
    }

    private fun saveDoctorProfile(uid: String) {
        val bio = binding.etBio.text.toString().trim()
        val experience = binding.etExperience.text.toString().trim()
        val qualifications = binding.etQualifications.text.toString().trim()
        val fee = binding.etFee.text.toString().trim()
        val clinicAddress = binding.etClinicAddress.text.toString().trim()
        val city = binding.etCity.text.toString().trim()
        val durationStr = binding.etDuration.text.toString().trim()
        val startTimeStr = binding.etStartTime.text.toString().trim()
        val endTimeStr = binding.etEndTime.text.toString().trim()

        var isValid = true

        // Validate Profile Photo
        if (selectedImageUri == null) {
            Toast.makeText(this, "Profile photo is required", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        // Validate Bio
        if (bio.length > 1000) {
            binding.tilBio.error = "Bio limit is 1000 characters"
            isValid = false
        }

        // Validate Experience
        if (experience.isEmpty()) {
            binding.tilExperience.error = "Experience is required"
            isValid = false
        } else {
            val expVal = experience.toIntOrNull()
            if (expVal == null || expVal < 0 || expVal > 60) {
                binding.tilExperience.error = "Experience must be between 0 and 60 years"
                isValid = false
            }
        }

        // Validate Fee
        if (fee.isEmpty()) {
            binding.tilFee.error = "Fee is required"
            isValid = false
        } else {
            val feeVal = fee.toIntOrNull()
            if (feeVal == null || feeVal < 100) {
                binding.tilFee.error = "Fee must be at least 100 PKR"
                isValid = false
            }
        }

        // Validate Qualifications
        if (qualifications.isEmpty()) {
            binding.tilQualifications.error = "Qualifications are required"
            isValid = false
        } else if (qualifications.length > 500) {
            binding.tilQualifications.error = "Limit qualifications to 500 characters"
            isValid = false
        }

        // Validate Clinic Address
        if (clinicAddress.isEmpty()) {
            binding.tilClinicAddress.error = "Clinic Address is required"
            isValid = false
        } else if (clinicAddress.length < 10) {
            binding.tilClinicAddress.error = "Address must be at least 10 characters"
            isValid = false
        }

        // Validate City
        if (city.isEmpty()) {
            binding.tilCity.error = "Please select your city"
            isValid = false
        }

        // Validate Available Days
        val availableDays = mutableListOf<String>()
        val dayCheckboxes = arrayOf(
            Pair(binding.cbMon, "Monday"),
            Pair(binding.cbTue, "Tuesday"),
            Pair(binding.cbWed, "Wednesday"),
            Pair(binding.cbThu, "Thursday"),
            Pair(binding.cbFri, "Friday"),
            Pair(binding.cbSat, "Saturday"),
            Pair(binding.cbSun, "Sunday")
        )
        for ((checkbox, dayName) in dayCheckboxes) {
            if (checkbox.isChecked) {
                availableDays.add(dayName)
            }
        }
        if (availableDays.isEmpty()) {
            Toast.makeText(this, "Select at least 1 available day", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        // Validate Hours
        if (startTimeStr.isEmpty()) {
            binding.tilStartTime.error = "Start time is required"
            isValid = false
        }
        if (endTimeStr.isEmpty()) {
            binding.tilEndTime.error = "End time is required"
            isValid = false
        }
        if (startTimeStr.isNotEmpty() && endTimeStr.isNotEmpty()) {
            val startMin = startHour * 60 + startMinute
            val endMin = endHour * 60 + endMinute
            if (startMin >= endMin) {
                binding.tilEndTime.error = "End time must be after start time"
                isValid = false
            }
        }

        // Validate Duration
        if (durationStr.isEmpty()) {
            binding.tilDuration.error = "Select slot duration"
            isValid = false
        }

        if (!isValid) return

        val durationVal = when (durationStr) {
            "10 minutes" -> 10
            "15 minutes" -> 15
            "20 minutes" -> 20
            "30 minutes" -> 30
            else -> 15
        }

        binding.btnSaveProfile.isEnabled = false
        binding.btnSaveProfile.text = "Uploading Image..."

        lifecycleScope.launch {
            try {
                // Upload photo to Cloudinary
                val secureUrl = CloudinaryUploader.uploadImage(this@DoctorProfileSetupActivity, selectedImageUri!!)
                    ?: throw Exception("Cloudinary image upload failed. Verify network or credentials.")

                binding.btnSaveProfile.text = "Saving Settings..."

                // Update users collection
                db.collection("users").document(uid).update(
                    mapOf(
                        "profilePhotoUrl" to secureUrl,
                        "profileComplete" to true
                    )
                ).await()

                // Update doctors collection
                val doctorData = mapOf(
                    "bio" to bio,
                    "experience" to experience,
                    "qualifications" to qualifications,
                    "fee" to fee,
                    "clinicAddress" to clinicAddress,
                    "city" to city,
                    "availableDays" to availableDays,
                    "startTime" to startTimeStr,
                    "endTime" to endTimeStr,
                    "slotDuration" to durationVal,
                    "profilePhotoUrl" to secureUrl,
                    "status" to "verified" // Approved verified doctor status
                )
                db.collection("doctors").document(uid).update(doctorData).await()

                // Auto-generate time slots in Firestore for the next 7 days based on hours and slot duration
                val calendar = Calendar.getInstance()
                val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                for (i in 0 until 7) {
                    val dateStr = sdfDate.format(calendar.time)
                    val dayOfWeekName = calendar.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.US)
                    if (availableDays.contains(dayOfWeekName)) {
                        // Generate slots for this day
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
                        // Store: doctors/{uid}/slots/{date}
                        db.collection("doctors").document(uid)
                            .collection("slots").document(dateStr)
                            .set(mapOf("slots" to slotsList)).await()
                    }
                    calendar.add(Calendar.DAY_OF_YEAR, 1)
                }

                Toast.makeText(this@DoctorProfileSetupActivity, "Profile and schedule configured successfully!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this@DoctorProfileSetupActivity, DoctorDashboardActivity::class.java))
                finish()

            } catch (e: Exception) {
                e.printStackTrace()
                binding.btnSaveProfile.isEnabled = true
                binding.btnSaveProfile.text = "Save Schedule & Profile"
                Toast.makeText(this@DoctorProfileSetupActivity, "Failed to save profile: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
