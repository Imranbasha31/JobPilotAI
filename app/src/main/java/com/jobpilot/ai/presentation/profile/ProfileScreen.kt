package com.jobpilot.ai.presentation.profile

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jobpilot.ai.R
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.domain.model.AgentSettings
import com.jobpilot.ai.domain.model.Project
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = viewModel(),
    onOpenAiConnections: () -> Unit = {}
) {
    val profile by viewModel.profile.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val resumeUri by viewModel.resumeUri.collectAsState()
    
    val pickResume = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                viewModel.setResumeUri(uri)
            }
        }
    }

    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.CircularProgressIndicator()
        }
        return
    }

    profile?.let { profile ->
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Top
            ) {
                // Top App Bar
                TopAppBar(
                    title = { Text("Profile Vault", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    actions = {
                        Button(onClick = { /* Save all */ }, enabled = !isSaving) {
                            Text(if (isSaving) "Saving…" else "Save")
                        }
                    }
                )

                // Scrollable Content
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Custom AI API Connections Card
                    SectionCard(title = "AI API Connections") {
                        Text(
                            text = "Configure OpenAI, Anthropic, Google Gemini, OpenRouter, NVIDIA NIM, Groq, or custom endpoints with Android Keystore encryption.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onOpenAiConnections,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Manage AI API Providers & Fallback")
                        }
                    }

                    // Personal Info Section
                    SectionCard(title = "Personal Information") {
                        EditableField("Full Name", profile.fullName) { viewModel.updatePersonalInfo(it, profile.targetRole, profile.preferredLocation, profile.openToRemote, profile.openToHybrid, profile.openToOnSite, profile.openToRelocate, profile.education, profile.training, profile.experienceYears, profile.relevantExperienceYears, profile.availability) }
                        EditableField("Target Role", profile.targetRole) { viewModel.updatePersonalInfo(profile.fullName, it, profile.preferredLocation, profile.openToRemote, profile.openToHybrid, profile.openToOnSite, profile.openToRelocate, profile.education, profile.training, profile.experienceYears, profile.relevantExperienceYears, profile.availability) }
                        EditableField("Preferred Location", profile.preferredLocation) { viewModel.updatePersonalInfo(profile.fullName, profile.targetRole, it, profile.openToRemote, profile.openToHybrid, profile.openToOnSite, profile.openToRelocate, profile.education, profile.training, profile.experienceYears, profile.relevantExperienceYears, profile.availability) }
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CheckboxItem("Remote", profile.openToRemote) { viewModel.updatePersonalInfo(profile.fullName, profile.targetRole, profile.preferredLocation, it, profile.openToHybrid, profile.openToOnSite, profile.openToRelocate, profile.education, profile.training, profile.experienceYears, profile.relevantExperienceYears, profile.availability) }
                            CheckboxItem("Hybrid", profile.openToHybrid) { viewModel.updatePersonalInfo(profile.fullName, profile.targetRole, profile.preferredLocation, profile.openToRemote, it, profile.openToOnSite, profile.openToRelocate, profile.education, profile.training, profile.experienceYears, profile.relevantExperienceYears, profile.availability) }
                            CheckboxItem("On-site", profile.openToOnSite) { viewModel.updatePersonalInfo(profile.fullName, profile.targetRole, profile.preferredLocation, profile.openToRemote, profile.openToHybrid, it, profile.openToRelocate, profile.education, profile.training, profile.experienceYears, profile.relevantExperienceYears, profile.availability) }
                        }
                        
                        CheckboxItem("Open to Relocate", profile.openToRelocate) { viewModel.updatePersonalInfo(profile.fullName, profile.targetRole, profile.preferredLocation, profile.openToRemote, profile.openToHybrid, profile.openToOnSite, it, profile.education, profile.training, profile.experienceYears, profile.relevantExperienceYears, profile.availability) }
                        
                        EditableField("Education", profile.education) { viewModel.updatePersonalInfo(profile.fullName, profile.targetRole, profile.preferredLocation, profile.openToRemote, profile.openToHybrid, profile.openToOnSite, profile.openToRelocate, it, profile.training, profile.experienceYears, profile.relevantExperienceYears, profile.availability) }
                        EditableField("Training", profile.training) { viewModel.updatePersonalInfo(profile.fullName, profile.targetRole, profile.preferredLocation, profile.openToRemote, profile.openToHybrid, profile.openToOnSite, profile.openToRelocate, profile.education, it, profile.experienceYears, profile.relevantExperienceYears, profile.availability) }
                        EditableField("Availability", profile.availability) { viewModel.updatePersonalInfo(profile.fullName, profile.targetRole, profile.preferredLocation, profile.openToRemote, profile.openToHybrid, profile.openToOnSite, profile.openToRelocate, profile.education, profile.training, profile.experienceYears, profile.relevantExperienceYears, it) }
                    }

                    // Skills Section
                    SectionCard(title = "Skills") {
                        SkillsEditor(
                            skills = profile.skills,
                            onAdd = { viewModel.addSkill(it) },
                            onRemove = { viewModel.removeSkill(it) }
                        )
                    }

                    // Projects Section
                    SectionCard(title = "Projects") {
                        ProjectsEditor(
                            projects = profile.projects,
                            onAdd = { viewModel.addProject(it) },
                            onRemove = { viewModel.removeProject(it) }
                        )
                    }

                    // Links Section
                    SectionCard(title = "Links") {
                        EditableField("LinkedIn", profile.linkedinUrl) { viewModel.updateLinks(it, profile.githubUrl, profile.portfolioUrl) }
                        EditableField("GitHub", profile.githubUrl) { viewModel.updateLinks(profile.linkedinUrl, it, profile.portfolioUrl) }
                        EditableField("Portfolio", profile.portfolioUrl) { viewModel.updateLinks(profile.linkedinUrl, profile.githubUrl, it) }
                    }

                    // Salary Section
                    SectionCard(title = "Salary Expectations") {
                        EditableField("Current CTC", profile.currentCtc) { viewModel.updateSalaryInfo(it, profile.expectedCtc, profile.noticePeriod, profile.workAuthorization) }
                        EditableField("Expected CTC", profile.expectedCtc) { viewModel.updateSalaryInfo(profile.currentCtc, it, profile.noticePeriod, profile.workAuthorization) }
                        EditableField("Notice Period", profile.noticePeriod) { viewModel.updateSalaryInfo(profile.currentCtc, profile.expectedCtc, it, profile.workAuthorization) }
                        EditableField("Work Authorization", profile.workAuthorization) { viewModel.updateSalaryInfo(profile.currentCtc, profile.expectedCtc, profile.noticePeriod, it) }
                    }

                    // Resume Section
                    SectionCard(title = "Resume") {
                        if (resumeUri != null || profile.resumePath.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(profile.resumeFileName.ifBlank { "Resume uploaded" })
                                Button(onClick = { /* View resume */ }) { Text("View") }
                            }
                        } else {
                            Button(onClick = { pickResume.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { type = "application/pdf" }) }) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add")
                                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                                    Text("Upload Resume (PDF)")
                                }
                            }
                        }
                    }

                    // Answers Bank Section
                    SectionCard(title = "Answers Bank") {
                        AnswersBankEditor(
                            answers = profile.answersBank,
                            onChange = { viewModel.updateAnswersBank(it) }
                        )
                    }

                    // Agent Settings Section
                    SectionCard(title = "Agent Settings") {
                        AgentSettingsEditor(
                            settings = profile.agentSettings,
                            onChange = { viewModel.updateAgentSettings(it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )
            content()
        }
    }
}

