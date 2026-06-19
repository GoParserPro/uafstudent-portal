package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicalDao {

    // --- Patients ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPatient(patient: PatientEntity): Long

    @Query("SELECT * FROM patients WHERE id = :id")
    suspend fun getPatientById(id: Int): PatientEntity?

    @Query("SELECT * FROM patients")
    fun getAllPatientsFlow(): Flow<List<PatientEntity>>

    @Query("SELECT * FROM patients")
    suspend fun getAllPatients(): List<PatientEntity>


    // --- Doctors ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoctor(doctor: DoctorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoctors(doctors: List<DoctorEntity>)

    @Query("SELECT * FROM doctors")
    fun getAllDoctorsFlow(): Flow<List<DoctorEntity>>

    @Query("SELECT * FROM doctors")
    suspend fun getAllDoctors(): List<DoctorEntity>

    @Query("SELECT * FROM doctors WHERE id = :id")
    suspend fun getDoctorById(id: String): DoctorEntity?


    // --- Appointments ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: AppointmentEntity): Long

    @Update
    suspend fun updateAppointment(appointment: AppointmentEntity)

    @Query("SELECT * FROM appointments WHERE id = :id")
    suspend fun getAppointmentById(id: Int): AppointmentEntity?

    @Query("SELECT * FROM appointments WHERE patientId = :patientId ORDER BY id DESC")
    fun getAppointmentsForPatientFlow(patientId: Int): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE doctorId = :doctorId ORDER BY id DESC")
    fun getAppointmentsForDoctorFlow(doctorId: String): Flow<List<AppointmentEntity>>

    // Pending appointments for a doctor
    @Query("SELECT * FROM appointments WHERE doctorId = :doctorId AND status = 'PENDING' ORDER BY id DESC")
    fun getPendingAppointmentsForDoctorFlow(doctorId: String): Flow<List<AppointmentEntity>>

    // Today's appointments for a doctor
    @Query("SELECT * FROM appointments WHERE doctorId = :doctorId AND date = :date ORDER BY id DESC")
    fun getTodaysAppointmentsForDoctorFlow(doctorId: String, date: String): Flow<List<AppointmentEntity>>

    // Treatment History for Patient: completed appointments
    @Query("SELECT * FROM appointments WHERE patientId = :patientId AND status = 'COMPLETED' ORDER BY id DESC")
    fun getCompletedAppointmentsForPatientFlow(patientId: Int): Flow<List<AppointmentEntity>>

    // Bills History for Patient: any completed appointment where isBilled = 1
    @Query("SELECT * FROM appointments WHERE patientId = :patientId AND status = 'COMPLETED' AND isBilled = 1 ORDER BY id DESC")
    fun getBilledAppointmentsForPatientFlow(patientId: Int): Flow<List<AppointmentEntity>>

    // List of completed appointments for doctor to view treatment history of all his treated patients
    @Query("SELECT * FROM appointments WHERE doctorId = :doctorId AND status = 'COMPLETED' ORDER BY id DESC")
    fun getCompletedAppointmentsForDoctorFlow(doctorId: String): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE status = 'COMPLETED' ORDER BY id DESC")
    fun getAllCompletedAppointmentsFlow(): Flow<List<AppointmentEntity>>
}
