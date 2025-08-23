package com.example.testapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.testapp.model.Pedido
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestauranteOrdenesScreen(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
) {
    val restaurantId = auth.currentUser?.uid ?: ""
    var ordenes by remember { mutableStateOf(listOf<Pedido>()) }
    var cargando by remember { mutableStateOf(true) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Escucha de cambios en tiempo real
    LaunchedEffect(restaurantId) {
        if (restaurantId.isNotEmpty()) {
            db.collection("orders")
                .whereEqualTo("restaurantId", restaurantId)
                .addSnapshotListener { snapshots, e ->
                    if (e != null) {
                        cargando = false
                        return@addSnapshotListener
                    }
                    ordenes = snapshots?.documents?.mapNotNull { doc ->
                        val pedido = doc.toObject(Pedido::class.java)
                        if (pedido != null) pedido.copy(orderId = doc.id) else null
                    } ?: emptyList()
                    cargando = false
                }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Órdenes recibidas") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (cargando) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(ordenes) { orden ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Cliente: ${orden.customerId}")
                            Text("Total: C$${orden.total}")
                            Text("Estado: ${orden.status}")
                            Text("Items:")

                            orden.items.forEach { p ->
                                Text("- ${p.name} x${p.quantity} C$${p.price}")
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    if (orden.orderId.isNotBlank()) {
                                        db.collection("orders")
                                            .document(orden.orderId)
                                            .update("status", "preparando")
                                            .addOnSuccessListener {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        "Orden actualizada a Preparando"
                                                    )
                                                }
                                            }
                                            .addOnFailureListener {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        "Error al actualizar la orden"
                                                    )
                                                }
                                            }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Marcar como Preparando")
                            }
                        }
                    }
                }
            }
        }
    }
}
