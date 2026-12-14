package com.example.ventaencinas.Notificaciones

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.ventaencinas.Chat.ChatActivity
import com.example.ventaencinas.R

object NotificationService {

    private const val NOTIFICATION_CHANNEL_ID =
        "CHAT_KOTLIN_CHANNEL_ID"

    // Mostrar una notificación cuando se recibe un mensaje.
    fun mostrarNotificacion(
        context: Context,
        nombreUsuario: String,
        emisorUid: String
    ) {

        // Comprobar el permiso de notificaciones en Android 13 o superior.
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notificationId = System.currentTimeMillis().toInt()

        val notificationManager =
            context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

        // Crear el canal de notificaciones.
        configurarCanalNotification(notificationManager)

        // Abrir la conversación al seleccionar la notificación.
        val intent = Intent(
            context,
            ChatActivity::class.java
        )

        intent.putExtra("uid", emisorUid)

        intent.addFlags(
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        )

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        // Construir la notificación.
        val contenido = "$nombreUsuario te ha mandado un mensaje"

        val notificationBuilder = NotificationCompat.Builder(
            context,
            NOTIFICATION_CHANNEL_ID
        )
            .setSmallIcon(R.drawable.chat_notification)
            .setContentTitle("Nuevo mensaje")
            .setContentText(contenido)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(contenido)
            )
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(pendingIntent)

        // Mostrar la notificación.
        notificationManager.notify(
            notificationId,
            notificationBuilder.build()
        )
    }

    // Configurar el canal de notificaciones.
    private fun configurarCanalNotification(
        notificationManager: NotificationManager
    ) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val notificationChannel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Chat_Channel",
                NotificationManager.IMPORTANCE_HIGH
            )

            notificationChannel.description =
                "Notificaciones de mensajes del chat"

            notificationChannel.enableVibration(true)

            notificationManager.createNotificationChannel(
                notificationChannel
            )
        }
    }
}




/*
* class NotificationService : FirebaseMessagingService() {
    companion object {
        private const val NOTIFICATION_CHANNEL_ID = "CHAT_KOTLIN_CHANNEL_ID"
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        if (remoteMessage.notification != null) {
            val senderUid = remoteMessage.data["senderUid"]

            showNotification(
                remoteMessage.notification?.title,
                remoteMessage.notification?.body,
                senderUid?: "Desconocido"
            )
        }
    }

    private fun showNotification(title: String?, body: String?, senderUid: String){
        val notificationId = Random().nextInt(3000)
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        configurarCanalNotification(notificationManager)

        val intent = Intent(this, ChatActivity::class.java)
        intent.putExtra("uid",senderUid)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)

        val pendingIntent = PendingIntent.getActivity(this,0,intent,PendingIntent.FLAG_IMMUTABLE)

        val notificationBuilder = NotificationCompat.Builder(this,
            com.example.ventaencinas.Notificaciones.NotificationService.Companion.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.chat_notification)
            .setContentTitle(title ?: "Sin titulo")
            .setContentText(body ?: "Sin contenido")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
    }

    private fun configurarCanalNotification(notificationManager : NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationChannel = NotificationChannel(
                com.example.ventaencinas.Notificaciones.NotificationService.Companion.NOTIFICATION_CHANNEL_ID,
                "Chat_Channel",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationChannel.description = "Show Chat Notification"
            notificationChannel.enableVibration(true)
            notificationManager.createNotificationChannel(notificationChannel)
        }
    }

    // Mostrar una notificación cuando se recibe un mensaje.
    fun mostrarNotificacion(
        context: Context,
        nombreUsuario: String,
        emisorUid: String
    ) {

        // Comprobar el permiso de notificaciones en Android 13 o superior.
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notificationId = System.currentTimeMillis().toInt()

        val notificationManager =
            context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

        // Crear el canal de notificaciones.
        configurarCanalNotification(notificationManager)

        // Abrir la conversación al seleccionar la notificación.
        val intent = Intent(
            context,
            ChatActivity::class.java
        )

        intent.putExtra("uid", emisorUid)

        intent.addFlags(
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        )

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        // Construir la notificación.
        val contenido = "$nombreUsuario te ha mandado un mensaje"

        val notificationBuilder = NotificationCompat.Builder(
            context,
            NOTIFICATION_CHANNEL_ID
        )
            .setSmallIcon(R.drawable.chat_notification)
            .setContentTitle("Nuevo mensaje")
            .setContentText(contenido)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(contenido)
            )
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(pendingIntent)

        // Mostrar la notificación.
        notificationManager.notify(
            notificationId,
            notificationBuilder.build()
        )
    }


}
* */