package com.srkdevops.placementtracker.ui.model

import androidx.compose.ui.graphics.Color
import com.srkdevops.placementtracker.ui.theme.BlueAccent
import com.srkdevops.placementtracker.ui.theme.BlueSoft
import com.srkdevops.placementtracker.ui.theme.OrangeAccent
import com.srkdevops.placementtracker.ui.theme.OrangeSoft
import com.srkdevops.placementtracker.ui.theme.PurpleAccent
import com.srkdevops.placementtracker.ui.theme.PurpleSoft
import com.srkdevops.placementtracker.ui.theme.TealAccent
import com.srkdevops.placementtracker.ui.theme.TealSoft

enum class UserRole(val apiValue: String, val label: String) {
    COORDINATOR("COORDINATOR", "Coordinator"),
    ADMIN("ADMIN", "Admin");

    companion object {
        fun fromApi(value: String): UserRole =
            if (value.equals("ADMIN", ignoreCase = true)) ADMIN else COORDINATOR
    }
}

enum class BottomNavTab(val label: String) {
    HOME("Home"),
    STUDENTS("Students"),
    CALLS("Calls"),
    INTERVIEWS("Interviews"),
    HR("HR"),
    CHAT("Chat")
}

enum class InterviewStatus(val apiValue: String, val label: String) {
    SCHEDULED("SCHEDULED", "Scheduled"),
    COMPLETED("COMPLETED", "Completed"),
    FEEDBACK_PENDING("FEEDBACK_PENDING", "Feedback Pending"),
    SELECTED("SELECTED", "Selected");

    companion object {
        fun fromApi(value: String): InterviewStatus =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: SCHEDULED
    }
}

enum class ActivityKind {
    CALL,
    INTERVIEW
}

data class UserProfile(
    val id: Long,
    val adminId: Long,
    val name: String,
    val email: String,
    val phone: String,
    val role: UserRole,
    val adminCode: String = "",
    val adminName: String = ""
)

data class CoordinatorDashboardData(
    val assignedStudents: Int = 0,
    val companyCalls: Int = 0,
    val interviewsCount: Int = 0,
    val feedbackReceived: Int = 0,
    val updates: List<DashboardStudentUpdate> = emptyList()
)

data class DashboardStudentUpdate(
    val id: Long,
    val name: String,
    val track: String,
    val managedByName: String,
    val callsCount: Int,
    val interviewsCount: Int
)

data class AdminDashboardData(
    val adminCode: String = "",
    val totalStudents: Int = 0,
    val coordinatorsCount: Int = 0,
    val companyCalls: Int = 0,
    val interviewsCount: Int = 0,
    val selectedCount: Int = 0,
    val feedbackPending: Int = 0,
    val coordinatorPerformance: List<CoordinatorPerformance> = emptyList()
)

data class Student(
    val id: Long,
    val coordinatorId: Long?,
    val managedByName: String,
    val name: String,
    val track: String,
    val email: String,
    val phone: String,
    val placementStatus: String,
    val callsCount: Int,
    val interviewsCount: Int,
    val pendingCount: Int,
    val selectedCount: Int,
    val avatarBg: Color,
    val avatarTextColor: Color
) {
    val initial: String get() = name.firstOrNull()?.uppercase() ?: "?"
}

data class StudentActivityItem(
    val id: String,
    val studentId: Long,
    val companyName: String,
    val kind: ActivityKind,
    val timestamp: String,
    val notes: String = ""
)

data class CompanyCall(
    val id: Long,
    val studentId: Long,
    val studentName: String,
    val loggedByName: String,
    val companyName: String,
    val hrName: String,
    val hrPhone: String,
    val hrEmail: String,
    val dateTime: String,
    val remarks: String
)

data class InterviewItem(
    val id: Long,
    val studentId: Long,
    val companyName: String,
    val studentName: String,
    val roleTitle: String,
    val dateTime: String,
    val status: InterviewStatus,
    val feedback: String = ""
)

data class HrContact(
    val id: Long,
    val companyName: String,
    val hrName: String,
    val phone: String,
    val email: String,
    val sharedBy: String,
    val sharedAt: String
)

data class ChatAttachment(
    val fileName: String,
    val fileSize: String
)

data class ChatMessage(
    val id: Long,
    val senderName: String,
    val senderInitials: String,
    val senderColor: Color,
    val senderBg: Color,
    val text: String,
    val time: String,
    val isMine: Boolean,
    val attachment: ChatAttachment? = null
)

data class CoordinatorPerformance(
    val id: Long,
    val name: String,
    val email: String,
    val phone: String,
    val studentsCount: Int,
    val callsCount: Int,
    val interviewsCount: Int
)

object AvatarPalette {
    val pairs = listOf(
        PurpleSoft to PurpleAccent,
        TealSoft to TealAccent,
        BlueSoft to BlueAccent,
        OrangeSoft to OrangeAccent
    )
}
