// Archivo: RestaurantesScreen.kt
package com.example.testapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.example.testapp.model.Restaurante
import com.google.firebase.auth.FirebaseAuth



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantesScreen(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    onLogout: () -> Unit
) {
    var restaurantes by remember { mutableStateOf(listOf<Restaurante>()) }
    var cargando by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        db.collection("restaurantes")
            .get()
            .addOnSuccessListener { result ->
                val lista = result.documents.map { doc ->
                    doc.toObject(Restaurante::class.java) ?: Restaurante()
                }
                restaurantes = lista
                cargando = false
            }
            .addOnFailureListener {
                restaurantes = emptyList()
                cargando = false
            }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Barra superior con botón para cerrar sesión
        TopAppBar(
            title = { Text("Restaurantes") },
            actions = {
                TextButton(
                    onClick = {
                        auth.signOut()
                        onLogout()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = Color.White
                    ),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text("Cerrar sesión")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color(0xFF6200EA),
                titleContentColor = Color.White,
                actionIconContentColor = Color.White
            )

        )

        if (cargando) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                items(restaurantes) { restaurante ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE0E0E0)),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = restaurante.nombre, style = MaterialTheme.typography.headlineSmall)
                            Text(text = restaurante.direccion, style = MaterialTheme.typography.bodyMedium)
                            Text(text = "Tel: ${restaurante.telefono}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
