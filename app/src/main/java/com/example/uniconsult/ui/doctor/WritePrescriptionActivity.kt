package com.example.uniconsult.ui.doctor

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.data.repository.AppointmentRepository
import com.example.uniconsult.databinding.ActivityWritePrescriptionBinding
import kotlinx.coroutines.launch

class WritePrescriptionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWritePrescriptionBinding
    private val appointmentRepository = AppointmentRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWritePrescriptionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val appointmentId = intent.getStringExtra("APPOINTMENT_ID")
        val patientName = intent.getStringExtra("PATIENT_NAME") ?: "Unknown Patient"
        val reason = intent.getStringExtra("REASON") ?: "No reason provided"

        binding.tvPatientName.text = "Patient: $patientName"
        binding.tvReason.text = "Issue: $reason"

        binding.ivBack.setOnClickListener {
            finish()
        }

        binding.btnSavePrescription.setOnClickListener {
            val diagnosis = binding.etDiagnosis.text?.toString() ?: ""
            val medicines = binding.etMedicines.text?.toString() ?: ""
            val notes = binding.etNotes.text?.toString() ?: ""

            if (appointmentId.isNullOrEmpty()) {
                Toast.makeText(this, "Error: Invalid Appointment ID", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.btnSavePrescription.isEnabled = false

            lifecycleScope.launch {
                val success = appointmentRepository.completeAppointment(appointmentId, diagnosis, medicines, notes)
                binding.btnSavePrescription.isEnabled = true
                if (success) {
                    Toast.makeText(this@WritePrescriptionActivity, "Prescription sent to Patient!", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    Toast.makeText(this@WritePrescriptionActivity, "Failed to save prescription.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
