package com.example.ui

import com.example.data.remote.ExamQuestion
import com.example.data.remote.ExamRoomInfo
import com.example.data.remote.SchoolAccessConfig
import com.example.data.remote.StudentProfile
import com.example.data.remote.SubmitExamResponse

sealed interface AppScreen {
    data object AccessKey : AppScreen
    data object StudentLogin : AppScreen
    data object HomeJoinRoom : AppScreen
    data object ExamRoom : AppScreen
    data object ExamResult : AppScreen
}

enum class ConnectionStatus {
    CHECKING,
    CONNECTED,
    DISCONNECTED
}

data class SecurityViolationState(
    val eventCode: String,
    val title: String,
    val description: String,
    val alarmActive: Boolean
)

data class ExamUiState(
    val currentScreen: AppScreen = AppScreen.AccessKey,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,

    // Layar 1: Access Key
    val accessKeyInput: String = "",
    val schoolConfig: SchoolAccessConfig? = null,

    // Layar 2: Student Login
    val usernameInput: String = "",
    val passwordInput: String = "",
    val studentProfile: StudentProfile? = null,

    // Layar 3: Home & Join Room
    val roomTokenInput: String = "",
    val connectionStatus: ConnectionStatus = ConnectionStatus.CHECKING,
    val isAppPinned: Boolean = false,

    // Layar 4: Exam Room
    val examRoom: ExamRoomInfo? = null,
    val questions: List<ExamQuestion> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val answers: Map<String, List<String>> = emptyMap(),
    val remainingSeconds: Int = 0,
    val violationCount: Int = 0,
    val maxViolations: Int = 3,
    val isSubmitting: Boolean = false,
    val isTimerLocked: Boolean = false,
    val activeViolation: SecurityViolationState? = null,
    val multiWindowBlocked: Boolean = false,
    val floatingOverlayBlocked: Boolean = false,

    // Pasca-Submit
    val submitResult: SubmitExamResponse? = null
)
