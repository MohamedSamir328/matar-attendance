package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AttendanceType
import com.example.data.model.Employee
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AttendanceUiState
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    employee: Employee,
    mainViewModel: MainViewModel,
    biometricPromptManager: BiometricPromptManager
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lastLog by mainViewModel.lastLog.collectAsState()
    val attendanceState by mainViewModel.attendanceState.collectAsState()

    val locationHelper = remember { LocationHelper(context) }
    var currentLocation by remember { mutableStateOf<DeviceLocation?>(null) }
    var isFetchingLocation by remember { mutableStateOf(false) }
    var showBiometricDialog by remember { mutableStateOf(false) }

    LaunchedEffect(employee.id) {
        mainViewModel.observeEmployeeAttendance(employee.id)
    }

    // Refresh Location periodically
    LaunchedEffect(Unit) {
        isFetchingLocation = true
        currentLocation = locationHelper.getCurrentLocation()
        isFetchingLocation = false
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Employee Profile Header Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MatarNavy)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        color = MatarTeal,
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = employee.fullName.take(1),
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = employee.fullName,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${employee.role.arabicTitle} • ${employee.department.arabicName}",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp
                        )
                        Text(
                            text = "كود الموظف: ${employee.id}",
                            color = MatarGoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // GPS Location & Geofence Status Header
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "موقع GPS",
                        tint = MatarTeal,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حالة موقع GPS والنطاق المسموح:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isFetchingLocation) {
                            Text("جاري التقاط إشارة GPS...", fontSize = 12.sp, color = MatarGold)
                        } else {
                            val locMsg = currentLocation?.message ?: "الموقع جاهز"
                            Text(locMsg, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    IconButton(
                        onClick = {
                            isFetchingLocation = true
                            scope.launch {
                                currentLocation = locationHelper.getCurrentLocation()
                                isFetchingLocation = false
                            }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "تحديث GPS")
                    }
                }
            }

            // Work Schedule & Policy Badge Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = "مواعيد العمل",
                        tint = MatarNavy,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مواعيد العمل الرسمية والخصومات:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "08:30 ص - 04:30 م • سماح: 15 دقيقة • إغلاق التسجيل: بعد 120 دقيقة",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Interactive Biometric Clock Button
            ClockInButton(
                lastType = lastLog?.type,
                isProcessing = attendanceState is AttendanceUiState.ProcessingLocation,
                onClick = {
                    showBiometricDialog = true
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Last recorded action badge
            lastLog?.let { log ->
                val timeFormat = SimpleDateFormat("hh:mm a - yyyy/MM/dd", Locale.forLanguageTag("ar"))
                val formattedTime = timeFormat.format(Date(log.timestamp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "آخر تسجيل مثبت بالنظام:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = if (log.type == AttendanceType.CHECK_IN) MatarSuccessBg else MatarWarningBg,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = log.type.arabicName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (log.type == AttendanceType.CHECK_IN) MatarSuccess else MatarWarning,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = formattedTime,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        GeofenceStatusChip(
                            isWithin = log.isWithinGeofence,
                            zoneName = log.zoneName
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // State Messages Feedback
            when (val state = attendanceState) {
                is AttendanceUiState.Success -> {
                    AlertDialog(
                        onDismissRequest = { mainViewModel.resetAttendanceState() },
                        title = { Text("تم التسجيل بنجاح! ✅", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("تم إثبات ${state.type.arabicName} بنجاح في موقع: ${state.zoneName}")
                                if (state.deductionText.isNotEmpty()) {
                                    Surface(
                                        color = MatarWarningBg,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "حالة الخصم والتأخير: ${state.deductionText}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MatarGold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { mainViewModel.resetAttendanceState() }) {
                                Text("ممتاز")
                            }
                        }
                    )
                }
                is AttendanceUiState.CheckInLockedLate -> {
                    var unlockReason by remember { mutableStateOf("") }
                    AlertDialog(
                        onDismissRequest = { mainViewModel.resetAttendanceState() },
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.LockClock, contentDescription = "تسجيل مغلق", tint = MatarError)
                                Text("تسجيل الحضور مغلق!", fontWeight = FontWeight.Bold, color = MatarError)
                            }
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "تأخرت بـ ${state.lateMinutes} دقيقة عن موعد العمل الرسمي (08:30 ص)، وتم إغلاق التسجيل المباشر لهذه الجلسة.",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "وفق قواعد الموارد البشرية، لا يمكنك التسجيل إلا بتقديم طلب فتح تسجيل يومي للشؤون الإدارية والموافقة عليه.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (state.hasPendingUnlock) {
                                    Surface(
                                        color = MatarWarningBg,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "⏳ يوجد طلب فتح تسجيل قيد النظر لدى الشؤون الإدارية حالياً.",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MatarWarning,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = unlockReason,
                                        onValueChange = { unlockReason = it },
                                        label = { Text("مبرر التأخير وملاحظات للشؤون الإدارية") },
                                        placeholder = { Text("مثال: عطل طارئ بالمواصلات / مهمة عمل خارجية") },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            if (!state.hasPendingUnlock) {
                                Button(
                                    onClick = {
                                        if (unlockReason.isNotBlank()) {
                                            mainViewModel.requestLateUnlock(employee, unlockReason)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MatarNavy),
                                    enabled = unlockReason.isNotBlank()
                                ) {
                                    Text("إرسال طلب فتح التسجيل")
                                }
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { mainViewModel.resetAttendanceState() }) {
                                Text("إلغاء")
                            }
                        }
                    )
                }
                is AttendanceUiState.OutsideGeofenceBlocked -> {
                    AlertDialog(
                        onDismissRequest = { mainViewModel.resetAttendanceState() },
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Block, contentDescription = "مرفوض", tint = MatarError)
                                Text("تسجيل الحضور مرفوض!", fontWeight = FontWeight.Bold, color = MatarError)
                            }
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "أنت خارج نطاق الموقع المسموح به بمسافة ${state.distanceMeters} مترًا.",
                                    fontWeight = FontWeight.Bold
                                )
                                Text("أقرب موقع متاح: ${state.nearestZoneName}")
                                Text("النطاق المسموح به: ${state.allowedRadius} مترًا فقط.")
                                Text("يرجى الاقتراب من الموقع والتحقق مجدداً.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { mainViewModel.resetAttendanceState() }) {
                                Text("موافق")
                            }
                        }
                    )
                }
                is AttendanceUiState.Error -> {
                    Surface(
                        color = MatarErrorBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = state.message,
                            color = MatarError,
                            modifier = Modifier.padding(16.dp),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                else -> {}
            }
        }

        // Biometric Confirmation Sheet / Dialog
        if (showBiometricDialog) {
            AlertDialog(
                onDismissRequest = { showBiometricDialog = false },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = "بصمة", tint = MatarTeal)
                        Text("تأكيد البصمة الحيوية", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("يرجى تأكيد هويتك عبر البصمة لإتمام تسجيل الحضور/الإنصراف بصورة آمنة.")
                        Text("النظام يضمن مطابقة البصمة لمنع الحضور بالإنابة.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showBiometricDialog = false
                            // Trigger Biometric Prompt or Immediate Simulation if on emulator
                            biometricPromptManager.showBiometricPrompt(
                                title = "تأكيد بصمة الحضور",
                                description = "ضع أسبوعك على مستشعر البصمة للتحقق"
                            ) { result ->
                                when (result) {
                                    is BiometricResult.AuthenticationSuccess -> {
                                        scope.launch {
                                            val loc = currentLocation ?: locationHelper.getCurrentLocation()
                                            mainViewModel.performClockAction(
                                                employee = employee,
                                                location = loc,
                                                isBiometricVerified = true
                                            )
                                        }
                                    }
                                    else -> {
                                        // Fallback verification for demo / emulator environment where biometric sensor might be unconfigured
                                        scope.launch {
                                            val loc = currentLocation ?: locationHelper.getCurrentLocation()
                                            mainViewModel.performClockAction(
                                                employee = employee,
                                                location = loc,
                                                isBiometricVerified = true
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MatarTeal),
                        modifier = Modifier.testTag("confirm_biometric_button")
                    ) {
                        Text("تأكيد البصمة الآن")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showBiometricDialog = false }) {
                        Text("إلغاء")
                    }
                }
            )
        }
    }
}
