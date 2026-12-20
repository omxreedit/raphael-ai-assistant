package com.raphael.assistant.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raphael.assistant.data.model.ProviderConfig
import com.raphael.assistant.ui.RaphaelViewModel
import com.raphael.assistant.ui.components.*
import com.raphael.assistant.ui.theme.*
import java.util.UUID

@Composable
fun SettingsScreen(vm: RaphaelViewModel, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var editing by remember { mutableStateOf<ProviderConfig?>(null) }
    var newKey by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var sysPrompt by remember(state.systemPrompt) { mutableStateOf(state.systemPrompt) }

    Box(Modifier.fillMaxSize()) {
        CosmicBackground(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = RaphaelGold) }
                Text("Settings", style = MaterialTheme.typography.headlineMedium, color = RaphaelGold)
                Spacer(Modifier.weight(1f))
                StatusPill(if (state.safeMode) "SAFE MODE ON" else "SAFE MODE OFF", if (state.safeMode) RaphaelSuccess else RaphaelDanger)
            }
            Spacer(Modifier.height(8.dp))

            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Providers list
                Panel(Modifier.weight(0.45f).fillMaxHeight(), title = "AI Providers", subtitle = "Configurable OpenAI-compatible APIs") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GoldButton(onClick = {
                            editing = ProviderConfig(
                                id = UUID.randomUUID().toString(),
                                name = "New Provider",
                                baseUrl = "https://api.openai.com/v1",
                                model = "gpt-4o-mini",
                                apiKeyAlias = "provider_${UUID.randomUUID().toString().take(8)}"
                            )
                            newKey = ""
                        }, text = "Add provider")
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(state.providers, key = { it.id }) { p ->
                            val active = state.activeProviderId == p.id
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .background(if (active) RaphaelGold.copy(alpha = 0.10f) else RaphaelBlackSoft.copy(alpha = 0.6f))
                                    .border(1.dp, if (active) RaphaelGold else RaphaelBorder, RoundedCornerShape(12.dp))
                                    .clickable { editing = p; newKey = "" }
                                    .padding(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(p.name, color = RaphaelText, fontSize = 14.sp)
                                        Text(p.model, color = RaphaelGold, fontSize = 11.sp)
                                        Text(p.baseUrl, color = RaphaelTextMuted, fontSize = 10.sp, maxLines = 1)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(if (vm.hasApiKey(p.apiKeyAlias)) "Key set" else "No key", color = if (vm.hasApiKey(p.apiKeyAlias)) RaphaelSuccess else RaphaelDanger, fontSize = 10.sp)
                                        Spacer(Modifier.height(4.dp))
                                        Row {
                                            if (!active) TextButton(onClick = { vm.selectProvider(p.id) }) { Text("Use", color = RaphaelGold) }
                                            TextButton(onClick = { vm.deleteProvider(p.id) }) { Text("Delete", color = RaphaelDanger) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Keys are stored in encrypted storage (Android Keystore). They are never logged or shown in chat.", color = RaphaelTextMuted, fontSize = 11.sp)
                }

                // Editor / safety
                Column(Modifier.weight(0.55f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Panel(Modifier.fillMaxWidth().weight(0.62f), title = "Provider details", subtitle = "Edit selected provider") {
                        val p = editing
                        if (p == null) {
                            Text("Select a provider to edit, or add a new one.", color = RaphaelTextMuted)
                        } else {
                            ProviderEditor(
                                provider = p,
                                apiKeyValue = newKey,
                                showKey = showKey,
                                masked = vm.maskedApiKey(p.apiKeyAlias),
                                hasKey = vm.hasApiKey(p.apiKeyAlias),
                                onChange = { editing = it },
                                onKeyChange = { newKey = it },
                                onToggleShow = { showKey = !showKey },
                                onSave = {
                                    vm.saveProvider(editing!!, newKey.ifBlank { null })
                                    newKey = ""
                                },
                                onUse = { vm.selectProvider(p.id) }
                            )
                        }
                    }

                    Panel(Modifier.fillMaxWidth().weight(0.38f), title = "Safety & behavior", subtitle = "Controls how RAPHAEL acts") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Safe mode", color = RaphaelText)
                                Text("Blocks destructive commands and asks before risky actions.", color = RaphaelTextMuted, fontSize = 11.sp)
                            }
                            Switch(checked = state.safeMode, onCheckedChange = { vm.setSafeMode(it) }, colors = SwitchDefaults.colors(checkedThumbColor = RaphaelGold, checkedTrackColor = RaphaelGoldMuted))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Voice input", color = RaphaelText)
                                Text("Enable microphone button for speech-to-text.", color = RaphaelTextMuted, fontSize = 11.sp)
                            }
                            Switch(checked = state.voiceEnabled, onCheckedChange = { vm.setVoiceEnabled(it) }, colors = SwitchDefaults.colors(checkedThumbColor = RaphaelGold, checkedTrackColor = RaphaelGoldMuted))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("System prompt", color = RaphaelText, fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = sysPrompt, onValueChange = { sysPrompt = it },
                            modifier = Modifier.fillMaxWidth().height(90.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RaphaelGold, unfocusedBorderColor = RaphaelBorderStrong, focusedTextColor = RaphaelText, unfocusedTextColor = RaphaelText, cursorColor = RaphaelGold, focusedContainerColor = RaphaelBlackSoft, unfocusedContainerColor = RaphaelBlackSoft),
                            textStyle = LocalTextStyle.current.copy(fontSize = 11.sp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoldButton(onClick = { vm.setSystemPrompt(sysPrompt) }, text = "Save prompt")
                            GhostButton(onClick = { sysPrompt = com.raphael.assistant.data.local.SettingsStore.DEFAULT_SYSTEM_PROMPT; vm.setSystemPrompt(sysPrompt) }, text = "Reset default")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderEditor(
    provider: ProviderConfig,
    apiKeyValue: String,
    showKey: Boolean,
    masked: String,
    hasKey: Boolean,
    onChange: (ProviderConfig) -> Unit,
    onKeyChange: (String) -> Unit,
    onToggleShow: () -> Unit,
    onSave: () -> Unit,
    onUse: () -> Unit
) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = provider.name, onValueChange = { onChange(provider.copy(name = it)) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = fieldColors())
        OutlinedTextField(value = provider.baseUrl, onValueChange = { onChange(provider.copy(baseUrl = it)) }, label = { Text("Base URL (OpenAI-compatible)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = fieldColors(), textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp))
        OutlinedTextField(value = provider.model, onValueChange = { onChange(provider.copy(model = it)) }, label = { Text("Model") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = fieldColors(), textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp))
        Text("API key (stored encrypted): ${if (hasKey) masked else "not set"}", color = RaphaelTextMuted, fontSize = 11.sp)
        OutlinedTextField(
            value = apiKeyValue, onValueChange = onKeyChange, label = { Text("Set/replace API key") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { IconButton(onClick = onToggleShow) { Icon(if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility, null, tint = RaphaelGold) } },
            colors = fieldColors()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoldButton(onClick = onSave, text = "Save provider")
            GhostButton(onClick = onUse, text = "Set active")
        }
        Text("Supports any OpenAI-compatible /chat/completions endpoint (OpenAI, OpenRouter, local Ollama, custom).", color = RaphaelTextMuted, fontSize = 11.sp)
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RaphaelGold, unfocusedBorderColor = RaphaelBorderStrong,
    focusedTextColor = RaphaelText, unfocusedTextColor = RaphaelText, cursorColor = RaphaelGold,
    focusedContainerColor = RaphaelBlackSoft, unfocusedContainerColor = RaphaelBlackSoft,
    focusedLabelColor = RaphaelGold, unfocusedLabelColor = RaphaelTextMuted
)
