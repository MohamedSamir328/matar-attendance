package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Employee
import com.example.data.model.LeaveType
import com.example.ui.components.LeaveStatusChip
import com.example.ui.theme.*
import com.example.ui.viewmodel.LeaveSubmitState
import com.example.ui.viewmodel.LeaveViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaveScreen(
    employee: Employee,
    leaveViewModel: LeaveViewModel
) {
    val submitState by leaveViewModel.submitState.collectAsState()

    var selectedLeaveType by remember { mutableStateOf(LeaveType.ANNUAL) }
    var startDate by remember { mutableStateOf("2026-08-10") }
    var returnDate by remember { mutableStateOf("2026-08-14") }
    var reason by remember { mutableStateOf("") }

    val calcResult = remember(startDate, returnDate, selectedLeaveType, employee.annualBalance, employee.casualBalance) {
        leaveViewModel.calculatePreview(
            startDate = startDate,
            returnDate = returnDate,
            leaveType = selectedLeaveType,
            annualBalance = employee.annualBalance,
            casualBalance = employee.casualBalance
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "طلب إجازة جديدة",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Live Balance Preview Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MatarNavy)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "رصيد الإجازات المتبقي لعام 2026",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = "الرصيد", tint = MatarGoldLight)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Annual Card
                        Surface(
                            color = Color.White.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("اعتيادية", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                                Text(
                                    text = "${employee.annualBalance} يوم",
                                    color = MatarTealLight,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Casual Card
                        Surface(
                            color = Color.White.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("عارضة", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                                Text(
                                    text = "${employee.casualBalance} يوم",
                                    color = MatarGoldLight,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Leave Type Selector
            Text(
                text = "نوع الإجازة المطلوبة:",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LeaveType.entries.forEach { type ->
                    val isSelected = selectedLeaveType == type
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedLeaveType = type },
                        label = { Text(type.arabicName, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MatarTeal,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Dates Pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("تاريخ البداية") },
                    leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = "تاريخ") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("start_date_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = returnDate,
                    onValueChange = { returnDate = it },
                    label = { Text("تاريخ العودة") },
                    leadingIcon = { Icon(Icons.Default.Event, contentDescription = "عودة") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("return_date_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Live Calculation & Deduction Warning Engine
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (calcResult.isExceedingBalance) MatarWarningBg else MaterialTheme.colorScheme.secondaryContainer
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مدة الإجازة المحسوبة تلقائياً:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${calcResult.durationDays} يوم",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MatarNavy
                        )
                    }

                    if (calcResult.deductedDays > 0) {
                        HorizontalDivider(color = Color.Black.copy(alpha = 0.1f))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = "خصم راتب", tint = MatarWarning)
                            Text(
                                text = "تنبيه خصم: سيتم احتساب ${calcResult.deductedDays} يوم إجازة بدون أجر (خصم من الراتب) لعدم كفاية الرصيد.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MatarWarning
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("سبب الإجازة (اختياري)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .testTag("leave_reason_input"),
                shape = RoundedCornerShape(12.dp),
                maxLines = 3
            )

            Button(
                onClick = {
                    leaveViewModel.submitRequest(
                        employee = employee,
                        leaveType = selectedLeaveType,
                        startDate = startDate,
                        returnDate = returnDate,
                        reason = reason
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_leave_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MatarNavy),
                enabled = submitState !is LeaveSubmitState.Submitting
            ) {
                if (submitState is LeaveSubmitState.Submitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("تقديم طلب الإجازة للمدير المباشر", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (submitState is LeaveSubmitState.Success) {
                val req = (submitState as LeaveSubmitState.Success).request
                AlertDialog(
                    onDismissRequest = { leaveViewModel.resetSubmitState() },
                    title = { Text("تم إرسال الطلب بنجاح!", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("تم توجيه الطلب آلياً إلى المدير المباشر للمراجعة.")
                            Text("رقم الطلب: #${req.id}", fontWeight = FontWeight.Bold)
                            Text("الحالة الحالية: قيد المراجعة", color = MatarWarning)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { leaveViewModel.resetSubmitState() }) {
                            Text("تم")
                        }
                    }
                )
            }
        }
    }
}
