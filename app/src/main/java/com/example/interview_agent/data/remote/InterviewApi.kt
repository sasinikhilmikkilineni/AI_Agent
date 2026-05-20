package com.example.interview_agent.data.remote

import com.example.interview_agent.data.remote.dto.OpenAIRequest
import com.example.interview_agent.data.remote.dto.OpenAIResponse
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface InterviewApi {

    @POST("v1/chat/completions")
    suspend fun generateContent(
        @Header("Authorization") bearerToken: String,
        @Body request: OpenAIRequest
    ): OpenAIResponse

    companion object {
        const val BASE_URL = "https://api.openai.com/"
        const val MODEL = "gpt-4o-mini"
        const val DEFAULT_API_KEY = "" // Add your OpenAI API key here or enter it in the app settings
    }
}
