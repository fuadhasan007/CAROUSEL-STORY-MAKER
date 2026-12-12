package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiCopyRepository
import com.example.data.CarouselProjectRepository
import com.example.firebase.configureAppCheck
import com.example.model.CarouselProject
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.theme.FolioTheme
import com.example.viewmodel.EditorViewModel
import com.example.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        // STEP 2: Render Compose UI gated behind Google Sign-In
        setContent {
            FolioTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FolioAppRoot()
                }
            }
        }
    }
}

@Composable
private fun FolioAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedStudioHost(
                uid = uid,
                userEmail = user.email,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioHost(
    uid: String,
    userEmail: String?,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val projectRepository = remember(uid) { CarouselProjectRepository(context) }
    val aiCopyRepository = remember(uid) { AiCopyRepository() }

    val studioViewModel: StudioViewModel = viewModel(
        key = "studio_$uid",
        factory = viewModelFactory {
            initializer { StudioViewModel(projectRepository) }
        }
    )

    var activeProject by remember(uid) { mutableStateOf<CarouselProject?>(null) }

    val editingProject = activeProject
    if (editingProject == null) {
        StudioHomeScreen(
            viewModel = studioViewModel,
            userEmail = userEmail,
            onOpenProject = { activeProject = it },
            onSignedOut = onSignedOut
        )
    } else {
        key(editingProject.id) {
            val editorViewModel: EditorViewModel = viewModel(
                key = "editor_${uid}_${editingProject.id}",
                factory = viewModelFactory {
                    initializer {
                        EditorViewModel(
                            initialProject = editingProject,
                            projectRepository = projectRepository,
                            aiCopyRepository = aiCopyRepository
                        )
                    }
                }
            )
            EditorScreen(
                viewModel = editorViewModel,
                onBack = { activeProject = null }
            )
        }
    }
}
