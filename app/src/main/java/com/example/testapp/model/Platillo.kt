package com.example.testapp.model

data class Platillo(
    val nombre: String = "",
    val descripcion: String = "",
    val precio: Double = 0.0,
    val imagenUrl: String = ""  // opcional para una foto del platillo
)
