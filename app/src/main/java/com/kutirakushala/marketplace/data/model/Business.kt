package com.kutirakushala.marketplace.data.model

data class Business(
    val id: String = "",
    val name: String = "",
    val ownerName: String = "",
    val city: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val categories: List<String> = listOf("Textiles"),
    val capacity: String = "",
    val tagline: String = "",
    val acceptingOrders: Boolean = true,
    val hasStock: Boolean = true
)
