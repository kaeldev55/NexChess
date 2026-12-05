package com.nexchess.app.ui.board

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexchess.domain.chess.Game
import com.nexchess.domain.chess.GameStatus
import com.nexchess.domain.chess.Move
import com.nexchess.domain.chess.PieceType
import com.nexchess.domain.chess.Square
import com.nexchess.domain.position.PositionRepository
import com.nexchess.domain.settings.SettingsRepository
import com.nexchess.domain.settings.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class BoardUiState(
    val game: Game,
    val selected: Square? = null,
    val targets: Set<Square> = emptySet(),
    /** The four moves awaiting a promotion choice, or empty. */
    val promotionChoices: List<Move> = emptyList(),
    val flipped: Boolean = false,
    val settings: UserSettings = UserSettings(),
) {
    val checkedSquare: Square?
        get() = if (game.status == GameStatus.CHECK || game.status == GameStatus.CHECKMATE) {
            game.position.kingSquare(game.position.sideToMove)
        } else {
            null
        }
}

class BoardViewModel(
    private val positions: PositionRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    /** UI-only state, tied to the game it was made in so it cannot go stale. */
    private data class Interaction(
        val game: Game? = null,
        val selected: Square? = null,
        val promotionChoices: List<Move> = emptyList(),
    )

    private val interaction = MutableStateFlow(Interaction())
    private val flipped = MutableStateFlow(false)

    val uiState: StateFlow<BoardUiState> = combine(
        positions.game,
        interaction,
        flipped,
        settingsRepository.settings,
    ) { game, current, isFlipped, settings ->
        val valid = current.takeIf { it.game === game } ?: Interaction()
        BoardUiState(
            game = game,
            selected = valid.selected,
            targets = game.legalMoves.filter { it.from == valid.selected }.map { it.to }.toSet(),
            promotionChoices = valid.promotionChoices,
            flipped = isFlipped,
            settings = settings,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        BoardUiState(positions.game.value),
    )

    fun onSquareClick(square: Square) {
        val game = positions.game.value
        val selected = interaction.value.takeIf { it.game === game }?.selected
        val matching = game.legalMoves.filter { it.from == selected && it.to == square }
        when {
            matching.size == 1 -> play(matching.single())
            matching.size > 1 ->
                interaction.value = Interaction(game, selected, promotionChoices = matching)
            square != selected && game.position[square]?.color == game.position.sideToMove ->
                interaction.value = Interaction(game, square)
            else -> clearSelection()
        }
    }

    fun onPromotionChosen(type: PieceType) {
        interaction.value.promotionChoices.firstOrNull { it.promotion == type }?.let(::play)
    }

    fun clearSelection() {
        interaction.value = Interaction()
    }

    fun undo() = positions.undo()

    fun reset() {
        clearSelection()
        positions.reset()
    }

    fun flip() {
        flipped.value = !flipped.value
    }

    fun loadFen(fen: String): String? = positions.loadFen(fen).exceptionOrNull()?.message

    private fun play(move: Move) {
        clearSelection()
        positions.play(move)
    }
}
