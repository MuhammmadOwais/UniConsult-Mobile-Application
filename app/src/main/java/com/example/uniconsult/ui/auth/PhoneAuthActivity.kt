package com.example.uniconsult.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.MainActivity
import com.example.uniconsult.data.repository.UserRepository
import com.example.uniconsult.databinding.ActivityPhoneAuthBinding
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class PhoneAuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPhoneAuthBinding
    private val userRepository = UserRepository()
    private lateinit var auth: FirebaseAuth
    private var storedVerificationId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPhoneAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // Fetch and show country code prefix automatically
        val defaultPrefix = CountryPhoneHelper.getDefaultCountryPrefix(this)
        binding.tilPhone.prefixText = defaultPrefix

        // Clear error text dynamically when user starts typing
        binding.etPhone.doAfterTextChanged {
            binding.tilPhone.error = null
        }
        binding.etOtp.doAfterTextChanged {
            binding.tilOtp.error = null
        }

        binding.btnSendOtp.setOnClickListener {
            val phoneInput = binding.etPhone.text.toString().trim()
            if (phoneInput.isEmpty()) {
                binding.tilPhone.error = "Please enter phone number"
                return@setOnClickListener
            }
            
            // Format phone number with country prefix
            val formattedPhone = CountryPhoneHelper.formatPhoneNumber(phoneInput, defaultPrefix)
            
            // Validate final digit length (E.164 without '+' should be 7 to 15 digits)
            val digitsOnly = formattedPhone.replace(Regex("[^0-9]"), "")
            if (digitsOnly.length !in 7..15) {
                binding.tilPhone.error = "Please enter a valid phone number"
                return@setOnClickListener
            }

            binding.progressBar.visibility = View.VISIBLE
            sendVerificationCode(formattedPhone)
        }

        binding.btnVerifyOtp.setOnClickListener {
            val code = binding.etOtp.text.toString().trim()
            if (code.isEmpty()) {
                binding.tilOtp.error = "Please enter OTP"
                return@setOnClickListener
            }
            if (code.length != 6) {
                binding.tilOtp.error = "OTP must be 6 digits"
                return@setOnClickListener
            }
            if (storedVerificationId != null) {
                binding.progressBar.visibility = View.VISIBLE
                val credential = PhoneAuthProvider.getCredential(storedVerificationId!!, code)
                signInWithPhoneAuthCredential(credential)
            }
        }
    }

    private fun sendVerificationCode(number: String) {
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(number)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(this)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    private val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            binding.progressBar.visibility = View.GONE
            signInWithPhoneAuthCredential(credential)
        }

        override fun onVerificationFailed(e: FirebaseException) {
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this@PhoneAuthActivity, "Verification failed: ${e.message}", Toast.LENGTH_LONG).show()
        }

        override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
            binding.progressBar.visibility = View.GONE
            storedVerificationId = verificationId
            
            // Switch UI to OTP input
            binding.tilPhone.visibility = View.GONE
            binding.btnSendOtp.visibility = View.GONE
            binding.tvSubtitle.text = "Enter the 6-digit code sent to your phone."
            
            binding.tilOtp.visibility = View.VISIBLE
            binding.btnVerifyOtp.visibility = View.VISIBLE
            
            Toast.makeText(this@PhoneAuthActivity, "OTP Sent", Toast.LENGTH_SHORT).show()
        }
    }

    private fun signInWithPhoneAuthCredential(credential: PhoneAuthCredential) {
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                binding.progressBar.visibility = View.GONE
                if (task.isSuccessful) {
                    routeUser(auth.currentUser?.uid ?: "")
                } else {
                    Toast.makeText(this, "Authentication failed.", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun routeUser(uid: String) {
        lifecycleScope.launch {
            try {
                val user = userRepository.getUser(uid)
                if (user != null) {
                    if (user.role.isEmpty()) {
                        startActivity(Intent(this@PhoneAuthActivity, RoleSelectionActivity::class.java))
                    } else if (user.role == "doctor") {
                        if (user.profileComplete) {
                            startActivity(Intent(this@PhoneAuthActivity, com.example.uniconsult.ui.doctor.DoctorDashboardActivity::class.java))
                        } else {
                            val docSnapshot = FirebaseFirestore.getInstance()
                                .collection("doctors").document(uid).get().await()
                            if (docSnapshot.exists()) {
                                startActivity(Intent(this@PhoneAuthActivity, DoctorProfileSetupActivity::class.java))
                            } else {
                                startActivity(Intent(this@PhoneAuthActivity, DoctorSignupActivity::class.java))
                            }
                        }
                    } else { // patient
                        if (user.profileComplete) {
                            startActivity(Intent(this@PhoneAuthActivity, MainActivity::class.java))
                        } else {
                            startActivity(Intent(this@PhoneAuthActivity, ProfileSetupActivity::class.java))
                        }
                    }
                } else {
                    // Create base doc and open role selection
                    FirebaseFirestore.getInstance().collection("users").document(uid).set(
                        mapOf(
                            "uid" to uid,
                            "email" to (auth.currentUser?.email ?: ""),
                            "name" to (auth.currentUser?.displayName ?: ""),
                            "phone" to (auth.currentUser?.phoneNumber ?: ""),
                            "role" to "",
                            "profileComplete" to false
                        ),
                        SetOptions.merge()
                    ).await()
                    startActivity(Intent(this@PhoneAuthActivity, RoleSelectionActivity::class.java))
                }
                finish()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@PhoneAuthActivity, "Routing failed", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
