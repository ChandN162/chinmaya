package com.example.game

import kotlin.random.Random

enum class LudoPlayer(val label: String, val startRingIndex: Int) {
    RED("You (Red)", 0),
    GREEN("Opponent (Green)", 26);

    fun opponent(): LudoPlayer = if (this == RED) GREEN else RED
}

data class GridPos(val row: Float, val col: Float)

data class LudoToken(
    val id: Int,
    val owner: LudoPlayer,
    /** -1 = inside home base, 0..50 = outer ring offset from player's start, 51..55 = home lane, 56 = finished */
    val step: Int
) {
    val isInBase: Boolean get() = step == -1
    val isFinished: Boolean get() = step == LudoEngine.FINISH_STEP
    val isOnOuterRing: Boolean get() = step in 0..50

    fun ringIndex(): Int? = if (isOnOuterRing) (owner.startRingIndex + step) % 52 else null
}

data class LudoGameState(
    val tableName: String = "Quick Match",
    val isVsBot: Boolean = true,
    val stake: Int = 50,
    val tokens: List<LudoToken> = LudoEngine.initialTokens(),
    val currentPlayer: LudoPlayer = LudoPlayer.RED,
    val diceValue: Int = 6,
    val hasRolled: Boolean = false,
    val isRolling: Boolean = false,
    val movableTokenIds: List<Int> = emptyList(),
    val statusMessage: String = "Tap the dice to roll!",
    val winner: LudoPlayer? = null,
    val redCaptures: Int = 0,
    val greenCaptures: Int = 0,
    val lastCaptured: Boolean = false,
    val turnNumber: Int = 1
) {
    fun finishedCount(player: LudoPlayer): Int = tokens.count { it.owner == player && it.isFinished }
    fun baseCount(player: LudoPlayer): Int = tokens.count { it.owner == player && it.isInBase }
}

data class MoveOutcome(
    val newState: LudoGameState,
    val movedTokenOwner: LudoPlayer,
    val capturedEnemy: Boolean,
    val reachedHome: Boolean,
    val extraTurn: Boolean
)

object LudoEngine {
    const val FINISH_STEP = 56
    const val TOKENS_PER_PLAYER = 4

    val OUTER_RING: List<Pair<Int, Int>> = listOf(
        // Red arm going up (0..4)
        13 to 6, 12 to 6, 11 to 6, 10 to 6, 9 to 6,
        // Left arm bottom going left (5..10)
        8 to 5, 8 to 4, 8 to 3, 8 to 2, 8 to 1, 8 to 0,
        // Left edge going up (11..12)
        7 to 0, 6 to 0,
        // Left arm top going right (13..17)
        6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5,
        // Top arm left going up (18..23)
        5 to 6, 4 to 6, 3 to 6, 2 to 6, 1 to 6, 0 to 6,
        // Top edge going right (24..25)
        0 to 7, 0 to 8,
        // Top arm right going down (26..30) — Green start is 26
        1 to 8, 2 to 8, 3 to 8, 4 to 8, 5 to 8,
        // Right arm top going right (31..36)
        6 to 9, 6 to 10, 6 to 11, 6 to 12, 6 to 13, 6 to 14,
        // Right edge going down (37..38)
        7 to 14, 8 to 14,
        // Right arm bottom going left (39..43)
        8 to 13, 8 to 12, 8 to 11, 8 to 10, 8 to 9,
        // Bottom arm right going down (44..49)
        9 to 8, 10 to 8, 11 to 8, 12 to 8, 13 to 8, 14 to 8,
        // Bottom edge going left (50..51)
        14 to 7, 14 to 6
    )

    val SAFE_RING_INDICES: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    val RED_HOME_LANE: List<Pair<Int, Int>> = listOf(
        13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7
    )

    val GREEN_HOME_LANE: List<Pair<Int, Int>> = listOf(
        1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7
    )

