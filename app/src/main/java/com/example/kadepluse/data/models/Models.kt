package com.example.kadepluse.data.models

data class User(
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val phone: String = "",
    val role: UserRole = UserRole.CUSTOMER,
    val restaurantName: String? = null, // Only for business owners
    val address: String = "",
    val profileImageUrl: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isActive: Boolean = true
)

enum class UserRole {
    CUSTOMER,
    BUSINESS_OWNER,
    DELIVERY_AGENT
}

data class Restaurant(
    val id: String = "",
    val name: String = "",
    val ownerId: String = "",
    val description: String = "",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val imageUrl: String = "",
    val rating: Float = 0f,
    val isOpen: Boolean = true,
    val deliveryFee: Double = 0.0,
    val minOrderAmount: Double = 0.0,
    val estimatedDeliveryTime: Int = 30, // in minutes
    val createdAt: Long = System.currentTimeMillis()
)

data class Product(
    val id: String = "",
    val restaurantId: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val category: String = "",
    val imageUrl: String = "",
    val isAvailable: Boolean = true,
    val preparationTime: Int = 15, // in minutes
    val ingredients: List<String> = emptyList(),
    val nutritionInfo: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class Order(
    val id: String = "",
    val customerId: String = "",
    val restaurantId: String = "",
    val deliveryAgentId: String? = null,
    val items: List<OrderItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val deliveryAddress: String = "",
    val customerPhone: String = "",
    val status: OrderStatus = OrderStatus.PENDING,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH_ON_DELIVERY,
    val paymentStatus: PaymentStatus = PaymentStatus.PENDING,
    val estimatedDeliveryTime: Long = 0,
    val actualDeliveryTime: Long? = null,
    val specialInstructions: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class OrderItem(
    val productId: String = "",
    val productName: String = "",
    val quantity: Int = 1,
    val unitPrice: Double = 0.0,
    val totalPrice: Double = 0.0,
    val specialRequests: String = ""
)

enum class OrderStatus {
    PENDING,           // Order placed, waiting for restaurant confirmation
    CONFIRMED,         // Restaurant confirmed the order
    PREPARING,         // Restaurant is preparing the food
    READY_FOR_PICKUP,  // Food is ready, waiting for delivery agent
    PICKED_UP,         // Delivery agent picked up the order
    OUT_FOR_DELIVERY,  // Order is being delivered
    DELIVERED,         // Order successfully delivered
    CANCELLED,         // Order was cancelled
    REJECTED           // Restaurant rejected the order
}

enum class PaymentMethod {
    CASH_ON_DELIVERY,
    CARD,
    DIGITAL_WALLET
}

enum class PaymentStatus {
    PENDING,
    COMPLETED,
    FAILED,
    REFUNDED
}

data class DeliveryAgent(
    val userId: String = "",
    val isAvailable: Boolean = true,
    val currentLocation: Location? = null,
    val vehicleType: String = "",
    val vehicleNumber: String = "",
    val rating: Float = 0f,
    val totalDeliveries: Int = 0,
    val earningsToday: Double = 0.0,
    val earningsTotal: Double = 0.0
)

data class Location(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val address: String = ""
)
