package br.com.mcoder.primeiroprojeto.util

/** Conferências simples dos campos digitados. */
object InputValidators {
    /** Modelo de e-mail: texto, arroba, domínio e um ponto final. */
    private val emailRegex =
        Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    /** Diz se o texto parece um e-mail. */
    fun isValidEmail(email: String): Boolean = emailRegex.matches(email)
}
