package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiGermanService
import com.example.audio.AudioController
import com.example.data.FirestoreRepository
import com.example.data.GermanCurriculum
import com.example.model.DailyLesson
import com.example.model.DifficultyLevel
import com.example.model.ExerciseType
import com.example.model.LessonExercise
import com.example.model.LessonProgress
import com.example.model.UserProfile
import com.example.model.VocabMastery
import com.example.model.VocabWord
import com.example.model.VoiceEvaluationResult
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG = "MainViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface TtsUiState {
    data object Idle : TtsUiState
    data class Loading(val textKey: String) : TtsUiState
    data class Playing(val textKey: String) : TtsUiState
    data class Error(val message: String) : TtsUiState
}

enum class VoiceLabMode(val labelEs: String) {
    DICTATION("Escucha y Escribe"),
    SPEAKING("Escucha y Habla")
}

data class ActiveLessonUiState(
    val lesson: DailyLesson,
    val exercises: List<LessonExercise>,
    val currentIndex: Int = 0,
    val correctCount: Int = 0,
    val answeredCorrectly: Boolean? = null,
    val selectedOption: String? = null,
    val typedAnswer: String = "",
    val aiDictationTip: String? = null,
    val isLoadingTip: Boolean = false,
    val isEvaluatingAudio: Boolean = false,
    val voiceEvaluation: VoiceEvaluationResult? = null,
    val audioError: String? = null,
    val isFinished: Boolean = false,
    val xpEarned: Int = 0
) {
    val currentExercise: LessonExercise?
        get() = exercises.getOrNull(currentIndex)
}

data class VoiceLabUiState(
    val level: DifficultyLevel = DifficultyLevel.EASY,
    val mode: VoiceLabMode = VoiceLabMode.DICTATION,
    val wordIndex: Int = 0,
    val words: List<VocabWord> = GermanCurriculum.allWords.filter { it.level == DifficultyLevel.EASY },
    val typedAnswer: String = "",
    val dictationChecked: Boolean = false,
    val dictationCorrect: Boolean = false,
    val dictationTip: String? = null,
    val isLoadingTip: Boolean = false,
    val isEvaluatingAudio: Boolean = false,
    val voiceEvaluation: VoiceEvaluationResult? = null,
    val errorMessage: String? = null,
    val sessionPracticedCount: Int = 0,
    val sessionCorrectCount: Int = 0
) {
    val currentWord: VocabWord?
        get() = words.getOrNull(wordIndex)
}

