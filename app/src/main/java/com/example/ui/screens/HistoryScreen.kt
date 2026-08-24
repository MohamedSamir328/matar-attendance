package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AttendanceLog
import com.example.data.model.AttendanceType
import com.example.data.model.Employee
import com.example.data.model.LeaveRequest
import com.example.ui.components.GeofenceStatusChip
import com.example.ui.components.LeaveStatusChip
import com.example.ui.theme.*
import com.example.ui.viewmodel.LeaveViewModel
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryScreen(
    employee: Employee,
    mainViewModel: MainViewModel,
    leaveViewModel: LeaveViewModel
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Attendance, 1 = Leaves

    val attendanceLogs by mainViewModel.getLogsForEmployee(employee.id).collectAsState(initial = emptyList())
    val leaveRequests by leaveViewModel.getEmployeeRequests(employee.id).collectAsState(initial = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "سجل النشاطات والطلبات",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Tab Selector
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.clip(RoundedCornerShape(12.dp))
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("سجل الحضور والإنصراف", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("سجل الإجازات", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (selectedTab == 0) {
            // Attendance Summary Breakdown Card
            val totalPresent = attendanceLogs.filter { it.type == AttendanceType.CHECK_IN }.distinctBy {
                SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date(it.timestamp))
            }.size

            val totalDeductionFraction = attendanceLogs
                .filter { it.type == AttendanceType.CHECK_IN }
                .sumOf { it.deductionFraction.toDouble() }

            // Estimate workdays in current month up to today (excluding Friday/Saturday weekend days)
            val calendar = Calendar.getInstance()
            val currentDayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
            var totalWorkDaysSoFar = 0
            val monthCal = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
            for (d in 1..currentDayOfMonth) {
                val dayOfWeek = monthCal.get(Calendar.DAY_OF_WEEK)
                if (dayOfWeek != Calendar.FRIDAY && dayOfWeek != Calendar.SATURDAY) {
                    totalWorkDaysSoFar++
                }
                monthCal.add(Calendar.DAY_OF_MONTH, 1)
            }

            val approvedLeaveDaysCount = leaveRequests.filter { it.status == com.example.data.model.LeaveStatus.APPROVED }.sumOf { it.durationDays }
            val estimatedAbsenceWithoutPermission = (totalWorkDaysSoFar - totalPresent - approvedLeaveDaysCount).coerceAtLeast(0)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ملخص الشهر الحالي (المحاسبة والتكاليف):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MatarNavy
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("الحضور", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$totalPresent يوم", fontWeight = FontWeight.Bold, color = MatarSuccess, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("غياب بدون إذن", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$estimatedAbsenceWithoutPermission يوم", fontWeight = FontWeight.Bold, color = MatarError, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("إجازات معتمدة", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$approvedLeaveDaysCount يوم", fontWeight = FontWeight.Bold, color = MatarGold, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("خصم التأخير", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${String.format(Locale.ENGLISH, "%.2f", totalDeductionFraction)} يوم", fontWeight = FontWeight.Bold, color = MatarWarning, fontSize = 14.sp)
                        }
                    }
                }
            }

            // Attendance Logs List
            if (attendanceLogs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("لا يوجد سجلات حضور حتى الآن", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(attendanceLogs) { log ->
                        AttendanceLogCard(log = log)
                    }
                }
            }
        } else {
            // Leave Requests List
            if (leaveRequests.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("لا يوجد طلبات إجازة سابقة", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(leaveRequests) { request ->
                        LeaveRequestCard(request = request)
                    }
                }
            }
        }
    }
}

@Composable
fun AttendanceLogCard(log: AttendanceLog) {
    val sdf = SimpleDateFormat("yyyy/MM/dd - hh:mm a", Locale.forLanguageTag("ar"))
    val formattedTime = sdf.format(Date(log.timestamp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (log.type == AttendanceType.CHECK_IN) MatarSuccessBg else MatarWarningBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = log.type.arabicName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (log.type == AttendanceType.CHECK_IN) MatarSuccess else MatarWarning,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                Text(formattedTime, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            GeofenceStatusChip(
                isWithin = log.isWithinGeofence,
                zoneName = log.zoneName
            )

            if (log.type == AttendanceType.CHECK_IN && log.deductionText.isNotEmpty()) {
                Surface(
                    color = if (log.deductionFraction > 0f) MatarWarningBg else MatarSuccessBg,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = log.deductionText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (log.deductionFraction > 0f) MatarWarning else MatarSuccess,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = "الإحداثيات: ${log.lat.toString().take(7)}, ${log.lng.toString().take(7)} (المسافة: ${log.distanceMeters} م)",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LeaveRequestCard(request: LeaveRequest) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "إجازة ${request.leaveType.arabicName} (${request.durationDays} أيام)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                LeaveStatusChip(status = request.status)
            }

            Text(
                text = "من ${request.startDate} إلى ${request.returnDate}",
                fontSize = 12.sp,
                color = MatarNavy
            )

            if (request.reason.isNotBlank()) {
                Text(
                    text = "السبب: ${request.reason}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (request.deductedDays > 0) {
                Surface(
                    color = MatarWarningBg,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "يتضمن خصم ${request.deductedDays} أيام من الراتب",
                        fontSize = 11.sp,
                        color = MatarWarning,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (request.approvedBy != null) {
                Text(
                    text = "المعتمد/المراجع: ${request.approvedBy} في ${request.decidedAt}",
                    fontSize = 11.sp,
                    color = if (request.status == com.example.data.model.LeaveStatus.APPROVED) MatarSuccess else MatarError,
                    fontWeight = FontWeight.Medium
                )
            }

            if (request.status == com.example.data.model.LeaveStatus.REJECTED && !request.rejectionReason.isNullOrBlank()) {
                Surface(
                    color = MatarErrorBg,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "سبب الرفض: ${request.rejectionReason}",
                            fontSize = 12.sp,
                            color = MatarError,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
