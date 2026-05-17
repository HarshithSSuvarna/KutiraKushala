package com.kutirakushala.marketplace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.google.firebase.FirebaseApp
import com.kutirakushala.marketplace.data.model.Role
import com.kutirakushala.marketplace.data.model.UserProfile
import com.kutirakushala.marketplace.data.repository.MarketplaceRepository
import com.kutirakushala.marketplace.ui.components.FirebaseSetupScreen
import com.kutirakushala.marketplace.ui.components.LoadingScreen
import com.kutirakushala.marketplace.ui.screens.*
import com.kutirakushala.marketplace.ui.theme.DarkBg
import com.kutirakushala.marketplace.ui.theme.KutiraTheme
import com.kutirakushala.marketplace.ui.theme.NeonBlue
import com.kutirakushala.marketplace.ui.theme.NeonPurple
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize Firebase
        val firebaseReady = runCatching { FirebaseApp.initializeApp(this) != null }.getOrDefault(false)
        
        setContent {
            KutiraTheme {
                AppRoot(firebaseReady)
            }
        }
    }
}

@Composable
private fun AppRoot(firebaseReady: Boolean) {
    if (!firebaseReady) {
        FirebaseSetupScreen()
        return
    }

    val repository = remember { runCatching { MarketplaceRepository() }.getOrNull() }
    if (repository == null) {
        FirebaseSetupScreen()
        return
    }

    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var loading by remember { mutableStateOf(true) }
    var screen by remember { mutableStateOf("home") }
    var selectedBusinessId by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun refreshProfile() {
        loading = true
        scope.launch {
            profile = runCatching { repository.profile() }.getOrNull()
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        profile = runCatching { repository.profile() }.getOrNull()
        loading = false
    }

    // Determine current logical screen based on state
    val currentScreenState = remember(loading, profile, screen) {
        when {
            loading -> "loading"
            profile == null -> "signin"
            profile?.role == null -> "role"
            profile?.role == Role.Producer -> "producer"
            screen == "detail" -> "detail"
            else -> "directory"
        }
    }

    // Handle back button for sub-navigation (Buyer detail screen)
    if (screen == "detail") {
        BackHandler { screen = "home" }
    }

    Box(Modifier.fillMaxSize().background(DarkBg)) {
        // Decorative background elements
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(color = NeonBlue.copy(alpha = 0.05f), radius = 400f, center = Offset(0f, 0f))
            drawCircle(color = NeonPurple.copy(alpha = 0.05f), radius = 600f, center = Offset(size.width, size.height))
        }

        AnimatedContent(
            targetState = currentScreenState,
            transitionSpec = { fadeIn(tween(600)).togetherWith(fadeOut(tween(600))) },
            label = "AppNavigation"
        ) { target ->
            when (target) {
                "loading" -> LoadingScreen()
                "signin" -> SignInScreen(
                    repository = repository,
                    onAuthChanged = { refreshProfile() }
                )
                "role" -> RoleSelectScreen(
                    email = profile?.email.orEmpty(),
                    onRole = { role ->
                        scope.launch {
                            repository.saveRole(role)
                            refreshProfile()
                        }
                    },
                    onSignOut = {
                        repository.signOut()
                        profile = null
                    }
                )
                "producer" -> ProducerScreen(
                    repository = repository,
                    onSignOut = {
                        repository.signOut()
                        profile = null
                        screen = "home"
                    }
                )
                "detail" -> BusinessDetailScreen(
                    repository = repository,
                    businessId = selectedBusinessId,
                    onBack = { screen = "home" }
                )
                "directory" -> BuyerDirectoryScreen(
                    repository = repository,
                    onOpenBusiness = {
                        selectedBusinessId = it
                        screen = "detail"
                    },
                    onSignOut = {
                        repository.signOut()
                        profile = null
                        screen = "home"
                    }
                )
            }
        }
    }
}
