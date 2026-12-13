package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiStudyMode
import com.example.data.CurriculumCatalog
import com.example.data.QuizAttempt
import com.example.data.StudentProfile
import com.example.viewmodel.ChatMessageItem
import com.example.viewmodel.QuizUiState

@Composable
fun AiAssistantScreen(
    profile: StudentProfile?,
    selectedMode: AiStudyMode,
    selectedLanguage: String,
    messages: List<ChatMessageItem>,
    isGeneratingChat: Boolean,
    quizState: QuizUiState,
    quizHistory: List<QuizAttempt>,
    onSelectMode: (AiStudyMode) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onSendPrompt: (String, Bitmap?) -> Unit,
    onClearChat: () -> Unit,
    onSaveNote: (title: String, subject: String, content: String, mode: AiStudyMode) -> Unit,
    onGenerateQuiz: (studentClass: String, board: String, subject: String, topic: String, count: Int, language: String) -> Unit,
    onSelectQuizOption: (Int, Int) -> Unit,
    onNextQuizQuestion: () -> Unit,
    onResetQuiz: () -> Unit
) {
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-tab switcher: AI Chat vs Mock Tests & Quizzes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf("AI Study Chat", "Quizzes & Mock Tests").forEachIndexed { idx, label ->
                val active = selectedSubTab == idx
                Surface(
                    onClick = { selectedSubTab = idx },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(if (idx == 0) "ai_tab_chat" else "ai_tab_quiz")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (selectedSubTab == 0) {
            AiChatBody(
                selectedMode = selectedMode,
                selectedLanguage = selectedLanguage,
                messages = messages,
                isGenerating = isGeneratingChat,
                onSelectMode = onSelectMode,
                onSelectLanguage = onSelectLanguage,
                onSendPrompt = onSendPrompt,
                onClearChat = onClearChat,
                onSaveNote = onSaveNote
            )
        } else {
            QuizSection(
                profile = profile,
                quizState = quizState,
                quizHistory = quizHistory,
                defaultLanguage = selectedLanguage,
                onGenerateQuiz = onGenerateQuiz,
                onSelectOption = onSelectQuizOption,
                onNextQuestion = onNextQuizQuestion,
                onResetQuiz = onResetQuiz
            )
        }
    }
}

@Composable
private fun AiChatBody(
    selectedMode: AiStudyMode,
    selectedLanguage: String,
    messages: List<ChatMessageItem>,
    isGenerating: Boolean,
    onSelectMode: (AiStudyMode) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onSendPrompt: (String, Bitmap?) -> Unit,
    onClearChat: () -> Unit,
    onSaveNote: (String, String, String, AiStudyMode) -> Unit
) {
    val context = LocalContext.current
    var inputText by rememberSaveable { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val listState = rememberLazyListState()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val decoded = BitmapFactory.decodeStream(stream)
                    if (decoded != null) {
                        attachedBitmap = scaleDownBitmap(decoded, maxSide = 1024)
                    }
                }
            } catch (_: Exception) {
                // Ignore unreadable URI
            }
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Mode Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AiStudyMode.entries) { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { onSelectMode(mode) },
                    label = { Text(mode.label) }
                )
            }
        }

        // Language Pills + Clear Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CurriculumCatalog.languages.forEach { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { onSelectLanguage(lang) },
                        label = { Text(if (lang == "Hindi") "हिन्दी" else lang) }
                    )
                }
            }
            if (messages.isNotEmpty()) {
                IconButton(
                    onClick = onClearChat,
                    enabled = !isGenerating
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear conversation",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Chat Message List or Starter Prompts
        if (messages.isEmpty()) {
            val starters = listOf(
                Triple("Solve Maths Step-by-Step", AiStudyMode.MATHS, "Solve 2x² + 5x - 3 = 0 step by step using quadratic formula."),
                Triple("Explain Physics Concept", AiStudyMode.SCIENCE, "Explain Ohm's Law and difference between series and parallel resistors with formulas."),
                Triple("हिन्दी में शॉर्ट नोट्स", AiStudyMode.SHORT_NOTES, "प्रकाश संश्लेषण (Photosynthesis) पर बोर्ड परीक्षा के लिए संक्षिप्त नोट्स बनाइए।"),
                Triple("Chemistry Equations", AiStudyMode.SCIENCE, "Explain oxidation and reduction (redox reactions) with 3 balanced examples for Class 10/12.")
            )
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Tutor",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Your Free 24×7 AI Study Tutor",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Type a doubt, paste notes to summarize, or attach a question photo from your gallery.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
                item {
                    Text(
                        text = "Try a Quick Prompt",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(starters) { (title, mode, promptText) ->
                    Card(
                        onClick = {
                            onSelectMode(mode)
                            if (title.contains("हिन्दी")) onSelectLanguage("Hindi")
                            onSendPrompt(promptText, null)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = promptText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubbleCard(
                        message = msg,
                        onSaveToNotes = {
                            val titleLine = msg.text.lineSequence()
                                .firstOrNull { it.isNotBlank() }
                                ?.replace("#", "")
                                ?.replace("*", "")
                                ?.trim()
                                ?.take(60)
                                ?: "AI Study Notes"
                            onSaveNote(titleLine, "AI Tutor", msg.text, selectedMode)
                        }
                    )
                }
            }
        }

        // Attached Image Preview
        if (attachedBitmap != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = attachedBitmap!!.asImageBitmap(),
                    contentDescription = "Attached question photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Question photo attached",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { attachedBitmap = null }) {
                    Icon(Icons.Default.Close, contentDescription = "Remove attached photo")
                }
            }
        }

        // Message Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isGenerating,
                    modifier = Modifier.testTag("ai_attach_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "Attach question image",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(selectedMode.hint, style = MaterialTheme.typography.bodyMedium) },
                    maxLines = 4,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val toSend = inputText
                        val img = attachedBitmap
                        inputText = ""
                        attachedBitmap = null
                        onSendPrompt(toSend, img)
                    },
                    enabled = !isGenerating && (inputText.isNotBlank() || attachedBitmap != null),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (!isGenerating && (inputText.isNotBlank() || attachedBitmap != null)) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .testTag("ai_send_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send question",
                            tint = if (inputText.isNotBlank() || attachedBitmap != null) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleCard(
    message: ChatMessageItem,
    onSaveToNotes: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.fromUser) Alignment.End else Alignment.Start
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (message.fromUser) 20.dp else 6.dp,
                bottomEnd = if (message.fromUser) 6.dp else 20.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    message.error -> MaterialTheme.colorScheme.errorContainer
                    message.fromUser -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surface
                }
            ),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (message.modeLabel.isNotBlank()) {
                    Text(
                        text = if (message.hasImageAttachment) "${message.modeLabel} • Photo" else message.modeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            message.error -> MaterialTheme.colorScheme.onErrorContainer
                            message.fromUser -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            else -> MaterialTheme.colorScheme.secondary
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                if (message.streaming && message.text.isBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Padhai Hub AI is thinking...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = when {
                            message.error -> MaterialTheme.colorScheme.onErrorContainer
                            message.fromUser -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                if (!message.fromUser && !message.streaming && !message.error && message.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onSaveToNotes) {
                            Icon(
                                imageVector = Icons.Default.BookmarkAdd,
                                contentDescription = "Save answer as note",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save to Notes")
                        }
                    }
                }
            }
        }
    }
}

private fun scaleDownBitmap(bitmap: Bitmap, maxSide: Int): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= maxSide && height <= maxSide) return bitmap
    val ratio = minOf(maxSide.toFloat() / width, maxSide.toFloat() / height)
    return Bitmap.createScaledBitmap(
        bitmap,
        (width * ratio).toInt().coerceAtLeast(1),
        (height * ratio).toInt().coerceAtLeast(1),
        true
    )
}
