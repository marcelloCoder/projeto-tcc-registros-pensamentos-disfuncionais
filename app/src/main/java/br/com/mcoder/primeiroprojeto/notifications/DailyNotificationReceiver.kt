package br.com.mcoder.primeiroprojeto.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Recebe o alarme diário e também religa o alarme depois de reiniciar o celular. */
class DailyNotificationReceiver : BroadcastReceiver() {
    /** Decide se mostra o lembrete ou só reagenda, conforme a ação recebida. */
    override fun onReceive(context: Context, intent: Intent) {
        // Acesso aos canais e ao alarme, criado com o contexto do aviso.
        val notifications = AppNotifications(context)
        when (intent.action) {
            AppNotifications.ACTION_DAILY -> notifications.deliverDaily()
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> notifications.scheduleDaily()
        }
    }
}
