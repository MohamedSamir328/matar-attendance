package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.example.data.local.MatarDatabase
import com.example.data.preferences.DevicePreferencesManager
import com.example.data.repository.*
import com.example.ui.components.BiometricPromptManager
import com.example.ui.screens.*
import com.example.ui.theme.MatarNavy
import com.example.ui.theme.MatarTeal
import com.example.ui.theme.MatarTheme
import com.example.ui.viewmodel.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class MainActivity : FragmentActivity() {

    private lateinit var database: MatarDatabase
    private lateinit var devicePrefsManager: DevicePreferencesManager
    private lateinit var authRepository: AuthRepository
    private lateinit var attendanceRepository: AttendanceRepository
    private lateinit var leaveRepository: LeaveRepository
    private lateinit var fraudRepository: FraudRepository
    private lateinit var notificationRepository: NotificationRepository
    private lateinit var supabaseSyncRepository: SupabaseSyncRepository

    private lateinit var authViewModel: AuthViewModel
    private lateinit var mainViewModel: MainViewModel
    private lateinit var leaveViewModel: LeaveViewModel
    private lateinit var biometricPromptManager: BiometricPromptManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        database = MatarDatabase.getDatabase(this, lifecycleScope)
        devicePrefsManager = DevicePreferencesManager(this)

        authRepository = AuthRepository(database.employeeDao(), database.fraudLogDao(), devicePrefsManager)
        attendanceRepository = AttendanceRepository(database.attendanceDao(), database.geofenceZoneDao(), database.fraudLogDao(), database.workScheduleDao())
        leaveRepository = LeaveRepository(database.leaveRequestDao(), database.employeeDao(), database.notificationDao())
        fraudRepository = FraudRepository(database.fraudLogDao())
        notificationRepository = NotificationRepository(database.notificationDao())
        supabaseSyncRepository = SupabaseSyncRepository(database.attendanceDao(), database.leaveRequestDao(), database.employeeDao(), database.geofenceZoneDao())

        authViewModel = AuthViewModel(authRepository)
        mainViewModel = MainViewModel(attendanceRepository, authRepository)
        leaveViewModel = LeaveViewModel(leaveRepository)
        biometricPromptManager = BiometricPromptManager(this)

        val installationId = runBlocking { devicePrefsManager.getOrGenerateInstallationId() }

        setContent {
            MatarTheme {
                // RTL Arabic Layout Provider
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val authState by authViewModel.uiState.collectAsState()
                    val currentEmployee by authViewModel.currentEmployee.collectAsState()

                    if (authState is AuthUiState.Authenticated && currentEmployee != null) {
                        MainAppScreen(
                            employee = currentEmployee!!,
                            installationId = installationId,
                            database = database,
                            notificationRepository = notificationRepository,
                            supabaseSyncRepository = supabaseSyncRepository,
                            authViewModel = authViewModel,
                            mainViewModel = mainViewModel,
                            leaveViewModel = leaveViewModel,
                            biometricPromptManager = biometricPromptManager
                        )
                    } else {
                        LoginScreen(
                            authViewModel = authViewModel,
                            installationId = installationId,
                            onLoginSuccess = { authViewModel.checkSession() }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    employee: com.example.data.model.Employee,
    installationId: String,
    database: MatarDatabase,
    notificationRepository: NotificationRepository,
    supabaseSyncRepository: SupabaseSyncRepository,
    authViewModel: AuthViewModel,
    mainViewModel: MainViewModel,
    leaveViewModel: LeaveViewModel,
    biometricPromptManager: BiometricPromptManager
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNotificationDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val notifications by notificationRepository.getNotifications(employee.id).collectAsState(initial = emptyList())
    val unreadCount by notificationRepository.getUnreadCount(employee.id).collectAsState(initial = 0)

    val isTopAdmin = employee.role == com.example.data.model.EmployeeRole.EXECUTIVE_DIRECTOR ||
            employee.role == com.example.data.model.EmployeeRole.HR_MANAGER

    if (showNotificationDialog) {
        com.example.ui.components.NotificationDialog(
            notifications = notifications,
            onMarkAllRead = {
                scope.launch { notificationRepository.markAllAsRead(employee.id) }
            },
            onDismiss = { showNotificationDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("مطر للمصاعد", fontWeight = FontWeight.Bold, color = MatarNavy, fontSize = 18.sp)
                    }
                },
                actions = {
                    IconButton(onClick = { showNotificationDialog = true }) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge { Text(unreadCount.toString()) }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "الإشعارات", tint = MatarNavy)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "الرئيسية") },
                    label = { Text("الرئيسية", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("nav_tab_home")
                )

                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "الإجازات") },
                    label = { Text("الإجازات", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("nav_tab_leave")
                )

                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.History, contentDescription = "السجل") },
                    label = { Text("السجل", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("nav_tab_history")
                )

                if (employee.role.isManager) {
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.SupervisorAccount, contentDescription = "الاعتمادات") },
                        label = { Text("الاعتمادات", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("nav_tab_approvals")
                    )
                }

                if (isTopAdmin) {
                    NavigationBarItem(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = "الإدارة") },
                        label = { Text("لوحة التحكم", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("nav_tab_admin")
                    )
                }

                val profileTabIndex = if (isTopAdmin) 5 else if (employee.role.isManager) 4 else 3
                NavigationBarItem(
                    selected = selectedTab == profileTabIndex,
                    onClick = { selectedTab = profileTabIndex },
                    icon = { Icon(Icons.Default.Person, contentDescription = "حسابي") },
                    label = { Text("حسابي", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("nav_tab_profile")
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                0 -> HomeScreen(employee = employee, mainViewModel = mainViewModel, biometricPromptManager = biometricPromptManager)
                1 -> LeaveScreen(employee = employee, leaveViewModel = leaveViewModel)
                2 -> HistoryScreen(employee = employee, mainViewModel = mainViewModel, leaveViewModel = leaveViewModel)
                3 -> {
                    if (employee.role.isManager) {
                        ManagerApprovalScreen(currentManager = employee, leaveViewModel = leaveViewModel, workScheduleDao = database.workScheduleDao())
                    } else {
                        ProfileScreen(employee = employee, installationId = installationId, authViewModel = authViewModel)
                    }
                }
                4 -> {
                    if (isTopAdmin) {
                        AdminControlScreen(
                            employeeDao = database.employeeDao(),
                            zoneDao = database.geofenceZoneDao(),
                            fraudDao = database.fraudLogDao(),
                            workScheduleDao = database.workScheduleDao(),
                            onTriggerSupabaseSync = { supabaseSyncRepository.syncAll() }
                        )
                    } else {
                        ProfileScreen(employee = employee, installationId = installationId, authViewModel = authViewModel)
                    }
                }
                5 -> ProfileScreen(employee = employee, installationId = installationId, authViewModel = authViewModel)
            }
        }
    }
}
