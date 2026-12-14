
package com.example.ventaencinas.Adaptadores

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.ventaencinas.Constantes
import com.example.ventaencinas.Modelos.Anuncio
import com.example.ventaencinas.R
import java.text.NumberFormat
import java.util.Locale

class AdaptadorAnuncio(
    private val listaAnuncios: List<Anuncio>
) : RecyclerView.Adapter<AdaptadorAnuncio.ViewHolder>() {

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_anuncio, parent, false)

        return ViewHolder(view)
    }

    override fun getItemCount(): Int {
        return listaAnuncios.size
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int
    ) {

        val anuncio = listaAnuncios[position]

        holder.titulo.text = anuncio.titulo

        holder.marca.text = holder.itemView.context.getString(
            R.string.tv_marca_anuncio,
            anuncio.marca
        )

        holder.categoria.text = holder.itemView.context.getString(
            R.string.tv_categoria_anuncio,
            anuncio.categoria
        )

        holder.condicion.text = holder.itemView.context.getString(
            R.string.tv_condicion_anuncio,
            anuncio.condicion
        )

        holder.descripcion.text = anuncio.descripcion

        // Convertimos el precio a formato de moneda mexicana.
        val formatoPrecio = NumberFormat.getCurrencyInstance(
            Locale("es", "MX")
        )

        holder.precio.text = formatoPrecio.format(anuncio.precio)

        // Convertimos la fecha almacenada en Firebase a una fecha legible.
        if (anuncio.fecha_publicacion > 0L) {

            holder.fecha.text = holder.itemView.context.getString(
                R.string.tv_fecha_anuncio,
                Constantes.obtenerFecha(anuncio.fecha_publicacion)
            )

        } else {
            holder.fecha.text = ""
        }

        // Cargamos la imagen desde Cloudinary utilizando su URL.
        Glide.with(holder.imagen)
            .load(anuncio.urlImagen.takeIf { it.isNotBlank() })
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_gallery)
            .into(holder.imagen)
    }

    class ViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val imagen: ImageView =
            itemView.findViewById(R.id.img_anuncio)

        val titulo: TextView =
            itemView.findViewById(R.id.tv_titulo_anuncio)

        val precio: TextView =
            itemView.findViewById(R.id.tv_precio_anuncio)

        val marca: TextView =
            itemView.findViewById(R.id.tv_marca_anuncio)

        val categoria: TextView =
            itemView.findViewById(R.id.tv_categoria_anuncio)

        val condicion: TextView =
            itemView.findViewById(R.id.tv_condicion_anuncio)

        val descripcion: TextView =
            itemView.findViewById(R.id.tv_descripcion_anuncio)

        val fecha: TextView =
            itemView.findViewById(R.id.tv_fecha_anuncio)
    }
}
