package br.com.mcoder.primeiroprojeto.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import androidx.core.view.isVisible
import br.com.mcoder.primeiroprojeto.R
import br.com.mcoder.primeiroprojeto.databinding.ItemThoughtBinding
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import br.com.mcoder.primeiroprojeto.util.DateTimeFormatterUtil

/** Desenha cada card da lista de registros. */
class ThoughtListAdapter(
    context: Context,
    /** Chamado quando a pessoa toca nos três pontinhos do card. */
    private val onMenuClick: (View, ThoughtRecord) -> Unit
) : BaseAdapter() {
    /** Cria as views dos cards. */
    private val inflater = LayoutInflater.from(context)

    /** Registros que estão na tela agora. */
    private val items = mutableListOf<ThoughtRecord>()

    /** Imagens já carregadas, para não decodificar o mesmo emoji de novo. */
    private val emotionBitmaps = mutableMapOf<Int, Bitmap>()

    /** Quantidade de cards. */
    override fun getCount(): Int = items.size

    /** Registro na posição pedida. */
    override fun getItem(position: Int): ThoughtRecord = items[position]

    /** Identificador estável do card, a partir do id do registro. */
    override fun getItemId(position: Int): Long = items[position].id.hashCode().toLong()

    /** Preenche um card novo ou reaproveita um que saiu da tela. */
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        // Ligação com o layout do card, nova ou reaproveitada.
        val binding = if (convertView == null) {
            ItemThoughtBinding.inflate(inflater, parent, false).also { inflated ->
                inflated.root.tag = inflated
            }
        } else {
            convertView.tag as ItemThoughtBinding
        }

        // Registro desta linha.
        val item = getItem(position)
        binding.textDateTime.text = DateTimeFormatterUtil.formatFullDateTime(item.dateTimeMillis)
        binding.textSituation.text = item.situation
        binding.textAutomaticThinking.text = item.automaticThinking
        binding.textIntensity.text = item.emotionIntensity?.let {
            parent.context.getString(R.string.emotion_intensity_value, it)
        } ?: parent.context.getString(R.string.emotion_intensity_missing)
        binding.imageEmotion.contentDescription = item.emotional
        // Imagem da emoção, ou vazio se o texto não for conhecido.
        val emojiResource = EmotionImages.forLabel(item.emotional)
        binding.imageEmotion.isVisible = emojiResource != null
        if (emojiResource != null) {
            // Bitmap já guardado ou carregado agora, em tamanho menor.
            val bitmap = emotionBitmaps.getOrPut(emojiResource) {
                BitmapFactory.decodeResource(
                    parent.resources,
                    emojiResource,
                    BitmapFactory.Options().apply { inSampleSize = 4 }
                )
            }
            binding.imageEmotion.setImageBitmap(bitmap)
        } else {
            // Card reaproveitado não pode mostrar o emoji do registro anterior.
            binding.imageEmotion.setImageDrawable(null)
        }
        binding.buttonMore.setOnClickListener { view ->
            onMenuClick(view, item)
        }

        return binding.root
    }

    /** Troca a lista inteira e pede para a tela redesenhar. */
    fun submitList(newItems: List<ThoughtRecord>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }
}
