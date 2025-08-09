package com.example.testapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.testapp.model.Platillo
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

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
    var cargando by remember { mutableStateOf(true) }
    var guardando by remember { mutableStateOf(false) }
    val platillos = remember { mutableStateListOf<Platillo>() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Cargar platillos de Firestore
    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            cargando = true
            db.collection("restaurantes").document(userId).collection("platillos")
                .get()
                .addOnSuccessListener { snapshot ->
                    platillos.clear()
                    for (doc in snapshot.documents) {
                        val p = doc.toObject(Platillo::class.java)
                        if (p != null) platillos.add(p)
                    }
                    cargando = false
                }
                .addOnFailureListener {
                    cargando = false
                }
        }
    }

    fun validarCampos(): Boolean {
        return nombre.isNotBlank() && descripcion.isNotBlank() && precioStr.toDoubleOrNull() != null
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .padding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Gestionar Platillos", style = MaterialTheme.typography.headlineMedium)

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

            Button(
                onClick = {
                    if (!validarCampos()) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Completa todos los campos correctamente")
                        }
                        return@Button
                    }
                    guardando = true
                    val precio = precioStr.toDouble()
                    val nuevoPlatillo = Platillo(nombre, descripcion, precio, "")
                    db.collection("restaurantes").document(userId).collection("platillos")
                        .add(nuevoPlatillo)
                        .addOnSuccessListener {
                            guardando = false
                            nombre = ""
                            descripcion = ""
                            precioStr = ""
                            scope.launch {
                                snackbarHostState.showSnackbar("Platillo agregado")
                            }
                            // Refrescar lista
                            db.collection("restaurantes").document(userId).collection("platillos")
                                .get()
                                .addOnSuccessListener { snapshot ->
                                    platillos.clear()
                                    for (doc in snapshot.documents) {
                                        val p = doc.toObject(Platillo::class.java)
                                        if (p != null) platillos.add(p)
                                    }
                                }
                        }
                        .addOnFailureListener { e ->
                            guardando = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Error: ${e.message}")
                            }
                        }
                },
                enabled = !guardando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (guardando) "Guardando..." else "Agregar Platillo")
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (cargando) {
                CircularProgressIndicator()
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(platillos) { platillo ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(platillo.nombre, style = MaterialTheme.typography.titleMedium)
                                Text(platillo.descripcion)
                                Text("Precio: C$${platillo.precio}")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    auth.signOut()
                    onLogout()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Cerrar Sesión", color = MaterialTheme.colorScheme.onError)
            }
        }
    }
}
