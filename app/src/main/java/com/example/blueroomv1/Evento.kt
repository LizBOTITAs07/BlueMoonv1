package com.example.blueroomv1

data class Evento (
    val id: Long = System.currentTimeMillis(),
    val nombre: String,
    val descripcion: String,
    val hora: String
)