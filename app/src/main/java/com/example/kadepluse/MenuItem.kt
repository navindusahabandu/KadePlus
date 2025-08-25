package com.example.kadepluse

data class MenuItem(
    val name: String,
    val description: String,
    val price: String,
    val category: String,
    val imageUrl: String = "",
    val restaurantName: String = ""
)
