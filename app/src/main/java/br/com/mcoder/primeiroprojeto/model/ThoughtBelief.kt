package br.com.mcoder.primeiroprojeto.model

/** Escala de quanto a pessoa acredita no pensamento automático. */
object ThoughtBelief {
    /** Valores aceitos: de 0 (não acredita) a 10 (acredita totalmente). */
    val range = 0..10

    /** Confere se o número está entre 0 e 10. Nulo não vale. */
    fun isValid(value: Int?): Boolean = value != null && value in range
}
