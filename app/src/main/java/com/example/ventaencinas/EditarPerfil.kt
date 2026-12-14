
package com.example.ventaencinas

import android.Manifest
import android.app.ProgressDialog
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Menu
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.ventaencinas.databinding.ActivityEditarPerfilBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class EditarPerfil : AppCompatActivity() {

    private lateinit var binding: ActivityEditarPerfilBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var progressDialog: ProgressDialog

    private var imagenUri: Uri? = null

    companion object {
        private const val CLOUDINARY_CLOUD_NAME = "ih5ni4ro"
        private const val CLOUDINARY_UPLOAD_PRESET = "AppVentaEncinas"
    }

    // Launcher para seleccionar una imagen de la galería.
    private val galeriaLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                imagenUri = uri
                mostrarImagenSeleccionada()
                subirImagenStorage()
            } else {
                Toast.makeText(
                    this,
                    "La selección de imagen se canceló",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    // Launcher para solicitar permiso de cámara.
    private val permisoCamaraLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
            if (concedido) {
                imagenCamara()
            } else {
                Toast.makeText(
                    this,
                    "Se necesita permiso de cámara para tomar una fotografía",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    // Launcher para recibir el resultado de la cámara.
    private val resultadoCamaraLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { resultado ->

            if (resultado.resultCode == RESULT_OK && imagenUri != null) {
                mostrarImagenSeleccionada()
                subirImagenStorage()
            } else {
                imagenUri?.let {
                    contentResolver.delete(it, null, null)
                }
                imagenUri = null

                Toast.makeText(
                    this,
                    "La captura de imagen se canceló",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityEditarPerfilBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()

        progressDialog = ProgressDialog(this)
        progressDialog.setTitle("Espere por favor")
        progressDialog.setCanceledOnTouchOutside(false)

        cargarInfo()

        binding.BtnActualizar.setOnClickListener {
            validarInfo()
        }

        binding.FABCambiarImg.setOnClickListener {
            selec_imagen_de()
        }
    }

    private var nombres = ""
    private var f_nac = ""
    private var codigo = ""
    private var telefono = ""
    private fun validarInfo() {
        nombres = binding.EtNombres.text.toString().trim()
        f_nac = binding.EtFNac.text.toString().trim()
        codigo = binding.selectorCod.selectedCountryCodeWithPlus
        telefono = binding.EtTelefono.text.toString().trim()

        if (nombres.isEmpty()){
            Toast.makeText(this, "Ingrese sus nombres", Toast.LENGTH_SHORT).show()
        } else if (f_nac.isEmpty()){
            Toast.makeText(this, "Ingrese su fecha de nacimiento", Toast.LENGTH_SHORT).show()
        } else if (codigo.isEmpty()){
            Toast.makeText(this, "Seleccione un código", Toast.LENGTH_SHORT).show()
        } else if (telefono.isEmpty()){
            Toast.makeText(this, "Ingrese su número de tekéfono", Toast.LENGTH_SHORT).show()
        } else {
            actualizarInfo()
        }
    }

    private fun actualizarInfo(){
        progressDialog.setMessage("Actualizando información")
        progressDialog.show()

        val hashMap = HashMap<String, Any>()
        hashMap["nombres"] = "${nombres}"
        hashMap["fecha_nac"] = "${f_nac}"
        hashMap["codigoTelefono"] = "${codigo}"
        hashMap["telefono"] = "${telefono}"

        val ref = FirebaseDatabase.getInstance().getReference("Usuarios")
        ref.child(firebaseAuth.uid!!)
            .updateChildren(hashMap)
            .addOnSuccessListener {
                progressDialog.dismiss()
                Toast.makeText(this,
                    "Información actualizada",
                    Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this,
                    "${e.message}",
                    Toast.LENGTH_SHORT).show()
            }
    }
    // Cargar información del usuario desde Firebase.
    private fun cargarInfo() {

        val uid = firebaseAuth.uid ?: return

        val ref = FirebaseDatabase.getInstance()
            .getReference("Usuarios")
            .child(uid)

        ref.addValueEventListener(object : ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                val nombres = snapshot.child("nombres")
                    .getValue(String::class.java) ?: ""

                val imagen = snapshot.child("urlImagenPerfil")
                    .getValue(String::class.java) ?: ""

                val fNac = snapshot.child("fecha_nac")
                    .getValue(String::class.java) ?: ""

                val telefono = snapshot.child("telefono")
                    .getValue(String::class.java) ?: ""

                val codTelefono = snapshot.child("codigoTelefono")
                    .getValue(String::class.java) ?: ""

                binding.EtNombres.setText(nombres)
                binding.EtFNac.setText(fNac)
                binding.EtTelefono.setText(telefono)

                Glide.with(this@EditarPerfil)
                    .load(imagen.takeIf { it.isNotBlank() })
                    .placeholder(R.drawable.img_perfil)
                    .error(R.drawable.img_perfil)
                    .into(binding.imgPerfil)

                try {
                    val codigo = codTelefono.replace("+", "").toInt()
                    binding.selectorCod.setCountryForPhoneCode(codigo)
                } catch (_: Exception) {
                    // Se conserva el país predeterminado si no hay código válido.
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(
                    this@EditarPerfil,
                    "Error al cargar los datos: ${error.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
    }

    // Mostrar la imagen seleccionada en el ImageView.
    private fun mostrarImagenSeleccionada() {

        imagenUri?.let { uri ->
            Glide.with(this)
                .load(uri)
                .placeholder(R.drawable.img_perfil)
                .error(R.drawable.img_perfil)
                .into(binding.imgPerfil)
        }
    }

    // Subir imagen a Cloudinary.
    private fun subirImagenStorage() {

        val uri = imagenUri ?: return

        progressDialog.setMessage("Subiendo imagen")
        progressDialog.show()

        val uid = firebaseAuth.uid

        if (uid == null) {
            progressDialog.dismiss()
            Toast.makeText(
                this,
                "No se encontró la sesión del usuario",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        Thread {
            var conexion: HttpURLConnection? = null

            try {

                val bytes = contentResolver.openInputStream(uri)?.use {
                    it.readBytes()
                } ?: throw Exception("No se pudo leer la imagen")

                val boundary = "----Cloudinary${System.currentTimeMillis()}"

                conexion = URL(
                    "https://api.cloudinary.com/v1_1/$CLOUDINARY_CLOUD_NAME/image/upload"
                ).openConnection() as HttpURLConnection

                conexion.requestMethod = "POST"
                conexion.doOutput = true
                conexion.connectTimeout = 15000
                conexion.readTimeout = 30000

                conexion.setRequestProperty(
                    "Content-Type",
                    "multipart/form-data; boundary=$boundary"
                )

                conexion.outputStream.use { salida ->

                    fun campo(nombre: String, valor: String) {
                        salida.write(
                            "--$boundary\r\n".toByteArray()
                        )
                        salida.write(
                            "Content-Disposition: form-data; name=\"$nombre\"\r\n\r\n".toByteArray()
                        )
                        salida.write(valor.toByteArray())
                        salida.write("\r\n".toByteArray())
                    }

                    campo("upload_preset", CLOUDINARY_UPLOAD_PRESET)

                    campo(
                        "public_id",
                        "ImagenesPerfil/${uid}_${System.currentTimeMillis()}"
                    )

                    salida.write(
                        "--$boundary\r\n".toByteArray()
                    )

                    salida.write(
                        "Content-Disposition: form-data; name=\"file\"; filename=\"perfil.jpg\"\r\n".toByteArray()
                    )

                    salida.write(
                        "Content-Type: image/jpeg\r\n\r\n".toByteArray()
                    )

                    salida.write(bytes)
                    salida.write("\r\n--$boundary--\r\n".toByteArray())
                }

                val codigoHttp = conexion.responseCode

                val stream = if (codigoHttp in 200..299) {
                    conexion.inputStream
                } else {
                    conexion.errorStream
                }

                val respuesta = stream.bufferedReader().use {
                    it.readText()
                }

                val json = JSONObject(respuesta)

                runOnUiThread {

                    if (codigoHttp in 200..299) {

                        val urlImagen = json.optString("secure_url")

                        if (urlImagen.isNotBlank()) {
                            actualizarImagenBD(urlImagen)
                        } else {
                            progressDialog.dismiss()
                            Toast.makeText(
                                this,
                                "Cloudinary no devolvió la URL de la imagen",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                    } else {

                        progressDialog.dismiss()

                        Toast.makeText(
                            this,
                            json.optJSONObject("error")
                                ?.optString("message")
                                ?: "Error al subir la imagen",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

            } catch (e: Exception) {

                runOnUiThread {
                    progressDialog.dismiss()

                    Toast.makeText(
                        this,
                        "Error: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } finally {
                conexion?.disconnect()
            }

        }.start()
    }

    // Actualizar la URL de la imagen en Firebase.
    private fun actualizarImagenBD(urlImagenCargada: String) {

        val uid = firebaseAuth.uid

        if (uid == null) {
            progressDialog.dismiss()
            return
        }

        progressDialog.setMessage("Actualizando imagen")

        val hashMap = HashMap<String, Any>()
        hashMap["urlImagenPerfil"] = urlImagenCargada

        val ref = FirebaseDatabase.getInstance()
            .getReference("Usuarios")
            .child(uid)

        ref.updateChildren(hashMap)
            .addOnSuccessListener {

                progressDialog.dismiss()

                Toast.makeText(
                    this,
                    "Imagen de perfil actualizada",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .addOnFailureListener { e ->

                progressDialog.dismiss()

                Toast.makeText(
                    this,
                    "Error al actualizar: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    // Mostrar opciones para cambiar la imagen.
    private fun selec_imagen_de() {

        val popupMenu = PopupMenu(this, binding.FABCambiarImg)

        popupMenu.menu.add(Menu.NONE, 1, 1, "Cámara")
        popupMenu.menu.add(Menu.NONE, 2, 2, "Galería")

        popupMenu.setOnMenuItemClickListener { item ->

            when (item.itemId) {

                1 -> solicitarPermisoCamara()

                2 -> galeriaLauncher.launch("image/*")
            }

            true
        }

        popupMenu.show()
    }

    // Comprobar permiso de cámara.
    private fun solicitarPermisoCamara() {

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            imagenCamara()
        } else {
            permisoCamaraLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Abrir la cámara y guardar la imagen capturada.
    private fun imagenCamara() {

        try {

            val contentValues = android.content.ContentValues().apply {
                put(MediaStore.Images.Media.TITLE, "Imagen de perfil")
                put(MediaStore.Images.Media.DESCRIPTION, "Fotografía de perfil")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            }

            imagenUri = contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            )

            val uri = imagenUri ?: throw Exception(
                "No se pudo crear el archivo de imagen"
            )

            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, uri)

                clipData = ClipData.newUri(
                    contentResolver,
                    "Imagen de perfil",
                    uri
                )

                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }

            resultadoCamaraLauncher.launch(intent)

        } catch (e: Exception) {

            imagenUri?.let {
                contentResolver.delete(it, null, null)
            }

            imagenUri = null

            Toast.makeText(
                this,
                "Error al abrir la cámara: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
