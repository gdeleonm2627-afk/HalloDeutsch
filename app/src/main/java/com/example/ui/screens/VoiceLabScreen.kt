package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DifficultyLevel
import com.example.ui.TtsUiState
import com.example.ui.VoiceLabMode
import com.example.ui.VoiceLabUiState
import com.example.ui.components.AiVoicePlayerCard
import com.example.ui.components.ArticleBadge
import com.example.ui.components.AudioRecorderControl
import com.example.ui.components.GermanUmlautBar
import com.example.ui.components.LevelSelectorRow
import com.example.ui.components.VoiceEvaluationCard
import com.example.ui.theme.EasyGreen
import com.example.ui.theme.EasyGreenBg

@Composable
fun VoiceLabScreen(
    state: VoiceLabUiState,
    ttsState: TtsUiState,
    isPlayingAudio: Boolean,
    isRecording: Boolean,
    amplitude: Float,
    onSelectLevel: (DifficultyLevel) -> Unit,
    onSelectMode: (VoiceLabMode) -> Unit,
    onPlayVoice: (String, Boolean) -> Unit,
    onTypedChange: (String) -> Unit,
    onAppendChar: (String) -> Unit,
    onCheckDictation: () -> Unit,
    onToggleRecord: () -> Unit,
    onNextWord: () -> Unit,
    modifier: Modifier = Modifier
) {
    val word = state.currentWord

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Laboratorio de Voz IA",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Escucha la voz de IA y responde escribiendo o grabando un audio",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.sessionPracticedCount > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "${state.sessionCorrectCount}/${state.sessionPracticedCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Level Selector (Fácil / Medio / Difícil)
            LevelSelectorRow(
                selectedLevel = state.level,
                onSelectLevel = onSelectLevel
            )

            // Mode Toggle: Escucha y Escribe vs Escucha y Habla
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VoiceLabMode.entries.forEach { mode ->
                    val isSelected = state.mode == mode
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onSelectMode(mode) }
                            .testTag("voice_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (mode == VoiceLabMode.DICTATION) Icons.Rounded.Edit else Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = mode.labelEs,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (word != null) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Palabra ${state.wordIndex + 1} de ${state.words.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = word.category,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (state.mode == VoiceLabMode.SPEAKING || state.dictationChecked) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ArticleBadge(article = word.article)
                                Text(
                                    text = word.fullGerman,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (word.phonetic.isNotBlank()) {
                                Text(
                                    text = "/${word.phonetic}/",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            Text(
                                text = "Escucha con atención y escribe lo que dice la IA",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = "Significado: ${word.spanish}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

                if (state.mode == VoiceLabMode.DICTATION) {
                    GermanUmlautBar(onCharClick = {
                        if (!state.dictationChecked) onAppendChar(it)
                    })

                    OutlinedTextField(
                        value = state.typedAnswer,
                        onValueChange = { if (!state.dictationChecked) onTypedChange(it) },
                        label = { Text("Escribe la palabra en alemán") },
                        singleLine = true,
                        enabled = !state.dictationChecked,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voicelab_dictation_input")
                    )

                    if (!state.dictationChecked) {
                        Button(
                            onClick = onCheckDictation,
                            enabled = state.typedAnswer.isNotBlank(),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("voicelab_check_dictation_button")
                        ) {
                            Text("Verificar respuesta")
                        }
                    } else {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (state.dictationCorrect) EasyGreenBg else MaterialTheme.colorScheme.tertiaryContainer,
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
                                        imageVector = if (state.dictationCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (state.dictationCorrect) EasyGreen else MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = if (state.dictationCorrect) "¡Correcto! Muy bien escrito."
                                        else "Se escribe: ${word.fullGerman}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (state.dictationCorrect) EasyGreen else MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                if (state.isLoadingTip) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text("Analizando escritura...", style = MaterialTheme.typography.bodyMedium)
                                    }
                                } else if (!state.dictationTip.isNullOrBlank()) {
                                    Text(
                                        text = state.dictationTip,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                } else {
                    AudioRecorderControl(
                        isRecording = isRecording,
                        isEvaluating = state.isEvaluatingAudio,
                        amplitude = amplitude,
                        onToggleRecord = onToggleRecord
                    )

                    if (state.errorMessage != null) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (state.voiceEvaluation != null) {
                        VoiceEvaluationCard(result = state.voiceEvaluation)
                    }
                }

                OutlinedButton(
                    onClick = onNextWord,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("voicelab_next_word_button")
                ) {
                    Text("Siguiente palabra")
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
