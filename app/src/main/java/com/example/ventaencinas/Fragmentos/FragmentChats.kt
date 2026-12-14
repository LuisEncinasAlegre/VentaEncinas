
package com.example.ventaencinas.Fragmentos

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doOnTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ventaencinas.Adaptadores.AdaptadorUsuario
import com.example.ventaencinas.Modelos.Usuario
import com.example.ventaencinas.databinding.FragmentChatsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class FragmentChats : Fragment() {

    private lateinit var binding: FragmentChatsBinding

    private lateinit var nContext: Context
    private var usuarioAdaptador: AdaptadorUsuario? = null
    private var usuarioLista: MutableList<Usuario> = ArrayList()

    override fun onAttach(context: Context) {
        nContext = context
        super.onAttach(context)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        binding = FragmentChatsBinding.inflate(
            inflater, container, false
        )

        binding.RVUsuarios.setHasFixedSize(true)
        binding.RVUsuarios.layoutManager = LinearLayoutManager(nContext)

        usuarioLista = ArrayList()

        binding.EtBuscarUsuario.doOnTextChanged { usuario, start, before, count ->
            buscarUsuario(usuario.toString())
        }

        listarUsuarios()

        return binding.root
    }

    private fun listarUsuarios() {

        val firebaseUser = FirebaseAuth.getInstance().currentUser?.uid

        if (firebaseUser == null) {
            Toast.makeText(
                nContext,
                "No hay una sesión iniciada",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val reference = FirebaseDatabase.getInstance()
            .reference
            .child("Usuarios")
            .orderByChild("nombres")

        reference.addValueEventListener(object : ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                usuarioLista.clear()

                for (sn in snapshot.children) {

                    val usuario = sn.getValue(Usuario::class.java)

                    // Filtramos para no mostrarnos a nosotros mismos
                    if (usuario != null && usuario.uid != firebaseUser) {
                        usuarioLista.add(usuario)
                    }
                }

                // Comprobamos si existen usuarios
                if (usuarioLista.isEmpty()) {

                    binding.tvSinUsuarios.visibility = View.VISIBLE
                    binding.RVUsuarios.visibility = View.GONE

                } else {

                    binding.tvSinUsuarios.visibility = View.GONE
                    binding.RVUsuarios.visibility = View.VISIBLE
                }

                // Actualizamos el adaptador
                usuarioAdaptador = AdaptadorUsuario(
                    nContext,
                    usuarioLista
                )

                binding.RVUsuarios.adapter = usuarioAdaptador
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("FirebaseError","Error al leer usuarios: ${error.message}")

                Toast.makeText(nContext,"Error al cargar datos: ${error.message}",
                    Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun buscarUsuario(usuario : String) {
        //obtenemos el uid del usuario actual y gestionamos la búsqueda a través del nombre
        val firebaseUser = FirebaseAuth.getInstance().currentUser!!.uid
        val reference = FirebaseDatabase.getInstance().reference
            .child("Usuarios")
            .orderByChild("nombres")
            .startAt(usuario)
            .endAt(usuario + "\uf8ff")

        reference.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                (usuarioLista as ArrayList<Usuario>).clear()

                for (ss in snapshot.children) {
                    val usuario : Usuario ?= ss.getValue(Usuario::class.java)

                    //Filtramos para no buscarnos a nosotros mismos
                    if (!(usuario!!.uid).equals(firebaseUser)) {
                        (usuarioLista as ArrayList<Usuario>).add(usuario)
                    }
                }

                //actualizamos el adaptador
                usuarioAdaptador = AdaptadorUsuario(context!!, usuarioLista!!)
                binding.RVUsuarios.adapter = usuarioAdaptador
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("FirebaseError", "Error al buscar a los usuarios: ${error.message}")
                Toast.makeText(nContext,
                    "Error al buscar: ${error.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
    }
}
