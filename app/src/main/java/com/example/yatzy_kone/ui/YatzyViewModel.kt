package com.example.yatzy_kone.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.yatzy.solver.Category
import com.example.yatzy.solver.EvTable
import com.example.yatzy.solver.GameState
import com.example.yatzy.solver.TurnAdvice
import com.example.yatzy.solver.YatzyAdvisor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val EV_TABLE_ASSET = "yatzy_ev.bin"

/** A category the player has already filled in. */
data class ScoredCategory(val category: Category, val score: Int)

data class UiState(
    val loading: Boolean = true,
    val error: String? = null,
    val game: GameState = GameState(),
    /** The five dice on the table; null means "not entered yet". */
    val dice: List<Int?> = List(5) { null },
    val throwNumber: Int = 1,
    val advice: TurnAdvice? = null,
    val filled: List<ScoredCategory> = emptyList(),
    /** Set after the last category is scored so the UI can celebrate. */
    val finished: Boolean = false,
) {
    val diceEntered: Boolean get() = dice.all { it != null }
    val rerollsRemaining: Int get() = 3 - throwNumber
    val scoreOf: Map<Category, Int> get() = filled.associate { it.category to it.score }
}

class YatzyViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var advisor: YatzyAdvisor? = null

    init {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    getApplication<Application>().assets.open(EV_TABLE_ASSET).use { EvTable.read(it) }
                }
            }
            result.onSuccess { table ->
                advisor = YatzyAdvisor(table)
                _state.update { it.copy(loading = false) }
                refreshAdvice()
            }.onFailure { error ->
                _state.update {
                    it.copy(loading = false, error = "Could not load the solver table: ${error.message}")
                }
            }
        }
    }

    fun setDie(slot: Int, value: Int) {
        _state.update { current ->
            current.copy(dice = current.dice.toMutableList().also { it[slot] = value })
        }
        refreshAdvice()
    }

    /** Fills the first empty slot, or overwrites the last one when the dice are full. */
    fun enterDie(value: Int) {
        val slot = _state.value.dice.indexOfFirst { it == null }
        setDie(if (slot >= 0) slot else 4, value)
    }

    fun clearDie(slot: Int) {
        _state.update { current ->
            current.copy(dice = current.dice.toMutableList().also { it[slot] = null }, advice = null)
        }
    }

    fun clearDice() {
        _state.update { it.copy(dice = List(5) { null }, advice = null) }
    }

    fun setThrowNumber(throwNumber: Int) {
        _state.update { it.copy(throwNumber = throwNumber.coerceIn(1, 3)) }
        refreshAdvice()
    }

    /**
     * Advances to the next throw, pre-filling the dice the solver said to keep so the
     * player only has to type in the ones they actually rerolled.
     */
    fun nextThrow() {
        val current = _state.value
        if (current.throwNumber >= 3) return
        val kept = current.advice?.bestKeep?.keptDice.orEmpty()
        _state.update {
            it.copy(
                throwNumber = it.throwNumber + 1,
                dice = List(5) { slot -> kept.getOrNull(slot) },
                advice = null,
            )
        }
        refreshAdvice()
    }

    fun score(category: Category, score: Int) {
        val current = _state.value
        if (current.game.isUsed(category)) return
        val next = current.game.withScore(category, score)
        _state.update {
            it.copy(
                game = next,
                filled = it.filled + ScoredCategory(category, score),
                dice = List(5) { null },
                throwNumber = 1,
                advice = null,
                finished = next.isComplete,
            )
        }
    }

    fun undo() {
        val current = _state.value
        if (current.filled.isEmpty()) return
        val remaining = current.filled.dropLast(1)
        _state.update {
            it.copy(
                game = remaining.fold(GameState()) { acc, e -> acc.withScore(e.category, e.score) },
                filled = remaining,
                dice = List(5) { null },
                throwNumber = 1,
                advice = null,
                finished = false,
            )
        }
    }

    fun newGame() {
        _state.update {
            UiState(loading = false, game = GameState(), dice = List(5) { null })
        }
    }

    /** Expected final score from where the game stands, before this turn's dice. */
    fun expectedFinalScore(): Float? = advisor?.expectedFinalScore(_state.value.game)

    private fun refreshAdvice() {
        val solver = advisor ?: return
        val current = _state.value
        if (current.game.isComplete || !current.diceEntered) {
            if (current.advice != null) _state.update { it.copy(advice = null) }
            return
        }
        val dice = current.dice.map { it!! }.toIntArray()
        val advice = solver.advise(current.game, dice, current.rerollsRemaining)
        _state.update { it.copy(advice = advice) }
    }
}
