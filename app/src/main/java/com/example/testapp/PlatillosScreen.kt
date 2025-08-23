package com.example.testapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.testapp.model.Platillo
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatillosScreen(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    onLogout: () -> Unit
) {
    val userId = auth.currentUser?.uid ?: ""

    var nombre by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var precioStr by remember { mutableStateOf("") }
    var imagenUrl by remember { mutableStateOf("") }
    var cargandoPlatillos by remember { mutableStateOf(true) }
    var guardandoPlatillo by remember { mutableStateOf(false) }
    val platillos = remember { mutableStateListOf<Platillo>() }

    var cargandoOrdenes by remember { mutableStateOf(true) }
    val ordenes = remember { mutableStateListOf<Map<String, Any>>() }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // -------------------------------
    // Cargar platillos (solo una vez)
    // -------------------------------
    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            cargandoPlatillos = true
            db.collection("restaurantes").document(userId).collection("platillos")
                .get()
                .addOnSuccessListener { snapshot ->
                    platillos.clear()
                    snapshot.documents.forEach { doc ->
                        val p = doc.toObject(Platillo::class.java)
                        if (p != null) platillos.add(p)
                    }
                    cargandoPlatillos = false
                }
                .addOnFailureListener {
                    cargandoPlatillos = false
                }
        }
    }

    // --------------------------------
    // Escuchar órdenes en tiempo real
    // --------------------------------
    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            db.collection("orders")
                .whereEqualTo("restaurantId", userId)
                .addSnapshotListener { snapshots, e ->
                    if (e != null) return@addSnapshotListener
                    ordenes.clear()
                    snapshots?.documents?.forEach { doc ->
                        val data = doc.data ?: emptyMap()
                        ordenes.add(mapOf("id" to doc.id) + data)
                    }
                    cargandoOrdenes = false
                }
        }
    }

    fun validarCampos(): Boolean {
        return nombre.isNotBlank() && descripcion.isNotBlank() && precioStr.toDoubleOrNull() != null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Panel del Restaurante") },
                actions = {
                    TextButton(onClick = {
                        auth.signOut()
                        onLogout()
                    }) {
                        Text("Cerrar sesión", color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // -------------------
            // Gestión de platillos
            // -------------------
            item { Text("Agregar nuevo platillo", style = MaterialTheme.typography.headlineMedium) }

            item {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre del Platillo") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text("Descripción") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = precioStr,
                    onValueChange = { precioStr = it },
                    label = { Text("Precio") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imagenUrl,
                    onValueChange = { imagenUrl = it },
                    label = { Text("URL de la Imagen") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        if (!validarCampos()) {
                            scope.launch { snackbarHostState.showSnackbar("Completa todos los campos correctamente") }
                            return@Button
                        }
                        guardandoPlatillo = true
                        val precio = precioStr.toDouble()
                        val nuevoPlatillo = Platillo(nombre, descripcion, precio, imagenUrl)
                        db.collection("restaurantes").document(userId).collection("platillos")
                            .add(nuevoPlatillo)
                            .addOnSuccessListener {
                                guardandoPlatillo = false
                                nombre = ""
                                descripcion = ""
                                precioStr = ""
                                imagenUrl = ""
                                scope.launch { snackbarHostState.showSnackbar("Platillo agregado") }
                            }
                            .addOnFailureListener { e ->
                                guardandoPlatillo = false
                                scope.launch { snackbarHostState.showSnackbar("Error: ${e.message}") }
                            }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardandoPlatillo
                ) {
                    Text(if (guardandoPlatillo) "Guardando..." else "Agregar Platillo")
                }
            }

            // Listado de platillos
            item { Text("Platillos existentes", style = MaterialTheme.typography.headlineSmall) }
            if (cargandoPlatillos) {
                item { CircularProgressIndicator() }
            } else {
                items(platillos) { platillo ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            if (platillo.imagenUrl.isNotBlank()) {
                                AsyncImage(
                                    model = platillo.imagenUrl,
                                    contentDescription = platillo.nombre,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            Text(platillo.nombre, style = MaterialTheme.typography.titleMedium)
                            Text(platillo.descripcion)
                            Text("Precio: C$${platillo.precio}")
                        }
                    }
                }
            }

            // -------------------
            // Órdenes recibidas
            // -------------------
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item { Text("Órdenes recibidas", style = MaterialTheme.typography.headlineMedium) }

            if (cargandoOrdenes) {
                item { CircularProgressIndicator() }
            } else {
                items(ordenes) { orden ->
                    val orderId = orden["id"] as? String
                    val estado = orden["status"] as? String ?: "pendiente"

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Cliente: ${orden["customerId"]}")
                            Text("Total: C$${orden["total"]}")
                            Text("Estado: $estado")
                            Text("Items:")
                            val items = orden["items"] as? List<Map<String, Any>> ?: emptyList()
                            items.forEach { p ->
                                Text("- ${p["name"]} x${p["quantity"]} C$${p["price"]}")
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            val botonTexto = when (estado) {
                                "pendiente" -> "Marcar como preparando"
                                "preparada" -> "Marcar como entregada"
                                else -> null
                            }

                            if (botonTexto != null && orderId != null) {
                                Button(onClick = {
                                    when (estado) {
                                        "pendiente" -> db.collection("orders").document(orderId)
                                            .update("status", "preparada")
                                            .addOnSuccessListener {
                                                scope.launch { snackbarHostState.showSnackbar("Orden marcada como preparada") }
                                            }
                                        "preparada" -> db.collection("orders").document(orderId)
                                            .delete()
                                            .addOnSuccessListener {
                                                scope.launch { snackbarHostState.showSnackbar("Orden entregada y eliminada") }
                                            }
                                    }
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Text(botonTexto)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
