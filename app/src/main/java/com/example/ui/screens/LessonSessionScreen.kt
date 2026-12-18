package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ExerciseType
import com.example.model.LessonExercise
import com.example.ui.ActiveLessonUiState
import com.example.ui.TtsUiState
import com.example.ui.components.AiVoicePlayerCard
import com.example.ui.components.ArticleBadge
import com.example.ui.components.AudioRecorderControl
import com.example.ui.components.GermanUmlautBar
import com.example.ui.components.LevelBadge
import com.example.ui.components.VoiceEvaluationCard
import com.example.ui.theme.ArticleDasColor
import com.example.ui.theme.ArticleDerColor
import com.example.ui.theme.ArticleDieColor
import com.example.ui.theme.EasyGreen
import com.example.ui.theme.EasyGreenBg

@Composable
fun LessonSessionScreen(
    state: ActiveLessonUiState,
    ttsState: TtsUiState,
    isPlayingAudio: Boolean,
    isRecording: Boolean,
    amplitude: Float,
    onClose: () -> Unit,
    onPlayVoice: (String, Boolean) -> Unit,
    onSelectOption: (String) -> Unit,
    onTypedChange: (String) -> Unit,
    onAppendChar: (String) -> Unit,
    onSubmitDictation: () -> Unit,
    onToggleRecord: () -> Unit,
    onRetryAudio: () -> Unit,
    onFlashcardContinue: () -> Unit,
    onNextStep: () -> Unit
) {
    BackHandler { onClose() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (state.isFinished) {
                LessonCompletionContent(
                    state = state,
                    onDone = onClose
                )
            } else {
                val exercise = state.currentExercise
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    // Top Progress Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("close_lesson_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Salir de la lección"
                            )
                        }
                        LinearProgressIndicator(
                            progress = {
                                val total = state.exercises.size.coerceAtLeast(1)
                                (state.currentIndex + 1).toFloat() / total.toFloat()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "${state.currentIndex + 1}/${state.exercises.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (exercise != null) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = exercise.type.labelEs,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                LevelBadge(level = state.lesson.level)
                            }

                            when (exercise.type) {
                                ExerciseType.FLASHCARD -> FlashcardBody(
                                    exercise = exercise,
                                    ttsState = ttsState,
                                    isPlayingAudio = isPlayingAudio,
                                    onPlayVoice = onPlayVoice
                                )

                                ExerciseType.MULTIPLE_CHOICE -> MultipleChoiceBody(
                                    exercise = exercise,
                                    selectedOption = state.selectedOption,
                                    answeredCorrectly = state.answeredCorrectly,
                                    ttsState = ttsState,
                                    isPlayingAudio = isPlayingAudio,
                                    onPlayVoice = onPlayVoice,
                                    onSelectOption = onSelectOption
                                )

                                ExerciseType.ARTICLE_PICKER -> ArticlePickerBody(
                                    exercise = exercise,
                                    selectedOption = state.selectedOption,
                                    answeredCorrectly = state.answeredCorrectly,
                                    ttsState = ttsState,
                                    isPlayingAudio = isPlayingAudio,
                                    onPlayVoice = onPlayVoice,
                                    onSelectOption = onSelectOption
                                )

                                ExerciseType.LISTEN_WRITE -> ListenWriteBody(
                                    exercise = exercise,
                                    state = state,
                                    ttsState = ttsState,
                                    isPlayingAudio = isPlayingAudio,
                                    onPlayVoice = onPlayVoice,
                                    onTypedChange = onTypedChange,
                                    onAppendChar = onAppendChar,
                                    onSubmitDictation = onSubmitDictation
                                )

                                ExerciseType.LISTEN_SPEAK -> ListenSpeakBody(
                                    exercise = exercise,
                                    state = state,
                                    ttsState = ttsState,
                                    isPlayingAudio = isPlayingAudio,
                                    isRecording = isRecording,
                                    amplitude = amplitude,
                                    onPlayVoice = onPlayVoice,
                                    onToggleRecord = onToggleRecord,
                                    onRetryAudio = onRetryAudio
                                )
                            }
                        }

                        // Bottom Action Bar
                        Spacer(modifier = Modifier.height(12.dp))
                        when {
                            exercise.type == ExerciseType.FLASHCARD -> {
                                Button(
                                    onClick = onFlashcardContinue,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("flashcard_continue_button")
                                ) {
                                    Text("Ya la aprendí · Continuar")
                                }
                            }
                            state.answeredCorrectly != null -> {
                                Button(
                                    onClick = onNextStep,
                                    shape = MaterialTheme.shapes.medium,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (state.answeredCorrectly) EasyGreen else MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("next_exercise_button")
                                ) {
                                    Text(
                                        if (state.currentIndex == state.exercises.lastIndex) "Finalizar lección"
                                        else "Siguiente ejercicio"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardBody(
    exercise: LessonExercise,
    ttsState: TtsUiState,
    isPlayingAudio: Boolean,
    onPlayVoice: (String, Boolean) -> Unit
) {
    val word = exercise.word
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArticleBadge(article = word.article)
                Text(
                    text = word.category,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = word.fullGerman,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (word.phonetic.isNotBlank()) {
                Text(
                    text = "Pronunciación aprox.: /${word.phonetic}/",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = word.spanish,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (word.exampleDe.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = word.exampleDe,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = word.exampleEs,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    AiVoicePlayerCard(
        textToSpeak = word.fullGerman,
        ttsState = ttsState,
        isPlayingAudio = isPlayingAudio,
        onPlayNormal = { onPlayVoice(word.fullGerman, false) },
        onPlaySlow = { onPlayVoice(word.fullGerman, true) }
    )
}

@Composable
private fun MultipleChoiceBody(
    exercise: LessonExercise,
    selectedOption: String?,
    answeredCorrectly: Boolean?,
    ttsState: TtsUiState,
    isPlayingAudio: Boolean,
    onPlayVoice: (String, Boolean) -> Unit,
    onSelectOption: (String) -> Unit
) {
    val word = exercise.word
    Text(
        text = "¿Qué significa en español?",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ArticleBadge(article = word.article)
            Text(
                text = word.fullGerman,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    AiVoicePlayerCard(
        textToSpeak = word.fullGerman,
        ttsState = ttsState,
        isPlayingAudio = isPlayingAudio,
        onPlayNormal = { onPlayVoice(word.fullGerman, false) },
        onPlaySlow = { onPlayVoice(word.fullGerman, true) }
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        exercise.options.forEachIndexed { idx, option ->
            val isSelected = selectedOption == option
            val isCorrectOption = option == exercise.correctOption
            val borderColor = when {
                answeredCorrectly == null -> MaterialTheme.colorScheme.outline
                isCorrectOption -> EasyGreen
                isSelected -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outline
            }
            val bgColor = when {
                answeredCorrectly != null && isCorrectOption -> EasyGreenBg
                answeredCorrectly == false && isSelected -> MaterialTheme.colorScheme.tertiaryContainer
                else -> MaterialTheme.colorScheme.surface
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = bgColor,
                border = BorderStroke(if (isSelected || (answeredCorrectly != null && isCorrectOption)) 2.dp else 1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(enabled = answeredCorrectly == null) { onSelectOption(option) }
                    .testTag("mc_option_$idx")
            ) {
                Text(
                    text = option,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ArticlePickerBody(
    exercise: LessonExercise,
    selectedOption: String?,
    answeredCorrectly: Boolean?,
    ttsState: TtsUiState,
    isPlayingAudio: Boolean,
    onPlayVoice: (String, Boolean) -> Unit,
    onSelectOption: (String) -> Unit
) {
    val word = exercise.word
    Text(
        text = "Elige el artículo correcto",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "___ ${word.german}",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = word.spanish,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    AiVoicePlayerCard(
        textToSpeak = word.german,
        ttsState = ttsState,
        isPlayingAudio = isPlayingAudio,
        onPlayNormal = { onPlayVoice(word.german, false) },
        onPlaySlow = { onPlayVoice(word.german, true) },
        subtitle = "Escucha el sustantivo antes de elegir su género"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        listOf("der" to ArticleDerColor, "die" to ArticleDieColor, "das" to ArticleDasColor).forEach { (art, color) ->
            val isSelected = selectedOption == art
            val isCorrectOption = art == exercise.correctOption
            val bg = when {
                answeredCorrectly != null && isCorrectOption -> EasyGreenBg
                answeredCorrectly == false && isSelected -> MaterialTheme.colorScheme.tertiaryContainer
                else -> MaterialTheme.colorScheme.surface
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = bg,
                border = BorderStroke(2.dp, if (answeredCorrectly != null && isCorrectOption) EasyGreen else color.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(enabled = answeredCorrectly == null) { onSelectOption(art) }
                    .testTag("article_option_$art")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = art,
                        style = MaterialTheme.typography.headlineMedium,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ListenWriteBody(
    exercise: LessonExercise,
    state: ActiveLessonUiState,
    ttsState: TtsUiState,
    isPlayingAudio: Boolean,
    onPlayVoice: (String, Boolean) -> Unit,
    onTypedChange: (String) -> Unit,
    onAppendChar: (String) -> Unit,
    onSubmitDictation: () -> Unit
) {
    val word = exercise.word
    Text(
        text = "Escucha la voz de IA y escríbelo en alemán",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Text(
        text = "Pista en español: ${word.spanish}",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    AiVoicePlayerCard(
        textToSpeak = word.fullGerman,
        ttsState = ttsState,
        isPlayingAudio = isPlayingAudio,
        onPlayNormal = { onPlayVoice(word.fullGerman, false) },
        onPlaySlow = { onPlayVoice(word.fullGerman, true) },
        subtitle = "Pulsa Escuchar y escribe exactamente lo que oyes"
    )

    GermanUmlautBar(onCharClick = {
        if (state.answeredCorrectly == null) onAppendChar(it)
    })

    OutlinedTextField(
        value = state.typedAnswer,
        onValueChange = { if (state.answeredCorrectly == null) onTypedChange(it) },
        label = { Text("Escribe en alemán aquí") },
        singleLine = true,
        enabled = state.answeredCorrectly == null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dictation_text_input")
    )

    if (state.answeredCorrectly == null) {
        Button(
            onClick = onSubmitDictation,
            enabled = state.typedAnswer.isNotBlank(),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("check_dictation_button")
        ) {
            Text("Comprobar dictado")
        }
    } else {
        val isCorrect = state.answeredCorrectly
        Surface(
            color = if (isCorrect) EasyGreenBg else MaterialTheme.colorScheme.tertiaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (isCorrect) EasyGreen else MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = if (isCorrect) "¡Perfecto! Respuesta exacta." else "Respuesta correcta: ${word.fullGerman}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCorrect) EasyGreen else MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (state.isLoadingTip) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Generando consejo de escritura...", style = MaterialTheme.typography.bodyMedium)
                    }
                } else if (!state.aiDictationTip.isNullOrBlank()) {
                    Text(
                        text = state.aiDictationTip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun ListenSpeakBody(
    exercise: LessonExercise,
    state: ActiveLessonUiState,
    ttsState: TtsUiState,
    isPlayingAudio: Boolean,
    isRecording: Boolean,
    amplitude: Float,
    onPlayVoice: (String, Boolean) -> Unit,
    onToggleRecord: () -> Unit,
    onRetryAudio: () -> Unit
) {
    val word = exercise.word
    Text(
        text = "Escucha y graba tu pronunciación",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ArticleBadge(article = word.article)
            Text(
                text = word.fullGerman,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${word.spanish} · /${word.phonetic}/",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    AiVoicePlayerCard(
        textToSpeak = word.fullGerman,
        ttsState = ttsState,
        isPlayingAudio = isPlayingAudio,
        onPlayNormal = { onPlayVoice(word.fullGerman, false) },
        onPlaySlow = { onPlayVoice(word.fullGerman, true) },
        subtitle = "1. Escucha primero cómo suena en alemán"
    )

    AudioRecorderControl(
        isRecording = isRecording,
        isEvaluating = state.isEvaluatingAudio,
        amplitude = amplitude,
        onToggleRecord = onToggleRecord
    )

    if (state.audioError != null) {
        Text(
            text = state.audioError,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
    }

    if (state.voiceEvaluation != null) {
        VoiceEvaluationCard(result = state.voiceEvaluation)
        if (!state.voiceEvaluation.isCorrect) {
            OutlinedButton(
                onClick = onRetryAudio,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("retry_audio_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Volver a grabar")
            }
        }
    }
}

@Composable
private fun LessonCompletionContent(
    state: ActiveLessonUiState,
    onDone: () -> Unit
) {
    val total = state.exercises.size.coerceAtLeast(1)
    val score = ((state.correctCount * 100f) / total).toInt().coerceIn(0, 100)
    Column(
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(52.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "¡Lección completada!",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "${state.lesson.title} (${state.lesson.level.labelEs})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$score%",
                        style = MaterialTheme.typography.headlineLarge,
                        color = EasyGreen
                    )
                    Text(
                        text = "Precisión",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "+${state.xpEarned}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "XP ganados",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = onDone,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("finish_lesson_done_button")
        ) {
            Text("Volver a mis lecciones")
        }
    }
}
