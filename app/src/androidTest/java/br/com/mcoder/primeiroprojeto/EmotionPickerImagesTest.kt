package br.com.mcoder.primeiroprojeto

import android.graphics.Bitmap
import android.graphics.Rect
import android.widget.GridLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.mcoder.primeiroprojeto.model.EmotionOption
import br.com.mcoder.primeiroprojeto.ui.EmotionImages
import br.com.mcoder.primeiroprojeto.databinding.ItemEmotionBinding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Confere no celular se as imagens das emoções ficam iguais e sem a legenda embutida. */
@RunWith(AndroidJUnit4::class)
class EmotionPickerImagesTest {
    /** A grade mostra imagens do mesmo tamanho e deixa só a emoção tocada marcada. */
    @Test
    fun pickerDisplaysEqualImagesAndKeepsOnlyTheChosenEmotionSelected() {
        // Ferramentas do teste no aparelho.
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.onCreateThoughtRequested()
                activity.supportFragmentManager.executePendingTransactions()
            }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                // Grade de emoções do formulário.
                val grid = activity.findViewById<GridLayout>(R.id.emotionGrid)
                // Um card para cada filho da grade.
                val cards = (0 until grid.childCount).map { ItemEmotionBinding.bind(grid.getChildAt(it)) }
                assertEquals(EmotionOption.entries.size, cards.size)
                assertEquals(1, cards.map { it.imageEmotion.width to it.imageEmotion.height }.toSet().size)
                cards.forEachIndexed { index, card ->
                    assertEquals(card.imageEmotion.width, card.imageEmotion.height)
                    assertTrue(card.imageEmotion.width > 0)
                    assertEquals(EmotionOption.entries[index].label, card.textEmotionLabel.text.toString())
                    card.root.performClick()
                    cards.forEach { assertEquals(it === card, it.root.isChecked) }
                }
                grid.requestRectangleOnScreen(Rect(0, 0, grid.width, grid.height), true)
            }
            instrumentation.waitForIdleSync()
            // Arquivo da captura da grade, para olhar a imagem depois.
            val preview = File(instrumentation.targetContext.getExternalFilesDir(null), "emoji-picker-preview.png")
            preview.outputStream().use { output ->
                instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, output)
            }
        }
    }

    /** As imagens recortadas preenchem o card, sem margem grande nem legenda. */
    @Test
    fun allSuppliedImagesFillThePickerWithoutMarginsOrEmbeddedCaptions() {
        // Recursos do app, de onde as imagens saem.
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        EmotionOption.entries.forEach { option ->
            // Rosto recortado desta emoção.
            val bitmap = EmotionImages.forPicker(resources, option)
            // Cor de cada pixel.
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            // Parte da imagem que é opaca.
            val opaqueFraction = pixels.count { it ushr 24 >= 128 }.toFloat() / pixels.size
            assertTrue("${option.label}: face should fill its image", opaqueFraction > 0.85f)
            // Largura dividida pela altura. Perto de 1 significa quase quadrado.
            val aspectRatio = bitmap.width.toFloat() / bitmap.height
            assertTrue("${option.label}: preserve face proportions", aspectRatio in 0.9f..1.1f)
        }
    }
}
