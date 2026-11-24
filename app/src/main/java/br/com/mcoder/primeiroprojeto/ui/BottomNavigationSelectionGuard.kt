package br.com.mcoder.primeiroprojeto.ui

/** Evita que a barra inferior troque a tela duas vezes quando o código marca a aba. */
class BottomNavigationSelectionGuard {
    /** Verdadeiro enquanto uma troca feita pelo código está acontecendo. */
    private var isProgrammaticSelectionInProgress = false

    /** Diz se o toque da pessoa deve trocar a tela. Durante a troca automática, não. */
    fun shouldHandleSelection(): Boolean = !isProgrammaticSelectionInProgress

    /** Roda uma troca de aba sem deixar o listener reagir no meio. */
    fun runProgrammaticUpdate(update: () -> Unit) {
        if (isProgrammaticSelectionInProgress) {
            return
        }

        isProgrammaticSelectionInProgress = true
        try {
            update()
        } finally {
            isProgrammaticSelectionInProgress = false
        }
    }
}
