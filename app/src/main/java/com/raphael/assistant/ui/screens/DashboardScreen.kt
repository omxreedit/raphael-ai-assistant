package com.raphael.assistant.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raphael.assistant.data.model.*
import com.raphael.assistant.ui.RaphaelViewModel
import com.raphael.assistant.ui.UiState
import com.raphael.assistant.ui.components.*
import com.raphael.assistant.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(vm: RaphaelViewModel) {
    val state by vm.state.collectAsState()
    val ctx = LocalContext.current
    var input by remember { mutableStateOf("") }
    var newTask by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(0) } // 0 chat, 1 tasks, 2 files, 3 research
    val listState = rememberLazyListState()

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) input = if (input.isBlank()) spoken else "$input $spoken"
        }
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to RAPHAEL")
            }
            speechLauncher.launch(intent)
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.setWorkspace(uri)
    }

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.content) {
        if (state.messages.isNotEmpty()) listState.animateScrollToItem(state.messages.lastIndex.coerceAtLeast(0))
    }

    state.lastError?.let { err ->
        LaunchedEffect(err) {
            // snackbar handled below via simple banner state; auto-consume after showing
        }
    }

    Box(Modifier.fillMaxSize()) {
        CosmicBackground(Modifier.fillMaxSize())

        Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // LEFT: Core + status
            Panel(
                modifier = Modifier.weight(0.28f).fillMaxHeight(),
                title = "RAPHAEL",
                subtitle = "Advanced AI Assistant"
            ) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(8.dp))
                    RaphaelCore(
                        size = 210.dp,
                        active = state.isSending || state.isSearching,
                        listening = false,
                        status = state.status
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(state.status, if (state.status == "ERROR") RaphaelDanger else RaphaelGold)
                        val provider = vm.activeProvider()
                        StatusPill(provider?.name?.take(14) ?: "NO PROVIDER", RaphaelTextMuted)
                    }
                    Spacer(Modifier.height(14.dp))
                    DividerLine()
                    Spacer(Modifier.height(10.dp))
                    InfoRow("Model", vm.activeProvider()?.model ?: "—")
                    InfoRow("Workspace", if (state.workspaceUri == null) "Not selected" else "Connected")
                    InfoRow("Safe mode", if (state.safeMode) "On" else "Off")
                    InfoRow("API key", vm.activeProvider()?.let { if (vm.hasApiKey(it.apiKeyAlias)) "Configured" else "Missing" } ?: "—")
                    Spacer(Modifier.weight(1f))
                    if (state.lastError != null) {
                        Text(state.lastError!!, color = RaphaelDanger, fontSize = 11.sp, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        GhostButton(onClick = { vm.consumeError() }, text = "Dismiss", modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        "Ask. Research. Build. Organize.",
                        color = RaphaelTextMuted,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp
                    )
                }
            }

            // CENTER: Chat / main
            Panel(
                modifier = Modifier.weight(0.44f).fillMaxHeight(),
                title = when (tab) { 0 -> "Command Center"; 1 -> "Tasks"; 2 -> "Files"; else -> "Research" },
                subtitle = when (tab) {
                    0 -> "Chat with RAPHAEL"
                    1 -> "Plan and track work"
                    2 -> "Workspace files (SAF)"
                    else -> "Web research & analysis"
                },
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TabChip("Chat", tab == 0) { tab = 0 }
                        TabChip("Tasks", tab == 1) { tab = 1 }
                        TabChip("Files", tab == 2) { tab = 2 }
                        TabChip("Research", tab == 3) { tab = 3 }
                    }
                }
            ) {
                when (tab) {
                    0 -> ChatPanel(state, vm, input, { input = it }, listState,
                        onSend = { vm.sendMessage(input); input = "" },
                        onMic = { micPermission.launch(Manifest.permission.RECORD_AUDIO) },
                        onStop = { vm.stopStreaming() },
                        onClear = { vm.clearChat() }
                    )
                    1 -> TasksPanel(state, vm, newTask, { newTask = it }) { vm.addTask(newTask); newTask = "" }
                    2 -> FilesPanel(state, vm, onPickFolder = { folderPicker.launch(null) })
                    3 -> ResearchPanel(state, vm)
                }
            }

            // RIGHT: Activity + quick actions
            Panel(
                modifier = Modifier.weight(0.28f).fillMaxHeight(),
                title = "Activity Monitor",
                subtitle = "What RAPHAEL is doing"
            ) {
                QuickActionsRow(onNewTask = { tab = 1 }, onFiles = { tab = 2 }, onResearch = { tab = 3 })
                Spacer(Modifier.height(10.dp))
                DividerLine()
                Spacer(Modifier.height(10.dp))
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.activity, key = { it.id }) { ev ->
                        ActivityRow(ev)
                    }
                    if (state.activity.isEmpty()) {
                        item { Text("No activity yet.", color = RaphaelTextMuted, fontSize = 12.sp) }
                    }
                }
            }
        }

        // Pending action dialog
        state.pendingAction?.let { action ->
            AlertDialog(
                onDismissRequest = { vm.dismissPendingAction() },
                containerColor = RaphaelSurface,
                title = { Text(action.title, color = if (action.destructive) RaphaelDanger else RaphaelGold) },
                text = { Text(action.description, color = RaphaelText) },
                confirmButton = { GoldButton(onClick = { vm.confirmPendingAction() }, text = action.confirmLabel) },
                dismissButton = { GhostButton(onClick = { vm.dismissPendingAction() }, text = "Cancel") }
            )
        }
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) RaphaelGold.copy(alpha = 0.18f) else Color.Transparent)
            .border(1.dp, if (selected) RaphaelGold else RaphaelBorder, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) { Text(label, color = if (selected) RaphaelGold else RaphaelTextMuted, fontSize = 11.sp) }
}

