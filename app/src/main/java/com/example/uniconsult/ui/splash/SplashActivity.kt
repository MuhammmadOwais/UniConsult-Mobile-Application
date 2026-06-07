package com.example.uniconsult.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.MainActivity
import com.example.uniconsult.data.repository.UserRepository
import com.example.uniconsult.databinding.ActivitySplashBinding
import com.example.uniconsult.ui.auth.LoginActivity
import com.example.uniconsult.ui.auth.ProfileSetupActivity
import com.example.uniconsult.ui.auth.RoleSelectionActivity
import com.example.uniconsult.ui.doctor.DoctorDashboardActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SplashActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySplashBinding
    private val userRepository = UserRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        lifecycleScope.launch {
            delay(2000) // Show logo for 2 seconds per spec
            
            val currentUser = FirebaseAuth.getInstance().currentUser
            if (currentUser != null) {
                // User is logged in, fetch their profile from Firestore
                val userModel = userRepository.getUser(currentUser.uid)
                if (userModel != null) {
                    if (userModel.role.isEmpty()) {
                        startActivity(Intent(this@SplashActivity, RoleSelectionActivity::class.java))
                    } else if (userModel.role == "doctor") {
                        if (userModel.profileComplete) {
                            startActivity(Intent(this@SplashActivity, DoctorDashboardActivity::class.java))
                        } else {
                            // Check if they finished doctor credentials setup
                            val docSnapshot = FirebaseFirestore.getInstance()
                                .collection("doctors").document(currentUser.uid).get().await()
                            if (docSnapshot.exists()) {
                                startActivity(Intent(this@SplashActivity, com.example.uniconsult.ui.auth.DoctorProfileSetupActivity::class.java))
                            } else {
                                startActivity(Intent(this@SplashActivity, com.example.uniconsult.ui.auth.DoctorSignupActivity::class.java))
                            }
                        }
                    } else { // patient
                        if (userModel.profileComplete) {
                            startActivity(Intent(this@SplashActivity, MainActivity::class.java))
                        } else {
                            startActivity(Intent(this@SplashActivity, ProfileSetupActivity::class.java))
                        }
                    }
                } else {
                    // Firestore doc doesn't exist, go to role selection
                    startActivity(Intent(this@SplashActivity, RoleSelectionActivity::class.java))
                }
            } else {
                // Not logged in -> Check onboarding status
                val sharedPreferences = getSharedPreferences("app_prefs", MODE_PRIVATE)
                val onboardingSeen = sharedPreferences.getBoolean("onboarding_seen", false)
                if (onboardingSeen) {
                    startActivity(Intent(this@SplashActivity, LoginActivity::class.java))
                } else {
                    startActivity(Intent(this@SplashActivity, com.example.uniconsult.ui.onboarding.OnboardingActivity::class.java))
                }
            }
            finish()
        }
    }
}
