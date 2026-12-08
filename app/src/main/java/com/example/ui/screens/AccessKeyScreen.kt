package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.VerifiedUser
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
import com.example.ui.components.ErrorNoticeBanner
import com.example.ui.components.NaturalCard
import com.example.ui.components.NaturalTextField
import com.example.ui.components.PrimaryActionButton
import com.example.ui.theme.BotanicalGreen
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.MutedStone
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.TabularMonoStyle

@Composable
fun AccessKeyScreen(
    uiState: ExamUiState,
    onAccessKeyChange: (String) -> Unit,
    onVerifyClick: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = stringResource(R.string.cd_app_shield),
                        tint = BotanicalGreen,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "MyExam Student",
                            style = MaterialTheme.typography.titleLarge,
                            color = CharcoalInk
                        )
                        Text(
                            text = "Gerbang Verifikasi Sekolah · Langkah 1 dari 2",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedStone
                        )
                    }
                }

                NaturalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = null,
                            tint = BotanicalGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.screen_access_key_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = CharcoalInk
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Masukkan Kode Akses Sekolah yang diterbitkan oleh admin sekolah untuk menghubungkan aplikasi ke server ujian resmi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedStone
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    NaturalTextField(
                        value = uiState.accessKeyInput,
                        onValueChange = onAccessKeyChange,
                        label = "Kode Akses Sekolah",
                        placeholder = "Contoh: MYX-8K4P2M9Q",
                        enabled = !uiState.isLoading,
                        textStyle = TabularMonoStyle.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = CharcoalInk
                        ),
                        modifier = Modifier.testTag("access_key_input")
                    )

                    if (!uiState.errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        ErrorNoticeBanner(message = uiState.errorMessage)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    PrimaryActionButton(
                        text = if (uiState.isLoading) "Memverifikasi..." else "Verifikasi Kode Akses",
                        onClick = onVerifyClick,
                        isLoading = uiState.isLoading,
                        modifier = Modifier.testTag("verify_access_key_button")
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(thickness = 1.dp, color = StoneBorder)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Kode akses diverifikasi melalui direktori resmi dan server sekolah yang terdaftar. Papan ketik lunak aktif pada tahap ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedStone
                    )
                }
            }
        }
    }
}
