package com.example.interview_agent.data.repository

import com.example.interview_agent.data.remote.InterviewApi
import com.example.interview_agent.data.remote.dto.*
import com.example.interview_agent.data.util.Resource
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow


class InterviewRepository(
    private val api: InterviewApi,
    private var apiKey: String = ""
) {
    fun updateApiKey(key: String) {
        apiKey = key
    }

    private val gson = Gson()

    // Pre-fetched next question cache
    var prefetchedQuestion: StartInterviewResponse? = null

    fun getRoles(): Flow<Resource<List<String>>> = flow {
        emit(Resource.Loading())
        val roles = listOf(
            // Mobile
            "Android Developer",
            "iOS Developer",
            "React Native Developer",
            "Flutter Developer",
            "Mobile UI/UX Engineer",

            // Frontend
            "Frontend Developer",
            "React Developer",
            "Angular Developer",
            "Vue.js Developer",
            "Next.js Developer",
            "Web Designer",
            "UI Engineer",

            // Backend
            "Backend Engineer",
            "Node.js Developer",
            "Python Developer",
            "Java Developer",
            "Kotlin Developer",
            "Go Developer",
            "Ruby on Rails Developer",
            "PHP Developer",
            "C# / .NET Developer",
            "Spring Boot Developer",
            "Django Developer",

            // Full Stack
            "Full Stack Developer",
            "MEAN Stack Developer",
            "MERN Stack Developer",

            // Data & AI
            "Data Scientist",
            "Data Engineer",
            "Data Analyst",
            "Machine Learning Engineer",
            "AI/ML Researcher",
            "NLP Engineer",
            "Computer Vision Engineer",
            "MLOps Engineer",
            "Business Intelligence Developer",

            // Cloud & Infrastructure
            "Cloud Engineer",
            "AWS Solutions Architect",
            "Azure Engineer",
            "GCP Engineer",
            "DevOps Engineer",
            "Site Reliability Engineer (SRE)",
            "Platform Engineer",
            "Infrastructure Engineer",
            "Kubernetes Engineer",

            // Security
            "Cybersecurity Engineer",
            "Security Analyst",
            "Penetration Tester",
            "Application Security Engineer",
            "Cloud Security Engineer",
            "SOC Analyst",

            // QA & Testing
            "QA Engineer",
            "SDET (Software Dev Engineer in Test)",
            "Automation Test Engineer",
            "Performance Test Engineer",

            // Databases
            "Database Administrator (DBA)",
            "Database Engineer",
            "SQL Developer",
            "NoSQL Engineer",

            // Embedded & Systems
            "Embedded Systems Engineer",
            "Firmware Engineer",
            "Systems Programmer",
            "C/C++ Developer",
            "Rust Developer",

            // Blockchain & Web3
            "Blockchain Developer",
            "Smart Contract Engineer",
            "Web3 Developer",
            "Solidity Developer",

            // Product & Design
            "Product Manager",
            "Technical Product Manager",
            "UX Designer",
            "UX Researcher",
            "Product Designer",
            "UI/UX Designer",

            // Management & Architecture
            "Software Architect",
            "Solutions Architect",
            "Engineering Manager",
            "Tech Lead",
            "CTO",
            "Scrum Master",
            "Agile Coach",

            // Game Development
            "Game Developer",
            "Unity Developer",
            "Unreal Engine Developer",
            "Game Designer",

            // Other Specialisations
            "API Developer",
            "GraphQL Developer",
            "Salesforce Developer",
            "SAP Developer",
            "AR/VR Developer",
            "Robotics Engineer",
            "Compiler Engineer",
            "Open Source Contributor"
        )
        emit(Resource.Success(roles))
    }

    // ── JSON extraction ──────────────────────────────────────────────────────
    private fun extractJson(text: String): String? {
        val cleaned = text.replace(Regex("```[a-zA-Z]*\\n?"), "").trim()
        val start = cleaned.indexOf("{")
        if (start == -1) return null
        var depth = 0
        var inString = false
        var escape = false
        for (i in start until cleaned.length) {
            val c = cleaned[i]
            when {
                escape          -> escape = false
                c == '\\' && inString -> escape = true
                c == '"'        -> inString = !inString
                !inString && c == '{' -> depth++
                !inString && c == '}' -> {
                    depth--
                    if (depth == 0) return cleaned.substring(start, i + 1)
                }
            }
        }
        return null
    }

    // ── OpenAI API call ───────────────────────────────────────────────────────
    private suspend fun callOpenAI(prompt: String, maxTokens: Int = 800): String {
        val request = OpenAIRequest(
            model = InterviewApi.MODEL,
            messages = listOf(
                OpenAIMessage(role = "system", content = "You are an expert technical interviewer. Always reply with only valid JSON when asked, no markdown, no extra text."),
                OpenAIMessage(role = "user", content = prompt)
            ),
            maxTokens = maxTokens
        )
        val response = api.generateContent("Bearer $apiKey", request)
        // Treat an empty choices list as a hard failure so callers can fall back
        val content = response.choices.firstOrNull()?.message?.content
        if (content.isNullOrBlank()) throw IllegalStateException("Empty response from API")
        return content
    }

    // ── Fallback questions used if Gemini fails ───────────────────────────────
    private fun fallbackQuestion(role: String, index: Int): StartInterviewResponse {
        val questions = listOf(
            "Describe a challenging project you worked on as a $role and how you solved the main technical problem.",
            "How do you approach debugging a complex issue in your $role work? Walk through your process.",
            "What are the most important best practices you follow as a $role and why?",
            "How do you ensure the quality and maintainability of your code as a $role?",
            "Explain a time you had to learn a new technology quickly for a $role project.",
            "How do you handle disagreements with teammates about technical decisions in your $role?",
            "What tools and workflows do you use day-to-day as a $role?",
            "How do you prioritize tasks when you have multiple deadlines as a $role?",
            "Describe how you would design a scalable system relevant to your $role.",
            "What recent trend in your field as a $role excites you the most and why?"
        )
        val q = questions[index % questions.size]
        return StartInterviewResponse(
            question = q,
            category = "General",
            difficulty = "medium",
            tips = listOf("Be specific", "Use real examples")
        )
    }

    // ── Fetch a question (used both normally and for pre-fetching) ────────────
    suspend fun fetchQuestion(
        role: String,
        type: String,
        level: String,
        weakTopics: List<String>,
        history: List<Pair<StartInterviewResponse, EvaluateAnswerResponse>>
    ): StartInterviewResponse {
        // Keep history hint short — just count, not full text
        val historyHint = if (history.isEmpty()) ""
            else "Do not repeat these topics: ${history.takeLast(5).joinToString { it.first.category }}"

        val prompt = """
            Generate a $level $type interview question for a $role.
            Topics to focus on: ${weakTopics.ifEmpty { listOf("core concepts") }.joinToString()}.
            $historyHint
            Reply with ONLY valid JSON, no extra text:
            {"question":"full question text","category":"topic","difficulty":"medium","tips":["tip1","tip2"]}
        """.trimIndent()

        // Attempt 1 — full prompt
        return try {
            val text = callOpenAI(prompt, maxTokens = 600)
            val json = extractJson(text)
            if (json != null) {
                gson.fromJson(json, StartInterviewResponse::class.java)
            } else {
                // Attempt 2 — ultra-minimal prompt
                val simplePrompt = "Write one $type interview question for a $role as JSON only: {\"question\":\"\",\"category\":\"\",\"difficulty\":\"medium\",\"tips\":[\"\"]}"
                val text2 = callOpenAI(simplePrompt, maxTokens = 300)
                val json2 = extractJson(text2)
                if (json2 != null) gson.fromJson(json2, StartInterviewResponse::class.java)
                else fallbackQuestion(role, history.size)
            }
        } catch (e: Exception) {
            fallbackQuestion(role, history.size)
        }
    }

    fun getNextQuestion(
        role: String,
        type: String,
        level: String,
        weakTopics: List<String>,
        history: List<Pair<StartInterviewResponse, EvaluateAnswerResponse>>
    ): Flow<Resource<StartInterviewResponse>> = flow {
        emit(Resource.Loading())
        try {
            // Use pre-fetched question if available
            val cached = prefetchedQuestion
            if (cached != null) {
                prefetchedQuestion = null
                emit(Resource.Success(cached))
                return@flow
            }
            val result = fetchQuestion(role, type, level, weakTopics, history)
            emit(Resource.Success(result))
        } catch (e: Exception) {
            // Never block the interview — fall back to a hardcoded question
            emit(Resource.Success(fallbackQuestion(role, history.size)))
        }
    }

    fun evaluateAnswer(request: EvaluateAnswerRequest): Flow<Resource<EvaluateAnswerResponse>> = flow {
        emit(Resource.Loading())
        try {
            val prompt = """
                You are a fair and experienced technical interviewer. Evaluate this answer honestly.

                Role: ${request.role}
                Question: ${request.question}
                Candidate's Answer: ${request.answer}

                SCORING GUIDE (be fair, give credit for partial knowledge):
                - Score 1-2: No answer, completely wrong, or shows zero understanding
                - Score 3-4: Very incomplete or significantly incorrect, missing core concepts
                - Score 5-6: Partially correct — knows the basics but lacks depth or has some errors
                - Score 7-8: Good answer — covers the main points correctly, minor gaps acceptable
                - Score 9-10: Excellent — comprehensive, accurate, well-structured, covers edge cases

                IMPORTANT: Give credit for what the candidate DID say correctly. A partial answer that shows understanding of the basics deserves at least a 5. Only score 1-2 if the answer is truly wrong or blank.

                Reply ONLY with this exact JSON, no markdown, no extra text:
                {"score": 7, "strengths": ["specific thing they got right"], "weaknesses": ["specific thing they missed"], "improved_answer": "A clear 2-sentence ideal answer."}

                Replace the score 7 with the actual score number. The score field must be an integer.
            """.trimIndent()

            val fullText = callOpenAI(prompt, maxTokens = 500)
            val jsonText = extractJson(fullText)

            if (jsonText != null) {
                val evalResponse = gson.fromJson(jsonText, EvaluateAnswerResponse::class.java)
                emit(Resource.Success(evalResponse))
            } else {
                // Graceful fallback – show what we got, don't block the user
                emit(Resource.Success(
                    EvaluateAnswerResponse(
                        score = 0,
                        strengths = emptyList(),
                        weaknesses = listOf("Could not parse AI response. Try submitting again."),
                        improvedAnswer = ""
                    )
                ))
            }
        } catch (e: Exception) {
            // Never block progress — always emit a fallback so FeedbackScreen can render
            emit(Resource.Success(
                EvaluateAnswerResponse(
                    score = 0,
                    strengths = emptyList(),
                    weaknesses = listOf("Evaluation unavailable right now. Continue to the next question."),
                    improvedAnswer = "Could not generate a suggested answer at this time."
                )
            ))
        }
    }

    fun getFinalReview(
        role: String,
        history: List<Pair<StartInterviewResponse, EvaluateAnswerResponse>>
    ): Flow<Resource<FinalReviewResult>> = flow {
        emit(Resource.Loading())
        try {
            val scores = history.joinToString("\n") {
                "- Q: ${it.first.question.take(80)} | Score: ${it.second.score}/10"
            }
            val avgScore = if (history.isEmpty()) 0 else history.sumOf { it.second.score } / history.size
            val prompt = """
                You are reviewing a completed job interview for the role of $role.
                Here are the candidate's scores:
                $scores
                Average score: $avgScore/10

                Based on these results, reply ONLY with this JSON, no markdown, no extra text:
                {"overall_percentage": <0-100 integer>, "top_strengths": ["strength1", "strength2"], "top_weaknesses": ["weakness1", "weakness2"], "hiring_verdict": "<Hire|No Hire|Consider for Junior Role|Consider for Senior Role>"}
            """.trimIndent()

            val text = callOpenAI(prompt, maxTokens = 400)
            val json = extractJson(text)
            if (json != null) {
                val result = gson.fromJson(json, FinalReviewResult::class.java)
                emit(Resource.Success(result))
            } else {
                // Fallback: build from history data
                emit(Resource.Success(FinalReviewResult(
                    overallPercentage = avgScore * 10,
                    topStrengths = listOf("Completed the interview"),
                    topWeaknesses = listOf("Some answers need improvement"),
                    hiringVerdict = if (avgScore >= 7) "Hire" else if (avgScore >= 5) "Consider for Junior Role" else "No Hire"
                )))
            }
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "AI Service Error"))
        }
    }

    fun getRoleInfo(role: String): Flow<Resource<RoleInfoResult>> = flow {
        emit(Resource.Loading())
        try {
            val prompt = """
                You are a tech career advisor. For the role "$role", provide current information.
                Reply ONLY with this exact JSON, no markdown:
                {
                  "trends": ["trend1 in 1 sentence","trend2 in 1 sentence","trend3 in 1 sentence","trend4 in 1 sentence"],
                  "news": ["recent news headline 1","recent news headline 2","recent news headline 3"],
                  "faqs": [
                    {"question":"FAQ 1?","answer":"concise answer in 1-2 sentences"},
                    {"question":"FAQ 2?","answer":"concise answer in 1-2 sentences"},
                    {"question":"FAQ 3?","answer":"concise answer in 1-2 sentences"},
                    {"question":"FAQ 4?","answer":"concise answer in 1-2 sentences"},
                    {"question":"FAQ 5?","answer":"concise answer in 1-2 sentences"},
                    {"question":"FAQ 6?","answer":"concise answer in 1-2 sentences"},
                    {"question":"FAQ 7?","answer":"concise answer in 1-2 sentences"},
                    {"question":"FAQ 8?","answer":"concise answer in 1-2 sentences"}
                  ]
                }
            """.trimIndent()
            val text = callOpenAI(prompt, maxTokens = 1200)
            val json = extractJson(text)
            if (json != null) {
                emit(Resource.Success(gson.fromJson(json, RoleInfoResult::class.java)))
            } else {
                emit(Resource.Error("Could not load role info"))
            }
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Error"))
        }
    }

    fun getRoleGuide(request: RoleGuideRequest): Flow<Resource<RoleGuideResponse>> = flow {
        emit(Resource.Loading())
        try {
            val prompt = """
                Career guide for: ${request.role}. Reply ONLY with this JSON:
                {"description":"...","skills":["s1","s2"],"tools":["t1","t2"]}
            """.trimIndent()
            val fullText = callOpenAI(prompt, maxTokens = 400)
            val jsonText = extractJson(fullText)
            if (jsonText != null) {
                emit(Resource.Success(gson.fromJson(jsonText, RoleGuideResponse::class.java)))
            } else {
                emit(Resource.Error("AI returned invalid data format"))
            }
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "AI Service Error"))
        }
    }
}
