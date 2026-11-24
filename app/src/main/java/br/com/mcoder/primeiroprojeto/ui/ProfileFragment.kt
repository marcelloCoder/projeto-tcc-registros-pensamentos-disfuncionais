package br.com.mcoder.primeiroprojeto.ui

import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import br.com.mcoder.primeiroprojeto.data.AppGraph
import br.com.mcoder.primeiroprojeto.databinding.FragmentProfileBinding
import br.com.mcoder.primeiroprojeto.util.DateTimeFormatterUtil

/** Tela da conta: nome, e-mail, atalhos e saída. */
class ProfileFragment : Fragment() {
    /** Ações que a tela principal executa a partir do perfil. */
    interface Callbacks {
        /** Pedido para sair da conta. */
        fun onLogoutRequested()

        /** Pedido para abrir o diário. */
        fun onOpenThoughtJournal()

        /** Pedido para abrir um registro novo. */
        fun onOpenNewThought()
    }

    /** Ligação com o layout. Fica vazia quando a tela é destruída. */
    private var _binding: FragmentProfileBinding? = null

    /** Atalho para o layout, só enquanto a tela existe. */
    private val binding get() = _binding!!

    /** Infla o layout do perfil. */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    /** Liga os botões de sair, diário, registro novo e ajustes do celular. */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.buttonLogout.setOnClickListener {
            (activity as? Callbacks)?.onLogoutRequested()
        }

        binding.buttonOpenJournal.setOnClickListener {
            (activity as? Callbacks)?.onOpenThoughtJournal()
        }

        binding.buttonOpenCapture.setOnClickListener {
            (activity as? Callbacks)?.onOpenNewThought()
        }
        binding.buttonNotificationSettings.setOnClickListener {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().packageName)
            })
        }
    }

    /** Atualiza os dados da conta sempre que a tela volta a aparecer. */
    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    /** Solta o layout para não vazar memória. */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    /** Preenche nome, e-mail e data de cadastro da conta logada. */
    private fun loadProfile() {
        // Conta atual. Se a sessão sumiu, não preenche nada.
        val user = AppGraph.authRepository.getCurrentUser() ?: return
        binding.textNameValue.text = user.name
        binding.textEmailValue.text = user.email
        binding.textMemberSinceValue.text = DateTimeFormatterUtil.formatDate(user.createdAt)
    }

    companion object {
        /** Nome usado para achar esta tela na pilha. */
        const val TAG = "ProfileFragment"
    }
}
