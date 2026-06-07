package com.example.uniconsult.ui.patient

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.R
import com.example.uniconsult.DoctorAdapter
import com.example.uniconsult.DoctorModel
import com.example.uniconsult.data.repository.AppointmentRepository
import com.example.uniconsult.databinding.ActivityDoctorSearchBinding
import kotlinx.coroutines.launch

class DoctorSearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDoctorSearchBinding
    private val appointmentRepository = AppointmentRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDoctorSearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivBack.setOnClickListener {
            finish()
        }

        setupDoctorsList()
        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.navigation_search
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    startActivity(Intent(this, com.example.uniconsult.MainActivity::class.java))
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.navigation_search -> true
                R.id.navigation_appointments -> {
                    startActivity(Intent(this, AppointmentHistoryActivity::class.java))
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.navigation_records -> {
                    startActivity(Intent(this, HealthRecordsActivity::class.java))
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.navigation_profile -> {
                    startActivity(Intent(this, com.example.uniconsult.ui.auth.ProfileSetupActivity::class.java))
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupDoctorsList() {
        lifecycleScope.launch {
            val users = appointmentRepository.getDoctors()
            if (users.isEmpty()) {
                Toast.makeText(this@DoctorSearchActivity, "No doctors found.", Toast.LENGTH_SHORT).show()
            }
            
            val doctors = users.map { user ->
                val details = appointmentRepository.getDoctorDetails(user.uid)
                val specialty = details?.get("specialty") as? String ?: "General Physician"
                val feeVal = details?.get("fee") ?: "1500"
                val fee = "Rs. $feeVal"
                DoctorModel(user.uid, user.name, specialty, "5.0 (0 reviews)", fee, user.profilePhotoUrl)
            }.toMutableList()

            // If empty, add a dummy so the UI isn't totally blank for demo
            if (doctors.isEmpty()) {
                doctors.add(DoctorModel("dummy_doc", "Dr. Ahmed Khan (Dummy)", "General Physician", "4.8", "Rs. 1500", ""))
            }

            val adapter = DoctorAdapter(doctors)
            binding.rvDoctors.adapter = adapter
        }
    }
}
