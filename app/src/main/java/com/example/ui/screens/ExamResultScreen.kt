package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ExamUiState
import com.example.ui.components.NaturalCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.theme.BotanicalGreen
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.MutedStone
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.TabularMonoStyle
import kotlin.math.roundToInt

@Composable
fun ExamResultScreen(
    uiState: ExamUiState,
    onBackToHomeClick: () -> Unit
) {
    BackHandler {
        onBackToHomeClick()
    }

    val result = uiState.submitResult
    val showNumericScore = result?.showResult == true && result.scoreHidden != true

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            NaturalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = StatusSuccess,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.screen_result_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = CharcoalInk
                        )
                        val autoTag = if (result?.autoSubmitted == true) {
                            "Dikumpulkan otomatis"
                        } else {
                            "Dikumpulkan oleh peserta"
                        }
                        Text(
                            text = "${uiState.examRoom?.title ?: "Sesi Ujian"} · $autoTag",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedStone
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(thickness = 1.dp, color = StoneBorder)
                Spacer(modifier = Modifier.height(18.dp))

                if (showNumericScore && result != null) {
                    Text(
                        text = "Nilai Akhir",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedStone
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    val formattedScore = formatScore(result.score)
                    val formattedMax = result.maxScore?.let { " / ${formatScore(it)}" }.orEmpty()
                    Text(
                        text = "$formattedScore$formattedMax",
                        style = TabularMonoStyle.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = BotanicalGreen
                        ),
                        modifier = Modifier.testTag("result_score_text")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val correct = result.correctCount ?: 0
                    val total = result.totalQuestions ?: uiState.questions.size
                    Text(
                        text = "Jawaban Benar: $correct dari $total soal",
                        style = TabularMonoStyle.copy(
                            fontSize = 14.sp,
                            color = CharcoalInk
                        )
                    )

                    if (!result.message.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = result.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedStone
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Outlined.VisibilityOff,
                            contentDescription = null,
                            tint = MutedStone,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = result?.message?.takeIf { it.isNotBlank() }
                                ?: "Ujian selesai dan jawaban berhasil disimpan. Nilai disembunyikan oleh sekolah.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = CharcoalInk,
                            modifier = Modifier.testTag("result_hidden_message")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                PrimaryActionButton(
                    text = "Kembali ke Beranda",
                    onClick = onBackToHomeClick,
                    modifier = Modifier.testTag("back_to_home_button")
                )
            }
        }
    }
}

private fun formatScore(value: Double?): String {
    if (value == null) return "-"
    val rounded = value.roundToInt().toDouble()
    return if (kotlin.math.abs(value - rounded) < 0.001) {
        rounded.toInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.1f", value)
    }
}
