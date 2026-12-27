package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.DiceView
import com.example.game.LudoBoardCanvas
import com.example.game.LudoEngine
import com.example.game.LudoGameState
import com.example.game.LudoPlayer
import com.example.ui.components.formatCoins
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenSoft
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedSoft
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.SaffronGold

@Composable
fun LudoGameScreen(
    playerName: String,
    state: LudoGameState,
    onRollDice: () -> Unit,
    onTokenTapped: (Int) -> Unit,
    onForfeitExit: () -> Unit,
    onFinishedExit: () -> Unit,
    onRematch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showExitConfirm by remember { mutableStateOf(false) }

    BackHandler {
        if (state.winner != null) onFinishedExit() else showExitConfirm = true
    }

    val isRedTurn = state.currentPlayer == LudoPlayer.RED
    val isGreenTurn = state.currentPlayer == LudoPlayer.GREEN
    val canRedRoll = isRedTurn && !state.hasRolled && !state.isRolling && state.winner == null
    val canGreenRoll = !state.isVsBot && isGreenTurn && !state.hasRolled && !state.isRolling && state.winner == null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EmeraldDeep)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top match header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (state.winner != null) onFinishedExit() else showExitConfirm = true
                },
                modifier = Modifier.testTag("game_exit_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Exit match",
                    tint = Color.White
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = state.tableName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = if (state.isVsBot) "Quick Ludo • Vs Bot" else "Quick Ludo • 2 Players",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = GoldContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = SaffronGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatCoins(state.stake * 2),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = OnGoldContainer
                    )
                }
            }
        }

        // Opponent Card (Top — Green)
        PlayerHudCard(
            name = if (state.isVsBot) "Smart Bot" else "Player 2",
            finishedCount = state.finishedCount(LudoPlayer.GREEN),
            captures = state.greenCaptures,
            accent = LudoGreen,
            softBg = LudoGreenSoft,
            isActive = isGreenTurn,
            isBot = state.isVsBot,
            diceValue = if (isGreenTurn) state.diceValue else 6,
            isRolling = isGreenTurn && state.isRolling,
            diceEnabled = canGreenRoll,
            onRoll = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onRollDice()
            }
        )

        // Status banner + Ludo Board
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Text(
                    text = state.statusMessage,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }

            LudoBoardCanvas(
                state = state,
                onTokenTapped = { id ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTokenTapped(id)
                }
            )
        }

        // Player Card (Bottom — Red / You)
        PlayerHudCard(
            name = playerName,
            finishedCount = state.finishedCount(LudoPlayer.RED),
            captures = state.redCaptures,
            accent = LudoRed,
            softBg = LudoRedSoft,
            isActive = isRedTurn,
            isBot = false,
            diceValue = if (isRedTurn) state.diceValue else 6,
            isRolling = isRedTurn && state.isRolling,
            diceEnabled = canRedRoll,
            onRoll = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onRollDice()
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Leave Match?") },
            text = {
                Text(
                    "Leaving before the game ends forfeits your ${formatCoins(state.stake)} coin entry."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirm = false
                        onForfeitExit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LudoRed),
                    modifier = Modifier.testTag("confirm_forfeit_button")
                ) {
                    Text("Forfeit & Exit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Keep Playing") }
            }
        )
    }

    val winner = state.winner
    if (winner != null) {
        val redWon = winner == LudoPlayer.RED
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (redWon) SaffronGold else LudoGreen,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = if (redWon) "You Won!" else "${winner.label} Won",
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (redWon) {
                            "+${formatCoins(state.stake * 2)} coins added to your local wallet!"
                        } else {
                            "Better luck next time! Entry ${formatCoins(state.stake)} coins used."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Turns: ${state.turnNumber} • Captures: ${state.redCaptures} - ${state.greenCaptures}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onRematch,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.testTag("victory_rematch_button")
                ) {
                    Text("Play Again")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = onFinishedExit,
                    modifier = Modifier.testTag("victory_lobby_button")
                ) {
                    Text("Back to Lobby")
                }
            }
        )
    }
}

@Composable
private fun PlayerHudCard(
    name: String,
    finishedCount: Int,
    captures: Int,
    accent: Color,
    softBg: Color,
    isActive: Boolean,
    isBot: Boolean,
    diceValue: Int,
    isRolling: Boolean,
    diceEnabled: Boolean,
    onRoll: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) Color.White else Color.White.copy(alpha = 0.85f),
        border = BorderStroke(
            width = if (isActive) 2.5.dp else 1.dp,
            color = if (isActive) SaffronGold else Color.Transparent
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(softBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isBot) Icons.Rounded.SmartToy else Icons.Rounded.Person,
                        contentDescription = name,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent
                            ) {
                                Text(
                                    text = "TURN",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(LudoEngine.TOKENS_PER_PLAYER) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(if (idx < finishedCount) accent else softBg)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$finishedCount/4 home • $captures hit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            DiceView(
                value = diceValue,
                accentColor = accent,
                isRolling = isRolling,
                enabled = diceEnabled,
                onRoll = onRoll,
                size = 58.dp
            )
        }
    }
}
