package com.example.testapp

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.testapp.model.Platillo
import com.example.testapp.model.CartViewModel
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientePlatillosScreen(
    db: FirebaseFirestore,
    restaurantId: String,
    restaurantName: String,
    cartViewModel: CartViewModel,
    onBack: () -> Unit,
    onGoToCart: () -> Unit
) {
    var platillos by remember { mutableStateOf(listOf<Platillo>()) }
    var cargando by remember { mutableStateOf(true) }

    LaunchedEffect(restaurantId) {
        cargando = true
        db.collection("restaurantes").document(restaurantId).collection("platillos")
            .get()
            .addOnSuccessListener { snapshot ->
                platillos = snapshot.documents.mapNotNull { it.toObject(Platillo::class.java) }
                cargando = false
            }
            .addOnFailureListener {
                platillos = emptyList()
                cargando = false
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(restaurantName) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Atrás", color = Color.White)
                    }
                },
                actions = {
                    TextButton(onClick = onGoToCart) {
                        Text("Carrito (${cartViewModel.cartItems.size})", color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF6200EA),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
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
                items(platillos) { p ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(), // Animación sutil al agregar al carrito
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE7F6))
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            if (p.imagenUrl.isNotBlank()) {
                                AsyncImage(
                                    model = p.imagenUrl,
                                    contentDescription = p.nombre,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(Modifier.height(8.dp))
                            }

                            Text(p.nombre, style = MaterialTheme.typography.titleMedium, color = Color(0xFF4A00E0))
                            if (p.descripcion.isNotBlank())
                                Text(p.descripcion, style = MaterialTheme.typography.bodyMedium, color = Color.DarkGray)
                            Text("C$${p.precio}", color = Color(0xFF6200EA))
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    cartViewModel.ensureRestaurant(restaurantId, restaurantName)
                                    cartViewModel.addToCart(p)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6200EA))
                            ) {
                                Text("Agregar al carrito", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
