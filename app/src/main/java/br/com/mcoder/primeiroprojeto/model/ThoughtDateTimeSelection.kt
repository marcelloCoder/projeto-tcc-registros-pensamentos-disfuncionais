package br.com.mcoder.primeiroprojeto.model

/**
 * Guarda a data e a hora do registro.
 * Enquanto a pessoa não escolhe, usa o relógio de agora.
 * Depois da escolha, a hora fica fixa.
 */
class ThoughtDateTimeSelection(
    /** Hora já escolhida ao abrir um registro antigo. Vazio em um registro novo. */
    fixedTimeMillis: Long? = null,
    /** Função que lê o relógio. Nos testes dá para trocar por um relógio falso. */
    private val now: () -> Long = System::currentTimeMillis
) {
    /** Hora fixada pela pessoa. Vazio significa "usar o agora". */
    var fixedTimeMillis: Long? = fixedTimeMillis
        private set

    /** Devolve a hora fixa ou, se ainda não houver, a hora atual. */
    fun currentTimeMillis(): Long = fixedTimeMillis ?: now()

    /** Grava a data e a hora escolhidas no calendário. */
    fun select(timestamp: Long) {
        fixedTimeMillis = timestamp
    }
}
