package br.com.mcoder.primeiroprojeto.ui

import android.app.DatePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import br.com.mcoder.primeiroprojeto.R
import br.com.mcoder.primeiroprojeto.data.AppGraph
import br.com.mcoder.primeiroprojeto.databinding.FragmentThoughtSummaryBinding
import br.com.mcoder.primeiroprojeto.databinding.ItemSummaryWeekBinding
import br.com.mcoder.primeiroprojeto.util.ThoughtSummaryEngine
import br.com.mcoder.primeiroprojeto.export.ThoughtPdfExporter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Resumo do período: totais, emoção mais comum, semanas e PDF. */
class ThoughtSummaryFragment : Fragment() {
    /** Ligação com o layout. Fica vazia quando a tela é destruída. */
    private var _binding: FragmentThoughtSummaryBinding? = null

    /** Atalho para o layout. */
    private val binding get() = _binding!!

    /** Primeiro dia do resumo. Começa 29 dias atrás, fechando 30 dias com hoje. */
    private var from = LocalDate.now().minusDays(29)

    /** Último dia do resumo. Começa em hoje. */
    private var to = LocalDate.now()

    /** Formato dia/mês/ano em português. */
    private val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))

    /** Último PDF gerado, para salvar de novo depois de girar a tela. */
    private var lastExportedPdf: File? = null

    /** Abre o seletor de pasta do celular para gravar uma cópia do PDF. */
    private val savePdf = registerForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        // Arquivo gerado que será copiado.
        val file = lastExportedPdf
        if (uri != null && file != null && _binding != null) {
            // Contexto do app, que continua válido se a tela for recriada.
            val context = requireContext().applicationContext
            viewLifecycleOwner.lifecycleScope.launch {
                setExportBusy(true)
                try {
                    withContext(Dispatchers.IO) {
                        // Saída escolhida pela pessoa no seletor de arquivos.
                        val output = checkNotNull(context.contentResolver.openOutputStream(uri))
                        output.use { stream -> file.inputStream().use { it.copyTo(stream) } }
                    }
                    Snackbar.make(binding.root, R.string.pdf_saved, Snackbar.LENGTH_LONG).show()
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    showExportError(error, R.string.pdf_save_error)
                } finally {
                    if (_binding != null) setExportBusy(false)
                }
            }
        }
    }

    /** Infla o layout do resumo. */
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentThoughtSummaryBinding.inflate(inflater, container, false)
        return binding.root
    }

    /** Restaura o período e liga os botões de data e de PDF. */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (savedInstanceState != null) {
            from = LocalDate.ofEpochDay(savedInstanceState.getLong(STATE_FROM, from.toEpochDay()))
            to = LocalDate.ofEpochDay(savedInstanceState.getLong(STATE_TO, to.toEpochDay()))
            lastExportedPdf = ThoughtPdfExporter.restoreFile(requireContext(), savedInstanceState.getString(STATE_PDF))
        }
        binding.buttonDateFrom.setOnClickListener { selectDate(true) }
        binding.buttonDateTo.setOnClickListener { selectDate(false) }
        binding.buttonLast30Days.setOnClickListener {
            to = LocalDate.now()
            from = to.minusDays(29)
            renderSummary()
        }
        binding.buttonExportPdf.setOnClickListener { exportPdf() }
    }

    /** Recalcula o resumo sempre que a tela volta. */
    override fun onResume() {
        super.onResume()
        renderSummary()
    }

    /** Guarda o período e o nome do último PDF. */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(STATE_FROM, from.toEpochDay())
        outState.putLong(STATE_TO, to.toEpochDay())
        outState.putString(STATE_PDF, lastExportedPdf?.name)
    }

    /** Solta o layout para não vazar memória. */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    /** Abre o calendário do início ou do fim e recusa um período invertido. */
    private fun selectDate(start: Boolean) {
        // Data que o calendário deve abrir marcada.
        val selected = if (start) from else to
        DatePickerDialog(requireContext(), { _, year, month, day ->
            if (_binding == null) return@DatePickerDialog
            // Dia escolhido. O mês do calendário começa em zero.
            val date = LocalDate.of(year, month + 1, day)
            if ((start && date.isAfter(to)) || (!start && date.isBefore(from))) {
                Snackbar.make(binding.root, R.string.period_invalid, Snackbar.LENGTH_LONG).show()
            } else {
                if (start) from = date else to = date
                renderSummary()
            }
        }, selected.year, selected.monthValue - 1, selected.dayOfMonth).show()
    }

    /** Gera o PDF em segundo plano e oferece compartilhar ou salvar. */
    private fun exportPdf() {
        // Conta logada. Sem conta, não exporta.
        val user = AppGraph.authRepository.getCurrentUser() ?: return
        // Registros que vão para o PDF.
        val records = AppGraph.thoughtRepository.getThoughtsForCurrentUser()
        if (records.isEmpty()) {
            Snackbar.make(binding.root, R.string.pdf_empty, Snackbar.LENGTH_LONG).show()
            return
        }
        // Contexto do app, seguro para usar fora da tela.
        val context = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            setExportBusy(true)
            try {
                // Arquivo PDF pronto no cache.
                val file = withContext(Dispatchers.IO) {
                    ThoughtPdfExporter.create(context, records, user.name) { ensureActive() }
                }
                lastExportedPdf = file
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.pdf_ready)
                    .setMessage(R.string.pdf_ready_message)
                    .setPositiveButton(R.string.pdf_share) { _, _ -> sharePdf(file) }
                    .setNeutralButton(R.string.pdf_save) { _, _ -> savePdf.launch(file.name) }
                    .setNegativeButton(R.string.close, null)
                    .show()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                showExportError(error, R.string.pdf_error)
            } finally {
                if (_binding != null) setExportBusy(false)
            }
        }
    }

    /** Abre o menu de compartilhar do Android com o PDF. */
    private fun sharePdf(file: File) {
        try {
            startActivity(Intent.createChooser(ThoughtPdfExporter.shareIntent(requireContext(), file),
                getString(R.string.pdf_share)))
        } catch (error: ActivityNotFoundException) {
            showExportError(error, R.string.pdf_share_error)
        } catch (error: Exception) {
            showExportError(error, R.string.pdf_share_error)
        }
    }

    /** Trava o botão e mostra o progresso enquanto o PDF é feito. */
    private fun setExportBusy(busy: Boolean) {
        binding.buttonExportPdf.isEnabled = !busy
        binding.buttonExportPdf.setText(if (busy) R.string.pdf_generating else R.string.pdf_generate)
        binding.progressPdf.isVisible = busy
    }

    /** Mostra um aviso curto e registra só o tipo do erro, sem o conteúdo do diário. */
    private fun showExportError(error: Exception, message: Int) {
        Log.w(TAG, "PDF export failed: ${error.javaClass.simpleName}")
        _binding?.let { Snackbar.make(it.root, message, Snackbar.LENGTH_LONG).show() }
    }

    /** Calcula os números e desenha uma linha para cada semana. */
    private fun renderSummary() {
        // Totais do período escolhido.
        val summary = ThoughtSummaryEngine.summarize(
            AppGraph.thoughtRepository.getThoughtsForCurrentUser(), from, to
        )
        binding.buttonDateFrom.text = getString(R.string.summary_from, from.format(formatter))
        binding.buttonDateTo.text = getString(R.string.summary_to, to.format(formatter))
        binding.textPeriod.text = getString(R.string.summary_period_value, from.format(formatter), to.format(formatter))
        binding.textTotal.text = summary.total.toString()
        binding.textFrequentTitle.setText(
            if (summary.mostFrequentEmotions.size > 1) R.string.summary_tied else R.string.summary_frequent
        )
        binding.textFrequentEmotion.text = summary.mostFrequentEmotions.joinToString(", ")
            .ifEmpty { getString(R.string.summary_no_emotion) }
        binding.textEmotionCount.isVisible = summary.emotionCount > 0
        binding.textEmotionCount.text = resources.getQuantityString(
            R.plurals.summary_occurrences, summary.emotionCount, summary.emotionCount
        )
        binding.textEmpty.isVisible = summary.total == 0
        binding.layoutWeeks.removeAllViews()
        summary.weeks.forEach { week ->
            // Linha de uma semana, criada agora.
            val row = ItemSummaryWeekBinding.inflate(layoutInflater, binding.layoutWeeks, false)
            row.textWeekPeriod.text = getString(
                R.string.summary_period_value, week.from.format(formatter), week.to.format(formatter)
            )
            row.textWeekCount.text = resources.getQuantityString(R.plurals.summary_week_count, week.count, week.count)
            binding.layoutWeeks.addView(row.root)
        }
    }

    companion object {
        /** Nome usado para achar esta tela na pilha. */
        const val TAG = "ThoughtSummaryFragment"

        /** Chave do primeiro dia. */
        private const val STATE_FROM = "summary_from"

        /** Chave do último dia. */
        private const val STATE_TO = "summary_to"

        /** Chave do nome do último PDF. */
        private const val STATE_PDF = "summary_pdf"
    }
}