@Composable
private fun DividerLine() = Box(Modifier.fillMaxWidth().height(1.dp).background(RaphaelBorder))

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = RaphaelTextMuted, fontSize = 12.sp)
        Text(value, color = RaphaelText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickActionsRow(onNewTask: () -> Unit, onFiles: () -> Unit, onResearch: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GhostButton(onClick = onNewTask, text = "Task", modifier = Modifier.weight(1f))
        GhostButton(onClick = onFiles, text = "Files", modifier = Modifier.weight(1f))
        GhostButton(onClick = onResearch, text = "Research", modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ChatPanel(
    state: UiState,
    vm: RaphaelViewModel,
    input: String,
    onInput: (String) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onSend: () -> Unit,
    onMic: () -> Unit,
    onStop: () -> Unit,
    onClear: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.messages.isEmpty()) {
                item {
                    Box(Modifier.fillParentMaxHeight(0.8f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("How can I help?", color = RaphaelGold, style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(8.dp))
                            Text("Ask a question, plan a project, analyze a file, or research a topic.", color = RaphaelTextMuted, fontSize = 13.sp)
                        }
                    }
                }
            }
            items(state.messages, key = { it.id }) { msg ->
                MessageBubble(msg)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = onInput,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message RAPHAEL...", color = RaphaelTextMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RaphaelGold,
                    unfocusedBorderColor = RaphaelBorderStrong,
                    focusedTextColor = RaphaelText,
                    unfocusedTextColor = RaphaelText,
                    cursorColor = RaphaelGold,
                    focusedContainerColor = RaphaelBlackSoft,
                    unfocusedContainerColor = RaphaelBlackSoft
                ),
                shape = RoundedCornerShape(14.dp),
                maxLines = 4
            )
            IconButton(onClick = onMic, modifier = Modifier.size(44.dp).background(RaphaelSurfaceAlt, RoundedCornerShape(12.dp)).border(1.dp, RaphaelBorder, RoundedCornerShape(12.dp))) {
                Icon(Icons.Default.Mic, contentDescription = "Voice", tint = RaphaelGold)
            }
            if (state.isSending) {
                IconButton(onClick = onStop, modifier = Modifier.size(44.dp).background(RaphaelDanger.copy(alpha = 0.15f), RoundedCornerShape(12.dp))) {
                    Icon(Icons.Default.Stop, contentDescription = "Stop", tint = RaphaelDanger)
                }
            } else {
                IconButton(onClick = onSend, modifier = Modifier.size(44.dp).background(RaphaelGold, RoundedCornerShape(12.dp))) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.Black)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Model: ${vm.activeProvider()?.model ?: "not configured"}", color = RaphaelTextMuted, fontSize = 10.sp)
            Text("Clear", color = RaphaelTextMuted, fontSize = 10.sp, modifier = Modifier.clickable { onClear() })
        }
    }
}

