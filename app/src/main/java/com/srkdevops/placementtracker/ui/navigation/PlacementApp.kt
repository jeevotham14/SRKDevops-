package com.srkdevops.placementtracker.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.srkdevops.placementtracker.data.ApiClient
import com.srkdevops.placementtracker.data.SecureSessionStore
import com.srkdevops.placementtracker.ui.components.CloudInfinityLogo
import com.srkdevops.placementtracker.ui.model.BottomNavTab
import com.srkdevops.placementtracker.ui.model.PlacementAppState
import com.srkdevops.placementtracker.ui.model.UserRole
import com.srkdevops.placementtracker.ui.screens.AddEditCompanyCallScreen
import com.srkdevops.placementtracker.ui.screens.AddEditHrContactScreen
import com.srkdevops.placementtracker.ui.screens.AdminDashboardScreen
import com.srkdevops.placementtracker.ui.screens.CompanyCallsScreen
import com.srkdevops.placementtracker.ui.screens.CoordinatorDashboardScreen
import com.srkdevops.placementtracker.ui.screens.HrContactsScreen
import com.srkdevops.placementtracker.ui.screens.InterviewsScreen
import com.srkdevops.placementtracker.ui.screens.LoginScreen
import com.srkdevops.placementtracker.ui.screens.RegisterScreen
import com.srkdevops.placementtracker.ui.screens.StudentDetailScreen
import com.srkdevops.placementtracker.ui.screens.StudentsScreen
import com.srkdevops.placementtracker.ui.screens.TeamChatScreen
import com.srkdevops.placementtracker.ui.theme.CardBorder
import com.srkdevops.placementtracker.ui.theme.CardWhite
import com.srkdevops.placementtracker.ui.theme.HeaderSubtitle
import com.srkdevops.placementtracker.ui.theme.IndigoPrimary
import com.srkdevops.placementtracker.ui.theme.NavyDeep
import com.srkdevops.placementtracker.ui.theme.NavyHeader
import com.srkdevops.placementtracker.ui.theme.PurpleSoft
import com.srkdevops.placementtracker.ui.theme.TextPrimary
import com.srkdevops.placementtracker.ui.theme.TextSecondary
import kotlinx.coroutines.launch

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val COORDINATOR_DASHBOARD = "coordinator_dashboard"
    const val ADMIN_DASHBOARD = "admin_dashboard"
    const val STUDENTS = "students"
    const val STUDENT_DETAIL = "student_detail/{studentId}"
    const val CALLS = "calls"
    const val ADD_COMPANY_CALL = "add_company_call?callId={callId}&studentId={studentId}"
    const val INTERVIEWS = "interviews"
    const val HR_CONTACTS = "hr_contacts"
    const val ADD_HR_CONTACT = "add_hr_contact?hrId={hrId}"
    const val TEAM_CHAT = "team_chat"

    fun studentDetail(studentId: Long) = "student_detail/$studentId"
    fun addCompanyCall(callId: Long = -1L, studentId: Long = -1L) =
        "add_company_call?callId=$callId&studentId=$studentId"

    fun addHrContact(hrId: Long = -1L) = "add_hr_contact?hrId=$hrId"
}

