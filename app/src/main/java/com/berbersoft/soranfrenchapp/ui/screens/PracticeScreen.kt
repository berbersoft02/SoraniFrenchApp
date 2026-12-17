package com.berbersoft.soranfrenchapp.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.berbersoft.soranfrenchapp.data.*
import com.berbersoft.soranfrenchapp.ui.theme.*
import kotlin.random.Random
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@Composable
fun PracticeScreen(
    lessonId: String,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ttsManager = remember { TextToSpeechManager.getInstance(context) }
    var currentExercise by remember { mutableStateOf<Exercise?>(null) }
    var exerciseResults by remember { mutableStateOf<List<ExerciseResult>>(emptyList()) }
    var recentItemIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedAnswer by remember { mutableStateOf<String?>(null) }
    var showExplanation by remember { mutableStateOf(false) }
    var isAnswerCorrect by remember { mutableStateOf(false) }
    var showProgressDialog by remember { mutableStateOf(false) }
    val progressSnapshot by DailyGoalManager.snapshotFlow.collectAsState()
    val masteredIds by LessonProgressManager.masteredIds.collectAsState()
    val lessonStats = remember(lessonId, masteredIds) {
        LessonMasteryEngine.calculateLessonProgress(lessonId, masteredIds)
    }

    val sessionSummary = remember(exerciseResults) {
        LearningProgressEngine.calculateSessionStats(exerciseResults)
    }

    LaunchedEffect(lessonId) {
        val initialExercise = generateExercise(
            lessonId = lessonId,
            recentItemIds = emptyList(),
            masteredIds = masteredIds
        )
        currentExercise = initialExercise
        recentItemIds = listOf(initialExercise.vocabularyItem.id)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (exerciseResults.isNotEmpty()) {
                    DailyGoalManager.recordSessionCompleted(exerciseResults)
                }
                navController.navigateUp()
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }

            Text(
                text = "Practice",
                style = MaterialTheme.typography.headlineMedium
            )

            IconButton(onClick = { showProgressDialog = true }) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "Progress"
                )
            }
        }

        // Live session & daily goal summary strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (sessionSummary.totalAnswered == 0) {
                    "Session ready"
                } else {
                    "Score: ${sessionSummary.correctCount}/${sessionSummary.totalAnswered} (${sessionSummary.accuracyPercent}%)"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Daily: ${progressSnapshot.dailyProgress}/${progressSnapshot.dailyGoal} • Mastered: ${lessonStats.masteredCount}/${lessonStats.totalCount}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Exercise Content
        currentExercise?.let { exercise ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                when (exercise.type) {
                    ExerciseType.MULTIPLE_CHOICE -> MultipleChoiceExercise(
                        exercise = exercise,
                        selectedAnswer = selectedAnswer,
                        onAnswerSelected = { answer -> selectedAnswer = answer },
                        showExplanation = showExplanation,
                        isCorrect = isAnswerCorrect,
                        onSpeakFrench = { ttsManager.speakFrench(exercise.vocabularyItem.french) }
                    )
                    ExerciseType.TRANSLATION -> TranslationExercise(
                        exercise = exercise,
                        answer = selectedAnswer ?: "",
                        onAnswerChange = { answer -> selectedAnswer = answer },
                        showExplanation = showExplanation,
                        isCorrect = isAnswerCorrect,
                        onSpeakFrench = { ttsManager.speakFrench(exercise.vocabularyItem.french) }
                    )
                    ExerciseType.MATCHING -> MatchingExercise(
                        exercise = exercise,
                        selectedAnswer = selectedAnswer,
                        onAnswerSelected = { answer -> selectedAnswer = answer },
                        showExplanation = showExplanation,
                        isCorrect = isAnswerCorrect,
                        onSpeakFrench = { ttsManager.speakFrench(exercise.vocabularyItem.french) }
                    )
                }

                if (showExplanation) {
                    Spacer(modifier = Modifier.height(16.dp))
                    AnswerExplanation(vocabularyItem = exercise.vocabularyItem)
                }
            }

            // Bottom Buttons
            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                Button(
                    onClick = {
                        if (!showExplanation) {
                            // Check answer
                            isAnswerCorrect = checkAnswer(exercise, selectedAnswer)
                            showExplanation = true
                            
                            // Record result
                            exerciseResults = exerciseResults + ExerciseResult(
                                exerciseId = exercise.id,
                                vocabularyItem = exercise.vocabularyItem,
                                exerciseType = exercise.type,
                                isCorrect = isAnswerCorrect,
                                userAnswer = selectedAnswer
                            )

                            // Update daily goal, streak, and lesson mastery
                            DailyGoalManager.recordAnswer(isAnswerCorrect)
                            LessonProgressManager.recordAnswer(
                                wordId = exercise.vocabularyItem.id,
                                isCorrect = isAnswerCorrect
                            )
                        } else {
                            // Next exercise
                            val nextExercise = generateExercise(
                                lessonId = lessonId,
                                recentItemIds = recentItemIds,
                                masteredIds = LessonProgressManager.masteredIds.value
                            )
                            currentExercise = nextExercise
                            recentItemIds = (recentItemIds + nextExercise.vocabularyItem.id).takeLast(5)
                            selectedAnswer = null
                            showExplanation = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = selectedAnswer != null || showExplanation
                ) {
                    Text(
                        text = if (!showExplanation) "Check Answer" else "Next Exercise",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }

    if (showProgressDialog) {
        PracticeProgressDialog(
            summary = sessionSummary,
            snapshot = progressSnapshot,
            onDismiss = { showProgressDialog = false },
            onFinishSession = {
                if (exerciseResults.isNotEmpty()) {
                    DailyGoalManager.recordSessionCompleted(exerciseResults)
                }
                showProgressDialog = false
                navController.navigateUp()
            }
        )
    }
}

@Composable
private fun PracticeProgressDialog(
    summary: SessionSummary,
    snapshot: ProgressSnapshot,
    onDismiss: () -> Unit,
    onFinishSession: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Session Progress") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Answered: ${summary.totalAnswered}",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "Correct: ${summary.correctCount} (${summary.accuracyPercent}%)",
                    style = MaterialTheme.typography.bodyLarge
                )
                if (summary.isPerfect) {
                    Text(
                        text = "Perfect session so far!",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = "Daily Goal: ${snapshot.dailyProgress} / ${snapshot.dailyGoal}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Current Streak: ${snapshot.currentStreak} ${if (snapshot.currentStreak == 1) "day" else "days"}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onFinishSession) {
                Text("Finish Session")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Continue")
            }
        }
    )
}

@Composable
private fun ExercisePromptHeader(
    title: String,
    frenchWord: String,
    onSpeakFrench: () -> Unit
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
    )

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = frenchWord,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        FilledTonalIconButton(onClick = onSpeakFrench) {
            Icon(
                imageVector = Icons.Default.VolumeUp,
                contentDescription = "Listen to French pronunciation"
            )
        }
    }
}