@Composable
private fun MessageBubble(msg: ChatMessage) {
    val isUser = msg.role == Role.USER
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
        Box(
            Modifier
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    when {
                        msg.isError -> RaphaelDanger.copy(alpha = 0.12f)
                        isUser -> RaphaelGold.copy(alpha = 0.16f)
                        else -> RaphaelBlackSoft.copy(alpha = 0.9f)
                    }
                )
                .border(1.dp, if (isUser) RaphaelGold.copy(alpha = 0.35f) else RaphaelBorder, RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Column {
                Text(
                    if (isUser) "YOU" else "RAPHAEL",
                    color = if (isUser) RaphaelGold else RaphaelTextMuted,
                    fontSize = 9.sp,
                    letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    msg.content.ifBlank { if (msg.isStreaming) "…" else "" },
                    color = if (msg.isError) RaphaelDanger else RaphaelText,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun TasksPanel(state: UiState, vm: RaphaelViewModel, newTask: String, onNewTask: (String) -> Unit, onAdd: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTask, onValueChange = onNewTask, modifier = Modifier.weight(1f),
                placeholder = { Text("New task...", color = RaphaelTextMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RaphaelGold, unfocusedBorderColor = RaphaelBorderStrong,
                    focusedTextColor = RaphaelText, unfocusedTextColor = RaphaelText, cursorColor = RaphaelGold,
                    focusedContainerColor = RaphaelBlackSoft, unfocusedContainerColor = RaphaelBlackSoft
                ), shape = RoundedCornerShape(12.dp)
            )
            GoldButton(onClick = onAdd, text = "Add")
            GhostButton(onClick = { vm.clearDoneTasks() }, text = "Clear done")
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.tasks, key = { it.id }) { task ->
                TaskRow(task, vm)
            }
            if (state.tasks.isEmpty()) {
                item { Text("No tasks yet. Add one to get organized.", color = RaphaelTextMuted, fontSize = 13.sp) }
            }
        }
    }
}

@Composable
private fun TaskRow(task: TaskItem, vm: RaphaelViewModel) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(RaphaelBlackSoft.copy(alpha = 0.7f))
            .border(1.dp, RaphaelBorder, RoundedCornerShape(12.dp)).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = task.status == TaskStatus.DONE,
            onCheckedChange = { checked -> vm.setTaskStatus(task, if (checked) TaskStatus.DONE else TaskStatus.TODO) },
            colors = CheckboxDefaults.colors(checkedColor = RaphaelGold, uncheckedColor = RaphaelGoldMuted, checkmarkColor = Color.Black)
        )
        Column(Modifier.weight(1f)) {
            Text(task.title, color = if (task.status == TaskStatus.DONE) RaphaelTextMuted else RaphaelText, fontSize = 14.sp)
            Text(task.status.name, color = when (task.status) { TaskStatus.DONE -> RaphaelSuccess; TaskStatus.IN_PROGRESS -> RaphaelGold; else -> RaphaelTextMuted }, fontSize = 10.sp)
        }
        if (task.status != TaskStatus.IN_PROGRESS && task.status != TaskStatus.DONE) {
            TextButton(onClick = { vm.setTaskStatus(task, TaskStatus.IN_PROGRESS) }) { Text("Start", color = RaphaelGold, fontSize = 11.sp) }
        }
        IconButton(onClick = { vm.deleteTask(task) }) { Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RaphaelTextMuted) }
    }
}

