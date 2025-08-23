package com.example.testapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.testapp.model.Restaurante
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch  // ya que usas scope.launch para Snackbar


@Composable
fun RestauranteProfileScreen(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    onLogout: () -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var direccion by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var logoUrl by remember { mutableStateOf("") } // Nuevo campo para el logo
    var cargando by remember { mutableStateOf(true) }
    var guardando by remember { mutableStateOf(false) }

    val userId = auth.currentUser?.uid ?: ""
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Cargar datos existentes del restaurante
    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            cargando = true
            db.collection("restaurantes").document(userId).get()
                .addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        val r = doc.toObject(Restaurante::class.java)
                        if (r != null) {
                            nombre = r.nombre
                            direccion = r.direccion
                            telefono = r.telefono
                            logoUrl = r.logoUrl ?: "" // cargar logo si existe
                        }
                    }
                    cargando = false
                }
                .addOnFailureListener {
                    cargando = false
                }
        }
    }

    fun validarCampos(): Boolean {
        return nombre.isNotBlank() && direccion.isNotBlank() && telefono.isNotBlank()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        if (cargando) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .padding(paddingValues),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(text = "Perfil del Restaurante", style = MaterialTheme.typography.headlineMedium)

                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre del Restaurante") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = direccion,
                    onValueChange = { direccion = it },
                    label = { Text("Dirección") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = telefono,
                    onValueChange = { telefono = it },
                    label = { Text("Teléfono") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = logoUrl,
                    onValueChange = { logoUrl = it },
                    label = { Text("URL del Logo") },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (!validarCampos()) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Por favor completa todos los campos")
                            }
                            return@Button
                        }
                        guardando = true
                        val restaurante = Restaurante(nombre, direccion, telefono, logoUrl)
                        db.collection("restaurantes").document(userId)
                            .set(restaurante)
                            .addOnSuccessListener {
                                guardando = false
                                scope.launch {
                                    snackbarHostState.showSnackbar("Datos guardados correctamente")
                                }
                            }
                            .addOnFailureListener { e ->
                                guardando = false
                                scope.launch {
                                    snackbarHostState.showSnackbar("Error al guardar: ${e.message}")
                                }
                            }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando
                ) {
                    Text(if (guardando) "Guardando..." else "Guardar")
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
}


