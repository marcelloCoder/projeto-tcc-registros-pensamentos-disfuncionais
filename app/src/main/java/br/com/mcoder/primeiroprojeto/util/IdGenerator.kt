package br.com.mcoder.primeiroprojeto.util

import java.util.UUID

/** Cria identificadores únicos para contas e registros. */
object IdGenerator {
    /** Junta um prefixo com um código aleatório, como "user-..." ou "thought-...". */
    fun next(prefix: String): String = "$prefix-${UUID.randomUUID()}"
}
