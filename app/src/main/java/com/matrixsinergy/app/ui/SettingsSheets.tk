package com.matrixsinergy.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.matrixsinergy.app.engine.EngineSettings
import com.matrixsinergy.app.engine.GpuProfile
import com.matrixsinergy.app.engine.PerfPreset
import com.matrixsinergy.app.engine.ToolApprovalPolicy
import com.matrixsinergy.app.storage.AppThemeMode
import com.matrixsinergy.app.storage.ChatRepository
import com.matrixsinergy.app.storage.LocalAssetPack
import com.matrixsinergy.app.storage.SavedChatSummary
import com.matrixsinergy.app.ui.theme.LocalMatrixPalette
import com.matrixsinergy.app.ui.theme.MatrixDisplayFont
import com.matrixsinergy.app.ui.theme.MatrixMonoFont
import com.matrixsinergy.app.ui.theme.paletteForTheme
import kotlin.math.roundToInt

// -----------------------------------------------------------------------------
// Primitivas compartidas de diseño operativo (coherentes en 3 temas)
// -----------------------------------------------------------------------------

@Composable
internal fun SheetHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val pal = LocalMatrixPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(pal.accent.copy(alpha = 0.14f))
                .border(1.dp, pal.accent.copy(alpha = 0.32f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = pal.accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                color = pal.text,
                fontFamily = MatrixDisplayFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = pal.muted,
                    fontSize = 11.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
internal fun SectionCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pal = LocalMatrixPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = pal.card,
        border = BorderStroke(1.dp, borderColor ?: pal.border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
internal fun SectionLabel(
    text: String,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val pal = LocalMatrixPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = pal.accent, modifier = Modifier.size(15.dp))
            }
            Text(
                text = text.uppercase(),
                color = pal.muted,
                fontFamily = MatrixMonoFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
internal fun BadgePill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.38f)),
        modifier = modifier,
    ) {
        Text(
            text = text,
            color = color,
            fontFamily = MatrixMonoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
internal fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = LocalMatrixPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = pal.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = pal.muted, fontSize = 11.5.sp, lineHeight = 15.5.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = pal.accentStrong,
                uncheckedThumbColor = pal.muted,
                uncheckedTrackColor = pal.surface,
                uncheckedBorderColor = pal.borderStrong,
            ),
        )
    }
}

@Composable
internal fun SettingSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val pal = LocalMatrixPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = pal.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            BadgePill(text = valueText, color = pal.accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = pal.accent,
                activeTrackColor = pal.accentStrong,
                inactiveTrackColor = pal.border,
            ),
        )
    }
}

internal fun formatBytesCompact(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "${kb.roundToInt().coerceAtLeast(1)} KB"
    val mb = kb / 1024.0
    return if (mb < 1024.0) "%.1f MB".format(mb) else "%.2f GB".format(mb / 1024.0)
}

internal fun formatRelativeTime(timestampMs: Long): String {
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
        mins < 1 -> "Ahora"
        mins < 60 -> "Hace ${mins} min"
        mins < 24 * 60 -> "Hace ${mins / 60} h"
        mins < 7 * 24 * 60 -> "Hace ${mins / (24 * 60)} d"
        else -> "${mins / (24 * 60)} d"
    }
}

// -----------------------------------------------------------------------------
// Gestión interactiva de Chats Guardados por Modelo (Ajustes y Visor)
// -----------------------------------------------------------------------------

