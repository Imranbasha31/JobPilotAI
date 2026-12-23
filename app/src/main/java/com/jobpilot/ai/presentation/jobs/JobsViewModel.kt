package com.jobpilot.ai.presentation.jobs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.hilt.lifecycle.ViewModel as HiltViewModel
import com.jobpilot.ai.domain.model.Job
import com.jobpilot.ai.domain.usecase.ApplyToJobUseCase
import com.jobpilot.ai.domain.usecase.GetJobsUseCase
import com.jobpilot.ai.domain.usecase.SaveJobUseCase
import com.jobpilot.ai.domain.usecase.SearchJobsUseCase
import com.jobpilot.ai.domain.usecase.ScoreJobMatchUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class JobsViewModel(
    private val searchJobsUseCase: SearchJobsUseCase,
    private val getJobsUseCase: GetJobsUseCase,
    private val saveJobUseCase: SaveJobUseCase,
    private val applyToJobUseCase: ApplyToJobUseCase,
    private val scoreJobMatchUseCase: ScoreJobMatchUseCase
) : ViewModel() {

    private val _jobs = MutableStateFlow<List<Job>>(emptyList())
    val jobs = _jobs.asStateFlow()

    private val _filteredJobs = MutableStateFlow<List<Job>>(emptyList())
    val filteredJobs = _filteredJobs.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedSource = MutableStateFlow<String?>(null)
    val selectedSource = _selectedSource.asStateFlow()

    private val _minMatchScore = MutableStateFlow(0)
    val minMatchScore = _minMatchScore.asStateFlow()

    private val _selectedJob = MutableStateFlow<Job?>(null)
    val selectedJob = _selectedJob.asStateFlow()

    init {
        observeJobs()
    }

    private fun observeJobs() {
        viewModelScope.launch {
            getJobsUseCase.getAllJobs().collect { jobs ->
                _jobs.value = jobs
                applyFilters()
            }
        }
    }

    fun searchJobs(keywords: List<String>, locations: List<String>, sources: List<String>) {
        _isLoading.value = true
        viewModelScope.launch {
            searchJobsUseCase(keywords, locations, sources).collect { count ->
                _isLoading.value = false
            }
        }
    }

    fun refreshJobs(profile: com.jobpilot.ai.domain.model.Profile) {
        val keywords = profile.targetRole.split("/").map { it.trim() } + profile.skills.take(5)
        val locations = profile.preferredLocation.split(",").map { it.trim() } + 
            (if (profile.openToRemote) listOf("Remote") else emptyList()) +
            (if (profile.openToHybrid) listOf("Hybrid") else emptyList())
        val sources = profile.agentSettings.enabledSites
        
        searchJobs(keywords, locations, sources)
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        applyFilters()
    }

    fun setSourceFilter(source: String?) {
        _selectedSource.value = source
        applyFilters()
    }

    fun setMinMatchScore(score: Int) {
        _minMatchScore.value = score
        applyFilters()
    }

    private fun applyFilters() {
        var filtered = _jobs.value
        
        if (_searchQuery.value.isNotBlank()) {
            val query = _searchQuery.value.lowercase()
            filtered = filtered.filter { 
                it.title.lowercase().contains(query) ||
                it.company.lowercase().contains(query) ||
                it.location.lowercase().contains(query) ||
                it.requirements.lowercase().contains(query)
            }
        }
        
        _selectedSource.value?.let { source ->
            filtered = filtered.filter { it.source.equals(source, ignoreCase = true) }
        }
        
        if (_minMatchScore.value > 0) {
            filtered = filtered.filter { it.matchScore >= _minMatchScore.value }
        }
        
        _filteredJobs.value = filtered.sortedByDescending { it.matchScore }
    }

    fun toggleSaveJob(job: Job) {
        val newSavedState = !job.isSaved
        saveJobUseCase(job.id, newSavedState)
    }

    fun applyToJob(job: Job) {
        val applicationId = "app_${System.currentTimeMillis()}"
        applyToJobUseCase(job.id, applicationId, "APPLIED")
    }

    fun scoreJob(job: Job, profile: com.jobpilot.ai.domain.model.Profile): Int {
        return scoreJobMatchUseCase(job, profile)
    }

    fun selectJob(job: Job) {
        _selectedJob.value = job
    }

    fun clearSelection() {
        _selectedJob.value = null
    }

    fun getJobsBySource(source: String): List<Job> {
        return _jobs.value.filter { it.source.equals(source, ignoreCase = true) }
    }

    fun getSavedJobs(): List<Job> {
        return _jobs.value.filter { it.isSaved }
    }

    fun getAppliedJobs(): List<Job> {
        return _jobs.value.filter { it.isApplied }
    }
}