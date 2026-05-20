package com.example.interview_agent.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.*
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp

@Composable
fun RoleSelectionScreen(
    uiState: InterviewUiState,
    onRoleSelected: (String) -> Unit,
    onContinue: () -> Unit,
    onOpenApiKeyDialog: () -> Unit = {}
) {
    var customRole by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Select Your Target Role",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenApiKeyDialog) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "API Key Settings",
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = customRole,
            onValueChange = { 
                customRole = it
                onRoleSelected(it)
            },
            label = { Text("Type custom job role") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("Or choose from suggestions:", style = MaterialTheme.typography.labelLarge)

        if (uiState.isLoading) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(uiState.roles) { role ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { 
                                onRoleSelected(role)
                                customRole = ""
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (uiState.selectedRole == role) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(role, modifier = Modifier.weight(1f))
                            if (uiState.selectedRole == role) {
                                Icon(Icons.Default.Check, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = onContinue,
            enabled = uiState.selectedRole.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Continue")
        }

    }
}

@Composable
fun RoleInfoScreen(
    uiState: InterviewUiState,
    onStartInterview: () -> Unit
) {
    if (uiState.isRoleInfoLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text("Loading info for ${uiState.selectedRole}…", style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }

    val info = uiState.roleInfo

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(uiState.selectedRole, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Role Overview", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)

        Spacer(Modifier.height(20.dp))

        if (info != null) {
            // ── Trends ───────────────────────────────────────────────────────
            SectionCard(
                title = "🚀  Latest Trends",
                containerColor = Color(0xFFE3F2FD)
            ) {
                info.trends.forEach { trend ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text("▸ ", color = Color(0xFF1565C0), fontWeight = FontWeight.Bold)
                        Text(trend, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── News ─────────────────────────────────────────────────────────
            SectionCard(
                title = "📰  What's Happening",
                containerColor = Color(0xFFF3E5F5)
            ) {
                info.news.forEachIndexed { i, headline ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            "${i + 1}. ",
                            color = Color(0xFF6A1B9A),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(headline, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── FAQs ─────────────────────────────────────────────────────────
            var showAllFaqs by remember { mutableStateOf(false) }
            val visibleFaqs = if (showAllFaqs) info.faqs else info.faqs.take(3)

            SectionCard(
                title = "❓  Common Interview FAQs (${info.faqs.size})",
                containerColor = Color(0xFFFFF8E1)
            ) {
                visibleFaqs.forEachIndexed { i, faq ->
                    if (i > 0) {
                        Spacer(Modifier.height(8.dp))
                        Divider(color = Color(0xFFFFE082))
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        "Q: ${faq.question}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFF57F17)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "A: ${faq.answer}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (info.faqs.size > 3) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showAllFaqs = !showAllFaqs },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (showAllFaqs)
                                "▲  Show Less"
                            else
                                "▼  Show ${info.faqs.size - 3} More FAQs"
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onStartInterview,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Start Interview →")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SectionCard(
    title: String,
    containerColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterviewSetupScreen(
    role: String,
    onStartInterview: (String, String, List<String>, Int) -> Unit
) {
    var type by remember { mutableStateOf("technical") }
    var level by remember { mutableStateOf("beginner") }
    var weakTopicsInput by remember { mutableStateOf("") }
    var numQuestions by remember { mutableStateOf("20") }

    val types = listOf("technical", "behavioral", "mixed")
    val levels = listOf("beginner", "intermediate", "advanced")
    val questionCounts = listOf("10", "15", "20", "25", "30")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Setup Interview", style = MaterialTheme.typography.headlineSmall)
        Text(role, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(24.dp))

        DropdownSelector(label = "Interview Type", options = types, selected = type) { type = it }
        Spacer(modifier = Modifier.height(16.dp))

        DropdownSelector(label = "Experience Level", options = levels, selected = level) { level = it }
        Spacer(modifier = Modifier.height(16.dp))

        DropdownSelector(label = "Number of Questions", options = questionCounts, selected = numQuestions) { numQuestions = it }
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = weakTopicsInput,
            onValueChange = { weakTopicsInput = it },
            label = { Text("Weak Topics (comma separated)") },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("e.g. databases, apis, threading") }
        )

        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = {
                val topics = weakTopicsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                onStartInterview(type, level, topics, numQuestions.toIntOrNull() ?: 20)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Start Interview")
        }
    }
}

@Composable
fun QuestionScreen(
    uiState: InterviewUiState,
    onSubmitAnswer: (String) -> Unit,
    onStopQuiz: () -> Unit = {}
) {
    var answer by remember { mutableStateOf("") }
    var showStopDialog by remember { mutableStateOf(false) }
    val question = uiState.currentQuestion

    // Stop quiz confirmation dialog
    if (showStopDialog) {
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = { Text("Stop Interview?") },
            text = {
                Text("You've answered ${uiState.currentQuestionNumber - 1} of ${uiState.totalQuestions} questions. Your results so far will be reviewed.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStopDialog = false
                        onStopQuiz()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Stop & See Results")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopDialog = false }) {
                    Text("Continue")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (question != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Question ${uiState.currentQuestionNumber} of ${uiState.totalQuestions}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { showStopDialog = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("✕  Stop Quiz")
                }
            }

            LinearProgressIndicator(
                progress = { uiState.currentQuestionNumber.toFloat() / uiState.totalQuestions },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )

            Text(question.question, style = MaterialTheme.typography.headlineSmall)

            Row(modifier = Modifier.padding(vertical = 8.dp)) {
                AssistChip(onClick = {}, label = { Text(question.category) })
                Spacer(Modifier.width(8.dp))
                AssistChip(onClick = {}, label = { Text(question.difficulty) })
            }

            Spacer(modifier = Modifier.height(24.dp))
            OutlinedTextField(
                value = answer,
                onValueChange = { answer = it },
                label = { Text("Your Answer") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp),
                minLines = 5,
                maxLines = 12,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Default
                )
            )

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    onSubmitAnswer(answer)
                    answer = ""
                },
                enabled = answer.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Submit Answer")
            }
        }
    }
}

@Composable
fun FeedbackScreen(
    uiState: InterviewUiState,
    onNext: () -> Unit
) {
    val feedback = uiState.evaluation

    if (uiState.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else if (feedback == null) {
        // Safety net: evaluation failed — still let the user continue
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Evaluation unavailable", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text("The AI couldn't evaluate this answer. You can continue to the next question.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Spacer(Modifier.height(24.dp))
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
                Text(if (uiState.currentQuestionNumber < uiState.totalQuestions) "Next Question" else "See Final Review")
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("AI Feedback", style = MaterialTheme.typography.headlineMedium)

            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Score: ${feedback.score}/10",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            FeedbackSection("Strengths", feedback.strengths, MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(12.dp))
            FeedbackSection("Weaknesses", feedback.weaknesses, MaterialTheme.colorScheme.error)

            Spacer(modifier = Modifier.height(16.dp))
            Text("AI Recommended Better Version:", fontWeight = FontWeight.Bold)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    // Strip any markdown symbols Gemini may include
                    text = feedback.improvedAnswer
                        .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
                        .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
                        .replace(Regex("\\$(.+?)\\$"), "$1")
                        .trim(),
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (uiState.currentQuestionNumber < uiState.totalQuestions)
                        "Next Question"
                    else
                        "See Final Review"
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun FinalReviewScreen(
    uiState: InterviewUiState,
    onRestart: () -> Unit
) {
    if (uiState.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text("Generating your review...", style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }

    val review = uiState.finalReview ?: return

    // Verdict color
    val verdictColor = when {
        review.hiringVerdict.contains("No Hire", ignoreCase = true) -> Color(0xFFE53935)
        review.hiringVerdict.contains("Senior", ignoreCase = true)  -> Color(0xFF8E24AA)
        review.hiringVerdict.contains("Junior", ignoreCase = true)  -> Color(0xFFFB8C00)
        else -> Color(0xFF43A047) // Hire
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        Text("Interview Complete", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(uiState.selectedRole, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)

        Spacer(Modifier.height(24.dp))

        // Score circle
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Overall Score", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "${review.overallPercentage}%",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { review.overallPercentage / 100f },
                    modifier = Modifier.fillMaxWidth().height(10.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Hiring verdict banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = verdictColor)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    "Verdict: ${review.hiringVerdict}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Strengths
        if (review.topStrengths.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("✅  Strengths", fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    Spacer(Modifier.height(8.dp))
                    review.topStrengths.forEach { strength ->
                        Text("• $strength", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Weaknesses
        if (review.topWeaknesses.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("❌  Areas to Improve", fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                    Spacer(Modifier.height(8.dp))
                    review.topWeaknesses.forEach { weakness ->
                        Text("• $weakness", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Per-question breakdown
        if (uiState.interviewHistory.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Question Breakdown", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    uiState.interviewHistory.forEachIndexed { i, (q, e) ->
                        val scoreColor = when {
                            e.score >= 8 -> Color(0xFF43A047)
                            e.score >= 5 -> Color(0xFFFB8C00)
                            else -> Color(0xFFE53935)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Q${i + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.width(32.dp)
                            )
                            Text(
                                q.question.take(55) + if (q.question.length > 55) "…" else "",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${e.score}/10",
                                fontWeight = FontWeight.Bold,
                                color = scoreColor
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        Spacer(Modifier.height(8.dp))
        Button(onClick = onRestart, modifier = Modifier.fillMaxWidth()) {
            Text("Start New Interview")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun FeedbackSection(title: String, items: List<String>, color: Color) {
    Text(title, fontWeight = FontWeight.Bold, color = color)
    items.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
}

@Composable
fun ApiKeyDialog(
    currentKey: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    isRateLimited: Boolean = false
) {
    var keyInput by remember { mutableStateOf(currentKey) }
    var showKey by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
        title = { Text("OpenAI API Key") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isRateLimited) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Text(
                            "Your API key hit its quota limit. Enter a new key to continue.",
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    label = { Text("API Key") },
                    placeholder = { Text("AIza…") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { showKey = !showKey }) {
                            Text(if (showKey) "Hide" else "Show", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Get your key at platform.openai.com → API Keys",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(keyInput) },
                enabled = keyInput.isNotBlank()
            ) {
                Text("Save & Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelector(label: String, options: List<String>, selected: String, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(),
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { onSelected(it); expanded = false }) }
        }
    }
}
