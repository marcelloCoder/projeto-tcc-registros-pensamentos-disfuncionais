package br.com.mcoder.primeiroprojeto.data

import br.com.mcoder.primeiroprojeto.model.ThoughtDraft
import br.com.mcoder.primeiroprojeto.model.EmotionIntensity
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import br.com.mcoder.primeiroprojeto.model.ThoughtBelief
import br.com.mcoder.primeiroprojeto.util.IdGenerator

/** Cria, lê, edita e apaga registros só da conta que está logada. */
class ThoughtRepository(
    /** Onde os registros ficam gravados. */
    private val storage: AppStorage,
    /** Descobre qual conta está usando o app. */
    private val authRepository: AuthRepository
) {
    /** Lista os registros da conta atual, do mais recente para o mais antigo. */
    fun getThoughtsForCurrentUser(): List<ThoughtRecord> {
        // Conta logada. Sem conta, a lista fica vazia.
        val currentUser = authRepository.getCurrentUser() ?: return emptyList()
        return storage.loadThoughts()
            .filter { it.userId == currentUser.id }
            .sortedByDescending { it.dateTimeMillis }
    }

    /** Busca um registro pelo id, só se ele for da conta atual. */
    fun getThought(recordId: String): ThoughtRecord? {
        // Conta logada. Sem conta, não devolve nada.
        val currentUser = authRepository.getCurrentUser() ?: return null
        return storage.loadThoughts()
            .firstOrNull { it.id == recordId && it.userId == currentUser.id }
    }

    /** Valida o formulário e grava um registro novo ou atualiza um antigo. */
    fun saveThought(draft: ThoughtDraft): Result<ThoughtRecord> {
        // Conta logada. Sem conta, pede para entrar de novo.
        val currentUser = authRepository.getCurrentUser() ?: return failure("Entre na sua conta novamente.")
        // Situação sem espaços nas pontas.
        val situation = draft.situation.trim()
        // Sensação física sem espaços nas pontas. Pode ficar vazia.
        val distressingSensation = draft.distressingSensation.trim()
        // Pensamento automático sem espaços nas pontas.
        val automaticThinking = draft.automaticThinking.trim()
        // Emoção sem espaços nas pontas.
        val emotional = draft.emotional.trim()

        if (situation.isBlank()) {
            return failure("Informe a situação.")
        }
        if (automaticThinking.isBlank()) {
            return failure("Informe o pensamento automático.")
        }
        if (!ThoughtBelief.isValid(draft.thoughtBelief)) {
            return failure("Selecione quanto você acreditou no pensamento, de 0 a 10.")
        }
        if (emotional.isBlank()) {
            return failure("Selecione uma emoção.")
        }
        if (!EmotionIntensity.isValid(draft.emotionIntensity)) {
            return failure("Selecione a intensidade da emoção de 0 a 10.")
        }

        // Todos os registros, em uma lista que pode ser alterada.
        val thoughts = storage.loadThoughts().toMutableList()
        // Hora deste salvamento.
        val now = System.currentTimeMillis()
        // Posição do registro antigo, ou -1 se for um registro novo.
        val existingIndex = draft.id?.let { recordId ->
            thoughts.indexOfFirst { it.id == recordId && it.userId == currentUser.id }
        } ?: -1

        // Registro pronto para gravar: cópia atualizada ou um registro novo.
        val record = if (existingIndex >= 0) {
            // Registro que já existia e será atualizado.
            val existing = thoughts[existingIndex]
            existing.copy(
                situation = situation,
                distressingSensation = distressingSensation,
                automaticThinking = automaticThinking,
                thoughtBelief = draft.thoughtBelief,
                emotional = emotional,
                emotionIntensity = draft.emotionIntensity,
                dateTimeMillis = draft.dateTimeMillis,
                updatedAt = now
            )
        } else {
            ThoughtRecord(
                id = IdGenerator.next("thought"),
                userId = currentUser.id,
                situation = situation,
                distressingSensation = distressingSensation,
                automaticThinking = automaticThinking,
                thoughtBelief = draft.thoughtBelief,
                emotional = emotional,
                emotionIntensity = draft.emotionIntensity,
                dateTimeMillis = draft.dateTimeMillis,
                createdAt = now,
                updatedAt = now
            )
        }

        if (existingIndex >= 0) {
            thoughts[existingIndex] = record
        } else {
            thoughts += record
        }

        storage.saveThoughts(thoughts)
        return Result.success(record)
    }

    /** Apaga um registro da conta atual. */
    fun deleteThought(recordId: String): Result<Unit> {
        // Conta logada. Sem conta, pede para entrar de novo.
        val currentUser = authRepository.getCurrentUser() ?: return failure("Entre na sua conta novamente.")
        // Lista atual, pronta para perder o registro.
        val thoughts = storage.loadThoughts().toMutableList()
        // Verdadeiro se algum registro da conta com esse id foi removido.
        val removed = thoughts.removeAll { it.id == recordId && it.userId == currentUser.id }

        if (!removed) {
            return failure("Este registro não foi encontrado.")
        }

        storage.saveThoughts(thoughts)
        return Result.success(Unit)
    }

    /** Empacota uma mensagem de erro para as telas mostrarem. */
    private fun <T> failure(message: String): Result<T> {
        return Result.failure(IllegalArgumentException(message))
    }
}
