package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.EmployeeDao
import com.example.data.local.FraudLogDao
import com.example.data.local.GeofenceZoneDao
import com.example.data.model.*
import com.example.data.repository.SyncResult
 import com.example.data.util.hashPasswordSha256
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminControlScreen(
    employeeDao: EmployeeDao,
    zoneDao: GeofenceZoneDao,
    fraudDao: FraudLogDao,
    workScheduleDao: com.example.data.local.WorkScheduleDao? = null,
    onTriggerSupabaseSync: suspend () -> SyncResult
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Zones, 1 = Employees, 2 = Work Schedule, 3 = Supabase & Audit

    val allZones by zoneDao.getAllZones().collectAsState(initial = emptyList())
    val allEmployees by employeeDao.getAllEmployees().collectAsState(initial = emptyList())
    val fraudLogs by fraudDao.getAllLogs().collectAsState(initial = emptyList())
    val scheduleConfig by (workScheduleDao?.getConfigFlow() ?: kotlinx.coroutines.flow.flowOf(null)).collectAsState(initial = null)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.AdminPanelSettings, contentDescription = "لوحة التحكم", tint = MatarNavy, modifier = Modifier.size(30.dp))
            Column {
                Text("لوحة التحكم والإعدادات المركزية", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("مواعيد العمل، الجيوفينس، تسجيل الموظفين، ومزامنة Supabase", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Navigation Tabs
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 0.dp,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("المواقع والجيوفينس (${allZones.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("تسجيل وإدارة الموظفين (${allEmployees.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("مواعيد العمل والخصومات", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("مزامنة Supabase وسجل الأمان", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
        }

        when (selectedTab) {
            0 -> GeofenceManagementTab(zones = allZones, zoneDao = zoneDao)
            1 -> EmployeeRegistrationTab(employees = allEmployees, employeeDao = employeeDao)
            2 -> WorkScheduleConfigTab(config = scheduleConfig, workScheduleDao = workScheduleDao)
            3 -> SupabaseAndAuditTab(fraudLogs = fraudLogs, onTriggerSync = onTriggerSupabaseSync)
        }
    }
}

@Composable
fun WorkScheduleConfigTab(
    config: WorkScheduleConfig?,
    workScheduleDao: com.example.data.local.WorkScheduleDao?
) {
    val scope = rememberCoroutineScope()
    var workStartTime by remember(config) { mutableStateOf(config?.startTime ?: "08:30") }
    var workEndTime by remember(config) { mutableStateOf(config?.endTime ?: "16:30") }
    var gracePeriodMinutes by remember(config) { mutableStateOf((config?.gracePeriodMinutes ?: 15).toString()) }
    var cutoffMinutes by remember(config) { mutableStateOf((config?.cutoffMinutes ?: 120).toString()) }

    var saveSuccessMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AccessTime, contentDescription = "ساعات العمل", tint = MatarNavy)
                    Text("إعداد مواعيد العمل الرسمية وفترة السماح", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = workStartTime,
                        onValueChange = { workStartTime = it },
                        label = { Text("بداية الدوام (HH:mm)") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    )

                    OutlinedTextField(
                        value = workEndTime,
                        onValueChange = { workEndTime = it },
                        label = { Text("نهاية الدوام (HH:mm)") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                OutlinedTextField(
                    value = gracePeriodMinutes,
                    onValueChange = { gracePeriodMinutes = it },
                    label = { Text("فترة السماح بدون خصم (بالدقائق)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                OutlinedTextField(
                    value = cutoffMinutes,
                    onValueChange = { cutoffMinutes = it },
                    label = { Text("الحد الأقصى للتأخير المسموح للتسجيل المباشر (بالدقائق)") },
                    supportingText = { Text("بعد هذه المدة يتم إغلاق التسجيل المباشر ويتطلب طلب فتح تسجيل يومي من الشؤون الإدارية") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                Button(
                    onClick = {
                        val updatedConfig = WorkScheduleConfig(
                            id = 1,
                            startTime = workStartTime.ifBlank { "08:30" },
                            endTime = workEndTime.ifBlank { "16:30" },
                            gracePeriodMinutes = gracePeriodMinutes.toIntOrNull() ?: 15,
                            cutoffMinutes = cutoffMinutes.toIntOrNull() ?: 120,
                            tier1LateMinutes = 60,
                            tier2LateMinutes = 120,
                            tier3DeductionFraction = 1.0f
                        )
                        scope.launch {
                            workScheduleDao?.insertOrUpdateConfig(updatedConfig)
                            saveSuccessMessage = "تم حفظ مواعيد وقواعد العمل بنجاح! ✅"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MatarNavy),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = "حفظ")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ الإعدادات القواعدية")
                }

                saveSuccessMessage?.let { msg ->
                    Surface(color = MatarSuccessBg, shape = RoundedCornerShape(8.dp)) {
                        Text(msg, color = MatarSuccess, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        }

        // Rules Summary Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("شرائح الخصومات التلقائية المطبقة وفق قواعد الموارد البشرية:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("• تأخير حتى 15 دقيقة: ضمن فترة السماح (بدون خصم).", fontSize = 12.sp)
                Text("• تأخير من 16 إلى 30 دقيقة: خصم ربع يوم (0.25).", fontSize = 12.sp)
                Text("• تأخير من 31 إلى 60 دقيقة: خصم نصف يوم (0.50).", fontSize = 12.sp)
                Text("• تأخير أكثر من 60 دقيقة حتى 120 دقيقة: خصم يوم كامل (1.0).", fontSize = 12.sp)
                Text("• تأخير يتجاوز 120 دقيقة: إغلاق التسجيل فوراً وحساب اليوم غياب بدون إذن إلا بفتح تسجيل رسمي.", fontSize = 12.sp, color = MatarError, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// TAB 1: GEOFENCE ZONE MANAGEMENT
// -------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeofenceManagementTab(
    zones: List<GeofenceZone>,
    zoneDao: GeofenceZoneDao
) {
    val scope = rememberCoroutineScope()
    var showAddDialog by remember { mutableStateOf(false) }

    var zoneName by remember { mutableStateOf("") }
    var latStr by remember { mutableStateOf("30.0300") }
    var lngStr by remember { mutableStateOf("31.4300") }
    var radiusStr by remember { mutableStateOf("350") }
    var selectedDepartment by remember { mutableStateOf<Department?>(null) }
    var isProjectSite by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إضافة موقع جديد / نطاق جيوفينس", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = zoneName,
                        onValueChange = { zoneName = it },
                        label = { Text("اسم الموقع أو الفرع أو المشروع") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = latStr,
                            onValueChange = { latStr = it },
                            label = { Text("خط العرض Lat") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        OutlinedTextField(
                            value = lngStr,
                            onValueChange = { lngStr = it },
                            label = { Text("خط الطول Lng") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }

                    OutlinedTextField(
                        value = radiusStr,
                        onValueChange = { radiusStr = it },
                        label = { Text("نصف قطر التبصيم المسموح (بالمتر)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("هل هذا موقع مشروع ميداني مفتوح؟", fontSize = 12.sp)
                        Switch(checked = isProjectSite, onCheckedChange = { isProjectSite = it })
                    }

                    if (!isProjectSite) {
                        Text("تحديد الإدارة المخصصة فقط (أو اترك فارغاً للكل):", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(
                                selected = selectedDepartment == null,
                                onClick = { selectedDepartment = null },
                                label = { Text("جميع الإدارات", fontSize = 10.sp) }
                            )
                            Department.entries.take(3).forEach { dep ->
                                FilterChip(
                                    selected = selectedDepartment == dep,
                                    onClick = { selectedDepartment = dep },
                                    label = { Text(dep.arabicName, fontSize = 10.sp) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (zoneName.isNotBlank()) {
                            val newZone = GeofenceZone(
                                id = "ZONE_${System.currentTimeMillis()}",
                                name = zoneName,
                                centerLat = latStr.toDoubleOrNull() ?: 30.0,
                                centerLng = lngStr.toDoubleOrNull() ?: 31.0,
                                radiusMeters = radiusStr.toIntOrNull() ?: 300,
                                assignedDepartment = if (isProjectSite) null else selectedDepartment,
                                isProjectSite = isProjectSite
                            )
                            scope.launch {
                                zoneDao.insertZone(newZone)
                                showAddDialog = false
                                zoneName = ""
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MatarNavy)
                ) {
                    Text("حفظ الموقع")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = { showAddDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = MatarNavy),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.AddLocationAlt, contentDescription = "إضافة")
            Spacer(modifier = Modifier.width(6.dp))
            Text("إضافة نطاق جغرافي / فرع / موقع مشروع جديد")
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(zones) { zone ->
                Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.LocationOn, contentDescription = "موقع", tint = MatarNavy)
                                Text(zone.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Text(
                                text = "الإحداثيات: ${zone.centerLat}, ${zone.centerLng} | النطاق: ${zone.radiusMeters} م",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (zone.isProjectSite) "نوع الموقع: مشروع ميداني" else "الإدارة المخصصة: ${zone.assignedDepartment?.arabicName ?: "جميع الإدارات"}",
                                fontSize = 11.sp,
                                color = MatarTeal,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        IconButton(onClick = {
                            scope.launch { zoneDao.deleteZoneById(zone.id) }
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MatarError)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// TAB 2: EMPLOYEE REGISTRATION & MANAGEMENT
// -------------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeRegistrationTab(
    employees: List<Employee>,
    employeeDao: EmployeeDao
) {
    val scope = rememberCoroutineScope()
    var showAddEmployeeDialog by remember { mutableStateOf(false) }

    var empId by remember { mutableStateOf("EMP${(employees.size + 1).toString().padStart(3, '0')}") }
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(EmployeeRole.INSTALLATION_TECHNICIAN) }
    var selectedDepartment by remember { mutableStateOf(Department.INSTALLATIONS) }

    if (showAddEmployeeDialog) {
        AlertDialog(
            onDismissRequest = { showAddEmployeeDialog = false },
            title = { Text("تسجيل موظف / مستخدم جديد", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = empId,
                        onValueChange = { empId = it },
                        label = { Text("كود الموظف (ID)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("الاسم بالكامل") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("اسم المستخدم للدخول") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("كلمة المرور") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Text("تحديد الإدارة التابع لها:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Department.entries.chunked(3).forEach { chunk ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                chunk.forEach { dep ->
                                    FilterChip(
                                        selected = selectedDepartment == dep,
                                        onClick = { selectedDepartment = dep },
                                        label = { Text(dep.arabicName, fontSize = 10.sp) }
                                    )
                                }
                            }
                        }
                    }

                    Text("تحديد المسمى الوظيفي / Role:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EmployeeRole.entries.chunked(2).forEach { chunk ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                chunk.forEach { role ->
                                    FilterChip(
                                        selected = selectedRole == role,
                                        onClick = { selectedRole = role },
                                        label = { Text(role.arabicTitle, fontSize = 10.sp) }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (fullName.isNotBlank() && username.isNotBlank() && password.isNotBlank()) {
                            val hashedPassword = hashPasswordSha256(password)
                            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH)
                                .format(java.util.Date())
                            val newEmp = Employee(
                                id = empId.ifBlank { "EMP${System.currentTimeMillis()}" },
                                fullName = fullName,
                                username = username.trim(),
                                passwordHash = hashedPassword,
                                department = selectedDepartment,
                                role = selectedRole,
                                directManagerId = null, // يُحدَّد لاحقاً من لوحة Supabase
                                hireDate = today,
                                boundDeviceId = null,
                                annualBalance = 21,
                                casualBalance = 7
                            )
                            scope.launch {
                                employeeDao.insert(newEmp)
                                showAddEmployeeDialog = false
                                fullName = ""
                                username = ""
                                password = ""
                                empId = "EMP${System.currentTimeMillis()}"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MatarNavy)
                ) {
                    Text("حفظ وتسجيل الموظف")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddEmployeeDialog = false }) { Text("إلغاء") }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = { showAddEmployeeDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = MatarNavy),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.PersonAdd, contentDescription = "إضافة موظف")
            Spacer(modifier = Modifier.width(6.dp))
            Text("تسجيل موظف جديد وتحديد الإدارة والمسمى الوظيفي")
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(employees) { emp ->
                Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${emp.fullName} (${emp.id})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(6.dp)) {
                                Text(emp.role.arabicTitle, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontWeight = FontWeight.Bold)
                            }
                        }

                        Text("الإدارة: ${emp.department.arabicName} | اسم المستخدم: ${emp.username}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (emp.boundDeviceId != null) "الجهاز المربوط: ${emp.boundDeviceId}" else "لا يوجد جهاز مربوط حالياً",
                                fontSize = 10.sp,
                                color = if (emp.boundDeviceId != null) MatarSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (emp.boundDeviceId != null) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            employeeDao.updateBoundDevice(emp.id, null)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.PhonelinkErase, contentDescription = "فك الربط", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("فك ربط الجهاز", fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// TAB 3: SUPABASE CLOUD SYNC & SYSTEM SECURITY AUDIT
// -------------------------------------------------------------------------------------
@Composable
fun SupabaseAndAuditTab(
    fraudLogs: List<FraudLog>,
    onTriggerSync: suspend () -> SyncResult
) {
    val scope = rememberCoroutineScope()
    var syncStatus by remember { mutableStateOf<SyncResult>(SyncResult.Idle) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Supabase Status Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MatarNavy),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("قاعدة بيانات Supabase السحابية", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Icon(Icons.Default.CloudSync, contentDescription = "Supabase", tint = MatarTealLight)
                }

                Text(
                    text = "المشروع المتصل: Supabase",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )

                Button(
                    onClick = {
                        scope.launch {
                            syncStatus = SyncResult.Syncing
                            syncStatus = onTriggerSync()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MatarTeal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (syncStatus is SyncResult.Syncing) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.Default.Sync, contentDescription = "مزامنة")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مزامنة فورية مع Supabase الآن")
                    }
                }

                if (syncStatus is SyncResult.Success) {
                    Surface(color = MatarSuccessBg, shape = RoundedCornerShape(8.dp)) {
                        Text((syncStatus as SyncResult.Success).message, color = MatarSuccess, fontSize = 11.sp, modifier = Modifier.padding(8.dp), fontWeight = FontWeight.Bold)
                    }
                } else if (syncStatus is SyncResult.Error) {
                    Surface(color = MatarErrorBg, shape = RoundedCornerShape(8.dp)) {
                        Text((syncStatus as SyncResult.Error).message, color = MatarError, fontSize = 11.sp, modifier = Modifier.padding(8.dp), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Fraud Audit Logs Header
        Text("سجل كشف التلاعب والمخالفات الأمنية:", fontWeight = FontWeight.Bold, fontSize = 14.sp)

        if (fraudLogs.isEmpty()) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                    Text("لا يوجد أي تنبيهات تلاعب أو محاولات اختراق مسجلة 🛡️", fontSize = 12.sp)
                }
            }
        } else {
            fraudLogs.forEach { log ->
                Card(colors = CardDefaults.cardColors(containerColor = MatarErrorBg), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.employeeName, fontWeight = FontWeight.Bold, color = MatarError, fontSize = 13.sp)
                            Text(log.eventType, fontSize = 11.sp, color = MatarError, fontWeight = FontWeight.Bold)
                        }
                        Text("تفاصيل: ${log.details}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("الجهاز: ${log.deviceId}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
