package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.util.Locale
import com.example.data.*
import com.example.ui.MedicalViewModel
import com.example.ui.theme.MyApplicationTheme

// --- Creative Clinical Material 3 Color Palette ---
val ClinicalTealPrimary = Color(0xFF00695C) // Deep Medical Teal
val ClinicalTealSecondary = Color(0xFF00897B) // Bright Clinical Teal
val ClinicalLightCard = Color(0xFFE0F2F1) // Soft Teal Background
val ClinicalDarkCard = Color(0xFF004D40) // Dark Medical Canvas
val ClinicalAmberAccent = Color(0xFFF57C00) // Warming orange accent for alerts/pending
val ClinicalPurpleAccent = Color(0xFF5E35B1) // Purple accent for bills
val ClinicalGreyBg = Color(0xFFF5F7FA) // Warm clinical light backdrop

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize SQLite Database & Repositories offline
        val database = MedicalDatabase.getDatabase(this)
        val repository = MedicalRepository(database.medicalDao())

        setContent {
            MyApplicationTheme {
                // Main Container wrapping standard Scaffold and Navigation
                MedicalManagementApp(
                    viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        factory = MedicalViewModel.Factory(application, repository)
                    )
                )
            }
        }
    }
}

@Composable
fun MedicalManagementApp(viewModel: MedicalViewModel) {
    val currentView by viewModel.currentView.collectAsState()
    val currentPatient by viewModel.currentPatient.collectAsState()
    val currentDoctor by viewModel.currentDoctor.collectAsState()
    val currentDateString by viewModel.currentDateString.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ClinicalGreyBg
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Elegant Global Dynamic Status Bar / Header Block
            HeaderBanner(
                title = "UAF Student Care Portal",
                subtitle = when (currentView) {
                    "PATIENT_DASHBOARD" -> "Patient Portal — ${currentPatient?.name ?: "Guest"}"
                    "DOCTOR_DASHBOARD" -> "Doctor Desk — ${currentDoctor?.name ?: "Consultant"}"
                    else -> "Enterprise Healthcare Suite"
                },
                currentView = currentView,
                currentDate = currentDateString,
                onDateChange = { newDate -> viewModel.setDate(newDate) },
                onLogout = { viewModel.logout() }
            )

            // Dynamic view loading depending on state-machine direction
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = currentView,
                    transitionSpec = {
                        slideInHorizontally { width -> width / 3 } + fadeIn() togetherWith
                                slideOutHorizontally { width -> -width / 3 } + fadeOut()
                    },
                    label = "ViewTransition"
                ) { viewState ->
                    when (viewState) {
                        "ROLE_SELECTOR" -> RoleSelectorView(
                            onEnterPatient = { viewModel.navigateTo("PATIENT_SELECT") },
                            onEnterDoctor = { viewModel.navigateTo("DOCTOR_SELECT") }
                        )

                        "PATIENT_SELECT" -> PatientSelectView(
                            viewModel = viewModel,
                            onBackToRole = { viewModel.navigateTo("ROLE_SELECTOR") }
                        )

                        "PATIENT_CREATE" -> PatientCreateView(
                            viewModel = viewModel,
                            onBackToSelect = { viewModel.navigateTo("PATIENT_SELECT") }
                        )

                        "PATIENT_DASHBOARD" -> PatientDashboardView(viewModel = viewModel)

                        "DOCTOR_SELECT" -> DoctorSelectView(
                            viewModel = viewModel,
                            onBackToRole = { viewModel.navigateTo("ROLE_SELECTOR") }
                        )

                        "DOCTOR_DASHBOARD" -> DoctorDashboardView(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

// --- GLOBAL APP TOP HEADLINE DESIGN ---
@Composable
fun HeaderBanner(
    title: String,
    subtitle: String,
    currentView: String,
    currentDate: String,
    onDateChange: (String) -> Unit,
    onLogout: () -> Unit
) {
    var showDatePickerDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars),
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        colors = CardDefaults.cardColors(containerColor = ClinicalTealPrimary),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.MedicalServices,
                        contentDescription = "Medical Icon",
                        tint = Color.White,
                        modifier = Modifier
                            .size(32.dp)
                            .background(ClinicalTealSecondary, CircleShape)
                            .padding(6.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = title,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Light,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Simulation Date Trigger
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ClinicalTealSecondary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .clickable { showDatePickerDialog = true }
                            .padding(end = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = "Timeline",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = currentDate,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }

                    if (currentView != "ROLE_SELECTOR" && currentView != "PATIENT_SELECT" && currentView != "DOCTOR_SELECT") {
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.2f), CircleShape)
                                .size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Logout,
                                contentDescription = "Logout",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePickerDialog) {
        Dialog(onDismissRequest = { showDatePickerDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Simulate Calendar Date",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = ClinicalTealPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "To test today's appointments, you can adjust the active system date. (Format: YYYY-MM-DD)",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    var dateInput by remember { mutableStateOf(currentDate) }
                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = { dateInput = it },
                        label = { Text("Standard Date") },
                        placeholder = { Text("2026-06-19") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showDatePickerDialog = false }) {
                            Text("Cancel", color = Color.Gray)
                        }
                        Button(
                            onClick = {
                                if (dateInput.isNotBlank()) {
                                    onDateChange(dateInput.trim())
                                }
                                showDatePickerDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ClinicalTealPrimary)
                        ) {
                            Text("Apply Date")
                        }
                    }
                }
            }
        }
    }
}


