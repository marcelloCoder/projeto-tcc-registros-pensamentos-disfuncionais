package br.com.mcoder.primeiroprojeto.model

/** Registro de pensamento já salvo no aparelho, ligado a uma conta. */
data class ThoughtRecord(
    /** Identificador único deste registro. */
    val id: String,
    /** Conta dona do registro. */
    val userId: String,
    /** O que estava acontecendo quando o pensamento surgiu. */
    val situation: String,
    /** Pensamento automático que passou pela cabeça. */
    val automaticThinking: String,
    /** Nome da emoção escolhida, por exemplo "Ansiedade". */
    val emotional: String,
    /** Data e hora do momento vivido, em milissegundos. */
    val dateTimeMillis: Long,
    /** Quando o registro foi criado, em milissegundos. */
    val createdAt: Long,
    /** Quando o registro foi alterado pela última vez, em milissegundos. */
    val updatedAt: Long,
    /** Força da emoção de 0 a 10. Vazio em registros antigos. */
    val emotionIntensity: Int? = null,
    /** Sensação física incômoda descrita pela pessoa. Pode ficar em branco. */
    val distressingSensation: String = "",
    /** Quanto a pessoa acredita no pensamento, de 0 a 10. Vazio em registros antigos. */
    val thoughtBelief: Int? = null
)
