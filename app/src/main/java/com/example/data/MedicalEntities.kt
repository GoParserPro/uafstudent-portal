package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "patients")
data class PatientEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val email: String,
    val phone: String,
    val age: Int,
    val gender: String,
    val bloodGroup: String
)

@Entity(tableName = "doctors")
data class DoctorEntity(
    @PrimaryKey val id: String, // e.g. "DOC-1"
    val name: String,
    val specialty: String,
    val email: String,
    val phone: String,
    val room: String
)

@Entity(tableName = "appointments")
data class AppointmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val patientId: Int,
    val doctorId: String,
    val date: String, // Format: YYYY-MM-DD
    val timeSlot: String, // e.g., "09:00 AM"
    val status: String, // "PENDING", "ACCEPTED", "REJECTED", "COMPLETED"
    val symptoms: String,
    val prescription: String = "",
    val disease: String = "",
    val progress: String = "",
    val billAmount: Double = 0.0,
    val isBilled: Boolean = false
)
