package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [PatientEntity::class, DoctorEntity::class, AppointmentEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MedicalDatabase : RoomDatabase() {
    abstract fun medicalDao(): MedicalDao

    companion object {
        @Volatile
        private var INSTANCE: MedicalDatabase? = null

        fun getDatabase(context: Context): MedicalDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MedicalDatabase::class.java,
                    "medical_database"
                )
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Pre-populate doctors list
                        CoroutineScope(Dispatchers.IO).launch {
                            val dao = getDatabase(context).medicalDao()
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
                })
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
