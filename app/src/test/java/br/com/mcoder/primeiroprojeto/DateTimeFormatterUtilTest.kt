package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.util.DateTimeFormatterUtil
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

/** Confere data e hora no formato brasileiro, mesmo com o celular em outro idioma. */
class DateTimeFormatterUtilTest {
    /** Formata dia/mês/ano e hora de 24 horas com o idioma do aparelho em inglês. */
    @Test
    fun formatsBrazilianDateAnd24HourTime_evenWithEnglishDeviceLocale() {
        // Idioma que estava ativo antes do teste, para devolver depois.
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            // 23 de setembro de 2026, 17:05.
            val timestamp = Calendar.getInstance().apply {
                clear()
                set(2026, Calendar.SEPTEMBER, 23, 17, 5, 42)
            }.timeInMillis

            assertEquals("23/09/2026", DateTimeFormatterUtil.formatDate(timestamp))
            assertEquals("17:05", DateTimeFormatterUtil.formatTime(timestamp))
            assertEquals("23/09/2026, 17:05", DateTimeFormatterUtil.formatFullDateTime(timestamp))
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    /** Usa o fuso do aparelho e acompanha uma troca de fuso com o app aberto. */
    @Test
    fun usesDeviceTimeZoneIncludingChangesWhileAppIsOpen() {
        // Fuso que estava ativo antes do teste, para devolver depois.
        val previousTimeZone = TimeZone.getDefault()
        // 24 de setembro de 2026, 01:05 no horário UTC.
        val timestamp = Instant.parse("2026-09-24T01:05:42Z").toEpochMilli()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))
            assertEquals("23/09/2026, 22:05", DateTimeFormatterUtil.formatFullDateTime(timestamp))
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            assertEquals("24/09/2026, 01:05", DateTimeFormatterUtil.formatFullDateTime(timestamp))
        } finally {
            TimeZone.setDefault(previousTimeZone)
        }
    }
}
