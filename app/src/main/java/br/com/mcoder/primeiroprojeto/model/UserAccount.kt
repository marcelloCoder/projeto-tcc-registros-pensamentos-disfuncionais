package br.com.mcoder.primeiroprojeto.model

/** Conta local criada neste aparelho. A senha nunca fica em texto puro. */
data class UserAccount(
    /** Identificador único da conta. */
    val id: String,
    /** Nome que a pessoa informou no cadastro. */
    val name: String,
    /** E-mail usado para entrar, já em letras minúsculas. */
    val email: String,
    /** Senha transformada em código SHA-256. Não dá para ler a senha original. */
    val passwordHash: String,
    /** Momento em que a conta foi criada, em milissegundos. */
    val createdAt: Long
)