@Composable
fun PlacementApp() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val sessionStore = remember { SecureSessionStore(context) }
    val apiClient = remember { ApiClient(sessionStore) }
    val appState = remember { PlacementAppState(sessionStore, apiClient, scope) }

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        appState.restoreSessionIfPresent()
    }

    if (appState.isRestoringSession) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NavyDeep),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CloudInfinityLogo(modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(16.dp))
                CircularProgressIndicator(color = CardWhite)
            }
        }
        return
    }

    val currentUser = appState.currentUser
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val gesturesEnabled = currentRoute == Routes.COORDINATOR_DASHBOARD || currentRoute == Routes.ADMIN_DASHBOARD

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun homeRouteForCurrentUser(): String {
        return if (appState.currentUser?.role == UserRole.ADMIN) {
            Routes.ADMIN_DASHBOARD
        } else {
            Routes.COORDINATOR_DASHBOARD
        }
    }

    fun navigateToHome() {
        val target = homeRouteForCurrentUser()
        navController.navigate(target) {
            popUpTo(target) { inclusive = true }
            launchSingleTop = true
        }
    }

    fun navigateFromBottomTab(tab: BottomNavTab) {
        val route = when (tab) {
            BottomNavTab.HOME -> homeRouteForCurrentUser()
            BottomNavTab.STUDENTS -> Routes.STUDENTS
            BottomNavTab.CALLS -> Routes.CALLS
            BottomNavTab.INTERVIEWS -> Routes.INTERVIEWS
            BottomNavTab.HR -> Routes.HR_CONTACTS
            BottomNavTab.CHAT -> Routes.TEAM_CHAT
        }
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = gesturesEnabled,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = CardWhite) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyHeader)
                        .statusBarsPadding()
                        .padding(20.dp)
                ) {
                    CloudInfinityLogo(modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = currentUser?.name ?: "SRK DevOps Team",
                        color = CardWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${currentUser?.email.orEmpty()} • ${currentUser?.role?.label.orEmpty()}",
                        color = HeaderSubtitle,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Admin sees BOTH Admin Dashboard and Coordinator Dashboard; Coordinator sees ONLY Coordinator Dashboard.
                if (currentUser?.role == UserRole.ADMIN) {
                    NavigationDrawerItem(
                        label = { Text("Admin Dashboard") },
                        icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                        selected = currentRoute == Routes.ADMIN_DASHBOARD,
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = PurpleSoft,
                            selectedIconColor = IndigoPrimary,
                            selectedTextColor = IndigoPrimary
                        ),
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(Routes.ADMIN_DASHBOARD) { launchSingleTop = true }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                NavigationDrawerItem(
                    label = { Text("Coordinator Dashboard") },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                    selected = currentRoute == Routes.COORDINATOR_DASHBOARD,
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = PurpleSoft,
                        selectedIconColor = IndigoPrimary,
                        selectedTextColor = IndigoPrimary
                    ),
                    onClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(Routes.COORDINATOR_DASHBOARD) { launchSingleTop = true }
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                HorizontalDivider(
                    color = CardBorder,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Students (${appState.students.size})") },
                    icon = { Icon(Icons.Default.Groups, contentDescription = null) },
                    selected = currentRoute == Routes.STUDENTS,
                    onClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(Routes.STUDENTS)
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Company Calls") },
                    icon = { Icon(Icons.Default.Phone, contentDescription = null) },
                    selected = currentRoute == Routes.CALLS,
                    onClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(Routes.CALLS)
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Interviews") },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                    selected = currentRoute == Routes.INTERVIEWS,
                    onClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(Routes.INTERVIEWS)
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("HR Contacts") },
                    icon = { Icon(Icons.Default.Badge, contentDescription = null) },
                    selected = currentRoute == Routes.HR_CONTACTS,
                    onClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(Routes.HR_CONTACTS)
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Team Group Chat") },
                    icon = { Icon(Icons.Default.ChatBubbleOutline, contentDescription = null) },
                    selected = currentRoute == Routes.TEAM_CHAT,
                    onClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(Routes.TEAM_CHAT)
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(modifier = Modifier.weight(1f))
                HorizontalDivider(color = CardBorder)

                NavigationDrawerItem(
                    label = { Text("Logout", color = TextPrimary, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = TextSecondary) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        appState.logout()
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val initialRoute = remember(appState.isRestoringSession) {
                when (currentUser?.role) {
                    UserRole.ADMIN -> Routes.ADMIN_DASHBOARD
                    UserRole.COORDINATOR -> Routes.COORDINATOR_DASHBOARD
                    null -> Routes.LOGIN
                }
            }
            NavHost(
                navController = navController,
                startDestination = initialRoute
            ) {
                composable(Routes.LOGIN) {
                    LoginScreen(
                        serverUrl = appState.serverUrl,
                        isLoading = appState.isLoading,
                        errorMessage = authError,
                        onServerUrlChange = { url ->
                            appState.updateServerUrl(url)
                            showMessage("Server URL updated")
                        },
                        onLoginClick = { email, password, role ->
                            authError = null
                            scope.launch {
                                runCatching { appState.login(email, password, role) }
                                    .onSuccess { user ->
                                        val startRoute = if (user.role == UserRole.ADMIN) {
                                            Routes.ADMIN_DASHBOARD
                                        } else {
                                            Routes.COORDINATOR_DASHBOARD
                                        }
                                        navController.navigate(startRoute) {
                                            popUpTo(Routes.LOGIN) { inclusive = true }
                                        }
                                    }
                                    .onFailure { err ->
                                        authError = err.message ?: "Login failed"
                                    }
                            }
                        },
                        onGoToRegister = {
                            authError = null
                            navController.navigate(Routes.REGISTER)
                        }
                    )
                }

                composable(Routes.REGISTER) {
                    RegisterScreen(
                        isLoading = appState.isLoading,
                        errorMessage = authError,
                        onBackToLogin = {
                            authError = null
                            navController.popBackStack()
                        },
                        onRegisterSubmit = { name, email, phone, password, confirmPassword, role, adminId ->
                            authError = null
                            scope.launch {
                                runCatching {
                                    appState.register(
                                        name = name,
                                        email = email,
                                        phone = phone,
                                        password = password,
                                        confirmPassword = confirmPassword,
                                        role = role,
                                        adminIdentifier = adminId
                                    )
                                }.onSuccess { user ->
                                    val startRoute = if (user.role == UserRole.ADMIN) {
                                        Routes.ADMIN_DASHBOARD
                                    } else {
                                        Routes.COORDINATOR_DASHBOARD
                                    }
                                    navController.navigate(startRoute) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                    showMessage("Welcome, ${user.name}!")
                                }.onFailure { err ->
                                    authError = err.message ?: "Registration failed"
                                }
                            }
                        }
                    )
                }

                composable(Routes.COORDINATOR_DASHBOARD) {
                    CoordinatorDashboardScreen(
                        state = appState,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onNotificationClick = {
                            showMessage("${appState.interviews.size} interviews & ${appState.companyCalls.size} calls synced")
                        },
                        onTabSelected = ::navigateFromBottomTab,
                        onStudentClick = { id -> navController.navigate(Routes.studentDetail(id)) },
                        onViewAllStudents = { navController.navigate(Routes.STUDENTS) },
                        onMessage = ::showMessage,
                        onSwitchToAdminDashboard = if (currentUser?.role == UserRole.ADMIN) {
                            { navController.navigate(Routes.ADMIN_DASHBOARD) { launchSingleTop = true } }
                        } else null
                    )
                }

                composable(Routes.ADMIN_DASHBOARD) {
                    // Guard: Coordinators cannot view Admin Dashboard even if navigated directly
                    if (currentUser?.role != UserRole.ADMIN) {
                        LaunchedEffect(Unit) {
                            navController.navigate(Routes.COORDINATOR_DASHBOARD) {
                                popUpTo(Routes.ADMIN_DASHBOARD) { inclusive = true }
                            }
                        }
                    } else {
                        AdminDashboardScreen(
                            state = appState,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onNotificationClick = {
                                showMessage("${appState.adminDashboard.feedbackPending} feedbacks pending")
                            },
                            onTabSelected = ::navigateFromBottomTab,
                            onSwitchToCoordinatorView = {
                                navController.navigate(Routes.COORDINATOR_DASHBOARD) { launchSingleTop = true }
                            },
                            onFeedbackMessage = ::showMessage
                        )
                    }
                }

                composable(Routes.STUDENTS) {
                    StudentsScreen(
                        state = appState,
                        onBackClick = ::navigateToHome,
                        onTabSelected = ::navigateFromBottomTab,
                        onStudentClick = { id -> navController.navigate(Routes.studentDetail(id)) },
                        onMessage = ::showMessage
                    )
                }

                composable(
                    route = Routes.STUDENT_DETAIL,
                    arguments = listOf(navArgument("studentId") { type = NavType.LongType })
                ) { backStackEntry ->
                    val studentId = backStackEntry.arguments?.getLong("studentId") ?: -1L
                    StudentDetailScreen(
                        state = appState,
                        studentId = studentId,
                        onBackClick = { navController.popBackStack() },
                        onLogCallClick = { sid ->
                            navController.navigate(Routes.addCompanyCall(studentId = sid))
                        },
                        onMessage = ::showMessage
                    )
                }

                composable(Routes.CALLS) {
                    CompanyCallsScreen(
                        state = appState,
                        onBackClick = ::navigateToHome,
                        onTabSelected = ::navigateFromBottomTab,
                        onAddCallClick = { navController.navigate(Routes.addCompanyCall()) },
                        onEditCallClick = { callId ->
                            navController.navigate(Routes.addCompanyCall(callId = callId))
                        }
                    )
                }

                composable(
                    route = Routes.ADD_COMPANY_CALL,
                    arguments = listOf(
                        navArgument("callId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        },
                        navArgument("studentId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        }
                    )
                ) { backStackEntry ->
                    val callId = backStackEntry.arguments?.getLong("callId")?.takeIf { it > 0 }
                    val studentId = backStackEntry.arguments?.getLong("studentId")?.takeIf { it > 0 }
                    AddEditCompanyCallScreen(
                        state = appState,
                        editCallId = callId,
                        initialStudentId = studentId,
                        onBackClick = { navController.popBackStack() },
                        onSaved = { msg ->
                            navController.popBackStack()
                            showMessage(msg)
                        }
                    )
                }

                composable(Routes.INTERVIEWS) {
                    InterviewsScreen(
                        state = appState,
                        onBackClick = ::navigateToHome,
                        onTabSelected = ::navigateFromBottomTab,
                        onMessage = ::showMessage
                    )
                }

                composable(Routes.HR_CONTACTS) {
                    HrContactsScreen(
                        state = appState,
                        onBackClick = ::navigateToHome,
                        onTabSelected = ::navigateFromBottomTab,
                        onAddHrClick = { navController.navigate(Routes.addHrContact()) },
                        onEditHrClick = { hrId -> navController.navigate(Routes.addHrContact(hrId)) },
                        onCallHrClick = ::showMessage
                    )
                }

                composable(
                    route = Routes.ADD_HR_CONTACT,
                    arguments = listOf(
                        navArgument("hrId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        }
                    )
                ) { backStackEntry ->
                    val hrId = backStackEntry.arguments?.getLong("hrId")?.takeIf { it > 0 }
                    AddEditHrContactScreen(
                        state = appState,
                        editHrId = hrId,
                        onBackClick = { navController.popBackStack() },
                        onSaved = { msg ->
                            navController.popBackStack()
                            showMessage(msg)
                        }
                    )
                }

                composable(Routes.TEAM_CHAT) {
                    TeamChatScreen(
                        state = appState,
                        onBackClick = { navController.popBackStack() },
                        onActionFeedback = ::showMessage
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp)
            )
        }
    }
}
