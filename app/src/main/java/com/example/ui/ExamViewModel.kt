package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SecureSessionStore
import com.example.data.remote.NetworkModule
import com.example.data.remote.SubmitExamResponse
import com.example.data.repository.ApiResult
import com.example.data.repository.ExamRepository
import com.example.security.AlarmSecurityController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ExamViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionStore = SecureSessionStore(application)
    private val networkModule = NetworkModule(sessionStore)
    private val repository = ExamRepository(sessionStore, networkModule)
    val alarmController = AlarmSecurityController(application)

    private val _uiState = MutableStateFlow(ExamUiState())
    val uiState: StateFlow<ExamUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var heartbeatJob: Job? = null
    private var lastViolationTimestampMs: Long = 0L
    private var lastViolationCode: String? = null

    init {
        restoreInitialState()
    }

    private fun restoreInitialState() {
        val savedSchool = repository.getSavedSchoolConfig()
        val savedToken = repository.getSavedAuthToken()
        val savedStudent = repository.getSavedStudentProfile()

        when {
            savedSchool == null -> {
                _uiState.update { it.copy(currentScreen = AppScreen.AccessKey) }
            }
            savedToken.isNullOrBlank() || savedStudent == null -> {
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.StudentLogin,
                        schoolConfig = savedSchool
                    )
                }
            }
            else -> {
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.HomeJoinRoom,
                        schoolConfig = savedSchool,
                        studentProfile = savedStudent
                    )
                }
                refreshServerHealth()
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    // --- Layar 1: Access Key ---

    fun onAccessKeyChanged(value: String) {
        _uiState.update { it.copy(accessKeyInput = value.uppercase(), errorMessage = null) }
    }

    fun verifyAccessKey() {
        val key = _uiState.value.accessKeyInput.trim()
        if (key.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Masukkan Kode Akses Sekolah terlebih dahulu.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = repository.verifySchoolAccessKey(key)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            schoolConfig = result.data,
                            currentScreen = AppScreen.StudentLogin,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun changeSchoolAccessKey() {
        stopExamLoops()
        alarmController.stopAlarm()
        repository.clearSchoolConfig()
        _uiState.update {
            ExamUiState(
                currentScreen = AppScreen.AccessKey,
                accessKeyInput = ""
            )
        }
    }

    // --- Layar 2: Login Siswa ---

    fun onUsernameChanged(value: String) {
        _uiState.update { it.copy(usernameInput = value, errorMessage = null) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(passwordInput = value, errorMessage = null) }
    }

    fun loginStudent() {
        val state = _uiState.value
        val username = state.usernameInput.trim()
        val password = state.passwordInput
        if (username.isEmpty() || password.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Username / NISN dan kata sandi wajib diisi.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = repository.loginStudent(username, password)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            studentProfile = result.data.student,
                            passwordInput = "",
                            currentScreen = AppScreen.HomeJoinRoom,
                            errorMessage = null
                        )
                    }
                    refreshServerHealth()
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    // --- Layar 3: Home & Join Room ---

    fun refreshServerHealth() {
        viewModelScope.launch {
            _uiState.update { it.copy(connectionStatus = ConnectionStatus.CHECKING) }
            when (repository.checkServerHealth()) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(connectionStatus = ConnectionStatus.CONNECTED) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(connectionStatus = ConnectionStatus.DISCONNECTED) }
                }
            }
        }
    }

    fun updatePinningStatus(isPinned: Boolean) {
        _uiState.update { it.copy(isAppPinned = isPinned) }
    }

    fun onRoomTokenChanged(value: String) {
        val filtered = value.uppercase().filter { it.isLetterOrDigit() }.take(6)
        _uiState.update { it.copy(roomTokenInput = filtered, errorMessage = null) }
    }

    fun joinExamRoom() {
        val token = _uiState.value.roomTokenInput.trim().uppercase()
        if (token.length != 6) {
            _uiState.update { it.copy(errorMessage = "Token ruang ujian harus 6 karakter huruf/angka.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = repository.joinExamRoom(token)) {
                is ApiResult.Success -> {
                    val data = result.data
                    val sortedQuestions = if (data.examRoom.shuffleQuestions) {
                        data.questions
                    } else {
                        data.questions.sortedBy { it.orderIndex ?: Int.MAX_VALUE }
                    }
                    val initialAnswers = data.session.savedAnswers?.toMap() ?: emptyMap()
                    val initialRemaining = data.session.remainingSeconds.coerceAtLeast(0)

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentScreen = AppScreen.ExamRoom,
                            examRoom = data.examRoom,
                            questions = sortedQuestions,
                            currentQuestionIndex = 0,
                            answers = initialAnswers,
                            remainingSeconds = initialRemaining,
                            violationCount = data.session.violationCount,
                            maxViolations = data.examRoom.maxViolations,
                            isSubmitting = false,
                            isTimerLocked = initialRemaining == 0,
                            activeViolation = null,
                            submitResult = null,
                            errorMessage = null
                        )
                    }
                    startExamLoops()
                    if (initialRemaining == 0) {
                        submitExam(autoSubmitted = true)
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun logoutStudent() {
        stopExamLoops()
        alarmController.stopAlarm()
        repository.clearStudentSession()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.StudentLogin,
                studentProfile = null,
                roomTokenInput = "",
                examRoom = null,
                questions = emptyList(),
                answers = emptyMap(),
                activeViolation = null,
                multiWindowBlocked = false,
                floatingOverlayBlocked = false,
                errorMessage = null
            )
        }
    }

    // --- Layar 4: Exam Room ---

    private fun startExamLoops() {
        stopExamLoops()

        timerJob = viewModelScope.launch {
            while (isActive && _uiState.value.currentScreen == AppScreen.ExamRoom) {
                delay(1000L)
                val state = _uiState.value
                if (state.currentScreen != AppScreen.ExamRoom || state.isSubmitting) continue
                val nextSeconds = (state.remainingSeconds - 1).coerceAtLeast(0)
                _uiState.update {
                    it.copy(
                        remainingSeconds = nextSeconds,
                        isTimerLocked = nextSeconds == 0
                    )
                }
                if (nextSeconds == 0) {
                    submitExam(autoSubmitted = true)
                    break
                }
            }
        }

        heartbeatJob = viewModelScope.launch {
            while (isActive && _uiState.value.currentScreen == AppScreen.ExamRoom) {
                delay(15_000L)
                val state = _uiState.value
                if (state.currentScreen != AppScreen.ExamRoom || state.isSubmitting) continue
                sendHeartbeatInternal(violationEvent = null)
            }
        }
    }

    private fun stopExamLoops() {
        timerJob?.cancel()
        timerJob = null
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    fun selectQuestion(index: Int) {
        val total = _uiState.value.questions.size
        if (index in 0 until total) {
            _uiState.update { it.copy(currentQuestionIndex = index) }
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        if (state.currentQuestionIndex < state.questions.lastIndex) {
            _uiState.update { it.copy(currentQuestionIndex = it.currentQuestionIndex + 1) }
        }
    }

    fun previousQuestion() {
        val state = _uiState.value
        if (state.currentQuestionIndex > 0) {
            _uiState.update { it.copy(currentQuestionIndex = it.currentQuestionIndex - 1) }
        }
    }

    fun selectSingleOption(questionId: Long, optionId: String) {
        val state = _uiState.value
        if (state.isTimerLocked || state.isSubmitting || state.activeViolation != null) return
        val updated = state.answers.toMutableMap()
        updated[questionId.toString()] = listOf(optionId)
        _uiState.update { it.copy(answers = updated) }
    }

    fun toggleMultipleOption(questionId: Long, optionId: String) {
        val state = _uiState.value
        if (state.isTimerLocked || state.isSubmitting || state.activeViolation != null) return
        val key = questionId.toString()
        val currentList = state.answers[key].orEmpty().toMutableList()
        if (currentList.contains(optionId)) {
            currentList.remove(optionId)
        } else {
            currentList.add(optionId)
        }
        val updated = state.answers.toMutableMap()
        if (currentList.isEmpty()) {
            updated.remove(key)
        } else {
            updated[key] = currentList
        }
        _uiState.update { it.copy(answers = updated) }
    }

    fun submitExam(autoSubmitted: Boolean) {
        val state = _uiState.value
        val room = state.examRoom ?: return
        if (state.isSubmitting) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    isTimerLocked = true,
                    errorMessage = null
                )
            }
            val remaining = if (autoSubmitted) 0 else state.remainingSeconds
            when (
                val result = repository.submitExam(
                    examRoomId = room.id,
                    remainingSeconds = remaining,
                    autoSubmitted = autoSubmitted,
                    answers = state.answers
                )
            ) {
                is ApiResult.Success -> {
                    stopExamLoops()
                    alarmController.stopAlarm()
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            activeViolation = null,
                            submitResult = result.data,
                            currentScreen = AppScreen.ExamResult
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            isTimerLocked = autoSubmitted,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun exitExamToHome() {
        stopExamLoops()
        alarmController.stopAlarm()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.HomeJoinRoom,
                examRoom = null,
                questions = emptyList(),
                answers = emptyMap(),
                activeViolation = null,
                isSubmitting = false,
                isTimerLocked = false,
                errorMessage = null
            )
        }
        refreshServerHealth()
    }

    fun returnToHomeFromResult() {
        alarmController.stopAlarm()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.HomeJoinRoom,
                roomTokenInput = "",
                examRoom = null,
                questions = emptyList(),
                answers = emptyMap(),
                submitResult = null,
                activeViolation = null,
                errorMessage = null
            )
        }
        refreshServerHealth()
    }

    // --- Security Events & Alarm ---

    fun updateMultiWindowStatus(isBlocked: Boolean) {
        val inGuardZone = _uiState.value.currentScreen == AppScreen.HomeJoinRoom ||
            _uiState.value.currentScreen == AppScreen.ExamRoom
        _uiState.update { it.copy(multiWindowBlocked = inGuardZone && isBlocked) }
        if (isBlocked && _uiState.value.currentScreen == AppScreen.ExamRoom) {
            reportExamViolation(
                eventCode = "SPLIT_SCREEN_ATTEMPT",
                title = "Mode Layar Terbagi Terdeteksi",
                description = "Ujian tidak dapat dijalankan dalam mode Split-Screen atau Picture-in-Picture. Kembalikan aplikasi ke layar penuh."
            )
        }
    }

    fun updateFloatingOverlayDetected(detected: Boolean) {
        val inGuardZone = _uiState.value.currentScreen == AppScreen.HomeJoinRoom ||
            _uiState.value.currentScreen == AppScreen.ExamRoom
        if (!inGuardZone) {
            _uiState.update { it.copy(floatingOverlayBlocked = false) }
            return
        }
        _uiState.update { it.copy(floatingOverlayBlocked = detected) }
        if (detected && _uiState.value.currentScreen == AppScreen.ExamRoom) {
            reportExamViolation(
                eventCode = "FLOATING_APP_DETECTED",
                title = "Aplikasi Mengambang Terdeteksi",
                description = "Terdapat jendela atau aplikasi mengambang di atas layar ujian. Tutup overlay tersebut untuk melanjutkan."
            )
        }
    }

    fun reportExamViolation(
        eventCode: String,
        title: String,
        description: String,
        triggerAlarm: Boolean = true
    ) {
        val state = _uiState.value
        if (state.currentScreen != AppScreen.ExamRoom || state.isSubmitting) return

        val now = System.currentTimeMillis()
        val isDuplicateBurst = lastViolationCode == eventCode && (now - lastViolationTimestampMs) < 2000L
        if (isDuplicateBurst) return

        lastViolationCode = eventCode
        lastViolationTimestampMs = now

        if (triggerAlarm) {
            alarmController.startViolationAlarm()
        }

        _uiState.update {
            it.copy(
                activeViolation = SecurityViolationState(
                    eventCode = eventCode,
                    title = title,
                    description = description,
                    alarmActive = alarmController.isAlarmPlaying
                )
            )
        }

        viewModelScope.launch {
            sendHeartbeatInternal(violationEvent = eventCode)
        }
    }

    fun acknowledgeViolationAndResume() {
        val state = _uiState.value
        if (state.multiWindowBlocked) {
            _uiState.update {
                it.copy(errorMessage = "Matikan mode Layar Terbagi terlebih dahulu untuk menghentikan alarm.")
            }
            return
        }
        alarmController.stopAlarm()
        _uiState.update {
            it.copy(
                activeViolation = null,
                floatingOverlayBlocked = false,
                errorMessage = null
            )
        }
    }

    private suspend fun sendHeartbeatInternal(violationEvent: String?) {
        val state = _uiState.value
        val room = state.examRoom ?: return
        if (state.currentScreen != AppScreen.ExamRoom) return

        when (
            val result = repository.sendHeartbeat(
                examRoomId = room.id,
                remainingSeconds = state.remainingSeconds,
                answers = state.answers,
                violationEvent = violationEvent
            )
        ) {
            is ApiResult.Success -> {
                val hb = result.data
                _uiState.update { current ->
                    current.copy(
                        violationCount = hb.violationCount ?: current.violationCount,
                        maxViolations = hb.maxViolations ?: current.maxViolations
                    )
                }
                if (hb.forceSubmitted) {
                    stopExamLoops()
                    alarmController.stopAlarm()
                    _uiState.update {
                        it.copy(
                            activeViolation = null,
                            isSubmitting = false,
                            isTimerLocked = true,
                            submitResult = SubmitExamResponse(
                                submitted = true,
                                autoSubmitted = true,
                                showResult = false,
                                scoreHidden = true,
                                message = "Sesi ujian telah diakhiri dan dikumpulkan oleh pengawas atau sistem."
                            ),
                            currentScreen = AppScreen.ExamResult
                        )
                    }
                }
            }
            is ApiResult.Error -> {
                // Keep exam running locally; next heartbeat will retry sync
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopExamLoops()
        alarmController.stopAlarm()
    }
}
