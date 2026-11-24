package br.com.mcoder.primeiroprojeto.util

/** Troca frases motivacionais no tempo, sem depender do Android nem da internet. */
class MotivationPhrases {
    /** Frases que ainda vão aparecer, na ordem. */
    private val pending = ArrayDeque<String>()

    /** Frase que está na tela agora. Vazio no começo. */
    var current: String? = null
        private set

    /** Relógio em que a próxima troca pode acontecer. */
    private var nextUpdateAt = 0L

    /** Verdadeiro quando a fila de frases acabou e precisa pedir mais. */
    val needsRefill: Boolean get() = pending.isEmpty()

    /** Quantos milissegundos faltam para poder trocar a frase. Nunca fica negativo. */
    fun waitMillis(now: Long): Long = (nextUpdateAt - now).coerceAtLeast(0L)

    /** Coloca frases novas na fila. Recusa lista vazia ou só com texto inútil. */
    fun refill(phrases: List<String>) {
        // Frases com texto, curtas, diferentes da atual e sem repetição.
        val valid = phrases.filter { it.isNotBlank() && it.length <= MAX_LENGTH && it != current }
            .distinct().take(BATCH_SIZE)
        require(valid.isNotEmpty()) { "No usable motivational phrases" }
        pending.addAll(valid)
    }

    /** Mostra a próxima frase e marca a hora da troca seguinte. Só funciona quando já deu o tempo. */
    fun advance(now: Long): String {
        check(waitMillis(now) == 0L) { "Phrase is not due yet" }
        // Primeira frase da fila.
        val phrase = pending.removeFirst()
        current = phrase
        nextUpdateAt = now + INTERVAL_MILLIS
        return phrase
    }

    /** Adia a próxima tentativa quando a busca de frases falha. */
    fun retryLater(now: Long) {
        nextUpdateAt = now + INTERVAL_MILLIS
    }

    companion object {
        /** Espera entre uma frase e outra: 60 segundos. */
        const val INTERVAL_MILLIS = 60_000L

        /** Tamanho máximo de uma frase, em caracteres. */
        const val MAX_LENGTH = 160

        /** Quantas frases guardar de cada resposta. */
        const val BATCH_SIZE = 20

        /** Reconhece marcador de lista no começo da linha, como "- " ou "1. ". */
        private val listPrefix = Regex("^\\s*(?:[-*•]|\\d+[.)])\\s*")

        /** Separa a resposta da IA em frases limpas, uma por linha. */
        fun parse(response: String): List<String> = response.lineSequence()
            .map { it.replace(listPrefix, "").trim().trim('"', '“', '”') }
            .filter { it.isNotBlank() && it.length <= MAX_LENGTH }
            .distinct().take(BATCH_SIZE).toList()
    }
}
