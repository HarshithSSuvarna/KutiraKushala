package com.kutirakushala.marketplace.ui.screens

import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kutirakushala.marketplace.data.model.Business
import com.kutirakushala.marketplace.data.model.Product
import com.kutirakushala.marketplace.data.repository.MarketplaceRepository
import com.kutirakushala.marketplace.ui.components.*
import com.kutirakushala.marketplace.ui.theme.DarkBg
import com.kutirakushala.marketplace.ui.theme.NeonBlue
import com.kutirakushala.marketplace.ui.theme.NeonCyan
import com.kutirakushala.marketplace.utils.Constants
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProducerScreen(repository: MarketplaceRepository, onSignOut: () -> Unit) {
    var business by remember { mutableStateOf(Business()) }
    var products by remember { mutableStateOf(emptyList<Product>()) }
    var editingBusiness by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun reload() {
        loading = true
        scope.launch {
            business = runCatching { repository.loadMyBusiness() }.getOrDefault(Business())
            products = runCatching { repository.productsForBusiness(repository.currentUserId.orEmpty()) }.getOrDefault(emptyList())
            loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    if (editingBusiness) {
        BackHandler { editingBusiness = false }
    }
    if (editingProduct != null) {
        BackHandler { editingProduct = null }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Producer Hub", style = MaterialTheme.typography.headlineMedium) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
                actions = { IconButton(onClick = onSignOut) { Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = Color.White) } }
            )
        }
    ) { padding ->
        if (loading) {
            LoadingScreen()
        } else {
            Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
                // Main Business Card
                GlowBorderBox(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier.size(80.dp).background(Color(0xFF0D1117), CircleShape).border(2.dp, NeonBlue, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(business.name.take(1).ifBlank { "K" }, fontSize = 40.sp, fontWeight = FontWeight.Bold, color = NeonBlue)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("${business.name.ifBlank { "Name" }} • ${business.categories.joinToString()}", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = Color.White.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    if (business.acceptingOrders) "OPEN" else "CLOSED",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            IconButton(onClick = { editingBusiness = true }) {
                                Icon(Icons.Rounded.Edit, "Edit", tint = NeonCyan, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                
                Spacer(Modifier.height(32.dp))
                Text("Your Products", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))
                
                if (products.isEmpty()) {
                    EmptyState("You haven't added any products yet.")
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(products) { product ->
                            ProductCard(
                                product = product,
                                onClick = { editingProduct = product },
                                modifier = Modifier.size(100.dp)
                            )
                        }
                    }
                }
                
                Spacer(Modifier.weight(1f))
                NeonButton(
                    text = "Add New +",
                    onClick = { editingProduct = Product() },
                    gradient = Brush.horizontalGradient(listOf(Color(0xFF0052D4), Color(0xFF4364F7), Color(0xFF6FB1FC)))
                )
            }
        }
    }

    if (editingBusiness) {
        EditorOverlay(title = "Edit Business Info", onDismiss = { editingBusiness = false }) {
            var b by remember { mutableStateOf(business) }
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                NeonTextField(b.name, { b = b.copy(name = it) }, "Business Name (Required)")
                NeonTextField(b.ownerName, { b = b.copy(ownerName = it) }, "Owner Name (Required)")
                NeonTextField(b.city, { b = b.copy(city = it) }, "City (Required)")
                NeonTextField(b.phone, { b = b.copy(phone = it) }, "Phone Number (Required)", keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone))
                NeonTextField(b.whatsapp, { b = b.copy(whatsapp = it) }, "WhatsApp Number (Optional)", keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone))
                
                NeonDropdown(
                    value = b.categories.firstOrNull() ?: "Textiles",
                    onValueChange = { b = b.copy(categories = listOf(it)) },
                    label = "Primary Category (Required)",
                    options = Constants.categories
                )

                NeonButton("Save Profile", onClick = {
                    if (b.name.isNotBlank() && b.ownerName.isNotBlank() && b.city.isNotBlank() && b.phone.isNotBlank()) {
                        scope.launch { repository.saveBusiness(b); editingBusiness = false; reload() }
                    }
                })
            }
        }
    }

    editingProduct?.let { product ->
        EditorOverlay(title = if (product.id.isBlank()) "Add Product" else "Edit Product", onDismiss = { editingProduct = null }) {
            var p by remember { mutableStateOf(product) }
            var generating by remember { mutableStateOf(false) }
            var aiError by remember { mutableStateOf<String?>(null) }
            val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
                uri?.let {
                    scope.launch {
                        val url = repository.uploadImage(it)
                        p = p.copy(imageUrl = url)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                NeonTextField(p.name, { p = p.copy(name = it) }, "Product Name")
                
                NeonDropdown(
                    value = p.category,
                    onValueChange = { p = p.copy(category = it) },
                    label = "Category",
                    options = Constants.categories
                )

                NeonTextField(p.price, { p = p.copy(price = it) }, "Price (in Rs.)", placeholder = "e.g. 500", keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(0.6f)) {
                        NeonTextField(p.quantityValue, { p = p.copy(quantityValue = it) }, "Unit Quantity", placeholder = "e.g. 500", keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                    }
                    Box(Modifier.weight(0.4f)) {
                        NeonDropdown(
                            value = p.quantityUnit,
                            onValueChange = { p = p.copy(quantityUnit = it) },
                            label = "Unit",
                            options = listOf("kg", "grams", "litres", "ml", "pieces", "packs")
                        )
                    }
                }

                Text("Stock: ${p.stock} units", color = Color.White)
                Slider(
                    value = p.stock.toFloat(),
                    onValueChange = { p = p.copy(stock = it.toInt()) },
                    valueRange = 0f..100f,
                    steps = 100,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                )

                NeonButton(if (p.imageUrl.isBlank()) "Upload Image" else "Change Image", onClick = { launcher.launch("image/*") })
                if (p.imageUrl.isNotBlank()) {
                    ProductImage(p.imageUrl, Modifier.size(100.dp).clip(RoundedCornerShape(8.dp)))
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        NeonTextField(p.description, { p = p.copy(description = it) }, "Description")
                    }
                    IconButton(
                        onClick = {
                            if (p.name.isNotBlank()) {
                                scope.launch {
                                    generating = true
                                    aiError = null
                                    try {
                                        val desc = repository.generateDescription(p.name, p.category)
                                        p = p.copy(description = desc)
                                    } catch (e: Exception) {
                                        Log.e("Marketplace", "UI AI Generation error", e)
                                        aiError = "Could not generate description. Please try again."
                                    } finally {
                                        generating = false
                                    }
                                }
                            }
                        },
                        enabled = !generating
                    ) {
                        if (generating) CircularProgressIndicator(Modifier.size(24.dp), color = NeonCyan)
                        else Icon(Icons.Rounded.AutoAwesome, "AI Generate", tint = NeonCyan)
                    }
                }
                
                aiError?.let {
                    Text(it, color = Color.Red, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp))
                }
                
                NeonButton("Save Product", onClick = {
                    if (p.name.isNotBlank() && p.price.isNotBlank()) {
                        scope.launch { repository.saveProduct(p); editingProduct = null; reload() }
                    }
                })

                if (p.id.isNotBlank()) {
                    TextButton(onClick = {
                        scope.launch { repository.deleteProduct(p.id); editingProduct = null; reload() }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Delete Product", color = Color.Red.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}
