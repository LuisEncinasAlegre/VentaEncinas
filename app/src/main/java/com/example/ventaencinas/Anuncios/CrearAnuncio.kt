package com.example.ventaencinas.Anuncios

import android.app.ProgressDialog
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.example.ventaencinas.R
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class CrearAnuncio : AppCompatActivity() {

    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var progressDialog: ProgressDialog

    private lateinit var agregarImg: ImageView
    private lateinit var etMarca: EditText
    private lateinit var categoria: AutoCompleteTextView
    private lateinit var condicion: AutoCompleteTextView
    private lateinit var etPrecio: EditText
    private lateinit var etTitulo: EditText
    private lateinit var etDescripcion: EditText
    private lateinit var btnCrearAnuncio: MaterialButton

    private var imagenUri: Uri? = null

    companion object {
        private const val CLOUDINARY_CLOUD_NAME = "ih5ni4ro"
        private const val CLOUDINARY_UPLOAD_PRESET = "AppVentaEncinas"
    }

    // Seleccionar una sola imagen de la galería.
    private val galeriaLauncher =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->

            if (uri != null) {

                imagenUri = uri

                Glide.with(this)
                    .load(uri)
                    .placeholder(R.drawable.agregar_img)
                    .error(R.drawable.agregar_img)
                    .centerCrop()
                    .into(agregarImg)

            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_crear_anuncio)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        firebaseAuth = FirebaseAuth.getInstance()

        // Inicializar vistas.
        agregarImg = findViewById(R.id.agregarImg)
        etMarca = findViewById(R.id.Et_marca)
        categoria = findViewById(R.id.Categoria)
        condicion = findViewById(R.id.Condicion)
        etPrecio = findViewById(R.id.Et_precio)
        etTitulo = findViewById(R.id.Et_titulo)
        etDescripcion = findViewById(R.id.Et_descripcion)
        btnCrearAnuncio = findViewById(R.id.Btn_crear_anuncio)

        // Configurar ProgressDialog.
        progressDialog = ProgressDialog(this)
        progressDialog.setTitle("Espere por favor")
        progressDialog.setCanceledOnTouchOutside(false)
        progressDialog.setCancelable(false)

        configurarCategorias()
        configurarCondiciones()

        // Abrir galería.
        agregarImg.setOnClickListener {
            galeriaLauncher.launch("image/*")
        }

        // Publicar artículo.
        btnCrearAnuncio.setOnClickListener {
            validarInformacion()
        }
    }

    // Opciones disponibles para las categorías.
    private fun configurarCategorias() {

        val categorias = listOf(
            "Electrónica",
            "Computación",
            "Celulares",
            "Videojuegos",
            "Libros",
            "Ropa",
            "Calzado",
            "Accesorios",
            "Hogar",
            "Deportes",
            "Otros"
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            categorias
        )

        categoria.setAdapter(adapter)
        categoria.setOnClickListener {
            categoria.showDropDown()
        }
    }

    // Opciones disponibles para las condiciones.
    private fun configurarCondiciones() {

        val condiciones = listOf(
            "Nuevo",
            "Como nuevo",
            "Buen estado",
            "Estado regular",
            "Para reparar"
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            condiciones
        )

        condicion.setAdapter(adapter)
        condicion.setOnClickListener {
            condicion.showDropDown()
        }
    }

    // Validar los datos antes de publicar.
    private fun validarInformacion() {

        val marca = etMarca.text.toString().trim()
        val categoriaSeleccionada =
            categoria.text.toString().trim()

        val condicionSeleccionada =
            condicion.text.toString().trim()

        val precioTexto = etPrecio.text.toString().trim()
        val titulo = etTitulo.text.toString().trim()
        val descripcion = etDescripcion.text.toString().trim()

        val precio = precioTexto.toDoubleOrNull()

        val imagen = imagenUri

        when {

            marca.isEmpty() -> {
                etMarca.error = "Ingrese la marca"
            }

            categoriaSeleccionada.isEmpty() ||
                    categoriaSeleccionada !in obtenerCategorias() -> {
                categoria.error = "Seleccione una categoría"
            }

            condicionSeleccionada.isEmpty() ||
                    condicionSeleccionada !in obtenerCondiciones() -> {
                condicion.error = "Seleccione una condición"
            }

            precio == null || !precio.isFinite() || precio <= 0 -> {
                etPrecio.error = "Ingrese un precio válido"
            }

            titulo.isEmpty() -> {
                etTitulo.error = "Ingrese el título del anuncio"
            }

            descripcion.isEmpty() -> {
                etDescripcion.error = "Ingrese una descripción"
            }

            imagen == null -> {
                Toast.makeText(
                    this,
                    "Seleccione una fotografía del artículo",
                    Toast.LENGTH_SHORT
                ).show()
            }

            firebaseAuth.currentUser == null -> {
                Toast.makeText(
                    this,
                    "No hay una sesión de usuario activa",
                    Toast.LENGTH_SHORT
                ).show()
            }

            else -> {

                val datosAnuncio = HashMap<String, Any>()

                datosAnuncio["uid"] = firebaseAuth.uid!!
                datosAnuncio["marca"] = marca
                datosAnuncio["categoria"] = categoriaSeleccionada
                datosAnuncio["condicion"] = condicionSeleccionada
                datosAnuncio["precio"] = precio
                datosAnuncio["titulo"] = titulo
                datosAnuncio["descripcion"] = descripcion

                datosAnuncio["fecha_publicacion"] =
                    ServerValue.TIMESTAMP

                subirImagenCloudinary(imagen, datosAnuncio)
            }
        }
    }

    // Obtener nuevamente las opciones permitidas.
    private fun obtenerCategorias(): List<String> {
        return listOf(
            "Electrónica",
            "Computación",
            "Celulares",
            "Videojuegos",
            "Libros",
            "Ropa",
            "Calzado",
            "Accesorios",
            "Hogar",
            "Deportes",
            "Otros"
        )
    }

    private fun obtenerCondiciones(): List<String> {
        return listOf(
            "Nuevo",
            "Como nuevo",
            "Buen estado",
            "Estado regular",
            "Para reparar"
        )
    }

    // Subir fotografía a Cloudinary.
    private fun subirImagenCloudinary(
        uri: Uri,
        datosAnuncio: HashMap<String, Any>
    ) {

        val uid = firebaseAuth.uid ?: return

        btnCrearAnuncio.isEnabled = false

        progressDialog.setMessage("Subiendo fotografía...")
        progressDialog.show()

        Thread {

            var conexion: HttpURLConnection? = null

            try {

                val bytes = contentResolver.openInputStream(uri)?.use {
                    it.readBytes()
                } ?: throw Exception("No se pudo leer la fotografía")

                val boundary =
                    "----Cloudinary${System.currentTimeMillis()}"

                conexion = URL(
                    "https://api.cloudinary.com/v1_1/" +
                            "$CLOUDINARY_CLOUD_NAME/image/upload"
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
                            ("Content-Disposition: form-data; " +
                                    "name=\"$nombre\"\r\n\r\n"
                                    ).toByteArray()
                        )

                        salida.write(valor.toByteArray())
                        salida.write("\r\n".toByteArray())
                    }

                    campo(
                        "upload_preset",
                        CLOUDINARY_UPLOAD_PRESET
                    )

                    campo(
                        "public_id",
                        "Anuncios/${uid}_${System.currentTimeMillis()}"
                    )

                    salida.write(
                        "--$boundary\r\n".toByteArray()
                    )

                    salida.write(
                        ("Content-Disposition: form-data; " +
                                "name=\"file\"; filename=\"anuncio.jpg\"\r\n")
                            .toByteArray()
                    )

                    salida.write(
                        "Content-Type: image/jpeg\r\n\r\n".toByteArray()
                    )

                    salida.write(bytes)

                    salida.write(
                        "\r\n--$boundary--\r\n".toByteArray()
                    )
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

                        val urlImagen =
                            json.optString("secure_url")

                        if (urlImagen.isNotBlank()) {

                            // Guardar URL junto con los datos.
                            datosAnuncio["urlImagen"] = urlImagen

                            guardarAnuncio(datosAnuncio)

                        } else {

                            finalizarProceso(
                                "Cloudinary no devolvió la URL de la imagen"
                            )
                        }

                    } else {

                        val mensaje = json.optJSONObject("error")
                            ?.optString("message")
                            ?: "Error al subir la fotografía"

                        finalizarProceso(mensaje)
                    }
                }

            } catch (e: Exception) {

                runOnUiThread {
                    finalizarProceso(
                        "Error al subir la imagen: ${e.message}"
                    )
                }

            } finally {
                conexion?.disconnect()
            }

        }.start()
    }

    // Guardar información del artículo en Firebase.
    private fun guardarAnuncio(
        datosAnuncio: HashMap<String, Any>
    ) {
        progressDialog.setMessage("Publicando artículo...")
        val ref = FirebaseDatabase.getInstance()
            .getReference("Anuncios")
        val idAnuncio = ref.push().key

        if (idAnuncio == null) {
            finalizarProceso(
                "No se pudo generar el identificador del anuncio"
            )
            return
        }
        datosAnuncio["ID_anuncio"] = idAnuncio
        ref.child(idAnuncio)
            .setValue(datosAnuncio)
            .addOnSuccessListener {

                finalizarProceso(
                    "Artículo publicado correctamente",
                    true
                )
            }
            .addOnFailureListener { e ->

                finalizarProceso(
                    "Error al publicar: ${e.message}"
                )
            }
    }

    // Finalizar proceso y mostrar resultado.
    private fun finalizarProceso(
        mensaje: String,
        exitoso: Boolean = false
    ) {

        progressDialog.dismiss()
        btnCrearAnuncio.isEnabled = true

        Toast.makeText(
            this,
            mensaje,
            Toast.LENGTH_LONG
        ).show()

        if (exitoso) {
            finish()
        }
    }
}
