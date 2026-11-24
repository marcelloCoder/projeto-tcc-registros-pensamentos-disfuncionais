package br.com.mcoder.primeiroprojeto.util

import java.security.MessageDigest

/** Transforma a senha em um código fixo, para não guardar o texto original. */
object PasswordHasher {
    /** Devolve a senha em SHA-256, escrita com letras e números. */
    fun hash(value: String): String {
        // Bytes do código SHA-256 da senha.
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }
}
