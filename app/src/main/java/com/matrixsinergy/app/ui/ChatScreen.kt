package com.matrixsinergy.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import com.matrixsinergy.app.engine.AgentMode
import com.matrixsinergy.app.engine.AttachmentItem
import com.matrixsinergy.app.engine.EngineState
import com.matrixsinergy.app.storage.ChatRepository
import com.matrixsinergy.app.storage.SavedChatSummary
import com.matrixsinergy.app.ui.theme.LocalMatrixPalette
import com.matrixsinergy.app.ui.theme.MatrixDisplayFont
import com.matrixsinergy.app.ui.theme.MatrixMonoFont
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    vm: ChatViewModel,
    onPickModel: () -> Unit,
    onPickGgufToPack: () -> Unit,
    onPickAttachment: () -> Unit,
    onVoiceInput: ((String) -> Unit) -> Unit,
    onRequestBatteryUnrestricted: () -> Unit,
) {
    val ui by vm.uiState.collectAsState()
    val pal = LocalMatrixPalette.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var input by remember { mutableStateOf("") }
    var showEngineSettings by remember { mutableStateOf(false) }
    var showMultiAgentStudio by remember { mutableStateOf(false) }
    var showAppSettings by remember { mutableStateOf(false) }
    var showAssetsSheet by remember { mutableStateOf(false) }
    var monitorExpanded by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    var followStream by remember { mutableStateOf(true) }

    val isAtBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            if (total == 0) {
                true
            } else {
                val lastVisible = info.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf true
                lastVisible.index >= total - 1 &&
                    (lastVisible.offset + lastVisible.size) <= info.viewportEndOffset + 72
            }
        }
    }

    val lastMsg = ui.messages.lastOrNull()
    val streamingLen = (lastMsg?.content?.length ?: 0) + (lastMsg?.thinking?.length ?: 0)
    val streamingProgress = if (ui.isGenerating) lastMsg?.liveProgress.orEmpty() else ""
    val isStreamingThinking = ui.isGenerating &&
        lastMsg?.isStreaming == true &&
        lastMsg.thinking.isNotEmpty() &&
        lastMsg.content.isEmpty()

    // Re-activa el seguimiento automático al iniciar una nueva generación.
    LaunchedEffect(ui.isGenerating) {
        if (ui.isGenerating) {
            followStream = true
        }
    }

    // Si el usuario hace scroll manual hacia arriba, suelta el seguimiento automático.
    LaunchedEffect(listState.isScrollInProgress, isAtBottom) {
        if (listState.isScrollInProgress && !isAtBottom) {
            followStream = false
        } else if (!listState.isScrollInProgress && isAtBottom) {
            followStream = true
        }
    }

    val bottomAnchorIndex = ui.messages.size

    LaunchedEffect(ui.messages.size) {
        if (ui.messages.isNotEmpty() && followStream && !listState.isScrollInProgress) {
            listState.scrollToItem(bottomAnchorIndex)
        }
    }
    LaunchedEffect(streamingLen) {
        if (ui.isGenerating && ui.messages.isNotEmpty() && followStream && !listState.isScrollInProgress) {
            listState.scrollToItem(bottomAnchorIndex)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppNavigationDrawer(
                ui = ui,
                onNewChat = {
                    vm.newChat()
                    scope.launch { drawerState.close() }
                },
                onPickModel = {
                    scope.launch { drawerState.close() }
                    onPickModel()
                },
                onOpenAssets = {
                    scope.launch { drawerState.close() }
                    showAssetsSheet = true
                },
                onOpenEngineSettings = {
                    scope.launch { drawerState.close() }
                    showEngineSettings = true
                },
                onOpenAppSettings = {
                    scope.launch { drawerState.close() }
                    showAppSettings = true
                },
                onOpenMultiAgentStudio = {
                    scope.launch { drawerState.close() }
                    showMultiAgentStudio = true
                },
                onIdleSleep = {
                    vm.idleSleep()
                    scope.launch { drawerState.close() }
                },
                onColdSleep = {
                    vm.coldSleep()
                    scope.launch { drawerState.close() }
                },
                onViewSavedChat = { chat ->
                    scope.launch { drawerState.close() }
                    vm.openSavedChatPreview(chat)
                },
                onDeleteSavedChat = { chat ->
                    vm.deleteSavedChat(chat)
                },
            )
        }
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(pal.bg),
            containerColor = pal.bg,
            topBar = {
                Column {
                    TopHeaderBar(
                        ui = ui,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenAssets = { showAssetsSheet = true },
                        onOpenEngineSettings = { showEngineSettings = true },
                    )
                    TelemetryStrip(
                        ui = ui,
                        expanded = monitorExpanded,
                        onToggleExpand = { monitorExpanded = !monitorExpanded },
                        onOpenMultiAgent = { showMultiAgentStudio = true },
                    )
                }
            },
            bottomBar = {
                InputDock(
                    value = input,
                    onValueChange = { input = it },
                    attachments = ui.pendingAttachments,
                    onRemoveAttachment = { vm.removeAttachment(it) },
                    onPickAttachment = onPickAttachment,
                    onVoiceClick = {
                        onVoiceInput { spoken ->
                            input = if (input.isBlank()) spoken else "$input $spoken"
                        }
                    },
                    isSpeaking = ui.isSpeaking,
                    onStopSpeaking = { vm.stopSpeaking() },
                    isGenerating = ui.isGenerating,
                    isThinking = isStreamingThinking,
                    streamingProgress = streamingProgress,
                    showFollowButton = ui.isGenerating && !followStream && ui.messages.isNotEmpty(),
                    onJumpToBottom = {
                        followStream = true
                        scope.launch {
                            if (ui.messages.isNotEmpty()) {
                                listState.animateScrollToItem(bottomAnchorIndex)
                            }
                        }
                    },
                    busyLoading = ui.isLoadingModel || ui.isPackingAsset,
                    onSend = {
                        val txt = input.trim()
                        if (txt.isNotEmpty() || ui.pendingAttachments.isNotEmpty()) {
                            followStream = true
                            vm.sendPrompt(txt)
                            input = ""
                        }
                    },
                    onStop = { vm.stopGeneration() },
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (ui.isLoadingModel || ui.isPackingAsset) {
                        ProgressCard(
                            title = if (ui.isPackingAsset) "Empaquetando Asset .pak (4KB)" else "Montando Asset Zero-Copy",
                            stage = if (ui.isPackingAsset) ui.packStage else ui.loadStage,
                            progress = if (ui.isPackingAsset) ui.packProgress else ui.loadProgress,
                            canCancel = ui.isLoadingModel,
                            onCancel = { vm.cancelLoadOrGeneration() },
                        )
                    }

                    if (ui.messages.isEmpty()) {
                        EmptyGalleryState(
                            ui = ui,
                            onPickModel = onPickModel,
                            onOpenAssets = { showAssetsSheet = true },
                            onOpenSavedChats = { showAppSettings = true },
                            onQuickPrompt = { prompt -> input = prompt },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            items(ui.messages, key = { it.id }) { msg ->
                                if (msg.shellCommand != null || msg.shellState != null) {
                                    LiveToolCard(
                                        msg = msg,
                                        onApprove = { allow -> vm.approveTool(msg.id, allow) },
                                        onStop = { vm.stopShell(msg.id) },
                                        onRerun = { cmd -> vm.rerunShell(msg.id, cmd) },
                                        onSendStdin = { txt -> vm.sendShellInput(msg.id, txt) },
                                    )
                                } else {
                                    EdgeGalleryMessageItem(
                                        msg = msg,
                                        canRetry = !ui.isGenerating && !ui.isLoadingModel,
                                        onSpeak = { vm.speakText(msg.content) },
                                        onRetry = { prompt -> vm.retryPrompt(prompt) },
                                    )
                                }
                            }
                            item(key = "stream_bottom_anchor") {
                                Spacer(Modifier.height(2.dp))
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !isAtBottom && ui.messages.isNotEmpty() && !ui.isGenerating,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 12.dp),
                ) {
                    SmallFloatingActionButton(
                        onClick = {
                            followStream = true
                            scope.launch {
                                if (ui.messages.isNotEmpty()) {
                                    listState.animateScrollToItem(bottomAnchorIndex)
                                }
                            }
                        },
                        shape = CircleShape,
                        containerColor = pal.card,
                        contentColor = pal.accent,
                    ) {
                        Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Ir al final")
                    }
                }
            }
        }
    }

    if (showEngineSettings) {
        ModalBottomSheet(
            onDismissRequest = { showEngineSettings = false },
            containerColor = pal.surface,
        ) {
            EngineSettingsSheet(
                ui = ui,
                onSelectPreset = { vm.selectPreset(it) },
                onSelectKvType = { vm.setKvType(it) },
                onSelectGpuProfile = { vm.setGpuProfile(it) },
                onChangeThreads = { vm.setThreadsOverride(it) },
                onToggleRepackTurbo = { vm.setRepackTurbo(it) },
                onUpdateSettings = { vm.updateSettings(it) },
                onResetEngine = { vm.resetEngineSettings() },
                onReloadModel = {
                    showEngineSettings = false
                    vm.reloadActiveModel()
                },
                onIdleSleep = { vm.idleSleep() },
                onColdSleep = { vm.coldSleep() },
                onClose = { showEngineSettings = false },
            )
        }
    }

    if (showMultiAgentStudio) {
        ModalBottomSheet(
            onDismissRequest = { showMultiAgentStudio = false },
            containerColor = pal.surface,
        ) {
            MultiAgentStudioSheet(
                ui = ui,
                onToggleMultiAgent = { enabled ->
                    vm.setAgentMode(if (enabled) AgentMode.MULTI_AGENT else AgentMode.SINGLE)
                },
                onUpdateRole = { id, fn -> vm.updateAgentRole(id, fn) },
                onResetRoles = { vm.resetAgentRoles() },
                onClose = { showMultiAgentStudio = false },
            )
        }
    }

    if (showAppSettings) {
        ModalBottomSheet(
            onDismissRequest = { showAppSettings = false },
            containerColor = pal.surface,
        ) {
            AppSettingsSheet(
                ui = ui,
                onSelectTheme = { vm.setThemeMode(it) },
                onToggleWeb = { vm.setWebEnabled(it) },
                onToggleShell = { vm.setShellEnabled(it) },
                onSelectApprovalPolicy = { vm.setToolApprovalPolicy(it) },
                onToggleAutoTts = { vm.setAutoTtsEnabled(it) },
                onRequestBatteryUnrestricted = onRequestBatteryUnrestricted,
                onViewSavedChat = { vm.openSavedChatPreview(it) },
                onDeleteSavedChat = { vm.deleteSavedChat(it) },
                onDeleteAllSavedChats = { vm.deleteAllSavedChats() },
                onClose = { showAppSettings = false },
            )
        }
    }

    if (showAssetsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAssetsSheet = false },
            containerColor = pal.surface,
        ) {
            AssetsSheet(
                ui = ui,
                onPickModel = {
                    showAssetsSheet = false
                    onPickModel()
                },
                onPickGgufToPack = {
                    showAssetsSheet = false
                    onPickGgufToPack()
                },
                onLoadPack = { pack ->
                    showAssetsSheet = false
                    vm.loadModelFromFile(pack.file)
                },
                onDeletePack = { vm.deleteAssetPack(it) },
                onClose = { showAssetsSheet = false },
            )
        }
    }

    ui.viewingSavedChat?.let { preview ->
        val activeKey = ui.activeModel?.displayName?.let { ChatRepository.keyForModel(it) }
        val isActive = activeKey != null && activeKey == preview.summary.modelKey
        SavedChatViewerDialog(
            preview = preview,
            isActiveModel = isActive,
            onDelete = { vm.deleteSavedChat(it) },
            onClose = { vm.closeSavedChatPreview() },
        )
    }
}

