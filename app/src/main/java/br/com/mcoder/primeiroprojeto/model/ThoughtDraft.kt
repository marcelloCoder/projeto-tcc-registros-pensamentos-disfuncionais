package br.com.mcoder.primeiroprojeto.model

/** Dados do formulário antes de virar um registro salvo. */
data class ThoughtDraft(
    /** Identificador do registro em edição. Vazio quando é um registro novo. */
    val id: String? = null,
    /** O que estava acontecendo quando o pensamento surgiu. */
    val situation: String,
    /** Pensamento automático que passou pela cabeça. */
    val automaticThinking: String,
    /** Nome da emoção escolhida. */
    val emotional: String,
    /** Data e hora do momento vivido, em milissegundos. */
    val dateTimeMillis: Long,
    /** Força da emoção de 0 a 10. */
    val emotionIntensity: Int? = null,
    /** Sensação física incômoda. Pode ficar em branco. */
    val distressingSensation: String = "",
    /** Quanto a pessoa acredita no pensamento, de 0 a 10. */
    val thoughtBelief: Int? = null
)
