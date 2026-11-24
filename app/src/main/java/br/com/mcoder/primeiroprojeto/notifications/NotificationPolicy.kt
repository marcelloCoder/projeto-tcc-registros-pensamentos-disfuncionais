package br.com.mcoder.primeiroprojeto.notifications

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** Regras dos avisos, sem depender do Android. Assim os testes não precisam de celular. */
object NotificationPolicy {
    /** Hora do lembrete diário: 9 da manhã. */
    val dailyTime: LocalTime = LocalTime.of(9, 0)

    /** Próximo horário das 9h. Se já passou hoje, devolve amanhã. */
    fun nextDailyTime(now: ZonedDateTime): ZonedDateTime {
        // Hoje às 9h, no mesmo fuso de [now].
        val today = now.toLocalDate().atTime(dailyTime).atZone(now.zone)
        return if (today.isAfter(now)) today else today.plusDays(1)
    }

    /** Diz se o lembrete de hoje ainda pode sair. Só depois das 9h e uma vez por dia. */
    fun canSendDaily(now: ZonedDateTime, lastSentDate: LocalDate?): Boolean =
        !now.toLocalTime().isBefore(dailyTime) &&
            (lastSentDate == null || now.toLocalDate().isAfter(lastSentDate))

    /** O aviso de registro salvo só sai em registro novo que ainda não foi comemorado. */
    fun shouldCelebrate(existingRecordId: String?, savedRecordId: String, lastCelebratedId: String?): Boolean =
        existingRecordId == null && savedRecordId != lastCelebratedId

    /** Primeiro nome, com no máximo 40 letras, para caber no aviso. */
    fun firstName(name: String): String = name.trim().split(Regex("\\s+")).first().take(40)

    /** Escolhe uma mensagem da lista de forma estável, a partir de um número. */
    fun messageIndex(seed: Long, count: Int): Int = Math.floorMod(seed, count.toLong()).toInt()
}
