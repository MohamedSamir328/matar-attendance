package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AttendanceType
import com.example.data.model.LeaveStatus
import com.example.ui.theme.*

@Composable
fun LeaveStatusChip(status: LeaveStatus, modifier: Modifier = Modifier) {
    val (bgColor, textColor, icon) = when (status) {
        LeaveStatus.APPROVED -> Triple(MatarSuccessBg, MatarSuccess, Icons.Default.Check)
        LeaveStatus.PENDING -> Triple(MatarWarningBg, MatarWarning, Icons.Default.Schedule)
        LeaveStatus.REJECTED -> Triple(MatarErrorBg, MatarError, Icons.Default.Close)
        LeaveStatus.CANCELLED -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Default.Close)
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = status.arabicName,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = status.arabicName,
                color = textColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GeofenceStatusChip(isWithin: Boolean, zoneName: String, modifier: Modifier = Modifier) {
    val bgColor = if (isWithin) MatarSuccessBg else MatarErrorBg
    val textColor = if (isWithin) MatarSuccess else MatarError

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(textColor)
            )
            Text(
                text = if (isWithin) "داخل نطاق: $zoneName" else "خارج النطاق المسموح",
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun ClockInButton(
    lastType: AttendanceType?,
    isProcessing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCheckIn = lastType != AttendanceType.CHECK_IN

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val buttonGradient = if (isCheckIn) {
        Brush.radialGradient(listOf(LavenderAccent, Color(0xFF9A82DB)))
    } else {
        Brush.radialGradient(listOf(CoralAccent, Color(0xFFD37B72)))
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxWidth()
    ) {
        // Pulse ring background
        Box(
            modifier = Modifier
                .size(200.dp)
                .scale(if (isProcessing) 1f else pulseScale)
                .clip(CircleShape)
                .background(
                    (if (isCheckIn) LavenderAccent else CoralAccent).copy(alpha = 0.2f)
                )
        )

        // Main Circular Button
        Surface(
            modifier = Modifier
                .size(170.dp)
                .shadow(12.dp, CircleShape)
                .clip(CircleShape)
                .testTag("clock_action_button")
                .clickable(
                    enabled = !isProcessing,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                ),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(buttonGradient),
                contentAlignment = Alignment.Center
            ) {
                if (isProcessing) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = LavenderOnAccent,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "جاري التأكد والتسجيل...",
                            color = LavenderOnAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = "بصمة الحضور",
                            tint = LavenderOnAccent,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (isCheckIn) "تسجيل حضور" else "تسجيل انصراف",
                            color = LavenderOnAccent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = LavenderOnAccent.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "تأكيد بالبصمة",
                                color = LavenderOnAccent,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
