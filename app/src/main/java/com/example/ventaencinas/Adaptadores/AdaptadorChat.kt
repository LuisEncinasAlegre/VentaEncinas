package com.example.ventaencinas.Adaptadores

import android.media.MediaPlayer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.ventaencinas.Constantes
import com.example.ventaencinas.R
import com.example.ventaencinas.Modelos.Mensaje
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdaptadorChat(
    private val listaMensajes: List<Mensaje>,
    private val miUid: String
) : RecyclerView.Adapter<AdaptadorChat.MensajeViewHolder>() {

    companion object {
        private const val MENSAJE_DERECHO = 1
        private const val MENSAJE_IZQUIERDO = 2
    }

    // Variables para reproducir audio.
    private var reproductor: MediaPlayer? = null
    private var audioActualUrl = ""
    private var audioPreparado = false
    private var audioReproduciendose = false

    override fun getItemViewType(position: Int): Int {

        return if (listaMensajes[position].emisorUid == miUid) {
            MENSAJE_DERECHO
        } else {
            MENSAJE_IZQUIERDO
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): MensajeViewHolder {

        val layout = if (viewType == MENSAJE_DERECHO) {
            R.layout.item_chat_derecho
        } else {
            R.layout.item_chat_izquierdo
        }

        val view = LayoutInflater.from(parent.context)
            .inflate(layout, parent, false)

        return MensajeViewHolder(view)
    }

    override fun getItemCount(): Int {
        return listaMensajes.size
    }

    override fun onBindViewHolder(
        holder: MensajeViewHolder,
        position: Int
    ) {
        val mensaje = listaMensajes[position]
        // Mostrar la fecha y hora del mensaje.
        val formatoFecha = SimpleDateFormat(
            "dd/MM/yyyy HH:mm",
            Locale.getDefault()
        )
        holder.tiempo.text = formatoFecha.format(Date(mensaje.tiempo))
        // Ocultar los diferentes elementos antes de mostrar el contenido.
        holder.texto.visibility = View.GONE
        holder.imagen.visibility = View.GONE
        holder.audio.visibility = View.GONE

        // Liberar una posible imagen del elemento reciclado.
        Glide.with(holder.itemView.context)
            .clear(holder.imagen)
        // Comprobar el tipo de mensaje.
        when (mensaje.tipoMensaje) {
            // Mensaje de texto.
            Constantes.MENSAJE_TIPO_TEXTO -> {

                holder.texto.visibility = View.VISIBLE
                holder.texto.text = mensaje.mensaje
            }
            // Mensaje de imagen.
            Constantes.MENSAJE_TIPO_IMAGEN -> {
                holder.imagen.visibility = View.VISIBLE
                Glide.with(holder.itemView.context)
                    .load(mensaje.mensaje)
                    .placeholder(R.drawable.img_enviada)
                    .error(R.drawable.img_enviada)
                    .into(holder.imagen)
            }

            // Mensaje de audio.
            Constantes.MENSAJE_TIPO_AUDIO -> {
                holder.audio.visibility = View.VISIBLE
                // Mostrar el icono correspondiente al estado del audio.
                val estaReproduciendo =
                    audioActualUrl == mensaje.mensaje &&
                            audioReproduciendose

                holder.botonAudio.setImageResource(
                    if (estaReproduciendo) {
                        android.R.drawable.ic_media_pause
                    } else {
                        android.R.drawable.ic_media_play
                    }
                )
                // Reproducir el audio seleccionado.
                holder.botonAudio.setOnClickListener {
                    reproducirAudio(
                        mensaje.mensaje,
                        holder.itemView.context
                    )
                }
            }
            // Si aparece un tipo no reconocido, mostrarlo como texto.
            else -> {
                holder.texto.visibility = View.VISIBLE
                holder.texto.text = mensaje.mensaje
            }
        }
    }

    // Reproducir o pausar un mensaje de voz.
    private fun reproducirAudio(
        urlAudio: String,
        context: android.content.Context
    ) {

        if (urlAudio.isBlank()) {

            Toast.makeText(
                context,
                "No se encontró la dirección del audio",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // Comprobar si se seleccionó el audio que ya está cargado.
        if (audioActualUrl == urlAudio && reproductor != null) {

            val reproductorActual = reproductor ?: return

            // Esperar a que termine de prepararse.
            if (!audioPreparado) {
                return
            }

            if (audioReproduciendose) {

                reproductorActual.pause()
                audioReproduciendose = false

            } else {

                reproductorActual.start()
                audioReproduciendose = true
            }

            notifyDataSetChanged()
            return
        }

        // Liberar el reproductor anterior.
        liberarReproductor()

        try {

            val nuevoReproductor = MediaPlayer()

            reproductor = nuevoReproductor
            audioActualUrl = urlAudio

            // Preparar el audio desde la URL de Cloudinary.
            nuevoReproductor.setDataSource(urlAudio)

            nuevoReproductor.setOnPreparedListener { player ->

                if (reproductor !== player) {
                    return@setOnPreparedListener
                }

                audioPreparado = true

                player.start()

                audioReproduciendose = true

                notifyDataSetChanged()
            }

            // Liberar el reproductor cuando termine el audio.
            nuevoReproductor.setOnCompletionListener { player ->

                if (reproductor === player) {

                    liberarReproductor()
                    notifyDataSetChanged()
                }
            }

            // Manejar errores durante la reproducción.
            nuevoReproductor.setOnErrorListener { player, _, _ ->

                if (reproductor === player) {

                    liberarReproductor()

                    Toast.makeText(
                        context,
                        "No se pudo reproducir el audio",
                        Toast.LENGTH_SHORT
                    ).show()

                    notifyDataSetChanged()
                }

                true
            }

            // Preparación asíncrona para no bloquear la interfaz.
            nuevoReproductor.prepareAsync()

            notifyDataSetChanged()

        } catch (e: Exception) {

            liberarReproductor()

            Toast.makeText(
                context,
                "Error al reproducir el audio: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()

            notifyDataSetChanged()
        }
    }

    // Liberar los recursos del reproductor.
    private fun liberarReproductor() {

        val reproductorAnterior = reproductor

        reproductor = null
        audioActualUrl = ""
        audioPreparado = false
        audioReproduciendose = false

        try {
            reproductorAnterior?.release()
        } catch (_: Exception) {
            // Evitar errores si el reproductor ya fue liberado.
        }
    }

    // Liberar el reproductor cuando el adaptador se desconecte.
    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {

        liberarReproductor()

        super.onDetachedFromRecyclerView(recyclerView)
    }

    class MensajeViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val texto: TextView =
            itemView.findViewById(R.id.Tv_mensaje)

        val imagen: ImageView =
            itemView.findViewById(R.id.Iv_mensaje)

        val audio: LinearLayout =
            itemView.findViewById(R.id.LL_audio_mensaje)

        val botonAudio: ImageButton =
            itemView.findViewById(R.id.Btn_reproducir_audio)

        val tiempo: TextView =
            itemView.findViewById(R.id.Tv_tiempo_mensaje)
    }
}