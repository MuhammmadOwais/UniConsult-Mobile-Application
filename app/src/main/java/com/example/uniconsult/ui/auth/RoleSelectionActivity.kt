package com.example.uniconsult.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.databinding.ActivityRoleSelectionBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class RoleSelectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRoleSelectionBinding
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRoleSelectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Not authenticated", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        binding.cvPatient.setOnClickListener {
            saveRoleAndNavigate(currentUser.uid, "patient")
        }

        binding.cvDoctor.setOnClickListener {
            saveRoleAndNavigate(currentUser.uid, "doctor")
        }
    }

    private fun saveRoleAndNavigate(uid: String, selectedRole: String) {
        binding.cvPatient.isEnabled = false
        binding.cvDoctor.isEnabled = false

        lifecycleScope.launch {
            try {
                val email = auth.currentUser?.email ?: ""
                val name = auth.currentUser?.displayName ?: ""
                val phone = auth.currentUser?.phoneNumber ?: ""

                // Merge-write to user collection to preserve existing data (like phone or name)
                db.collection("users").document(uid).set(
                    mapOf(
                        "uid" to uid,
                        "name" to name,
                        "email" to email,
                        "phone" to phone,
                        "role" to selectedRole,
                        "profileComplete" to false
                    ),
                    SetOptions.merge()
                ).await()

                if (selectedRole == "patient") {
                    startActivity(Intent(this@RoleSelectionActivity, ProfileSetupActivity::class.java))
                } else {
                    startActivity(Intent(this@RoleSelectionActivity, DoctorSignupActivity::class.java))
                }
                finish()
            } catch (e: Exception) {
                e.printStackTrace()
                binding.cvPatient.isEnabled = true
                binding.cvDoctor.isEnabled = true
                Toast.makeText(this@RoleSelectionActivity, "Error saving choice: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