@Composable
private fun TelemetryStrip(
    ui: ChatUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenMultiAgent: () -> Unit,
) {
    val pal = LocalMatrixPalette.current
    val tel = ui.telemetry
    val modelMb = (ui.activeModel?.sizeBytes ?: 0L) / (1024L * 1024L)
    val accel = when {
        ui.activeModel == null -> "Sin modelo"
        ui.activeModel.gpuLayers > 0 -> "GPU ${ui.activeModel.gpuLayers}L"
        else -> "CPU ${tel.cpuCores}c"
    }
    val isMulti = ui.settings.agentMode == AgentMode.MULTI_AGENT

    val tempC = tel.cpuTempC
    val freqMhz = tel.maxCurFreqMhz
    val thermalTint = when {
        tempC != null && tempC >= 55f -> pal.error
        tempC != null && tempC >= 45f -> pal.amber
        else -> pal.muted
    }
    val thermalParts = buildList {
        if (tempC != null) add("%.1f°C".format(tempC))
        if (freqMhz != null) add("${freqMhz}MHz")
    }.joinToString(" · ")

    Surface(
        color = pal.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { onToggleExpand() }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (tempC != null && tempC >= 45f) thermalTint else pal.accent),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = buildString {
                            append("${tel.appAnonMb}MB anon · ${tel.sysAvailMb}/${tel.sysTotalMb}MB · $accel")
                            if (thermalParts.isNotEmpty()) append(" · $thermalParts")
                        },
                        color = thermalTint,
                        fontSize = 11.sp,
                        fontFamily = MatrixMonoFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onOpenMultiAgent() },
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isMulti) pal.accent.copy(alpha = 0.16f) else pal.card,
                        border = BorderStroke(1.dp, if (isMulti) pal.accent.copy(alpha = 0.7f) else pal.border),
                    ) {
                        val activeCount = ui.multiAgentRoles.count { it.enabled }
                        Text(
                            text = if (isMulti) "Multi ${activeCount}x" else "Individual",
                            color = if (isMulti) pal.accent else pal.muted,
                            fontSize = 10.sp,
                            fontFamily = MatrixMonoFont,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.card)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "MONITOR HARDWARE",
                            color = pal.accent,
                            fontSize = 10.5.sp,
                            fontFamily = MatrixMonoFont,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        )
                        if (thermalParts.isNotEmpty()) {
                            Text(
                                text = thermalParts,
                                color = thermalTint,
                                fontSize = 10.5.sp,
                                fontFamily = MatrixMonoFont,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TelemetryStatPill("RSS", "${tel.appRssMb} MB", pal.text, Modifier.weight(1f))
                        TelemetryStatPill("ANON", "${tel.appAnonMb} MB", pal.accent, Modifier.weight(1f))
                        TelemetryStatPill("CACHE", "${tel.appFileMb} MB", pal.text, Modifier.weight(1f))
                        TelemetryStatPill("SWAP", "${tel.appSwapMb} MB", if (tel.appSwapMb > 0L) pal.amber else pal.muted, Modifier.weight(1f))
                    }

                    if (modelMb > 0) {
                        val savedMb = (modelMb - tel.appAnonMb).coerceAtLeast(0L)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = pal.accent.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Modelo: $modelMb MB · Ahorro Anon Zero-Copy: ~$savedMb MB",
                                color = pal.accent,
                                fontSize = 11.sp,
                                fontFamily = MatrixMonoFont,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                    Text(
                        text = "${tel.androidVersion} · ${ui.topology}",
                        color = pal.muted,
                        fontSize = 10.5.sp,
                        fontFamily = MatrixMonoFont,
                    )
                    if (ui.activeModel != null && !ui.activeModel.isDirectAsset) {
                        Text(
                            text = "Tip: este modelo está montado vía SAF/FUSE. Usa 'Modelos → Crear .pak 4KB' para almacenamiento directo sin FUSE.",
                            color = pal.amber,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
            HorizontalDivider(color = pal.border.copy(alpha = 0.55f))
        }
    }
}

@Composable
private fun TelemetryStatPill(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val pal = LocalMatrixPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = pal.surface,
        border = BorderStroke(1.dp, pal.border.copy(alpha = 0.8f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = label,
                color = pal.muted,
                fontSize = 9.sp,
                fontFamily = MatrixMonoFont,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = value,
                color = valueColor,
                fontSize = 11.sp,
                fontFamily = MatrixMonoFont,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TopHeaderBar(
    ui: ChatUiState,
    onOpenDrawer: () -> Unit,
    onOpenAssets: () -> Unit,
    onOpenEngineSettings: () -> Unit,
) {
    val pal = LocalMatrixPalette.current
    val dotColor = when (ui.engineState) {
        EngineState.GENERATING -> pal.amber
        EngineState.READY_ACTIVE -> pal.accent
        EngineState.IDLE_SLEEPING -> pal.muted
        EngineState.COLD_UNLOADED -> pal.border
    }

    Surface(
        color = pal.bg,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onOpenDrawer) {
                Icon(Icons.Outlined.Menu, contentDescription = "Menú", tint = pal.text)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenAssets() }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(dotColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = ui.activeModel?.displayName ?: "MatrixSinergy",
                        color = pal.text,
                        fontFamily = MatrixDisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        letterSpacing = (-0.2).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = ui.statusBanner,
                    color = pal.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 21.dp),
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenAssets() },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (ui.activeModel != null) pal.accent.copy(alpha = 0.12f) else pal.card,
                    border = BorderStroke(1.dp, if (ui.activeModel != null) pal.accent.copy(alpha = 0.45f) else pal.border),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = pal.accent,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Modelos", color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            IconButton(onClick = onOpenEngineSettings) {
                Icon(Icons.Outlined.Tune, contentDescription = "Ajustes del motor", tint = pal.text)
            }
        }
    }
}

