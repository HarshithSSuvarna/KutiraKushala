package com.kutirakushala.marketplace.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.kutirakushala.marketplace.data.model.Business
import com.kutirakushala.marketplace.data.model.Product
import com.kutirakushala.marketplace.data.repository.MarketplaceRepository
import com.kutirakushala.marketplace.ui.components.*
import com.kutirakushala.marketplace.ui.theme.NeonBlue
import com.kutirakushala.marketplace.ui.theme.NeonCyan
import com.kutirakushala.marketplace.ui.theme.NeonPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessDetailScreen(repository: MarketplaceRepository, businessId: String, onBack: () -> Unit) {
    var business by remember { mutableStateOf(Business(id = businessId)) }
    var products by remember { mutableStateOf(emptyList<Product>()) }
    var loading by remember { mutableStateOf(true) }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    val context = LocalContext.current

    LaunchedEffect(businessId) {
        business = runCatching { repository.loadBusiness(businessId) }.getOrDefault(Business(id = businessId))
        products = runCatching { repository.productsForBusiness(businessId) }.getOrDefault(emptyList())
        loading = false
    }

    if (selectedProduct != null) {
        BackHandler { selectedProduct = null }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(business.name, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White) } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        if (loading) {
            LoadingScreen()
        } else {
            LazyColumn(Modifier.padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                item {
                    GlowBorderBox(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(24.dp)) {
                            Text(business.name, style = MaterialTheme.typography.headlineMedium)
                            Text("${business.ownerName} • ${business.city}", color = NeonBlue)
                            Text(business.categories.joinToString(" | "), color = Color.Gray, fontSize = 14.sp)
                            Spacer(Modifier.height(24.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                NeonButton("Call", onClick = {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${business.phone}"))
                                    context.startActivity(intent)
                                }, modifier = Modifier.weight(1f))
                                NeonButton("WhatsApp", onClick = {
                                    val cleanPhone = business.whatsapp.filter { it.isDigit() }
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleanPhone"))
                                    context.startActivity(intent)
                                }, modifier = Modifier.weight(1f), gradient = Brush.horizontalGradient(listOf(Color(0xFF00B09B), Color(0xFF96C93D))))
                            }
                        }
                    }
                }
                item { Text("Products", style = MaterialTheme.typography.titleLarge) }
                if (products.isEmpty()) {
                    item { EmptyState("No products listed yet.") }
                }
                items(products) { p ->
                    ProductCard(
                        product = p,
                        onClick = { selectedProduct = p },
                        modifier = Modifier.fillMaxWidth(),
                        horizontal = true
                    )
                }
            }
        }
    }

    selectedProduct?.let { p ->
        EditorOverlay(title = "Product Details", onDismiss = { selectedProduct = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (p.imageUrl.isNotBlank()) {
                    Image(
                        painter = rememberAsyncImagePainter(p.imageUrl),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Text(p.name, style = MaterialTheme.typography.headlineMedium)
                if (p.displayQuantity.isNotBlank()) {
                    Text("Content: ${p.displayQuantity}", color = Color.Gray, fontSize = 14.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Price: Rs. ${p.price}", style = MaterialTheme.typography.titleLarge, color = NeonCyan)
                    if (p.stock == 0) {
                        Spacer(Modifier.width(12.dp))
                        Surface(color = Color.Red.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                            Text("OUT OF STOCK", color = Color.Red, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Spacer(Modifier.width(12.dp))
                        Text("${p.stock} units available", color = Color.Gray, fontSize = 14.sp)
                    }
                }
                Text(p.category, color = NeonPurple, fontSize = 14.sp)
                
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                
                Text("Description", fontWeight = FontWeight.Bold, color = Color.Gray)
                Text(p.description, style = MaterialTheme.typography.bodyLarge)
                
                Spacer(Modifier.height(24.dp))
                NeonButton("Close", onClick = { selectedProduct = null })
            }
        }
    }
}
