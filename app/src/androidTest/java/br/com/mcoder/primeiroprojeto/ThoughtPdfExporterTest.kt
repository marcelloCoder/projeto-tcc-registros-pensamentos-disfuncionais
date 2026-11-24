package br.com.mcoder.primeiroprojeto

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.mcoder.primeiroprojeto.export.ThoughtPdfExporter
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import java.io.File
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Usa só registros fictícios. Não mexe em contas, sessão nem no diário da pessoa. */
@RunWith(AndroidJUnit4::class)
class ThoughtPdfExporterTest {
    /** Contexto do app no aparelho. */
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    /** Monta um registro de exemplo. Os pares caem no mesmo dia. */
    private fun record(index: Int) = ThoughtRecord(
        "pdf-fixture-$index", "pdf-fixture", "[Exemplo] Recebi uma tarefa nova no trabalho.",
        "Talvez eu não consiga concluir a tarefa no prazo.", "Ansiedade",
        Instant.parse("2026-10-04T12:00:00Z").toEpochMilli() - (index / 2) * 86_400_000L,
        0, 0, 7, "Tensão nos ombros e respiração curta.", 8
    )

    /** Gera páginas A4 legíveis e um endereço que outro app pode abrir. */
    @Test fun generatesReadableA4PagesAndShareableContentUri() {
        // Vinte e um registros de exemplo.
        val records = (0 until 21).map(::record)
        // PDF gerado no cache.
        val file = ThoughtPdfExporter.create(context, records, "Pessoa de exemplo")
        assertTrue(file.length() > 0)
        assertEquals(file, ThoughtPdfExporter.restoreFile(context, file.name))
        assertNull(ThoughtPdfExporter.restoreFile(context, "../account-data.pdf"))
        // Pedido de compartilhamento.
        val intent = ThoughtPdfExporter.shareIntent(context, file)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("application/pdf", intent.type)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        // Endereço seguro do arquivo.
        val uri = intent.clipData!!.getItemAt(0).uri
        assertEquals("content", uri.scheme)
        context.contentResolver.openFileDescriptor(uri, "r")!!.use { descriptor ->
            // Leitor das páginas do PDF.
            val renderer = PdfRenderer(descriptor)
            try {
                assertTrue(renderer.pageCount >= 3)
                renderPages(renderer, "pdf-standard")
            } finally {
                renderer.close()
            }
        }
        file.copyTo(File(context.getExternalFilesDir(null), "pdf-standard.pdf"), overwrite = true)
    }

    /** Campo muito longo continua nas páginas seguintes, e valor antigo vazio não quebra o PDF. */
    @Test fun longFieldsAndMissingLegacyValuesContinueAcrossPages() {
        // Texto longo, com uma linha por trecho.
        val longText = (1..240).joinToString("\n") { "Trecho $it: situação, atenção e pensamentos com acentuação." }
        // Registro com pensamento enorme e campos opcionais vazios.
        val record = record(0).copy(automaticThinking = longText + "\nFIM DO PENSAMENTO LONGO",
            distressingSensation = "", emotionIntensity = null, thoughtBelief = null)
        // PDF desse registro.
        val file = ThoughtPdfExporter.create(context, listOf(record), "Pessoa de exemplo")
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            // Leitor das páginas do PDF.
            val renderer = PdfRenderer(descriptor)
            try {
                assertTrue(renderer.pageCount >= 4)
                renderPages(renderer, "pdf-long")
            } finally {
                renderer.close()
            }
        }
        file.copyTo(File(context.getExternalFilesDir(null), "pdf-long.pdf"), overwrite = true)
    }

    /** Exportar uma lista vazia deve falhar. */
    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptyExports() {
        ThoughtPdfExporter.create(context, emptyList(), "Pessoa de exemplo")
    }

    /** Desenha cada página em uma imagem PNG para conferir tamanho A4. */
    private fun renderPages(renderer: PdfRenderer, prefix: String) {
        for (index in 0 until renderer.pageCount) {
            // Página atual do PDF.
            val page = renderer.openPage(index)
            try {
                assertEquals(595, page.width)
                assertEquals(842, page.height)
                // Imagem em branco onde a página será desenhada.
                val bitmap = Bitmap.createBitmap(1190, 1684, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                File(context.getExternalFilesDir(null), "$prefix-${index + 1}.png").outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                bitmap.recycle()
            } finally {
                page.close()
            }
        }
    }
}
