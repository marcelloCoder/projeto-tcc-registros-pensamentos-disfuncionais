package br.com.mcoder.primeiroprojeto.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import br.com.mcoder.primeiroprojeto.MainActivity
import br.com.mcoder.primeiroprojeto.R
import br.com.mcoder.primeiroprojeto.data.AppStorage
import br.com.mcoder.primeiroprojeto.data.AuthRepository
import br.com.mcoder.primeiroprojeto.model.UserAccount
import java.time.LocalDate
import java.time.ZonedDateTime

/** Cria canais, agenda o lembrete das 9h e mostra os avisos na barra do celular. */
class AppNotifications(
    context: Context,
    /** Descobre a conta logada. Nos testes dá para trocar por uma conta falsa. */
    private val currentUser: () -> UserAccount? = {
        AuthRepository(AppStorage(context.applicationContext)).getCurrentUser()
    },
    /** Nome do arquivo onde ficam as datas dos avisos já enviados. */
    preferencesName: String = "mind_check_notifications"
) {
    /** Contexto que vive o tempo do app, não o de uma tela. */
    private val context = context.applicationContext

    /** Serviço do Android que mostra notificações. */
    private val manager = this.context.getSystemService(NotificationManager::class.java)

    /** Serviço do Android que dispara o alarme mesmo com o app fechado. */
    private val alarms = this.context.getSystemService(AlarmManager::class.java)

    /** Preferências com a última data enviada e o último registro comemorado. */
    private val preferences = this.context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)

    /** Verdadeiro depois que o app já pediu permissão de notificação uma vez. */
    var permissionRequested: Boolean
        get() = preferences.getBoolean("permission_requested", false)
        set(value) { preferences.edit().putBoolean("permission_requested", value).apply() }

    /** Cria os dois canais: lembrete diário e incentivo ao salvar. */
    fun createChannels() {
        manager.createNotificationChannels(listOf(
            NotificationChannel(DAILY_CHANNEL, context.getString(R.string.notification_daily_channel), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.notification_daily_description)
            },
            NotificationChannel(SAVED_CHANNEL, context.getString(R.string.notification_saved_channel), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.notification_saved_description)
            }
        ))
    }

    /** Diz se o canal pode aparecer: permissão, avisos ligados e canal não silenciado. */
    fun canNotify(channel: String): Boolean =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            manager.areNotificationsEnabled() && manager.getNotificationChannel(channel)?.importance != NotificationManager.IMPORTANCE_NONE

    /** Marca o próximo alarme das 9h, ou cancela se não houver conta ou permissão. */
    fun scheduleDaily(now: ZonedDateTime = ZonedDateTime.now()) {
        createChannels()
        if (currentUser() == null || !canNotify(DAILY_CHANNEL)) {
            alarms.cancel(dailyIntent())
            return
        }
        // Dia em que o lembrete saiu pela última vez.
        val lastSent = preferences.getString("daily_last_date", null)?.let(LocalDate::parse)
        // Verdadeiro se o alarme de hoje já foi marcado.
        val alreadyScheduledToday = preferences.getString("scheduled_date", null) == now.toLocalDate().toString()
        // Abrir o app ou reiniciar depois das 9h não pode descartar o alarme atrasado de hoje.
        val next = if (alreadyScheduledToday && NotificationPolicy.canSendDaily(now, lastSent)) {
            now.plusSeconds(5)
        } else {
            NotificationPolicy.nextDailyTime(now)
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), dailyIntent())
        preferences.edit().putString("scheduled_date", next.toLocalDate().toString()).apply()
    }

    /** Mostra o lembrete do dia, se ainda não saiu, e agenda o próximo. */
    fun deliverDaily(now: ZonedDateTime = ZonedDateTime.now()) {
        try {
            // Conta logada. Sem conta, não mostra nada.
            val user = currentUser() ?: return
            // Dia do último lembrete enviado.
            val lastSent = preferences.getString("daily_last_date", null)?.let(LocalDate::parse)
            if (!NotificationPolicy.canSendDaily(now, lastSent)) return
            // Textos possíveis do lembrete diário.
            val messages = context.resources.getStringArray(R.array.notification_daily_messages)
            // Texto escolhido para hoje.
            val message = messages[NotificationPolicy.messageIndex(now.toLocalDate().toEpochDay(), messages.size)]
            if (post(DAILY_ID, DAILY_CHANNEL, context.getString(R.string.notification_daily_title, NotificationPolicy.firstName(user.name)), message)) {
                // Grava antes do receptor terminar, para não enviar de novo se o processo reiniciar.
                if (!preferences.edit().putString("daily_last_date", now.toLocalDate().toString()).commit()) {
                    Log.w(TAG, "Could not persist daily notification delivery")
                }
            }
        } finally {
            scheduleDaily(now)
        }
    }

    /** Mostra um incentivo quando um registro novo é salvo. Edição não dispara. */
    fun celebrateRecord(existingRecordId: String?, savedRecordId: String) {
        // Conta logada. Sem conta, não mostra nada.
        val user = currentUser() ?: return
        if (!NotificationPolicy.shouldCelebrate(existingRecordId, savedRecordId, preferences.getString("last_celebrated_id", null))) return
        // Textos possíveis do incentivo ao salvar.
        val messages = context.resources.getStringArray(R.array.notification_saved_messages)
        // Texto escolhido a partir do id do registro.
        val message = messages[NotificationPolicy.messageIndex(savedRecordId.hashCode().toLong(), messages.size)]
        if (post(SAVED_ID, SAVED_CHANNEL, context.getString(R.string.notification_saved_title, NotificationPolicy.firstName(user.name)), message)) {
            preferences.edit().putString("last_celebrated_id", savedRecordId).apply()
        }
    }

    /** Cancela o alarme e tira os avisos da barra ao sair da conta. */
    fun cancelForLogout() {
        alarms.cancel(dailyIntent())
        manager.cancel(DAILY_ID)
        manager.cancel(SAVED_ID)
    }

    /** Monta e envia um aviso. Devolve falso se a permissão foi negada. */
    private fun post(id: Int, channel: String, title: String, message: String): Boolean {
        createChannels()
        if (!canNotify(channel)) return false
        // Toque no aviso abre o diário.
        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_JOURNAL, true)
        }
        // Ação guardada para o Android abrir a tela quando a pessoa tocar.
        val contentIntent = PendingIntent.getActivity(context, id, openApp, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        // Versão sem o texto pessoal, para a tela de bloqueio.
        val publicVersion = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification_heart)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(R.string.notification_private_preview))
            .build()
        // Aviso completo, visível só com o celular desbloqueado.
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification_heart)
            .setColor(ContextCompat.getColor(context, R.color.primary))
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .build()
        return try {
            manager.notify(id, notification)
            true
        } catch (error: SecurityException) {
            Log.w(TAG, "Notification permission was revoked")
            false
        }
    }

    /** Intenção do alarme diário, reutilizada para marcar e cancelar o mesmo alarme. */
    private fun dailyIntent(): PendingIntent = PendingIntent.getBroadcast(
        context, DAILY_ID,
        Intent(context, DailyNotificationReceiver::class.java).setAction(ACTION_DAILY),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    companion object {
        /** Canal do lembrete das 9h. */
        const val DAILY_CHANNEL = "daily_motivation"

        /** Canal do incentivo ao salvar um registro. */
        const val SAVED_CHANNEL = "record_encouragement"

        /** Marca no intent para a tela principal abrir o diário. */
        const val EXTRA_OPEN_JOURNAL = "open_journal_from_notification"

        /** Ação do alarme diário, reconhecida pelo receptor. */
        const val ACTION_DAILY = "br.com.mcoder.primeiroprojeto.DAILY_MOTIVATION"

        /** Número do aviso diário. O mesmo número substitui o aviso anterior. */
        private const val DAILY_ID = 2001

        /** Número do aviso de registro salvo. */
        private const val SAVED_ID = 2002

        /** Nome usado nos registros de erro. */
        private const val TAG = "AppNotifications"
    }
}
