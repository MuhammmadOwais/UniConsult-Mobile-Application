package com.example.uniconsult.ui.auth

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.MainActivity
import com.example.uniconsult.R
import com.example.uniconsult.data.model.UserModel
import com.example.uniconsult.data.repository.UserRepository
import com.example.uniconsult.databinding.ActivityProfileSetupBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ProfileSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileSetupBinding
    private val userRepository = UserRepository()
    private var selectedImageUri: Uri? = null
    private var dobDate: Date? = null
    private val calendar = Calendar.getInstance()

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
        binding = ActivityProfileSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Not authenticated", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupPhotoPicker()
        setupDatePicker()
        setupBloodGroupDropdown()
        setupPhonePrefill(currentUser)
        setupInputWatchers()

        binding.btnSaveProfile.setOnClickListener {
            saveUserProfile(currentUser.uid, currentUser.email ?: "")
        }
    }

    private fun setupPhotoPicker() {
        binding.cvProfilePhoto.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }
    }

    private fun setupDatePicker() {
        binding.etDob.setOnClickListener {
            showDatePicker()
        }
    }

    private fun showDatePicker() {
        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val selectedCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                dobDate = selectedCal.time
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                binding.etDob.setText(sdf.format(dobDate!!))
                binding.tilDob.error = null
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePickerDialog.datePicker.maxDate = System.currentTimeMillis()
        datePickerDialog.show()
    }

    private fun setupBloodGroupDropdown() {
        val bloodGroups = arrayOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            bloodGroups
        )
        binding.etBloodGroup.setAdapter(adapter)
    }

    private fun setupPhonePrefill(currentUser: com.google.firebase.auth.FirebaseUser) {
        val phoneNumber = currentUser.phoneNumber
        if (!phoneNumber.isNullOrEmpty()) {
            binding.etPhone.setText(phoneNumber)
            binding.etPhone.isEnabled = false
            binding.tilPhone.isEnabled = false
        }
    }

    private fun setupInputWatchers() {
        binding.etFullName.doAfterTextChanged {
            binding.tilFullName.error = null
        }
        binding.etPhone.doAfterTextChanged {
            binding.tilPhone.error = null
        }
        binding.etChronicConditions.doAfterTextChanged {
            binding.tilChronicConditions.error = null
        }
        binding.rgGender.setOnCheckedChangeListener { _, _ ->
            // Clear any general gender toast indicators if needed
        }
    }

    private fun saveUserProfile(uid: String, email: String) {
        val name = binding.etFullName.text.toString().trim()
        val dobStr = binding.etDob.text.toString().trim()
        val bloodGroup = binding.etBloodGroup.text.toString().trim()
        val phoneInput = binding.etPhone.text.toString().trim()
        val chronic = binding.etChronicConditions.text.toString().trim()

        var isValid = true

        // Validate Full Name
        val nameRegex = Regex("^[a-zA-Z\\s]{3,100}$")
        if (name.isEmpty()) {
            binding.tilFullName.error = "Full Name is required"
            isValid = false
        } else if (!name.matches(nameRegex)) {
            binding.tilFullName.error = "Name must be 3-100 characters and contain only letters"
            isValid = false
        }

        // Validate DOB
        var calculatedAge = 0
        if (dobStr.isEmpty() || dobDate == null) {
            binding.tilDob.error = "Date of birth is required"
            isValid = false
        } else {
            val today = Calendar.getInstance()
            val birth = Calendar.getInstance().apply { time = dobDate!! }
            calculatedAge = today.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
            if (today.get(Calendar.DAY_OF_YEAR) < birth.get(Calendar.DAY_OF_YEAR)) {
                calculatedAge--
            }
            if (calculatedAge < 1 || calculatedAge > 120) {
                binding.tilDob.error = "Age must be between 1 and 120 years"
                isValid = false
            }
        }

        // Validate Gender RadioGroup
        val gender = when (binding.rgGender.checkedRadioButtonId) {
            R.id.rbMale -> "Male"
            R.id.rbFemale -> "Female"
            R.id.rbOther -> "Other"
            else -> ""
        }
        if (gender.isEmpty()) {
            Toast.makeText(this, "Please select your gender", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        // Validate Phone Number if not signed up via Phone Auth (checked by field enabled state)
        var finalPhone = phoneInput
        if (binding.etPhone.isEnabled) {
            if (phoneInput.isEmpty()) {
                binding.tilPhone.error = "Phone number is required"
                isValid = false
            } else {
                val defaultPrefix = CountryPhoneHelper.getDefaultCountryPrefix(this)
                val formattedPhone = CountryPhoneHelper.formatPhoneNumber(phoneInput, defaultPrefix)
                val digitsOnly = formattedPhone.replace(Regex("[^0-9]"), "")
                if (digitsOnly.length !in 7..15) {
                    binding.tilPhone.error = "Please enter a valid phone number"
                    isValid = false
                } else {
                    finalPhone = formattedPhone
                }
            }
        }

        // Validate Chronic Conditions limit
        if (chronic.length > 500) {
            binding.tilChronicConditions.error = "Limit to 500 characters"
            isValid = false
        }

        if (!isValid) return

        binding.btnSaveProfile.isEnabled = false
        binding.btnSaveProfile.text = "Saving Profile..."

        lifecycleScope.launch {
            var profilePhotoUrl = ""

            // Upload profile photo to Firebase Storage if selected
            if (selectedImageUri != null) {
                try {
                    val storageRef = FirebaseStorage.getInstance().getReference("profiles/$uid/avatar.jpg")
                    storageRef.putFile(selectedImageUri!!).await()
                    profilePhotoUrl = storageRef.downloadUrl.await().toString()
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(this@ProfileSetupActivity, "Image upload failed. Continuing...", Toast.LENGTH_SHORT).show()
                }
            }

            val userModel = UserModel(
                uid = uid,
                name = name,
                email = email,
                age = calculatedAge.toString(),
                dob = dobStr,
                gender = gender,
                bloodGroup = bloodGroup,
                chronicConditions = chronic,
                phone = finalPhone,
                profilePhotoUrl = profilePhotoUrl,
                role = "patient",
                profileComplete = true
            )

            val success = userRepository.saveUser(userModel)
            binding.btnSaveProfile.isEnabled = true
            binding.btnSaveProfile.text = getString(R.string.btn_save_profile)

            if (success) {
                Toast.makeText(this@ProfileSetupActivity, "Profile Saved", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this@ProfileSetupActivity, MainActivity::class.java))
                finish()
            } else {
                Toast.makeText(this@ProfileSetupActivity, "Failed to save profile", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
