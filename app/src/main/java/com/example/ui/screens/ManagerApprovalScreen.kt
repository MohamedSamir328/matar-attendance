package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WorkScheduleDao
import com.example.data.model.AttendanceUnlockRequest
import com.example.data.model.Employee
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.ui.theme.*
import com.example.ui.viewmodel.LeaveViewModel
import kotlinx.coroutines.launch

@Composable
fun ManagerApprovalScreen(
    currentManager: Employee,
    leaveViewModel: LeaveViewModel,
    workScheduleDao: WorkScheduleDao? = null
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Leaves, 1 = Unlock Requests
    val pendingRequests by leaveViewModel.getPendingRequests().collectAsState(initial = emptyList())
    val unlockRequests by (workScheduleDao?.getAllUnlockRequests() ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsState(initial = emptyList())
    val pendingUnlockRequests = unlockRequests.filter { it.status == LeaveStatus.PENDING }

    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Icon(Icons.Default.SupervisorAccount, contentDescription = "الإدارة", tint = MatarNavy, modifier = Modifier.size(28.dp))
            Column {
                Text("لوحة الاعتمادات وطلبات الفريق", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("المسؤول: ${currentManager.fullName} (${currentManager.role.arabicTitle})", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("طلبات الإجازات (${pendingRequests.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("طلبات فتح التسجيل (${pendingUnlockRequests.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (selectedTab == 0) {
            if (pendingRequests.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("لا يوجد طلبات إجازة قيد المراجعة حالياً 🎉", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(pendingRequests) { request ->
                        PendingRequestCard(
                            request = request,
                            onApprove = { leaveViewModel.approveRequest(request.id, currentManager.fullName) },
                            onReject = { reason -> leaveViewModel.rejectRequest(request.id, currentManager.fullName, reason) }
                        )
                    }
                }
            }
        } else {
            if (pendingUnlockRequests.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("لا يوجد طلبات فتح تسجيل قيد المراجعة حالياً ✨", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(pendingUnlockRequests) { req ->
                        PendingUnlockCard(
                            req = req,
                            onApprove = {
                                scope.launch {
                                    workScheduleDao?.updateUnlockStatus(req.id, LeaveStatus.APPROVED, currentManager.fullName, "")
                                }
                            },
                            onReject = {
                                scope.launch {
                                    workScheduleDao?.updateUnlockStatus(req.id, LeaveStatus.REJECTED, currentManager.fullName, "")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PendingUnlockCard(
    req: AttendanceUnlockRequest,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(req.employeeName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("قسم ${req.department.arabicName} | تاريخ: ${req.requestDate}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    color = MatarWarningBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = null, tint = MatarGold, modifier = Modifier.size(16.dp))
                        Text("طلب فتح تسجيل يومي", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MatarGold)
                    }
                }
            }

            HorizontalDivider()

            Text("مبرر طلب الفتح: ${req.reason}", fontSize = 13.sp, fontWeight = FontWeight.Medium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(containerColor = MatarSuccess),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "قبول", tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("موافقة وفتح التسجيل")
                }

                Button(
                    onClick = onReject,
                    colors = ButtonDefaults.buttonColors(containerColor = MatarError),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "رفض", tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("رفض الطلب")
                }
            }
        }
    }
}

@Composable
fun PendingRequestCard(
    request: LeaveRequest,
    onApprove: () -> Unit,
    onReject: (String) -> Unit
) {
    var showRejectDialog by remember { mutableStateOf(false) }
    var rejectionReasonInput by remember { mutableStateOf("") }

    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text("رفض طلب الإجازة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("يرجى كتابة سبب رفض إجازة الموظف (${request.employeeName}) وسيتم إشعار الموظف به تلقائياً:")
                    OutlinedTextField(
                        value = rejectionReasonInput,
                        onValueChange = { rejectionReasonInput = it },
                        label = { Text("سبب الرفض (مطلوب)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (rejectionReasonInput.isNotBlank()) {
                            onReject(rejectionReasonInput)
                            showRejectDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MatarError),
                    enabled = rejectionReasonInput.isNotBlank()
                ) {
                    Text("تأكيد الرفض والإشعار")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRejectDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(request.employeeName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("قسم ${request.department.arabicName}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    color = MatarWarningBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "طلب إجازة ${request.leaveType.arabicName}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MatarNavy,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("من ${request.startDate} إلى ${request.returnDate}", fontSize = 13.sp)
                Text("المدة: ${request.durationDays} يوم", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            if (request.reason.isNotBlank()) {
                Text("السبب: ${request.reason}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (request.deductedDays > 0) {
                Text(
                    text = "تنبيه: سيتضمن الاعتماد خصم ${request.deductedDays} أيام من الراتب",
                    fontSize = 11.sp,
                    color = MatarError,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(containerColor = MatarSuccess),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "قبول", tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("قبول الطلب")
                }

                Button(
                    onClick = { showRejectDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MatarError),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "رفض", tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("رفض الطلب")
                }
            }
        }
    }
}
