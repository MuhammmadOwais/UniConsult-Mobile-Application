package com.example.uniconsult.ui.patient

import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.uniconsult.data.model.AppointmentModel
import com.example.uniconsult.databinding.ItemRecordBinding

class RecordAdapter(private val records: List<AppointmentModel>) :
    RecyclerView.Adapter<RecordAdapter.RecordViewHolder>() {

    inner class RecordViewHolder(val binding: ItemRecordBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(appointment: AppointmentModel) {
            binding.tvDate.text = appointment.date
            binding.tvDoctor.text = "Doctor: ${appointment.doctorName}"
            binding.tvReason.text = "Issue: ${appointment.reason}"
            binding.tvDiagnosis.text = appointment.diagnosis.ifEmpty { "Pending" }
            binding.tvPrescription.text = appointment.medicines.ifEmpty { "Pending" }

            binding.btnViewDigitalPrescription.setOnClickListener {
                val context = binding.root.context
                val intent = Intent(context, DigitalPrescriptionActivity::class.java)
                intent.putExtra("APPOINTMENT_ID", appointment.id)
                context.startActivity(intent)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecordViewHolder {
        val binding = ItemRecordBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RecordViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecordViewHolder, position: Int) {
        holder.bind(records[position])
    }

    override fun getItemCount(): Int = records.size
}
