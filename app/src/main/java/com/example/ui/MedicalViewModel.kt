package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MedicalViewModel(
    application: Application,
    private val repository: MedicalRepository
) : AndroidViewModel(application) {

    // --- State Values ---
    val patients = repository.allPatientsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val doctors = repository.allDoctorsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Navigation and UX State
    private val _currentView = MutableStateFlow("ROLE_SELECTOR") // ROLE_SELECTOR, PATIENT_SELECT, PATIENT_CREATE, PATIENT_DASHBOARD, DOCTOR_SELECT, DOCTOR_DASHBOARD
    val currentView: StateFlow<String> = _currentView.asStateFlow()

    // Patient Tab Routing: "PROFILE", "BOOKING", "TREATMENTS", "BILLS"
    private val _patientTab = MutableStateFlow("PROFILE")
    val patientTab: StateFlow<String> = _patientTab.asStateFlow()

    // Doctor Tab Routing: "PROFILE", "PENDING", "TODAY", "HISTORY_UPDATE", "PATIENT_HISTORY"
    private val _doctorTab = MutableStateFlow("PROFILE")
    val doctorTab: StateFlow<String> = _doctorTab.asStateFlow()

    // Selected Users
    private val _currentPatient = MutableStateFlow<PatientEntity?>(null)
    val currentPatient: StateFlow<PatientEntity?> = _currentPatient.asStateFlow()

    private val _currentDoctor = MutableStateFlow<DoctorEntity?>(null)
    val currentDoctor: StateFlow<DoctorEntity?> = _currentDoctor.asStateFlow()

    // Mock/Current Date
    private val _currentDateString = MutableStateFlow("2026-06-19")
    val currentDateString: StateFlow<String> = _currentDateString.asStateFlow()

    // Active Selection for History Update
    private val _editingAppointment = MutableStateFlow<AppointmentEntity?>(null)
    val editingAppointment: StateFlow<AppointmentEntity?> = _editingAppointment.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDoctorsPrepopulated()
        }
    }

    // --- Query flows based on selected user IDs ---
    val patientAppointments: Flow<List<AppointmentEntity>> = _currentPatient.flatMapLatest { patient ->
        if (patient != null) repository.getAppointmentsForPatient(patient.id)
        else flowOf(emptyList())
    }

    val patientTreatments: Flow<List<AppointmentEntity>> = _currentPatient.flatMapLatest { patient ->
        if (patient != null) repository.getCompletedAppointmentsForPatient(patient.id)
        else flowOf(emptyList())
    }

    val patientBills: Flow<List<AppointmentEntity>> = _currentPatient.flatMapLatest { patient ->
        if (patient != null) repository.getBilledAppointmentsForPatient(patient.id)
        else flowOf(emptyList())
    }

    val doctorPendingAppointments: Flow<List<AppointmentEntity>> = _currentDoctor.flatMapLatest { doc ->
        if (doc != null) repository.getPendingAppointmentsForDoctor(doc.id)
        else flowOf(emptyList())
    }

    val doctorTodaysAppointments: Flow<List<AppointmentEntity>> = combine(_currentDoctor, _currentDateString) { doc, date ->
        doc to date
    }.flatMapLatest { (doc, date) ->
        if (doc != null) repository.getTodaysAppointmentsForDoctor(doc.id, date)
        else flowOf(emptyList())
    }

    val doctorPatientHistories: Flow<List<AppointmentEntity>> = _currentDoctor.flatMapLatest { doc ->
        if (doc != null) repository.getCompletedAppointmentsForDoctor(doc.id)
        else flowOf(emptyList())
    }

    // --- Actions ---

    fun navigateTo(viewName: String) {
        _currentView.value = viewName
    }

    fun setPatientTab(tabName: String) {
        _patientTab.value = tabName
    }

    fun setDoctorTab(tabName: String) {
        _doctorTab.value = tabName
    }

    fun setDate(date: String) {
        _currentDateString.value = date
    }

    fun selectPatient(patient: PatientEntity) {
        _currentPatient.value = patient
        _patientTab.value = "PROFILE"
        _currentView.value = "PATIENT_DASHBOARD"
    }

    fun selectDoctor(doctor: DoctorEntity) {
        _currentDoctor.value = doctor
        _doctorTab.value = "PROFILE"
        _currentView.value = "DOCTOR_DASHBOARD"
    }

    fun createPatient(name: String, email: String, phone: String, age: Int, gender: String, bloodGroup: String) {
        viewModelScope.launch {
            val patient = PatientEntity(
                name = name,
                email = email,
                phone = phone,
                age = age,
                gender = gender,
                bloodGroup = bloodGroup
            )
            val newId = repository.insertPatient(patient)
            val fullPatient = patient.copy(id = newId)
            selectPatient(fullPatient)
        }
    }

    fun bookAppointment(doctorId: String, date: String, timeslot: String, symptoms: String) {
        viewModelScope.launch {
            val patient = _currentPatient.value ?: return@launch
            val appointment = AppointmentEntity(
                patientId = patient.id,
                doctorId = doctorId,
                date = date,
                timeSlot = timeslot,
                status = "PENDING",
                symptoms = symptoms
            )
            repository.bookAppointment(appointment)
            _patientTab.value = "PROFILE" // Navigate back to profile where the booked appointments can be viewed
        }
    }

    fun acceptAppointment(appointment: AppointmentEntity) {
        viewModelScope.launch {
            val updated = appointment.copy(status = "ACCEPTED")
            repository.updateAppointment(updated)
        }
    }

    fun rejectAppointment(appointment: AppointmentEntity) {
        viewModelScope.launch {
            val updated = appointment.copy(status = "REJECTED")
            repository.updateAppointment(updated)
        }
    }

    fun startHistoryUpdate(appointment: AppointmentEntity) {
        _editingAppointment.value = appointment
        _doctorTab.value = "HISTORY_UPDATE"
    }

    fun completeHistoryUpdate(prescription: String, disease: String, progress: String) {
        viewModelScope.launch {
            val appt = _editingAppointment.value ?: return@launch
            val updated = appt.copy(
                prescription = prescription,
                disease = disease,
                progress = progress,
                status = "COMPLETED" // Mark as completed for doctor to generate bill or patient to see details
            )
            repository.updateAppointment(updated)
            _editingAppointment.value = null
            _doctorTab.value = "TODAY" // Return to today's appointments or dashboard
        }
    }

    fun generateBill(appointment: AppointmentEntity, amount: Double) {
        viewModelScope.launch {
            val updated = appointment.copy(
                billAmount = amount,
                isBilled = true
            )
            repository.updateAppointment(updated)
        }
    }

    fun logout() {
        _currentPatient.value = null
        _currentDoctor.value = null
        _currentView.value = "ROLE_SELECTOR"
    }

    class Factory(
        private val application: Application,
        private val repository: MedicalRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MedicalViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return MedicalViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
