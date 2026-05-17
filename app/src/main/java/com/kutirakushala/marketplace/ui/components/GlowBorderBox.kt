package com.kutirakushala.marketplace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.kutirakushala.marketplace.ui.theme.CardBg
import com.kutirakushala.marketplace.ui.theme.NeonBlue
import com.kutirakushala.marketplace.ui.theme.NeonPurple

@Composable
fun GlowBorderBox(
    modifier: Modifier = Modifier,
    borderBrush: Brush = Brush.linearGradient(listOf(NeonBlue, NeonPurple)),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(CardBg)
            .border(1.dp, borderBrush, RoundedCornerShape(24.dp))
            .padding(1.dp), // To allow border to show
        content = content
    )
}
