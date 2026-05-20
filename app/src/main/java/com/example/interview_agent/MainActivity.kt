package com.example.interview_agent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.interview_agent.data.remote.RetrofitClient
import com.example.interview_agent.data.repository.InterviewRepository
import com.example.interview_agent.data.util.ApiKeyManager
import com.example.interview_agent.ui.ApiKeyDialog
import com.example.interview_agent.ui.FeedbackScreen
import com.example.interview_agent.ui.FinalReviewScreen
import com.example.interview_agent.ui.InterviewSetupScreen
import com.example.interview_agent.ui.InterviewViewModel
import com.example.interview_agent.ui.QuestionScreen
import com.example.interview_agent.ui.RoleInfoScreen
import com.example.interview_agent.ui.RoleSelectionScreen
import com.example.interview_agent.ui.theme.Interview_AgentTheme

sealed class Screen(val route: String) {
    object RoleSelection : Screen("role_selection")
    object RoleInfo      : Screen("role_info")
    object Setup         : Screen("interview_setup")
    object Question      : Screen("question_screen")
    object Feedback      : Screen("feedback_screen")
    object FinalReview   : Screen("final_review")
}

class MainActivity : ComponentActivity() {

    private lateinit var apiKeyManager: ApiKeyManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        apiKeyManager = ApiKeyManager(this)
        enableEdgeToEdge()
        setContent {
            Interview_AgentTheme {
                val navController = rememberNavController()
                val repository = remember { InterviewRepository(RetrofitClient.api, apiKeyManager.getApiKey()) }
                val viewModel: InterviewViewModel = viewModel(
                    factory = InterviewViewModel.Factory(repository, apiKeyManager)
                )
                val uiState by viewModel.uiState.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }

                // Show API key dialog on first launch if no key is stored
                LaunchedEffect(Unit) {
                    if (!apiKeyManager.hasApiKey()) {
                        viewModel.showApiKeyDialog()
                    }
                }

                LaunchedEffect(uiState.error) {
                    uiState.error?.let {
                        snackbarHostState.showSnackbar(it)
                        viewModel.clearError()
                    }
                }

                // Global API key dialog (shown on 429 or manual settings tap)
                if (uiState.showApiKeyDialog) {
                    ApiKeyDialog(
                        currentKey = viewModel.getStoredApiKey(),
                        isRateLimited = uiState.error == null && uiState.showApiKeyDialog,
                        onConfirm = { key -> viewModel.saveApiKey(key) },
                        onDismiss = { viewModel.hideApiKeyDialog() }
                    )
                }

                // Handle transition to Final Review
                LaunchedEffect(uiState.isInterviewFinished, uiState.finalReview) {
                    if (uiState.isInterviewFinished && uiState.finalReview != null) {
                        navController.navigate(Screen.FinalReview.route) {
                            popUpTo(Screen.Question.route) { inclusive = true }
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Surface(
                        modifier = Modifier.padding(innerPadding),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        NavHost(navController = navController, startDestination = Screen.RoleSelection.route) {
                            composable(Screen.RoleSelection.route) {
                                RoleSelectionScreen(
                                    uiState = uiState,
                                    onRoleSelected = { viewModel.selectRole(it) },
                                    onContinue = {
                                        viewModel.fetchRoleInfo()
                                        navController.navigate(Screen.RoleInfo.route)
                                    },
                                    onOpenApiKeyDialog = { viewModel.showApiKeyDialog() }
                                )
                            }
                            composable(Screen.RoleInfo.route) {
                                RoleInfoScreen(
                                    uiState = uiState,
                                    onStartInterview = { navController.navigate(Screen.Setup.route) }
                                )
                            }
                            composable(Screen.Setup.route) {
                                InterviewSetupScreen(
                                    role = uiState.selectedRole,
                                    onStartInterview = { type, level, topics, count ->
                                        viewModel.startInterview(type, level, topics, count)
                                        navController.navigate(Screen.Question.route)
                                    }
                                )
                            }
                            composable(Screen.Question.route) {
                                QuestionScreen(
                                    uiState = uiState,
                                    onSubmitAnswer = { answer ->
                                        viewModel.evaluateAnswer(answer)
                                        navController.navigate(Screen.Feedback.route)
                                    },
                                    onStopQuiz = {
                                        viewModel.stopQuiz()
                                        navController.navigate(Screen.FinalReview.route) {
                                            popUpTo(Screen.Question.route) { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable(Screen.Feedback.route) {
                                FeedbackScreen(
                                    uiState = uiState,
                                    onNext = {
                                        if (uiState.currentQuestionNumber < uiState.totalQuestions) {
                                            viewModel.nextStep()
                                            navController.popBackStack(Screen.Question.route, false)
                                        } else {
                                            viewModel.nextStep() // Trigger final review
                                        }
                                    }
                                )
                            }
                            composable(Screen.FinalReview.route) {
                                FinalReviewScreen(
                                    uiState = uiState,
                                    onRestart = {
                                        navController.navigate(Screen.RoleSelection.route) {
                                            popUpTo(Screen.RoleSelection.route) { inclusive = true }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
