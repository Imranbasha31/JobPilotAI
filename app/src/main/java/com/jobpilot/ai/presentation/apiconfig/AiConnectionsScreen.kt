package com.jobpilot.ai.presentation.apiconfig

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobpilot.ai.domain.model.AiProviderConfig
import com.jobpilot.ai.domain.model.AiProviderType
import com.jobpilot.ai.domain.model.ConnectionStatus

private val DarkBg = Color(0xFF0E1111)
private val DarkCard = Color(0xFF181C1C)
private val DarkSheet = Color(0xFF1D2221)
private val DarkInput = Color(0xFF111414)
private val MintGreen = Color(0xFF52B788)
private val MutedText = Color(0xFF9CA3AF)
private val ErrorRed = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiConnectionsScreen(
    viewModel: AiConnectionsViewModel,
    onBack: () -> Unit
) {
    val providers by viewModel.providers.collectAsState()
    val isTesting by viewModel.isTesting.collectAsState()
    val testResult by viewModel.testResult.collectAsState()

    var editingProvider by remember { mutableStateOf<AiProviderConfig?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = DarkBg,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = MintGreen, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add a connection", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBg)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProvider = null
                    viewModel.clearTestResult()
                    showAddSheet = true
                },
                containerColor = MintGreen,
                contentColor = Color.Black
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add service")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "API keys are encrypted with Android Keystore. Set a Primary provider and enable Fallback providers for automatic failover.",
                color = MutedText,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(providers, key = { it.id }) { provider ->
                    ProviderConnectionCard(
                        provider = provider,
                        maskedKey = viewModel.getMaskedKeyHint(provider.id),
                        onSetPrimary = { viewModel.setPrimary(provider.id) },
                        onToggleFallback = { viewModel.toggleFallback(provider.id, it) },
                        onEdit = {
                            editingProvider = provider
                            viewModel.clearTestResult()
                            showAddSheet = true
                        },
                        onDelete = { viewModel.deleteProvider(provider.id) }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddOrEditServiceSheet(
            existing = editingProvider,
            isTesting = isTesting,
            testResult = testResult,
            onDismiss = { showAddSheet = false },
            onSave = { type, name, key, model, openAiUrl, anthropicUrl, isPrimary ->
                viewModel.saveProvider(
                    existingId = editingProvider?.id,
                    type = type,
                    name = name,
                    apiKey = key,
                    modelName = model,
                    openAiBaseUrl = openAiUrl,
                    anthropicBaseUrl = anthropicUrl,
                    setAsPrimary = isPrimary
                )
                showAddSheet = false
            },
            onCheckNow = { type, name, key, model, openAiUrl, anthropicUrl ->
                viewModel.testConnection(
                    existingId = editingProvider?.id,
                    type = type,
                    name = name,
                    apiKey = key,
                    modelName = model,
                    openAiBaseUrl = openAiUrl,
                    anthropicBaseUrl = anthropicUrl
                )
            }
        )
    }
}

@Composable
private fun ProviderConnectionCard(
    provider: AiProviderConfig,
    maskedKey: String,
    onSetPrimary: () -> Unit,
    onToggleFallback: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = DarkCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = provider.name,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (provider.isPrimary) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .background(MintGreen.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Primary", color = MintGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(
                        text = "${provider.providerType.subtitle} • ${provider.modelName.ifBlank { provider.providerType.defaultModel }}",
                        color = MutedText,
                        fontSize = 13.sp
                    )
                    if (maskedKey.isNotBlank()) {
                        Text(
                            text = "Key: $maskedKey",
                            color = MutedText.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )
                    }
                }

                val statusText = when (provider.lastStatus) {
                    ConnectionStatus.CONNECTED -> "Connected"
                    ConnectionStatus.FAILED -> "Didn't answer"
                    ConnectionStatus.TESTING -> "Checking…"
                    ConnectionStatus.UNTESTED -> if (provider.hasApiKey) "Saved" else "No key"
                }
                val statusColor = when (provider.lastStatus) {
                    ConnectionStatus.CONNECTED -> MintGreen
                    ConnectionStatus.FAILED -> ErrorRed
                    else -> MutedText
                }
                Text(text = statusText, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }

            if (provider.lastStatus == ConnectionStatus.FAILED && provider.lastError.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = provider.lastError, color = ErrorRed.copy(alpha = 0.9f), fontSize = 12.sp, maxLines = 2)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!provider.isPrimary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onSetPrimary) {
                            Text("Set Primary", color = MintGreen, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Fallback", color = MutedText, fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Switch(
                            checked = provider.isFallback,
                            onCheckedChange = onToggleFallback
                        )
                    }
                } else {
                    Text("Active primary endpoint", color = MintGreen.copy(alpha = 0.8f), fontSize = 12.sp)
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MutedText, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ErrorRed.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddOrEditServiceSheet(
    existing: AiProviderConfig?,
    isTesting: Boolean,
    testResult: com.jobpilot.ai.domain.model.ConnectionTestResult?,
    onDismiss: () -> Unit,
    onSave: (AiProviderType, String, String, String, String, String, Boolean) -> Unit,
    onCheckNow: (AiProviderType, String, String, String, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedType by remember { mutableStateOf(existing?.providerType ?: AiProviderType.OPENAI) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf(existing?.name ?: selectedType.displayName) }
    var apiKey by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var modelName by remember { mutableStateOf(existing?.modelName ?: selectedType.defaultModel) }
    var anthropicUrl by remember { mutableStateOf(existing?.anthropicBaseUrl ?: selectedType.defaultAnthropicUrl) }
    var openAiUrl by remember { mutableStateOf(existing?.openAiBaseUrl ?: selectedType.defaultOpenAiUrl) }
    var setAsPrimary by remember { mutableStateOf(existing?.isPrimary ?: true) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = DarkInput,
        unfocusedContainerColor = DarkInput,
        focusedBorderColor = MintGreen,
        unfocusedBorderColor = Color(0xFF2D3333),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = MutedText,
        unfocusedLabelColor = MutedText,
        focusedPlaceholderColor = MutedText,
        unfocusedPlaceholderColor = MutedText
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSheet,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Add a service" else "Edit service",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Text("Service", fontSize = 13.sp, color = MutedText)
            ExposedDropdownMenuBox(
                expanded = dropdownExpanded,
                onExpandedChange = { dropdownExpanded = !dropdownExpanded }
            ) {
                OutlinedTextField(
                    value = selectedType.displayName,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    AiProviderType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.displayName) },
                            onClick = {
                                selectedType = type
                                if (existing == null) {
                                    name = if (type == AiProviderType.CUSTOM) "" else type.displayName
                                    modelName = type.defaultModel
                                    openAiUrl = type.defaultOpenAiUrl
                                    anthropicUrl = type.defaultAnthropicUrl
                                }
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                placeholder = { Text(if (existing?.hasApiKey == true) "API key (leave blank to keep saved)" else "API key") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle API key visibility",
                            tint = MutedText
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = modelName,
                onValueChange = { modelName = it },
                placeholder = { Text("Model name (e.g. gpt-4o-mini, claude-3-5-sonnet-latest)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = anthropicUrl,
                onValueChange = { anthropicUrl = it },
                placeholder = { Text("Anthropic-style address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = openAiUrl,
                onValueChange = { openAiUrl = it },
                placeholder = { Text("OpenAI-style address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp)
            )

            Text(
                text = "Anthropic-compatible services use the Anthropic-style address. OpenAI-compatible services (OpenAI, Gemini, OpenRouter, NVIDIA NIM, Groq) use the OpenAI-style address. Leave an address empty if not used.",
                fontSize = 12.sp,
                color = MutedText
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Set as Primary AI Provider", color = Color.White, fontSize = 14.sp)
                Switch(checked = setAsPrimary, onCheckedChange = { setAsPrimary = it })
            }

            if (testResult != null) {
                Surface(
                    color = if (testResult.success) MintGreen.copy(alpha = 0.15f) else ErrorRed.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (testResult.success) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (testResult.success) MintGreen else ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = testResult.message,
                            color = if (testResult.success) MintGreen else ErrorRed,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Button(
                onClick = { onSave(selectedType, name, apiKey, modelName, openAiUrl, anthropicUrl, setAsPrimary) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = Color.Black)
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }

            OutlinedButton(
                onClick = { onCheckNow(selectedType, name, apiKey, modelName, openAiUrl, anthropicUrl) },
                enabled = !isTesting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFF232928),
                    contentColor = Color.White
                )
            ) {
                if (isTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MintGreen, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Checking…")
                } else {
                    Text("Check now", fontWeight = FontWeight.Medium)
                }
            }

            Text(
                text = "Optional: sends a very small test request, which may use a tiny bit of API credit.",
                fontSize = 11.sp,
                color = MutedText,
                modifier = Modifier.padding(bottom = 20.dp)
            )
        }
    }
}
