package com.example.testapp.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class CartViewModel : ViewModel() {

    val cartItems = mutableStateListOf<Platillo>()

    // Restaurante actual del carrito (evita mezclar de distintos restaurantes)
    var restaurantId: String? by mutableStateOf(null)
    var restaurantName: String? by mutableStateOf(null)

    /**
     * Asegura que el carrito está asociado a este restaurante.
     * Si cambia de restaurante, limpiamos el carrito para evitar mezclar.
     */
    fun ensureRestaurant(rid: String, rname: String) {
        if (restaurantId == null || restaurantId == rid) {
            if (restaurantId == null) {
                restaurantId = rid
                restaurantName = rname
            }
        } else {
            // Cambió de restaurante: reseteamos
            clearCart()
            restaurantId = rid
            restaurantName = rname
        }
    }

    fun addToCart(platillo: Platillo) {
        cartItems.add(platillo)
    }

    fun removeFromCart(platillo: Platillo) {
        cartItems.remove(platillo)
    }

    fun clearCart() {
        cartItems.clear()
    }

    /** Agrupa items iguales (por nombre, precio e imagen) para armar OrderItems con quantity. */
    fun groupedItems(): List<OrderItem> {
        return cartItems
            .groupBy { Triple(it.nombre, it.precio, it.imagenUrl) }
            .map { (key, list) ->
                OrderItem(
                    name = key.first,
                    price = key.second,
                    quantity = list.size,
                    imageUrl = key.third
                )
            }
    }

    fun total(): Double = groupedItems().sumOf { it.price * it.quantity }
}
