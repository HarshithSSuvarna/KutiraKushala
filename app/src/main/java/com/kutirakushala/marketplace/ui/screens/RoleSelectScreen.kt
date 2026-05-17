package com.kutirakushala.marketplace.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kutirakushala.marketplace.data.model.Role
import com.kutirakushala.marketplace.ui.components.GlowBorderBox
import com.kutirakushala.marketplace.ui.theme.NeonBlue

@Composable
fun RoleSelectScreen(email: String, onRole: (Role) -> Unit, onSignOut: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Welcome to Kutira", style = MaterialTheme.typography.headlineMedium)
        Text(email, color = Color.Gray, fontSize = 14.sp)
        Spacer(Modifier.height(40.dp))
        
        GlowBorderBox(
            modifier = Modifier.fillMaxWidth().clickable { onRole(Role.Producer) },
            borderBrush = Brush.linearGradient(listOf(NeonBlue, Color.Transparent))
        ) {
            Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Store, null, tint = NeonBlue, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(16.dp))
                Text("I sell products", style = MaterialTheme.typography.titleLarge)
                Text("blue bg", color = NeonBlue, fontSize = 12.sp)
            }
        }
        
        Spacer(Modifier.height(20.dp))
        
        GlowBorderBox(
            modifier = Modifier.fillMaxWidth().clickable { onRole(Role.Buyer) },
            borderBrush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.3f), Color.Transparent))
        ) {
            Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Payments, null, tint = Color.White, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(16.dp))
                Text("I source products", style = MaterialTheme.typography.titleLarge)
                Text("light bg", color = Color.Gray, fontSize = 12.sp)
            }
        }
        
        Spacer(Modifier.height(40.dp))
        TextButton(onClick = onSignOut) {
            Text("Sign out", color = Color.White)
        }
    }
}
