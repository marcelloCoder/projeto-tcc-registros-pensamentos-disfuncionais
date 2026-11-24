package br.com.mcoder.primeiroprojeto.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import br.com.mcoder.primeiroprojeto.R
import br.com.mcoder.primeiroprojeto.data.AppGraph
import br.com.mcoder.primeiroprojeto.databinding.FragmentAuthBinding
import com.google.android.material.snackbar.Snackbar

/** Tela de entrar ou criar conta. */
class AuthFragment : Fragment() {
    /** Avisa a tela principal quando a pessoa entra com sucesso. */
    interface Callbacks {
        /** Chamado depois de um login ou cadastro válido. */
        fun onAuthSuccess()
    }

    /** Ligação com o layout. Fica vazia quando a tela é destruída. */
    private var _binding: FragmentAuthBinding? = null

    /** Atalho para o layout, só enquanto a tela existe. */
    private val binding get() = _binding!!

    /** Verdadeiro na aba de entrar. Falso na aba de criar conta. */
    private var isLoginMode = true

    /** Infla o layout do login. */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAuthBinding.inflate(inflater, container, false)
        return binding.root
    }

    /** Liga os botões e começa na aba de entrar. */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.toggleMode.check(R.id.buttonModeLogin)
        binding.toggleMode.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) {
                return@addOnButtonCheckedListener
            }

            isLoginMode = checkedId == R.id.buttonModeLogin
            updateModeUi()
        }

        binding.buttonPrimary.setOnClickListener {
            if (isLoginMode) {
                handleLogin()
            } else {
                handleRegistration()
            }
        }

        binding.buttonSecondary.setOnClickListener {
            binding.toggleMode.check(
                if (isLoginMode) R.id.buttonModeRegister else R.id.buttonModeLogin
            )
        }

        updateModeUi()
    }

    /** Solta o layout para não vazar memória. */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    /** Mostra ou esconde nome e confirmação de senha conforme a aba. */
    private fun updateModeUi() {
        binding.inputLayoutName.isVisible = !isLoginMode
        binding.inputLayoutConfirmPassword.isVisible = !isLoginMode
        binding.textTitle.text = getString(
            if (isLoginMode) R.string.auth_title_sign_in else R.string.auth_title_create
        )
        binding.textBody.text = getString(
            if (isLoginMode) R.string.auth_subtitle_sign_in else R.string.auth_subtitle_create
        )
        binding.buttonPrimary.text = getString(
            if (isLoginMode) R.string.sign_in else R.string.create_account
        )
        binding.buttonSecondary.text = getString(
            if (isLoginMode) R.string.need_account else R.string.have_account
        )
    }

    /** Tenta entrar com o e-mail e a senha digitados. */
    private fun handleLogin() {
        // Resultado do login: conta ou mensagem de erro.
        val result = AppGraph.authRepository.login(
            email = binding.inputEmail.text?.toString().orEmpty(),
            password = binding.inputPassword.text?.toString().orEmpty()
        )
        handleAuthResult(result)
    }

    /** Cria a conta se as duas senhas forem iguais. */
    private fun handleRegistration() {
        // Senha digitada.
        val password = binding.inputPassword.text?.toString().orEmpty()
        // Confirmação da senha.
        val confirmPassword = binding.inputConfirmPassword.text?.toString().orEmpty()

        binding.inputLayoutConfirmPassword.error = null
        if (password != confirmPassword) {
            binding.inputLayoutConfirmPassword.error = getString(R.string.error_password_match)
            return
        }

        // Resultado do cadastro: conta ou mensagem de erro.
        val result = AppGraph.authRepository.register(
            name = binding.inputName.text?.toString().orEmpty(),
            email = binding.inputEmail.text?.toString().orEmpty(),
            password = password
        )
        handleAuthResult(result)
    }

    /** Abre o diário no sucesso ou mostra o erro em um aviso curto. */
    private fun handleAuthResult(result: Result<*>) {
        result.onSuccess {
            (activity as? Callbacks)?.onAuthSuccess()
        }.onFailure { error ->
            Snackbar.make(binding.root, error.message.orEmpty(), Snackbar.LENGTH_LONG).show()
        }
    }

    companion object {
        /** Nome usado para achar esta tela na pilha. */
        const val TAG = "AuthFragment"
    }
}
