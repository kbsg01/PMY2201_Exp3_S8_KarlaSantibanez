package com.example.pizzeriaapp.componentes

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.PendingIntentCompat
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.actividades.DetallePedidoActivity
import com.example.pizzeriaapp.actividades.MainActivity
import com.example.pizzeriaapp.datos.modelo.Pedido

// Todas las notificaciones de la app en un solo lugar: canales (Android 8+), textos e íconos.
// El Service y el Broadcast Receiver solo llaman a estas funciones (SRP).
object Notificaciones {
    const val CANAL_PEDIDOS = "seguimiento_pedidos"
    const val CANAL_SERVICIO = "servicio_seguimiento"
    const val CANAL_CONECTIVIDAD = "conectividad"

    const val ID_SERVICIO = 1
    const val ID_WIFI = 2
    private const val BASE_ID_PEDIDO = 1000

    // Cada pedido usa siempre el mismo id: «llegó» reemplaza a «en camino» en vez de sumar otra
    fun idDePedido(numero: Int) = BASE_ID_PEDIDO + numero

    fun crearCanales(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return // antes de Android 8 no existen canales
        val gestor = context.getSystemService(NotificationManager::class.java)
        gestor.createNotificationChannels(
            listOf(
                canal(context, CANAL_PEDIDOS, R.string.canal_pedidos, R.string.canal_pedidos_descripcion, NotificationManager.IMPORTANCE_DEFAULT),
                // Baja importancia: la notificación obligatoria del servicio en primer plano no suena
                canal(context, CANAL_SERVICIO, R.string.canal_servicio, R.string.canal_servicio_descripcion, NotificationManager.IMPORTANCE_LOW),
                canal(context, CANAL_CONECTIVIDAD, R.string.canal_conectividad, R.string.canal_conectividad_descripcion, NotificationManager.IMPORTANCE_DEFAULT)
            )
        )
    }

    // Desde Android 13 publicar notificaciones requiere el permiso POST_NOTIFICATIONS
    fun puedeNotificar(context: Context): Boolean =
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    // Notificación persistente del servicio en primer plano (obligatoria para startForeground)
    fun servicioActivo(context: Context, pedidosEnCamino: Int): Notification =
        NotificationCompat.Builder(context, CANAL_SERVICIO)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(context.getString(R.string.notif_servicio_titulo))
            .setContentText(context.getString(R.string.notif_servicio_texto, pedidosEnCamino))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            // Se muestra de inmediato: Android puede retrasar hasta 10 s la notificación de un
            // servicio en primer plano, y el seguimiento de un pedido debe verse apenas empieza
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(abrir(context, Intent(context, MainActivity::class.java), 0))
            .build()

    fun pedidoEnCamino(context: Context, pedido: Pedido) = publicar(
        context,
        idDePedido(pedido.numero),
        aviso(
            context,
            pedido.numero,
            context.getString(R.string.notif_en_camino_titulo, pedido.numero),
            context.getString(R.string.notif_en_camino_texto, pedido.repartidor ?: "-", pedido.nombreCliente())
        ).setOngoing(true).build()
    )

    fun pedidoEntregado(context: Context, pedido: Pedido) = publicar(
        context,
        idDePedido(pedido.numero),
        aviso(
            context,
            pedido.numero,
            context.getString(R.string.notif_llego_titulo, pedido.numero),
            context.getString(R.string.notif_llego_texto, pedido.nombreCliente())
        ).setAutoCancel(true).build()
    )

    fun wifiConectado(context: Context, pedidosSincronizados: Int) = publicar(
        context,
        ID_WIFI,
        NotificationCompat.Builder(context, CANAL_CONECTIVIDAD)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(context.getString(R.string.notif_wifi_titulo))
            .setContentText(context.getString(R.string.notif_wifi_texto, pedidosSincronizados))
            .setAutoCancel(true)
            .setContentIntent(abrir(context, Intent(context, MainActivity::class.java), 0))
            .build()
    )

    private fun aviso(context: Context, numero: Int, titulo: String, texto: String) =
        NotificationCompat.Builder(context, CANAL_PEDIDOS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            // Al tocarla se abre el detalle del pedido (intent explícito dentro de un PendingIntent)
            .setContentIntent(abrir(context, DetallePedidoActivity.intent(context, numero), numero))

    // PendingIntent inmutable: otra app no puede cambiar el intent que se ejecutará
    private fun abrir(context: Context, intent: Intent, codigo: Int): PendingIntent? =
        PendingIntentCompat.getActivity(context, codigo, intent, PendingIntent.FLAG_UPDATE_CURRENT, false)

    // El permiso se revisa en puedeNotificar(); si no está concedido la notificación se omite
    @SuppressLint("MissingPermission")
    private fun publicar(context: Context, id: Int, notificacion: Notification) {
        if (puedeNotificar(context)) NotificationManagerCompat.from(context).notify(id, notificacion)
    }

    private fun canal(context: Context, id: String, nombre: Int, descripcion: Int, importancia: Int) =
        NotificationChannel(id, context.getString(nombre), importancia).apply {
            this.description = context.getString(descripcion)
        }
}
