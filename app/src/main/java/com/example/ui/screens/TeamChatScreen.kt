package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountRole
import com.example.data.model.LocalAccount
import com.example.data.model.TeamChatMessage
import com.example.data.model.startOfDayMillis
import com.example.ui.components.Card3D
import com.example.ui.components.IconOrb3D
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.Pill3D
import com.example.ui.components.raisedTile3D
import com.example.ui.components.surface3D
import com.example.ui.theme.LocalAppAccents
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TeamChatScreen(
    account: LocalAccount,
    messages: List<TeamChatMessage>,
    isSyncing: Boolean,
    isSending: Boolean,
    errorMessage: String?,
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    onRefreshClick: () -> Unit,
    onSilentPoll: () -> Unit,
    onSendMessage: (text: String, onSent: () -> Unit) -> Unit,
    onDeleteMessage: (TeamChatMessage) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAdmin = account.role == AccountRole.ADMIN
    var draft by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<TeamChatMessage?>(null) }
    val listState = rememberLazyListState()

    // Refresh on open and auto-poll every 10s only while this screen is visible
    LaunchedEffect(Unit) {
        onSilentPoll()
        while (true) {
            delay(10_000L)
            onSilentPoll()
        }
    }

    // Keep scrolled to latest message when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Header bar (3D elevated / Full Glass)
        val accents = LocalAppAccents.current
        val isGlass = accents.isGlass
        val isDark = accents.isDark
        Surface(
            color = if (isGlass) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (isDark) 0.66f else 0.74f)
            else MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = if (isGlass) 4.dp else 8.dp,
            tonalElevation = if (isGlass) 0.dp else 2.dp,
            border = if (isGlass) BorderStroke(
                width = 1.dp,
                color = if (isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.78f)
            ) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
                IconOrb3D(
                    baseColor = MaterialTheme.colorScheme.primaryContainer,
                    size = 42.dp,
                    elevation = 5.dp
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chat Semua Tim",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isAdmin) {
                            "DATA CHAT • Auto-muat ulang tiap 10 dtk"
                        } else {
                            "Ruang koordinasi seluruh tim"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRefreshClick,
                    enabled = !isSyncing,
                    modifier = Modifier.testTag("chat_refresh_button")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Muat ulang chat",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Sync notice banner if error occurs
        if (!errorMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WifiOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isAdmin) {
                            errorMessage
                        } else {
                            "Belum bisa memuat pesan terbaru. Tekan tombol muat ulang."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Message list
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    IconOrb3D(
                        baseColor = MaterialTheme.colorScheme.primaryContainer,
                        size = 76.dp,
                        elevation = 9.dp
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Belum Ada Pesan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Mulai koordinasi dengan seluruh tim. Pesan yang dikirim akan terlihat oleh semua petugas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(messages, key = { _, m -> m.id }) { index, msg ->
                        val showDateHeader = index == 0 ||
                            startOfDayMillis(messages[index - 1].createdAtMillis) != startOfDayMillis(msg.createdAtMillis)
                        val isMine = msg.senderName.equals(account.displayName, ignoreCase = true) &&
                            msg.senderRole == account.role
                        val canDelete = isAdmin

                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (showDateHeader) {
                                DateDividerPill(
                                    text = formatChatDateDivider(msg.createdAtMillis),
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .padding(vertical = 8.dp)
                                )
                            }
                            ChatMessageBubble(
                                message = msg,
                                isMine = isMine,
                                canDelete = canDelete,
                                onDeleteRequest = { pendingDelete = msg }
                            )
                        }
                    }
                }
            }
        }

        // Pesan cepat sekali ketuk (v3.0)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Siap, dicek 🙏", "Sudah update ✅", "Minta bantuan 🙏", "Sudah terkirim 📸").forEach { quick ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.clickable { draft = quick }
                ) {
                    Text(
                        text = quick,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Composer bar
        if (!isGlass) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        }
        Surface(
            color = if (isGlass) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (isDark) 0.68f else 0.76f)
            else MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = if (isGlass) 6.dp else 0.dp,
            tonalElevation = if (isGlass) 0.dp else 0.dp,
            border = if (isGlass) BorderStroke(
                width = 1.dp,
                color = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.78f)
            ) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 1000) draft = it },
                    placeholder = { Text("Tulis pesan untuk semua tim...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                FilledIconButton(
                    onClick = {
                        val toSend = draft.trim()
                        if (toSend.isNotEmpty() && !isSending) {
                            onSendMessage(toSend) {
                                draft = ""
                            }
                        }
                    },
                    enabled = draft.isNotBlank() && !isSending,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .raisedTile3D(
                            shape = CircleShape,
                            containerColor = if (draft.isNotBlank()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            elevation = if (draft.isNotBlank()) 8.dp else 2.dp,
                            lipDepth = 2.5.dp
                        )
                        .testTag("chat_send_button")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Kirim pesan"
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { msg ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus Pesan?") },
            text = { Text("Pesan dari ${msg.senderName} akan dihapus dari ruang chat tim.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMessage(msg)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun DateDividerPill(text: String, modifier: Modifier = Modifier) {
    Pill3D(
        backgroundColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        elevation = 3.dp,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageBubble(
    message: TeamChatMessage,
    isMine: Boolean,
    canDelete: Boolean,
    onDeleteRequest: () -> Unit
) {
    val timeText = remember(message.createdAtMillis) {
        SimpleDateFormat("HH:mm", Locale.US).format(Date(message.createdAtMillis))
    }
    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isMine) 18.dp else 4.dp,
        bottomEnd = if (isMine) 4.dp else 18.dp
    )
    val bubbleColor = if (isMine) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val contentColor = if (isMine) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMine) {
            InitialsAvatar(name = message.senderName, size = 32.dp)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Box(
            modifier = Modifier
                .widthIn(max = 285.dp)
                .surface3D(
                    shape = bubbleShape,
                    containerColor = bubbleColor,
                    elevation = 6.dp,
                    lipDepth = 2.5.dp,
                    borderColor = if (isMine) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
                .combinedClickable(
                    onClick = {},
                    onLongClick = if (canDelete) onDeleteRequest else null
                )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!isMine) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = message.senderName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (message.senderRole == AccountRole.ADMIN) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = "ADMIN",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = message.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor
                )
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.7f)
                    )
                    if (isMine) {
                        Icon(
                            imageVector = if (message.syncPending) Icons.Filled.Schedule else Icons.Filled.Done,
                            contentDescription = if (message.syncPending) "Menunggu kirim" else "Terkirim",
                            tint = contentColor.copy(alpha = 0.75f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (canDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Tekan lama untuk hapus pesan",
                            tint = contentColor.copy(alpha = 0.45f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatChatDateDivider(millis: Long): String {
    val today = startOfDayMillis(System.currentTimeMillis())
    val msgDay = startOfDayMillis(millis)
    val oneDay = 86_400_000L
    return when {
        msgDay == today -> "Hari Ini"
        msgDay == today - oneDay -> "Kemarin"
        else -> SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date(millis))
    }
}
