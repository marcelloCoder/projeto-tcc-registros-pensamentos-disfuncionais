package br.com.mcoder.primeiroprojeto.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import br.com.mcoder.primeiroprojeto.R
import br.com.mcoder.primeiroprojeto.data.AppGraph
import br.com.mcoder.primeiroprojeto.databinding.FragmentThoughtEditorBinding
import br.com.mcoder.primeiroprojeto.databinding.ItemEmotionBinding
import br.com.mcoder.primeiroprojeto.databinding.ItemIntensityBinding
import br.com.mcoder.primeiroprojeto.model.EmotionIntensity
import br.com.mcoder.primeiroprojeto.model.EmotionOption
import br.com.mcoder.primeiroprojeto.model.EmotionSelection
import br.com.mcoder.primeiroprojeto.model.ThoughtDraft
import br.com.mcoder.primeiroprojeto.model.ThoughtBelief
import br.com.mcoder.primeiroprojeto.model.ThoughtDateTimeSelection
import br.com.mcoder.primeiroprojeto.util.DateTimeFormatterUtil
import br.com.mcoder.primeiroprojeto.notifications.AppNotifications
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import java.util.Calendar
import kotlin.math.roundToInt

/** Formulário para criar ou editar um registro de pensamento. */
class ThoughtEditorFragment : Fragment() {
    /** Avisa a tela principal quando o registro é salvo ou apagado. */
    interface Callbacks {
        /** Pedido para voltar ao diário depois de salvar. */
        fun onThoughtSaved()

        /** Pedido para voltar ao diário depois de apagar. */
        fun onThoughtDeleted()
    }

    /** Id do registro em edição. Vazio quando o formulário é de um registro novo. */
    val recordId: String?
        get() = arguments?.getString(ARG_RECORD_ID)

    /** Ligação com o layout. Fica vazia quando a tela é destruída. */
    private var _binding: FragmentThoughtEditorBinding? = null

    /** Atalho para o layout. */
    private val binding get() = _binding!!

    /** Data e hora do registro. Em um registro novo, acompanha o relógio. */
    private var dateTimeSelection = ThoughtDateTimeSelection()

    /** Agenda a atualização do relógio na thread da tela. */
    private val clockHandler = Handler(Looper.getMainLooper())

    /** Atualiza os botões de data e hora a cada segundo, enquanto a hora não for fixada. */
    private val clockTick = object : Runnable {
        override fun run() {
            if (_binding == null) return
            updateDateTimeButtons()
            clockHandler.postDelayed(this, 1_000L)
        }
    }

    /** Emoção escolhida nos cards. */
    private var emotionSelection = EmotionSelection()

    /** Força da emoção, de 0 a 10. Vazio até a pessoa escolher. */
    private var selectedIntensity: Int? = null

    /** Quanto a pessoa acredita no pensamento, de 0 a 10. Vazio até escolher. */
    private var selectedBelief: Int? = null

    /** Cards das emoções, para pintar o selecionado. */
    private val emotionCards = mutableMapOf<EmotionOption, ItemEmotionBinding>()

