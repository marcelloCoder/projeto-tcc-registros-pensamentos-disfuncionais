package br.com.mcoder.primeiroprojeto

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import br.com.mcoder.primeiroprojeto.data.AppGraph
import br.com.mcoder.primeiroprojeto.databinding.ActivityMainBinding
import br.com.mcoder.primeiroprojeto.ui.AuthFragment
import br.com.mcoder.primeiroprojeto.ui.BottomNavigationSelectionGuard
import br.com.mcoder.primeiroprojeto.ui.ProfileFragment
import br.com.mcoder.primeiroprojeto.ui.ThoughtEditorFragment
import br.com.mcoder.primeiroprojeto.ui.ThoughtListFragment
import br.com.mcoder.primeiroprojeto.ui.ThoughtSummaryFragment
import br.com.mcoder.primeiroprojeto.notifications.AppNotifications
import com.google.android.material.snackbar.Snackbar
import java.util.Locale

/** Tela única do app. Troca login, diário, editor, resumo e perfil. */
class MainActivity : AppCompatActivity(),
    AuthFragment.Callbacks,
    ThoughtListFragment.Callbacks,
    ThoughtEditorFragment.Callbacks,
    ProfileFragment.Callbacks {

    /** Acesso aos elementos do layout activity_main. */
    private lateinit var binding: ActivityMainBinding

    /** Impede que a barra inferior reaja quando o código troca a aba sozinho. */
    private val bottomNavigationSelectionGuard = BottomNavigationSelectionGuard()

    /** Avisos diários e de registro salvo. Criado só quando for usado. */
    private val notifications by lazy { AppNotifications(applicationContext) }

    /** Pedido de permissão de notificação no Android 13 ou mais novo. */
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifications.scheduleDaily()
        if (!granted) {
            Snackbar.make(binding.root, R.string.notification_permission_denied, Snackbar.LENGTH_LONG).show()
        }
    }

    /** Força o idioma do app para português do Brasil. */
    override fun attachBaseContext(newBase: Context) {
        // Cópia da configuração com o idioma pt-BR.
        val configuration = Configuration(newBase.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("pt-BR"))
        }
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    /** Prepara o app, a barra inferior e a primeira tela. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppGraph.initialize(applicationContext)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { _, insets ->
            // Espaço da barra de status e da barra de navegação do celular.
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.fragmentContainer.setPadding(0, systemBars.top, 0, 0)
            binding.bottomNavigation.setPadding(
                binding.bottomNavigation.paddingLeft,
                binding.bottomNavigation.paddingTop,
                binding.bottomNavigation.paddingRight,
                systemBars.bottom
            )
            insets
        }

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (!bottomNavigationSelectionGuard.shouldHandleSelection()) {
                return@setOnItemSelectedListener true
            }

            when (item.itemId) {
                R.id.navigation_entries -> {
                    showThoughts(clearBackStack = true)
                    true
                }

                R.id.navigation_capture -> {
                    showThoughtEditor()
                    true
                }

                R.id.navigation_profile -> {
                    showProfile(clearBackStack = true)
                    true
                }

                R.id.navigation_summary -> {
                    supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
                    showRootFragment(ThoughtSummaryFragment(), ThoughtSummaryFragment.TAG)
                    true
                }

                else -> false
            }
        }

        supportFragmentManager.addOnBackStackChangedListener {
            syncChrome()
        }

        if (savedInstanceState == null) {
            if (AppGraph.authRepository.getCurrentUser() == null) {
                showAuth()
            } else {
                showThoughts(clearBackStack = true)
            }
        } else {
            syncChrome()
        }
        if (AppGraph.authRepository.getCurrentUser() != null) requestNotificationPermission()
    }

    /** Depois do login ou do cadastro, abre o diário e pede permissão de aviso. */
    override fun onAuthSuccess() {
        showThoughts(clearBackStack = true)
        requestNotificationPermission()
    }

    /** Ao voltar para o app, confere se o lembrete das 9h ainda está agendado. */
    override fun onResume() {
        super.onResume()
        notifications.scheduleDaily()
    }

    /** Se o aviso foi tocado, abre o diário ou o login. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AppNotifications.EXTRA_OPEN_JOURNAL, false)) {
            if (AppGraph.authRepository.getCurrentUser() == null) showAuth()
            else showThoughts(clearBackStack = true)
        }
    }

    /** Pede permissão uma vez no Android 13+. Nos mais antigos, só agenda. */
    private fun requestNotificationPermission() {
        notifications.createChannels()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !notifications.permissionRequested) {
            notifications.permissionRequested = true
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            notifications.scheduleDaily()
        }
    }

    /** Abre o formulário vazio para um registro novo. */
    override fun onCreateThoughtRequested() {
        showThoughtEditor()
    }

    /** Abre o formulário preenchido com o registro pedido. */
    override fun onEditThoughtRequested(recordId: String) {
        showThoughtEditor(recordId)
    }

    /** Volta para o diário depois de salvar. */
    override fun onThoughtSaved() {
        showThoughts(clearBackStack = true)
    }

    /** Volta para o diário depois de apagar. */
    override fun onThoughtDeleted() {
        showThoughts(clearBackStack = true)
    }

    /** Sai da conta, cancela avisos e volta para o login. */
    override fun onLogoutRequested() {
        AppGraph.authRepository.logout()
        notifications.cancelForLogout()
        showAuth()
    }

    /** Atalho do perfil para o diário. */
    override fun onOpenThoughtJournal() {
        showThoughts(clearBackStack = true)
    }

    /** Atalho do perfil para um registro novo. */
    override fun onOpenNewThought() {
        showThoughtEditor()
    }

    /** Mostra o login e apaga as telas anteriores. */
    private fun showAuth() {
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        showRootFragment(AuthFragment(), AuthFragment.TAG)
    }

    /** Mostra o diário e marca a aba correspondente. */
    private fun showThoughts(clearBackStack: Boolean) {
        if (clearBackStack) {
            supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        }
        showRootFragment(ThoughtListFragment(), ThoughtListFragment.TAG)
        updateBottomNavigationSelection(R.id.navigation_entries)
    }

    /** Mostra o perfil e marca a aba correspondente. */
    private fun showProfile(clearBackStack: Boolean) {
        if (clearBackStack) {
            supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        }
        showRootFragment(ProfileFragment(), ProfileFragment.TAG)
        updateBottomNavigationSelection(R.id.navigation_profile)
    }

    /** Abre o editor por cima da tela atual, para o botão voltar funcionar. */
    private fun showThoughtEditor(recordId: String? = null) {
        // Tela que está visível agora.
        val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        if (current is ThoughtEditorFragment && current.recordId == recordId) {
            return
        }

        supportFragmentManager.beginTransaction()
            .replace(
                R.id.fragmentContainer,
                ThoughtEditorFragment.newInstance(recordId),
                ThoughtEditorFragment.TAG
            )
            .addToBackStack(ThoughtEditorFragment.TAG)
            .commit()
        syncChrome()
    }

    /** Troca a tela principal. Não troca de novo se ela já está sozinha na pilha. */
    private fun showRootFragment(fragment: Fragment, tag: String) {
        // Tela que está visível agora.
        val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        if (current?.javaClass == fragment.javaClass && supportFragmentManager.backStackEntryCount == 0) {
            syncChrome(current)
            return
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment, tag)
            .commit()
        syncChrome(fragment)
    }

    /** Mostra a barra inferior só no diário, no resumo e no perfil. */
    private fun syncChrome(fragment: Fragment? = supportFragmentManager.findFragmentById(R.id.fragmentContainer)) {
        // Verdadeiro nas telas principais, falso no login e no editor.
        val showBottomNavigation = fragment is ThoughtListFragment || fragment is ProfileFragment ||
            fragment is ThoughtSummaryFragment
        binding.bottomNavigation.isVisible = showBottomNavigation
    }

    /** Marca a aba sem disparar de novo a troca de tela. */
    private fun updateBottomNavigationSelection(itemId: Int) {
        if (binding.bottomNavigation.selectedItemId == itemId) {
            return
        }

        bottomNavigationSelectionGuard.runProgrammaticUpdate {
            binding.bottomNavigation.selectedItemId = itemId
        }
    }
}
