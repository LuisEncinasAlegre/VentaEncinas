package com.example.ventaencinas.Modelos

class Usuario {
    //Atributos
    var uid : String = ""
    var email : String = ""
    var nombres : String = ""
    var imagen : String = ""

    //Constructor vacío
    constructor()

    //constructor con todos los atributos
    constructor(uid: String, email: String, nombres: String, imagen: String){
        this.uid = uid
        this.email = email
        this.nombres = nombres
        this.imagen = imagen
    }
}