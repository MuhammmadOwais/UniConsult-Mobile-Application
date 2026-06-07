package com.example.uniconsult.ui.patient

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.uniconsult.data.model.AppointmentModel
import com.example.uniconsult.data.repository.AppointmentRepository
import com.example.uniconsult.databinding.ActivityDigitalPrescriptionBinding
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileOutputStream

class DigitalPrescriptionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDigitalPrescriptionBinding
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDigitalPrescriptionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val appointmentId = intent.getStringExtra("APPOINTMENT_ID") ?: return

        binding.ivBack.setOnClickListener {
            finish()
        }

        lifecycleScope.launch {
            try {
                val doc = db.collection("appointments").document(appointmentId).get().await()
                val appointment = doc.toObject(AppointmentModel::class.java)
                if (appointment != null) {
                    val patientUser = com.example.uniconsult.data.repository.UserRepository().getUser(appointment.patientId)
                    binding.tvPatientName.text = "Patient: ${patientUser?.name ?: "User"}"
                    binding.tvDate.text = "Date: ${appointment.date}"
                    binding.tvDoctor.text = "Doctor: ${appointment.doctorName}"
                    binding.tvMedicines.text = appointment.medicines
                    binding.tvNotes.text = appointment.notes
                    binding.tvDoctorSign.text = "${appointment.doctorName}\nGeneral Physician"
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        binding.btnDownloadPdf.setOnClickListener {
            generatePdf()
        }
    }

    private fun generatePdf() {
        val view = binding.llPrescriptionContent
        
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(view.width, view.height, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        
        val canvas = page.canvas
        view.draw(canvas)
        
        pdfDocument.finishPage(page)

        val directory = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        val file = File(directory, "Prescription_${System.currentTimeMillis()}.pdf")

        try {
            pdfDocument.writeTo(FileOutputStream(file))
            Toast.makeText(this, "PDF saved to: ${file.absolutePath}", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to save PDF", Toast.LENGTH_SHORT).show()
        } finally {
            pdfDocument.close()
        }
    }
}
