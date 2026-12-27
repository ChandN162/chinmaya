package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.DepositRequestEntity
import com.example.data.local.MatchRecordEntity
import com.example.data.local.WalletProfileEntity
import com.example.data.local.WalletTransactionEntity
import com.example.data.repository.ArenaRepository
import com.example.game.LudoEngine
import com.example.game.LudoGameState
import com.example.game.LudoPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class ArenaTab {
    PLAY, WALLET, HISTORY, OWNER
}

data class StakeChallenge(
    val id: String,
    val title: String,
    val subtitle: String,
    val stake: Int,
    val tag: String
)

class ArenaViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ArenaRepository by lazy {
        val db = AppDatabase.getInstance(application)
        ArenaRepository(application, db.ludoDao())
    }

    val stakeChallenges: List<StakeChallenge> = listOf(
        StakeChallenge("quick_50", "Starter Table", "Great for warm-up games", 50, "Popular"),
        StakeChallenge("classic_100", "Classic Arena", "Fast-paced 2-player duel", 100, "Balanced"),
        StakeChallenge("pro_250", "Pro Duel", "Double the stakes", 250, "High Pot"),
        StakeChallenge("royal_500", "Royal Crown", "Top local challenge", 500, "Champion")
    )

    val profile: StateFlow<WalletProfileEntity> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WalletProfileEntity())

    val depositRequests: StateFlow<List<DepositRequestEntity>> = repository.depositRequestsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val matchRecords: StateFlow<List<MatchRecordEntity>> = repository.matchRecordsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<WalletTransactionEntity>> = repository.transactionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTab = MutableStateFlow(ArenaTab.PLAY)
    val selectedTab: StateFlow<ArenaTab> = _selectedTab.asStateFlow()

    private val _selectedVsBot = MutableStateFlow(true)
    val selectedVsBot: StateFlow<Boolean> = _selectedVsBot.asStateFlow()

    private val _activeGame = MutableStateFlow<LudoGameState?>(null)
    val activeGame: StateFlow<LudoGameState?> = _activeGame.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var turnJob: Job? = null
    private var matchSettled = false

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun selectTab(tab: ArenaTab) {
        _selectedTab.value = tab
    }

    fun selectMode(vsBot: Boolean) {
        _selectedVsBot.value = vsBot
    }

    fun startMatch(tableName: String, stake: Int, isVsBot: Boolean) {
        viewModelScope.launch {
            val charged = repository.startMatchCharge(tableName, stake)
            if (!charged) {
                _messages.tryEmit("Not enough coins! Add coins in the Wallet tab.")
                return@launch
            }
            matchSettled = false
            turnJob?.cancel()
            _activeGame.value = LudoGameState(
                tableName = tableName,
                isVsBot = isVsBot,
                stake = stake,
                statusMessage = "Tap the dice to roll!"
            )
        }
    }

    fun rollDice() {
        val current = _activeGame.value ?: return
        if (current.winner != null || current.isRolling || current.hasRolled) return
        if (current.isVsBot && current.currentPlayer == LudoPlayer.GREEN) return
        executeRollAnimation()
    }

    private fun executeRollAnimation() {
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            val initial = _activeGame.value ?: return@launch
            _activeGame.value = initial.copy(isRolling = true, statusMessage = "Rolling...")

            repeat(5) {
                delay(70)
                val s = _activeGame.value ?: return@launch
                _activeGame.value = s.copy(diceValue = Random.nextInt(1, 7))
            }

            val latest = _activeGame.value ?: return@launch
            val rolled = LudoEngine.applyRoll(latest)
            _activeGame.value = rolled

            if (rolled.movableTokenIds.isEmpty()) {
                delay(900)
                val afterPass = LudoEngine.passTurn(_activeGame.value ?: return@launch)
                _activeGame.value = afterPass
                maybeTriggerBotTurn()
            } else if (rolled.isVsBot && rolled.currentPlayer == LudoPlayer.GREEN) {
                delay(600)
                val pick = LudoEngine.pickBotMove(rolled)
                if (pick != null) {
                    performMove(pick)
                }
            } else if (rolled.movableTokenIds.size == 1 && !rolled.isRolling) {
                // Single legal move — keep it tappable for feel, player taps glowing pawn!
            }
        }
    }

    fun onTokenTapped(tokenId: Int) {
        val current = _activeGame.value ?: return
        if (current.winner != null || !current.hasRolled || current.isRolling) return
        if (current.isVsBot && current.currentPlayer == LudoPlayer.GREEN) return
        if (tokenId !in current.movableTokenIds) return
        performMove(tokenId)
    }

    private fun performMove(tokenId: Int) {
        val current = _activeGame.value ?: return
        val outcome = LudoEngine.applyMove(current, tokenId)
        _activeGame.value = outcome.newState

        val winner = outcome.newState.winner
        if (winner != null) {
            settleMatchIfNeeded(outcome.newState, winner)
        } else {
            maybeTriggerBotTurn()
        }
    }

    private fun maybeTriggerBotTurn() {
        val state = _activeGame.value ?: return
        if (state.winner != null) return
        if (state.isVsBot && state.currentPlayer == LudoPlayer.GREEN && !state.hasRolled && !state.isRolling) {
            turnJob?.cancel()
            turnJob = viewModelScope.launch {
                delay(650)
                executeRollAnimation()
            }
        }
    }

    private fun settleMatchIfNeeded(state: LudoGameState, winner: LudoPlayer) {
        if (matchSettled) return
        matchSettled = true
        viewModelScope.launch {
            val result = if (winner == LudoPlayer.RED) {
                MatchRecordEntity.RESULT_WIN
            } else {
                MatchRecordEntity.RESULT_LOSS
            }
            val opponentType = if (state.isVsBot) {
                MatchRecordEntity.OPPONENT_BOT
            } else {
                MatchRecordEntity.OPPONENT_LOCAL_2P
            }
            repository.finishMatch(state.tableName, opponentType, state.stake, result)
        }
    }

    fun forfeitAndExitMatch() {
        val state = _activeGame.value
        turnJob?.cancel()
        if (state != null && state.winner == null && !matchSettled) {
            matchSettled = true
            viewModelScope.launch {
                val opponentType = if (state.isVsBot) {
                    MatchRecordEntity.OPPONENT_BOT
                } else {
                    MatchRecordEntity.OPPONENT_LOCAL_2P
                }
                repository.finishMatch(
                    tableName = state.tableName,
                    opponentType = opponentType,
                    stake = state.stake,
                    result = MatchRecordEntity.RESULT_FORFEIT
                )
                _messages.tryEmit("Match exited. Entry fee forfeited.")
            }
        }
        _activeGame.value = null
    }

    fun exitFinishedMatch() {
        turnJob?.cancel()
        _activeGame.value = null
    }

    fun rematch() {
        val current = _activeGame.value ?: return
        startMatch(current.tableName, current.stake, current.isVsBot)
    }

    fun submitDeposit(
        amountText: String,
        utrRef: String,
        screenshotUri: Uri?,
        note: String,
        onSuccess: () -> Unit
    ) {
        val amount = amountText.trim().toIntOrNull()
        if (amount == null || amount < 10) {
            _messages.tryEmit("Enter a valid coin amount (minimum 10).")
            return
        }
        viewModelScope.launch {
            val result = repository.submitDepositRequest(amount, utrRef, screenshotUri, note)
            result.onSuccess {
                _messages.tryEmit("Deposit request submitted! Waiting for owner approval.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Could not submit deposit request.")
            }
        }
    }

    fun approveDeposit(requestId: Long) {
        viewModelScope.launch {
            val ok = repository.approveDeposit(requestId)
            _messages.tryEmit(if (ok) "Deposit approved and coins added!" else "Request already processed.")
        }
    }

    fun rejectDeposit(requestId: Long) {
        viewModelScope.launch {
            val ok = repository.rejectDeposit(requestId)
            _messages.tryEmit(if (ok) "Deposit request rejected." else "Request already processed.")
        }
    }

    fun saveOwnerQr(uri: Uri) {
        viewModelScope.launch {
            val res = repository.saveOwnerQrFromUri(uri)
            res.onSuccess {
                _messages.tryEmit("Owner QR scanner updated!")
            }.onFailure {
                _messages.tryEmit("Failed to save QR image.")
            }
        }
    }

    fun clearOwnerQr() {
        viewModelScope.launch {
            repository.clearOwnerQr()
            _messages.tryEmit("QR image reset to placeholder.")
        }
    }

    fun saveOwnerPaymentDetails(ownerName: String, upiId: String) {
        viewModelScope.launch {
            repository.updateOwnerPaymentDetails(ownerName, upiId)
            _messages.tryEmit("Owner payment details saved.")
        }
    }

    fun savePlayerName(name: String) {
        viewModelScope.launch {
            repository.updatePlayerName(name)
            _messages.tryEmit("Player name updated.")
        }
    }

    override fun onCleared() {
        turnJob?.cancel()
        super.onCleared()
    }
}
