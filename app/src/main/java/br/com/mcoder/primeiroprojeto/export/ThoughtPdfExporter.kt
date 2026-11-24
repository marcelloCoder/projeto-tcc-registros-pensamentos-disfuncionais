package br.com.mcoder.primeiroprojeto.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import br.com.mcoder.primeiroprojeto.R
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import br.com.mcoder.primeiroprojeto.util.DateTimeFormatterUtil
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Gera o PDF do diário, guarda no cache e prepara o compartilhamento. */
object ThoughtPdfExporter {
    /** Pasta dentro do cache onde os PDFs ficam até serem compartilhados. */
    private const val EXPORT_DIRECTORY = "pdf_exports"

    /** Monta um arquivo PDF com os registros. Apaga o arquivo se a geração falhar. */
    fun create(context: Context, records: List<ThoughtRecord>, accountName: String,
               checkCancelled: () -> Unit = {}): File {
        require(records.isNotEmpty()) { "No records to export" }
        // Pasta do cache. É criada se ainda não existir.
        val directory = File(context.cacheDir, EXPORT_DIRECTORY)
        check(directory.isDirectory || directory.mkdirs()) { "Could not create export directory" }
        // Data e hora no nome do arquivo, para não sobrescrever um PDF anterior.
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS"))
        // Arquivo PDF que será escrito.
        val file = File(directory, "mind-check-registros-$timestamp.pdf")
        try {
            // Documento PDF ainda vazio.
            val document = PdfDocument()
            try {
                // Quem desenha título, dias e campos nas páginas.
                val writer = ReportWriter(context, document, checkCancelled)
                try {
                    writer.start()
                    writer.text(context.getString(R.string.pdf_report_title), writer.title, 12f)
                    writer.text(accountName, writer.body, 5f)
                    writer.text(context.getString(R.string.pdf_generated_at,
                        DateTimeFormatterUtil.formatFullDateTime(System.currentTimeMillis())), writer.muted, 5f)
                    writer.text(context.resources.getQuantityString(R.plurals.pdf_record_count,
                        records.size, records.size), writer.body, 20f)
                    // Número do registro dentro do PDF, começando em zero.
                    var number = 0
                    ThoughtPdfReport.groupByDate(records).forEach { day ->
                        checkCancelled()
                        writer.contextLine = day.date.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                        // Título do primeiro registro do dia, usado para medir o espaço.
                        val firstTitle = context.getString(R.string.pdf_record_heading, number + 1,
                            DateTimeFormatterUtil.formatTime(day.records.first().dateTimeMillis))
                        writer.ensureSpace(36f + writer.recordSpace(firstTitle, fields(day.records.first())))
                        writer.dateHeading(writer.contextLine)
                        day.records.forEach { record ->
                            checkCancelled()
                            number++
                            // Título "Registro N · hora".
                            val recordTitle = context.getString(R.string.pdf_record_heading, number,
                                DateTimeFormatterUtil.formatTime(record.dateTimeMillis))
                            writer.contextLine = "${writer.dayLabel} | $recordTitle"
                            // Pares de rótulo e texto deste registro.
                            val recordFields = fields(record)
                            writer.ensureSpace(writer.recordSpace(recordTitle, recordFields))
                            writer.text(recordTitle, writer.heading, 10f)
                            recordFields.forEach { (label, value) -> writer.field(label, value) }
                            writer.separator()
                        }
                    }
                } finally {
                    writer.finish()
                }
                checkCancelled()
                file.outputStream().use(document::writeTo)
            } finally {
                document.close()
            }
            return file
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    /** Campos do registro na ordem em que aparecem no PDF. */
    private fun fields(record: ThoughtRecord) = listOf(
        R.string.pdf_situation to record.situation,
        R.string.pdf_sensation to record.distressingSensation,
        R.string.automatic_thinking to record.automaticThinking,
        R.string.pdf_belief to record.thoughtBelief?.let { "$it/10" }.orEmpty(),
        R.string.emotional to record.emotional,
        R.string.pdf_intensity to record.emotionIntensity?.let { "$it/10" }.orEmpty()
    )

    /** Intent para outro app abrir ou enviar o PDF. */
    fun shareIntent(context: Context, file: File): Intent {
        // Endereço seguro do arquivo, liberado pelo FileProvider.
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.pdfprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, context.getString(R.string.pdf_report_title), uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /** Recupera um PDF do cache pelo nome. Recusa caminho ou extensão estranha. */
    fun restoreFile(context: Context, name: String?): File? {
        if (name == null || name != File(name).name || !name.endsWith(".pdf")) return null
        return File(File(context.cacheDir, EXPORT_DIRECTORY), name).takeIf { it.isFile }
    }

    /** Desenha o texto nas páginas A4 e abre página nova quando o espaço acaba. */
    private class ReportWriter(
        /** Contexto para ler os textos do app. */
        val context: Context,
        /** Documento que recebe as páginas. */
        val document: PdfDocument,
        /** Chamado com frequência para parar se a pessoa cancelou. */
        val checkCancelled: () -> Unit
    ) {
        /** Pintura do texto normal. */
        val body = paint(11f, Color.rgb(22, 32, 51))

        /** Pintura do texto discreto, como data de geração e número da página. */
        val muted = paint(9f, Color.rgb(90, 103, 120))

        /** Pintura dos títulos de cada registro. */
        val heading = paint(12f, Color.rgb(22, 32, 51), true)

        /** Pintura do título grande do relatório. */
        val title = paint(24f, Color.rgb(22, 32, 51), true)

        /** Pintura do cabeçalho do dia. */
        private val datePaint = paint(14f, Color.rgb(160, 45, 45), true)

        /** Pintura dos rótulos dos campos. */
        private val labelPaint = paint(9f, Color.rgb(90, 103, 120), true)

        /** Linha cinza que separa blocos. */
        private val rulePaint = Paint().apply { color = Color.rgb(220, 228, 237); strokeWidth = 1f }

        /** Página que está sendo desenhada. Vazio entre uma página e outra. */
        private var page: PdfDocument.Page? = null

        /** Número da página atual, começando em zero até a primeira ser aberta. */
        private var pageNumber = 0

        /** Distância do topo até o próximo texto. */
        private var y = 0f

        /** Texto curto do dia e do registro, repetido no topo das páginas seguintes. */
        var contextLine = ""

        /** Data do bloco atual, usada no topo quando o registro continua na outra página. */
        var dayLabel = ""
            private set

        /** Fecha a página anterior, se houver, e abre uma nova. */
        fun start() {
            checkCancelled()
            finish()
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, pageNumber).create())
            y = 36f
            text(context.getString(R.string.app_name), labelPaint, 4f)
            if (contextLine.isNotEmpty()) text(contextLine, muted, 8f)
            page!!.canvas.drawLine(LEFT, y, RIGHT, y, rulePaint)
            y += 16f
        }

        /** Escreve o rodapé e fecha a página aberta. */
        fun finish() {
            page?.let { current ->
                current.canvas.drawLine(LEFT, 799f, RIGHT, 799f, rulePaint)
                current.canvas.drawText(context.getString(R.string.pdf_page_number, pageNumber),
                    LEFT, 817f, muted)
                document.finishPage(current)
            }
            page = null
        }

        /** Abre outra página se o bloco não cabe no espaço que resta. */
        fun ensureSpace(height: Float) {
            if (y + height > BOTTOM) start()
        }

        /**
         * Altura estimada de um registro.
         * Registros comuns ficam na mesma página. Campo muito longo pode continuar na seguinte.
         */
        fun recordSpace(recordTitle: String, fields: List<Pair<Int, String>>): Float {
            // Altura do título mais a soma dos campos.
            val height = layout(recordTitle, heading).height + 28f + fields.sumOf { (label, value) ->
                (layout(context.getString(label), labelPaint).height + 4 +
                    layout(value.ifBlank { context.getString(R.string.pdf_not_provided) }, body).height + 11).toDouble()
            }.toFloat()
            return if (height <= BOTTOM - 120f) height else 64f
        }

        /** Escreve o dia e guarda o texto para o topo das próximas páginas. */
        fun dateHeading(date: String) {
            dayLabel = date
            text(context.getString(R.string.pdf_date_heading, date), datePaint, 12f)
        }

        /** Escreve o nome do campo e o valor. Valor vazio vira "não informado". */
        fun field(label: Int, value: String) {
            ensureSpace(46f)
            // Contexto do registro, restaurado depois do rótulo.
            val recordContext = contextLine
            // Nome do campo, vindo dos textos do app.
            val labelText = context.getString(label)
            text(labelText, labelPaint, 4f)
            contextLine = "$recordContext | $labelText"
            text(value.ifBlank { context.getString(R.string.pdf_not_provided) }, body, 11f)
            contextLine = recordContext
        }

        /** Desenha uma linha entre registros, se ainda couber na página. */
        fun separator() {
            if (y + 16f <= BOTTOM) {
                page!!.canvas.drawLine(LEFT, y, RIGHT, y, rulePaint)
                y += 18f
            }
        }

        /** Quebra o texto em linhas e continua na página seguinte se precisar. */
        fun text(value: String, paint: TextPaint, spaceAfter: Float) {
            // Texto já quebrado na largura da página.
            val layout = layout(value, paint)
            // Primeira linha ainda não desenhada.
            var firstLine = 0
            while (firstLine < layout.lineCount) {
                checkCancelled()
                // Distância do topo do bloco até esta linha.
                val top = layout.getLineTop(firstLine)
                // Altura só da primeira linha deste pedaço.
                val firstHeight = layout.getLineBottom(firstLine) - top
                ensureSpace(firstHeight.toFloat())
                // Linha seguinte à última que ainda cabe nesta página.
                var endLine = firstLine + 1
                while (endLine < layout.lineCount &&
                    layout.getLineBottom(endLine) - top <= BOTTOM - y) endLine++
                // Pedaço de texto que cabe nesta página.
                val chunk = value.substring(layout.getLineStart(firstLine), layout.getLineEnd(endLine - 1))
                    .trimEnd('\n', '\r')
                // Quebra só desse pedaço, para desenhar alinhado.
                val pageLayout = layout(chunk, paint)
                // Altura do pedaço desenhado.
                val height = pageLayout.height.toFloat()
                page!!.canvas.apply {
                    save()
                    clipRect(LEFT, y, RIGHT, y + height)
                    translate(LEFT, y)
                    pageLayout.draw(this)
                    restore()
                }
                y += height
                firstLine = endLine
                if (firstLine < layout.lineCount) start()
            }
            y += spaceAfter
        }

        /** Quebra um texto na largura útil da página. */
        private fun layout(value: String, paint: TextPaint): StaticLayout =
            StaticLayout.Builder.obtain(value, 0, value.length, paint, (RIGHT - LEFT).toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false)
                .setLineSpacing(3f, 1f).build()

        /** Cria uma pintura de texto com tamanho, cor e negrito opcional. */
        private fun paint(size: Float, colorValue: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            color = colorValue
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

        companion object {
            /** Largura da página A4 em pontos. */
            const val WIDTH = 595

            /** Altura da página A4 em pontos. */
            const val HEIGHT = 842

            /** Margem esquerda do texto. */
            const val LEFT = 40f

            /** Limite direito do texto. */
            const val RIGHT = 555f

            /** Limite inferior antes do rodapé. */
            const val BOTTOM = 782f
        }
    }
}
