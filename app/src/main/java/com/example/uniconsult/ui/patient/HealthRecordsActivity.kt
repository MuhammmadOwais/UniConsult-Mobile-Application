package com.example.uniconsult.ui.patient

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.R
import com.example.uniconsult.data.repository.AppointmentRepository
import com.example.uniconsult.databinding.ActivityHealthRecordsBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class HealthRecordsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHealthRecordsBinding
    private val appointmentRepository = AppointmentRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHealthRecordsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivBack.setOnClickListener {
            finish()
        }
        
        loadRecords()
        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.navigation_records
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    startActivity(android.content.Intent(this, com.example.uniconsult.MainActivity::class.java))
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.navigation_search -> {
                    startActivity(android.content.Intent(this, DoctorSearchActivity::class.java))
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.navigation_appointments -> {
                    startActivity(android.content.Intent(this, AppointmentHistoryActivity::class.java))
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.navigation_records -> true
                R.id.navigation_profile -> {
                    startActivity(android.content.Intent(this, com.example.uniconsult.ui.auth.ProfileSetupActivity::class.java))
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    private fun loadRecords() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        lifecycleScope.launch {
            val appointments = appointmentRepository.getAppointmentsForPatient(uid)
            val completedRecords = appointments.filter { it.status == "Completed" }
            if (completedRecords.isEmpty()) {
                Toast.makeText(this@HealthRecordsActivity, "No completed health records found.", Toast.LENGTH_SHORT).show()
            }
            binding.rvRecords.adapter = RecordAdapter(completedRecords)
        }
    }
}
