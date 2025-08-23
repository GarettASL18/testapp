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
import com.example.testapp.model.CartViewModel

class MainActivity : ComponentActivity() {
    private lateinit var auth: FirebaseAuth
    private val cartViewModel = CartViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()
        enableEdgeToEdge()

        setContent {
            TestappTheme {
                AuthScreen(auth = auth, cartViewModel = cartViewModel)
            }
        }
    }
}

enum class ClientePantalla { Restaurantes, Platillos, Carrito, Ordenes }

@Composable
fun AuthScreen(auth: FirebaseAuth, cartViewModel: CartViewModel) {
    val db = FirebaseFirestore.getInstance()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegistering by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { auth.signOut() }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }
    var userRole by remember { mutableStateOf("") }
    var restaurantePerfilCreado by remember { mutableStateOf(false) }

    var clientePantalla by remember { mutableStateOf(ClientePantalla.Restaurantes) }
    var selectedRestaurantId by remember { mutableStateOf("") }
    var selectedRestaurantName by remember { mutableStateOf("") }

    fun loadUserRoleAndPerfil(uid: String) {
        db.collection("usuarios").document(uid).get()
            .addOnSuccessListener { doc ->
                userRole = doc.getString("rol") ?: ""
                if (userRole == "Restaurante") {
                    db.collection("restaurantes").document(uid).get()
                        .addOnSuccessListener { rDoc ->
                            restaurantePerfilCreado = rDoc.exists() && !rDoc.getString("nombre").isNullOrBlank()
                        }
                        .addOnFailureListener { restaurantePerfilCreado = false }
                }
            }
            .addOnFailureListener { userRole = "" }
    }

    LaunchedEffect(currentUser) {
        currentUser?.uid?.let { loadUserRoleAndPerfil(it) }
    }

    if (currentUser != null && userRole.isNotEmpty()) {
        when (userRole) {
            "Cliente" -> {
                when (clientePantalla) {
                    ClientePantalla.Restaurantes -> RestaurantesScreen(
                        db = db,
                        auth = auth,
                        onLogout = {
                            auth.signOut()
                            currentUser = null
                            userRole = ""
                            restaurantePerfilCreado = false
                        },
                        onRestaurantSelected = { id, name ->
                            selectedRestaurantId = id
                            selectedRestaurantName = name
                            clientePantalla = ClientePantalla.Platillos
                        },
                        onViewOrders = {
                            clientePantalla = ClientePantalla.Ordenes
                        }
                    )


                    ClientePantalla.Platillos -> ClientePlatillosScreen(
                        db = db,
                        restaurantId = selectedRestaurantId,
                        restaurantName = selectedRestaurantName,
                        cartViewModel = cartViewModel,
                        onBack = { clientePantalla = ClientePantalla.Restaurantes },
                        onGoToCart = { clientePantalla = ClientePantalla.Carrito }
                    )

                    ClientePantalla.Carrito -> CarritoScreen(
                        cartViewModel = cartViewModel,
                        db = db,
                        auth = auth,
                        onOrderConfirmed = {
                            // Ir directamente a pantalla de órdenes activas
                            clientePantalla = ClientePantalla.Ordenes
                        },
                        onBack = { clientePantalla = ClientePantalla.Platillos }
                    )

                    ClientePantalla.Ordenes -> ClienteOrdenesScreen(
                        db = db,
                        auth = auth,
                        onBack = { clientePantalla = ClientePantalla.Restaurantes }
                    )
                }
            }

            "Restaurante" -> {
                if (restaurantePerfilCreado) {
                    PlatillosScreen(db = db, auth = auth, onLogout = {
                        auth.signOut()
                        currentUser = null
                        userRole = ""
                        restaurantePerfilCreado = false
                    })
                } else {
                    RestauranteProfileScreen(db = db, auth = auth, onLogout = {
                        auth.signOut()
                        currentUser = null
                        userRole = ""
                        restaurantePerfilCreado = false
                    })
                }
            }

            else -> UserScreen(auth, currentUser!!, userRole, onLogout = {
                auth.signOut()
                currentUser = null
                userRole = ""
                restaurantePerfilCreado = false
            })
        }
    } else {
        // Pantalla de Login / Registro
        LoginRegisterScreen(
            email = email,
            onEmailChange = { email = it },
            password = password,
            onPasswordChange = { password = it },
            isRegistering = isRegistering,
            onToggleRegister = {
                isRegistering = !isRegistering
                errorMessage = ""
                selectedRole = ""
            },
            selectedRole = selectedRole,
            onRoleSelected = { selectedRole = it },
            errorMessage = errorMessage,
            onActionClick = {
                errorMessage = ""
                if (email.isEmpty() || password.isEmpty()) {
                    errorMessage = "Por favor, completa todos los campos"
                    return@LoginRegisterScreen
                }
                if (isRegistering && selectedRole.isEmpty()) {
                    errorMessage = "Por favor, selecciona un rol"
                    return@LoginRegisterScreen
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
                                    loadUserRoleAndPerfil(user.uid)
                                    currentUser = user
                                }
                            } else {
                                errorMessage = task.exception?.message ?: "Credenciales incorrectas"
                            }
                        }
                }
            }
        )
    }
}

@Composable
fun LoginRegisterScreen(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    isRegistering: Boolean,
    onToggleRegister: () -> Unit,
    selectedRole: String,
    onRoleSelected: (String) -> Unit,
    errorMessage: String,
    onActionClick: () -> Unit
) {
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
                    onValueChange = onEmailChange,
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
                    onValueChange = onPasswordChange,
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
                            RoleButton("Cliente", selectedRole) { onRoleSelected("Cliente") }
                            RoleButton("Restaurante", selectedRole) { onRoleSelected("Restaurante") }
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
                    onClick = onActionClick,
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
                        .clickable { onToggleRegister() }
                        .padding(top = 8.dp),
                    color = Color(0xFF6200EA),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun RoleButton(role: String, selectedRole: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.width(140.dp).height(40.dp),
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
        modifier = Modifier.fillMaxSize().background(Color(0xFFF5F5F5)),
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
                onClick = { auth.signOut(); onLogout() },
                modifier = Modifier.fillMaxWidth(0.5f).height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6200EA))
            ) {
                Text("Cerrar Sesión", color = Color.White, fontSize = 18.sp)
            }
        }
    }
}
