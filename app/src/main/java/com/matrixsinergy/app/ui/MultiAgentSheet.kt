package com.matrixsinergy.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matrixsinergy.app.engine.AgentMode
import com.matrixsinergy.app.engine.AgentRoleConfig
import com.matrixsinergy.app.ui.theme.LocalMatrixPalette
import kotlin.math.roundToInt

/**
 * Estudio Multi-Agente independiente de los ajustes del Chat Individual.
 * Muestra el flujo encadenado sobre el mismo modelo Zero-Copy (0 MB RAM extra)
 * y permite editar rol, instrucciones, temperatura, tokens y permisos Shell/Web.
 */
@Composable
fun MultiAgentStudioSheet(
    ui: ChatUiState,
    onToggleMultiAgent: (Boolean) -> Unit,
    onUpdateRole: (Int, (AgentRoleConfig) -> AgentRoleConfig) -> Unit,
    onResetRoles: () -> Unit,
    onClose: () -> Unit,
) {
    val pal = LocalMatrixPalette.current
    val isMulti = ui.settings.agentMode == AgentMode.MULTI_AGENT
    val enabledRoles = ui.multiAgentRoles.filter { it.enabled }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetHeader(
            icon = Icons.Outlined.Groups,
            title = "Estudio Multi-Agente",
            subtitle = "Roles encadenados sobre el mismo modelo en memoria (0 MB RAM extra).",
            trailing = {
                Switch(
                    checked = isMulti,
                    onCheckedChange = onToggleMultiAgent,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = pal.accentStrong,
                        uncheckedThumbColor = pal.muted,
                        uncheckedTrackColor = pal.card,
                        uncheckedBorderColor = pal.borderStrong,
                    ),
                    modifier = Modifier.testTag("toggle_multi_agent_mode"),
                )
            },
        )

        // Pipeline visual de agentes activos
        SectionCard(borderColor = if (isMulti) pal.accent.copy(alpha = 0.45f) else pal.border) {
            SectionLabel(
                text = "Flujo de ejecución",
                trailing = {
                    BadgePill(
                        text = if (isMulti) "${enabledRoles.size} ACTIVOS" else "INACTIVO",
                        color = if (isMulti) pal.accent else pal.muted,
                    )
                },
            )
            Text(
                text = "Cada agente procesa el resultado del anterior y comparte los pesos mmap Zero-Copy del chat principal.",
                color = pal.muted,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BadgePill(text = "Usuario", color = pal.text)
                if (enabledRoles.isEmpty()) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = pal.muted, modifier = Modifier.size(14.dp))
                    BadgePill(text = "Sin roles activos", color = pal.amber)
                } else {
                    enabledRoles.forEach { role ->
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = pal.accent,
                            modifier = Modifier.size(14.dp),
                        )
                        BadgePill(
                            text = role.name.ifBlank { "Agente ${role.id}" },
                            color = pal.accent,
                        )
                    }
                }
            }
        }

        // Tarjeta editable para cada Agente
        ui.multiAgentRoles.forEach { role ->
            SectionCard(
                borderColor = if (role.enabled) pal.accent.copy(alpha = 0.42f) else pal.border,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BadgePill(text = "PASO ${role.id}", color = if (role.enabled) pal.accent else pal.muted)
                        Text(
                            text = role.name.ifBlank { "Agente #${role.id}" },
                            color = pal.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Switch(
                        checked = role.enabled,
                        onCheckedChange = { v -> onUpdateRole(role.id) { it.copy(enabled = v) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = pal.accentStrong,
                            uncheckedThumbColor = pal.muted,
                            uncheckedTrackColor = pal.surface,
                            uncheckedBorderColor = pal.borderStrong,
                        ),
                    )
                }

                OutlinedTextField(
                    value = role.name,
                    onValueChange = { v -> onUpdateRole(role.id) { it.copy(name = v) } },
                    label = { Text("Nombre del rol", color = pal.muted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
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

                OutlinedTextField(
                    value = role.instructions,
                    onValueChange = { v -> onUpdateRole(role.id) { it.copy(instructions = v) } },
                    label = { Text("Instrucciones del rol", color = pal.muted) },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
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

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Temperatura", color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        BadgePill(text = "%.2f".format(role.temperature), color = pal.accent)
                    }
                    Slider(
                        value = role.temperature.coerceIn(0f, 1.2f),
                        onValueChange = { v -> onUpdateRole(role.id) { it.copy(temperature = v) } },
                        valueRange = 0f..1.2f,
                        colors = SliderDefaults.colors(
                            thumbColor = pal.accent,
                            activeTrackColor = pal.accentStrong,
                            inactiveTrackColor = pal.border,
                        ),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Máx. tokens del rol", color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        BadgePill(text = "${role.maxTokens}", color = pal.accent)
                    }
                    Slider(
                        value = role.maxTokens.toFloat().coerceIn(128f, 2048f),
                        onValueChange = { v ->
                            val snapped = (v / 64f).roundToInt() * 64
                            onUpdateRole(role.id) { it.copy(maxTokens = snapped) }
                        },
                        valueRange = 128f..2048f,
                        colors = SliderDefaults.colors(
                            thumbColor = pal.accent,
                            activeTrackColor = pal.accentStrong,
                            inactiveTrackColor = pal.border,
                        ),
                    )
                }

                HorizontalDivider(color = pal.border.copy(alpha = 0.7f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = pal.surface,
                        border = BorderStroke(1.dp, if (role.allowShell) pal.accent.copy(alpha = 0.45f) else pal.border),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Outlined.Terminal, contentDescription = null, tint = if (role.allowShell) pal.accent else pal.muted, modifier = Modifier.size(15.dp))
                                Text("Shell", color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                            Switch(
                                checked = role.allowShell,
                                onCheckedChange = { v -> onUpdateRole(role.id) { it.copy(allowShell = v) } },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = pal.accentStrong,
                                    uncheckedThumbColor = pal.muted,
                                    uncheckedTrackColor = pal.card,
                                    uncheckedBorderColor = pal.borderStrong,
                                ),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = pal.surface,
                        border = BorderStroke(1.dp, if (role.allowWeb) pal.accent.copy(alpha = 0.45f) else pal.border),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Outlined.Language, contentDescription = null, tint = if (role.allowWeb) pal.accent else pal.muted, modifier = Modifier.size(15.dp))
                                Text("Web", color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                            Switch(
                                checked = role.allowWeb,
                                onCheckedChange = { v -> onUpdateRole(role.id) { it.copy(allowWeb = v) } },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = pal.accentStrong,
                                    uncheckedThumbColor = pal.muted,
                                    uncheckedTrackColor = pal.card,
                                    uncheckedBorderColor = pal.borderStrong,
                                ),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onResetRoles,
                modifier = Modifier.heightIn(min = 48.dp),
                border = BorderStroke(1.dp, pal.borderStrong),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = pal.muted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Restaurar roles", color = pal.text, fontSize = 12.sp)
            }
            TextButton(onClick = onClose) {
                Text("Cerrar", color = pal.accent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
