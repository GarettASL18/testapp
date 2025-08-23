package com.example.testapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.testapp.model.CartViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarritoScreen(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    cartViewModel: CartViewModel,
    onBack: () -> Unit,
    onOrderConfirmed: () -> Unit // qué hacer tras confirmar (ej: navegar a "Mis pedidos")
) {
    val grouped = cartViewModel.groupedItems()
    val total = cartViewModel.total()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var guardando by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tu carrito") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Atrás", color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF6200EA),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = "Restaurante: ${cartViewModel.restaurantName ?: "-"}",
                style = MaterialTheme.typography.titleMedium
            )

            if (grouped.isEmpty()) {
                Text("Tu carrito está vacío.")
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(grouped) { item ->
                        Card {
                            Column(Modifier.padding(12.dp)) {
                                // Imagen si existe
                                if (item.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = item.imageUrl,
                                        contentDescription = item.name,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                Text(item.name, style = MaterialTheme.typography.titleMedium)
                                Text("Precio: C$${"%.2f".format(item.price)}")
                                Text("Cantidad: ${item.quantity}")
                                Spacer(Modifier.height(6.dp))
                                // Eliminar uno (quita una unidad)
                                OutlinedButton(onClick = {
                                    // quitamos una unidad: buscamos un Platillo con ese nombre/price/url
                                    val toRemove = cartViewModel.cartItems.firstOrNull {
                                        it.nombre == item.name && it.precio == item.price && it.imagenUrl == item.imageUrl
                                    }
                                    if (toRemove != null) cartViewModel.removeFromCart(toRemove)
                                }) {
                                    Text("Quitar uno")
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text(
                    "Total: C$${"%.2f".format(total)}",
                    style = MaterialTheme.typography.titleLarge
                )

                Button(
                    onClick = {
                        val user = auth.currentUser
                        val rid = cartViewModel.restaurantId
                        val rname = cartViewModel.restaurantName

                        if (user == null) {
                            scope.launch { snackbarHostState.showSnackbar("Debes iniciar sesión") }
                            return@Button
                        }
                        if (grouped.isEmpty()) {
                            scope.launch { snackbarHostState.showSnackbar("El carrito está vacío") }
                            return@Button
                        }
                        if (rid.isNullOrBlank() || rname.isNullOrBlank()) {
                            scope.launch { snackbarHostState.showSnackbar("Falta información del restaurante") }
                            return@Button
                        }

                        guardando = true
                        val orderMap = hashMapOf(
                            "customerId" to user.uid,
                            "restaurantId" to rid,
                            "restaurantName" to rname,
                            "items" to grouped.map {
                                mapOf(
                                    "name" to it.name,
                                    "price" to it.price,
                                    "quantity" to it.quantity,
                                    "imageUrl" to it.imageUrl
                                )
                            },
                            "total" to total,
                            "status" to "pendiente",  // estado inicial
                            "createdAt" to FieldValue.serverTimestamp()
                        )

                        db.collection("orders")
                            .add(orderMap)
                            .addOnSuccessListener { doc ->
                                guardando = false
                                cartViewModel.clearCart()
                                scope.launch {
                                    snackbarHostState.showSnackbar("Orden enviada. ID: ${doc.id}")
                                }
                                onOrderConfirmed()
                            }
                            .addOnFailureListener { e ->
                                guardando = false
                                scope.launch {
                                    snackbarHostState.showSnackbar("Error al enviar: ${e.message}")
                                }
                            }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando
                ) {
                    Text(if (guardando) "Enviando..." else "Confirmar pedido")
                }
            }
        }
    }
}
