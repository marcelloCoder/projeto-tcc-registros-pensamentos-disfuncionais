package br.com.mcoder.primeiroprojeto.data

import br.com.mcoder.primeiroprojeto.model.UserAccount
import br.com.mcoder.primeiroprojeto.util.IdGenerator
import br.com.mcoder.primeiroprojeto.util.InputValidators
import br.com.mcoder.primeiroprojeto.util.PasswordHasher
import java.util.Locale

/** Cria conta, entra, descobre quem está logado e sai. Tudo fica neste aparelho. */
class AuthRepository(
    /** Onde as contas e a sessão ficam gravadas. */
    private val storage: AppStorage
) {
    /** Cria a conta, guarda a senha embaralhada e já deixa a pessoa logada. */
    fun register(name: String, email: String, password: String): Result<UserAccount> {
        // Nome sem espaços nas pontas.
        val cleanName = name.trim()
        // E-mail em minúsculas, para não criar duas contas iguais.
        val normalizedEmail = email.trim().lowercase(Locale.US)

        if (cleanName.isBlank()) {
            return failure("Informe seu nome.")
        }
        if (!InputValidators.isValidEmail(normalizedEmail)) {
            return failure("Informe um e-mail válido.")
        }
        if (password.length < 6) {
            return failure("A senha deve ter pelo menos 6 caracteres.")
        }

        // Contas já salvas, em uma lista que pode receber a nova.
        val users = storage.loadUsers().toMutableList()
        if (users.any { it.email == normalizedEmail }) {
            return failure("Já existe uma conta com este e-mail.")
        }

        // Conta nova, com senha já transformada em código.
        val user = UserAccount(
            id = IdGenerator.next("user"),
            name = cleanName,
            email = normalizedEmail,
            passwordHash = PasswordHasher.hash(password),
            createdAt = System.currentTimeMillis()
        )

        users += user
        storage.saveUsers(users)
        storage.saveSessionUserId(user.id)
        return Result.success(user)
    }

    /** Confere e-mail e senha e, se baterem, deixa a pessoa logada. */
    fun login(email: String, password: String): Result<UserAccount> {
        // E-mail em minúsculas, do mesmo jeito do cadastro.
        val normalizedEmail = email.trim().lowercase(Locale.US)
        // Conta com esse e-mail, ou erro se não existir.
        val user = storage.loadUsers().firstOrNull { it.email == normalizedEmail }
            ?: return failure("Nenhuma conta foi encontrada com este e-mail.")

        if (user.passwordHash != PasswordHasher.hash(password)) {
            return failure("Senha incorreta.")
        }

        storage.saveSessionUserId(user.id)
        return Result.success(user)
    }

    /** Devolve a conta logada. Vazio se a sessão não existir ou a conta sumiu. */
    fun getCurrentUser(): UserAccount? {
        // Id guardado na última entrada. Vazio significa que ninguém está logado.
        val userId = storage.loadSessionUserId() ?: return null
        return storage.loadUsers().firstOrNull { it.id == userId }
    }

    /** Apaga a sessão. A conta continua salva para um próximo login. */
    fun logout() {
        storage.saveSessionUserId(null)
    }

    /** Empacota uma mensagem de erro para as telas mostrarem. */
    private fun <T> failure(message: String): Result<T> {
        return Result.failure(IllegalArgumentException(message))
    }
}
