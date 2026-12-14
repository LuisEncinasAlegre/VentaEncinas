package com.example.ventaencinas.Chat

import android.Manifest
import android.app.Activity
import android.app.ProgressDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.ventaencinas.Adaptadores.AdaptadorChat
import com.example.ventaencinas.Constantes
import com.example.ventaencinas.Modelos.Mensaje
import com.example.ventaencinas.R
import com.example.ventaencinas.databinding.ActivityChatBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.storage.FirebaseStorage
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding

    private var uid = ""

    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var progressDialog: ProgressDialog

    private var miUid = ""
    private var chatRuta = ""
    private var imagenUri: Uri? = null

    // Variables para mostrar los mensajes.
    private lateinit var mensajesAdapter: AdaptadorChat
    private val mensajesLista = ArrayList<Mensaje>()

    // Referencia y listener de Firebase.
    private var mensajesReference: DatabaseReference? = null
    private var mensajesListener: ValueEventListener? = null

    // Variables para grabar audio.
    private var grabadoraAudio: MediaRecorder? = null
    private var archivoAudio: File? = null
    private var grabandoAudio = false

    companion object {
        private const val CLOUDINARY_CLOUD_NAME = "ih5ni4ro"
        private const val CLOUDINARY_UPLOAD_PRESET = "AppVentaEncinas"
    }

    // Solicitar permiso para utilizar el micrófono.
    private val permisoMicrofonoLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { concedido ->

            if (concedido) {
                iniciarGrabacion()
            } else {
                Toast.makeText(
                    this,
                    "Se necesita permiso del micrófono para grabar audio",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()

        progressDialog = ProgressDialog(this)
        progressDialog.setCanceledOnTouchOutside(false)

        uid = intent.getStringExtra("uid").orEmpty()
        miUid = firebaseAuth.uid.orEmpty()

        if (uid.isBlank() || miUid.isBlank()) {

            Toast.makeText(
                this,
                "No se pudo identificar a los usuarios del chat",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        // Obtener la ruta única de la conversación.
        chatRuta = Constantes.rutaChat(uid, miUid)

        // Configurar el RecyclerView.
        binding.chatsRV.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }

        mensajesAdapter = AdaptadorChat(mensajesLista, miUid)
        binding.chatsRV.adapter = mensajesAdapter

        // Seleccionar una imagen.
        binding.adjuntarFAB.setOnClickListener {

            galeriaLauncher.launch("image/*")

        }

        // Iniciar o detener la grabación de audio.
        binding.grabarAudioFAB.setOnClickListener {

            if (grabandoAudio) {
                detenerGrabacion()
            } else {
                solicitarPermisoMicrofono()
            }
        }

        // Regresar a la pantalla anterior.
        binding.IbRegresar.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // Enviar un mensaje de texto.
        binding.enviarFAB.setOnClickListener {
            validarMensaje()
        }

        cargarInfo()
        cargarMensajes()
    }

    // Cargar la información del usuario con el que se conversa.
    private fun cargarInfo() {

        val ref = FirebaseDatabase.getInstance()
            .getReference("Usuarios")
            .child(uid)

        ref.addListenerForSingleValueEvent(object : ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                val nombres = snapshot.child("nombres")
                    .getValue(String::class.java).orEmpty()

                val email = snapshot.child("email")
                    .getValue(String::class.java).orEmpty()

                val imagen = snapshot.child("urlImagenPerfil")
                    .getValue(String::class.java).orEmpty()

                binding.TxtNombreUsuario.text = when {
                    nombres.isNotBlank() -> nombres
                    email.isNotBlank() -> email
                    else -> "Usuario"
                }

                // Mostrar la imagen de perfil.
                Glide.with(this@ChatActivity)
                    .load(imagen.takeIf { it.isNotBlank() })
                    .placeholder(R.drawable.ic_imagen_perfil)
                    .error(R.drawable.ic_imagen_perfil)
                    .into(binding.ToolbarIV)
            }

            override fun onCancelled(error: DatabaseError) {

                Toast.makeText(
                    this@ChatActivity,
                    "Error al cargar la información: ${error.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
    }

    // Recuperar los mensajes de Firebase en tiempo real.
    private fun cargarMensajes() {

        val referencia = FirebaseDatabase.getInstance()
            .getReference("Chats")
            .child(chatRuta)

        mensajesReference = referencia

        val listener = object : ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                mensajesLista.clear()

                // Recorrer todos los mensajes de la conversación.
                for (sn in snapshot.children) {

                    val mensaje = sn.getValue(Mensaje::class.java)

                    if (mensaje != null) {

                        // Recuperar el identificador si no viene en el objeto.
                        if (mensaje.idMensaje.isBlank()) {
                            mensaje.idMensaje = sn.key.orEmpty()
                        }

                        mensajesLista.add(mensaje)
                    }
                }

                // Ordenar los mensajes desde el más antiguo al más reciente.
                mensajesLista.sortBy { it.tiempo }

                // Actualizar los elementos mostrados.
                mensajesAdapter.notifyDataSetChanged()

                // Desplazarse al último mensaje.
                if (mensajesLista.isNotEmpty()) {
                    binding.chatsRV.scrollToPosition(mensajesLista.size - 1)
                }
            }

            override fun onCancelled(error: DatabaseError) {

                Toast.makeText(
                    this@ChatActivity,
                    "Error al cargar los mensajes: ${error.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        mensajesListener = listener
        referencia.addValueEventListener(listener)
    }

    // Abrir la galería para seleccionar una imagen.
    private fun imagenGaleria() {

        val intent = Intent(Intent.ACTION_PICK)
        intent.type = "image/*"
        resultadoGaleriaARL.launch(intent)
    }

    private val resultadoGaleriaARL =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { resultado ->

            if (resultado.resultCode == Activity.RESULT_OK) {

                val data = resultado.data
                imagenUri = data?.data

            } else {

                Toast.makeText(
                    this,
                    "Cancelado",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    // Launcher para seleccionar una imagen de la galería.
    private val galeriaLauncher =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->

            if (uri != null) {

                imagenUri = uri

                // Subir la imagen seleccionada a Cloudinary.
                subirImgCloudinary()

            } else {

                Toast.makeText(
                    this,
                    "La selección de imagen se canceló",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    // Comprobar el permiso del micrófono.
    private fun solicitarPermisoMicrofono() {

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            iniciarGrabacion()
        } else {
            permisoMicrofonoLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Iniciar la grabación del mensaje de voz.
    @Suppress("DEPRECATION")
    private fun iniciarGrabacion() {

        val archivo = File(
            cacheDir,
            "audio_chat_${System.currentTimeMillis()}.m4a"
        )

        var nuevaGrabadora: MediaRecorder? = null

        try {

            nuevaGrabadora = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                MediaRecorder()
            }

            nuevaGrabadora.setAudioSource(MediaRecorder.AudioSource.MIC)
            nuevaGrabadora.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            nuevaGrabadora.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            nuevaGrabadora.setOutputFile(archivo.absolutePath)

            nuevaGrabadora.prepare()
            nuevaGrabadora.start()

            grabadoraAudio = nuevaGrabadora
            archivoAudio = archivo
            grabandoAudio = true

            binding.grabarAudioFAB.setImageResource(
                android.R.drawable.ic_media_pause
            )

            binding.grabarAudioFAB.contentDescription =
                getString(R.string.cd_detener_grabacion)

            Toast.makeText(
                this,
                "Grabando audio. Presione nuevamente para detener",
                Toast.LENGTH_SHORT
            ).show()

        } catch (e: Exception) {

            try {
                nuevaGrabadora?.release()
            } catch (_: Exception) {
                // Evitar errores al liberar la grabadora.
            }

            archivo.delete()

            grabadoraAudio = null
            archivoAudio = null
            grabandoAudio = false

            restaurarBotonAudio()

            Toast.makeText(
                this,
                "No se pudo iniciar la grabación: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Detener la grabación y preparar el archivo para subirlo.
    private fun detenerGrabacion() {

        if (!grabandoAudio) return

        val archivo = archivoAudio
        val grabadora = grabadoraAudio

        grabandoAudio = false
        grabadoraAudio = null
        archivoAudio = null

        restaurarBotonAudio()

        var grabacionValida = true

        try {
            grabadora?.stop()
        } catch (_: RuntimeException) {
            grabacionValida = false
        } finally {
            try {
                grabadora?.release()
            } catch (_: Exception) {
                // La grabadora ya no necesita mantenerse abierta.
            }
        }

        if (
            !grabacionValida ||
            archivo == null ||
            !archivo.exists() ||
            archivo.length() == 0L
        ) {

            archivo?.delete()

            Toast.makeText(
                this,
                "La grabación no contiene audio válido. Intente nuevamente",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        // Subir el audio a Cloudinary.
        subirAudioCloudinary(
            archivo,
            Constantes.obtenerTiempoDis()
        )
    }

    // Restaurar el botón de grabación.
    private fun restaurarBotonAudio() {

        binding.grabarAudioFAB.setImageResource(
            android.R.drawable.ic_btn_speak_now
        )

        binding.grabarAudioFAB.contentDescription =
            getString(R.string.cd_grabar_audio)
    }

    // Subir el archivo de audio a Cloudinary.
    private fun subirAudioCloudinary(
        archivo: File,
        tiempo: Long
    ) {

        progressDialog.setMessage("Subiendo audio")
        progressDialog.show()

        Thread {
            var conexion: HttpURLConnection? = null
            try {
                val boundary = "----Cloudinary${System.currentTimeMillis()}"
                conexion = URL(
                    "https://api.cloudinary.com/v1_1/$CLOUDINARY_CLOUD_NAME/video/upload"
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

                    // Agregar los campos de la solicitud.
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

                    campo(
                        "upload_preset",
                        CLOUDINARY_UPLOAD_PRESET
                    )

                    campo(
                        "public_id",
                        "AudiosChat/${chatRuta}_$tiempo"
                    )

                    // Adjuntar el archivo de audio.
                    salida.write(
                        "--$boundary\r\n".toByteArray()
                    )

                    salida.write(
                        "Content-Disposition: form-data; name=\"file\"; filename=\"audio_$tiempo.m4a\"\r\n".toByteArray()
                    )

                    salida.write(
                        "Content-Type: audio/mp4\r\n\r\n".toByteArray()
                    )

                    archivo.inputStream().use { entrada ->
                        entrada.copyTo(salida)
                    }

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

                        val urlAudio = json.optString("secure_url")

                        if (urlAudio.isNotBlank()) {

                            // Guardar el mensaje con la URL de Cloudinary.
                            enviarMensaje(
                                Constantes.MENSAJE_TIPO_AUDIO,
                                urlAudio,
                                tiempo
                            )

                        } else {

                            progressDialog.dismiss()

                            Toast.makeText(
                                this,
                                "Cloudinary no devolvió la URL del audio",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                    } else {

                        progressDialog.dismiss()

                        Toast.makeText(
                            this,
                            json.optJSONObject("error")
                                ?.optString("message")
                                ?: "Error al subir el audio",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

            } catch (e: Exception) {

                runOnUiThread {

                    progressDialog.dismiss()

                    Toast.makeText(
                        this,
                        "Error al subir el audio: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } finally {

                conexion?.disconnect()
                archivo.delete()
            }

        }.start()
    }

    private fun validarMensaje() {

        val mensaje = binding.EtMensajeChat.text.toString().trim()
        val tiempo = Constantes.obtenerTiempoDis()

        if (mensaje.isEmpty()) {

            Toast.makeText(
                this,
                "Ingrese un mensaje",
                Toast.LENGTH_SHORT
            ).show()

        } else {

            enviarMensaje(
                Constantes.MENSAJE_TIPO_TEXTO,
                mensaje,
                tiempo
            )
        }
    }

    // Subir imagen del mensaje a Firebase Storage
    // Subir la imagen del mensaje a Cloudinary.
    private fun subirImgCloudinary() {
        val uri = imagenUri ?: return
        val tiempo = Constantes.obtenerTiempoDis()
        progressDialog.setMessage("Subiendo imagen")
        progressDialog.show()
        Thread {
            var conexion: HttpURLConnection? = null
            try {
                // Leer los bytes de la imagen seleccionada.
                val bytes = contentResolver.openInputStream(uri)?.use {
                    it.readBytes()
                } ?: throw Exception("No se pudo leer la imagen")
                val boundary = "----Cloudinary${System.currentTimeMillis()}"
                // Conectar con Cloudinary.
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
                    // Agregar los campos de la solicitud.
                    fun campo(nombre: String, valor: String) {
                        salida.write(
                            "--$boundary\r\n".toByteArray()
                        )
                        salida.write(
                            "Content-Disposition: form-data; name=\"$nombre\"\r\n\r\n"
                                .toByteArray()
                        )
                        salida.write(valor.toByteArray())
                        salida.write("\r\n".toByteArray())
                    }

                    // Configuración de Cloudinary.
                    campo(
                        "upload_preset",
                        CLOUDINARY_UPLOAD_PRESET
                    )
                    campo(
                        "public_id",
                        "ImagenesChat/${chatRuta}_$tiempo"
                    )
                    // Adjuntar la imagen.
                    salida.write(
                        "--$boundary\r\n".toByteArray()
                    )
                    salida.write(
                        "Content-Disposition: form-data; name=\"file\"; filename=\"imagen_chat.jpg\"\r\n"
                            .toByteArray()
                    )
                    salida.write(
                        "Content-Type: application/octet-stream\r\n\r\n"
                            .toByteArray()
                    )
                    salida.write(bytes)
                    salida.write(
                        "\r\n--$boundary--\r\n".toByteArray()
                    )
                }
                // Obtener la respuesta de Cloudinary.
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
                            // Guardar el mensaje con la URL de Cloudinary.
                            enviarMensaje(
                                Constantes.MENSAJE_TIPO_IMAGEN,
                                urlImagen,
                                tiempo
                            )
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
                        "Error al subir la imagen: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } finally {
                conexion?.disconnect()
            }
        }.start()
    }

    // Guardar un mensaje en Firebase.
    private fun enviarMensaje(
        tipoMensaje: String,
        mensaje: String,
        tiempo: Long
    ) {
        progressDialog.setMessage("Enviando mensaje")
        progressDialog.show()

        val refChat = FirebaseDatabase.getInstance()
            .getReference("Chats")
        val keyId = "${refChat.push().key}"
        val hashMap = HashMap<String, Any>()
        hashMap["idMensaje"] = keyId
        hashMap["tipoMensaje"] = tipoMensaje
        hashMap["mensaje"] = mensaje
        hashMap["emisorUid"] = miUid
        hashMap["receptorUid"] = uid
        hashMap["tiempo"] = tiempo
        refChat.child(chatRuta)
            .child(keyId)
            .setValue(hashMap)
            .addOnSuccessListener {
                progressDialog.dismiss()
                binding.EtMensajeChat.setText("")
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(
                    this,
                    "No se pudo enviar el mensaje debido a ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    // Liberar la grabadora si se cierra la actividad durante una grabación.
    private fun cancelarGrabacion() {
        if (grabandoAudio) {
            try {
                grabadoraAudio?.stop()
            } catch (_: RuntimeException) {
                // Se ignora porque la actividad se está cerrando.
            }
        }
        try {
            grabadoraAudio?.release()
        } catch (_: Exception) {
            // Evitar errores al liberar el recurso.
        }
        archivoAudio?.delete()
        grabadoraAudio = null
        archivoAudio = null
        grabandoAudio = false
    }

    // Retirar el listener cuando se cierre la actividad.
    override fun onDestroy() {

        cancelarGrabacion()

        if (mensajesReference != null && mensajesListener != null) {
            mensajesReference?.removeEventListener(mensajesListener!!)
        }

        super.onDestroy()
    }
}