    val RED_BASE_SLOTS: List<GridPos> = listOf(
        GridPos(10.7f, 1.7f),
        GridPos(10.7f, 3.3f),
        GridPos(12.3f, 1.7f),
        GridPos(12.3f, 3.3f)
    )

    val GREEN_BASE_SLOTS: List<GridPos> = listOf(
        GridPos(1.7f, 10.7f),
        GridPos(1.7f, 12.3f),
        GridPos(3.3f, 10.7f),
        GridPos(3.3f, 12.3f)
    )

    fun initialTokens(): List<LudoToken> {
        // Start with 1 token already on start square for snappy, exciting play from Turn 1
        return listOf(
            LudoToken(id = 0, owner = LudoPlayer.RED, step = 0),
            LudoToken(id = 1, owner = LudoPlayer.RED, step = -1),
            LudoToken(id = 2, owner = LudoPlayer.RED, step = -1),
            LudoToken(id = 3, owner = LudoPlayer.RED, step = -1),
            LudoToken(id = 4, owner = LudoPlayer.GREEN, step = 0),
            LudoToken(id = 5, owner = LudoPlayer.GREEN, step = -1),
            LudoToken(id = 6, owner = LudoPlayer.GREEN, step = -1),
            LudoToken(id = 7, owner = LudoPlayer.GREEN, step = -1)
        )
    }

    fun tokenGridPosition(token: LudoToken): GridPos {
        val localIndex = token.id % TOKENS_PER_PLAYER
        return when {
            token.isInBase -> {
                if (token.owner == LudoPlayer.RED) RED_BASE_SLOTS[localIndex]
                else GREEN_BASE_SLOTS[localIndex]
            }
            token.isOnOuterRing -> {
                val (r, c) = OUTER_RING[token.ringIndex()!!]
                GridPos(r.toFloat(), c.toFloat())
            }
            token.step in 51..55 -> {
                val lane = if (token.owner == LudoPlayer.RED) RED_HOME_LANE else GREEN_HOME_LANE
                val (r, c) = lane[token.step - 51]
                GridPos(r.toFloat(), c.toFloat())
            }
            else -> {
                // Finished cluster inside player's center triangle
                val offset = (localIndex - 1.5f) * 0.28f
                if (token.owner == LudoPlayer.RED) GridPos(7.9f, 7f + offset)
                else GridPos(6.1f, 7f + offset)
            }
        }
    }

    fun canMove(token: LudoToken, dice: Int): Boolean {
        if (token.isFinished) return false
        return if (token.isInBase) dice == 6 else token.step + dice <= FINISH_STEP
    }

    fun movableTokens(state: LudoGameState, dice: Int): List<Int> {
        return state.tokens
            .filter { it.owner == state.currentPlayer && canMove(it, dice) }
            .map { it.id }
    }

    fun applyRoll(state: LudoGameState, rolledValue: Int = Random.nextInt(1, 7)): LudoGameState {
        val movable = movableTokens(state, rolledValue)
        val message = when {
            movable.isEmpty() -> "No move for $rolledValue — passing turn"
            movable.size == 1 && rolledValue == 6 -> "Rolled a 6! Bonus turn after move."
            rolledValue == 6 -> "Rolled a 6! Tap a glowing pawn."
            else -> "Rolled $rolledValue — tap a glowing pawn."
        }
        return state.copy(
            diceValue = rolledValue,
            hasRolled = true,
            isRolling = false,
            movableTokenIds = movable,
            statusMessage = message,
            lastCaptured = false
        )
    }

    fun passTurn(state: LudoGameState): LudoGameState {
        val next = state.currentPlayer.opponent()
        return state.copy(
            currentPlayer = next,
            hasRolled = false,
            isRolling = false,
            movableTokenIds = emptyList(),
            statusMessage = if (state.isVsBot && next == LudoPlayer.GREEN) {
                "Opponent is rolling..."
            } else {
                "${next.label}'s turn — roll dice!"
            },
            turnNumber = state.turnNumber + 1
        )
    }