@Composable
fun EditableField(label: String, value: String, onChange: (String) -> Unit) {
    var text by remember { mutableStateOf(value) }
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; onChange(it) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
    }
}

@Composable
fun CheckboxItem(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = modifier.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.Checkbox(
            checked = checked,
            onCheckedChange = onChange
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, fontSize = 14.sp)
    }
}

@Composable
fun SkillsEditor(
    skills: List<String>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    var newSkill by remember { mutableStateOf("") }
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Add skill row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newSkill,
                onValueChange = { newSkill = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Add skill…") },
                singleLine = true
            )
            Button(onClick = { if (newSkill.isNotBlank()) { onAdd(newSkill); newSkill = "" } }) {
                Text("Add")
            }
        }
        
        // Skills chips
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(skills) { skill ->
                AssistChip(
                    onClick = { onRemove(skill) },
                    label = { Text(text = skill, fontSize = 13.sp, maxLines = 1) },
                    trailingIcon = {
                        Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }
    }
}

@Composable
fun ProjectsEditor(
    projects: List<Project>,
    onAdd: (Project) -> Unit,
    onRemove: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var newProjectName by remember { mutableStateOf("") }
    var newProjectDesc by remember { mutableStateOf("") }
    var newProjectTech by remember { mutableStateOf("") }
    var newProjectLink by remember { mutableStateOf("") }
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(onClick = { showAddDialog = true }) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                Text("Add Project")
            }
        }
        
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            projects.forEach { project ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(text = project.name, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(text = project.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = project.technologies.joinToString(", "), fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        if (project.link.isNotBlank()) {
                            Text(text = project.link, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnswersBankEditor(
    answers: Map<String, String>,
    onChange: (Map<String, String>) -> Unit
) {
    val defaultQuestions = listOf(
        "why_this_company" to "Why this company?",
        "strength" to "Your strength",
        "relocation" to "Relocation preference",
        "notice_period" to "Notice period",
        "expected_salary" to "Expected salary",
        "availability" to "Availability"
    )
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        defaultQuestions.forEach { (key, label) ->
            var text by remember { mutableStateOf(answers[key] ?: "") }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; onChange(answers + (key to it)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }
    }
}

@Composable
fun AgentSettingsEditor(
    settings: AgentSettings,
    onChange: (AgentSettings) -> Unit
) {
    var dailyLimit by remember { mutableStateOf(settings.dailyLimit) }
    var maxPerSite by remember { mutableStateOf(settings.maxPerSite) }
    var minMatchScore by remember { mutableStateOf(settings.minMatchScore) }
    var autoMode by remember { mutableStateOf(settings.autoMode) }
    var headlessMode by remember { mutableStateOf(settings.headlessMode) }
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SliderItem("Daily Limit", dailyLimit, 10..100, Modifier.weight(1f)) { dailyLimit = it; onChange(settings.copy(dailyLimit = it)) }
            SliderItem("Max per Site", maxPerSite, 1..50, Modifier.weight(1f)) { maxPerSite = it; onChange(settings.copy(maxPerSite = it)) }
        }
        
        SliderItem("Min Match Score", minMatchScore, 50..95) { minMatchScore = it; onChange(settings.copy(minMatchScore = it)) }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CheckboxItem("Auto Mode", autoMode) { autoMode = it; onChange(settings.copy(autoMode = it)) }
            CheckboxItem("Headless", headlessMode) { headlessMode = it; onChange(settings.copy(headlessMode = it)) }
        }
        
        Text("Enabled Sites:", fontSize = 14.sp, fontWeight = FontWeight.Medium)
        SitesEditor(
            sites = settings.enabledSites,
            onChange = { onChange(settings.copy(enabledSites = it)) }
        )
    }
}

@Composable
fun SliderItem(
    label: String,
    value: Int,
    range: IntRange,
    modifier: Modifier = Modifier,
    onChange: (Int) -> Unit
) {
    Column(
        modifier = modifier.padding(vertical = 8.dp)
    ) {
        Text(text = "$label: $value", fontSize = 14.sp)
        androidx.compose.material3.Slider(
            modifier = Modifier.fillMaxWidth(),
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = range.start.toFloat()..range.endInclusive.toFloat(),
            steps = (range.endInclusive - range.start) / 5
        )
    }
}

@Composable
fun SitesEditor(
    sites: List<String>,
    onChange: (List<String>) -> Unit
) {
    val allSites = listOf("naukri", "indeed", "linkedin", "workday", "glassdoor", "foundit")
    
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(allSites) { site ->
            val enabled = site in sites
            FilterChip(
                selected = enabled,
                onClick = { 
                    if (enabled) onChange(sites.filter { it != site }) else onChange(sites + site) 
                },
                label = { Text(site.replaceFirstChar { it.uppercase() }, fontSize = 13.sp, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    }
}