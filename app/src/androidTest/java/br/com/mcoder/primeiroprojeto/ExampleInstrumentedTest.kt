package br.com.mcoder.primeiroprojeto

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Teste de exemplo que roda em um celular ou emulador. */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    /** Confere se o teste está apontando para este app. */
    @Test
    fun useAppContext() {
        // Contexto do app que está sendo testado.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("br.com.mcoder.primeiroprojeto", appContext.packageName)
    }
}
