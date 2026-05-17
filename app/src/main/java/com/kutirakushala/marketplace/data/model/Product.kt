package com.kutirakushala.marketplace.data.model

data class Product(
    val id: String = "",
    val name: String = "",
    val category: String = "Textiles",
    val price: String = "",
    val quantityValue: String = "", // e.g., "10"
    val quantityUnit: String = "kg", // e.g., "kg", "grams", "litres", "no.s"
    val description: String = "",
    val imageUrl: String = "",
    val stock: Int = 10
) {
    val displayQuantity: String
        get() = if (quantityValue.isBlank()) "" else "$quantityValue $quantityUnit/unit"
}