@Composable
fun MultipleChoiceExercise(
    exercise: Exercise,
    selectedAnswer: String?,
    onAnswerSelected: (String) -> Unit,
    showExplanation: Boolean,
    isCorrect: Boolean,
    onSpeakFrench: () -> Unit = {}
) {
    Column {
        ExercisePromptHeader(
            title = "Choose the correct translation:",
            frenchWord = exercise.vocabularyItem.french,
            onSpeakFrench = onSpeakFrench
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        exercise.options.forEach { option ->
            val isSelected = option == selectedAnswer
            val isCorrectAnswer = option == exercise.vocabularyItem.kurdish
            
            val backgroundColor = when {
                !showExplanation -> if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                isCorrectAnswer -> MaterialTheme.colorScheme.primaryContainer
                isSelected -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surface
            }
            
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable(enabled = !showExplanation) { onAnswerSelected(option) },
                colors = CardDefaults.cardColors(containerColor = backgroundColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.RadioButtonChecked,
                            contentDescription = null,
                            tint = if (showExplanation && !isCorrectAnswer) 
                                MaterialTheme.colorScheme.error 
                            else MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.RadioButtonUnchecked,
                            contentDescription = null
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TranslationExercise(
    exercise: Exercise,
    answer: String,
    onAnswerChange: (String) -> Unit,
    showExplanation: Boolean,
    isCorrect: Boolean,
    onSpeakFrench: () -> Unit = {}
) {
    Column {
        ExercisePromptHeader(
            title = "Translate to Kurdish:",
            frenchWord = exercise.vocabularyItem.french,
            onSpeakFrench = onSpeakFrench
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        OutlinedTextField(
            value = answer,
            onValueChange = { if (!showExplanation) onAnswerChange(it) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Your translation") },
            supportingText = { Text("Accepts Sorani script, transliteration, or English") },
            enabled = !showExplanation,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = when {
                    !showExplanation -> MaterialTheme.colorScheme.primary
                    isCorrect -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.error
                },
                unfocusedBorderColor = when {
                    !showExplanation -> MaterialTheme.colorScheme.outline
                    isCorrect -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.error
                }
            )
        )
    }
}

@Composable
fun MatchingExercise(
    exercise: Exercise,
    selectedAnswer: String?,
    onAnswerSelected: (String) -> Unit,
    showExplanation: Boolean,
    isCorrect: Boolean,
    onSpeakFrench: () -> Unit = {}
) {
    Column {
        ExercisePromptHeader(
            title = "Match the correct translation:",
            frenchWord = exercise.vocabularyItem.french,
            onSpeakFrench = onSpeakFrench
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        exercise.options.forEach { option ->
            val isSelected = option == selectedAnswer
            val isCorrectAnswer = option == exercise.vocabularyItem.kurdish
            
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable(enabled = !showExplanation) { onAnswerSelected(option) },
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        !showExplanation -> if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        isCorrectAnswer -> MaterialTheme.colorScheme.primaryContainer
                        isSelected -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surface
                    }
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}

@Composable
fun AnswerExplanation(vocabularyItem: VocabularyItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Explanation",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Kurdish:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                    Text(
                        text = vocabularyItem.kurdish,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Pronunciation:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                    Text(
                        text = vocabularyItem.pronunciation,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            
            if (vocabularyItem.example.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "Example:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
                
                Text(
                    text = vocabularyItem.example,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

private fun generateExercise(
    lessonId: String,
    recentItemIds: List<String> = emptyList(),
    masteredIds: Set<String> = emptySet()
): Exercise {
    val vocabularyItems = DummyData.getVocabularyForLesson(lessonId)
    val pool = if (vocabularyItems.isNotEmpty()) vocabularyItems else DummyData.getAllVocabulary()
    return ExerciseEngine.generateExercise(
        vocabularyItems = pool,
        recentItemIds = recentItemIds,
        masteredIds = masteredIds
    )
}

private fun checkAnswer(exercise: Exercise, answer: String?): Boolean {
    return ExerciseEngine.checkAnswer(exercise, answer)
}
