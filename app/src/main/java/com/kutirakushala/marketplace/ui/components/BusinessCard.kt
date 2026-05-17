package com.kutirakushala.marketplace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kutirakushala.marketplace.data.model.Business
import com.kutirakushala.marketplace.ui.theme.DarkBg
import com.kutirakushala.marketplace.ui.theme.NeonBlue
import com.kutirakushala.marketplace.ui.theme.NeonCyan
import com.kutirakushala.marketplace.ui.theme.NeonPurple

@Composable
fun BusinessCard(
    business: Business,
    onClick: () -> Unit
) {
    GlowBorderBox(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        borderBrush = Brush.linearGradient(listOf(NeonBlue, NeonPurple))
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .background(Color(0xFF0D1117), CircleShape)
                    .border(1.dp, NeonBlue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    business.name.take(1).ifBlank { "B" },
                    color = NeonBlue,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(business.name, fontWeight = FontWeight.Bold)
                Surface(color = Color.White.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp)) {
                    Text(
                        if (business.acceptingOrders) "OPEN" else "CLOSED",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 10.sp,
                        color = if (business.acceptingOrders) NeonCyan else Color.Gray
                    )
                }
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = NeonBlue, modifier = Modifier.size(20.dp))
        }
    }
}
