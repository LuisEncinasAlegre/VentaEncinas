package com.example.ventaencinas

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.ventaencinas.Anuncios.CrearAnuncio
import com.example.ventaencinas.Fragmentos.FragmentChats
import com.example.ventaencinas.Fragmentos.FragmentCuenta
import com.example.ventaencinas.Fragmentos.FragmentInicio
import com.example.ventaencinas.Fragmentos.FragmentMisAnuncios
import com.example.ventaencinas.Notificaciones.NotificationService
import com.example.ventaencinas.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    private lateinit var firebaseStorage: FirebaseStorage
    private lateinit var firebaseAuth: FirebaseAuth

    // Referencia al nodo de conversaciones.
    private var chatsReference: DatabaseReference? = null

    // Listener para detectar nuevas conversaciones.
    private var chatsListener: ChildEventListener? = null

    // Listeners asociados a cada conversación.
    private val listenersMensajes =
        HashMap<String, Pair<DatabaseReference, ChildEventListener>>()

    // Identificadores de mensajes que ya fueron registrados.
    private val mensajesConocidos = HashSet<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()
        comprobarSesion()

        verFragmentInicio()

        binding.BottomNV.setOnItemSelectedListener { item ->
            when(item.itemId){
                R.id.Item_Inicio->{
                    verFragmentInicio()
                    true
                }
                R.id.Item_Chats->{
                    verFragmentChats()
                    true
                }
                R.id.Item_Mis_Anuncios->{
                    verFragmentMisAnuncios()
                    true
                }
                R.id.Item_Cuenta->{
                    verFragmentCuenta()
                    true
                }
                else -> {
                    false
                }
            }
        }
        binding.FAB.setOnClickListener {
            startActivity(Intent(this, CrearAnuncio::class.java))
        }
    }

    private fun comprobarSesion() {
        if (firebaseAuth.currentUser == null) {
            startActivity(Intent(this, OpcionesLogin::class.java))
            finishAffinity()
        } else {

            solicitarPermisoNotificaciones()
            // Iniciar la escucha de mensajes nuevos.
            escucharMensajesNuevos()
        }
    }

    private fun verFragmentInicio(){
        binding.TituloRL.text="Inicio"
        val fragment = FragmentInicio()
        val fragmentTransition = supportFragmentManager.beginTransaction()
        fragmentTransition.replace(binding.FragmentL1.id, fragment, "FragmentInicio")
        fragmentTransition.commit()
    }

    private fun verFragmentChats(){
        binding.TituloRL.text="Chats"
        val fragment = FragmentChats()
        val fragmentTransition = supportFragmentManager.beginTransaction()
        fragmentTransition.replace(binding.FragmentL1.id, fragment, "FragmentChats")
        fragmentTransition.commit()
    }

    private fun verFragmentMisAnuncios(){
        binding.TituloRL.text="MisAnuncios"
        val fragment = FragmentMisAnuncios()
        val fragmentTransition = supportFragmentManager.beginTransaction()
        fragmentTransition.replace(binding.FragmentL1.id, fragment, "FragmentMisAnuncios")
        fragmentTransition.commit()
    }

    private fun verFragmentCuenta(){
        binding.TituloRL.text="Cuenta"
        val fragment = FragmentCuenta()
        val fragmentTransition = supportFragmentManager.beginTransaction()
        fragmentTransition.replace(binding.FragmentL1.id, fragment, "FragmentCuenta")
        fragmentTransition.commit()
    }

    private fun agregarToken() {
        val miUid = "${firebaseAuth.uid}"
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { fcmToken ->
                val hashMap = HashMap<String, Any>()
                hashMap["fcmToken"] = "${fcmToken}"
                val ref = FirebaseDatabase.getInstance().getReference("Usuarios")
                ref.child(miUid)
                    .updateChildren(hashMap)
                    .addOnSuccessListener {
                        // El token se agregó con éxito
                        Log.i("FirebaseMessaging","El token se ha agregado con exito")
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(
                            this,"${e.message}",Toast.LENGTH_SHORT
                        ).show()
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    this,"${e.message}",Toast.LENGTH_SHORT
                )
            }
    }

    private fun solicitarPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_DENIED) {
                concederPermiso.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private val concederPermiso =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            Log.i("Notificaciones","El permiso para enviar notificaciones se ha concedido")
        }

    private fun escucharMensajesNuevos() {

        val miUid = firebaseAuth.uid ?: return

        val referencia = FirebaseDatabase.getInstance()
            .getReference("Chats")

        chatsReference = referencia

        referencia.addListenerForSingleValueEvent(
            object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {

                    // Registrar los mensajes que ya existían.
                    for (chat in snapshot.children) {

                        val chatRuta = chat.key ?: continue

                        for (mensaje in chat.children) {

                            val idMensaje = mensaje.key ?: continue

                            mensajesConocidos.add(
                                "$chatRuta/$idMensaje"
                            )
                        }
                    }

                    // Comenzar a escuchar las conversaciones.
                    escucharConversaciones(miUid)
                }

                override fun onCancelled(error: DatabaseError) {

                    Log.e(
                        "Notificaciones",
                        "Error al consultar los chats: ${error.message}"
                    )
                }
            }
        )
    }

    private fun escucharConversaciones(miUid: String) {

        val referencia = chatsReference ?: return

        val listener = object : ChildEventListener {

            override fun onChildAdded(
                snapshot: DataSnapshot,
                previousChildName: String?
            ) {

                val chatRuta = snapshot.key ?: return

                // Evitar registrar dos listeners para la misma conversación.
                if (!listenersMensajes.containsKey(chatRuta)) {

                    escucharMensajesDelChat(chatRuta, miUid)
                }
            }

            override fun onChildChanged(
                snapshot: DataSnapshot,
                previousChildName: String?
            ) {
                // Los mensajes se controlan desde el listener de cada conversación.
            }

            override fun onChildRemoved(snapshot: DataSnapshot) {

                val chatRuta = snapshot.key ?: return

                // Retirar el listener si se elimina una conversación.
                listenersMensajes.remove(chatRuta)?.let { datos ->

                    datos.first.removeEventListener(datos.second)
                }

                mensajesConocidos.removeAll {
                    it.startsWith("$chatRuta/")
                }
            }

            override fun onChildMoved(
                snapshot: DataSnapshot,
                previousChildName: String?
            ) {
                // No es necesario realizar ninguna acción.
            }

            override fun onCancelled(error: DatabaseError) {

                Log.e(
                    "Notificaciones",
                    "Error al escuchar conversaciones: ${error.message}"
                )
            }
        }

        chatsListener = listener
        referencia.addChildEventListener(listener)
    }

    // Escuchar los mensajes nuevos de una conversación específica.
    private fun escucharMensajesDelChat(
        chatRuta: String,
        miUid: String
    ) {

        val referencia = chatsReference?.child(chatRuta) ?: return

        val listener = object : ChildEventListener {

            override fun onChildAdded(
                snapshot: DataSnapshot,
                previousChildName: String?
            ) {

                val idMensaje = snapshot.key ?: return

                val identificador = "$chatRuta/$idMensaje"

                // Evitar notificaciones duplicadas.
                if (!mensajesConocidos.add(identificador)) {
                    return
                }

                val emisorUid = snapshot.child("emisorUid")
                    .getValue(String::class.java)
                    .orEmpty()

                val receptorUid = snapshot.child("receptorUid")
                    .getValue(String::class.java)
                    .orEmpty()

                // Notificar únicamente los mensajes recibidos.
                if (
                    receptorUid == miUid &&
                    emisorUid.isNotBlank() &&
                    emisorUid != miUid
                ) {

                    mostrarNotificacionMensaje(emisorUid)
                }
            }

            override fun onChildChanged(
                snapshot: DataSnapshot,
                previousChildName: String?
            ) {
                // Los mensajes enviados no necesitan actualizarse.
            }

            override fun onChildRemoved(snapshot: DataSnapshot) {
                // No se requiere realizar ninguna acción.
            }

            override fun onChildMoved(
                snapshot: DataSnapshot,
                previousChildName: String?
            ) {
                // No se requiere realizar ninguna acción.
            }

            override fun onCancelled(error: DatabaseError) {

                Log.e(
                    "Notificaciones",
                    "Error al escuchar mensajes: ${error.message}"
                )
            }
        }

        // Guardar la referencia para poder retirar el listener posteriormente.
        listenersMensajes[chatRuta] = Pair(referencia, listener)

        referencia.addChildEventListener(listener)
    }

    // Consultar el nombre del emisor y generar la notificación.
    private fun mostrarNotificacionMensaje(emisorUid: String) {

        val referenciaUsuario = FirebaseDatabase.getInstance()
            .getReference("Usuarios")
            .child(emisorUid)

        referenciaUsuario.addListenerForSingleValueEvent(
            object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {

                    val nombres = snapshot.child("nombres")
                        .getValue(String::class.java)
                        .orEmpty()
                        .trim()

                    val email = snapshot.child("email")
                        .getValue(String::class.java)
                        .orEmpty()

                    val nombreUsuario = nombres.ifBlank {
                        email.ifBlank {
                            "Un usuario"
                        }
                    }

                    NotificationService.mostrarNotificacion(
                        this@MainActivity,
                        nombreUsuario,
                        emisorUid
                    )
                }

                override fun onCancelled(error: DatabaseError) {

                    Log.e(
                        "Notificaciones",
                        "Error al obtener el usuario: ${error.message}"
                    )
                }
            }
        )
    }

    // Retirar los listeners al destruir la actividad principal.
    override fun onDestroy() {
        chatsReference?.let { referencia ->
            chatsListener?.let { listener ->
                referencia.removeEventListener(listener)
            }
        }
        listenersMensajes.values.forEach { datos ->
            datos.first.removeEventListener(datos.second)
        }
        listenersMensajes.clear()
        super.onDestroy()
    }
}