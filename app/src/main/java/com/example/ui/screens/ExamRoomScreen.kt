package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.ExamQuestion
import com.example.data.remote.QuestionOption
import com.example.ui.ExamUiState
import com.example.ui.components.ErrorNoticeBanner
import com.example.ui.components.NaturalCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryActionButton
import com.example.ui.components.SecurityBlockingOverlay
import com.example.ui.theme.BotanicalGreen
import com.example.ui.theme.BotanicalGreenBorder
import com.example.ui.theme.BotanicalGreenTint
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.MutedStone
import com.example.ui.theme.PurePaperWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBorder
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.TabularMonoStyle
import java.util.Locale

@Composable
fun ExamRoomScreen(
    uiState: ExamUiState,
    onSelectQuestion: (Int) -> Unit,
    onPreviousQuestion: () -> Unit,
    onNextQuestion: () -> Unit,
    onSelectSingleOption: (Long, String) -> Unit,
    onToggleMultipleOption: (Long, String) -> Unit,
    onSubmitExamClick: () -> Unit,
    onExitExamConfirmed: () -> Unit,
    onAcknowledgeViolation: () -> Unit
) {
    var showSubmitDialog by rememberSaveable { mutableStateOf(false) }
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    var showCompactGrid by rememberSaveable { mutableStateOf(false) }

    // Block back navigation cleanly; show exit warning dialog instead
    BackHandler {
        if (uiState.activeViolation == null && !uiState.isSubmitting) {
            showExitDialog = true
        }
    }

    val questions = uiState.questions
    val currentQuestion = questions.getOrNull(uiState.currentQuestionIndex)
    val answeredCount = questions.count { q ->
        !uiState.answers[q.id.toString()].isNullOrEmpty()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                ExamTopHeader(
                    title = uiState.examRoom?.title ?: "Ruang Ujian",
                    remainingSeconds = uiState.remainingSeconds,
                    answeredCount = answeredCount,
                    totalQuestions = questions.size,
                    violationCount = uiState.violationCount,
                    maxViolations = uiState.maxViolations,
                    onExitClick = { showExitDialog = true },
                    onSubmitClick = { showSubmitDialog = true },
                    isSubmitting = uiState.isSubmitting
                )
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isWideLayout = maxWidth >= 720.dp

                if (isWideLayout) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (!uiState.errorMessage.isNullOrBlank()) {
                                ErrorNoticeBanner(message = uiState.errorMessage)
                            }
                            if (currentQuestion != null) {
                                QuestionWorkspace(
                                    question = currentQuestion,
                                    questionNumber = uiState.currentQuestionIndex + 1,
                                    totalQuestions = questions.size,
                                    selectedAnswers = uiState.answers[currentQuestion.id.toString()].orEmpty(),
                                    locked = uiState.isTimerLocked || uiState.isSubmitting || uiState.activeViolation != null,
                                    onSelectSingle = { optId ->
                                        onSelectSingleOption(currentQuestion.id, optId)
                                    },
                                    onToggleMultiple = { optId ->
                                        onToggleMultipleOption(currentQuestion.id, optId)
                                    }
                                )
                            }
                            QuestionBottomNavigation(
                                currentIndex = uiState.currentQuestionIndex,
                                totalQuestions = questions.size,
                                onPrevious = onPreviousQuestion,
                                onNext = onNextQuestion,
                                onSubmit = { showSubmitDialog = true },
                                enabled = !uiState.isSubmitting
                            )
                        }

                        // Side Question Number Grid
                        NaturalCard(
                            modifier = Modifier
                                .width(268.dp)
                                .fillMaxHeight()
                        ) {
                            QuestionGridContent(
                                questions = questions,
                                currentIndex = uiState.currentQuestionIndex,
                                answers = uiState.answers,
                                onSelectQuestion = onSelectQuestion
                            )
                        }
                    }
                } else {
                    // Compact phone layout
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Toggleable flat Question Grid bar
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = PurePaperWhite,
                            border = BorderStroke(1.dp, StoneBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { showCompactGrid = !showCompactGrid }
                                        .padding(horizontal = 4.dp)
                                        .testTag("toggle_question_grid"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.GridView,
                                            contentDescription = stringResource(R.string.cd_question_nav),
                                            tint = BotanicalGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Daftar Nomor Soal · $answeredCount/${questions.size} terjawab",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CharcoalInk
                                        )
                                    }
                                    Text(
                                        text = if (showCompactGrid) "Tutup" else "Buka",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BotanicalGreen
                                    )
                                }

                                AnimatedVisibility(visible = showCompactGrid) {
                                    Column {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        HorizontalDivider(thickness = 1.dp, color = StoneBorder)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        QuestionGridContent(
                                            questions = questions,
                                            currentIndex = uiState.currentQuestionIndex,
                                            answers = uiState.answers,
                                            onSelectQuestion = { idx ->
                                                onSelectQuestion(idx)
                                                showCompactGrid = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (!uiState.errorMessage.isNullOrBlank()) {
                            ErrorNoticeBanner(message = uiState.errorMessage)
                        }

                        if (currentQuestion != null) {
                            QuestionWorkspace(
                                question = currentQuestion,
                                questionNumber = uiState.currentQuestionIndex + 1,
                                totalQuestions = questions.size,
                                selectedAnswers = uiState.answers[currentQuestion.id.toString()].orEmpty(),
                                locked = uiState.isTimerLocked || uiState.isSubmitting || uiState.activeViolation != null,
                                onSelectSingle = { optId ->
                                    onSelectSingleOption(currentQuestion.id, optId)
                                },
                                onToggleMultiple = { optId ->
                                    onToggleMultipleOption(currentQuestion.id, optId)
                                }
                            )
                        }

                        QuestionBottomNavigation(
                            currentIndex = uiState.currentQuestionIndex,
                            totalQuestions = questions.size,
                            onPrevious = onPreviousQuestion,
                            onNext = onNextQuestion,
                            onSubmit = { showSubmitDialog = true },
                            enabled = !uiState.isSubmitting
                        )
                    }
                }
            }
        }

        // Security blocking & native alarm overlay
        val activeViolation = uiState.activeViolation
        if (activeViolation != null) {
            SecurityBlockingOverlay(
                title = activeViolation.title,
                description = activeViolation.description,
                violationState = activeViolation,
                onResumeExam = onAcknowledgeViolation,
                errorText = uiState.errorMessage
            )
        } else if (uiState.multiWindowBlocked || uiState.floatingOverlayBlocked) {
            SecurityBlockingOverlay(
                title = if (uiState.multiWindowBlocked) {
                    "Mode Layar Terbagi Terdeteksi"
                } else {
                    "Aplikasi Mengambang Terdeteksi"
                },
                description = "Tutup mode Split-Screen atau aplikasi mengambang untuk melanjutkan ujian."
            )
        }
    }

    // Submit confirmation dialog
    if (showSubmitDialog) {
        val unanswered = (questions.size - answeredCount).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { if (!uiState.isSubmitting) showSubmitDialog = false },
            containerColor = PurePaperWhite,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircleOutline,
                        contentDescription = null,
                        tint = BotanicalGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Kumpulkan Ujian?",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalInk
                    )
                }
            },
            text = {
                val summary = if (unanswered > 0) {
                    "Anda telah menjawab $answeredCount dari ${questions.size} soal ($unanswered soal belum dijawab). Jawaban yang sudah dikumpulkan tidak dapat diubah kembali."
                } else {
                    "Seluruh ${questions.size} soal telah dijawab. Pastikan pilihan Anda sudah sesuai sebelum mengumpulkan."
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedStone
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSubmitDialog = false
                        onSubmitExamClick()
                    },
                    enabled = !uiState.isSubmitting,
                    modifier = Modifier.testTag("confirm_submit_exam_button")
                ) {
                    Text(
                        text = "Ya, Kumpulkan",
                        style = MaterialTheme.typography.labelLarge,
                        color = BotanicalGreen
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSubmitDialog = false },
                    enabled = !uiState.isSubmitting,
                    modifier = Modifier.testTag("cancel_submit_exam_button")
                ) {
                    Text(
                        text = "Periksa Lagi",
                        style = MaterialTheme.typography.labelLarge,
                        color = CharcoalInk
                    )
                }
            }
        )
    }

    // Proctor Exit confirmation dialog
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = PurePaperWhite,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                        contentDescription = null,
                        tint = StatusDanger,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Keluar dari Ruang Ujian?",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalInk
                    )
                }
            },
            text = {
                Text(
                    text = "Peringatan Pengawas: Anda keluar sebelum mengumpulkan ujian. Pastikan Anda telah mendapat izin pengawas ruang.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedStone
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        onExitExamConfirmed()
                    },
                    modifier = Modifier.testTag("confirm_exit_exam_button")
                ) {
                    Text(
                        text = "Keluar dengan Izin",
                        style = MaterialTheme.typography.labelLarge,
                        color = StatusDanger
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showExitDialog = false },
                    modifier = Modifier.testTag("cancel_exit_exam_button")
                ) {
                    Text(
                        text = "Lanjutkan Ujian",
                        style = MaterialTheme.typography.labelLarge,
                        color = BotanicalGreen
                    )
                }
            }
        )
    }
}

