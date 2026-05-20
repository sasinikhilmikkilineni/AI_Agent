package com.example.interview_agent.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.interview_agent.data.remote.dto.*
import com.example.interview_agent.data.repository.InterviewRepository
import com.example.interview_agent.data.util.ApiKeyManager
import com.example.interview_agent.data.util.DemoDataProvider
import com.example.interview_agent.data.util.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.async

class InterviewViewModel(
    private val repository: InterviewRepository,
    private val apiKeyManager: ApiKeyManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(InterviewUiState())
    val uiState: StateFlow<InterviewUiState> = _uiState.asStateFlow()

    private var interviewType: String = ""
    private var experienceLevel: String = ""
    private var weakTopics: List<String> = emptyList()

    init {
        // Load stored API key into repository
        val storedKey = apiKeyManager.getApiKey()
        if (storedKey.isNotBlank()) {
            repository.updateApiKey(storedKey)
        }
        getRoles()
    }

    fun getStoredApiKey(): String = apiKeyManager.getApiKey()

    fun saveApiKey(key: String) {
        apiKeyManager.setApiKey(key)
        repository.updateApiKey(key)
        _uiState.update { it.copy(showApiKeyDialog = false, error = null) }
    }

    fun showApiKeyDialog() {
        _uiState.update { it.copy(showApiKeyDialog = true) }
    }

    fun hideApiKeyDialog() {
        _uiState.update { it.copy(showApiKeyDialog = false) }
    }

    fun hasApiKey(): Boolean = apiKeyManager.hasApiKey()

    fun selectRole(role: String) {
        _uiState.update { it.copy(selectedRole = role) }
    }

    fun getRoles() {
        viewModelScope.launch {
            repository.getRoles().collect { result ->
                when (result) {
                    is Resource.Success -> {
                        _uiState.update { it.copy(roles = result.data ?: emptyList(), isLoading = false) }
                    }
                    is Resource.Error -> {
                        // Keep these as default suggestions if the roles endpoint is down
                        val defaultRoles = listOf("Android Developer", "Backend Engineer", "Data Scientist", "Product Manager", "iOS Developer", "Full Stack Developer")
                        _uiState.update { 
                            it.copy(
                                roles = defaultRoles, 
                                isLoading = false,
                                error = null // Don't show error if we have defaults
                            ) 
                        }
                    }
                    is Resource.Loading -> {
                        _uiState.update { it.copy(isLoading = true, error = null) }
                    }
                }
            }
        }
    }

    // ── Demo Mode ─────────────────────────────────────────────────────────────
    fun startDemo() {
        val first = DemoDataProvider.entries.first()
        _uiState.update {
            InterviewUiState(
                selectedRole = DemoDataProvider.demoRole,
                roles = it.roles,
                isDemoMode = true,
                demoIndex = 0,
                currentQuestion = first.question,
                currentQuestionNumber = 1,
                totalQuestions = DemoDataProvider.entries.size,
                isLoading = false
            )
        }
    }

    fun fetchRoleInfo() {
        val role = _uiState.value.selectedRole
        if (role.isBlank()) return
        viewModelScope.launch {
            repository.getRoleInfo(role).collect { result ->
                when (result) {
                    is Resource.Success -> _uiState.update {
                        it.copy(roleInfo = result.data, isRoleInfoLoading = false)
                    }
                    is Resource.Error   -> _uiState.update {
                        it.copy(isRoleInfoLoading = false, error = result.message)
                    }
                    is Resource.Loading -> _uiState.update {
                        it.copy(isRoleInfoLoading = true, roleInfo = null)
                    }
                }
            }
        }
    }

    fun startInterview(type: String, level: String, topics: List<String>, numQuestions: Int = 20) {
        interviewType = type
        experienceLevel = level
        weakTopics = topics

        _uiState.update {
            it.copy(
                currentQuestionNumber = 0,
                totalQuestions = numQuestions,
                interviewHistory = emptyList(),
                isInterviewFinished = false,
                finalSummary = null,
                evaluation = null,
                currentQuestion = null
            )
        }
        fetchNextQuestion()
    }

    private fun fetchNextQuestion() {
        val role = _uiState.value.selectedRole
        if (role.isBlank()) {
            _uiState.update { it.copy(error = "Please select or enter a role first") }
            return
        }

        viewModelScope.launch {
            repository.getNextQuestion(
                role = role,
                type = interviewType,
                level = experienceLevel,
                weakTopics = weakTopics,
                history = _uiState.value.interviewHistory
            ).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val newNumber = _uiState.value.currentQuestionNumber + 1
                        _uiState.update {
                            it.copy(
                                currentQuestion = result.data,
                                currentQuestionNumber = newNumber,
                                isLoading = false,
                                evaluation = null
                            )
                        }
                        // ✅ Prefetch next question NOW while user is reading/typing
                        if (newNumber < _uiState.value.totalQuestions) {
                            viewModelScope.launch {
                                try {
                                    repository.prefetchedQuestion = repository.fetchQuestion(
                                        role = role,
                                        type = interviewType,
                                        level = experienceLevel,
                                        weakTopics = weakTopics,
                                        history = _uiState.value.interviewHistory
                                    )
                                } catch (_: Exception) { /* prefetch failure is silent */ }
                            }
                        }
                    }
                    is Resource.Error -> {
                        handleAiError(result.message)
                    }
                    is Resource.Loading -> {
                        _uiState.update { it.copy(isLoading = true, error = null) }
                    }
                }
            }
        }
    }

    fun evaluateAnswer(answer: String) {
        // Demo mode: instant pre-written feedback
        if (_uiState.value.isDemoMode) {
            val idx = _uiState.value.demoIndex
            val entry = DemoDataProvider.entries[idx]
            val updatedHistory = _uiState.value.interviewHistory + (entry.question to entry.evaluation)
            _uiState.update {
                it.copy(
                    evaluation = entry.evaluation,
                    interviewHistory = updatedHistory,
                    isLoading = false
                )
            }
            return
        }

        val role = _uiState.value.selectedRole
        val question = _uiState.value.currentQuestion ?: return

        if (role.isBlank()) {
            _uiState.update { it.copy(error = "No role selected") }
            return
        }

        val request = EvaluateAnswerRequest(
            role = role,
            question = question.question,
            answer = answer
        )
        viewModelScope.launch {
            repository.evaluateAnswer(request).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val evaluation = result.data
                        if (evaluation != null) {
                            val updatedHistory = _uiState.value.interviewHistory + (question to evaluation)
                            _uiState.update {
                                it.copy(
                                    evaluation = evaluation,
                                    interviewHistory = updatedHistory,
                                    isLoading = false
                                )
                            }
                        }
                    }
                    is Resource.Error -> {
                        handleAiError(result.message)
                    }
                    is Resource.Loading -> {
                        _uiState.update { it.copy(isLoading = true, error = null) }
                    }
                }
            }
        }
    }

    fun stopQuiz() {
        if (_uiState.value.interviewHistory.isEmpty()) {
            // Nothing answered yet — just go back to start
            _uiState.update {
                InterviewUiState(roles = it.roles)
            }
        } else {
            fetchFinalReview()
        }
    }

    fun nextStep() {
        // Demo mode: advance through pre-written questions instantly
        if (_uiState.value.isDemoMode) {
            val nextIndex = _uiState.value.demoIndex + 1
            if (nextIndex < DemoDataProvider.entries.size) {
                val nextEntry = DemoDataProvider.entries[nextIndex]
                _uiState.update {
                    it.copy(
                        demoIndex = nextIndex,
                        currentQuestion = nextEntry.question,
                        currentQuestionNumber = nextIndex + 1,
                        evaluation = null,
                        isLoading = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        finalSummary = DemoDataProvider.finalReview,
                        isInterviewFinished = true,
                        isLoading = false
                    )
                }
            }
            return
        }

        if (_uiState.value.currentQuestionNumber < _uiState.value.totalQuestions) {
            fetchNextQuestion()
        } else {
            fetchFinalReview()
        }
    }

    private fun fetchFinalReview() {
        val role = _uiState.value.selectedRole
        viewModelScope.launch {
            repository.getFinalReview(role, _uiState.value.interviewHistory).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        _uiState.update {
                            it.copy(
                                finalReview = result.data,
                                isInterviewFinished = true,
                                isLoading = false
                            )
                        }
                    }
                    is Resource.Error -> {
                        handleAiError(result.message)
                    }
                    is Resource.Loading -> {
                        _uiState.update { it.copy(isLoading = true, error = null) }
                    }
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    /** Returns true if the error message indicates a quota / rate-limit problem. */
    private fun isQuotaError(message: String?): Boolean {
        if (message == null) return false
        return message.contains("429") ||
            message.contains("quota", ignoreCase = true) ||
            message.contains("rate limit", ignoreCase = true) ||
            message.contains("RESOURCE_EXHAUSTED", ignoreCase = true)
    }

    private fun handleAiError(message: String?) {
        if (isQuotaError(message)) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = null,
                    showApiKeyDialog = true
                )
            }
        } else {
            _uiState.update { it.copy(isLoading = false, error = "AI Error: ${message ?: "Unknown error"}") }
        }
    }

    class Factory(
        private val repository: InterviewRepository,
        private val apiKeyManager: ApiKeyManager
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(InterviewViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return InterviewViewModel(repository, apiKeyManager) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
