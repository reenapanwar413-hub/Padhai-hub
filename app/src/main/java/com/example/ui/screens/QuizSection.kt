package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CurriculumCatalog
import com.example.data.QuizAttempt
import com.example.data.StudentProfile
import com.example.ui.components.EmptyStateBanner
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SuccessEmerald
import com.example.viewmodel.QuizUiState

@Composable
fun QuizSection(
    profile: StudentProfile?,
    quizState: QuizUiState,
    quizHistory: List<QuizAttempt>,
    defaultLanguage: String,
    onGenerateQuiz: (studentClass: String, board: String, subject: String, topic: String, count: Int, language: String) -> Unit,
    onSelectOption: (Int, Int) -> Unit,
    onNextQuestion: () -> Unit,
    onResetQuiz: () -> Unit
) {
    var selectedClass by rememberSaveable { mutableStateOf(profile?.studentClass ?: "Class 10") }
    var selectedSubject by rememberSaveable { mutableStateOf("Science") }
    var topic by rememberSaveable { mutableStateOf("") }
    var questionCount by rememberSaveable { mutableIntStateOf(5) }
    var language by rememberSaveable { mutableStateOf(defaultLanguage) }

    when (quizState) {
        is QuizUiState.Setup -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Quiz,
                                    contentDescription = "AI Quiz Generator",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "AI Mock Test & MCQ Generator",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            Text("Class", style = MaterialTheme.typography.labelMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CurriculumCatalog.classes) { cls ->
                                    FilterChip(
                                        selected = selectedClass == cls,
                                        onClick = { selectedClass = cls },
                                        label = { Text(cls) }
                                    )
                                }
                            }

                            Text("Subject", style = MaterialTheme.typography.labelMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CurriculumCatalog.commonSubjects) { subj ->
                                    FilterChip(
                                        selected = selectedSubject == subj,
                                        onClick = { selectedSubject = subj },
                                        label = { Text(subj) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = topic,
                                onValueChange = { topic = it },
                                label = { Text("Chapter or Topic (e.g., Electricity, Trigonometry)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_topic_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Questions:", style = MaterialTheme.typography.labelMedium)
                                listOf(5, 8, 10).forEach { cnt ->
                                    FilterChip(
                                        selected = questionCount == cnt,
                                        onClick = { questionCount = cnt },
                                        label = { Text("$cnt MCQs") }
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CurriculumCatalog.languages.forEach { lang ->
                                    FilterChip(
                                        selected = language == lang,
                                        onClick = { language = lang },
                                        label = { Text(if (lang == "Hindi") "हिन्दी" else lang) }
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onGenerateQuiz(
                                        selectedClass,
                                        profile?.board ?: "CBSE",
                                        selectedSubject,
                                        topic,
                                        questionCount,
                                        language
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("generate_quiz_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate Practice Quiz")
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Recent Mock Test Scores",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (quizHistory.isEmpty()) {
                    item {
                        EmptyStateBanner(
                            icon = Icons.Default.EmojiEvents,
                            title = "No quizzes completed yet",
                            subtitle = "Generate an AI practice quiz above to test your exam readiness!"
                        )
                    }
                } else {
                    items(quizHistory.take(10), key = { it.id }) { attempt ->
                        val pct = if (attempt.totalQuestions > 0) (attempt.score * 100) / attempt.totalQuestions else 0
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${attempt.subject} • ${attempt.topic}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${attempt.studentClass} • ${attempt.language}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (pct >= 70) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${attempt.score}/${attempt.totalQuestions} ($pct%)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (pct >= 70) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        is QuizUiState.Generating -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Creating your $selectedSubject mock test...",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Crafting exam-style MCQs with step-by-step explanations.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        is QuizUiState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = "Quiz error",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = quizState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onResetQuiz) {
                    Text("Back to Quiz Setup")
                }
            }
        }

        is QuizUiState.Active -> {
            val q = quizState.quiz.questions[quizState.currentIndex]
            val selectedOpt = quizState.selectedAnswers[quizState.currentIndex]
            val revealed = quizState.currentIndex in quizState.revealedAnswers
            val progress = (quizState.currentIndex + 1).toFloat() / quizState.quiz.questions.size.toFloat()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Question ${quizState.currentIndex + 1} of ${quizState.quiz.questions.size}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedButton(onClick = onResetQuiz) { Text("Quit") }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = q.question,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }

                items(q.options.indices.toList()) { optIdx ->
                    val optionText = q.options[optIdx]
                    val isSelected = selectedOpt == optIdx
                    val isCorrect = optIdx == q.correctIndex
                    val borderColor = when {
                        !revealed -> MaterialTheme.colorScheme.outlineVariant
                        isCorrect -> SuccessEmerald
                        isSelected && !isCorrect -> ErrorCrimson
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    val bgColor = when {
                        !revealed -> MaterialTheme.colorScheme.surface
                        isCorrect -> SuccessEmerald.copy(alpha = 0.14f)
                        isSelected && !isCorrect -> ErrorCrimson.copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.surface
                    }

                    Card(
                        onClick = { onSelectOption(quizState.currentIndex, optIdx) },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, borderColor),
                        colors = CardDefaults.cardColors(containerColor = bgColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${'A' + optIdx}.",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            if (revealed && isCorrect) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Correct option",
                                    tint = SuccessEmerald
                                )
                            }
                        }
                    }
                }

                if (revealed) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Explanation",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = q.explanation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = onNextQuestion,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text(
                                if (quizState.currentIndex == quizState.quiz.questions.lastIndex) {
                                    "Finish & Save Score"
                                } else {
                                    "Next Question"
                                }
                            )
                        }
                    }
                }
            }
        }

        is QuizUiState.Completed -> {
            val total = quizState.quiz.questions.size
            val pct = if (total > 0) (quizState.score * 100) / total else 0
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "Quiz completed",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "${quizState.score} / $total",
                    style = MaterialTheme.typography.displayLarge.copy(fontFamily = SpaceGroteskFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "$pct% Accuracy • ${quizState.quiz.subject}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when {
                        pct >= 80 -> "Outstanding! You're board-exam ready on this topic."
                        pct >= 50 -> "Good effort! Review the explanations and try another set."
                        else -> "Great practice! Use AI Short Notes to strengthen this chapter."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onResetQuiz,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Take Another Mock Test")
                }
            }
        }
    }
}