@Composable
private fun AppNavigationDrawer(
    ui: ChatUiState,
    onNewChat: () -> Unit,
    onPickModel: () -> Unit,
    onOpenAssets: () -> Unit,
    onOpenEngineSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenMultiAgentStudio: () -> Unit,
    onIdleSleep: () -> Unit,
    onColdSleep: () -> Unit,
    onViewSavedChat: (SavedChatSummary) -> Unit,
    onDeleteSavedChat: (SavedChatSummary) -> Unit,
) {
    val pal = LocalMatrixPalette.current
    val activeKey = ui.activeModel?.displayName?.let { ChatRepository.keyForModel(it) }
    var pendingDeleteChat by remember { mutableStateOf<SavedChatSummary?>(null) }

    val itemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = pal.accent.copy(alpha = 0.14f),
        selectedTextColor = pal.accent,
        selectedIconColor = pal.accent,
        unselectedContainerColor = Color.Transparent,
        unselectedTextColor = pal.text,
        unselectedIconColor = pal.accent,
    )

    ModalDrawerSheet(
        drawerContainerColor = pal.surface,
        drawerContentColor = pal.text,
        modifier = Modifier.widthIn(max = 316.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = pal.card,
                border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(pal.accent.copy(alpha = 0.16f))
                                .border(1.dp, pal.accent.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = pal.accent, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "MatrixSinergy",
                            color = pal.text,
                            fontFamily = MatrixDisplayFont,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            modifier = Modifier.weight(1f),
                        )
                        BadgePill(
                            text = if (ui.activeModel != null) "ACTIVO" else "LIBRE",
                            color = if (ui.activeModel != null) pal.accent else pal.muted,
                        )
                    }
                    Text(
                        text = "Asset Zero-Copy · KV ${ui.settings.kvType} · ctx ${ui.settings.nCtx}",
                        color = pal.accent,
                        fontFamily = MatrixMonoFont,
                        fontSize = 10.5.sp,
                    )
                    Text(
                        text = "RAM ${ui.telemetry.appAnonMb} MB anon · ${ui.telemetry.sysAvailMb}/${ui.telemetry.sysTotalMb} MB libre",
                        color = pal.muted,
                        fontFamily = MatrixMonoFont,
                        fontSize = 10.5.sp,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            NavigationDrawerItem(
                label = { Text("Nuevo chat") },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                selected = false,
                onClick = onNewChat,
                colors = itemColors,
                modifier = Modifier.testTag("drawer_new_chat"),
            )
            NavigationDrawerItem(
                label = {
                    val active = ui.settings.agentMode == AgentMode.MULTI_AGENT
                    Text(if (active) "Estudio Multi-Agente (Activo)" else "Estudio Multi-Agente")
                },
                icon = { Icon(Icons.Outlined.Groups, contentDescription = null) },
                selected = ui.settings.agentMode == AgentMode.MULTI_AGENT,
                onClick = onOpenMultiAgentStudio,
                colors = itemColors,
                modifier = Modifier.testTag("drawer_multi_agent"),
            )
            NavigationDrawerItem(
                label = { Text("Abrir modelo (.pak / .gguf)") },
                icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                selected = false,
                onClick = onPickModel,
                colors = itemColors,
                modifier = Modifier.testTag("drawer_pick_model"),
            )
            NavigationDrawerItem(
                label = { Text("Biblioteca Asset Packs (${ui.assetPacks.size})") },
                icon = { Icon(Icons.Outlined.Inventory2, contentDescription = null) },
                selected = false,
                onClick = onOpenAssets,
                colors = itemColors,
                modifier = Modifier.testTag("drawer_assets"),
            )
            NavigationDrawerItem(
                label = { Text("Ajustes del Motor Asset") },
                icon = { Icon(Icons.Outlined.Memory, contentDescription = null) },
                selected = false,
                onClick = onOpenEngineSettings,
                colors = itemColors,
                modifier = Modifier.testTag("drawer_engine_settings"),
            )
            NavigationDrawerItem(
                label = { Text("Ajustes de Usuario y Chats") },
                icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                selected = false,
                onClick = onOpenAppSettings,
                colors = itemColors,
                modifier = Modifier.testTag("drawer_app_settings"),
            )

            if (ui.activeModel != null) {
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = pal.border)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "ENERGÍA DEL MODELO",
                    color = pal.muted,
                    fontFamily = MatrixMonoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onIdleSleep,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, pal.borderStrong),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.Bedtime, contentDescription = null, tint = pal.amber, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reposo N1", color = pal.text, fontSize = 11.5.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onColdSleep,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, pal.error.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.PowerSettingsNew, contentDescription = null, tint = pal.error, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Descargar", color = pal.error, fontSize = 11.5.sp, maxLines = 1)
                    }
                }
            }

            if (ui.savedChats.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = pal.border)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "CHATS GUARDADOS (${ui.savedChats.size})",
                        color = pal.muted,
                        fontFamily = MatrixMonoFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    )
                    TextButton(onClick = onOpenAppSettings) {
                        Text("Gestionar", color = pal.accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ui.savedChats.take(10).forEach { chat ->
                        val isActive = activeKey != null && activeKey == chat.modelKey
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = pal.card,
                            border = BorderStroke(1.dp, if (isActive) pal.accent.copy(alpha = 0.5f) else pal.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onViewSavedChat(chat) }
                                .testTag("drawer_saved_chat_${chat.modelKey}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chat.modelName,
                                        color = if (isActive) pal.accent else pal.text,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${chat.messageCount} msgs · ${formatBytesCompact(chat.sizeBytes)}",
                                        color = pal.muted,
                                        fontFamily = MatrixMonoFont,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDeleteChat = chat },
                                    modifier = Modifier.testTag("drawer_delete_chat_${chat.modelKey}"),
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Eliminar chat de ${chat.modelName}",
                                        tint = pal.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteChat?.let { chat ->
        val isActive = activeKey != null && activeKey == chat.modelKey
        AlertDialog(
            onDismissRequest = { pendingDeleteChat = null },
            containerColor = pal.surface,
            title = { Text("Eliminar chat guardado", color = pal.text, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = buildString {
                        append("¿Eliminar el chat guardado de \"${chat.modelName}\" (${chat.messageCount} mensajes)?")
                        if (isActive) append("\n\nTambién se limpiará el chat activo en pantalla.")
                    },
                    color = pal.muted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSavedChat(chat)
                        pendingDeleteChat = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = pal.error),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Eliminar", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteChat = null }) {
                    Text("Cancelar", color = pal.text)
                }
            },
        )
    }
}

@Composable
private fun EdgeGalleryMessageItem(
    msg: ChatMessage,
    canRetry: Boolean,
    onSpeak: () -> Unit,
    onRetry: (String) -> Unit,
) {
    val pal = LocalMatrixPalette.current
    val clipboard = LocalClipboardManager.current

    if (msg.isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (canRetry && !msg.retryPrompt.isNullOrBlank()) {
                IconButton(onClick = { onRetry(msg.retryPrompt) }) {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = "Reintentar prompt",
                        tint = pal.muted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                color = pal.userBubble,
                border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.28f)),
                modifier = Modifier.widthIn(max = 310.dp),
            ) {
                Text(
                    text = msg.content,
                    color = pal.text,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    } else {
        var thinkExpanded by remember(msg.id) { mutableStateOf(false) }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = pal.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = msg.agentRole,
                        color = pal.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (msg.isStreaming && msg.liveProgress.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = pal.amber.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, pal.amber.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = msg.liveProgress,
                                color = pal.amber,
                                fontSize = 10.5.sp,
                                fontFamily = MatrixMonoFont,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                if (!msg.isStreaming && msg.content.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onSpeak) {
                            Icon(
                                Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = "Leer en voz alta",
                                tint = pal.muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { clipboard.setText(AnnotatedString(msg.content)) }) {
                            Icon(
                                Icons.Outlined.ContentCopy,
                                contentDescription = "Copiar respuesta",
                                tint = pal.muted,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }

            if (msg.thinking.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = pal.card,
                    border = BorderStroke(1.dp, pal.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { thinkExpanded = !thinkExpanded },
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.Psychology,
                                    contentDescription = null,
                                    tint = pal.amber,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (msg.isStreaming && msg.content.isEmpty()) "Razonando en vivo..." else "Proceso de razonamiento",
                                    color = pal.amber,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            Icon(
                                if (thinkExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = pal.muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (thinkExpanded || (msg.isStreaming && msg.content.isEmpty())) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = msg.thinking,
                                color = pal.muted,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                            )
                        }
                    }
                }
            }

            if (msg.content.isNotEmpty()) {
                MarkdownText(markdown = msg.content, isStreaming = msg.isStreaming)
            } else if (msg.isStreaming && msg.thinking.isEmpty()) {
                Text(
                    text = msg.liveProgress.ifEmpty { "Preparando tokens..." },
                    color = pal.muted,
                    fontSize = 13.sp,
                    fontFamily = MatrixMonoFont,
                )
            }

            if (msg.failed && canRetry && !msg.retryPrompt.isNullOrBlank()) {
                OutlinedButton(
                    onClick = { onRetry(msg.retryPrompt) },
                    border = BorderStroke(1.dp, pal.accent),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = pal.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Reintentar prompt", color = pal.accent, fontSize = 12.sp)
                }
            }

            if (msg.stats.isNotEmpty()) {
                Text(
                    text = msg.stats,
                    color = pal.muted,
                    fontSize = 11.sp,
                    fontFamily = MatrixMonoFont,
                )
            }
        }
    }
}

@Composable
private fun EmptyGalleryState(
    ui: ChatUiState,
    onPickModel: () -> Unit,
    onOpenAssets: () -> Unit,
    onOpenSavedChats: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = LocalMatrixPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(116.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            pal.accent.copy(alpha = if (pal.isLight) 0.20f else 0.24f),
                            pal.accent.copy(alpha = 0.04f),
                            Color.Transparent,
                        )
                    ),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = pal.card,
                border = BorderStroke(1.2.dp, pal.accent.copy(alpha = 0.55f)),
                tonalElevation = 2.dp,
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (ui.activeModel != null) Icons.Outlined.Memory else Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = pal.accent,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = pal.accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.35f)),
        ) {
            Text(
                text = if (ui.activeModel != null) "MODELO MONTADO" else "ASSET ZERO-COPY",
                color = pal.accent,
                fontSize = 10.sp,
                fontFamily = MatrixMonoFont,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = if (ui.activeModel != null) ui.activeModel.displayName else "MatrixSinergy",
            color = pal.text,
            fontFamily = MatrixDisplayFont,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (ui.activeModel != null) {
                "${if (ui.activeModel.gpuLayers > 0) "GPU ${ui.activeModel.gpuLayers}L" else "CPU ARM64"} · ctx ${ui.activeModel.nCtx} · Shell y Web autónomos en segundo plano."
            } else {
                "Ejecuta modelos locales .pak (4KB) o .gguf con streaming directo y mínimo consumo de RAM."
            },
            color = pal.muted,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 340.dp),
        )

        if (ui.gpuCrashReverted) {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = pal.amber.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, pal.amber.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = "Protección GPU: el driver Vulkan falló en el último intento y se revirtió automáticamente a CPU.",
                    color = pal.amber,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        if (ui.activeModel == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                listOf("mmap 4KB", "KV ${ui.settings.kvType}", "big.LITTLE").forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = pal.surface,
                        border = BorderStroke(1.dp, pal.border),
                    ) {
                        Text(
                            text = tag,
                            color = pal.muted,
                            fontSize = 10.5.sp,
                            fontFamily = MatrixMonoFont,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onPickModel,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = pal.accentStrong,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Abrir modelo", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                }
                OutlinedButton(
                    onClick = onOpenAssets,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    border = BorderStroke(1.dp, pal.borderStrong),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = pal.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Asset Packs", color = pal.text, fontSize = 13.5.sp)
                }
            }
            if (ui.savedChats.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenSavedChats,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp)
                        .heightIn(min = 48.dp)
                        .testTag("empty_state_saved_chats_button"),
                    border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Outlined.Forum, contentDescription = null, tint = pal.accent, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Ver o borrar chats guardados (${ui.savedChats.size})",
                        color = pal.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        } else {
            val suggestions = listOf(
                Triple(Icons.Outlined.Terminal, "Diagnóstico Android", "Revisa el sistema de este Android usando la terminal y dime arquitectura y memoria libre"),
                Triple(Icons.Outlined.Language, "Resumen Web", "Busca en internet las últimas novedades sobre modelos GGUF y resúmelas"),
                Triple(Icons.Outlined.Code, "Script Python", "Diseña un script Python rápido y verifícalo paso a paso"),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                suggestions.forEach { (icon, title, promptText) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = pal.card,
                        border = BorderStroke(1.dp, pal.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onQuickPrompt(promptText) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pal.accent.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(icon, contentDescription = null, tint = pal.accent, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, color = pal.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = promptText,
                                    color = pal.muted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = pal.muted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InputDock(
    value: String,
    onValueChange: (String) -> Unit,
    attachments: List<AttachmentItem>,
    onRemoveAttachment: (String) -> Unit,
    onPickAttachment: () -> Unit,
    onVoiceClick: () -> Unit,
    isSpeaking: Boolean,
    onStopSpeaking: () -> Unit,
    isGenerating: Boolean,
    isThinking: Boolean,
    streamingProgress: String,
    showFollowButton: Boolean,
    onJumpToBottom: () -> Unit,
    busyLoading: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    val pal = LocalMatrixPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(pal.bg),
    ) {
        HorizontalDivider(thickness = 1.dp, color = pal.border.copy(alpha = 0.7f))

        AnimatedVisibility(
            visible = isGenerating,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            val statusColor = if (isThinking) pal.amber else pal.accent
            val statusLabel = if (isThinking) "Razonando en vivo..." else "Generando..."
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.surface.copy(alpha = 0.96f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    if (streamingProgress.isNotEmpty()) {
                        Text(
                            text = streamingProgress,
                            color = pal.muted,
                            fontSize = 11.sp,
                            fontFamily = MatrixMonoFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    if (showFollowButton) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onJumpToBottom() },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = "Seguir avance",
                                    tint = statusColor,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Seguir",
                                    color = statusColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = statusColor,
                    trackColor = statusColor.copy(alpha = 0.16f),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
        if (isSpeaking) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = pal.accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, pal.accent),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onStopSpeaking() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Stop, contentDescription = null, tint = pal.accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Detener voz", color = pal.accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (attachments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                attachments.forEach { a ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = pal.card,
                        border = BorderStroke(1.dp, pal.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = a.displayName,
                                color = pal.text,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 150.dp),
                            )
                            IconButton(onClick = { onRemoveAttachment(a.id) }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Quitar", tint = pal.muted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = pal.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, pal.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                IconButton(
                    onClick = onPickAttachment,
                    enabled = !busyLoading && !isGenerating,
                ) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = "Adjuntar archivo o media", tint = pal.muted, modifier = Modifier.size(20.dp))
                }

                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            "Pide algo al modelo...",
                            color = pal.muted,
                            fontSize = 14.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = pal.text,
                        unfocusedTextColor = pal.text,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        cursorColor = pal.accent,
                    ),
                )

                IconButton(
                    onClick = onVoiceClick,
                    enabled = !busyLoading && !isGenerating,
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = "Dictar por voz", tint = pal.muted, modifier = Modifier.size(20.dp))
                }

                if (isGenerating) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onStop() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = pal.error,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Stop, contentDescription = "Detener", tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                } else {
                    val canSend = !busyLoading && (value.isNotBlank() || attachments.isNotEmpty())
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(enabled = canSend) { onSend() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (canSend) pal.accentStrong else pal.card,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Send,
                                    contentDescription = "Enviar",
                                    tint = if (canSend) Color.White else pal.muted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ProgressCard(
    title: String,
    stage: String,
    progress: Float,
    canCancel: Boolean,
    onCancel: () -> Unit,
) {
    val pal = LocalMatrixPalette.current
    val pct = (progress.coerceIn(0f, 1f) * 100f).roundToInt()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = pal.card,
        border = BorderStroke(1.dp, pal.border),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    color = pal.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$pct%",
                    color = pal.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = MatrixMonoFont,
                )
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = pal.accent,
                trackColor = pal.border,
            )
            Text(
                text = stage.ifEmpty { "Procesando..." },
                color = pal.muted,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (canCancel) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, pal.error),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Cancelar carga", color = pal.error, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