@Composable
private fun FilesPanel(state: UiState, vm: RaphaelViewModel, onPickFolder: () -> Unit) {
    var newFileName by remember { mutableStateOf("note.txt") }
    Column(Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GoldButton(onClick = onPickFolder, text = if (state.workspaceUri == null) "Select workspace folder" else "Change folder")
            GhostButton(onClick = { vm.refreshFiles() }, text = "Refresh")
            Spacer(Modifier.weight(1f))
            OutlinedTextField(
                value = newFileName, onValueChange = { newFileName = it }, modifier = Modifier.width(140.dp),
                singleLine = true, label = { Text("New file", color = RaphaelTextMuted) },
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RaphaelGold, unfocusedBorderColor = RaphaelBorderStrong, focusedTextColor = RaphaelText, unfocusedTextColor = RaphaelText, cursorColor = RaphaelGold, focusedContainerColor = RaphaelBlackSoft, unfocusedContainerColor = RaphaelBlackSoft)
            )
            GhostButton(onClick = { vm.createFile(newFileName, "") }, text = "Create")
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // file list
            Column(Modifier.weight(0.38f).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(RaphaelBlackSoft.copy(alpha = 0.5f)).border(1.dp, RaphaelBorder, RoundedCornerShape(12.dp)).padding(8.dp)) {
                Text("WORKSPACE", color = RaphaelTextMuted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(6.dp))
                if (state.workspaceUri == null) {
                    Text("No folder selected. RAPHAEL uses SAF so it only accesses folders you pick.", color = RaphaelTextMuted, fontSize = 12.sp)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(state.workspaceFiles, key = { it.uri }) { f ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                    .background(if (state.selectedFile?.uri == f.uri) RaphaelGold.copy(alpha = 0.12f) else Color.Transparent)
                                    .clickable { if (!f.isDirectory) vm.openFile(f) }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(if (f.isDirectory) Icons.Default.Folder else Icons.Default.Description, contentDescription = null, tint = if (f.isDirectory) RaphaelGold else RaphaelTextMuted, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(f.name, color = RaphaelText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (!f.isDirectory) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RaphaelTextMuted, modifier = Modifier.size(14.dp).clickable { vm.requestDeleteFile(f) })
                                }
                            }
                        }
                        if (state.workspaceFiles.isEmpty()) item { Text("Folder is empty or inaccessible.", color = RaphaelTextMuted, fontSize = 12.sp) }
                    }
                }
            }
            // editor
            Column(Modifier.weight(0.62f).fillMaxHeight()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(state.selectedFile?.name ?: "No file open", color = RaphaelGold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    if (state.selectedFile != null) {
                        GhostButton(onClick = { vm.requestSaveFile() }, text = "Save (review)")
                        Spacer(Modifier.width(6.dp))
                        GhostButton(onClick = {
                            vm.sendMessage("Analyze this file named '${state.selectedFile?.name}':\n\n" + state.editorContent.take(12000))
                        }, text = "Analyze with AI")
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = state.editorContent,
                    onValueChange = { vm.updateEditorContent(it) },
                    modifier = Modifier.fillMaxSize(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RaphaelBorderStrong, unfocusedBorderColor = RaphaelBorder,
                        focusedTextColor = RaphaelText, unfocusedTextColor = RaphaelText, cursorColor = RaphaelGold,
                        focusedContainerColor = RaphaelBlackSoft, unfocusedContainerColor = RaphaelBlackSoft
                    ),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp),
                    placeholder = { Text("Select a file to view/edit. Changes require confirmation before saving.", color = RaphaelTextMuted) }
                )
            }
        }
    }
}

