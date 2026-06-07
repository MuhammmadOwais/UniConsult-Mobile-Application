package com.example.uniconsult.ui.doctor

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.uniconsult.R
import com.example.uniconsult.data.model.AppointmentModel
import com.example.uniconsult.data.repository.AppointmentRepository
import com.example.uniconsult.data.repository.DoctorRepository
import com.example.uniconsult.data.repository.UserRepository
import com.example.uniconsult.databinding.ActivityDoctorDashboardBinding
import com.example.uniconsult.databinding.ItemQueuePatientBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class DoctorDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDoctorDashboardBinding
    private val appointmentRepository = AppointmentRepository()
    private val doctorRepository = DoctorRepository()
    private val userRepository = UserRepository()
    private var currentAppointment: AppointmentModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDoctorDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupClickListeners()
    }

    override fun onResume() {
        super.onResume()
        loadDoctorProfile()
        loadAppointments()
    }

    private fun loadDoctorProfile() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        lifecycleScope.launch {
            try {
                val user = userRepository.getUser(uid)
                if (user != null) {
                    binding.tvGreeting.text = "Dr. ${user.name.split(" ").firstOrNull() ?: user.name}"
                    if (user.profilePhotoUrl.isNotEmpty()) {
                        Glide.with(this@DoctorDashboardActivity)
                            .load(user.profilePhotoUrl)
                            .placeholder(R.mipmap.ic_launcher_round)
                            .into(binding.ivProfilePic)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun setupClickListeners() {
        binding.cvManageSchedule.setOnClickListener {
            startActivity(Intent(this, ManageScheduleActivity::class.java))
        }

        binding.cvMyPatients.setOnClickListener {
            Toast.makeText(this, "Coming Soon", Toast.LENGTH_SHORT).show()
        }

        binding.btnStartConsultation.setOnClickListener {
            val appointment = currentAppointment
            if (appointment != null) {
                lifecycleScope.launch {
                    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
                    // Update patient queue tracker instantly
                    doctorRepository.updateCurrentQueueToken(uid, appointment.tokenNumber)
                    
                    // Fetch patient name for prescription intent
                    val patientUser = userRepository.getUser(appointment.patientId)
                    val patientName = patientUser?.name ?: "Patient User"
                    
                    val intent = Intent(this@DoctorDashboardActivity, WritePrescriptionActivity::class.java)
                    intent.putExtra("APPOINTMENT_ID", appointment.id)
                    intent.putExtra("PATIENT_NAME", patientName)
                    intent.putExtra("REASON", appointment.reason)
                    startActivity(intent)
                }
            } else {
                Toast.makeText(this, "No patient currently selected.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadAppointments() {
        lifecycleScope.launch {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            if (uid != null) {
                val appointments = appointmentRepository.getUpcomingAppointmentsForDoctor(uid)
                if (appointments.isNotEmpty()) {
                    // First appointment is current patient
                    currentAppointment = appointments[0]
                    
                    // Fetch patient name dynamically
                    launch {
                        val patientUser = userRepository.getUser(currentAppointment!!.patientId)
                        binding.tvPatientName.text = patientUser?.name ?: "Patient"
                    }

                    binding.tvPatientReason.text = currentAppointment?.reason
                    binding.tvPatientToken.text = "Token #${currentAppointment?.tokenNumber}"
                    
                    // Show the rest in the queue
                    val queue = appointments.drop(1)
                    binding.rvPatientQueue.adapter = QueuePatientAdapter(queue, lifecycleScope, userRepository)
                    binding.cvCurrentPatient.visibility = View.VISIBLE
                } else {
                    currentAppointment = null
                    binding.cvCurrentPatient.visibility = View.GONE
                    binding.rvPatientQueue.adapter = QueuePatientAdapter(emptyList(), lifecycleScope, userRepository)
                    Toast.makeText(this@DoctorDashboardActivity, "No upcoming appointments", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

class QueuePatientAdapter(
    private val appointments: List<AppointmentModel>,
    private val coroutineScope: kotlinx.coroutines.CoroutineScope,
    private val userRepository: UserRepository
) : RecyclerView.Adapter<QueuePatientAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemQueuePatientBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(appointment: AppointmentModel) {
            binding.tvToken.text = appointment.tokenNumber.toString()
            binding.tvReason.text = appointment.reason
            
            binding.tvPatientName.text = "Loading..."
            coroutineScope.launch {
                val user = userRepository.getUser(appointment.patientId)
                binding.tvPatientName.text = user?.name ?: "Patient"
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemQueuePatientBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(appointments[position])
    }

    override fun getItemCount(): Int = appointments.size
}