@Composable
private fun ExamTopHeader(
    title: String,
    remainingSeconds: Int,
    answeredCount: Int,
    totalQuestions: Int,
    violationCount: Int,
    maxViolations: Int,
    onExitClick: () -> Unit,
    onSubmitClick: () -> Unit,
    isSubmitting: Boolean
) {
    val timerColor = when {
        remainingSeconds <= 60 -> StatusDanger
        remainingSeconds <= 300 -> StatusWarning
        else -> CharcoalInk
    }

    Surface(
        color = PurePaperWhite,
        border = BorderStroke(1.dp, StoneBorder),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$answeredCount/$totalQuestions terjawab · Pelanggaran $violationCount/$maxViolations",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (violationCount > 0) StatusWarning else MutedStone
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = stringResource(R.string.cd_exam_timer),
                        tint = timerColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatCountdown(remainingSeconds),
                        style = TabularMonoStyle.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = timerColor
                        ),
                        modifier = Modifier.testTag("exam_timer_text")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SecondaryActionButton(
                    text = "Keluar",
                    onClick = onExitClick,
                    enabled = !isSubmitting,
                    contentColor = StatusDanger,
                    borderColor = StatusDangerBorder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exam_exit_button")
                )
                PrimaryActionButton(
                    text = if (isSubmitting) "Mengirim..." else "Kumpulkan Ujian",
                    onClick = onSubmitClick,
                    isLoading = isSubmitting,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("exam_submit_button")
                )
            }
        }
    }
}

