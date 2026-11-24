package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.util.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Confere se a senha vira sempre o mesmo código e muda quando o texto muda. */
class PasswordHasherTest {
    /** A mesma senha precisa gerar o mesmo código nas duas chamadas. */
    @Test
    fun hash_isStableForSameInput() {
        // Primeiro código da senha.
        val first = PasswordHasher.hash("secret123")
        // Segundo código da mesma senha.
        val second = PasswordHasher.hash("secret123")

        assertEquals(first, second)
    }

    /** Senhas diferentes precisam gerar códigos diferentes. */
    @Test
    fun hash_changesForDifferentInput() {
        // Código da primeira senha.
        val first = PasswordHasher.hash("secret123")
        // Código de outra senha.
        val second = PasswordHasher.hash("secret456")

        assertNotEquals(first, second)
    }
}
