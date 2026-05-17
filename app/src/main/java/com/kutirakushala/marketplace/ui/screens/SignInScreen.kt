package com.kutirakushala.marketplace.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kutirakushala.marketplace.data.repository.MarketplaceRepository
import com.kutirakushala.marketplace.ui.components.GlowBorderBox
import com.kutirakushala.marketplace.ui.components.NeonButton
import com.kutirakushala.marketplace.ui.components.NeonTextField
import com.kutirakushala.marketplace.ui.theme.NeonBlue
import com.kutirakushala.marketplace.ui.theme.NeonPurple
import kotlinx.coroutines.launch

@Composable
fun SignInScreen(repository: MarketplaceRepository, onAuthChanged: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun runAuth(create: Boolean) {
        busy = true
        error = null
        scope.launch {
            val result = runCatching {
                if (create) repository.createAccount(email, password) else repository.signIn(email, password)
            }
            busy = false
            result.onSuccess { onAuthChanged() }
            result.onFailure { error = it.localizedMessage ?: "Authentication failed." }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        GlowBorderBox {
            Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(64.dp).background(Color(0xFF161B22), CircleShape).border(1.dp, NeonPurple, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Storefront, null, tint = NeonPurple, modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text("Kutira Kushala", style = MaterialTheme.typography.headlineLarge)
                Text("Producer-to-Buyer Marketplace", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                
                Spacer(Modifier.height(32.dp))
                
                NeonTextField(value = email, onValueChange = { email = it }, label = "Email", icon = Icons.Rounded.Email)
                Spacer(Modifier.height(16.dp))
                NeonTextField(value = password, onValueChange = { password = it }, label = "Password", icon = Icons.Rounded.Lock, isPassword = true)
                
                error?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it, color = Color.Red, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
                
                Spacer(Modifier.height(32.dp))
                
                NeonButton(
                    text = "Sign In",
                    onClick = { runAuth(false) },
                    busy = busy,
                    enabled = email.isNotBlank() && password.length >= 6,
                    gradient = Brush.horizontalGradient(listOf(NeonPurple, NeonBlue))
                )
                
                TextButton(onClick = { runAuth(true) }, enabled = !busy) {
                    Text("Create new account", color = Color.Gray, fontSize = 12.sp)
                }
            }
        }
    }
}
