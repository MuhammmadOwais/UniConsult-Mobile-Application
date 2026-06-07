package com.example.uniconsult.ui.patient

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.R
import com.example.uniconsult.data.repository.AppointmentRepository
import com.example.uniconsult.databinding.ActivityAppointmentHistoryBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class AppointmentHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAppointmentHistoryBinding
    private val appointmentRepository = AppointmentRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAppointmentHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivBack.setOnClickListener {
            finish()
        }
        
        loadHistory()
        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.navigation_appointments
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
                R.id.navigation_appointments -> true
                R.id.navigation_records -> {
                    startActivity(android.content.Intent(this, HealthRecordsActivity::class.java))
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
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

    private fun loadHistory() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        lifecycleScope.launch {
            val appointments = appointmentRepository.getAppointmentsForPatient(uid)
            if (appointments.isEmpty()) {
                Toast.makeText(this@AppointmentHistoryActivity, "No appointments found.", Toast.LENGTH_SHORT).show()
            }
            binding.rvAppointments.adapter = RecordAdapter(appointments)
        }
    }
}
