package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.notifications.NotificationPolicy
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZonedDateTime

/** Confere horário, uma vez por dia e quando o aviso de registro novo pode sair. */
class NotificationPolicyTest {
    /** Antes das 9h agenda hoje. Às 9h ou depois, agenda amanhã. */
    @Test fun schedulesTodayBeforeNineAndTomorrowAfterNine() {
        assertEquals(ZonedDateTime.parse("2026-10-01T09:00:00-03:00[America/Sao_Paulo]"),
            NotificationPolicy.nextDailyTime(ZonedDateTime.parse("2026-10-01T08:00:00-03:00[America/Sao_Paulo]")))
        assertEquals(ZonedDateTime.parse("2026-10-02T09:00:00-03:00[America/Sao_Paulo]"),
            NotificationPolicy.nextDailyTime(ZonedDateTime.parse("2026-10-01T09:00:00-03:00[America/Sao_Paulo]")))
    }

    /** Continua às 9h locais mesmo quando o horário de verão muda o fuso. */
    @Test fun keepsNineOClockAcrossDaylightSavingChange() {
        // Meio-dia de um dia antes da troca de horário de verão.
        val now = ZonedDateTime.parse("2026-03-07T12:00:00-05:00[America/New_York]")
        assertEquals(ZonedDateTime.parse("2026-03-08T09:00:00-04:00[America/New_York]"), NotificationPolicy.nextDailyTime(now))
    }

    /** Permite só um lembrete por dia local e só a partir das 9h. */
    @Test fun permitsOnlyOneDailyNotificationPerLocalDate() {
        // 9h30 de 1º de outubro.
        val now = ZonedDateTime.parse("2026-10-01T09:30:00-03:00[America/Sao_Paulo]")
        assertTrue(NotificationPolicy.canSendDaily(now, null))
        assertTrue(NotificationPolicy.canSendDaily(now, LocalDate.of(2026, 9, 30)))
        assertFalse(NotificationPolicy.canSendDaily(now, now.toLocalDate()))
        assertFalse(NotificationPolicy.canSendDaily(now.minusHours(1), null))
    }

    /** Atrasar o relógio não faz o lembrete de um dia futuro sair de novo. */
    @Test fun movingClockBackDoesNotRepeatDailyNotification() {
        // Hoje, mas o último envio está marcado para amanhã.
        val now = ZonedDateTime.parse("2026-10-01T10:00:00-03:00[America/Sao_Paulo]")
        assertFalse(NotificationPolicy.canSendDaily(now, LocalDate.of(2026, 10, 2)))
    }

    /** Comemora criação, mas não edição nem um segundo aviso do mesmo salvamento. */
    @Test fun congratulatesCreationButNotEditOrDuplicateSaveCallback() {
        assertTrue(NotificationPolicy.shouldCelebrate(null, "new", "old"))
        assertFalse(NotificationPolicy.shouldCelebrate("existing", "existing", null))
        assertFalse(NotificationPolicy.shouldCelebrate(null, "new", "new"))
    }

    /** Usa só o primeiro nome e ignora espaços extras. */
    @Test fun personalizesUsingOnlyFirstNameAndHandlesExtraSpaces() {
        assertEquals("Ana", NotificationPolicy.firstName("  Ana   Maria  "))
        assertEquals("João", NotificationPolicy.firstName("João\nSilva"))
    }

    /** Muda a mensagem entre dias e aceita um código de registro negativo. */
    @Test fun variesMessageAcrossDaysAndHandlesNegativeRecordHashes() {
        assertNotEquals(NotificationPolicy.messageIndex(10, 6), NotificationPolicy.messageIndex(11, 6))
        assertTrue(NotificationPolicy.messageIndex(Int.MIN_VALUE.toLong(), 6) in 0..5)
    }
}
