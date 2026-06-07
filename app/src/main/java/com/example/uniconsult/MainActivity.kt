package com.example.uniconsult

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.example.uniconsult.databinding.ActivityMainBinding
import com.example.uniconsult.databinding.ItemDoctorBinding
import com.example.uniconsult.data.repository.UserRepository
import com.example.uniconsult.data.repository.AppointmentRepository
import com.bumptech.glide.Glide
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val userRepository = UserRepository()
    private val appointmentRepository = AppointmentRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNearbyDoctors()
        setupClickListeners()
        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()
        loadUserProfile()
        checkUpcomingAppointments()
        setupHealthTip()
        // Reset selected bottom navigation item to home when returning to this screen
        binding.bottomNavigation.selectedItemId = R.id.navigation_home
    }

    private fun loadUserProfile() {
        val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser ?: return
        lifecycleScope.launch {
            val userModel = userRepository.getUser(currentUser.uid)
            if (userModel != null) {
                val calendar = Calendar.getInstance()
                val hour = calendar.get(Calendar.HOUR_OF_DAY)
                val timeGreeting = when {
                    hour in 0..11 -> "Good morning"
                    hour in 12..16 -> "Good afternoon"
                    else -> "Good evening"
                }
                
                val firstName = userModel.name.split(" ").firstOrNull() ?: userModel.name
                binding.tvGreeting.text = "$timeGreeting, $firstName"
                
                if (userModel.profilePhotoUrl.isNotEmpty()) {
                    Glide.with(this@MainActivity)
                        .load(userModel.profilePhotoUrl)
                        .placeholder(R.mipmap.ic_launcher_round)
                        .into(binding.ivProfilePic)
                }
            }
        }
    }

    private fun setupHealthTip() {
        val tips = listOf(
            "Drink at least 8 glasses of water daily to stay hydrated and keep your energy levels high.",
            "A 30-minute daily walk can drastically improve cardiovascular health and reduce stress.",
            "Ensure you get 7-8 hours of quality sleep to let your brain and body fully recover.",
            "Eat more green leafy vegetables to support your immune system and digestive tract.",
            "Take regular 5-minute stretch breaks if you sit at a desk for long hours.",
            "Limit sugary beverages and opt for fresh juices or green tea instead.",
            "Practice deep breathing or mindfulness for 5 minutes daily to improve mental health."
        )
        val calendar = Calendar.getInstance()
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        binding.tvHealthTip.text = tips[dayOfWeek % tips.size]
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> true
                R.id.navigation_search -> {
                    startActivity(Intent(this, com.example.uniconsult.ui.patient.DoctorSearchActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }
                R.id.navigation_appointments -> {
                    startActivity(Intent(this, com.example.uniconsult.ui.patient.AppointmentHistoryActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }
                R.id.navigation_records -> {
                    startActivity(Intent(this, com.example.uniconsult.ui.patient.HealthRecordsActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }
                R.id.navigation_profile -> {
                    startActivity(Intent(this, com.example.uniconsult.ui.auth.ProfileSetupActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }
                else -> false
            }
        }
    }

    private fun setupNearbyDoctors() {
        lifecycleScope.launch {
            val users = appointmentRepository.getDoctors()
            val doctors = users.map { user ->
                val details = appointmentRepository.getDoctorDetails(user.uid)
                val specialty = details?.get("specialty") as? String ?: "General Physician"
                val feeVal = details?.get("fee") ?: "1500"
                val fee = "Rs. $feeVal"
                DoctorModel(user.uid, user.name, specialty, "5.0", fee, user.profilePhotoUrl)
            }.toMutableList()

            if (doctors.isEmpty()) {
                doctors.add(DoctorModel("dummy_doc", "Dr. Ahmed Khan (Dummy)", "General Physician", "4.8", "Rs. 1500", ""))
            }

            binding.rvNearbyDoctors.adapter = DoctorAdapter(doctors)
        }
    }

    private fun checkUpcomingAppointments() {
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: return
        
        lifecycleScope.launch {
            val appointments = appointmentRepository.getAppointmentsForPatient(uid)
            val upcoming = appointments.firstOrNull { it.status == "Upcoming" }
            if (upcoming != null) {
                binding.cvUpcomingAppointment.visibility = android.view.View.VISIBLE
                binding.tvDoctorName.text = upcoming.doctorName
                binding.tvSpecialty.text = upcoming.reason
                binding.tvAppointmentTime.text = "${upcoming.time} - ${upcoming.date}"
                binding.tvAppointmentToken.text = "Token #${upcoming.tokenNumber}"
            } else {
                binding.cvUpcomingAppointment.visibility = android.view.View.GONE
            }
        }
    }

    private fun setupClickListeners() {
        binding.cvFindDoctor.setOnClickListener {
            startActivity(Intent(this, com.example.uniconsult.ui.patient.DoctorSearchActivity::class.java))
        }
        
        binding.tvSeeAllDoctors.setOnClickListener {
            startActivity(Intent(this, com.example.uniconsult.ui.patient.DoctorSearchActivity::class.java))
        }
        
        binding.cvMyAppointments.setOnClickListener {
            startActivity(Intent(this, com.example.uniconsult.ui.patient.AppointmentHistoryActivity::class.java))
        }

        binding.cvHealthRecords.setOnClickListener {
            startActivity(Intent(this, com.example.uniconsult.ui.patient.HealthRecordsActivity::class.java))
        }

        binding.cvSymptomChecker.setOnClickListener {
            startActivity(Intent(this, com.example.uniconsult.ui.patient.AiChatActivity::class.java))
        }

        binding.cvUpcomingAppointment.setOnClickListener {
            startActivity(Intent(this, com.example.uniconsult.ui.patient.QueueTrackerActivity::class.java))
        }
    }
}

data class DoctorModel(
    val uid: String,
    val name: String,
    val specialty: String,
    val rating: String,
    val fee: String,
    val profilePhotoUrl: String = ""
)

class DoctorAdapter(private val doctors: List<DoctorModel>) :
    RecyclerView.Adapter<DoctorAdapter.DoctorViewHolder>() {

    inner class DoctorViewHolder(val binding: ItemDoctorBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(doctor: DoctorModel) {
            binding.tvDoctorName.text = doctor.name
            binding.tvDoctorSpecialty.text = doctor.specialty
            binding.tvDoctorRating.text = doctor.rating
            binding.tvDoctorFee.text = doctor.fee
            
            if (doctor.profilePhotoUrl.isNotEmpty()) {
                Glide.with(binding.root.context)
                    .load(doctor.profilePhotoUrl)
                    .placeholder(R.mipmap.ic_launcher_round)
                    .into(binding.ivDoctorImage)
            } else {
                binding.ivDoctorImage.setImageResource(R.mipmap.ic_launcher_round)
            }
            
            binding.root.setOnClickListener {
                val context = binding.root.context
                val intent = Intent(context, com.example.uniconsult.ui.patient.DoctorProfileActivity::class.java)
                intent.putExtra("DOCTOR_UID", doctor.uid)
                context.startActivity(intent)
            }
            
            binding.btnBook.setOnClickListener {
                val context = binding.root.context
                val intent = Intent(context, com.example.uniconsult.ui.patient.BookAppointmentActivity::class.java)
                intent.putExtra("DOCTOR_UID", doctor.uid)
                intent.putExtra("DOCTOR_NAME", doctor.name)
                context.startActivity(intent)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DoctorViewHolder {
        val binding = ItemDoctorBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DoctorViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DoctorViewHolder, position: Int) {
        holder.bind(doctors[position])
    }

    override fun getItemCount(): Int = doctors.size
}