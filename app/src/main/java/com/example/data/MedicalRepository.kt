package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

class MedicalRepository(private val dao: MedicalDao) {

    // Patients
    val allPatientsFlow: Flow<List<PatientEntity>> = dao.getAllPatientsFlow()

    suspend fun insertPatient(patient: PatientEntity): Int {
        return withContext(Dispatchers.IO) {
            dao.insertPatient(patient).toInt()
        }
    }

    suspend fun getPatientById(id: Int): PatientEntity? {
        return withContext(Dispatchers.IO) {
            dao.getPatientById(id)
        }
    }

    suspend fun getAllPatients(): List<PatientEntity> {
        return withContext(Dispatchers.IO) {
            dao.getAllPatients()
        }
    }

    // Doctors
    val allDoctorsFlow: Flow<List<DoctorEntity>> = dao.getAllDoctorsFlow()

    suspend fun getDoctorById(id: String): DoctorEntity? {
        return withContext(Dispatchers.IO) {
            dao.getDoctorById(id)
        }
    }

    suspend fun insertDoctor(doctor: DoctorEntity) {
        withContext(Dispatchers.IO) {
            dao.insertDoctor(doctor)
        }
    }

    suspend fun ensureDoctorsPrepopulated() {
        withContext(Dispatchers.IO) {
            val docs = dao.getAllDoctors()
            if (docs.isEmpty()) {
                val prePopulatedDoctors = listOf(
                    DoctorEntity(
                        id = "DOC-1",
                        name = "Dr. Sophia Martinez",
                        specialty = "Cardiologist",
                        email = "sophia.martinez@careshare.org",
                        phone = "+1 (555) 102-3921",
                        room = "Building A, Room 302"
                    ),
                    DoctorEntity(
                        id = "DOC-2",
                        name = "Dr. Alexander Chen",
                        specialty = "Pediatrician",
                        email = "alex.chen@careshare.org",
                        phone = "+1 (555) 104-9843",
                        room = "Building B, Room 105"
                    ),
                    DoctorEntity(
                        id = "DOC-3",
                        name = "Dr. Olivia Vance",
                        specialty = "Neurologist",
                        email = "olivia.vance@careshare.org",
                        phone = "+1 (555) 108-7212",
                        room = "Building A, Room 410"
                    ),
                    DoctorEntity(
                        id = "DOC-4",
                        name = "Dr. Liam Gallagher",
                        specialty = "General Physician",
                        email = "liam.gallagher@careshare.org",
                        phone = "+1 (555) 101-7731",
                        room = "Building C, Room 220"
                    ),
                    DoctorEntity(
                        id = "DOC-5",
                        name = "Dr. Elena Rostova",
                        specialty = "Orthopedic Surgeon",
                        email = "elena.rostova@careshare.org",
                        phone = "+1 (555) 103-6110",
                        room = "Building B, Room 112"
                    )
                )
                dao.insertDoctors(prePopulatedDoctors)
            }
        }
    }

    // Appointments
    suspend fun bookAppointment(appointment: AppointmentEntity): Int {
        return withContext(Dispatchers.IO) {
            dao.insertAppointment(appointment).toInt()
        }
    }

    suspend fun updateAppointment(appointment: AppointmentEntity) {
        withContext(Dispatchers.IO) {
            dao.updateAppointment(appointment)
        }
    }

    suspend fun getAppointmentById(id: Int): AppointmentEntity? {
        return withContext(Dispatchers.IO) {
            dao.getAppointmentById(id)
        }
    }

    fun getAppointmentsForPatient(patientId: Int): Flow<List<AppointmentEntity>> {
        return dao.getAppointmentsForPatientFlow(patientId)
    }

    fun getPendingAppointmentsForDoctor(doctorId: String): Flow<List<AppointmentEntity>> {
        return dao.getPendingAppointmentsForDoctorFlow(doctorId)
    }

    fun getTodaysAppointmentsForDoctor(doctorId: String, date: String): Flow<List<AppointmentEntity>> {
        return dao.getTodaysAppointmentsForDoctorFlow(doctorId, date)
    }

    fun getCompletedAppointmentsForPatient(patientId: Int): Flow<List<AppointmentEntity>> {
        return dao.getCompletedAppointmentsForPatientFlow(patientId)
    }

    fun getBilledAppointmentsForPatient(patientId: Int): Flow<List<AppointmentEntity>> {
        return dao.getBilledAppointmentsForPatientFlow(patientId)
    }

    fun getCompletedAppointmentsForDoctor(doctorId: String): Flow<List<AppointmentEntity>> {
        return dao.getCompletedAppointmentsForDoctorFlow(doctorId)
    }

    fun getAllCompletedAppointments(): Flow<List<AppointmentEntity>> {
        return dao.getAllCompletedAppointmentsFlow()
    }
}
