package com.kutirakushala.marketplace

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.RequestOptions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val firebaseReady = runCatching { FirebaseApp.initializeApp(this) != null }.getOrDefault(false)
        setContent {
            KutiraTheme {
                AppRoot(firebaseReady)
            }
        }
    }
}

private enum class Role { Producer, Buyer }

private data class UserProfile(
    val id: String = "",
    val email: String = "",
    val role: Role? = null
)

private data class Business(
    val id: String = "",
    val name: String = "",
    val ownerName: String = "",
    val city: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val categories: List<String> = listOf("Textiles"),
    val capacity: String = "",
    val tagline: String = "",
    val acceptingOrders: Boolean = true
)

private data class Product(
    val id: String = "",
    val name: String = "",
    val category: String = "Textiles",
    val price: String = "",
    val quantity: String = "",
    val description: String = "",
    val imageUrl: String = ""
)

private val categories = listOf("Textiles", "Pottery", "Woodwork", "Jewelry", "Food", "Decor", "Wellness", "Handicrafts")

private class MarketplaceRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private val generativeModel = GenerativeModel(
        modelName = "gemini-1.5-flash",
        apiKey = "AIzaSyCRZaeff6VBqB-5Bjt2vmd75sCPiHE4Oss"
    )

    val currentUserId: String?
        get() = auth.currentUser?.uid

    suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
    }

    suspend fun createAccount(email: String, password: String) {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: return
        db.collection("users").document(user.uid).set(
            mapOf(
                "email" to email.trim(),
                "role" to null,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun signOut() {
        auth.signOut()
    }

    suspend fun profile(): UserProfile? {
        val user = auth.currentUser ?: return null
        val snapshot = db.collection("users").document(user.uid).get().await()
        if (!snapshot.exists()) {
            db.collection("users").document(user.uid).set(
                mapOf("email" to (user.email ?: ""), "role" to null, "createdAt" to FieldValue.serverTimestamp())
            ).await()
        }
        val role = snapshot.getString("role")?.let { runCatching { Role.valueOf(it) }.getOrNull() }
        return UserProfile(user.uid, user.email.orEmpty(), role)
    }

    suspend fun saveRole(role: Role) {
        val userId = currentUserId ?: return
        db.collection("users").document(userId).set(
            mapOf("role" to role.name, "updatedAt" to FieldValue.serverTimestamp()),
            com.google.firebase.firestore.SetOptions.merge()
        ).await()
    }

    suspend fun saveBusiness(business: Business) {
        val userId = currentUserId ?: return
        db.collection("businesses").document(userId).set(
            mapOf(
                "name" to business.name,
                "ownerName" to business.ownerName,
                "city" to business.city,
                "phone" to business.phone,
                "whatsapp" to business.whatsapp,
                "categories" to business.categories,
                "capacity" to business.capacity,
                "tagline" to business.tagline,
                "acceptingOrders" to business.acceptingOrders,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            com.google.firebase.firestore.SetOptions.merge()
        ).await()
    }

    suspend fun uploadImage(uri: Uri): String {
        val userId = currentUserId ?: return ""
        return try {
            val fileName = UUID.randomUUID().toString()
            val ref = storage.reference.child("businesses/$userId/products/$fileName")
            ref.putFile(uri).await()
            ref.downloadUrl.await().toString()
        } catch (e: Exception) {
            Log.e("Marketplace", "Upload failed", e)
            ""
        }
    }

    suspend fun generateDescription(productName: String, category: String): String? {
        return try {
            val prompt = "Generate a short, attractive product description for a $category item named $productName for a rural marketplace app."
            generativeModel.generateContent(prompt).text
        } catch (e: Exception) {
            Log.e("Marketplace", "AI Generation failed: ${e.message}", e)
            null
        }
    }

    suspend fun loadMyBusiness(): Business {
        val userId = currentUserId ?: return Business()
        val snapshot = db.collection("businesses").document(userId).get().await()
        return snapshot.toBusiness(userId)
    }

    suspend fun loadBusinesses(): List<Business> {
        return db.collection("businesses")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .get()
            .await()
            .documents
            .map { it.toBusiness(it.id) }
    }

    suspend fun loadBusiness(id: String): Business {
        return db.collection("businesses").document(id).get().await().toBusiness(id)
    }

    suspend fun saveProduct(product: Product) {
        val userId = currentUserId ?: return
        val collection = db.collection("businesses").document(userId).collection("products")
        val document = if (product.id.isBlank()) collection.document() else collection.document(product.id)
        document.set(
            mapOf(
                "name" to product.name,
                "category" to product.category,
                "price" to product.price,
                "quantity" to product.quantity,
                "description" to product.description,
                "imageUrl" to product.imageUrl,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteProduct(productId: String) {
        val userId = currentUserId ?: return
        db.collection("businesses").document(userId).collection("products").document(productId).delete().await()
    }

    suspend fun productsForBusiness(businessId: String): List<Product> {
        return db.collection("businesses").document(businessId)
            .collection("products")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .get()
            .await()
            .documents
            .map { it.toProduct(it.id) }
    }
}

private fun DocumentSnapshot.toBusiness(id: String): Business = Business(
    id = id,
    name = getString("name").orEmpty(),
    ownerName = getString("ownerName").orEmpty(),
    city = getString("city").orEmpty(),
    phone = getString("phone").orEmpty(),
    whatsapp = getString("whatsapp").orEmpty(),
    categories = get("categories") as? List<String> ?: listOf(getString("category") ?: "Textiles"),
    capacity = getString("capacity").orEmpty(),
    tagline = getString("tagline").orEmpty(),
    acceptingOrders = getBoolean("acceptingOrders") ?: true
)

private fun DocumentSnapshot.toProduct(id: String): Product = Product(
    id = id,
    name = getString("name").orEmpty(),
    category = getString("category") ?: "Textiles",
    price = getString("price").orEmpty(),
    quantity = getString("quantity").orEmpty(),
    description = getString("description").orEmpty(),
    imageUrl = getString("imageUrl").orEmpty()
)

// --- Neon Theme Definitions ---
private val NeonBlue = Color(0xFF00D2FF)
private val NeonPurple = Color(0xFF8E2DE2)
private val NeonCyan = Color(0xFF00F2FE)
private val DarkBg = Color(0xFF0A0E14)
private val CardBg = Color(0xFF1C1F26).copy(alpha = 0.8f)

@Composable
private fun KutiraTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = NeonBlue,
        secondary = NeonPurple,
        tertiary = NeonCyan,
        background = DarkBg,
        surface = Color(0xFF161B22),
        onPrimary = Color.White,
        onBackground = Color.White,
        onSurface = Color.White
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(
            headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, color = Color.White, fontFamily = FontFamily.Serif),
            headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color.White, fontFamily = FontFamily.Serif),
            titleLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 20.sp, color = Color.White),
            bodyLarge = TextStyle(fontSize = 16.sp, color = Color.White.copy(alpha = 0.9f))
        ),
        content = content
    )
}

// --- Helper UI Components ---

@Composable
private fun GlowBorderBox(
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

@Composable
private fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    gradient: Brush = Brush.horizontalGradient(listOf(Color(0xFF3A7BD5), Color(0xFF00D2FF)))
) {
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = NeonBlue, spotColor = NeonBlue),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (enabled) gradient else Brush.horizontalGradient(listOf(Color.Gray, Color.DarkGray))),
            contentAlignment = Alignment.Center
        ) {
            if (busy) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Text(text, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
            }
        }
    }
}

