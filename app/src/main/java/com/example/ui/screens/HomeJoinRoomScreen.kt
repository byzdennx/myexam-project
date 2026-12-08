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
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ConnectionStatus
import com.example.ui.ExamUiState
import com.example.ui.components.ErrorNoticeBanner
import com.example.ui.components.NaturalCard
import com.example.ui.components.NaturalTextField
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryActionButton
import com.example.ui.components.SecurityBlockingOverlay
import com.example.ui.theme.BotanicalGreen
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.MutedStone
import com.example.ui.theme.PurePaperWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBorder
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.TabularMonoStyle

@Composable
fun HomeJoinRoomScreen(
    uiState: ExamUiState,
    onRoomTokenChange: (String) -> Unit,
    onJoinRoomClick: () -> Unit,
    onRefreshConnectionClick: () -> Unit,
    onRequestPinningClick: () -> Unit,
    onConfirmLogoutClick: () -> Unit
) {
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }

    BackHandler {
        showLogoutDialog = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Top bar with school & connection status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.schoolConfig?.schoolName?.ifBlank { "MyExam Student" }
                                    ?: "MyExam Student",
                                style = MaterialTheme.typography.titleLarge,
                                color = CharcoalInk
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            ConnectionStatusRow(
                                status = uiState.connectionStatus,
                                isAppPinned = uiState.isAppPinned
                            )
                        }
                        IconButton(
                            onClick = onRefreshConnectionClick,
                            modifier = Modifier.testTag("refresh_connection_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Periksa koneksi server",
                                tint = MutedStone
                            )
                        }
                    }

                    // Student Profile Card
                    NaturalCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = BotanicalGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = uiState.studentProfile?.fullName ?: "Peserta Ujian",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CharcoalInk
                                    )
                                    val nisn = uiState.studentProfile?.nisn.orEmpty()
                                    val className = uiState.studentProfile?.className.orEmpty()
                                    Text(
                                        text = "NISN $nisn · $className",
                                        style = TabularMonoStyle.copy(
                                            fontSize = 13.sp,
                                            color = MutedStone
                                        )
                                    )
                                }
                            }
                        }

                        if (!uiState.isAppPinned) {
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(thickness = 1.dp, color = StoneBorder)
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = stringResource(R.string.cd_security_status),
                                        tint = StatusWarning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "App Pinning belum aktif. Konfirmasi dialog sematkan aplikasi.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusWarning
                                    )
                                }
                                TextButton(
                                    onClick = onRequestPinningClick,
                                    modifier = Modifier.testTag("activate_pinning_button")
                                ) {
                                    Text(
                                        text = "Aktifkan",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BotanicalGreen
                                    )
                                }
                            }
                        }
                    }

                    // Join Exam Room Card
                    NaturalCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.MeetingRoom,
                                contentDescription = null,
                                tint = BotanicalGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Masuk Ruang Ujian",
                                style = MaterialTheme.typography.titleMedium,
                                color = CharcoalInk
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Masukkan 6 karakter Token Ruang Ujian yang dibagikan oleh pengawas ruang.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedStone
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        NaturalTextField(
                            value = uiState.roomTokenInput,
                            onValueChange = onRoomTokenChange,
                            label = "Token Ruang Ujian",
                            placeholder = "MTK842",
                            enabled = !uiState.isLoading,
                            textStyle = TabularMonoStyle.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 3.sp,
                                color = CharcoalInk
                            ),
                            modifier = Modifier.testTag("room_token_input")
                        )

                        if (!uiState.errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            ErrorNoticeBanner(message = uiState.errorMessage)
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        PrimaryActionButton(
                            text = if (uiState.isLoading) "Memuat Ruang Ujian..." else "Masuk Ruang Ujian",
                            onClick = onJoinRoomClick,
                            isLoading = uiState.isLoading,
                            modifier = Modifier.testTag("join_exam_button")
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(thickness = 1.dp, color = StoneBorder)
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Saat ujian dimulai, papan ketik lunak dinonaktifkan, tangkap layar diblokir, dan meninggalkan aplikasi akan memicu alarm pengawasan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedStone
                        )
                    }

                    // Logout Action
                    SecondaryActionButton(
                        text = "Keluar / Logout",
                        onClick = { showLogoutDialog = true },
                        enabled = !uiState.isLoading,
                        contentColor = StatusDanger,
                        borderColor = StatusDangerBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("logout_button")
                    )
                }
            }
        }

        // Anti-Float / Multi-Window blocking overlay on Layar 3
        if (uiState.multiWindowBlocked || uiState.floatingOverlayBlocked) {
            val title = if (uiState.multiWindowBlocked) {
                "Mode Layar Terbagi Terdeteksi"
            } else {
                "Aplikasi Mengambang Terdeteksi"
            }
            val desc = if (uiState.multiWindowBlocked) {
                "MyExam Student melarang penggunaan mode Split-Screen atau Picture-in-Picture. Kembalikan aplikasi ke layar penuh."
            } else {
                "Terdeteksi aplikasi atau jendela mengambang di atas layar. Tutup semua overlay sebelum melanjutkan."
            }
            SecurityBlockingOverlay(
                title = title,
                description = desc
            )
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = PurePaperWhite,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        tint = StatusDanger,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Keluar dari Akun Siswa?",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalInk
                    )
                }
            },
            text = {
                Text(
                    text = "App Pinning akan dilepas secara sah dan Anda akan kembali ke halaman Login Siswa.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedStone
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onConfirmLogoutClick()
                    },
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text(
                        text = "Ya, Keluar",
                        style = MaterialTheme.typography.labelLarge,
                        color = StatusDanger
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.testTag("cancel_logout_button")
                ) {
                    Text(
                        text = "Batal",
                        style = MaterialTheme.typography.labelLarge,
                        color = CharcoalInk
                    )
                }
            }
        )
    }
}

@Composable
private fun ConnectionStatusRow(
    status: ConnectionStatus,
    isAppPinned: Boolean
) {
    val (icon, label, color) = when (status) {
        ConnectionStatus.CHECKING -> Triple(Icons.Outlined.Sync, "Memeriksa koneksi...", MutedStone)
        ConnectionStatus.CONNECTED -> Triple(Icons.Outlined.CloudDone, "Server Terhubung", StatusSuccess)
        ConnectionStatus.DISCONNECTED -> Triple(Icons.Outlined.CloudOff, "Koneksi Terputus", StatusDanger)
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = "$label · ${if (isAppPinned) "Pinning Aktif" else "Pinning Menunggu"}",
            style = MaterialTheme.typography.bodySmall,
            color = color
        )
    }
}
