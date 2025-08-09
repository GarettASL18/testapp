package com.example.testapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testapp.ui.theme.TestappTheme
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser


class MainActivity : ComponentActivity() {
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()

        enableEdgeToEdge()
        setContent {
            TestappTheme {
                AuthScreen(auth = auth)
            }
        }
    }
}

@Composable
fun AuthScreen(auth: FirebaseAuth) {
    val db = FirebaseFirestore.getInstance()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegistering by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
// Forzar cierre de sesión al iniciar para desarrollo
    LaunchedEffect(Unit) {
        auth.signOut()
    }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }
    var userRole by remember { mutableStateOf("") }
    var restaurantePerfilCreado by remember { mutableStateOf(false) }

    // Función para cargar rol y si el perfil del restaurante ya existe
    fun loadUserRoleAndPerfil(uid: String) {
        db.collection("usuarios").document(uid).get()
            .addOnSuccessListener { document ->
                userRole = if (document != null && document.exists()) {
                    document.getString("rol") ?: ""
                } else {
                    ""
                }
                // Si es restaurante, verificar si tiene perfil creado
                if (userRole == "Restaurante") {
                    db.collection("restaurantes").document(uid).get()
                        .addOnSuccessListener { doc ->
                            restaurantePerfilCreado = doc.exists() && !doc.getString("nombre").isNullOrBlank()
                        }
                        .addOnFailureListener {
                            restaurantePerfilCreado = false
                        }
                }
            }
            .addOnFailureListener {
                userRole = ""
            }
    }

    // Actualizar rol y perfil cuando currentUser cambia
    LaunchedEffect(currentUser) {
        currentUser?.uid?.let { uid ->
            loadUserRoleAndPerfil(uid)
        }
    }

    if (currentUser != null && userRole.isNotEmpty()) {
        when (userRole) {
            "Cliente" -> RestaurantesScreen(db, auth) {
                // callback de logout
                auth.signOut()
                currentUser = null
                userRole = ""
                restaurantePerfilCreado = false
            }
            "Restaurante" -> {
                if (restaurantePerfilCreado) {
                    PlatillosScreen(db, auth) {
                        auth.signOut()
                        currentUser = null
                        userRole = ""
                        restaurantePerfilCreado = false
                    }
                } else {
                    RestauranteProfileScreen(db, auth) {
                        auth.signOut()
                        currentUser = null
                        userRole = ""
                        restaurantePerfilCreado = false
                    }
                }
            }
            else -> UserScreen(auth, currentUser!!, userRole) {
                auth.signOut()
                currentUser = null
                userRole = ""
                restaurantePerfilCreado = false
            }
        }
    } else {
        // Pantalla de Login / Registro
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xFFF5F5F5)),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(0.9f)
                    .border(1.dp, Color(0xFF6200EA), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (isRegistering) "Registrarse" else "Iniciar Sesión",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFF6200EA),
                        fontSize = 28.sp
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Correo Electrónico") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color(0xFF6200EA),
                            unfocusedIndicatorColor = Color.Gray
                        )
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Contraseña") },
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color(0xFF6200EA),
                            unfocusedIndicatorColor = Color.Gray
                        )
                    )
                    AnimatedVisibility(visible = isRegistering) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Selecciona tu rol", style = MaterialTheme.typography.bodyLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                RoleButton("Cliente", selectedRole) { selectedRole = "Cliente" }
                                RoleButton("Restaurante", selectedRole) { selectedRole = "Restaurante" }
                            }
                        }
                    }
                    if (errorMessage.isNotEmpty()) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                    Button(
                        onClick = {
                            errorMessage = ""
                            if (email.isEmpty() || password.isEmpty()) {
                                errorMessage = "Por favor, completa todos los campos"
                                return@Button
                            }
                            if (isRegistering && selectedRole.isEmpty()) {
                                errorMessage = "Por favor, selecciona un rol"
                                return@Button
                            }
                            if (isRegistering) {
                                auth.createUserWithEmailAndPassword(email, password)
                                    .addOnCompleteListener { task ->
                                        if (task.isSuccessful) {
                                            val user = auth.currentUser
                                            val userId = user?.uid
                                            if (userId != null) {
                                                val userMap = hashMapOf(
                                                    "email" to email,
                                                    "rol" to selectedRole
                                                )
                                                db.collection("usuarios").document(userId)
                                                    .set(userMap)
                                                    .addOnSuccessListener {
                                                        currentUser = user
                                                        userRole = selectedRole
                                                        errorMessage = ""
                                                    }
                                                    .addOnFailureListener { e ->
                                                        errorMessage = "Error guardando rol: ${e.message}"
                                                    }
                                            }
                                        } else {
                                            errorMessage = task.exception?.message ?: "Error en el registro"
                                        }
                                    }
                            } else {
                                auth.signInWithEmailAndPassword(email, password)
                                    .addOnCompleteListener { task ->
                                        if (task.isSuccessful) {
                                            val user = auth.currentUser
                                            if (user != null) {
                                                // Carga rol y perfil al iniciar sesión
                                                loadUserRoleAndPerfil(user.uid)
                                                currentUser = user
                                                errorMessage = ""
                                            }
                                        } else {
                                            errorMessage = task.exception?.message ?: "Credenciales incorrectas"
                                        }
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6200EA))
                    ) {
                        Text(
                            text = if (isRegistering) "Registrarse" else "Iniciar Sesión",
                            color = Color.White,
                            fontSize = 18.sp
                        )
                    }
                    Text(
                        text = if (isRegistering) "¿Ya tienes cuenta? Inicia sesión" else "¿No tienes cuenta? Regístrate",
                        modifier = Modifier
                            .clickable {
                                isRegistering = !isRegistering
                                errorMessage = ""
                                selectedRole = ""
                            }
                            .padding(top = 8.dp),
                        color = Color(0xFF6200EA),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}


@Composable
fun RoleButton(role: String, selectedRole: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .width(140.dp)
            .height(40.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selectedRole == role) Color(0xFF6200EA) else Color.Gray
        )
    ) {
        Text(text = role, color = Color.White)
    }
}

@Composable
fun UserScreen(auth: FirebaseAuth, user: FirebaseUser, role: String, onLogout: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Bienvenido, ${user.email}",
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFF6200EA)
            )
            Text(
                text = "Rol: $role",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.Black
            )
            Button(
                onClick = {
                    auth.signOut()
                    onLogout()
                },
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6200EA))
            ) {
                Text("Cerrar Sesión", color = Color.White, fontSize = 18.sp)
            }
        }
    }
}
