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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.ExamUiState
import com.example.ui.components.ErrorNoticeBanner
import com.example.ui.components.NaturalCard
import com.example.ui.components.NaturalTextField
import com.example.ui.components.PrimaryActionButton
import com.example.ui.theme.BotanicalGreen
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.MutedStone
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.TabularMonoStyle

@Composable
fun StudentLoginScreen(
    uiState: ExamUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLoginClick: () -> Unit,
    onChangeSchoolClick: () -> Unit
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = !uiState.isLoading) {
        onChangeSchoolClick()
    }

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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Verified school header panel
                NaturalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalance,
                                contentDescription = null,
                                tint = BotanicalGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = uiState.schoolConfig?.schoolName?.ifBlank { "Sekolah Terverifikasi" }
                                        ?: "Sekolah Terverifikasi",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CharcoalInk
                                )
                                Text(
                                    text = "Terverifikasi · Kode ${uiState.schoolConfig?.accessKey.orEmpty()}",
                                    style = TabularMonoStyle.copy(
                                        fontSize = MaterialTheme.typography.bodySmall.fontSize,
                                        color = StatusSuccess,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                        TextButton(
                            onClick = onChangeSchoolClick,
                            enabled = !uiState.isLoading,
                            modifier = Modifier.testTag("change_school_button")
                        ) {
                            Text(
                                text = "Ganti Server",
                                style = MaterialTheme.typography.labelLarge,
                                color = BotanicalGreen
                            )
                        }
                    }
                }

                // Login Form Card
                NaturalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Badge,
                            contentDescription = null,
                            tint = BotanicalGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.screen_login_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = CharcoalInk
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Masuk menggunakan Username atau NISN serta kata sandi peserta ujian.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedStone
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    NaturalTextField(
                        value = uiState.usernameInput,
                        onValueChange = onUsernameChange,
                        label = "Username / NISN",
                        placeholder = "Contoh: ahmad.fauzan atau 0071234501",
                        enabled = !uiState.isLoading,
                        modifier = Modifier.testTag("username_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    NaturalTextField(
                        value = uiState.passwordInput,
                        onValueChange = onPasswordChange,
                        label = "Kata Sandi",
                        placeholder = "Masukkan kata sandi",
                        enabled = !uiState.isLoading,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("toggle_password_button")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = stringResource(R.string.cd_password_toggle),
                                    tint = MutedStone
                                )
                            }
                        },
                        modifier = Modifier.testTag("password_input")
                    )

                    if (!uiState.errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        ErrorNoticeBanner(message = uiState.errorMessage)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    PrimaryActionButton(
                        text = if (uiState.isLoading) "Memproses Login..." else "Masuk ke Ruang Persiapan",
                        onClick = onLoginClick,
                        isLoading = uiState.isLoading,
                        modifier = Modifier.testTag("login_button")
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(thickness = 1.dp, color = StoneBorder)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Setelah masuk, sistem akan mengaktifkan App Pinning dan proteksi anti-floating sebelum Anda memasuki ruang ujian.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedStone
                    )
                }
            }
        }
    }
}