@Composable
private fun ResearchPanel(state: UiState, vm: RaphaelViewModel) {
    var query by remember { mutableStateOf("") }
    var command by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Text("Web research (keyless DuckDuckGo instant answers). Results are treated as untrusted data.", color = RaphaelTextMuted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.weight(1f),
                placeholder = { Text("Research topic...", color = RaphaelTextMuted) }, singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RaphaelGold, unfocusedBorderColor = RaphaelBorderStrong,
                    focusedTextColor = RaphaelText, unfocusedTextColor = RaphaelText, cursorColor = RaphaelGold,
                    focusedContainerColor = RaphaelBlackSoft, unfocusedContainerColor = RaphaelBlackSoft
                ), shape = RoundedCornerShape(12.dp)
            )
            GoldButton(onClick = { vm.searchWeb(query) }, text = if (state.isSearching) "Searching..." else "Search", enabled = !state.isSearching)
            GhostButton(onClick = { vm.summarizeResearchWithAi(query) }, text = "Summarize with AI")
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.searchResults) { r ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(RaphaelBlackSoft.copy(alpha = 0.7f))
                        .border(1.dp, RaphaelBorder, RoundedCornerShape(12.dp)).padding(10.dp)
                ) {
                    Text(r.title, color = RaphaelGold, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(2.dp))
                    Text(r.url, color = RaphaelTextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(r.snippet, color = RaphaelText, fontSize = 12.sp)
                }
            }
            if (state.searchResults.isEmpty()) {
                item { Text("No results yet. Try a query like \"Jetpack Compose Room best practices\".", color = RaphaelTextMuted, fontSize = 12.sp) }
            }
        }
        Spacer(Modifier.height(10.dp))
        DividerLine()
        Spacer(Modifier.height(8.dp))
        Text("Terminal (sandboxed, reviewed)", color = RaphaelGold, fontSize = 13.sp)
        Text("Commands run in the app sandbox after your confirmation. Safe Mode blocks destructive commands.", color = RaphaelTextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = command, onValueChange = { command = it }, modifier = Modifier.weight(1f),
                placeholder = { Text("e.g. ls -la", color = RaphaelTextMuted) }, singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RaphaelGold, unfocusedBorderColor = RaphaelBorderStrong,
                    focusedTextColor = RaphaelText, unfocusedTextColor = RaphaelText, cursorColor = RaphaelGold,
                    focusedContainerColor = RaphaelBlackSoft, unfocusedContainerColor = RaphaelBlackSoft
                ), shape = RoundedCornerShape(12.dp)
            )
            GhostButton(onClick = { vm.proposeCommand(command, "User requested from Research/Tools panel") }, text = "Review")
            if (state.pendingCommand != null) GoldButton(onClick = { vm.requestRunPendingCommand() }, text = "Run (confirm)")
        }
        state.pendingCommand?.let { p ->
            Spacer(Modifier.height(6.dp))
            Text("Pending: ${p.command}", color = RaphaelText, fontSize = 11.sp)
            val a = state.commandAssessment
            if (a != null) Text("Risk: ${a.risk} ${if (a.destructive) "(destructive)" else ""}", color = if (a.risk.name == "HIGH") RaphaelDanger else RaphaelGold, fontSize = 11.sp)
        }
        if (state.commandOutput.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().heightIn(max = 120.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF0A0A0A)).border(1.dp, RaphaelBorder, RoundedCornerShape(10.dp)).padding(8.dp).verticalScroll(rememberScrollState())) {
                Text(state.commandOutput, color = RaphaelText, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun ActivityRow(ev: ActivityEvent) {
    val color = when (ev.kind) {
        ActivityKind.ERROR -> RaphaelDanger
        ActivityKind.WARNING -> Color(0xFFE0A04A)
        ActivityKind.NETWORK -> Color(0xFF7BC7D4)
        ActivityKind.FILE -> Color(0xFFB7A7E6)
        ActivityKind.AI -> RaphaelGold
        ActivityKind.ACTION -> RaphaelSuccess
        ActivityKind.INFO -> RaphaelTextMuted
    }
    val time = remember(ev.time) { SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(ev.time)) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(RaphaelBlackSoft.copy(alpha = 0.55f)).padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(RoundedCornerShape(99.dp)).background(color))
            Spacer(Modifier.width(8.dp))
            Text(ev.title, color = RaphaelText, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(time, color = RaphaelTextMuted, fontSize = 9.sp)
        }
        if (ev.detail.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(ev.detail, color = RaphaelTextMuted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
