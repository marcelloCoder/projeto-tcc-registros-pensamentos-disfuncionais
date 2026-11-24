package br.com.mcoder.primeiroprojeto.data

import android.content.Context
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import br.com.mcoder.primeiroprojeto.model.UserAccount
import org.json.JSONArray
import org.json.JSONObject

/** Guarda contas e registros no aparelho, em formato de texto JSON. */
class AppStorage(
    /** Contexto do app, usado só para abrir o armazenamento. */
    context: Context
) {
    /** Arquivo de preferências com o nome mind_check_storage. */
    private val sharedPreferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    /** Lê todas as contas salvas. */
    fun loadUsers(): List<UserAccount> {
        // Texto JSON das contas. Se não existir, começa com uma lista vazia.
        val raw = sharedPreferences.getString(KEY_USERS, EMPTY_ARRAY).orEmpty()
        // Lista JSON pronta para percorrer.
        val array = JSONArray(raw)
        return buildList {
            // Posição de cada conta dentro do JSON.
            for (index in 0 until array.length()) {
                add(array.getJSONObject(index).toUserAccount())
            }
        }
    }

    /** Grava a lista inteira de contas, substituindo a anterior. */
    fun saveUsers(users: List<UserAccount>) {
        // Lista JSON que será gravada.
        val array = JSONArray()
        users.forEach { user ->
            array.put(user.toJson())
        }
        sharedPreferences.edit().putString(KEY_USERS, array.toString()).apply()
    }

    /** Lê todos os registros de pensamento, de todas as contas. */
    fun loadThoughts(): List<ThoughtRecord> {
        // Texto JSON dos registros. Se não existir, começa vazio.
        val raw = sharedPreferences.getString(KEY_THOUGHTS, EMPTY_ARRAY).orEmpty()
        // Lista JSON pronta para percorrer.
        val array = JSONArray(raw)
        return buildList {
            // Posição de cada registro dentro do JSON.
            for (index in 0 until array.length()) {
                add(array.getJSONObject(index).toThoughtRecord())
            }
        }
    }

    /** Grava a lista inteira de registros, substituindo a anterior. */
    fun saveThoughts(thoughts: List<ThoughtRecord>) {
        // Lista JSON que será gravada.
        val array = JSONArray()
        thoughts.forEach { record ->
            array.put(record.toJson())
        }
        sharedPreferences.edit().putString(KEY_THOUGHTS, array.toString()).apply()
    }

    /** Lê o id de quem está logado. Vazio se ninguém entrou. */
    fun loadSessionUserId(): String? = sharedPreferences.getString(KEY_SESSION_USER_ID, null)

    /** Guarda ou apaga o id de quem está logado. */
    fun saveSessionUserId(userId: String?) {
        sharedPreferences.edit().putString(KEY_SESSION_USER_ID, userId).apply()
    }

    /** Monta uma conta a partir de um objeto JSON. */
    private fun JSONObject.toUserAccount(): UserAccount = UserAccount(
        id = getString("id"),
        name = getString("name"),
        email = getString("email"),
        passwordHash = getString("passwordHash"),
        createdAt = getLong("createdAt")
    )

    /** Transforma uma conta em objeto JSON. */
    private fun UserAccount.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("email", email)
        put("passwordHash", passwordHash)
        put("createdAt", createdAt)
    }

    /** Monta um registro a partir de um objeto JSON. Campos novos podem faltar em dados antigos. */
    private fun JSONObject.toThoughtRecord(): ThoughtRecord = ThoughtRecord(
        id = getString("id"),
        userId = getString("userId"),
        situation = getString("situation"),
        automaticThinking = getString("automaticThinking"),
        emotional = getString("emotional"),
        dateTimeMillis = getLong("dateTimeMillis"),
        createdAt = getLong("createdAt"),
        updatedAt = getLong("updatedAt"),
        emotionIntensity = if (isNull("emotionIntensity")) null else getInt("emotionIntensity"),
        distressingSensation = if (isNull("distressingSensation")) "" else getString("distressingSensation"),
        thoughtBelief = if (isNull("thoughtBelief")) null else getInt("thoughtBelief")
    )

    /** Transforma um registro em objeto JSON. Número vazio vira nulo no JSON. */
    private fun ThoughtRecord.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("situation", situation)
        put("distressingSensation", distressingSensation)
        put("automaticThinking", automaticThinking)
        put("thoughtBelief", thoughtBelief ?: JSONObject.NULL)
        put("emotional", emotional)
        put("dateTimeMillis", dateTimeMillis)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
        put("emotionIntensity", emotionIntensity ?: JSONObject.NULL)
    }

    private companion object {
        /** Nome do arquivo de preferências. */
        const val PREFERENCES_NAME = "mind_check_storage"

        /** Chave da lista de contas. */
        const val KEY_USERS = "users"

        /** Chave da lista de registros. */
        const val KEY_THOUGHTS = "thoughts"

        /** Chave do id de quem está logado. */
        const val KEY_SESSION_USER_ID = "session_user_id"

        /** JSON de uma lista vazia. */
        const val EMPTY_ARRAY = "[]"
    }
}
