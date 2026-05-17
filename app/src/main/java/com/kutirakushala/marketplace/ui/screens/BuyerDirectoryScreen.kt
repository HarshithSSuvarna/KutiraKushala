package com.kutirakushala.marketplace.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kutirakushala.marketplace.data.model.Business
import com.kutirakushala.marketplace.data.repository.MarketplaceRepository
import com.kutirakushala.marketplace.ui.components.BusinessCard
import com.kutirakushala.marketplace.ui.components.EmptyState
import com.kutirakushala.marketplace.ui.components.LoadingScreen
import com.kutirakushala.marketplace.ui.theme.DarkBg
import com.kutirakushala.marketplace.ui.theme.NeonCyan
import com.kutirakushala.marketplace.utils.Constants

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BuyerDirectoryScreen(repository: MarketplaceRepository, onOpenBusiness: (String) -> Unit, onSignOut: () -> Unit) {
    var businesses by remember { mutableStateOf(emptyList<Business>()) }
    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var category by remember { mutableStateOf("All") }
    var onlyAcceptingOrders by remember { mutableStateOf(false) }

    val filteredBusinesses = remember(businesses, search, category, onlyAcceptingOrders) {
        businesses.filter { b ->
            (category == "All" || b.categories.contains(category)) &&
            (b.name.contains(search, ignoreCase = true) || b.city.contains(search, ignoreCase = true)) &&
            (!onlyAcceptingOrders || (b.acceptingOrders && b.hasStock))
        }
    }

    LaunchedEffect(Unit) {
        businesses = runCatching { repository.loadBusinesses() }.getOrDefault(emptyList())
        loading = false
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Directory", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
                actions = { IconButton(onClick = onSignOut) { Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = Color.White) } }
            )
        }
    ) { padding ->
        if (loading) {
            LoadingScreen()
        } else {
            Column(Modifier.padding(padding).padding(20.dp)) {
                // Search Bar
                Row(
                    modifier = Modifier.fillMaxWidth().height(56.dp).background(Color(0xFF0D1117), RoundedCornerShape(28.dp)).border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(28.dp)).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.weight(1f),
                        textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                        cursorBrush = SolidColor(Color.White),
                        decorationBox = { innerTextField ->
                            if (search.isEmpty()) {
                                Text("Search", color = Color.Gray)
                            }
                            innerTextField()
                        }
                    )
                    Box(Modifier.size(40.dp).background(NeonCyan, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Search, null, tint = DarkBg)
                    }
                }
                
                Spacer(Modifier.height(16.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (listOf("All") + Constants.categories.take(4)).forEach {
                        FilterChip(
                            selected = category == it,
                            onClick = { category = it },
                            label = { Text(it) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan, selectedLabelColor = DarkBg, labelColor = Color.White)
                        )
                    }
                }
                
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(onlyAcceptingOrders, { onlyAcceptingOrders = it })
                    Text("Only show businesses accepting orders", color = Color.White, fontSize = 12.sp)
                }
                
                Spacer(Modifier.height(24.dp))
                Text("Featured", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))
                
                if (filteredBusinesses.isEmpty()) {
                    EmptyState("No matching businesses found.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredBusinesses) { b ->
                            BusinessCard(business = b, onClick = { onOpenBusiness(b.id) })
                        }
                    }
                }
            }
        }
    }
}