@Composable
internal fun SavedChatsSection(
    savedChats: List<SavedChatSummary>,
    activeModelName: String?,
    onViewChat: (SavedChatSummary) -> Unit,
    onDeleteChat: (SavedChatSummary) -> Unit,
    onDeleteAllChats: () -> Unit,
) {
    val pal = LocalMatrixPalette.current
    val activeKey = activeModelName?.let { ChatRepository.keyForModel(it) }
    val totalBytes = remember(savedChats) { savedChats.sumOf { it.sizeBytes } }

    var pendingDelete by remember { mutableStateOf<SavedChatSummary?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }

    SectionCard {
        SectionLabel(
            text = "Chats guardados por modelo (${savedChats.size})",
            icon = Icons.Outlined.Forum,
            trailing = {
                if (savedChats.isNotEmpty()) {
                    BadgePill(
                        text = formatBytesCompact(totalBytes),
                        color = pal.accent,
                    )
                }
            },
        )

        if (savedChats.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = pal.surface,
                border = BorderStroke(1.dp, pal.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = pal.muted,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "No hay historiales guardados. Cuando converses con un modelo .pak o .gguf su chat se guardará aquí aislado por modelo.",
                        color = pal.muted,
                        fontSize = 12.sp,
                        lineHeight = 16.5.sp,
                    )
                }
            }
        } else {
            Text(
                text = "Toca un chat para leerlo o copiarlo. Elimina uno individual o vacía todos los historiales locales.",
                color = pal.muted,
                fontSize = 11.5.sp,
                lineHeight = 15.5.sp,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                savedChats.forEach { chat ->
                    val isActive = activeKey != null && activeKey == chat.modelKey
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = pal.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isActive) pal.accent.copy(alpha = 0.55f) else pal.border,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onViewChat(chat) }
                            .testTag("saved_chat_card_${chat.modelKey}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = chat.modelName,
                                        color = pal.text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (isActive) {
                                        BadgePill(text = "ACTIVO", color = pal.accent)
                                    }
                                }
                                if (chat.previewText.isNotBlank()) {
                                    Text(
                                        text = chat.previewText,
                                        color = pal.muted,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "${chat.messageCount} msgs · ${formatBytesCompact(chat.sizeBytes)} · ${formatRelativeTime(chat.updatedAtMs)}",
                                    color = pal.muted,
                                    fontFamily = MatrixMonoFont,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            IconButton(
                                onClick = { onViewChat(chat) },
                                modifier = Modifier.testTag("view_saved_chat_${chat.modelKey}"),
                            ) {
                                Icon(
                                    Icons.Outlined.Visibility,
                                    contentDescription = "Ver chat guardado de ${chat.modelName}",
                                    tint = pal.accent,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            IconButton(
                                onClick = { pendingDelete = chat },
                                modifier = Modifier.testTag("delete_saved_chat_${chat.modelKey}"),
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Eliminar chat de ${chat.modelName}",
                                    tint = pal.error,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (savedChats.size > 1) {
                OutlinedButton(
                    onClick = { confirmDeleteAll = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("delete_all_saved_chats_button"),
                    border = BorderStroke(1.dp, pal.error.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        Icons.Outlined.DeleteSweep,
                        contentDescription = null,
                        tint = pal.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Borrar todos los chats (${savedChats.size})",
                        color = pal.error,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    pendingDelete?.let { chat ->
        val isActive = activeKey != null && activeKey == chat.modelKey
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = pal.surface,
            title = {
                Text(
                    text = "Eliminar chat guardado",
                    color = pal.text,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = buildString {
                        append("¿Eliminar el historial de \"${chat.modelName}\" (${chat.messageCount} mensajes, ${formatBytesCompact(chat.sizeBytes)})?")
                        if (isActive) {
                            append("\n\nEste es el modelo activo: también se limpiará la conversación abierta en pantalla.")
                        }
                    },
                    color = pal.muted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteChat(chat)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = pal.error),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Eliminar", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancelar", color = pal.text)
                }
            },
        )
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            containerColor = pal.surface,
            title = {
                Text(
                    text = "Borrar todos los chats",
                    color = pal.text,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "Se eliminarán los ${savedChats.size} historiales guardados (${formatBytesCompact(totalBytes)}) y se limpiará el chat activo si hay un modelo montado. Esta acción no se puede deshacer.",
                    color = pal.muted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllChats()
                        confirmDeleteAll = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = pal.error),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Borrar todos", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) {
                    Text("Cancelar", color = pal.text)
                }
            },
        )
    }
}

@Composable
internal fun SavedChatViewerDialog(
    preview: SavedChatPreview,
    isActiveModel: Boolean,
    onDelete: (SavedChatSummary) -> Unit,
    onClose: () -> Unit,
) {
    val pal = LocalMatrixPalette.current
    val clipboard = LocalClipboardManager.current
    var confirmDelete by remember { mutableStateOf(false) }

    val transcript = remember(preview) {
        buildString {
            appendLine("# ${preview.summary.modelName}")
            preview.messages.forEach { m ->
                val who = if (m.isUser) "Usuario" else m.agentRole.ifBlank { "MatrixSinergy" }
                appendLine()
                appendLine("[$who]")
                if (m.thinking.isNotBlank()) {
                    appendLine("<think>${m.thinking}</think>")
                }
                appendLine(m.content)
            }
        }.trim()
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = pal.surface,
            border = BorderStroke(1.dp, pal.borderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SheetHeader(
                    icon = Icons.Outlined.Forum,
                    title = preview.summary.modelName,
                    subtitle = "${preview.messages.size} mensajes · ${formatBytesCompact(preview.summary.sizeBytes)} · ${formatRelativeTime(preview.summary.updatedAtMs)}",
                    trailing = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cerrar vista de chat", tint = pal.muted)
                        }
                    },
                )

                if (isActiveModel) {
                    BadgePill(text = "CORRESPONDE AL MODELO ACTIVO", color = pal.accent)
                }

                HorizontalDivider(color = pal.border)

                if (preview.messages.isEmpty()) {
                    Text(
                        text = "Este archivo no contiene mensajes legibles.",
                        color = pal.muted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(preview.messages, key = { "${it.id}_${it.isUser}" }) { m ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (m.isUser) pal.userBubble else pal.card,
                                border = BorderStroke(
                                    1.dp,
                                    if (m.isUser) pal.accent.copy(alpha = 0.35f) else pal.border,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = if (m.isUser) "TÚ" else m.agentRole.ifBlank { "ASISTENTE" }.uppercase(),
                                        color = if (m.isUser) pal.accent else pal.muted,
                                        fontFamily = MatrixMonoFont,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (m.thinking.isNotBlank()) {
                                        Text(
                                            text = "Razonamiento: ${m.thinking.take(220)}",
                                            color = pal.amber,
                                            fontSize = 11.sp,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (m.content.isNotBlank()) {
                                        Text(
                                            text = m.content,
                                            color = pal.text,
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp,
                                        )
                                    }
                                    if (m.stats.isNotBlank()) {
                                        Text(
                                            text = m.stats,
                                            color = pal.muted,
                                            fontFamily = MatrixMonoFont,
                                            fontSize = 9.5.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = pal.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { clipboard.setText(AnnotatedString(transcript)) },
                        enabled = preview.messages.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("copy_saved_chat_button"),
                        border = BorderStroke(1.dp, pal.borderStrong),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = pal.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copiar", color = pal.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("delete_saved_chat_dialog_button"),
                        border = BorderStroke(1.dp, pal.error.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = pal.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Eliminar", color = pal.error, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = pal.surface,
            title = { Text("Eliminar este chat", color = pal.text, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "¿Eliminar definitivamente el historial guardado de \"${preview.summary.modelName}\"?",
                    color = pal.muted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete(preview.summary)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = pal.error),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Eliminar", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancelar", color = pal.text)
                }
            },
        )
    }
}

// -----------------------------------------------------------------------------
// Hoja: Ajustes del Motor Asset (Chat Individual)
// -----------------------------------------------------------------------------

@Composable
internal fun EngineSettingsSheet(
    ui: ChatUiState,
    onSelectPreset: (PerfPreset) -> Unit,
    onSelectKvType: (String) -> Unit,
    onSelectGpuProfile: (GpuProfile) -> Unit,
    onChangeThreads: (Int) -> Unit,
    onToggleRepackTurbo: (Boolean) -> Unit,
    onUpdateSettings: ((EngineSettings) -> EngineSettings) -> Unit,
    onResetEngine: () -> Unit,
    onReloadModel: () -> Unit,
    onIdleSleep: () -> Unit,
    onColdSleep: () -> Unit,
    onClose: () -> Unit,
) {
    val pal = LocalMatrixPalette.current
    val s = ui.settings
    var sysPrompt by remember(s.systemPrompt) { mutableStateOf(s.systemPrompt) }
    val cpuMax = ui.telemetry.cpuCores.coerceAtLeast(1)

    val needsReload = ui.activeModel != null && (
        ui.activeModel.nCtx != s.nCtx ||
            ui.activeModel.gpuLayers != s.gpuProfile.layers ||
            ui.activeModel.repackWeights != s.repackWeights ||
            ui.loadedKvType != s.kvType ||
            ui.loadedThreadsOverride != s.threadsOverride
        )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetHeader(
            icon = Icons.Outlined.Tune,
            title = "Motor Asset Zero-Copy",
            subtitle = "Contexto, KV cache, CPU big.LITTLE, GPU Vulkan y muestreo.",
            trailing = {
                IconButton(
                    onClick = onResetEngine,
                    modifier = Modifier.testTag("reset_engine_settings_button"),
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = "Restaurar ajustes del motor", tint = pal.muted)
                }
            },
        )

        if (needsReload) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = pal.accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Hay cambios pendientes de carga (ctx, KV, hilos, GPU o Turbo NEON).",
                        color = pal.text,
                        fontSize = 12.sp,
                    )
                    Button(
                        onClick = onReloadModel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reload_model_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = pal.accentStrong),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Aplicar cambios y recargar modelo", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Contexto y KV Cache
        SectionCard {
            SectionLabel(
                text = "Contexto y memoria KV",
                icon = Icons.Outlined.Memory,
                trailing = { BadgePill(text = "${s.nCtx} tok", color = pal.accent) },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PerfPreset.entries.forEach { preset ->
                    val selected = s.nCtx == preset.nCtx
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) pal.accent.copy(alpha = 0.18f) else pal.surface,
                        border = BorderStroke(1.dp, if (selected) pal.accent else pal.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPreset(preset) }
                            .testTag("preset_${preset.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = preset.title,
                                color = if (selected) pal.accent else pal.text,
                                fontFamily = MatrixMonoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = preset.subtitle,
                                color = pal.muted,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = pal.border.copy(alpha = 0.7f))

            Text("Cuantización KV Cache", color = pal.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            val kvOptions = listOf(
                Triple("q4_0", "Q4_0", "Mínima RAM"),
                Triple("q8_0", "Q8_0", "Equilibrado"),
                Triple("f16", "F16", "Máx. precisión"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                kvOptions.forEach { (key, title, desc) ->
                    val selected = s.kvType == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) pal.accent.copy(alpha = 0.18f) else pal.surface,
                        border = BorderStroke(1.dp, if (selected) pal.accent else pal.border),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectKvType(key) }
                            .testTag("kv_type_$key"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = title,
                                color = if (selected) pal.accent else pal.text,
                                fontFamily = MatrixMonoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                            Text(
                                text = desc,
                                color = pal.muted,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Cómputo CPU / GPU / NEON
        SectionCard {
            SectionLabel(text = "Aceleración CPU / GPU Vulkan", icon = Icons.Outlined.Speed)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = pal.surface,
                border = BorderStroke(1.dp, pal.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = ui.gpuProbeStatus,
                    color = pal.muted,
                    fontSize = 11.sp,
                    fontFamily = MatrixMonoFont,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GpuProfile.entries.forEach { prof ->
                    val selected = s.gpuProfile == prof
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) pal.accent.copy(alpha = 0.18f) else pal.surface,
                        border = BorderStroke(1.dp, if (selected) pal.accent else pal.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectGpuProfile(prof) }
                            .testTag("gpu_profile_${prof.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(prof.title, color = if (selected) pal.accent else pal.text, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Text(prof.subtitle, color = pal.muted, fontSize = 10.sp)
                        }
                    }
                }
            }

            HorizontalDivider(color = pal.border.copy(alpha = 0.7f))

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Hilos CPU", color = pal.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    BadgePill(
                        text = if (s.threadsOverride <= 0) "AUTO (${cpuMax}c)" else "${s.threadsOverride} hilos",
                        color = pal.accent,
                    )
                }
                Text(
                    text = "0 = detección automática big.LITTLE (recomendado para evitar cuellos de botella).",
                    color = pal.muted,
                    fontSize = 11.sp,
                )
                Slider(
                    value = s.threadsOverride.toFloat().coerceIn(0f, cpuMax.toFloat()),
                    onValueChange = { onChangeThreads(it.roundToInt()) },
                    valueRange = 0f..cpuMax.toFloat(),
                    steps = (cpuMax - 1).coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = pal.accent,
                        activeTrackColor = pal.accentStrong,
                        inactiveTrackColor = pal.border,
                    ),
                )
            }

            HorizontalDivider(color = pal.border.copy(alpha = 0.7f))

            ToggleRow(
                title = "Turbo NEON (Repack ARM64 · caché Asset)",
                subtitle = if (s.repackWeights) {
                    "Activo: acelera prefill/TTFT usando caché file-backed .mrpk sin duplicar pesos en RAM anónima."
                } else {
                    "Zero-Copy puro: lectura directa del .pak/.gguf sin caché adicional en disco."
                },
                checked = s.repackWeights,
                onCheckedChange = onToggleRepackTurbo,
            )
        }

        // Energía del modelo montado
        if (ui.activeModel != null) {
            SectionCard {
                SectionLabel(
                    text = "Energía y persistencia del modelo",
                    icon = Icons.Outlined.PowerSettingsNew,
                    trailing = { BadgePill(text = ui.engineState.label, color = pal.accent) },
                )
                Text(
                    text = "El modelo se mantiene en memoria como un juego al cambiar de app. Usa estos controles solo cuando quieras liberar espacio manualmente.",
                    color = pal.muted,
                    fontSize = 11.5.sp,
                    lineHeight = 15.5.sp,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onIdleSleep()
                            onClose()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("engine_idle_sleep_button"),
                        border = BorderStroke(1.dp, pal.borderStrong),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.Bedtime, contentDescription = null, tint = pal.amber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reposo N1", color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            onColdSleep()
                            onClose()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("engine_cold_sleep_button"),
                        border = BorderStroke(1.dp, pal.error.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.PowerSettingsNew, contentDescription = null, tint = pal.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Descargar N2", color = pal.error, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Razonamiento y Muestreo
        SectionCard {
            SectionLabel(text = "Razonamiento y muestreo", icon = Icons.Outlined.Psychology)
            ToggleRow(
                title = "Modo Razonamiento (Thinking)",
                subtitle = "Muestra bloques <think>…</think> en modelos compatibles.",
                checked = s.enableThinking,
                onCheckedChange = { v -> onUpdateSettings { it.copy(enableThinking = v) } },
            )
            HorizontalDivider(color = pal.border.copy(alpha = 0.7f))
            SettingSlider(
                label = "Temperatura",
                valueText = "%.2f".format(s.temperature),
                value = s.temperature,
                range = 0f..1.5f,
                onChange = { v -> onUpdateSettings { it.copy(temperature = v) } },
            )
            SettingSlider(
                label = "Top-P",
                valueText = "%.2f".format(s.topP),
                value = s.topP,
                range = 0.1f..1.0f,
                onChange = { v -> onUpdateSettings { it.copy(topP = v) } },
            )
            SettingSlider(
                label = "Top-K",
                valueText = "${s.topK}",
                value = s.topK.toFloat(),
                range = 1f..100f,
                onChange = { v -> onUpdateSettings { it.copy(topK = v.roundToInt()) } },
            )
            SettingSlider(
                label = "Penalización repetición",
                valueText = "%.2f".format(s.repeatPenalty),
                value = s.repeatPenalty,
                range = 1.0f..1.5f,
                onChange = { v -> onUpdateSettings { it.copy(repeatPenalty = v) } },
            )
            SettingSlider(
                label = "Máx. tokens respuesta",
                valueText = "${s.maxTokens}",
                value = s.maxTokens.toFloat(),
                range = 128f..4096f,
                onChange = { v -> onUpdateSettings { it.copy(maxTokens = (v / 64f).roundToInt() * 64) } },
            )
        }

        // System Prompt
        SectionCard {
            SectionLabel(text = "System Prompt base", icon = Icons.Outlined.AutoAwesome)
            OutlinedTextField(
                value = sysPrompt,
                onValueChange = {
                    sysPrompt = it
                    onUpdateSettings { st -> st.copy(systemPrompt = it) }
                },
                label = { Text("Instrucción principal", color = pal.muted) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = pal.text,
                    unfocusedTextColor = pal.text,
                    focusedBorderColor = pal.accent,
                    unfocusedBorderColor = pal.border,
                    focusedContainerColor = pal.surface,
                    unfocusedContainerColor = pal.surface,
                ),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onResetEngine) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = pal.muted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Valores por defecto", color = pal.muted, fontSize = 12.sp)
            }
            TextButton(onClick = onClose) {
                Text("Cerrar", color = pal.accent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Hoja: Ajustes de Usuario, Temas, Herramientas y Chats Guardados
// -----------------------------------------------------------------------------

@Composable
internal fun AppSettingsSheet(
    ui: ChatUiState,
    onSelectTheme: (AppThemeMode) -> Unit,
    onToggleWeb: (Boolean) -> Unit,
    onToggleShell: (Boolean) -> Unit,
    onSelectApprovalPolicy: (ToolApprovalPolicy) -> Unit,
    onToggleAutoTts: (Boolean) -> Unit,
    onRequestBatteryUnrestricted: () -> Unit,
    onViewSavedChat: (SavedChatSummary) -> Unit,
    onDeleteSavedChat: (SavedChatSummary) -> Unit,
    onDeleteAllSavedChats: () -> Unit,
    onClose: () -> Unit,
) {
    val pal = LocalMatrixPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetHeader(
            icon = Icons.Outlined.Settings,
            title = "Ajustes de Usuario",
            subtitle = "Apariencia, herramientas autónomas, energía y chats guardados.",
        )

        // Tema visual con muestras reales de color
        SectionCard {
            SectionLabel(text = "Tema visual", icon = Icons.Outlined.Palette)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppThemeMode.entries.forEach { mode ->
                    val selected = ui.themeMode == mode
                    val preview = paletteForTheme(mode)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) pal.accent.copy(alpha = 0.16f) else pal.surface,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) pal.accent else pal.border,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectTheme(mode) }
                            .testTag("theme_mode_${mode.key}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(preview.bg)
                                        .border(1.dp, preview.borderStrong, CircleShape),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(preview.accent)
                                        .border(1.dp, preview.borderStrong, CircleShape),
                                )
                            }
                            Text(
                                text = mode.shortLabel,
                                color = if (selected) pal.accent else pal.text,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Herramientas y seguridad
        SectionCard {
            SectionLabel(
                text = "Herramientas autónomas y voz",
                icon = Icons.Outlined.Terminal,
                trailing = {
                    if (ui.localAdbAvailable) {
                        BadgePill(text = "ADB OK", color = pal.accent)
                    }
                },
            )
            ToggleRow(
                title = "Shell Autónomo (/system/bin/sh)",
                subtitle = "Permite al modelo ejecutar comandos locales y analizar su salida.",
                checked = ui.shellEnabled,
                onCheckedChange = onToggleShell,
            )
            HorizontalDivider(color = pal.border.copy(alpha = 0.7f))
            ToggleRow(
                title = "Acceso Web Autónomo",
                subtitle = "Permite búsquedas en internet o usar `web \"url\"` desde el shell.",
                checked = ui.webEnabled,
                onCheckedChange = onToggleWeb,
            )
            HorizontalDivider(color = pal.border.copy(alpha = 0.7f))
            ToggleRow(
                title = "Lectura automática por voz (TTS)",
                subtitle = "Lee en voz alta cada respuesta final al terminar de generar.",
                checked = ui.autoTtsEnabled,
                onCheckedChange = onToggleAutoTts,
            )
            HorizontalDivider(color = pal.border.copy(alpha = 0.7f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.Security, contentDescription = null, tint = pal.muted, modifier = Modifier.size(15.dp))
                Text("Confirmación de Shell y Web", color = pal.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolApprovalPolicy.entries.forEach { policy ->
                    val selected = ui.toolApprovalPolicy == policy
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) pal.accent.copy(alpha = 0.16f) else pal.surface,
                        border = BorderStroke(1.dp, if (selected) pal.accent else pal.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectApprovalPolicy(policy) }
                            .testTag("approval_policy_${policy.key}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Outlined.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) pal.accent else pal.muted,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = policy.label,
                                color = if (selected) pal.accent else pal.text,
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }

        // Segundo plano y batería
        SectionCard(
            borderColor = if (ui.batteryUnrestricted) pal.accent.copy(alpha = 0.45f) else pal.amber.copy(alpha = 0.45f),
        ) {
            SectionLabel(
                text = "Segundo plano y batería",
                icon = Icons.Outlined.BatteryChargingFull,
                trailing = {
                    BadgePill(
                        text = if (ui.batteryUnrestricted) "SIN LÍMITE" else "RESTRINGIDA",
                        color = if (ui.batteryUnrestricted) pal.accent else pal.amber,
                    )
                },
            )
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (ui.batteryUnrestricted) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = if (ui.batteryUnrestricted) pal.accent else pal.amber,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (ui.batteryUnrestricted) {
                        "Ejecución sin restricciones activa. Android no pausará la inferencia al cambiar de aplicación."
                    } else {
                        "Desactiva la optimización de batería para evitar que Android suspenda el CPU en segundo plano."
                    },
                    color = pal.muted,
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp,
                )
            }
            if (!ui.batteryUnrestricted) {
                OutlinedButton(
                    onClick = onRequestBatteryUnrestricted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("request_battery_button"),
                    border = BorderStroke(1.dp, pal.accent),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Permitir ejecución sin restricciones", color = pal.accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Sección solicitada: Gestión interactiva de Chats guardados por modelo
        SavedChatsSection(
            savedChats = ui.savedChats,
            activeModelName = ui.activeModel?.displayName,
            onViewChat = onViewSavedChat,
            onDeleteChat = onDeleteSavedChat,
            onDeleteAllChats = onDeleteAllSavedChats,
        )

        TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
            Text("Cerrar", color = pal.accent, fontWeight = FontWeight.SemiBold)
        }
    }
}

// -----------------------------------------------------------------------------
// Hoja: Biblioteca de Asset Packs (.pak 4KB)
// -----------------------------------------------------------------------------

@Composable
internal fun AssetsSheet(
    ui: ChatUiState,
    onPickModel: () -> Unit,
    onPickGgufToPack: () -> Unit,
    onLoadPack: (LocalAssetPack) -> Unit,
    onDeletePack: (LocalAssetPack) -> Unit,
    onClose: () -> Unit,
) {
    val pal = LocalMatrixPalette.current
    val clipboard = LocalClipboardManager.current
    val totalPackBytes = remember(ui.assetPacks) { ui.assetPacks.sumOf { it.sizeBytes } }
    var pendingDeletePack by remember { mutableStateOf<LocalAssetPack?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetHeader(
            icon = Icons.Outlined.Inventory2,
            title = "Modelos y Asset Packs",
            subtitle = "Almacenamiento directo alineado a 4KB sin capa FUSE.",
            trailing = {
                if (ui.assetPacks.isNotEmpty()) {
                    BadgePill(text = formatBytesCompact(totalPackBytes), color = pal.accent)
                }
            },
        )

        // Ruta directa con botón de copiar
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = pal.codeBg,
            border = BorderStroke(1.dp, pal.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = ui.assetPackDirPath.ifBlank { "Android/data/.../assetpacks/" },
                    color = pal.muted,
                    fontSize = 11.sp,
                    fontFamily = MatrixMonoFont,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { clipboard.setText(AnnotatedString(ui.assetPackDirPath)) },
                    enabled = ui.assetPackDirPath.isNotBlank(),
                    modifier = Modifier.testTag("copy_asset_dir_button"),
                ) {
                    Icon(
                        Icons.Outlined.ContentCopy,
                        contentDescription = "Copiar ruta de carpeta",
                        tint = pal.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onPickModel,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("pick_model_button"),
                colors = ButtonDefaults.buttonColors(containerColor = pal.accentStrong),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Abrir .pak/.gguf", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            OutlinedButton(
                onClick = onPickGgufToPack,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("create_pak_button"),
                border = BorderStroke(1.dp, pal.accent),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = pal.accent, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Crear .pak 4KB", color = pal.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }

        SectionCard {
            SectionLabel(
                text = "Packs locales (${ui.assetPacks.size})",
                icon = Icons.Outlined.Memory,
            )

            if (ui.assetPacks.isEmpty()) {
                Text(
                    text = "Aún no hay Asset Packs creados. Usa 'Crear .pak 4KB' para evitar la capa FUSE de Android y acelerar el mapeo Zero-Copy.",
                    color = pal.muted,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ui.assetPacks.forEach { pack ->
                        val isActive = ui.activeModel?.displayName == pack.file.name
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = pal.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isActive) pal.accent.copy(alpha = 0.65f) else pal.border,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onLoadPack(pack) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = pack.file.name,
                                            color = pal.text,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (isActive) {
                                            BadgePill(text = "ACTIVO", color = pal.accent)
                                        }
                                    }
                                    Text(
                                        text = "${formatBytesCompact(pack.sizeBytes)} · Asset Pack 4KB Directo",
                                        color = pal.muted,
                                        fontFamily = MatrixMonoFont,
                                        fontSize = 10.5.sp,
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDeletePack = pack },
                                    modifier = Modifier.testTag("delete_pack_${pack.file.name}"),
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Eliminar Asset Pack ${pack.file.name}",
                                        tint = pal.error,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
            Text("Cerrar", color = pal.accent, fontWeight = FontWeight.SemiBold)
        }
    }

    pendingDeletePack?.let { pack ->
        AlertDialog(
            onDismissRequest = { pendingDeletePack = null },
            containerColor = pal.surface,
            title = { Text("Eliminar Asset Pack", color = pal.text, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "¿Eliminar \"${pack.file.name}\" (${formatBytesCompact(pack.sizeBytes)}) del almacenamiento local? Tendrás que volver a empaquetarlo si lo necesitas.",
                    color = pal.muted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePack(pack)
                        pendingDeletePack = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = pal.error),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Eliminar", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePack = null }) {
                    Text("Cancelar", color = pal.text)
                }
            },
        )
    }
}
