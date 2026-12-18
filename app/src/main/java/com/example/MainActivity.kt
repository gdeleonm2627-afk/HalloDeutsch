package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.GeminiGermanService
import com.example.audio.AudioController
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.FirestoreRepository
import com.example.firebase.configureAppCheck
import com.example.ui.MainViewModel
import com.example.ui.screens.HomeLessonsScreen
import com.example.ui.screens.LessonSessionScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.screens.VoiceLabScreen
import com.example.ui.theme.HalloDeutschTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_LESSONS = "lessons"
const val ROUTE_VOICE_LAB = "voice_lab"
const val ROUTE_VOCABULARY = "vocabulary"
const val ROUTE_PROFILE = "profile"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTab(ROUTE_LESSONS, "Lecciones", Icons.Rounded.School, Icons.Outlined.School),
    NavTab(ROUTE_VOICE_LAB, "Voz IA", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    NavTab(ROUTE_VOCABULARY, "Vocabulario", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    NavTab(ROUTE_PROFILE, "Perfil", Icons.Rounded.Person, Icons.Outlined.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            HalloDeutschTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "Estudiante"
        key(uid) {
            AuthenticatedAppShell(
                currentUserId = uid,
                displayName = displayName
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    displayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = FirestoreRepository(db),
                    aiService = GeminiGermanService(),
                    audioController = AudioController(app),
                    currentUserId = currentUserId,
                    displayName = displayName
                )
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val lessonProgressState by viewModel.lessonProgressState.collectAsStateWithLifecycle()
    val vocabMasteryState by viewModel.vocabMasteryState.collectAsStateWithLifecycle()
    val selectedLevel by viewModel.selectedLevel.collectAsStateWithLifecycle()
    val aiLessons by viewModel.aiGeneratedLessons.collectAsStateWithLifecycle()
    val generatorState by viewModel.lessonGeneratorState.collectAsStateWithLifecycle()
    val activeLesson by viewModel.activeLesson.collectAsStateWithLifecycle()
    val voiceLabState by viewModel.voiceLab.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val isPlayingAudio by viewModel.isPlayingAudio.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val recordingAmplitude by viewModel.recordingAmplitude.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val activeLessonSnapshot = activeLesson
    if (activeLessonSnapshot != null) {
        LessonSessionScreen(
            state = activeLessonSnapshot,
            ttsState = ttsState,
            isPlayingAudio = isPlayingAudio,
            isRecording = isRecording,
            amplitude = recordingAmplitude,
            onClose = { viewModel.closeLesson() },
            onPlayVoice = { text, slow -> viewModel.speakGerman(text, slow) },
            onSelectOption = { opt -> viewModel.submitLessonOption(opt) },
            onTypedChange = { txt -> viewModel.onLessonTypedAnswerChange(txt) },
            onAppendChar = { ch -> viewModel.appendGermanCharToLesson(ch) },
            onSubmitDictation = { viewModel.submitLessonDictation() },
            onToggleRecord = { viewModel.toggleLessonRecording() },
            onRetryAudio = { viewModel.retryLessonAudio() },
            onFlashcardContinue = { viewModel.submitLessonFlashcardContinue() },
            onNextStep = { viewModel.advanceLessonStep() }
        )
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_LESSONS

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_LESSONS,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_LESSONS) {
                        HomeLessonsScreen(
                            profileState = profileState,
                            lessonProgressState = lessonProgressState,
                            selectedLevel = selectedLevel,
                            aiLessons = aiLessons,
                            generatorState = generatorState,
                            onSelectLevel = { viewModel.selectLevel(it) },
                            onStartLesson = { viewModel.startLesson(it) },
                            onOpenVoiceLab = { navigateToTab(ROUTE_VOICE_LAB) },
                            onGenerateAiLesson = { topic -> viewModel.generateAiLesson(topic) },
                            onClearGeneratorError = { viewModel.clearGeneratorError() }
                        )
                    }
                    composable(ROUTE_VOICE_LAB) {
                        VoiceLabScreen(
                            state = voiceLabState,
                            ttsState = ttsState,
                            isPlayingAudio = isPlayingAudio,
                            isRecording = isRecording,
                            amplitude = recordingAmplitude,
                            onSelectLevel = { viewModel.setVoiceLabLevel(it) },
                            onSelectMode = { viewModel.setVoiceLabMode(it) },
                            onPlayVoice = { text, slow -> viewModel.speakGerman(text, slow) },
                            onTypedChange = { viewModel.onVoiceLabTypedChange(it) },
                            onAppendChar = { viewModel.appendGermanCharToVoiceLab(it) },
                            onCheckDictation = { viewModel.checkVoiceLabDictation() },
                            onToggleRecord = { viewModel.toggleVoiceLabRecording() },
                            onNextWord = { viewModel.nextVoiceLabWord() }
                        )
                    }
                    composable(ROUTE_VOCABULARY) {
                        VocabularyScreen(
                            vocabMasteryState = vocabMasteryState,
                            ttsState = ttsState,
                            onSpeakWord = { text -> viewModel.speakGerman(text, slow = false) },
                            onToggleFavorite = { word, fav -> viewModel.toggleFavorite(word, fav) }
                        )
                    }
                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            profileState = profileState,
                            vocabMasteryState = vocabMasteryState,
                            selectedLevel = selectedLevel,
                            onSelectLevel = { viewModel.selectLevel(it) },
                            onUpdateDailyGoal = { goal -> viewModel.updateDailyGoal(goal) },
                            onSignOut = {
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
