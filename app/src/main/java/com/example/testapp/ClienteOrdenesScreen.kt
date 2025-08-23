package com.example.testapp

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteOrdenesScreen(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    onBack: () -> Unit
) {
    val userId = auth.currentUser?.uid ?: ""
    var cargando by remember { mutableStateOf(true) }
    val ordenes = remember { mutableStateListOf<Map<String, Any>>() }

    // Escuchar órdenes activas del cliente en tiempo real
    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            db.collection("orders")
                .whereEqualTo("customerId", userId)
                .addSnapshotListener { snapshots, e ->
                    if (e != null) return@addSnapshotListener
                    ordenes.clear()
                    snapshots?.documents?.forEach { doc ->
                        val data = doc.data ?: emptyMap()
                        val status = data["status"] as? String ?: ""
                        if (status != "entregada") { // Solo mostrar órdenes activas
                            ordenes.add(mapOf("id" to doc.id) + data)
                        }
                    }
                    cargando = false
                }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Órdenes en proceso") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Atrás", color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF6200EA),
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Animación de carga
            AnimatedVisibility(
                visible = cargando,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF6200EA))
                }
            }

            // Mensaje cuando no hay órdenes
            AnimatedVisibility(
                visible = !cargando && ordenes.isEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No tienes órdenes activas", style = MaterialTheme.typography.bodyLarge)
                }
            }

            // Lista de órdenes activas
            AnimatedVisibility(
                visible = !cargando && ordenes.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(ordenes) { orden ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp)),
                            colors = CardDefaults.cardColors(
                                containerColor = Brush.horizontalGradient(
                                    colors = listOf(Color(0xFFBB86FC), Color(0xFF6200EA))
                                ).toColor()
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    "Restaurante: ${orden["restaurantName"]}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    "Total: C$${orden["total"]}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                                Text(
                                    "Estado: ${orden["status"]}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Items:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )

                                val itemsList = orden["items"] as? List<Map<String, Any>> ?: emptyList()
                                itemsList.forEach { p ->
                                    Text(
                                        "- ${p["name"]} x${p["quantity"]} C$${p["price"]}",
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Extensión para convertir Brush a Color (simplificación visual)
fun Brush.toColor(): Color = Color(0xFF6200EA)
