package br.com.mcoder.primeiroprojeto.model

/** Escala da força da emoção no registro. */
object EmotionIntensity {
    /** Valores aceitos: de 0 (bem fraca) a 10 (muito forte). */
    val range = 0..10

    /** Confere se o número está entre 0 e 10. Nulo não vale. */
    fun isValid(value: Int?): Boolean = value != null && value in range
}
