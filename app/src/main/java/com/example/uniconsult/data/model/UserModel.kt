package com.example.uniconsult.data.model

data class UserModel(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val age: String = "",               // Calculated from DOB for compatibility
    val dob: String = "",               // Date of birth: "yyyy-MM-dd"
    val gender: String = "",            // "Male", "Female", or "Other"
    val bloodGroup: String = "",        // Optional
    val chronicConditions: String = "", // Optional
    val phone: String = "",             // Required if signed up via email
    val profilePhotoUrl: String = "",   // Optional download URL
    val role: String = "patient",       // "patient" or "doctor"
    val profileComplete: Boolean = false
)
