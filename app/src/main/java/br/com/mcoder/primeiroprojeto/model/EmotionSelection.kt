package br.com.mcoder.primeiroprojeto.model

/** Emoções fixas que a pessoa pode escolher no formulário. */
enum class EmotionOption(
    /** Nome mostrado na tela, em português. */
    val label: String
) {
    /** Alegria. */
    JOY("Alegria"),
    /** Ansiedade. */
    ANXIETY("Ansiedade"),
    /** Tristeza. */
    SADNESS("Tristeza"),
    /** Desânimo. */
    DISCOURAGEMENT("Desânimo"),
    /** Raiva. */
    ANGER("Raiva"),
    /** Medo. */
    FEAR("Medo"),
    /** Surpresa. */
    SURPRISE("Surpresa"),
    /** Vergonha. */
    EMBARRASSMENT("Vergonha"),
    /** Sono. */
    SLEEPINESS("Sono")
}

/** Emoção escolhida no formulário, guardada como texto. */
class EmotionSelection(
    /** Texto já salvo. Vazio quando o registro ainda não tem emoção. */
    savedValue: String? = null
) {
    /** Texto da emoção. Só muda por [select]. */
    var value: String = savedValue.orEmpty()
        private set

    /** Opção da lista que combina com o texto salvo. Nulo se o texto for desconhecido. */
    val selectedOption: EmotionOption?
        get() = EmotionOption.entries.firstOrNull { it.label.equals(value.trim(), ignoreCase = true) }

    /** Marca uma emoção da lista. */
    fun select(option: EmotionOption) {
        value = option.label
    }

    /** Diz se já existe algum texto de emoção. */
    fun isValid(): Boolean = value.isNotBlank()
}
