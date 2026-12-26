package com.example.baocao.model

data class Ingredient(
    val id: Long = 0,
    val name: String,
    val quantity: Double,
    val unit: String,
    val expiry: String,
    val status: String,
    val warning: String? = null,
    val shouldUseSoon: Boolean = false,
    val imageRes: Int,
    val formattedQuantity: String = quantity.toString()
)