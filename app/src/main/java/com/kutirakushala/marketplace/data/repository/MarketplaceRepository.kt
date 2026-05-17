package com.kutirakushala.marketplace.data.repository

import android.net.Uri
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.kutirakushala.marketplace.data.ai.GenAiHelper
import com.kutirakushala.marketplace.data.model.Business
import com.kutirakushala.marketplace.data.model.Product
import com.kutirakushala.marketplace.data.model.Role
import com.kutirakushala.marketplace.data.model.UserProfile
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MarketplaceRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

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
            SetOptions.merge()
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
                "hasStock" to business.hasStock,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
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

    suspend fun generateDescription(productName: String, category: String): String {
        return GenAiHelper.generateDescription(productName, category)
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
                "quantityValue" to product.quantityValue,
                "quantityUnit" to product.quantityUnit,
                "description" to product.description,
                "imageUrl" to product.imageUrl,
                "stock" to product.stock,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        // Update hasStock flag for business
        updateBusinessStockStatus(userId)
    }

    suspend fun deleteProduct(productId: String) {
        val userId = currentUserId ?: return
        db.collection("businesses").document(userId).collection("products").document(productId).delete().await()
        updateBusinessStockStatus(userId)
    }

    private suspend fun updateBusinessStockStatus(businessId: String) {
        val products = productsForBusiness(businessId)
        val hasStock = products.any { it.stock > 0 }
        db.collection("businesses").document(businessId).update("hasStock", hasStock).await()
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
        acceptingOrders = getBoolean("acceptingOrders") ?: true,
        hasStock = getBoolean("hasStock") ?: true
    )

    private fun DocumentSnapshot.toProduct(id: String): Product = Product(
        id = id,
        name = getString("name").orEmpty(),
        category = getString("category") ?: "Textiles",
        price = getString("price").orEmpty(),
        quantityValue = getString("quantityValue").orEmpty(),
        quantityUnit = getString("quantityUnit") ?: "kg",
        description = getString("description").orEmpty(),
        imageUrl = getString("imageUrl").orEmpty(),
        stock = getLong("stock")?.toInt() ?: 10
    )
}