    fun applyMove(state: LudoGameState, tokenId: Int): MoveOutcome {
        val target = state.tokens.firstOrNull { it.id == tokenId }
            ?: return MoveOutcome(state, state.currentPlayer, false, false, false)
        if (!canMove(target, state.diceValue) || target.owner != state.currentPlayer) {
            return MoveOutcome(state, state.currentPlayer, false, false, false)
        }

        val newStep = if (target.isInBase) 0 else target.step + state.diceValue
        var movedToken = target.copy(step = newStep)
        val reachedHome = newStep == FINISH_STEP
        var captured = false

        val newRing = movedToken.ringIndex()
        val updatedTokens = state.tokens.map { token ->
            when {
                token.id == movedToken.id -> movedToken
                newRing != null &&
                    newRing !in SAFE_RING_INDICES &&
                    token.owner != movedToken.owner &&
                    token.ringIndex() == newRing -> {
                    captured = true
                    token.copy(step = -1)
                }
                else -> token
            }
        }

        val redCap = state.redCaptures + if (captured && state.currentPlayer == LudoPlayer.RED) 1 else 0
        val greenCap = state.greenCaptures + if (captured && state.currentPlayer == LudoPlayer.GREEN) 1 else 0

        val didWin = updatedTokens.count { it.owner == state.currentPlayer && it.isFinished } == TOKENS_PER_PLAYER
        val extraTurn = !didWin && (state.diceValue == 6 || captured || reachedHome)

        val nextPlayer = if (didWin || extraTurn) state.currentPlayer else state.currentPlayer.opponent()
        val message = when {
            didWin -> "${state.currentPlayer.label} wins the match!"
            captured -> "Captured! Bonus roll for ${state.currentPlayer.label}!"
            reachedHome -> "Home! Bonus roll for ${state.currentPlayer.label}!"
            extraTurn -> "Rolled 6! Roll again!"
            state.isVsBot && nextPlayer == LudoPlayer.GREEN -> "Opponent's turn..."
            else -> "${nextPlayer.label}'s turn — roll dice!"
        }

        val nextState = state.copy(
            tokens = updatedTokens,
            currentPlayer = nextPlayer,
            hasRolled = false,
            isRolling = false,
            movableTokenIds = emptyList(),
            statusMessage = message,
            winner = if (didWin) state.currentPlayer else null,
            redCaptures = redCap,
            greenCaptures = greenCap,
            lastCaptured = captured,
            turnNumber = if (extraTurn) state.turnNumber else state.turnNumber + 1
        )
        return MoveOutcome(nextState, target.owner, captured, reachedHome, extraTurn)
    }

    /** Smart heuristic bot choice: finish > capture > exit base > safe square > farthest progress */
    fun pickBotMove(state: LudoGameState): Int? {
        val movable = state.movableTokenIds
        if (movable.isEmpty()) return null
        if (movable.size == 1) return movable.first()

        val enemyRings = state.tokens
            .filter { it.owner != state.currentPlayer && it.isOnOuterRing }
            .mapNotNull { it.ringIndex() }
            .toSet()

        return movable.maxByOrNull { id ->
            val token = state.tokens.first { it.id == id }
            val nextStep = if (token.isInBase) 0 else token.step + state.diceValue
            val nextRing = if (nextStep in 0..50) (token.owner.startRingIndex + nextStep) % 52 else null

            var score = nextStep * 2
            if (nextStep == FINISH_STEP) score += 1000
            if (nextRing != null && nextRing !in SAFE_RING_INDICES && nextRing in enemyRings) score += 500
            if (token.isInBase) score += 320
            if (nextRing != null && nextRing in SAFE_RING_INDICES) score += 120
            if (nextStep in 51..55) score += 150
            score
        }
    }
}
