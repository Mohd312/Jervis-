package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.JarvisPreferences
import com.example.core.SettingsPreferences
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.data.repository.JarvisFirestoreRepository
import com.example.data.service.AppLauncherService
import com.example.data.service.JarvisAiService
import com.example.data.service.VoiceAssistantManager
import com.example.data.service.WebResearchClient
import com.example.ui.JarvisAppShell
import com.example.ui.JarvisViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.JarvisTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            JarvisRootContent()
        }
    }
}

@Composable
private fun JarvisRootContent() {
    val context = LocalContext.current
    val settingsPrefs = remember(context) { SettingsPreferences(context.applicationContext) }
    val prefs by settingsPrefs.preferencesFlow.collectAsStateWithLifecycle(initialValue = JarvisPreferences())
    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    JarvisTheme(darkTheme = prefs.darkTheme) {
        val user = currentUser
        if (user == null) {
            AuthScreen(onAuthSuccess = {})
        } else {
            key(user.uid) {
                AuthenticatedJarvisEntry(user = user)
            }
        }
    }
}

@Composable
private fun AuthenticatedJarvisEntry(user: FirebaseUser) {
    val uid = user.uid
    val jarvisViewModel: JarvisViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repository = JarvisFirestoreRepository(db)
                val aiService = JarvisAiService()
                val webResearch = WebResearchClient()
                val appLauncher = AppLauncherService(app)
                val settingsPrefs = SettingsPreferences(app)

                lateinit var vmRef: JarvisViewModel
                val voiceManager = VoiceAssistantManager(
                    context = app,
                    onTranscriptReady = { transcript -> vmRef.handleVoiceTranscript(transcript) },
                    onSpeechFinished = { vmRef.onVoiceTtsFinished() }
                )

                vmRef = JarvisViewModel(
                    currentUserId = uid,
                    userDisplayName = user.displayName ?: "Commander",
                    userEmail = user.email,
                    repository = repository,
                    aiService = aiService,
                    webResearchClient = webResearch,
                    appLauncher = appLauncher,
                    settingsPrefs = settingsPrefs,
                    voiceManager = voiceManager
                )
                vmRef
            }
        }
    )

    JarvisAppShell(
        viewModel = jarvisViewModel,
        userEmail = user.email
    )
}
