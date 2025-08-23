package com.example.testapp.model

import com.google.firebase.Timestamp

data class OrderItem(
    val name: String = "",
    val price: Double = 0.0,
    val quantity: Int = 1,
    val imageUrl: String = ""
)

data class Pedido(
    val orderId: String = "",
    val customerId: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val items: List<OrderItem> = emptyList(),
    val total: Double = 0.0,
    val status: String = "pendiente",   // pendiente | aceptada | preparando | lista
    val createdAt: Timestamp? = null
)