    /** Infla o layout do formulário. */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentThoughtEditorBinding.inflate(inflater, container, false)
        return binding.root
    }

    /** Preenche o formulário com o registro salvo ou com o rascunho da rotação da tela. */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.buttonBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        binding.buttonPickDate.setOnClickListener { openDatePicker() }
        binding.buttonPickTime.setOnClickListener { openTimePicker() }
        binding.buttonSave.setOnClickListener { saveThought() }
        binding.buttonDelete.setOnClickListener { confirmDelete() }

        // Registro antigo, se esta tela foi aberta para edição.
        val record = recordId?.let(AppGraph.thoughtRepository::getThought)
        // Hora fixa restaurada, ou a hora do registro antigo.
        val fixedTime = if (savedInstanceState?.containsKey(STATE_FIXED_TIME) == true) {
            savedInstanceState.getLong(STATE_FIXED_TIME)
        } else {
            record?.dateTimeMillis
        }
        dateTimeSelection = ThoughtDateTimeSelection(fixedTime)
        if (record != null) {
            binding.inputSituation.setText(record.situation)
            binding.inputDistressingSensation.setText(record.distressingSensation)
            binding.inputAutomaticThinking.setText(record.automaticThinking)
        }

        emotionSelection = EmotionSelection(
            savedInstanceState?.getString(STATE_EMOTION) ?: record?.emotional
        )
        setupEmotionPicker()
        selectedIntensity = if (savedInstanceState?.containsKey(STATE_INTENSITY) == true) {
            savedInstanceState.getInt(STATE_INTENSITY).takeIf { EmotionIntensity.isValid(it) }
        } else {
            record?.emotionIntensity
        }
        setupIntensityPicker()
        selectedBelief = if (savedInstanceState?.containsKey(STATE_BELIEF) == true) {
            savedInstanceState.getInt(STATE_BELIEF).takeIf { ThoughtBelief.isValid(it) }
        } else {
            record?.thoughtBelief
        }
        setupBeliefPicker()

        binding.textScreenTitle.text = getString(
            if (record == null) R.string.new_entry_title else R.string.edit_entry_title
        )
        binding.textScreenBody.text = getString(
            if (record == null) R.string.new_entry_body else R.string.edit_entry_body
        )
        binding.buttonDelete.isVisible = record != null
        updateDateTimeButtons()
    }

    /** Religa o relógio quando a tela volta. */
    override fun onResume() {
        super.onResume()
        clockHandler.removeCallbacks(clockTick)
        clockTick.run()
    }

    /** Para o relógio quando a tela sai de vista. */
    override fun onPause() {
        clockHandler.removeCallbacks(clockTick)
        super.onPause()
    }

    /** Para o relógio e solta o layout. */
    override fun onDestroyView() {
        clockHandler.removeCallbacks(clockTick)
        super.onDestroyView()
        emotionCards.clear()
        _binding = null
    }

    /** Guarda emoção, intensidade, crença e hora para sobreviver à rotação. */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_EMOTION, emotionSelection.value)
        outState.putInt(STATE_INTENSITY, selectedIntensity ?: -1)
        outState.putInt(STATE_BELIEF, selectedBelief ?: -1)
        dateTimeSelection.fixedTimeMillis?.let { outState.putLong(STATE_FIXED_TIME, it) }
    }

    /** Cria um chip para cada número de 0 a 10 da crença. */
    private fun setupBeliefPicker() {
        ThoughtBelief.range.forEach { belief ->
            // Chip de um número da escala.
            val chip = ItemIntensityBinding.inflate(layoutInflater, binding.chipGroupBelief, false).root
            chip.id = View.generateViewId()
            chip.tag = belief
            chip.text = belief.toString()
            chip.contentDescription = getString(R.string.thought_belief_accessibility, belief)
            binding.chipGroupBelief.addView(chip)
            chip.isChecked = selectedBelief == belief
        }
        binding.chipGroupBelief.setOnCheckedStateChangeListener { group, checkedIds ->
            selectedBelief = checkedIds.firstOrNull()?.let { id ->
                group.findViewById<Chip>(id).tag as Int
            }
            binding.textBeliefError.isVisible = false
        }
    }

    /** Cria um chip para cada número de 0 a 10 da intensidade. */
    private fun setupIntensityPicker() {
        EmotionIntensity.range.forEach { intensity ->
            // Chip de um número da escala.
            val chip = ItemIntensityBinding.inflate(layoutInflater, binding.chipGroupIntensity, false).root
            chip.id = View.generateViewId()
            chip.tag = intensity
            chip.text = intensity.toString()
            chip.contentDescription = getString(R.string.emotion_intensity_accessibility, intensity)
            binding.chipGroupIntensity.addView(chip)
            chip.isChecked = selectedIntensity == intensity
        }
        binding.chipGroupIntensity.setOnCheckedStateChangeListener { group, checkedIds ->
            selectedIntensity = checkedIds.firstOrNull()?.let { id ->
                group.findViewById<Chip>(id).tag as Int
            }
            binding.textIntensityError.isVisible = false
        }
    }

    /** Monta a grade de emoções e marca a que já estava escolhida. */
    private fun setupEmotionPicker() {
        EmotionOption.entries.forEachIndexed { index, option ->
            // Card de uma emoção.
            val item = ItemEmotionBinding.inflate(layoutInflater, binding.emotionGrid, false)
            item.root.layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(index / binding.emotionGrid.columnCount, GridLayout.FILL),
                GridLayout.spec(index % binding.emotionGrid.columnCount, 1f)
            ).apply {
                width = 0
                height = item.root.layoutParams.height
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            item.imageEmotion.setImageBitmap(EmotionImages.forPicker(resources, option))
            item.textEmotionLabel.text = option.label
            item.root.contentDescription = option.label
            item.root.isSaveEnabled = false
            item.root.setOnClickListener {
                emotionSelection.select(option)
                binding.textEmotionError.isVisible = false
                updateEmotionSelection()
            }
            emotionCards[option] = item
            binding.emotionGrid.addView(item.root)
        }
        updateEmotionSelection()
    }

    /** Pinta o card escolhido e mostra o nome da emoção. */
    private fun updateEmotionSelection() {
        emotionCards.forEach { (option, item) ->
            // Verdadeiro no card da emoção atual.
            val selected = emotionSelection.selectedOption == option
            item.root.isChecked = selected
            item.root.strokeWidth = dp(if (selected) 2 else 1)
            item.root.strokeColor = ContextCompat.getColor(
                requireContext(), if (selected) R.color.primary else R.color.stroke_soft
            )
            item.root.setCardBackgroundColor(ContextCompat.getColor(
                requireContext(), if (selected) R.color.chip_surface else R.color.surface_primary
            ))
        }
        binding.textEmotionSelection.isVisible = emotionSelection.isValid()
        binding.textEmotionSelection.text = getString(
            if (emotionSelection.selectedOption == null) R.string.emotion_legacy
            else R.string.emotion_selected,
            emotionSelection.value
        )
    }

    /** Converte um número de dp para pixels desta tela. */
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    /** Confere os campos obrigatórios e grava o registro. */
    private fun saveThought() {
        clearErrors()
        // Verdadeiro se algum campo obrigatório ficou vazio.
        var hasError = false

        if (binding.inputSituation.text.isNullOrBlank()) {
            binding.inputLayoutSituation.error = getString(R.string.required_field)
            hasError = true
        }
        if (binding.inputAutomaticThinking.text.isNullOrBlank()) {
            binding.inputLayoutAutomaticThinking.error = getString(R.string.required_field)
            hasError = true
        }
        if (!ThoughtBelief.isValid(selectedBelief)) {
            binding.textBeliefError.isVisible = true
            hasError = true
        }
        if (!emotionSelection.isValid()) {
            binding.textEmotionError.isVisible = true
            hasError = true
        }
        if (!EmotionIntensity.isValid(selectedIntensity)) {
            binding.textIntensityError.isVisible = true
            hasError = true
        }
        if (hasError) {
            return
        }

        // Resultado da gravação: registro salvo ou mensagem de erro.
        val result = AppGraph.thoughtRepository.saveThought(
            ThoughtDraft(
                id = recordId,
                situation = binding.inputSituation.text?.toString().orEmpty(),
                distressingSensation = binding.inputDistressingSensation.text?.toString().orEmpty(),
                automaticThinking = binding.inputAutomaticThinking.text?.toString().orEmpty(),
                thoughtBelief = selectedBelief,
                emotional = emotionSelection.value,
                emotionIntensity = selectedIntensity,
                dateTimeMillis = dateTimeSelection.currentTimeMillis()
            )
        )

        result.onSuccess { savedRecord ->
            AppNotifications(requireContext()).celebrateRecord(recordId, savedRecord.id)
            Snackbar.make(binding.root, R.string.entry_saved, Snackbar.LENGTH_SHORT).show()
            (activity as? Callbacks)?.onThoughtSaved()
        }.onFailure { error ->
            Snackbar.make(binding.root, error.message.orEmpty(), Snackbar.LENGTH_LONG).show()
        }
    }

    /** Pede confirmação e apaga o registro em edição. */
    private fun confirmDelete() {
        // Id do registro. Registro novo não tem o que apagar.
        val currentRecordId = recordId ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_entry_title)
            .setMessage(R.string.delete_entry_message)
            .setPositiveButton(R.string.delete) { _, _ ->
                // Resultado da exclusão.
                val result = AppGraph.thoughtRepository.deleteThought(currentRecordId)
                result.onSuccess {
                    (activity as? Callbacks)?.onThoughtDeleted()
                }.onFailure { error ->
                    Snackbar.make(binding.root, error.message.orEmpty(), Snackbar.LENGTH_LONG).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /** Abre o calendário e fixa o dia escolhido, mantendo a hora. */
    private fun openDatePicker() {
        // Calendário posicionado na data atual do registro.
        val calendar = Calendar.getInstance().apply {
            timeInMillis = dateTimeSelection.currentTimeMillis()
        }
        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                dateTimeSelection.select(calendar.timeInMillis)
                updateDateTimeButtons()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    /** Abre o relógio e fixa a hora escolhida, mantendo o dia. */
    private fun openTimePicker() {
        // Calendário posicionado na hora atual do registro.
        val calendar = Calendar.getInstance().apply {
            timeInMillis = dateTimeSelection.currentTimeMillis()
        }
        TimePickerDialog(
            requireContext(),
            { _, hourOfDay, minute ->
                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                calendar.set(Calendar.MINUTE, minute)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                dateTimeSelection.select(calendar.timeInMillis)
                updateDateTimeButtons()
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        ).show()
    }

    /** Escreve a data e a hora nos botões. */
    private fun updateDateTimeButtons() {
        // Instante que os botões devem mostrar.
        val timestamp = dateTimeSelection.currentTimeMillis()
        binding.buttonPickDate.text = DateTimeFormatterUtil.formatDate(timestamp)
        binding.buttonPickTime.text = DateTimeFormatterUtil.formatTime(timestamp)
    }

    /** Apaga as mensagens de campo obrigatório. */
    private fun clearErrors() {
        binding.inputLayoutSituation.error = null
        binding.inputLayoutAutomaticThinking.error = null
        binding.textBeliefError.isVisible = false
        binding.textEmotionError.isVisible = false
        binding.textIntensityError.isVisible = false
    }

    companion object {
        /** Chave do id do registro nos argumentos da tela. */
        private const val ARG_RECORD_ID = "record_id"

        /** Chave da emoção escolhida. */
        private const val STATE_EMOTION = "selected_emotion"

        /** Chave da intensidade. -1 significa que ainda não foi escolhida. */
        private const val STATE_INTENSITY = "selected_intensity"

        /** Chave da crença. -1 significa que ainda não foi escolhida. */
        private const val STATE_BELIEF = "selected_belief"

        /** Chave da data e hora já fixadas. */
        private const val STATE_FIXED_TIME = "fixed_date_time"

        /** Nome usado para achar esta tela na pilha. */
        const val TAG = "ThoughtEditorFragment"

        /** Cria a tela vazia ou já apontando para um registro. */
        fun newInstance(recordId: String? = null): ThoughtEditorFragment {
            return ThoughtEditorFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_RECORD_ID, recordId)
                }
            }
        }
    }
}
