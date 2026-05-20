package com.example.interview_agent.ui

import com.example.interview_agent.data.remote.dto.EvaluateAnswerResponse
import com.example.interview_agent.data.remote.dto.FinalReviewResult
import com.example.interview_agent.data.remote.dto.RoleGuideResponse
import com.example.interview_agent.data.remote.dto.RoleInfoResult
import com.example.interview_agent.data.remote.dto.StartInterviewResponse

data class InterviewUiState(
    val roles: List<String> = emptyList(),
    val selectedRole: String = "",
    val roleGuide: RoleGuideResponse? = null,
    val currentQuestion: StartInterviewResponse? = null,
    val evaluation: EvaluateAnswerResponse? = null,
    val isLoading: Boolean = false,
    val error: String? = null,

    // Multi-question state
    val currentQuestionNumber: Int = 0,
    val totalQuestions: Int = 20,
    val interviewHistory: List<Pair<StartInterviewResponse, EvaluateAnswerResponse>> = emptyList(),
    val roleInfo: RoleInfoResult? = null,
    val isRoleInfoLoading: Boolean = false,
    val finalSummary: String? = null,
    val finalReview: FinalReviewResult? = null,
    val isInterviewFinished: Boolean = false,
    val showApiKeyDialog: Boolean = false,
    val isDemoMode: Boolean = false,
    val demoIndex: Int = 0
)
