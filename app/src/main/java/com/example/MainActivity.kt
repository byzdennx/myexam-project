package com.example

import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.security.AntiFloatGuard
import com.example.security.KeyboardGuard
import com.example.security.KioskPinManager
import com.example.security.ScreenCaptureGuard
import com.example.ui.AppScreen
import com.example.ui.ExamViewModel
import com.example.ui.screens.AccessKeyScreen
import com.example.ui.screens.ExamResultScreen
import com.example.ui.screens.ExamRoomScreen
import com.example.ui.screens.HomeJoinRoomScreen
import com.example.ui.screens.StudentLoginScreen
import com.example.ui.theme.MyExamStudentTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ExamViewModel by viewModels()
    private val kioskPinManager = KioskPinManager()
    private val screenCaptureGuard = ScreenCaptureGuard()

    private var lastObservedScreen: AppScreen = AppScreen.AccessKey

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                val state = viewModel.uiState.value
                if (state.currentScreen == AppScreen.ExamRoom && !state.isSubmitting) {
                    if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                        viewModel.reportExamViolation(
                            eventCode = "APP_FOCUS_LOST",
                            title = "Peserta Meninggalkan Layar Ujian",
                            description = "Aplikasi ujian terjeda atau berpindah ke latar belakang. Segera kembali ke ruang ujian dan tekan tombol di bawah."
                        )
                    }
                }
            }
        )

        setContent {
            MyExamStudentTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(uiState.currentScreen) {
                    lastObservedScreen = uiState.currentScreen
                    applySecurityForScreen(uiState.currentScreen)
                }

                when (uiState.currentScreen) {
                    AppScreen.AccessKey -> {
                        AccessKeyScreen(
                            uiState = uiState,
                            onAccessKeyChange = viewModel::onAccessKeyChanged,
                            onVerifyClick = viewModel::verifyAccessKey
                        )
                    }
                    AppScreen.StudentLogin -> {
                        StudentLoginScreen(
                            uiState = uiState,
                            onUsernameChange = viewModel::onUsernameChanged,
                            onPasswordChange = viewModel::onPasswordChanged,
                            onLoginClick = viewModel::loginStudent,
                            onChangeSchoolClick = viewModel::changeSchoolAccessKey
                        )
                    }
                    AppScreen.HomeJoinRoom -> {
                        HomeJoinRoomScreen(
                            uiState = uiState,
                            onRoomTokenChange = viewModel::onRoomTokenChanged,
                            onJoinRoomClick = viewModel::joinExamRoom,
                            onRefreshConnectionClick = viewModel::refreshServerHealth,
                            onRequestPinningClick = {
                                kioskPinManager.startPinning(this@MainActivity)
                                viewModel.updatePinningStatus(kioskPinManager.isPinned(this@MainActivity))
                            },
                            onConfirmLogoutClick = {
                                kioskPinManager.stopPinning(this@MainActivity)
                                viewModel.logoutStudent()
                            }
                        )
                    }
                    AppScreen.ExamRoom -> {
                        ExamRoomScreen(
                            uiState = uiState,
                            onSelectQuestion = viewModel::selectQuestion,
                            onPreviousQuestion = viewModel::previousQuestion,
                            onNextQuestion = viewModel::nextQuestion,
                            onSelectSingleOption = viewModel::selectSingleOption,
                            onToggleMultipleOption = viewModel::toggleMultipleOption,
                            onSubmitExamClick = { viewModel.submitExam(autoSubmitted = false) },
                            onExitExamConfirmed = { viewModel.exitExamToHome() },
                            onAcknowledgeViolation = {
                                viewModel.acknowledgeViolationAndResume()
                                kioskPinManager.startPinning(this@MainActivity)
                                KeyboardGuard.lockSoftKeyboard(this@MainActivity)
                            }
                        )
                    }
                    AppScreen.ExamResult -> {
                        ExamResultScreen(
                            uiState = uiState,
                            onBackToHomeClick = viewModel::returnToHomeFromResult
                        )
                    }
                }
            }
        }
    }

    private fun applySecurityForScreen(screen: AppScreen) {
        when (screen) {
            AppScreen.AccessKey, AppScreen.StudentLogin -> {
                KeyboardGuard.allowSoftKeyboard(this)
                screenCaptureGuard.disable(this)
                kioskPinManager.stopPinning(this)
                viewModel.updatePinningStatus(false)
                viewModel.updateMultiWindowStatus(false)
                viewModel.updateFloatingOverlayDetected(false)
            }
            AppScreen.HomeJoinRoom -> {
                KeyboardGuard.allowSoftKeyboard(this)
                screenCaptureGuard.disable(this)
                kioskPinManager.startPinning(this)
                viewModel.updatePinningStatus(kioskPinManager.isPinned(this))
                viewModel.updateMultiWindowStatus(AntiFloatGuard.isMultiWindowOrPipActive(this))
            }
            AppScreen.ExamRoom -> {
                KeyboardGuard.lockSoftKeyboard(this)
                screenCaptureGuard.enable(this) {
                    viewModel.reportExamViolation(
                        eventCode = "SCREEN_CAPTURE_ATTEMPT",
                        title = "Percobaan Tangkap Layar Terdeteksi",
                        description = "Sistem mendeteksi upaya tangkap layar atau perekaman selama ujian berlangsung."
                    )
                }
                kioskPinManager.startPinning(this)
                viewModel.updatePinningStatus(kioskPinManager.isPinned(this))
                viewModel.updateMultiWindowStatus(AntiFloatGuard.isMultiWindowOrPipActive(this))
            }
            AppScreen.ExamResult -> {
                KeyboardGuard.allowSoftKeyboard(this)
                screenCaptureGuard.disable(this)
                viewModel.updateMultiWindowStatus(false)
                viewModel.updateFloatingOverlayDetected(false)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val state = viewModel.uiState.value
        val screen = state.currentScreen
        lastObservedScreen = screen

        if (screen == AppScreen.HomeJoinRoom || screen == AppScreen.ExamRoom) {
            kioskPinManager.refreshPinningObservation(this)
            viewModel.updatePinningStatus(kioskPinManager.isPinned(this))
            viewModel.updateMultiWindowStatus(AntiFloatGuard.isMultiWindowOrPipActive(this))
        }

        if (screen == AppScreen.ExamRoom && !state.isSubmitting) {
            KeyboardGuard.lockSoftKeyboard(this)
            if (kioskPinManager.checkUnpinnedViolation(this, inExamRoom = true)) {
                viewModel.reportExamViolation(
                    eventCode = "UNPINNED_APP",
                    title = "App Pinning Dilepas",
                    description = "Anda melepas App Pinning selama ujian berlangsung. Segera aktifkan kembali App Pinning untuk melanjutkan."
                )
                kioskPinManager.startPinning(this)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        val state = viewModel.uiState.value
        val screen = state.currentScreen

        if (screen == AppScreen.HomeJoinRoom || screen == AppScreen.ExamRoom) {
            kioskPinManager.refreshPinningObservation(this)
            viewModel.updatePinningStatus(kioskPinManager.isPinned(this))
        }

        if (screen == AppScreen.ExamRoom && !state.isSubmitting) {
            if (hasFocus) {
                KeyboardGuard.hideKeyboardNow(this)
            } else {
                if (kioskPinManager.checkUnpinnedViolation(this, inExamRoom = true)) {
                    viewModel.reportExamViolation(
                        eventCode = "UNPINNED_APP",
                        title = "App Pinning Dilepas",
                        description = "App Pinning tidak aktif atau dilepas saat sesi ujian berjalan."
                    )
                } else {
                    viewModel.reportExamViolation(
                        eventCode = "APP_FOCUS_LOST",
                        title = "Kehilangan Fokus Layar Ujian",
                        description = "Sistem mendeteksi Anda membuka jendela lain, notifikasi, atau beralih dari aplikasi ujian."
                    )
                }
            }
        }
    }

    @Deprecated("Deprecated in Android API, kept for compatibility with all API levels")
    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean) {
        super.onMultiWindowModeChanged(isInMultiWindowMode)
        viewModel.updateMultiWindowStatus(
            isInMultiWindowMode || AntiFloatGuard.isMultiWindowOrPipActive(this)
        )
    }

    override fun onMultiWindowModeChanged(
        isInMultiWindowMode: Boolean,
        newConfig: android.content.res.Configuration
    ) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        viewModel.updateMultiWindowStatus(
            isInMultiWindowMode || AntiFloatGuard.isMultiWindowOrPipActive(this)
        )
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val screen = lastObservedScreen
        if ((screen == AppScreen.HomeJoinRoom || screen == AppScreen.ExamRoom) &&
            AntiFloatGuard.isTouchObscured(ev)
        ) {
            viewModel.updateFloatingOverlayDetected(true)
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (lastObservedScreen == AppScreen.ExamRoom &&
            KeyboardGuard.shouldBlockExternalKeyEvent(event)
        ) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}
