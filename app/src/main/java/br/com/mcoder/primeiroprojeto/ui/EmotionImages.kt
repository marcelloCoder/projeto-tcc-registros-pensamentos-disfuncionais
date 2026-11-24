package br.com.mcoder.primeiroprojeto.ui

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import br.com.mcoder.primeiroprojeto.R
import br.com.mcoder.primeiroprojeto.model.EmotionOption
import br.com.mcoder.primeiroprojeto.model.EmotionSelection

/** Liga cada emoção à imagem correspondente e recorta o rosto para o formulário. */
object EmotionImages {
    /** Carrega a imagem menor e corta só a região do rosto, sem a legenda embutida. */
    fun forPicker(resources: Resources, option: EmotionOption): Bitmap {
        // Imagem reduzida para não gastar memória à toa.
        val bitmap = BitmapFactory.decodeResource(
            resources, forOption(option), BitmapFactory.Options().apply { inSampleSize = 4 }
        )
        // Cor de cada pixel, para achar onde a imagem é opaca.
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        // Cada PNG traz o rosto, um vão transparente e uma legenda.
        // Ignora ruído na borda e usa só a primeira região cheia.
        val minimumRowPixels = (bitmap.width / 20).coerceAtLeast(1)
        // Quantos pixels opacos existem em cada linha.
        val rows = (0 until bitmap.height).map { y ->
            (0 until bitmap.width).count { x -> pixels[y * bitmap.width + x] ushr 24 >= 128 }
        }
        // Primeira linha com desenho de verdade.
        val top = rows.indexOfFirst { it >= minimumRowPixels }
        if (top < 0) return bitmap
        // Primeira linha vazia depois do rosto, ou o fim da imagem.
        val bottom = (top until bitmap.height).firstOrNull { rows[it] < minimumRowPixels }
            ?: bitmap.height
        // Limite esquerdo do rosto. Começa largo e vai fechando.
        var left = bitmap.width
        // Limite direito do rosto. Começa em zero e vai abrindo.
        var right = 0
        for (y in top until bottom) {
            for (x in 0 until bitmap.width) {
                if (pixels[y * bitmap.width + x] ushr 24 >= 128) {
                    left = minOf(left, x)
                    right = maxOf(right, x + 1)
                }
            }
        }
        return Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
    }

    /** Devolve a imagem de um texto de emoção, ou vazio se o texto for desconhecido. */
    @DrawableRes
    fun forLabel(label: String): Int? = EmotionSelection(label).selectedOption?.let(::forOption)

    /** Devolve a imagem de uma emoção da lista fixa. */
    @DrawableRes
    fun forOption(option: EmotionOption): Int = when (option) {
        EmotionOption.JOY -> R.drawable.emoji_alegria
        EmotionOption.ANXIETY -> R.drawable.emoji_ansiedade
        EmotionOption.SADNESS -> R.drawable.emoji_tristeza
        EmotionOption.DISCOURAGEMENT -> R.drawable.emoji_desanimo
        EmotionOption.ANGER -> R.drawable.emoji_raiva
        EmotionOption.FEAR -> R.drawable.emoji_medo
        EmotionOption.SURPRISE -> R.drawable.emoji_surpresa
        EmotionOption.EMBARRASSMENT -> R.drawable.emoji_vergonha
        EmotionOption.SLEEPINESS -> R.drawable.emoji_sono
    }
}
