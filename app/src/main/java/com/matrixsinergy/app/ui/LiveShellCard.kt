package com.matrixsinergy.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matrixsinergy.app.tools.ShellRunState
import com.matrixsinergy.app.ui.theme.LocalMatrixPalette
import com.matrixsinergy.app.ui.theme.MatrixMonoFont

@Composable
fun LiveToolCard(
    msg: ChatMessage,
    onApprove: (Boolean) -> Unit,
    onStop: () -> Unit,
    onRerun: (String) -> Unit,
    onSendStdin: (String) -> Unit,
) {
    val pal = LocalMatrixPalette.current
    val clipboard = LocalClipboardManager.current
    var stdinText by remember(msg.id) { mutableStateOf("") }

    val state = msg.shellState ?: ShellRunState.COMPLETED
    val (statusLabel, statusColor) = when (state) {
        ShellRunState.PENDING_PERMISSION -> "Permiso requerido" to pal.amber
        ShellRunState.RUNNING -> "Corriendo..." to pal.accent
        ShellRunState.COMPLETED -> "Terminó" to pal.accentStrong
        ShellRunState.FAILED -> "Falló" to pal.error
        ShellRunState.STOPPED -> "Detenido" to pal.muted
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = pal.codeBg,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cabecera de estado y controles (targets táctiles completos de 48.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.card)
                    .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (msg.isWebTool) Icons.Outlined.Language else Icons.Outlined.Terminal,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = msg.agentRole,
                        color = pal.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = statusLabel,
                            color = statusColor,
                            fontFamily = MatrixMonoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!msg.isWebTool && state == ShellRunState.RUNNING) {
                        IconButton(onClick = onStop) {
                            Icon(
                                Icons.Outlined.Stop,
                                contentDescription = "Detener proceso",
                                tint = pal.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (!msg.isWebTool && (state == ShellRunState.COMPLETED || state == ShellRunState.FAILED || state == ShellRunState.STOPPED) && !msg.shellCommand.isNullOrBlank()) {
                        IconButton(onClick = { onRerun(msg.shellCommand) }) {
                            Icon(
                                Icons.Outlined.PlayArrow,
                                contentDescription = "Volver a ejecutar",
                                tint = pal.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (msg.shellLines.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val all = msg.shellLines.joinToString("\n") { it.text }
                                clipboard.setText(AnnotatedString(all))
                            },
                        ) {
                            Icon(
                                Icons.Outlined.ContentCopy,
                                contentDescription = "Copiar salida",
                                tint = pal.muted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // Comando o consulta solicitada
            if (!msg.shellCommand.isNullOrBlank()) {
                Text(
                    text = if (msg.isWebTool) "WEB: ${msg.shellCommand}" else "$ ${msg.shellCommand}",
                    color = pal.accent,
                    fontSize = 12.5.sp,
                    fontFamily = MatrixMonoFont,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            // Barra de confirmación (Pedir permiso)
            if (state == ShellRunState.PENDING_PERMISSION) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onApprove(true) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = pal.accentStrong),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Ejecutar", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { onApprove(false) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, pal.error),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = null, tint = pal.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Rechazar", color = pal.error, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Salida en vivo coloreada (stdout normal, stderr rojo, stdin en ámbar)
            if (msg.shellLines.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    msg.shellLines.forEach { line ->
                        val color = when {
                            line.isError -> pal.error
                            line.isInput -> pal.amber
                            else -> pal.text
                        }
                        Text(
                            text = line.text,
                            color = color,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontFamily = MatrixMonoFont,
                        )
                    }
                }
            } else if (msg.content.isNotBlank()) {
                Text(
                    text = msg.content,
                    color = pal.muted,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            // Entrada interactiva stdin cuando el proceso está corriendo
            if (!msg.isWebTool && state == ShellRunState.RUNNING) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OutlinedTextField(
                        value = stdinText,
                        onValueChange = { stdinText = it },
                        placeholder = { Text("Responder al shell (stdin)...", color = pal.muted, fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = pal.text,
                            unfocusedTextColor = pal.text,
                            focusedBorderColor = pal.accent,
                            unfocusedBorderColor = pal.border,
                            focusedContainerColor = pal.surface,
                            unfocusedContainerColor = pal.surface,
                        ),
                    )
                    IconButton(
                        onClick = {
                            if (stdinText.isNotEmpty()) {
                                onSendStdin(stdinText)
                                stdinText = ""
                            }
                        },
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Enviar a stdin",
                            tint = pal.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (msg.stats.isNotEmpty()) {
                Text(
                    text = msg.stats,
                    color = pal.muted,
                    fontSize = 10.5.sp,
                    fontFamily = MatrixMonoFont,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