// --- 1. ROLE SELECTOR VIEW (PATIENT / DOCTOR SPLIT HOME COMPOSE) ---
@Composable
fun RoleSelectorView(onEnterPatient: () -> Unit, onEnterDoctor: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Welcoming Card Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = ClinicalLightCard)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Welcome to uafstudentcare",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ClinicalTealPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Please select your interface partition to proceed with registration, consulting management, electronic charting, or clinic payments.",
                    fontSize = 13.sp,
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Role Card A: Patient Access
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onEnterPatient() }
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Patient Access",
                    tint = ClinicalTealPrimary,
                    modifier = Modifier
                        .size(48.dp)
                        .background(ClinicalLightCard, CircleShape)
                        .padding(10.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Patient Portal",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = ClinicalTealPrimary
                    )
                    Text(
                        text = "Book appointments, construct health profiles, review billing state, and view medicine logs.",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
        }

        // Role Card B: Doctor Access
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onEnterDoctor() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.MedicalServices,
                    contentDescription = "Doctor Access",
                    tint = Color.White,
                    modifier = Modifier
                        .size(48.dp)
                        .background(ClinicalTealPrimary, CircleShape)
                        .padding(10.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Doctor Desk",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Text(
                        text = "Control patient queues, accept consultations, prescribe medicines, and review clinical chartings.",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}


// --- 2. PATIENT SELECTION LIST VIEW ---
@Composable
fun PatientSelectView(viewModel: MedicalViewModel, onBackToRole: () -> Unit) {
    val patients by viewModel.patients.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBackToRole) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Select Patient Profile",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = ClinicalTealPrimary,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { viewModel.navigateTo("PATIENT_CREATE") },
                colors = ButtonDefaults.buttonColors(containerColor = ClinicalTealPrimary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Register", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Register New", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (patients.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Group,
                        contentDescription = "No patients",
                        tint = Color.LightGray,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No Patient Profiles Registered",
                        fontWeight = FontWeight.Bold,
                        color = Color.DarkGray
                    )
                    Text(
                        text = "Click 'Register New' to create an electronic record.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(patients) { p ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectPatient(p) },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = p.name,
                                tint = ClinicalTealSecondary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Age: ${p.age}", fontSize = 11.sp, color = Color.Gray)
                                    Text("Gender: ${p.gender}", fontSize = 11.sp, color = Color.Gray)
                                    Text("Blood Gp: ${p.bloodGroup}", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Select",
                                tint = Color.LightGray
                            )
                        }
                    }
                }
            }
        }
    }
}


