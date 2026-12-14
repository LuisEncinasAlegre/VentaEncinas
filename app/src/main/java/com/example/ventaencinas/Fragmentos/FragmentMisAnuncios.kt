package com.example.ventaencinas.Fragmentos

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ventaencinas.Adaptadores.AdaptadorAnuncio
import com.example.ventaencinas.Modelos.Anuncio
import com.example.ventaencinas.databinding.FragmentMisAnunciosBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.google.firebase.database.ValueEventListener

private const val ARG_PARAM1 = "param1"
private const val ARG_PARAM2 = "param2"

class FragmentMisAnuncios : Fragment() {

    private var param1: String? = null
    private var param2: String? = null

    private var _binding: FragmentMisAnunciosBinding? = null
    private val binding get() = _binding!!

    private lateinit var anuncioAdaptador: AdaptadorAnuncio

    private val anuncioLista: MutableList<Anuncio> = ArrayList()

    private var anunciosQuery: Query? = null
    private var anunciosListener: ValueEventListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        arguments?.let {
            param1 = it.getString(ARG_PARAM1)
            param2 = it.getString(ARG_PARAM2)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentMisAnunciosBinding.inflate(
            inflater, container, false
        )

        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvMisAnuncios.setHasFixedSize(true)

        binding.rvMisAnuncios.layoutManager =
            LinearLayoutManager(requireContext())

        anuncioAdaptador = AdaptadorAnuncio(anuncioLista)

        binding.rvMisAnuncios.adapter = anuncioAdaptador

        listarAnuncios()
    }

    private fun listarAnuncios() {

        val firebaseUser = FirebaseAuth.getInstance().currentUser?.uid

        if (firebaseUser.isNullOrBlank()) {

            Toast.makeText(
                requireContext(),
                "No hay una sesión iniciada",
                Toast.LENGTH_SHORT
            ).show()

            actualizarEstadoLista()
            return
        }

        val reference = FirebaseDatabase.getInstance()
            .getReference("Anuncios")
            .orderByChild("uid")
            .equalTo(firebaseUser)

        anunciosQuery = reference

        val listener = object : ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                if (_binding == null || !isAdded) return

                anuncioLista.clear()

                for (sn in snapshot.children) {

                    val uidAnuncio = sn.child("uid")
                        .value?.toString().orEmpty()

                    if (uidAnuncio == firebaseUser) {

                        val anuncio = convertirAnuncio(sn)

                        anuncioLista.add(anuncio)
                    }
                }

                anuncioAdaptador.notifyDataSetChanged()

                actualizarEstadoLista()
            }

            override fun onCancelled(error: DatabaseError) {

                if (!isAdded || _binding == null) return

                Log.e(
                    "FirebaseError",
                    "Error al consultar los anuncios: ${error.message}"
                )

                Toast.makeText(
                    requireContext(),
                    "Error al cargar anuncios: ${error.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        anunciosListener = listener

        reference.addValueEventListener(listener)
    }

    private fun convertirAnuncio(snapshot: DataSnapshot): Anuncio {

        fun obtenerTexto(campo: String): String {
            return snapshot.child(campo).value?.toString().orEmpty()
        }

        return Anuncio(
            ID_anuncio = obtenerTexto("ID_anuncio")
                .ifBlank { snapshot.key.orEmpty() },

            categoria = obtenerTexto("categoria"),

            condicion = obtenerTexto("condicion"),

            descripcion = obtenerTexto("descripcion"),

            fecha_publicacion = obtenerTexto("fecha_publicacion")
                .toLongOrNull() ?: 0L,

            marca = obtenerTexto("marca"),

            precio = obtenerTexto("precio")
                .toDoubleOrNull() ?: 0.0,

            titulo = obtenerTexto("titulo"),

            uid = obtenerTexto("uid"),

            urlImagen = obtenerTexto("urlImagen")
        )
    }

    private fun actualizarEstadoLista() {

        val b = _binding ?: return

        if (anuncioLista.isEmpty()) {

            b.rvMisAnuncios.visibility = View.GONE
            b.tvSinAnuncios.visibility = View.VISIBLE

        } else {

            b.rvMisAnuncios.visibility = View.VISIBLE
            b.tvSinAnuncios.visibility = View.GONE
        }
    }

    companion object {

        @JvmStatic
        fun newInstance(param1: String, param2: String) =
            FragmentMisAnuncios().apply {
                arguments = Bundle().apply {
                    putString(ARG_PARAM1, param1)
                    putString(ARG_PARAM2, param2)
                }
            }
    }

    override fun onDestroyView() {

        anunciosListener?.let { listener ->
            anunciosQuery?.removeEventListener(listener)
        }

        anunciosListener = null
        anunciosQuery = null

        anuncioLista.clear()

        _binding = null

        super.onDestroyView()
    }
}