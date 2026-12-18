package com.example.model

data class VocabWord(
    val id: String,
    val german: String,
    val article: String = "",
    val spanish: String,
    val phonetic: String,
    val exampleDe: String,
    val exampleEs: String,
    val level: DifficultyLevel,
    val category: String
) {
    val fullGerman: String
        get() = if (article.isNotBlank()) "$article $german" else german
}

data class DailyLesson(
    val id: String,
    val title: String,
    val subtitle: String,
    val level: DifficultyLevel,
    val estimatedMinutes: Int,
    val words: List<VocabWord>,
    val isAiGenerated: Boolean = false
)

enum class ExerciseType(val labelEs: String) {
    FLASHCARD("Tarjeta de vocabulario"),
    MULTIPLE_CHOICE("Traducción"),
    ARTICLE_PICKER("Artículo (der/die/das)"),
    LISTEN_WRITE("Dictado con voz IA"),
    LISTEN_SPEAK("Pronunciación con audio")
}

data class LessonExercise(
    val id: String,
    val type: ExerciseType,
    val word: VocabWord,
    val options: List<String> = emptyList(),
    val correctOption: String = ""
)

data class VoiceEvaluationResult(
    val transcription: String,
    val score: Int,
    val isCorrect: Boolean,
    val feedbackEs: String,
    val tipEs: String
)
