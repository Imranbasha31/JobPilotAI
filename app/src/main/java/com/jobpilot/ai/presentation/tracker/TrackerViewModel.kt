package com.jobpilot.ai.presentation.tracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.hilt.lifecycle.ViewModel as HiltViewModel
import com.jobpilot.ai.domain.model.Application
import com.jobpilot.ai.domain.model.ApplicationStats
import com.jobpilot.ai.domain.usecase.GetApplicationStatsUseCase
import com.jobpilot.ai.domain.usecase.GetApplicationsUseCase
import com.jobpilot.ai.domain.usecase.UpdateApplicationStatusUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class TrackerViewModel(
    private val getApplicationsUseCase: GetApplicationsUseCase,
    private val updateApplicationStatusUseCase: UpdateApplicationStatusUseCase,
    private val getApplicationStatsUseCase: GetApplicationStatsUseCase
) : ViewModel() {

    private val _applications = MutableStateFlow<List<Application>>(emptyList())
    val applications = _applications.asStateFlow()

    private val _filteredApplications = MutableStateFlow<List<Application>>(emptyList())
    val filteredApplications = _filteredApplications.asStateFlow()

    private val _stats = MutableStateFlow<ApplicationStats>(ApplicationStats())
    val stats = _stats.asStateFlow()

    private val _selectedStatus = MutableStateFlow<String>("ALL")
    val selectedStatus = _selectedStatus.asStateFlow()

    private val _selectedApplication = MutableStateFlow<Application?>(null)
    val selectedApplication = _selectedApplication.asStateFlow()

    init {
        observeApplications()
        observeStats()
    }

    private fun observeApplications() {
        viewModelScope.launch {
            getApplicationsUseCase.getAllApplications().collect { apps ->
                _applications.value = apps
                applyFilter()
            }
        }
    }

    private fun observeStats() {
        viewModelScope.launch {
            getApplicationStatsUseCase().collect { stats ->
                _stats.value = stats
            }
        }
    }

    fun setStatusFilter(status: String) {
        _selectedStatus.value = status
        applyFilter()
    }

    private fun applyFilter() {
        var filtered = _applications.value
        
        when (_selectedStatus.value) {
            "APPLIED" -> filtered = filtered.filter { it.status == "APPLIED" }
            "INTERVIEW" -> filtered = filtered.filter { it.status == "INTERVIEW" }
            "REJECTED" -> filtered = filtered.filter { it.status == "REJECTED" }
            "PENDING" -> filtered = filtered.filter { it.status == "PENDING" }
            "NEED_ATTENTION" -> filtered = filtered.filter { it.status == "NEED_ATTENTION" }
            else -> filtered = filtered
        }
        
        _filteredApplications.value = filtered.sortedByDescending { it.appliedDate }
    }

    fun updateApplicationStatus(application: Application, newStatus: String, interviewDate: Long = 0, interviewDetails: String = "") {
        updateApplicationStatusUseCase(application.id, newStatus, interviewDate, interviewDetails)
    }

    fun selectApplication(application: Application) {
        _selectedApplication.value = application
    }

    fun clearSelection() {
        _selectedApplication.value = null
    }

    fun getApplicationsByStatus(status: String): List<Application> {
        return _applications.value.filter { it.status == status }
    }
}