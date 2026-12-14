package com.example.ventaencinas.Modelos

data class Anuncio(
    var ID_anuncio: String = "",
    var categoria: String = "",
    var condicion: String = "",
    var descripcion: String = "",
    var fecha_publicacion: Long = 0L,
    var marca: String = "",
    var precio: Double = 0.0,
    var titulo: String = "",
    var uid: String = "",
    var urlImagen: String = ""
)