data class LessonGeneratorUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class MainViewModel(
    private val repository: FirestoreRepository,
    private val aiService: GeminiGermanService,
    private val audioController: AudioController,
    private val currentUserId: String,
    private val displayName: String
) : ViewModel() {

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "No se pudo cargar tu perfil."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val lessonProgressState: StateFlow<UiState<List<LessonProgress>>> = repository.observeLessonProgress(currentUserId)
        .map<List<LessonProgress>, UiState<List<LessonProgress>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing lesson progress", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "No se pudo cargar el progreso."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val vocabMasteryState: StateFlow<UiState<List<VocabMastery>>> = repository.observeVocabMastery(currentUserId)
        .map<List<VocabMastery>, UiState<List<VocabMastery>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing vocab mastery", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "No se pudo cargar el vocabulario."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private val _selectedLevel = MutableStateFlow(DifficultyLevel.EASY)
    val selectedLevel: StateFlow<DifficultyLevel> = _selectedLevel.asStateFlow()

    private val _aiGeneratedLessons = MutableStateFlow<List<DailyLesson>>(emptyList())
    val aiGeneratedLessons: StateFlow<List<DailyLesson>> = _aiGeneratedLessons.asStateFlow()

    private val _lessonGeneratorState = MutableStateFlow(LessonGeneratorUiState())
    val lessonGeneratorState: StateFlow<LessonGeneratorUiState> = _lessonGeneratorState.asStateFlow()

    private val _activeLesson = MutableStateFlow<ActiveLessonUiState?>(null)
    val activeLesson: StateFlow<ActiveLessonUiState?> = _activeLesson.asStateFlow()

    private val _voiceLab = MutableStateFlow(VoiceLabUiState())
    val voiceLab: StateFlow<VoiceLabUiState> = _voiceLab.asStateFlow()

    private val _ttsState = MutableStateFlow<TtsUiState>(TtsUiState.Idle)
    val ttsState: StateFlow<TtsUiState> = _ttsState.asStateFlow()

    val isRecording: StateFlow<Boolean> = audioController.isRecording
    val isPlayingAudio: StateFlow<Boolean> = audioController.isPlaying
    val recordingAmplitude: StateFlow<Float> = audioController.amplitude

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, displayName).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "No se pudo inicializar el perfil."
            }
        }
        viewModelScope.launch {
            userProfileState.collect { state ->
                if (state is UiState.Success && state.data != null) {
                    val savedLevel = DifficultyLevel.fromId(state.data.preferredLevel)
                    _selectedLevel.value = savedLevel
                }
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun selectLevel(level: DifficultyLevel) {
        _selectedLevel.value = level
        viewModelScope.launch {
            repository.updatePreferredLevel(currentUserId, level)
        }
    }

    fun updateDailyGoal(goalWords: Int) {
        viewModelScope.launch {
            repository.updateDailyGoal(currentUserId, goalWords).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "No se pudo guardar la meta diaria."
            }
        }
    }

    fun generateAiLesson(topicEs: String) {
        val level = _selectedLevel.value
        viewModelScope.launch {
            _lessonGeneratorState.value = LessonGeneratorUiState(isLoading = true)
            aiService.generateCustomDailyLesson(level, topicEs)
                .onSuccess { newLesson ->
                    _aiGeneratedLessons.update { listOf(newLesson) + it }
                    _lessonGeneratorState.value = LessonGeneratorUiState(isLoading = false)
                }
                .onFailure { err ->
                    _lessonGeneratorState.value = LessonGeneratorUiState(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "No se pudo generar la lección con IA."
                    )
                }
        }
    }

    fun clearGeneratorError() {
        _lessonGeneratorState.update { it.copy(errorMessage = null) }
    }

    // ==================== AI VOICE PLAYBACK ====================
    fun speakGerman(text: String, slow: Boolean = false) {
        if (text.isBlank()) return
        audioController.stopPlayback()
        viewModelScope.launch {
            _ttsState.value = TtsUiState.Loading(text)
            aiService.generateGermanSpeech(text)
                .onSuccess { (bytes, mimeType) ->
                    _ttsState.value = TtsUiState.Playing(text)
                    audioController.playAudioBytes(
                        audioBytes = bytes,
                        mimeType = mimeType,
                        slowSpeed = slow,
                        onError = { msg ->
                            _ttsState.value = TtsUiState.Error(msg)
                        }
                    )
                }
                .onFailure { err ->
                    _ttsState.value = TtsUiState.Error(
                        err.localizedMessage ?: "No se pudo reproducir la voz de IA."
                    )
                }
        }
    }

    fun clearTtsError() {
        if (_ttsState.value is TtsUiState.Error) {
            _ttsState.value = TtsUiState.Idle
        }
    }

    // ==================== DAILY LESSON FLOW ====================
    fun startLesson(lesson: DailyLesson) {
        audioController.release()
        val exercises = GermanCurriculum.buildExercisesForLesson(lesson)
        _activeLesson.value = ActiveLessonUiState(
            lesson = lesson,
            exercises = exercises
        )
    }

    fun closeLesson() {
        audioController.release()
        _activeLesson.value = null
    }

    fun onLessonTypedAnswerChange(value: String) {
        _activeLesson.update { state ->
            state?.copy(typedAnswer = value)
        }
    }

    fun appendGermanCharToLesson(char: String) {
        _activeLesson.update { state ->
            state?.copy(typedAnswer = state.typedAnswer + char)
        }
    }

    fun submitLessonFlashcardContinue() {
        val state = _activeLesson.value ?: return
        val word = state.currentExercise?.word ?: return
        viewModelScope.launch {
            repository.recordWordPractice(currentUserId, word, isCorrect = true)
        }
        _activeLesson.value = state.copy(
            answeredCorrectly = true,
            correctCount = state.correctCount + 1
        )
        advanceLessonStep()
    }

    fun submitLessonOption(option: String) {
        val state = _activeLesson.value ?: return
        if (state.answeredCorrectly != null) return
        val exercise = state.currentExercise ?: return
        val isCorrect = option.equals(exercise.correctOption, ignoreCase = true)
        _activeLesson.value = state.copy(
            selectedOption = option,
            answeredCorrectly = isCorrect,
            correctCount = state.correctCount + if (isCorrect) 1 else 0
        )
        viewModelScope.launch {
            repository.recordWordPractice(currentUserId, exercise.word, isCorrect = isCorrect)
        }
    }

    fun submitLessonDictation() {
        val state = _activeLesson.value ?: return
        if (state.answeredCorrectly != null) return
        val exercise = state.currentExercise ?: return
        val expected = exercise.word.fullGerman
        val isCorrect = matchesGermanAnswer(state.typedAnswer, exercise.word)

        _activeLesson.value = state.copy(
            answeredCorrectly = isCorrect,
            correctCount = state.correctCount + if (isCorrect) 1 else 0,
            isLoadingTip = !isCorrect
        )
        viewModelScope.launch {
            repository.recordWordPractice(currentUserId, exercise.word, isCorrect = isCorrect)
            if (!isCorrect) {
                aiService.explainDictationMistake(expected, state.typedAnswer, state.lesson.level)
                    .onSuccess { tip ->
                        _activeLesson.update { it?.copy(aiDictationTip = tip, isLoadingTip = false) }
                    }
                    .onFailure {
                        _activeLesson.update { it?.copy(isLoadingTip = false) }
                    }
            }
        }
    }

    fun toggleLessonRecording() {
        val state = _activeLesson.value ?: return
        val exercise = state.currentExercise ?: return
        if (audioController.isRecording.value) {
            val bytes = audioController.stopRecording()
            if (bytes == null || bytes.size < 256) {
                _activeLesson.update {
                    it?.copy(audioError = "No se detectó audio claro. Mantén el micrófono más cerca e intenta de nuevo.")
                }
                return
            }
            _activeLesson.update { it?.copy(isEvaluatingAudio = true, audioError = null) }
            viewModelScope.launch {
                aiService.evaluatePronunciation(
                    expectedGerman = exercise.word.fullGerman,
                    level = state.lesson.level,
                    audioBytes = bytes
                ).onSuccess { eval ->
                    _activeLesson.update { current ->
                        current?.copy(
                            isEvaluatingAudio = false,
                            voiceEvaluation = eval,
                            answeredCorrectly = eval.isCorrect,
                            correctCount = current.correctCount + if (eval.isCorrect) 1 else 0
                        )
                    }
                    repository.recordWordPractice(currentUserId, exercise.word, isCorrect = eval.isCorrect)
                }.onFailure { err ->
                    _activeLesson.update {
                        it?.copy(
                            isEvaluatingAudio = false,
                            audioError = err.localizedMessage ?: "No se pudo evaluar el audio."
                        )
                    }
                }
            }
        } else {
            val started = audioController.startRecording()
            if (!started) {
                _activeLesson.update {
                    it?.copy(audioError = "No se pudo iniciar la grabación. Verifica el permiso de micrófono.")
                }
            } else {
                _activeLesson.update { it?.copy(audioError = null) }
            }
        }
    }

    fun retryLessonAudio() {
        _activeLesson.update {
            it?.copy(
                answeredCorrectly = null,
                voiceEvaluation = null,
                audioError = null
            )
        }
    }

    fun advanceLessonStep() {
        audioController.release()
        val state = _activeLesson.value ?: return
        val nextIndex = state.currentIndex + 1
        if (nextIndex >= state.exercises.size) {
            val total = state.exercises.size.coerceAtLeast(1)
            val scorePercent = ((state.correctCount * 100f) / total).toInt().coerceIn(0, 100)
            val xp = 25 + (state.correctCount * 10)
            _activeLesson.value = state.copy(
                isFinished = true,
                xpEarned = xp
            )
            viewModelScope.launch {
                repository.recordLessonCompletion(
                    userId = currentUserId,
                    lesson = state.lesson,
                    score = scorePercent,
                    xpEarned = xp,
                    wordsCount = state.lesson.words.size
                ).onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "No se pudo guardar la lección en la nube."
                }
            }
        } else {
            _activeLesson.value = state.copy(
                currentIndex = nextIndex,
                answeredCorrectly = null,
                selectedOption = null,
                typedAnswer = "",
                aiDictationTip = null,
                isLoadingTip = false,
                isEvaluatingAudio = false,
                voiceEvaluation = null,
                audioError = null
            )
        }
    }

    // ==================== VOICE LAB FLOW ====================
    fun setVoiceLabLevel(level: DifficultyLevel) {
        audioController.release()
        val filtered = GermanCurriculum.allWords.filter { it.level == level }
        _voiceLab.update {
            it.copy(
                level = level,
                words = filtered,
                wordIndex = 0,
                typedAnswer = "",
                dictationChecked = false,
                dictationCorrect = false,
                dictationTip = null,
                voiceEvaluation = null,
                errorMessage = null
            )
        }
    }

    fun setVoiceLabMode(mode: VoiceLabMode) {
        audioController.release()
        _voiceLab.update {
            it.copy(
                mode = mode,
                typedAnswer = "",
                dictationChecked = false,
                dictationCorrect = false,
                dictationTip = null,
                voiceEvaluation = null,
                errorMessage = null
            )
        }
    }

    fun onVoiceLabTypedChange(value: String) {
        _voiceLab.update { it.copy(typedAnswer = value) }
    }

    fun appendGermanCharToVoiceLab(char: String) {
        _voiceLab.update { it.copy(typedAnswer = it.typedAnswer + char) }
    }

    fun checkVoiceLabDictation() {
        val state = _voiceLab.value
        val word = state.currentWord ?: return
        if (state.dictationChecked) return

        val isCorrect = matchesGermanAnswer(state.typedAnswer, word)
        _voiceLab.update {
            it.copy(
                dictationChecked = true,
                dictationCorrect = isCorrect,
                isLoadingTip = !isCorrect,
                sessionPracticedCount = it.sessionPracticedCount + 1,
                sessionCorrectCount = it.sessionCorrectCount + if (isCorrect) 1 else 0
            )
        }
        viewModelScope.launch {
            repository.recordWordPractice(
                userId = currentUserId,
                word = word,
                isCorrect = isCorrect,
                awardXp = if (isCorrect) 15 else 5
            )
            if (!isCorrect) {
                aiService.explainDictationMistake(word.fullGerman, state.typedAnswer, state.level)
                    .onSuccess { tip ->
                        _voiceLab.update { it.copy(dictationTip = tip, isLoadingTip = false) }
                    }
                    .onFailure {
                        _voiceLab.update { it.copy(isLoadingTip = false) }
                    }
            }
        }
    }

    fun toggleVoiceLabRecording() {
        val state = _voiceLab.value
        val word = state.currentWord ?: return
        if (audioController.isRecording.value) {
            val bytes = audioController.stopRecording()
            if (bytes == null || bytes.size < 256) {
                _voiceLab.update {
                    it.copy(errorMessage = "No se detectó voz suficiente. Intenta hablar más cerca del micrófono.")
                }
                return
            }
            _voiceLab.update { it.copy(isEvaluatingAudio = true, errorMessage = null) }
            viewModelScope.launch {
                aiService.evaluatePronunciation(
                    expectedGerman = word.fullGerman,
                    level = state.level,
                    audioBytes = bytes
                ).onSuccess { eval ->
                    _voiceLab.update {
                        it.copy(
                            isEvaluatingAudio = false,
                            voiceEvaluation = eval,
                            sessionPracticedCount = it.sessionPracticedCount + 1,
                            sessionCorrectCount = it.sessionCorrectCount + if (eval.isCorrect) 1 else 0
                        )
                    }
                    repository.recordWordPractice(
                        userId = currentUserId,
                        word = word,
                        isCorrect = eval.isCorrect,
                        awardXp = if (eval.isCorrect) 20 else 5
                    )
                }.onFailure { err ->
                    _voiceLab.update {
                        it.copy(
                            isEvaluatingAudio = false,
                            errorMessage = err.localizedMessage ?: "Error al analizar tu audio."
                        )
                    }
                }
            }
        } else {
            val started = audioController.startRecording()
            if (!started) {
                _voiceLab.update {
                    it.copy(errorMessage = "No se pudo iniciar la grabación. Revisa los permisos de micrófono.")
                }
            } else {
                _voiceLab.update { it.copy(errorMessage = null, voiceEvaluation = null) }
            }
        }
    }

    fun nextVoiceLabWord() {
        audioController.release()
        _voiceLab.update { state ->
            val nextIdx = if (state.words.isEmpty()) 0 else (state.wordIndex + 1) % state.words.size
            state.copy(
                wordIndex = nextIdx,
                typedAnswer = "",
                dictationChecked = false,
                dictationCorrect = false,
                dictationTip = null,
                isLoadingTip = false,
                isEvaluatingAudio = false,
                voiceEvaluation = null,
                errorMessage = null
            )
        }
    }

    // ==================== VOCABULARY BOOKMARKS ====================
    fun toggleFavorite(word: VocabWord, newFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleWordFavorite(currentUserId, word, newFavorite).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "No se pudo actualizar favoritos."
            }
        }
    }

    private fun matchesGermanAnswer(typedRaw: String, word: VocabWord): Boolean {
        val normalize = { s: String ->
            s.trim()
                .lowercase(Locale.GERMAN)
                .replace(Regex("[.!?,;:\"']"), "")
                .replace(Regex("\\s+"), " ")
        }
        val typed = normalize(typedRaw)
        if (typed.isBlank()) return false
        val full = normalize(word.fullGerman)
        val bare = normalize(word.german)
        return typed == full || typed == bare
    }

    override fun onCleared() {
        super.onCleared()
        audioController.release()
    }
}
