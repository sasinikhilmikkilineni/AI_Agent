package com.example.interview_agent.data.util

import com.example.interview_agent.data.remote.dto.EvaluateAnswerResponse
import com.example.interview_agent.data.remote.dto.StartInterviewResponse

data class DemoEntry(
    val question: StartInterviewResponse,
    val evaluation: EvaluateAnswerResponse
)

object DemoDataProvider {

    val demoRole = "Android Developer"

    val entries: List<DemoEntry> = listOf(

        DemoEntry(
            question = StartInterviewResponse(
                question = "What is the difference between `LiveData` and `StateFlow` in Android, and when would you prefer one over the other?",
                category = "Architecture",
                difficulty = "medium",
                tips = listOf("Consider lifecycle awareness", "Think about coroutines integration")
            ),
            evaluation = EvaluateAnswerResponse(
                score = 8,
                strengths = listOf(
                    "Correctly identified that LiveData is lifecycle-aware out of the box",
                    "Mentioned StateFlow's integration with Kotlin coroutines"
                ),
                weaknesses = listOf(
                    "Could elaborate on StateFlow's replay and conflation behaviour",
                    "Missed mentioning SharedFlow for one-time events"
                ),
                improvedAnswer = "LiveData is lifecycle-aware and ideal for UI-bound observers in Activities and Fragments. StateFlow, part of Kotlin coroutines, offers more flexibility — it works in any coroutine scope, supports transformation operators, and is preferred in ViewModel with Compose. Use LiveData for simpler cases; StateFlow when you need a reactive stream with full coroutine power."
            )
        ),

        DemoEntry(
            question = StartInterviewResponse(
                question = "Explain the Android Activity lifecycle. Which callbacks would you use to save and restore UI state?",
                category = "Android Fundamentals",
                difficulty = "easy",
                tips = listOf("Draw the lifecycle diagram mentally", "Distinguish instance state from persistent state")
            ),
            evaluation = EvaluateAnswerResponse(
                score = 9,
                strengths = listOf(
                    "Correctly listed all major lifecycle methods in order",
                    "Properly distinguished onSaveInstanceState from onPause for saving data"
                ),
                weaknesses = listOf(
                    "Did not mention ViewModel as a better alternative for UI state survival"
                ),
                improvedAnswer = "The Activity lifecycle goes: onCreate → onStart → onResume (running) → onPause → onStop → onDestroy. To save transient UI state use onSaveInstanceState / onRestoreInstanceState for small data. For larger state that survives configuration changes, use ViewModel which stays alive across rotations without needing manual save/restore."
            )
        ),

        DemoEntry(
            question = StartInterviewResponse(
                question = "How does Jetpack Compose recomposition work? How do you prevent unnecessary recompositions?",
                category = "Jetpack Compose",
                difficulty = "hard",
                tips = listOf("Think about stability and skippability", "Consider remember and derivedStateOf")
            ),
            evaluation = EvaluateAnswerResponse(
                score = 7,
                strengths = listOf(
                    "Good explanation of how Compose tracks state reads",
                    "Mentioned `remember` to cache values across recompositions"
                ),
                weaknesses = listOf(
                    "Did not mention `@Stable` / `@Immutable` annotations for stable classes",
                    "Missed `derivedStateOf` for computed state that depends on other state"
                ),
                improvedAnswer = "Compose recomposes only the composables that read changed state. To avoid unnecessary recompositions: use `remember` to cache expensive calculations, use `derivedStateOf` for values derived from state, mark data classes with `@Stable` or `@Immutable` so Compose can skip them when inputs haven't changed, and avoid passing lambdas that capture unstable references."
            )
        ),

        DemoEntry(
            question = StartInterviewResponse(
                question = "What is Dependency Injection and how does Hilt simplify it in Android?",
                category = "Architecture",
                difficulty = "medium",
                tips = listOf("Explain the problem DI solves first", "Mention @HiltAndroidApp and @Inject")
            ),
            evaluation = EvaluateAnswerResponse(
                score = 8,
                strengths = listOf(
                    "Clearly explained DI as providing dependencies from outside rather than creating them inside",
                    "Correctly described Hilt's component hierarchy"
                ),
                weaknesses = listOf(
                    "Could have mentioned how Hilt reduces boilerplate compared to manual Dagger setup"
                ),
                improvedAnswer = "Dependency Injection means a class receives its dependencies rather than creating them, making code testable and modular. Hilt, built on Dagger, automates this in Android — you annotate your Application with @HiltAndroidApp, mark injection points with @Inject, and define bindings in @Module classes. Hilt generates the component graph at compile time and scopes dependencies to the right Android lifecycle (Activity, ViewModel, etc.)."
            )
        ),

        DemoEntry(
            question = StartInterviewResponse(
                question = "How would you optimise a RecyclerView that displays a large list of images fetched from the network?",
                category = "Performance",
                difficulty = "hard",
                tips = listOf("Think about image loading libraries", "Consider DiffUtil and pagination")
            ),
            evaluation = EvaluateAnswerResponse(
                score = 9,
                strengths = listOf(
                    "Recommended Coil/Glide for async image loading with caching",
                    "Mentioned DiffUtil to minimise list updates and avoid full redraws",
                    "Suggested Paging 3 for paginated loading"
                ),
                weaknesses = listOf(
                    "Could mention ViewHolder pattern and avoiding heavy work in onBindViewHolder"
                ),
                improvedAnswer = "Use Coil or Glide for network image loading — they handle disk/memory caching and cancel requests when views are recycled. Use ListAdapter with DiffUtil so only changed items are redrawn. Implement Paging 3 to load data in pages rather than all at once. Keep onBindViewHolder lightweight — no network calls or heavy computation. Use fixed item sizes where possible to avoid layout recalculations."
            )
        )
    )

    val finalReview = """
Overall Score: 82% (41/50)

Strengths: Strong grasp of Android architecture patterns, confident with Jetpack Compose and lifecycle management. Demonstrates practical knowledge of performance optimisation tools like DiffUtil and image loading libraries.

Areas to Improve: Deepen knowledge of Kotlin coroutines advanced operators (SharedFlow, conflation). Practice articulating Hilt/Dagger compile-time advantages. Study @Stable and @Immutable annotations for Compose performance.

Hiring Recommendation: HIRE — This candidate shows solid mid-level Android expertise and communicates technical concepts clearly. Ready for a mid-to-senior Android Developer role with some mentorship on advanced coroutines and DI internals.
    """.trimIndent()
}
