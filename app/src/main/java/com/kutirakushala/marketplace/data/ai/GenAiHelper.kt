package com.kutirakushala.marketplace.data.ai

object GenAiHelper {

    fun generateDescription(productName: String, category: String): String {
        val name = productName.trim().ifBlank { "This handcrafted item" }
        val cat = category.lowercase().trim()
        
        val specificDetail = when (cat) {
            "food" -> "Prepared in small batches using traditional recipes to ensure authentic taste and peak freshness."
            "textiles" -> "Woven with high-quality fibers featuring durable stitching and artistic patterns suitable for everyday elegance."
            "pottery" -> "Meticulously molded from natural clay and kiln-fired to achieve a timeless, earthy finish unique to every piece."
            "woodwork" -> "Carved from sustainably sourced wood, showcasing natural grain patterns and a smooth, hand-polished texture."
            "jewelry" -> "Intricately designed statement piece that combines traditional motifs with modern aesthetics for a standout look."
            "decor" -> "A perfect blend of culture and style designed to breathe life and warmth into any living space."
            "wellness" -> "Crafted using natural, soothing ingredients aimed at promoting holistic health and a balanced lifestyle."
            "handicrafts" -> "A testament to generational skills, each piece tells a story of heritage and dedicated craftsmanship."
            else -> "A premium quality local product designed for buyers who value reliability, authenticity, and fine detail."
        }

        return "$name is a premium $category product made with exceptional care. $specificDetail Ideal for wholesale buyers seeking transparent pricing and steady supply capacity."
    }

    fun suggestBusinessTagline(skillArea: String, city: String): String {
        val s = skillArea.trim().ifBlank { "cottage industry excellence" }
        val d = city.trim().ifBlank { "our region" }
        return "Trusted $s from $d — your reliable partner for bulk orders with transparent wholesale pricing."
    }
}