@Composable
private fun QuestionWorkspace(
    question: ExamQuestion,
    questionNumber: Int,
    totalQuestions: Int,
    selectedAnswers: List<String>,
    locked: Boolean,
    onSelectSingle: (String) -> Unit,
    onToggleMultiple: (String) -> Unit
) {
    val typeLabel = when (question.questionType) {
        "multiple_choice" -> "Pilihan Ganda"
        "complex_multiple_choice" -> "Pilihan Ganda Kompleks (Pilih lebih dari satu)"
        "true_false" -> "Benar / Salah"
        else -> "Objektif"
    }
    val pointsText = question.points?.let { " · $it poin" }.orEmpty()

    NaturalCard(modifier = Modifier.fillMaxWidth()) {
        // Clean metadata separated by middot · without loud pills
        Text(
            text = "Soal $questionNumber dari $totalQuestions · $typeLabel$pointsText",
            style = TabularMonoStyle.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MutedStone
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = question.prompt,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                lineHeight = 26.sp,
                color = CharcoalInk
            )
        )

        Spacer(modifier = Modifier.height(20.dp))

        val resolvedOptions = resolveQuestionOptions(question)

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (question.questionType) {
                "complex_multiple_choice" -> {
                    resolvedOptions.forEach { option ->
                        val isChecked = selectedAnswers.contains(option.id)
                        OptionRow(
                            optionId = option.id,
                            optionText = option.text,
                            selected = isChecked,
                            enabled = !locked,
                            control = {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = null,
                                    enabled = !locked,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = BotanicalGreen,
                                        uncheckedColor = MutedStone,
                                        checkmarkColor = Color.White
                                    )
                                )
                            },
                            onClick = { onToggleMultiple(option.id) },
                            modifier = Modifier.testTag("option_${question.id}_${option.id}")
                        )
                    }
                }
                else -> {
                    // multiple_choice or true_false -> single selection
                    resolvedOptions.forEach { option ->
                        val isSelected = selectedAnswers.contains(option.id)
                        OptionRow(
                            optionId = option.id,
                            optionText = option.text,
                            selected = isSelected,
                            enabled = !locked,
                            control = {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null,
                                    enabled = !locked,
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = BotanicalGreen,
                                        unselectedColor = MutedStone
                                    )
                                )
                            },
                            onClick = { onSelectSingle(option.id) },
                            modifier = Modifier.testTag("option_${question.id}_${option.id}")
                        )
                    }
                }
            }
        }
    }
}

