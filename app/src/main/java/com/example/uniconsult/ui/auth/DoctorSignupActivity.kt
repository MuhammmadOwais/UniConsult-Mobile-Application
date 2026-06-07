package com.example.uniconsult.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.data.model.UserModel
import com.example.uniconsult.data.repository.UserRepository
import com.example.uniconsult.databinding.ActivityDoctorSignupBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class DoctorSignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDoctorSignupBinding
    private val userRepository = UserRepository()
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDoctorSignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupSpecialtyDropdown()
        setupPhonePrefix()
        setupInputWatchers()

        val currentUser = auth.currentUser
        if (currentUser != null) {
            // Already logged in - credentials setup mode
            binding.tilEmail.visibility = android.view.View.GONE
            binding.tilPassword.visibility = android.view.View.GONE
            binding.tvBackToLogin.visibility = android.view.View.GONE
            binding.tvTitle.text = "Credentials Setup"
            binding.tvSubtitle.text = "Enter your professional details to set up your profile."
            binding.btnSignup.text = "Save & Continue"

            // Pre-fill name and phone
            binding.etFullName.setText(currentUser.displayName)
            if (!currentUser.phoneNumber.isNullOrEmpty()) {
                val defaultPrefix = CountryPhoneHelper.getDefaultCountryPrefix(this)
                val formattedNum = currentUser.phoneNumber!!.replace(defaultPrefix, "")
                binding.etPhone.setText(formattedNum)
                binding.etPhone.isEnabled = false
                binding.tilPhone.isEnabled = false
            }
        }

        binding.btnSignup.setOnClickListener {
            registerDoctor()
        }

        binding.tvBackToLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun setupSpecialtyDropdown() {
        val specialties = arrayOf(
            "General Physician", "Cardiologist", "Dermatologist", 
            "Pediatrician", "Gynecologist", "Orthopedic", 
            "Neurologist", "Ophthalmologist", "ENT Specialist"
        )
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            specialties
        )
        binding.etSpecialty.setAdapter(adapter)
    }

    private fun setupPhonePrefix() {
        val defaultPrefix = CountryPhoneHelper.getDefaultCountryPrefix(this)
        binding.tilPhone.prefixText = defaultPrefix
    }

    private fun setupInputWatchers() {
        binding.etFullName.doAfterTextChanged { binding.tilFullName.error = null }
        binding.etLicenseNo.doAfterTextChanged { binding.tilLicenseNo.error = null }
        binding.etSpecialty.doAfterTextChanged { binding.tilSpecialty.error = null }
        binding.etHospitalName.doAfterTextChanged { binding.tilHospitalName.error = null }
        binding.etCnic.doAfterTextChanged { binding.tilCnic.error = null }
        binding.etEmail.doAfterTextChanged { binding.tilEmail.error = null }
        binding.etPassword.doAfterTextChanged { binding.tilPassword.error = null }
        binding.etPhone.doAfterTextChanged { binding.tilPhone.error = null }
    }

    private fun registerDoctor() {
        val name = binding.etFullName.text.toString().trim()
        val license = binding.etLicenseNo.text.toString().trim()
        val specialty = binding.etSpecialty.text.toString().trim()
        val hospital = binding.etHospitalName.text.toString().trim()
        val cnic = binding.etCnic.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val phoneInput = binding.etPhone.text.toString().trim()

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

        // Validate Medical License
        if (license.isEmpty()) {
            binding.tilLicenseNo.error = "Medical License is required"
            isValid = false
        } else if (license.length < 5) {
            binding.tilLicenseNo.error = "License must be at least 5 characters"
            isValid = false
        }

        // Validate Specialty
        if (specialty.isEmpty()) {
            binding.tilSpecialty.error = "Please select a specialty"
            isValid = false
        }

        // Validate Hospital
        if (hospital.isEmpty()) {
            binding.tilHospitalName.error = "Hospital / Clinic Name is required"
            isValid = false
        } else if (hospital.length < 3) {
            binding.tilHospitalName.error = "Hospital Name must be at least 3 characters"
            isValid = false
        }

        // Validate CNIC
        if (cnic.isEmpty()) {
            binding.tilCnic.error = "CNIC is required"
            isValid = false
        } else if (cnic.length != 13 || !cnic.all { it.isDigit() }) {
            binding.tilCnic.error = "CNIC must be exactly 13 digits"
            isValid = false
        }

        // Validate Email & Password (only if registering new account)
        if (auth.currentUser == null) {
            if (email.isEmpty()) {
                binding.tilEmail.error = "Email is required"
                isValid = false
            } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.tilEmail.error = "Please enter a valid email address"
                isValid = false
            }

            val passwordRegex = Regex("^(?=.*[A-Z])(?=.*[0-9])(?=.*[@#$%^&+=!]).{8,}$")
            if (password.isEmpty()) {
                binding.tilPassword.error = "Password is required"
                isValid = false
            } else if (!password.matches(passwordRegex)) {
                binding.tilPassword.error = "Password must be min 8 characters with 1 uppercase, 1 number, and 1 special character"
                isValid = false
            }
        }

        // Validate Phone
        var formattedPhone = phoneInput
        if (phoneInput.isEmpty()) {
            binding.tilPhone.error = "Phone number is required"
            isValid = false
        } else {
            val defaultPrefix = CountryPhoneHelper.getDefaultCountryPrefix(this)
            val formatResult = CountryPhoneHelper.formatPhoneNumber(phoneInput, defaultPrefix)
            val digitsOnly = formatResult.replace(Regex("[^0-9]"), "")
            if (digitsOnly.length !in 7..15) {
                binding.tilPhone.error = "Please enter a valid phone number"
                isValid = false
            } else {
                formattedPhone = formatResult
            }
        }

        if (!isValid) return

        binding.btnSignup.isEnabled = false
        binding.btnSignup.text = "Submitting..."

        lifecycleScope.launch {
            try {
                val currentUser = auth.currentUser
                val uid: String
                val finalEmail: String

                if (currentUser != null) {
                    uid = currentUser.uid
                    finalEmail = currentUser.email ?: ""
                } else {
                    // Create FirebaseAuth account
                    val result = auth.createUserWithEmailAndPassword(email, password).await()
                    uid = result.user?.uid ?: throw Exception("Auth UID creation failed")
                    finalEmail = email
                }

                // Write to users collection
                val userModel = UserModel(
                    uid = uid,
                    name = name,
                    email = finalEmail,
                    phone = formattedPhone,
                    role = "doctor",
                    profileComplete = false
                )
                userRepository.saveUser(userModel)

                // Write to doctors collection
                val doctorData = mapOf(
                    "uid" to uid,
                    "licenseNo" to license,
                    "specialty" to specialty,
                    "hospitalName" to hospital,
                    "cnic" to cnic,
                    "status" to "verified",
                    "createdAt" to com.google.firebase.Timestamp.now()
                )
                db.collection("doctors").document(uid).set(doctorData).await()

                if (currentUser != null) {
                    Toast.makeText(this@DoctorSignupActivity, "Credentials saved! Complete your profile.", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this@DoctorSignupActivity, DoctorProfileSetupActivity::class.java))
                } else {
                    Toast.makeText(this@DoctorSignupActivity, "Application submitted! Pending admin approval.", Toast.LENGTH_LONG).show()
                    auth.signOut()
                    startActivity(Intent(this@DoctorSignupActivity, LoginActivity::class.java))
                }
                finish()

            } catch (e: Exception) {
                e.printStackTrace()
                binding.btnSignup.isEnabled = true
                binding.btnSignup.text = if (auth.currentUser != null) "Save & Continue" else "Apply as Doctor"
                Toast.makeText(this@DoctorSignupActivity, "Registration failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
