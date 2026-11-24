package br.com.mcoder.primeiroprojeto.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Formata data e hora do jeito usado no Brasil. */
object DateTimeFormatterUtil {
    /** Idioma e formato brasileiros. */
    private val locale = Locale.forLanguageTag("pt-BR")

    /** Transforma milissegundos em dia, mês e ano, como 24/11/2026. */
    fun formatDate(timestamp: Long): String {
        return SimpleDateFormat("dd/MM/yyyy", locale).format(Date(timestamp))
    }

    /** Transforma milissegundos em hora e minuto, como 18:30. */
    fun formatTime(timestamp: Long): String {
        return SimpleDateFormat("HH:mm", locale).format(Date(timestamp))
    }

    /** Junta data e hora, como 24/11/2026, 18:30. */
    fun formatFullDateTime(timestamp: Long): String {
        return SimpleDateFormat("dd/MM/yyyy, HH:mm", locale).format(Date(timestamp))
    }
}
