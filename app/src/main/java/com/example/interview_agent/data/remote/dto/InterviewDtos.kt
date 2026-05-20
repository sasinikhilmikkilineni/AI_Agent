package com.example.interview_agent.data.remote.dto

import com.google.gson.annotations.SerializedName

// ── App domain DTOs ───────────────────────────────────────────────────────────

data class RolesResponse(val roles: List<String>)

data class RoleGuideRequest(val role: String)
data class RoleGuideResponse(
    val description: String,
    val skills: List<String>,
    val tools: List<String>
)

data class StartInterviewRequest(
    val role: String,
    @SerializedName("interview_type") val interviewType: String,
    @SerializedName("experience_level") val experienceLevel: String,
    @SerializedName("weak_topics") val weakTopics: List<String>
)

data class StartInterviewResponse(
    val question: String,
    val category: String,
    val difficulty: String,
    val tips: List<String>
)

data class EvaluateAnswerRequest(
    val role: String,
    val question: String,
    val answer: String
)

data class EvaluateAnswerResponse(
    val score: Int,
    val strengths: List<String>,
    val weaknesses: List<String>,
    @SerializedName("improved_answer") val improvedAnswer: String
)

data class FaqItem(
    val question: String,
    val answer: String
)

data class RoleInfoResult(
    val trends: List<String>,
    val news: List<String>,
    val faqs: List<FaqItem>
)

data class FinalReviewResult(
    @SerializedName("overall_percentage") val overallPercentage: Int,
    @SerializedName("top_strengths") val topStrengths: List<String>,
    @SerializedName("top_weaknesses") val topWeaknesses: List<String>,
    @SerializedName("hiring_verdict") val hiringVerdict: String
)

// ── OpenAI API DTOs ───────────────────────────────────────────────────────────

data class OpenAIMessage(
    val role: String,       // "system", "user", or "assistant"
    val content: String
)

data class OpenAIRequest(
    val model: String,
    val messages: List<OpenAIMessage>,
    @SerializedName("max_tokens") val maxTokens: Int,
    val temperature: Float = 0.7f
)

data class OpenAIChoice(
    val message: OpenAIMessage
)

data class OpenAIResponse(
    val choices: List<OpenAIChoice>
)