// --- 3. PATIENT ENTRY CREATION RECORD ---
@Composable
fun PatientCreateView(viewModel: MedicalViewModel, onBackToSelect: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var ageStr by remember { mutableStateOf("") }
    var selectedGender by remember { mutableStateOf("Male") }
    var selectedBlood by remember { mutableStateOf("O+") }
    var validationError by remember { mutableStateOf("") }

    val genders = listOf("Male", "Female", "Other")
    val bloodGroups = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToSelect) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Register Health Profile",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = ClinicalTealPrimary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text("Demographic Details", fontWeight = FontWeight.Bold, color = ClinicalTealPrimary)
                }

                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Patient Name") },
                        placeholder = { Text("e.g. John Doe") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        placeholder = { Text("john.doe@example.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Contact Phone") },
                        placeholder = { Text("+1 (555) 124-5555") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = ageStr,
                        onValueChange = { ageStr = it },
                        label = { Text("Age (Years)") },
                        placeholder = { Text("e.g. 29") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Column {
                        Text("Gender Select", fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            genders.forEach { gender ->
                                FilterChip(
                                    selected = selectedGender == gender,
                                    onClick = { selectedGender = gender },
                                    label = { Text(gender) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ClinicalLightCard,
                                        selectedLabelColor = ClinicalTealPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                item {
                    Column {
                        Text("Blood Group", fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            bloodGroups.take(4).forEach { bg ->
                                FilterChip(
                                    selected = selectedBlood == bg,
                                    onClick = { selectedBlood = bg },
                                    label = { Text(bg) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ClinicalLightCard,
                                        selectedLabelColor = ClinicalTealPrimary
                                    )
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            bloodGroups.drop(4).forEach { bg ->
                                FilterChip(
                                    selected = selectedBlood == bg,
                                    onClick = { selectedBlood = bg },
                                    label = { Text(bg) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ClinicalLightCard,
                                        selectedLabelColor = ClinicalTealPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                if (validationError.isNotBlank()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFECEB))) {
                            Text(
                                text = validationError,
                                color = Color.Red,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            if (name.isBlank() || email.isBlank() || phone.isBlank() || ageStr.isBlank()) {
                                validationError = "All fields are required. Please fill out details prior to saving."
                            } else {
                                val age = ageStr.toIntOrNull()
                                if (age == null || age <= 0) {
                                    validationError = "Please enter a valid numeric age."
                                } else {
                                    validationError = ""
                                    viewModel.createPatient(
                                        name = name.trim(),
                                        email = email.trim(),
                                        phone = phone.trim(),
                                        age = age,
                                        gender = selectedGender,
                                        bloodGroup = selectedBlood
                                    )
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ClinicalTealPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Text("Create Electronic Card Record", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}


// --- 4. PATIENT PORTAL INTERFACE VIEW (DASHBOARD) ---
@Composable
fun PatientDashboardView(viewModel: MedicalViewModel) {
    val patientTab by viewModel.patientTab.collectAsState()
    val patient by viewModel.currentPatient.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        // Demographics Ribbon Info Block
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = ClinicalLightCard)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = ClinicalTealPrimary,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        patient?.name ?: "Unnamed",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ClinicalTealPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Age: ${patient?.age ?: 0}", fontSize = 11.sp, color = Color.DarkGray)
                        Text("Gender: ${patient?.gender ?: ""}", fontSize = 11.sp, color = Color.DarkGray)
                        Text("Blood Group: ${patient?.bloodGroup ?: ""}", fontSize = 11.sp, color = Color.DarkGray, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Horizontal navigation tabs for Patient partition
        TabRow(
            selectedTabIndex = when (patientTab) {
                "PROFILE" -> 0
                "BOOKING" -> 1
                "TREATMENTS" -> 2
                "BILLS" -> 3
                else -> 0
            },
            containerColor = Color.White,
            contentColor = ClinicalTealPrimary
        ) {
            Tab(
                selected = patientTab == "PROFILE",
                onClick = { viewModel.setPatientTab("PROFILE") },
                text = { Text("Main Profile", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                icon = { Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(20.dp)) }
            )
            Tab(
                selected = patientTab == "BOOKING",
                onClick = { viewModel.setPatientTab("BOOKING") },
                text = { Text("Book Appt", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                icon = { Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(20.dp)) }
            )
            Tab(
                selected = patientTab == "TREATMENTS",
                onClick = { viewModel.setPatientTab("TREATMENTS") },
                text = { Text("Treatments", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                icon = { Icon(Icons.Default.Healing, contentDescription = null, modifier = Modifier.size(20.dp)) }
            )
            Tab(
                selected = patientTab == "BILLS",
                onClick = { viewModel.setPatientTab("BILLS") },
                text = { Text("Bills", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(20.dp)) }
            )
        }

        // Subviews loaded depending on tabs
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (patientTab) {
                "PROFILE" -> PatientProfileTab(viewModel)
                "BOOKING" -> PatientBookingTab(viewModel)
                "TREATMENTS" -> PatientTreatmentsTab(viewModel)
                "BILLS" -> PatientBillsTab(viewModel)
            }
        }
    }
}

// 4.1 PATIENT ACTIVE TAB: PROFILE & CURRENT APPOINTMENTS QUEUE
@Composable
fun PatientProfileTab(viewModel: MedicalViewModel) {
    val patientAppointments by viewModel.patientAppointments.collectAsState(initial = emptyList())
    val doctors by viewModel.doctors.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Health Profile Statistics",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ClinicalTealPrimary
            )
        }

        item {
            val patient = viewModel.currentPatient.value
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileRow(label = "Patient ID", value = "#PT-${patient?.id ?: 0}")
                    ProfileRow(label = "Registered Email", value = patient?.email ?: "N/A")
                    ProfileRow(label = "Contact Number", value = patient?.phone ?: "N/A")
                    ProfileRow(label = "Assigned File", value = "Electronic Health Record (EHR)")
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Consultations Queue (${patientAppointments.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ClinicalTealPrimary
            )
        }

        if (patientAppointments.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "No active consultations booked",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(onClick = { viewModel.setPatientTab("BOOKING") }) {
                            Icon(Icons.Default.Add, contentDescription = "Schedule", tint = ClinicalTealSecondary)
                        }
                    }
                }
            }
        } else {
            items(patientAppointments) { appt ->
                val doctor = doctors.find { it.id == appt.doctorId }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = doctor?.name ?: "Consultant Specialist",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            StatusBadge(status = appt.status)
                        }
                        Text(
                            text = doctor?.specialty ?: "General Practice",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color.LightGray.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(appt.date, fontSize = 11.sp, color = Color.Gray)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(appt.timeSlot, fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                        if (appt.symptoms.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Symptoms: ${appt.symptoms}",
                                fontSize = 11.sp,
                                color = Color.DarkGray
                            )
                        }
                    }
                }
            }
        }
    }
}

// Helper Row
@Composable
fun ProfileRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = Color.Gray)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
    }
}

// Status Badges
@Composable
fun StatusBadge(status: String) {
    val (bg, text, label) = when (status) {
        "PENDING" -> Triple(Color(0xFFFFF3E0), ClinicalAmberAccent, "Pending Approval")
        "ACCEPTED" -> Triple(Color(0xFFE8F5E9), Color(0xFF2E7D32), "Scheduled/Accepted")
        "REJECTED" -> Triple(Color(0xFFFFEBEE), Color(0xFFC62828), "Declined/Rejected")
        "COMPLETED" -> Triple(ClinicalLightCard, ClinicalTealPrimary, "Completed")
        else -> Triple(Color.LightGray, Color.DarkGray, status)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            color = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}


// 4.2 PATIENT BOOKING TAB
@Composable
fun PatientBookingTab(viewModel: MedicalViewModel) {
    val doctors by viewModel.doctors.collectAsState()
    val currentDateString by viewModel.currentDateString.collectAsState()

    var selectedDocId by remember { mutableStateOf("") }
    var symptoms by remember { mutableStateOf("") }
    var dateInput by remember { mutableStateOf(currentDateString) }
    var selectedTimeslot by remember { mutableStateOf("10:00 AM") }
    var errorMsg by remember { mutableStateOf("") }

    val timeslots = listOf("09:00 AM", "10:30 AM", "01:00 PM", "03:30 PM", "05:00 PM")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                "Arrange Professional Consultation",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ClinicalTealPrimary
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("1. Pick Specialist Consultant", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (doctors.isEmpty()) {
                        Text("No doctors registered on site", color = Color.Red, fontSize = 12.sp)
                    } else {
                        doctors.forEach { doc ->
                            val isSelected = selectedDocId == doc.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedDocId = doc.id }
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) ClinicalTealPrimary else Color.LightGray.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .background(
                                        if (isSelected) ClinicalLightCard { 0.1f } else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MedicalServices,
                                    contentDescription = null,
                                    tint = if (isSelected) ClinicalTealPrimary else Color.Gray,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            if (isSelected) Color.White else ClinicalGreyBg,
                                            CircleShape
                                        )
                                        .padding(8.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("${doc.specialty} — Room: ${doc.room}", fontSize = 11.sp, color = Color.Gray)
                                }
                                if (isSelected) {
                                    Icon(Icons.Default.Done, contentDescription = "Active", tint = ClinicalTealPrimary)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("2. Appointment Date", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = { dateInput = it },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("3. Preffered Time Slot", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        timeslots.forEach { ts ->
                            FilterChip(
                                selected = selectedTimeslot == ts,
                                onClick = { selectedTimeslot = ts },
                                label = { Text(ts, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ClinicalTealPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("4. Tell Us Your Symptoms", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = symptoms,
                        onValueChange = { symptoms = it },
                        placeholder = { Text("Describe severe fever, chest pain, coughing details...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                    )
                }
            }
        }

        if (errorMsg.isNotBlank()) {
            item {
                Text(errorMsg, color = Color.Red, fontSize = 12.sp)
            }
        }

        item {
            Button(
                onClick = {
                    if (selectedDocId.isBlank()) {
                        errorMsg = "Please pick a specialist doctor profile."
                    } else if (symptoms.trim().isBlank()) {
                        errorMsg = "Please describe the core warning health symptoms."
                    } else {
                        errorMsg = ""
                        viewModel.bookAppointment(
                            doctorId = selectedDocId,
                            date = dateInput.trim(),
                            timeslot = selectedTimeslot,
                            symptoms = symptoms.trim()
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ClinicalTealPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text("Reserve Session Booking", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

fun ClinicalLightCard(lambda: () -> Float): Color {
    return ClinicalLightCard.copy(alpha = lambda())
}


// 4.3 PATIENT TREATMENTS HISTORIES
@Composable
fun PatientTreatmentsTab(viewModel: MedicalViewModel) {
    val patientTreatments by viewModel.patientTreatments.collectAsState(initial = emptyList())
    val doctors by viewModel.doctors.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "Treatment Logs",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = ClinicalTealPrimary
        )
        Text(
            "Here is the timeline of completed appointments with detailed diagnostic reports and prescriptions.",
            fontSize = 11.sp,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (patientTreatments.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Healing,
                        contentDescription = null,
                        tint = Color.LightGray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No Completed Treatments Found", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    Text("Diagnostic notes will appear once a physician treats your consultation.", fontSize = 11.sp, color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(patientTreatments) { appt ->
                    val doctor = doctors.find { it.id == appt.doctorId }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    doctor?.name ?: "Doctor Consultant",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = ClinicalTealPrimary
                                )
                                Text(
                                    appt.date,
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            Text(
                                doctor?.specialty ?: "Clinical Specialist",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                            TreatmentInfoRow(title = "Primary Disease / Diagnosis:", text = appt.disease.ifBlank { "Not Specified" })
                            Spacer(modifier = Modifier.height(6.dp))
                            TreatmentInfoRow(title = "Prescription Details:", text = appt.prescription.ifBlank { "None" })
                            Spacer(modifier = Modifier.height(6.dp))
                            TreatmentInfoRow(title = "Clinical Recovery Progress:", text = appt.progress.ifBlank { "N/A" })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TreatmentInfoRow(title: String, text: String) {
    Column {
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
        Text(text, fontSize = 12.sp, color = Color.Black, modifier = Modifier.padding(start = 4.dp))
    }
}


// 4.4 PATIENT BILLS INVOICES HISTORIES
@Composable
fun PatientBillsTab(viewModel: MedicalViewModel) {
    val patientBills by viewModel.patientBills.collectAsState(initial = emptyList())
    val doctors by viewModel.doctors.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "Bills & Invoices History",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = ClinicalTealPrimary
        )
        Text(
            "Below are billing records details for consultations completed with UAF Student Care.",
            fontSize = 11.sp,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (patientBills.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = Color.LightGray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No Invoiced Transactions Found", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    Text("Once bills are generated during diagnosis completed, they are recorded here.", fontSize = 11.sp, color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(patientBills) { appt ->
                    val doctor = doctors.find { it.id == appt.doctorId }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Invoice #CS-B${appt.id}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = ClinicalPurpleAccent
                                )
                                Text(
                                    text = "Consultant: ${doctor?.name ?: "Physician"}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Specialty: ${doctor?.specialty ?: ""}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$${String.format(Locale.getDefault(), "%.2f", appt.billAmount)}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ClinicalTealPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    color = Color(0xFFE8F5E9),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        "PAID (Invoiced)",
                                        color = Color(0xFF2E7D32),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


// --- 5. DOCTOR SELECTOR LIST VIEW ---
@Composable
fun DoctorSelectView(viewModel: MedicalViewModel, onBackToRole: () -> Unit) {
    val doctors by viewModel.doctors.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToRole) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Doctor Identity Gate",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = ClinicalTealPrimary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Select your medical practitioner user profile below to inspect consultations queues, accept triage requests, update charts notes, and issue patient billing.",
            fontSize = 13.sp,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(doctors) { doc ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.selectDoctor(doc) },
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MedicalServices,
                            contentDescription = doc.name,
                            tint = Color.White,
                            modifier = Modifier
                                .size(42.dp)
                                .background(ClinicalTealPrimary, CircleShape)
                                .padding(8.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.name, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(doc.specialty, fontSize = 12.sp, color = ClinicalTealSecondary, fontWeight = FontWeight.SemiBold)
                            Text("Room: ${doc.room}", fontSize = 11.sp, color = Color.Gray)
                        }
                        Icon(
                            imageVector = Icons.Default.Login,
                            contentDescription = "LogIn",
                            tint = ClinicalTealSecondary
                        )
                    }
                }
            }
        }
    }
}


// --- 6. DOCTOR PORTAL INTERFACE VIEW (DASHBOARD) ---
@Composable
fun DoctorDashboardView(viewModel: MedicalViewModel) {
    val doctorTab by viewModel.doctorTab.collectAsState()
    val currentDoctor by viewModel.currentDoctor.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        // Horizontal top tabs navigation for Doctor partition
        ScrollableTabRow(
            selectedTabIndex = when (doctorTab) {
                "PROFILE" -> 0
                "PENDING" -> 1
                "TODAY" -> 2
                "PATIENT_HISTORY" -> 3
                "HISTORY_UPDATE" -> 4
                else -> 0
            },
            containerColor = Color.White,
            contentColor = ClinicalTealPrimary
        ) {
            Tab(
                selected = doctorTab == "PROFILE",
                onClick = { viewModel.setDoctorTab("PROFILE") },
                text = { Text("Physician Detail", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = doctorTab == "PENDING",
                onClick = { viewModel.setDoctorTab("PENDING") },
                text = { Text("Awaiting Requests", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = doctorTab == "TODAY",
                onClick = { viewModel.setDoctorTab("TODAY") },
                text = { Text("Today's Queue", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = doctorTab == "PATIENT_HISTORY",
                onClick = { viewModel.setDoctorTab("PATIENT_HISTORY") },
                text = { Text("Treated Historicals", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
            if (doctorTab == "HISTORY_UPDATE") {
                Tab(
                    selected = true,
                    onClick = { },
                    text = { Text("Chart Updates", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Red) }
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (doctorTab) {
                "PROFILE" -> DoctorProfileTab(viewModel)
                "PENDING" -> DoctorPendingTab(viewModel)
                "TODAY" -> DoctorTodayTab(viewModel)
                "PATIENT_HISTORY" -> DoctorPatientHistoryTab(viewModel)
                "HISTORY_UPDATE" -> DoctorHistoryUpdateTab(viewModel)
            }
        }
    }
}

// 6.1 DOCTOR PROFILE TAB
@Composable
fun DoctorProfileTab(viewModel: MedicalViewModel) {
    val doctor = viewModel.currentDoctor.value
    val doctorPendingAppointments by viewModel.doctorPendingAppointments.collectAsState(initial = emptyList())
    val doctorPatientHistories by viewModel.doctorPatientHistories.collectAsState(initial = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        Text(
            "Clinical Specialty Profile",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = ClinicalTealPrimary
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Professional Metadata Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = doctor?.name ?: "Doctor Name",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ClinicalTealPrimary
                )
                Text(
                    text = doctor?.specialty ?: "Clinical Practice Specialty",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ClinicalTealSecondary
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                ProfileRow(label = "Physician Code", value = doctor?.id ?: "")
                ProfileRow(label = "Assigned Ward/Office", value = doctor?.room ?: "Building A")
                ProfileRow(label = "Registry Email", value = doctor?.email ?: "")
                ProfileRow(label = "Registry Contact", value = doctor?.phone ?: "")
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            "Service Dashboard Summary",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = ClinicalTealPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ClinicalLightCard),
                modifier = Modifier
                    .weight(1f)
                    .clickable { viewModel.setDoctorTab("PENDING") }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Awaiting Review", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    Text(
                        "${doctorPendingAppointments.size}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ClinicalTealPrimary
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE7F6)),
                modifier = Modifier
                    .weight(1f)
                    .clickable { viewModel.setDoctorTab("PATIENT_HISTORY") }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Total Patients Treated", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    Text(
                        "${doctorPatientHistories.size}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ClinicalPurpleAccent
                    )
                }
            }
        }
    }
}


// 6.2 DOCTOR PENDING APPOINTMENTS TAB
@Composable
fun DoctorPendingTab(viewModel: MedicalViewModel) {
    val doctorPendingAppointments by viewModel.doctorPendingAppointments.collectAsState(initial = emptyList())
    val patients by viewModel.patients.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "Awaiting Action Consultations Queue",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = ClinicalTealPrimary
        )
        Text(
            "The following patient requested bookings are outstanding. Approve or decline them according to ward volumes.",
            fontSize = 11.sp,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (doctorPendingAppointments.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color.LightGray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No Pending Consultations", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    Text("All consultation bookings are settled.", fontSize = 11.sp, color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(doctorPendingAppointments) { appt ->
                    val patient = patients.find { it.id == appt.patientId }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = patient?.name ?: "Unknown Patient",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Age: ${patient?.age ?: 0}", fontSize = 11.sp, color = Color.Gray)
                                        Text("Blood Gp: ${patient?.bloodGroup ?: ""}", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(appt.date, fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                    Text(appt.timeSlot, fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Requested Symptoms description: ${appt.symptoms}",
                                fontSize = 12.sp,
                                color = Color.DarkGray
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Button(
                                    onClick = { viewModel.rejectAppointment(appt) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFEBEE)),
                                ) {
                                    Text("Decline Request", color = Color(0xFFC62828), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { viewModel.acceptAppointment(appt) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ClinicalLightCard),
                                ) {
                                    Text("Accept Request", color = ClinicalTealPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


// 6.3 DOCTOR TODAY'S APPOINTMENTS WORKLIST
@Composable
fun DoctorTodayTab(viewModel: MedicalViewModel) {
    val doctorTodaysAppointments by viewModel.doctorTodaysAppointments.collectAsState(initial = emptyList())
    val currentDateString by viewModel.currentDateString.collectAsState()
    val patients by viewModel.patients.collectAsState()

    var showBillGenerateDialogForAppt by remember { mutableStateOf<AppointmentEntity?>(null) }
    var billAmountInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Current Work Queue",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = ClinicalTealPrimary
                )
                Text(
                    "Active scheduling queue matching: $currentDateString",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        if (doctorTodaysAppointments.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.EventNote,
                        contentDescription = null,
                        tint = Color.LightGray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Today's Queue is Empty", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    Text("Change active date at header to test bookings across days.", fontSize = 11.sp, color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(doctorTodaysAppointments) { appt ->
                    val patient = patients.find { it.id == appt.patientId }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = patient?.name ?: "Unknown Patient",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Age: ${patient?.age ?: 0}", fontSize = 11.sp, color = Color.Gray)
                                        Text("Blood Gp: ${patient?.bloodGroup ?: ""}", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Text(
                                    appt.timeSlot,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ClinicalTealPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Symptoms: ${appt.symptoms}",
                                fontSize = 12.sp,
                                color = Color.DarkGray
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Conditional action buttons based on scheduling phase
                                when {
                                    appt.status == "PENDING" -> {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(
                                                onClick = { viewModel.rejectAppointment(appt) },
                                                colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                                            ) {
                                                Text("Reject Queue", fontSize = 11.sp)
                                            }
                                            Button(
                                                onClick = { viewModel.acceptAppointment(appt) },
                                                colors = ButtonDefaults.buttonColors(containerColor = ClinicalLightCard),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text("Accept", fontSize = 11.sp, color = ClinicalTealPrimary, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    appt.status == "ACCEPTED" -> {
                                        Button(
                                            onClick = { viewModel.startHistoryUpdate(appt) },
                                            colors = ButtonDefaults.buttonColors(containerColor = ClinicalTealPrimary),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Log Consultation & Progress", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    appt.status == "COMPLETED" && !appt.isBilled -> {
                                        Button(
                                            onClick = { showBillGenerateDialogForAppt = appt },
                                            colors = ButtonDefaults.buttonColors(containerColor = ClinicalPurpleAccent),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Icon(Icons.Default.AttachMoney, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Generate Bill / Invoice", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    appt.status == "COMPLETED" && appt.isBilled -> {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Session Settled & Billed ($${appt.billAmount})", color = Color(0xFF2E7D32), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    appt.status == "REJECTED" -> {
                                        Text("Status: Rejected", color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBillGenerateDialogForAppt != null) {
        val apptToBill = showBillGenerateDialogForAppt!!
        Dialog(onDismissRequest = { showBillGenerateDialogForAppt = null }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Generate Inpatient Invoice",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ClinicalTealPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Specify checkout billing fees for clinical consultations and medication supplies.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = billAmountInput,
                        onValueChange = { billAmountInput = it },
                        label = { Text("Billing Amount ($)") },
                        placeholder = { Text("e.g. 150.00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showBillGenerateDialogForAppt = null }) {
                            Text("Discard", color = Color.Gray)
                        }
                        Button(
                            onClick = {
                                val amount = billAmountInput.toDoubleOrNull()
                                if (amount != null && amount >= 0.0) {
                                    viewModel.generateBill(apptToBill, amount)
                                    showBillGenerateDialogForAppt = null
                                    billAmountInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ClinicalTealPrimary)
                        ) {
                            Text("Release Invoice")
                        }
                    }
                }
            }
        }
    }
}


// 6.4 DOCTOR HISTORYUPDATE TAB/SUBVIEW
@Composable
fun DoctorHistoryUpdateTab(viewModel: MedicalViewModel) {
    val editingAppointment by viewModel.editingAppointment.collectAsState()
    val patients by viewModel.patients.collectAsState()

    var diseaseInput by remember { mutableStateOf("") }
    var prescriptionInput by remember { mutableStateOf("") }
    var progressInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf("") }

    val activeAppt = editingAppointment

    if (activeAppt == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "No Consultation Selected for Updating",
                color = Color.Gray,
                fontSize = 14.sp
            )
        }
        return
    }

    val patient = patients.find { it.id == activeAppt.patientId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                "Update Recovery Logs & Progress",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ClinicalTealPrimary
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ClinicalLightCard)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Active Consultation Case details:", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Patient: ${patient?.name ?: "Unknown"}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Age: ${patient?.age ?: 0} — Gender: ${patient?.gender ?: ""} — Blood Group: ${patient?.bloodGroup ?: ""}", fontSize = 11.sp, color = Color.DarkGray)
                    Text("Symptomatic descriptions: ${activeAppt.symptoms}", fontSize = 11.sp, color = Color.DarkGray, fontWeight = FontWeight.Light)
                }
            }
        }

        item {
            OutlinedTextField(
                value = diseaseInput,
                onValueChange = { diseaseInput = it },
                label = { Text("Primary Diagnosis / Disease Determined (Coded/Text)") },
                placeholder = { Text("e.g. Acute Viral Bronchitis, Hypertension") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = prescriptionInput,
                onValueChange = { prescriptionInput = it },
                label = { Text("Prescription Details & Dosages") },
                placeholder = { Text("e.g. Amoxicillin 500mg (3x daily), saline drops") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
            )
        }

        item {
            OutlinedTextField(
                value = progressInput,
                onValueChange = { progressInput = it },
                label = { Text("Clinical Recovery Progress Summary") },
                placeholder = { Text("e.g. Lungs sound clear, fever subsiding. Bed rest for 3 days.") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
            )
        }

        if (validationError.isNotBlank()) {
            item {
                Text(validationError, color = Color.Red, fontSize = 12.sp)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.setDoctorTab("TODAY") },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Discard Changes", color = Color.Gray)
                }

                Button(
                    onClick = {
                        if (diseaseInput.isBlank() || prescriptionInput.isBlank() || progressInput.isBlank()) {
                            validationError = "All clinical update logs sections must be fully specified."
                        } else {
                            validationError = ""
                            viewModel.completeHistoryUpdate(
                                prescription = prescriptionInput.trim(),
                                disease = diseaseInput.trim(),
                                progress = progressInput.trim()
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicalTealPrimary),
                    modifier = Modifier.weight(1.5f)
                ) {
                    Text("Record & Sched Checkout", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}


// 6.5 DOCTOR PATIENT HISTORY TAB
@Composable
fun DoctorPatientHistoryTab(viewModel: MedicalViewModel) {
    val doctorPatientHistories by viewModel.doctorPatientHistories.collectAsState(initial = emptyList())
    val patients by viewModel.patients.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "Treated Patient Case Histories File",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = ClinicalTealPrimary
        )
        Text(
            "Historical consultation summary sheets of all cases handled successfully by your ID.",
            fontSize = 11.sp,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (doctorPatientHistories.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = Color.LightGray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No Historical Cases Filed", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    Text("Once consultations are evaluated and details finalized, logs are compiled here.", fontSize = 11.sp, color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(doctorPatientHistories) { appt ->
                    val patient = patients.find { it.id == appt.patientId }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = patient?.name ?: "Unknown Patient",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = ClinicalTealPrimary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Age: ${patient?.age ?: 0}", fontSize = 11.sp, color = Color.Gray)
                                        Text("Blood Gp: ${patient?.bloodGroup ?: ""}", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Text(appt.date, fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                            TreatmentInfoRow(title = "Stated Case symptoms detail:", text = appt.symptoms)
                            Spacer(modifier = Modifier.height(6.dp))
                            TreatmentInfoRow(title = "Physical Diagnosis & Disease:", text = appt.disease)
                            Spacer(modifier = Modifier.height(6.dp))
                            TreatmentInfoRow(title = "Prescribed Pharmacon Dosage:", text = appt.prescription)
                            Spacer(modifier = Modifier.height(6.dp))
                            TreatmentInfoRow(title = "Evaluated Recovery Progress:", text = appt.progress)
                        }
                    }
                }
            }
        }
    }
}
