package com.example.uniconsult.data.model

data class AppointmentModel(
    val id: String = "",
    val patientId: String = "",
    val doctorId: String = "",
    val doctorName: String = "",
    val date: String = "",
    val time: String = "",
    val status: String = "Upcoming", // "Upcoming", "Completed", "Cancelled"
    val tokenNumber: Int = 0,
    val reason: String = "",
    val diagnosis: String = "",
    val medicines: String = "",
    val notes: String = ""
)
