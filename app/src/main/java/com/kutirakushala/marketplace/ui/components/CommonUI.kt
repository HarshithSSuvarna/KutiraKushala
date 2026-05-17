package com.kutirakushala.marketplace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kutirakushala.marketplace.ui.theme.DarkBg
import com.kutirakushala.marketplace.ui.theme.NeonBlue

@Composable
fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = NeonBlue, strokeWidth = 3.dp)
    }
}

@Composable
fun EmptyState(text: String) {
    Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.SearchOff, null, Modifier.size(64.dp), tint = Color.White.copy(alpha = 0.1f))
        Text(text, color = Color.Gray, textAlign = TextAlign.Center)
    }
}

@Composable
fun FirebaseSetupScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        GlowBorderBox(Modifier.padding(32.dp)) {
            Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.CloudOff, null, tint = NeonBlue, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(24.dp))
                Text("Connect Firebase", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text("Add google-services.json to your project.", textAlign = TextAlign.Center, color = Color.Gray)
            }
        }
    }
}

@Composable
fun EditorOverlay(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DarkBg.copy(alpha = 0.95f)
    ) {
        Column(Modifier.padding(24.dp).verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
            }
            Spacer(Modifier.height(32.dp))
            content()
        }
    }
}