private fun resolveQuestionOptions(question: ExamQuestion): List<QuestionOption> {
    val raw = question.options.orEmpty()
    if (raw.isNotEmpty()) return raw
    return if (question.questionType == "true_false") {
        listOf(
            QuestionOption(id = "TRUE", text = "Benar"),
            QuestionOption(id = "FALSE", text = "Salah")
        )
    } else {
        emptyList()
    }
}

@Composable
private fun OptionRow(
    optionId: String,
    optionText: String,
    selected: Boolean,
    enabled: Boolean,
    control: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) BotanicalGreenTint else PurePaperWhite
    val borderColor = if (selected) BotanicalGreen else StoneBorder

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        control()
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$optionId.",
            style = TabularMonoStyle.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) BotanicalGreen else MutedStone
            )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = optionText,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = CharcoalInk,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuestionBottomNavigation(
    currentIndex: Int,
    totalQuestions: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSubmit: () -> Unit,
    enabled: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SecondaryActionButton(
            text = "Sebelumnya",
            onClick = onPrevious,
            enabled = enabled && currentIndex > 0,
            modifier = Modifier
                .weight(1f)
                .testTag("previous_question_button")
        )
        if (currentIndex < totalQuestions - 1) {
            PrimaryActionButton(
                text = "Berikutnya",
                onClick = onNext,
                enabled = enabled,
                modifier = Modifier
                    .weight(1f)
                    .testTag("next_question_button")
            )
        } else {
            PrimaryActionButton(
                text = "Selesai & Kumpulkan",
                onClick = onSubmit,
                enabled = enabled,
                modifier = Modifier
                    .weight(1f)
                    .testTag("finish_exam_button")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionGridContent(
    questions: List<ExamQuestion>,
    currentIndex: Int,
    answers: Map<String, List<String>>,
    onSelectQuestion: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = stringResource(R.string.cd_security_status),
                tint = BotanicalGreen,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Navigasi Soal · Papan Ketik Terkunci",
                style = MaterialTheme.typography.labelMedium,
                color = MutedStone
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            questions.forEachIndexed { index, question ->
                val isCurrent = index == currentIndex
                val isAnswered = !answers[question.id.toString()].isNullOrEmpty()

                val bgColor = when {
                    isCurrent -> BotanicalGreen
                    isAnswered -> BotanicalGreenTint
                    else -> SubtleSurface
                }
                val borderColor = when {
                    isCurrent -> BotanicalGreen
                    isAnswered -> BotanicalGreenBorder
                    else -> StoneBorder
                }
                val textColor = when {
                    isCurrent -> Color.White
                    isAnswered -> BotanicalGreen
                    else -> CharcoalInk
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(bgColor)
                        .border(1.dp, borderColor, RoundedCornerShape(6.dp))
                        .clickable { onSelectQuestion(index) }
                        .testTag("grid_question_${index + 1}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        style = TabularMonoStyle.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(thickness = 1.dp, color = StoneBorder)
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Hijau solid: aktif · Hijau muda: terjawab · Netral: belum dijawab",
            style = MaterialTheme.typography.bodySmall,
            color = MutedStone
        )
    }
}

private fun formatCountdown(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
