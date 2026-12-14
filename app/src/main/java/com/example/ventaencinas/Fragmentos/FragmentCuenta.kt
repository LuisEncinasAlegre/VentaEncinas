package com.example.ventaencinas.Fragmentos

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.bumptech.glide.Glide
import com.example.ventaencinas.Constantes
import com.example.ventaencinas.EditarPerfil
import com.example.ventaencinas.OpcionesLogin
import com.example.ventaencinas.R
import com.example.ventaencinas.databinding.FragmentCuentaBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.DatabaseReference

// TODO: Rename parameter arguments, choose names that match
// the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
private const val ARG_PARAM1 = "param1"
private const val ARG_PARAM2 = "param2"

/**
 * A simple [Fragment] subclass.
 * Use the [FragmentCuenta.newInstance] factory method to
 * create an instance of this fragment.
 */
class FragmentCuenta : Fragment() {
    // TODO: Rename and change types of parameters
    private var param1: String? = null
    private var param2: String? = null

    //private lateinit var binding: FragmentCuentaBinding
    private var _binding: FragmentCuentaBinding? = null
    private val binding get() = _binding!!
    private lateinit var firebaseAuth: FirebaseAuth

    private var usuariosRef: DatabaseReference? = null
    private var usuarioListener: ValueEventListener? = null

    private lateinit var mContext: Context

    override fun onAttach(context: Context){
        mContext = context
        super.onAttach(context)
    }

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
    ): View? {
        // Inflate the layout for this fragment
        _binding = FragmentCuentaBinding.inflate(layoutInflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        firebaseAuth = FirebaseAuth.getInstance()
        leerInfo()
        //cargarFotoPerfil()
        binding.BtnEditarPerfil.setOnClickListener {
            val intent = Intent(requireContext(), EditarPerfil::class.java)
            startActivity(intent)
        }
        binding.BtnCerrarSesion.setOnClickListener {
            firebaseAuth.signOut()
            startActivity(Intent(mContext, OpcionesLogin::class.java))
            activity?.finishAffinity()
        }
    }

    private fun leerInfo() {
        val uid = firebaseAuth.uid ?: return

        val ref = FirebaseDatabase.getInstance().getReference("Usuarios").child(uid)
        usuariosRef = ref
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val b = _binding ?: return
                if (!isAdded) return
                val nombres = snapshot.child("nombres").value?.toString().orEmpty()
                val email = snapshot.child("email").value?.toString().orEmpty()

                val imagen = snapshot.child("urlImagenPerfil")
                    .getValue(String::class.java)
                    ?.takeIf { it.isNotBlank() && it != "null" }
                    ?: snapshot.child("urlImagenPerfil")
                        .getValue(String::class.java)

                val f_nac = snapshot.child("fecha_nac").value?.toString().orEmpty()
                val tiempo = snapshot.child("tiempo").value?.toString()?.toLongOrNull() ?: 0L
                val telefono = snapshot.child("telefono").value?.toString().orEmpty()
                val codTelefono = snapshot.child("codigoTelefono").value?.toString().orEmpty()
                val proveedor = snapshot.child("proveedor").value?.toString().orEmpty()

                val cod_tel = codTelefono + telefono
                val for_tiempo = Constantes.obtenerFecha(tiempo)

                b.TvEmail.text = email
                b.TvNombres.text = nombres
                b.TvNacimiento.text = f_nac
                b.TvTelefono.text = cod_tel
                b.TvMiembro.text = for_tiempo

                mostrarFotoPerfil(imagen)

                if (proveedor == "Email") {
                    val esVerificado = firebaseAuth.currentUser?.isEmailVerified == true

                    b.TvEstadoCuenta.text =
                        if (esVerificado) "Verificado" else "No verificado"

                } else {
                    b.TvEstadoCuenta.text = "Verificado"
                }
            }

            override fun onCancelled(error: DatabaseError) {
                if (!isAdded || _binding == null) return

                Toast.makeText(
                    requireContext(),
                    "Error al consultar el perfil: ${error.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        usuarioListener = listener
        ref.addValueEventListener(listener)
    }

    private fun mostrarFotoPerfil(urlImagen: String?) {
        val imageView = _binding?.TvPerfil ?: return
        if (!isAdded) return
        if (!urlImagen.isNullOrBlank() && urlImagen != "null") {
            Glide.with(imageView)
                .load(urlImagen)
                .placeholder(R.drawable.img_perfil)
                .error(R.drawable.img_perfil)
                .into(imageView)
        } else {
            cargarFotoAleatoria()
        }
    }

    private fun cargarFotoAleatoria() {
        val b = _binding ?: return
        val contexto = context ?: return
        val fotosPerfil = listOf(
            R.drawable.perfil_uno,
            R.drawable.perfil_dos,
            R.drawable.perfil_tres
        )

        // imagen es guardada en el dispositivo
        val preferencias = requireContext().getSharedPreferences(
            "preferencias_perfil",
            Context.MODE_PRIVATE
        )

        // guardado de la última foto de usuario
        val uid = firebaseAuth.currentUser?.uid ?: "usuario"
        val claveUltimaFoto = "ultima_foto_$uid"

        val ultimaFoto = preferencias.getInt(claveUltimaFoto, -1)

        // quitar foto anterior para evitar repetición
        val fotosDisponibles = fotosPerfil.filter { it != ultimaFoto }

        // selección aleatoria
        val nuevaFoto = fotosDisponibles.random()

        // mostrar foto
        binding.TvPerfil.setImageResource(nuevaFoto)

        // guardado de la última foto
        preferencias.edit()
            .putInt(claveUltimaFoto, nuevaFoto)
            .apply()
    }

    companion object {
        /**
         * Use this factory method to create a new instance of
         * this fragment using the provided parameters.
         *
         * @param param1 Parameter 1.
         * @param param2 Parameter 2.
         * @return A new instance of fragment FragmentCuenta.
         */
        // TODO: Rename and change types and number of parameters
        @JvmStatic
        fun newInstance(param1: String, param2: String) =
            FragmentCuenta().apply {
                arguments = Bundle().apply {
                    putString(ARG_PARAM1, param1)
                    putString(ARG_PARAM2, param2)
                }
            }
    }

    override fun onDestroyView() {
        usuarioListener?.let { listener ->
            usuariosRef?.removeEventListener(listener)
        }
        usuarioListener = null
        usuariosRef = null
        _binding = null
        super.onDestroyView()
    }
}