package br.com.mcoder.primeiroprojeto.data

import android.content.Context
import br.com.mcoder.primeiroprojeto.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/** Liga o armazenamento, a conta e os registros uma única vez na abertura do app. */
object AppGraph {
    /** Evita criar tudo de novo se [initialize] for chamado outra vez. */
    private var initialized = false

    /** Onde contas, registros e sessão ficam gravados. */
    lateinit var storage: AppStorage
        private set

    /** Cadastro, entrada e saída da conta. */
    lateinit var authRepository: AuthRepository
        private set

    /** Criar, ler, editar e apagar registros do diário. */
    lateinit var thoughtRepository: ThoughtRepository
        private set

    /** Prepara o Firebase e cria os repositórios. Não faz nada se já tiver rodado. */
    fun initialize(context: Context) {
        if (initialized) {
            return
        }

        FirebaseApp.initializeApp(context.applicationContext)
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            if (BuildConfig.DEBUG) DebugAppCheckProviderFactory.getInstance()
            else PlayIntegrityAppCheckProviderFactory.getInstance()
        )

        storage = AppStorage(context.applicationContext)
        authRepository = AuthRepository(storage)
        thoughtRepository = ThoughtRepository(storage, authRepository)
        initialized = true
    }
}
