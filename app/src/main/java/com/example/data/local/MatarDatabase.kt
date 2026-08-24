package com.example.data.local

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        Employee::class,
        AttendanceLog::class,
        BreakLog::class,
        LeaveRequest::class,
        FraudLog::class,
        GeofenceZone::class,
        AppNotification::class,
        WorkScheduleConfig::class,
        AttendanceUnlockRequest::class,
        AuditLog::class
    ],
    version = 7,
    exportSchema = false
)
@TypeConverters(DatabaseConverters::class)
abstract class MatarDatabase : RoomDatabase() {
    abstract fun employeeDao(): EmployeeDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun leaveRequestDao(): LeaveRequestDao
    abstract fun fraudLogDao(): FraudLogDao
    abstract fun geofenceZoneDao(): GeofenceZoneDao
    abstract fun notificationDao(): NotificationDao
    abstract fun workScheduleDao(): WorkScheduleDao

    companion object {
        @Volatile
        private var INSTANCE: MatarDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): MatarDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MatarDatabase::class.java,
                    "matar_attendance_db"
                )
                .addCallback(MatarDatabaseCallback(scope))
                .fallbackToDestructiveMigration(true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class MatarDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(
                        database.employeeDao(),
                        database.geofenceZoneDao(),
                        database.leaveRequestDao(),
                        database.attendanceDao(),
                        database.notificationDao(),
                        database.workScheduleDao()
                    )
                }
            }
        }

        suspend fun populateDatabase(
            employeeDao: EmployeeDao,
            zoneDao: GeofenceZoneDao,
            leaveDao: LeaveRequestDao,
            attendanceDao: AttendanceDao,
            notificationDao: NotificationDao,
            workScheduleDao: WorkScheduleDao
        ) {
            // إعداد جدول العمل الافتراضي
            workScheduleDao.insertOrUpdateConfig(
                WorkScheduleConfig(
                    id = 1,
                    startTime = "08:30",
                    endTime = "16:30",
                    gracePeriodMinutes = 15,
                    cutoffMinutes = 120,
                    tier1LateMinutes = 60,
                    tier2LateMinutes = 120,
                    tier3DeductionFraction = 1.0f
                )
            )

            // الموظفون يُحمَّلون من Supabase بعد تسجيل الدخول فقط — لا بيانات محلية

            // نقاط الجيوفنس الحقيقية لشركة مطر للمصاعد
            val zones = listOf(
                GeofenceZone(
                    id = "ZONE_HQ",
                    name = "البرج - المقر الرئيسي (الإدارة العليا/الحسابات/الشئون الإدارية/المشتريات/المبيعات)",
                    centerLat = 30.0272,
                    centerLng = 31.4320,
                    radiusMeters = 350,
                    assignedDepartment = null,
                    isProjectSite = false
                ),
                GeofenceZone(
                    id = "ZONE_INSTALLATIONS_HQ",
                    name = "مقر إدارة التركيبات الرئيسي",
                    centerLat = 30.0150,
                    centerLng = 31.4200,
                    radiusMeters = 300,
                    assignedDepartment = Department.INSTALLATIONS,
                    isProjectSite = false
                ),
                GeofenceZone(
                    id = "ZONE_MAINTENANCE_HQ",
                    name = "مقر إدارة الصيانة الرئيسي",
                    centerLat = 30.0200,
                    centerLng = 31.4100,
                    radiusMeters = 300,
                    assignedDepartment = Department.MAINTENANCE,
                    isProjectSite = false
                ),
                GeofenceZone(
                    id = "ZONE_FACTORY",
                    name = "مصنع مطر للمصاعد - العاشر من رمضان",
                    centerLat = 30.2911,
                    centerLng = 31.7420,
                    radiusMeters = 500,
                    assignedDepartment = Department.FACTORY,
                    isProjectSite = false
                ),
                GeofenceZone(
                    id = "ZONE_PROJECT_1",
                    name = "موقع مشروع برج الأمل الميداني (التركيبات والصيانة)",
                    centerLat = 30.0500,
                    centerLng = 31.3500,
                    radiusMeters = 400,
                    assignedDepartment = null,
                    isProjectSite = true
                ),
                GeofenceZone(
                    id = "ZONE_PROJECT_2",
                    name = "موقع مشروع مول العرب الميداني (التركيبات والمبيعات والصيانة)",
                    centerLat = 30.0050,
                    centerLng = 30.9730,
                    radiusMeters = 400,
                    assignedDepartment = null,
                    isProjectSite = true
                )
            )
            zoneDao.insertAll(zones)

            // لا طلبات إجازة ولا إشعارات افتراضية — كل البيانات تأتي من الاستخدام الفعلي عبر Supabase
        }
    }
}
