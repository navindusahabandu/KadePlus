package com.example.kadepluse.data.repository

import com.example.kadepluse.data.models.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    
    fun getCurrentUser(): FirebaseUser? = auth.currentUser
    
    private fun getCollectionNameForRole(role: UserRole): String {
        return when (role) {
            UserRole.CUSTOMER -> "customers"
            UserRole.BUSINESS_OWNER -> "business_owners"
            UserRole.DELIVERY_AGENT -> "delivery_agents"
        }
    }
    
    suspend fun signIn(email: String, password: String): Result<FirebaseUser> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            Result.success(result.user!!)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun signUp(email: String, password: String, userData: User): Result<FirebaseUser> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val user = result.user!!
            
            // Save user data to Firestore in role-specific collection
            val userWithId = userData.copy(uid = user.uid)
            val collectionName = getCollectionNameForRole(userData.role)
            firestore.collection(collectionName).document(user.uid).set(userWithId).await()
            
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun signOut() {
        auth.signOut()
    }
    
    suspend fun getUserData(uid: String): Result<User> {
        return try {
            // Try to find user in each collection
            val collections = listOf("customers", "business_owners", "delivery_agents")
            
            for (collectionName in collections) {
                val document = firestore.collection(collectionName).document(uid).get().await()
                if (document.exists()) {
                    val user = document.toObject(User::class.java)
                    if (user != null) {
                        return Result.success(user)
                    }
                }
            }
            
            Result.failure(Exception("User not found in any collection"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateUserProfile(uid: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            // Find user in the correct collection first
            val collections = listOf("customers", "business_owners", "delivery_agents")
            
            for (collectionName in collections) {
                val document = firestore.collection(collectionName).document(uid).get().await()
                if (document.exists()) {
                    firestore.collection(collectionName).document(uid).update(updates).await()
                    return Result.success(Unit)
                }
            }
            
            Result.failure(Exception("User not found in any collection"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class RestaurantRepository {
    private val firestore = FirebaseFirestore.getInstance()
    
    suspend fun createRestaurant(restaurant: Restaurant): Result<String> {
        return try {
            val docRef = firestore.collection("restaurants").add(restaurant).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getRestaurant(restaurantId: String): Result<Restaurant> {
        return try {
            val document = firestore.collection("restaurants").document(restaurantId).get().await()
            val restaurant = document.toObject(Restaurant::class.java)
            if (restaurant != null) {
                Result.success(restaurant.copy(id = document.id))
            } else {
                Result.failure(Exception("Restaurant not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getRestaurantsByOwner(ownerId: String): Result<List<Restaurant>> {
        return try {
            val querySnapshot = firestore.collection("restaurants")
                .whereEqualTo("ownerId", ownerId)
                .get()
                .await()
            
            val restaurants = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Restaurant::class.java)?.copy(id = doc.id)
            }
            Result.success(restaurants)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getAllRestaurants(): Result<List<Restaurant>> {
        return try {
            val querySnapshot = firestore.collection("restaurants")
                .whereEqualTo("isOpen", true)
                .orderBy("rating", Query.Direction.DESCENDING)
                .get()
                .await()
            
            val restaurants = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Restaurant::class.java)?.copy(id = doc.id)
            }
            Result.success(restaurants)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateRestaurant(restaurantId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            firestore.collection("restaurants").document(restaurantId).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class ProductRepository {
    private val firestore = FirebaseFirestore.getInstance()
    
    suspend fun addProduct(product: Product): Result<String> {
        return try {
            val docRef = firestore.collection("products").add(product).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getProductsByRestaurant(restaurantId: String): Result<List<Product>> {
        return try {
            val querySnapshot = firestore.collection("products")
                .whereEqualTo("restaurantId", restaurantId)
                .whereEqualTo("isAvailable", true)
                .orderBy("name")
                .get()
                .await()
            
            val products = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Product::class.java)?.copy(id = doc.id)
            }
            Result.success(products)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateProduct(productId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            firestore.collection("products").document(productId).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun deleteProduct(productId: String): Result<Unit> {
        return try {
            firestore.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class OrderRepository {
    private val firestore = FirebaseFirestore.getInstance()
    
    suspend fun createOrder(order: Order): Result<String> {
        return try {
            val docRef = firestore.collection("orders").add(order).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getOrdersByCustomer(customerId: String): Result<List<Order>> {
        return try {
            val querySnapshot = firestore.collection("orders")
                .whereEqualTo("customerId", customerId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            
            val orders = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Order::class.java)?.copy(id = doc.id)
            }
            Result.success(orders)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getOrdersByRestaurant(restaurantId: String): Result<List<Order>> {
        return try {
            val querySnapshot = firestore.collection("orders")
                .whereEqualTo("restaurantId", restaurantId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            
            val orders = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Order::class.java)?.copy(id = doc.id)
            }
            Result.success(orders)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getAvailableOrdersForDelivery(): Result<List<Order>> {
        return try {
            val querySnapshot = firestore.collection("orders")
                .whereEqualTo("status", OrderStatus.READY_FOR_PICKUP.name)
                .orderBy("createdAt")
                .get()
                .await()
            
            val orders = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Order::class.java)?.copy(id = doc.id)
            }
            Result.success(orders)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateOrderStatus(orderId: String, status: OrderStatus): Result<Unit> {
        return try {
            firestore.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "updatedAt" to System.currentTimeMillis()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun assignDeliveryAgent(orderId: String, agentId: String): Result<Unit> {
        return try {
            firestore.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "deliveryAgentId" to agentId,
                        "status" to OrderStatus.PICKED_UP.name,
                        "updatedAt" to System.currentTimeMillis()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