@Composable
private fun NeonTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector? = null,
    isPassword: Boolean = false,
    placeholder: String = ""
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = Color.Gray) },
            leadingIcon = icon?.let { { Icon(it, null, tint = NeonBlue, modifier = Modifier.size(20.dp)) } },
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF0D1117),
                unfocusedContainerColor = Color(0xFF0D1117),
                focusedBorderColor = NeonBlue,
                unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )
    }
}

// --- Screens ---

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
                "signin" -> SignInScreen(onAuthChanged = { refreshProfile() }, repository = repository)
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

@Composable
private fun FirebaseSetupScreen() {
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
private fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = NeonBlue, strokeWidth = 3.dp)
    }
}

@Composable
private fun SignInScreen(repository: MarketplaceRepository, onAuthChanged: () -> Unit) {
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

@Composable
private fun RoleSelectScreen(email: String, onRole: (Role) -> Unit, onSignOut: () -> Unit) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProducerScreen(repository: MarketplaceRepository, onSignOut: () -> Unit) {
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
            
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(products) { product ->
                    GlowBorderBox(modifier = Modifier.size(100.dp).clickable { editingProduct = product }) {
                        if (product.imageUrl.isNotBlank()) {
                            Image(rememberAsyncImagePainter(product.imageUrl), null, contentScale = ContentScale.Crop)
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Image, null, tint = Color.White.copy(alpha = 0.2f))
                            }
                        }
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

    if (editingBusiness) {
        EditorOverlay(title = "Edit Business Info", onDismiss = { editingBusiness = false }) {
            var b by remember { mutableStateOf(business) }
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                NeonTextField(b.name, { b = b.copy(name = it) }, "Business Name (Required)")
                NeonTextField(b.ownerName, { b = b.copy(ownerName = it) }, "Owner Name (Required)")
                NeonTextField(b.city, { b = b.copy(city = it) }, "City (Required)")
                NeonTextField(b.phone, { b = b.copy(phone = it) }, "Phone Number (Required)")
                NeonTextField(b.whatsapp, { b = b.copy(whatsapp = it) }, "WhatsApp Number (Optional)")
                Text("Categories (Required)", color = Color.Gray, fontSize = 14.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = b.categories.contains(cat),
                            onClick = {
                                val newCats = if (b.categories.contains(cat)) {
                                    if (b.categories.size > 1) b.categories - cat else b.categories
                                } else {
                                    b.categories + cat
                                }
                                b = b.copy(categories = newCats)
                            },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan, selectedLabelColor = DarkBg, labelColor = Color.White)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(b.acceptingOrders, { b = b.copy(acceptingOrders = it) })
                    Text("Accepting new orders?", fontSize = 14.sp, color = Color.White)
                }
                NeonButton("Save Profile", onClick = {
                    if (b.name.isNotBlank() && b.ownerName.isNotBlank() && b.city.isNotBlank() && b.phone.isNotBlank()) {
                        scope.launch { repository.saveBusiness(b); editingBusiness = false; reload() }
                    }
                })
            }
        }
    }

    editingProduct?.let { product ->
        EditorOverlay(title = "Edit Product", onDismiss = { editingProduct = null }) {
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
                Text("Category", color = Color.Gray, fontSize = 14.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = p.category == cat,
                            onClick = { p = p.copy(category = cat) },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan, selectedLabelColor = DarkBg, labelColor = Color.White)
                        )
                    }
                }
                NeonTextField(p.price, { p = p.copy(price = it) }, "Price", placeholder = "₹500")
                
                NeonButton(if (p.imageUrl.isBlank()) "Upload Image" else "Change Image", onClick = { launcher.launch("image/*") })
                if (p.imageUrl.isNotBlank()) {
                    Image(rememberAsyncImagePainter(p.imageUrl), null, modifier = Modifier.size(100.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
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
                                    val desc = repository.generateDescription(p.name, p.category)
                                    if (desc != null) {
                                        p = p.copy(description = desc)
                                    } else {
                                        aiError = "AI generation failed. Please check your quota or API key."
                                    }
                                    generating = false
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
                    scope.launch { repository.saveProduct(p); editingProduct = null; reload() }
                })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BuyerDirectoryScreen(repository: MarketplaceRepository, onOpenBusiness: (String) -> Unit, onSignOut: () -> Unit) {
    var businesses by remember { mutableStateOf(emptyList<Business>()) }
    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var category by remember { mutableStateOf("All") }
    var onlyAcceptingOrders by remember { mutableStateOf(false) }

    val filteredBusinesses = remember(businesses, search, category, onlyAcceptingOrders) {
        businesses.filter { b ->
            (category == "All" || b.categories.contains(category)) &&
            (b.name.contains(search, ignoreCase = true) || b.city.contains(search, ignoreCase = true)) &&
            (!onlyAcceptingOrders || b.acceptingOrders)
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
                listOf("All", "Textiles", "Pottery", "Jewelry", "Food").forEach {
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
            
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filteredBusinesses) { b ->
                    GlowBorderBox(modifier = Modifier.fillMaxWidth().clickable { onOpenBusiness(b.id) }, borderBrush = Brush.linearGradient(listOf(NeonBlue, NeonPurple))) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(48.dp).background(Color(0xFF0D1117), CircleShape).border(1.dp, NeonBlue, CircleShape), contentAlignment = Alignment.Center) {
                                Text(b.name.take(1), color = NeonBlue, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(b.name, fontWeight = FontWeight.Bold)
                                Surface(color = Color.White.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp)) {
                                    Text(if(b.acceptingOrders) "OPEN" else "CLOSED", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, color = if(b.acceptingOrders) NeonCyan else Color.Gray)
                                }
                            }
                            Icon(Icons.Rounded.CheckCircle, null, tint = NeonBlue, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BusinessDetailScreen(repository: MarketplaceRepository, businessId: String, onBack: () -> Unit) {
    // Detail screen following similar glassmorphism
    var business by remember { mutableStateOf(Business(id = businessId)) }
    var products by remember { mutableStateOf(emptyList<Product>()) }
    var loading by remember { mutableStateOf(true) }
    val context = LocalContext.current

    LaunchedEffect(businessId) {
        business = runCatching { repository.loadBusiness(businessId) }.getOrDefault(Business(id = businessId))
        products = runCatching { repository.productsForBusiness(businessId) }.getOrDefault(emptyList())
        loading = false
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
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/${business.whatsapp}"))
                                context.startActivity(intent)
                            }, modifier = Modifier.weight(1f), gradient = Brush.horizontalGradient(listOf(Color(0xFF00B09B), Color(0xFF96C93D))))
                        }
                    }
                }
            }
            item { Text("Products", style = MaterialTheme.typography.titleLarge) }
            items(products) { p ->
                GlowBorderBox(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp)) {
                        Box(Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)).background(Color.Gray)) {
                            if (p.imageUrl.isNotBlank()) Image(rememberAsyncImagePainter(p.imageUrl), null, contentScale = ContentScale.Crop)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(p.name, fontWeight = FontWeight.Bold)
                            Text(p.price, color = NeonPurple)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorOverlay(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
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

@Composable
private fun EmptyState(text: String) {
    Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.SearchOff, null, Modifier.size(64.dp), tint = Color.White.copy(alpha = 0.1f))
        Text(text, color = Color.Gray, textAlign = TextAlign.Center)
    }
}
