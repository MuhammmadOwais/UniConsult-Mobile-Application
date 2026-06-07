package com.example.uniconsult.ui.patient

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.uniconsult.R
import com.example.uniconsult.data.repository.AppointmentRepository
import com.example.uniconsult.data.repository.UserRepository
import com.example.uniconsult.databinding.ActivityDoctorProfileBinding
import kotlinx.coroutines.launch

class DoctorProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDoctorProfileBinding
    private val userRepository = UserRepository()
    private val appointmentRepository = AppointmentRepository()
    private var doctorUid: String? = null
    private var doctorName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDoctorProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        doctorUid = intent.getStringExtra("DOCTOR_UID")

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        binding.btnBook.setOnClickListener {
            if (!doctorUid.isNullOrEmpty()) {
                val intent = Intent(this, BookAppointmentActivity::class.java)
                intent.putExtra("DOCTOR_UID", doctorUid)
                intent.putExtra("DOCTOR_NAME", doctorName)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Doctor information missing.", Toast.LENGTH_SHORT).show()
            }
        }

        loadDoctorProfile()
    }

    private fun loadDoctorProfile() {
        val uid = doctorUid ?: return
        lifecycleScope.launch {
            try {
                val user = userRepository.getUser(uid)
                val details = appointmentRepository.getDoctorDetails(uid)
                if (user != null) {
                    doctorName = user.name
                    binding.tvDoctorName.text = user.name
                    binding.toolbar.title = user.name

                    if (user.profilePhotoUrl.isNotEmpty()) {
                        Glide.with(this@DoctorProfileActivity)
                            .load(user.profilePhotoUrl)
                            .placeholder(R.mipmap.ic_launcher_round)
                            .into(binding.ivDoctorPhoto)
                    }

                    if (details != null) {
                        val specialty = details["specialty"] as? String ?: "General Physician"
                        val experience = details["experience"]?.toString() ?: "0"
                        binding.tvDoctorSpecialty.text = "$specialty | $experience Years Exp"
                        
                        val bio = details["bio"] as? String ?: "No biography details available."
                        binding.tvAboutDoctor.text = bio
                        
                        val feeVal = details["fee"]?.toString() ?: "1500"
                        binding.tvDoctorFee.text = "Rs. $feeVal"
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@DoctorProfileActivity, "Failed to load doctor profile", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
