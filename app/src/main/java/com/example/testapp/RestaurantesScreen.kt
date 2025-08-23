package com.example.testapp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.FirebaseAuth
import com.example.testapp.model.Restaurante

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantesScreen(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    onLogout: () -> Unit,
    onRestaurantSelected: (id: String, nombre: String) -> Unit,
    onViewOrders: () -> Unit
) {
    data class Item(val id: String, val data: Restaurante)
    var restaurantes by remember { mutableStateOf(listOf<Item>()) }
    var cargando by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        db.collection("restaurantes")
            .get()
            .addOnSuccessListener { result ->
                val lista = result.documents.map { doc ->
                    Item(
                        id = doc.id,
                        data = doc.toObject(Restaurante::class.java) ?: Restaurante()
                    )
                }
                restaurantes = lista
                cargando = false
            }
            .addOnFailureListener {
                restaurantes = emptyList()
                cargando = false
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Restaurantes") },
                actions = {
                    TextButton(onClick = onViewOrders) {
                        Text("Mis Órdenes", color = Color.White)
                    }
                    TextButton(onClick = {
                        auth.signOut()
                        onLogout()
                    }) {
                        Text("Cerrar sesión", color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF6200EA),
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        if (cargando) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF6200EA))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(restaurantes) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRestaurantSelected(item.id, item.data.nombre) },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE7F6))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.data.logoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = item.data.logoUrl,
                                    contentDescription = item.data.nombre,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            Column {
                                Text(
                                    text = item.data.nombre,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color(0xFF4A00E0)
                                )
                                Text(
                                    text = item.data.direccion,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.DarkGray
                                )
                                Text(
                                    text = "Tel: ${item.data.telefono}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.DarkGray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
