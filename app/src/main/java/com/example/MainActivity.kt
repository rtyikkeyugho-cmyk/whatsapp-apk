package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AccountStore
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutFromFirebase
import com.example.data.WhatsAppRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.WhatsAppTheme
import com.example.ui.viewmodel.WhatsAppViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkTheme by remember { mutableStateOf(systemDark) }
            WhatsAppTheme(darkTheme = darkTheme) {
                WhatsAppRoot(
                    darkTheme = darkTheme,
                    onToggleDarkTheme = { darkTheme = it }
                )
            }
        }
    }
}

@Composable
private fun WhatsAppRoot(
    darkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(false) }
    var starterAbout by remember { mutableStateOf("Available") }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
                AccountStore.rememberAccount(context, auth.currentUser!!)
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent Credential Manager sign-in once on cold start
    LaunchedEffect(Unit) {
        val existing = Firebase.auth.currentUser
        if (existing != null) {
            AccountStore.rememberAccount(context, existing)
        } else if (!isGuestMode) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    val user = Firebase.auth.currentUser
                    currentUser = user
                    if (user != null) AccountStore.rememberAccount(context, user)
                },
                onUnauthenticated = { /* Stay on AuthScreen with Login / Sign Up / Guest options */ }
            )
        }
    }

    val signedInUser = currentUser
    if (signedInUser == null && !isGuestMode) {
        AuthScreen(
            onAuthSuccess = { chosenAbout ->
                starterAbout = chosenAbout
                isGuestMode = false
                val user = Firebase.auth.currentUser
                currentUser = user
                if (user != null) AccountStore.rememberAccount(context, user)
            },
            onContinueAsGuest = {
                isGuestMode = true
            }
        )
    } else {
        val sessionKey = if (signedInUser != null) signedInUser.uid else "guest_session"
        val isGuest = signedInUser == null
        key(sessionKey) {
            val vm: WhatsAppViewModel = viewModel(
                key = sessionKey,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        if (isGuest) {
                            WhatsAppViewModel(
                                repository = null,
                                isGuestMode = true,
                                currentUserId = "guest",
                                initialDisplayName = "Guest User",
                                initialEmail = "",
                                initialPhotoUrl = "",
                                initialAbout = "Exploring WhatsApp locally"
                            )
                        } else {
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            WhatsAppViewModel(
                                repository = WhatsAppRepository(db),
                                isGuestMode = false,
                                currentUserId = signedInUser.uid,
                                initialDisplayName = signedInUser.displayName.orEmpty(),
                                initialEmail = signedInUser.email.orEmpty(),
                                initialPhotoUrl = signedInUser.photoUrl?.toString().orEmpty(),
                                initialAbout = starterAbout
                            )
                        }
                    }
                }
            )
            HomeScreen(
                viewModel = vm,
                darkTheme = darkTheme,
                onToggleDarkTheme = onToggleDarkTheme,
                onSignOutOrSwitchToGoogle = {
                    if (isGuest) {
                        isGuestMode = false
                    } else {
                        signOutFromFirebase(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = {
                                currentUser = null
                                isGuestMode = false
                            }
                        )
                    }
                },
                onEnterGuestMode = {
                    if (!isGuest) {
                        signOutFromFirebase(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = {
                                currentUser = null
                                isGuestMode = true
                            }
                        )
                    }
                }
            )
        }
    }
}
