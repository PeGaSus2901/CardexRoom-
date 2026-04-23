package com.example.ej26cardexroom.data.local

data class CardexDetalle(
    val materiaClave: String,
    val nombre: String,
    val creditos: Int,
    val semestrePlan: Int,
    val id: Int? = null,
    val semestreCursado: Int? = null,
    val anio: Int? = null,
    val periodo: String? = null,
    val calificacion: Int? = null
)
