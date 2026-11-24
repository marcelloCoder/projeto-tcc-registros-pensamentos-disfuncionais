package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.ui.BottomNavigationSelectionGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Confere se a barra inferior ignora o toque automático e volta a ouvir depois. */
class BottomNavigationSelectionGuardTest {
    /** Durante a troca feita pelo código, a seleção não deve ser tratada de novo. */
    @Test
    fun blocksSelectionHandlingDuringProgrammaticUpdate() {
        // Guarda que controla a troca automática.
        val guard = BottomNavigationSelectionGuard()

        assertTrue(guard.shouldHandleSelection())

        guard.runProgrammaticUpdate {
            assertFalse(guard.shouldHandleSelection())
        }

        assertTrue(guard.shouldHandleSelection())
    }
}
