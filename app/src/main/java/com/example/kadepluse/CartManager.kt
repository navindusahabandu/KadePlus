package com.example.kadepluse

data class CartItem(
    val menuItem: MenuItem,
    var quantity: Int = 1
) {
    val totalPrice: Double
        get() = menuItem.price.replace("Rs. ", "").toDoubleOrNull() ?: 0.0 * quantity
}

object CartManager {
    private val cartItems = mutableListOf<CartItem>()
    
    fun addItem(menuItem: MenuItem) {
        val existingItem = cartItems.find { it.menuItem.name == menuItem.name }
        if (existingItem != null) {
            existingItem.quantity++
        } else {
            cartItems.add(CartItem(menuItem, 1))
        }
    }
    
    fun removeItem(menuItem: MenuItem) {
        val existingItem = cartItems.find { it.menuItem.name == menuItem.name }
        if (existingItem != null) {
            if (existingItem.quantity > 1) {
                existingItem.quantity--
            } else {
                cartItems.remove(existingItem)
            }
        }
    }
    
    fun updateQuantity(menuItem: MenuItem, newQuantity: Int) {
        val existingItem = cartItems.find { it.menuItem.name == menuItem.name }
        if (existingItem != null) {
            if (newQuantity <= 0) {
                cartItems.remove(existingItem)
            } else {
                existingItem.quantity = newQuantity
            }
        }
    }
    
    fun getCartItems(): List<CartItem> = cartItems.toList()
    
    fun getItemQuantity(menuItem: MenuItem): Int {
        return cartItems.find { it.menuItem.name == menuItem.name }?.quantity ?: 0
    }
    
    fun getTotalItems(): Int = cartItems.sumOf { it.quantity }
    
    fun getTotalPrice(): Double {
        return cartItems.sumOf { 
            val itemPrice = it.menuItem.price.replace("Rs. ", "").toDoubleOrNull() ?: 0.0
            itemPrice * it.quantity
        }
    }
    
    fun clearCart() {
        cartItems.clear()
    }

    fun isEmpty(): Boolean = cartItems.isEmpty()
}
