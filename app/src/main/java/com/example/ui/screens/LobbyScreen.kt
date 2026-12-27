package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.WalletProfileEntity
import com.example.ui.components.LocalModeBanner
import com.example.ui.components.WalletCoinPill
import com.example.ui.components.formatCoins
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.SaffronGold
import com.example.ui.viewmodel.StakeChallenge

@Composable
fun LobbyScreen(
    profile: WalletProfileEntity,
    challenges: List<StakeChallenge>,
    selectedVsBot: Boolean,
    pendingDepositCount: Int,
    onModeChanged: (Boolean) -> Unit,
    onStartMatch: (tableName: String, stake: Int, isVsBot: Boolean) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenOwner: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Welcome, ${profile.playerName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                WalletCoinPill(
                    coins = profile.coinBalance,
                    onAddClick = onOpenWallet
                )
            }
        }

        // Local mode honesty banner
        item {
            LocalModeBanner(
                text = stringResource(R.string.local_mode_banner)
            )
        }

        // Hero Ludo Banner
        item {
            HeroMatchCard(
                onQuickPlay = { onStartMatch("Quick Ludo", 50, selectedVsBot) },
                onCreateTable = { showCreateDialog = true }
            )
        }

        // Pending deposit reminder chip for owner
        if (pendingDepositCount > 0) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pending_deposits_banner")
                        .clickable(onClick = onOpenOwner),
                    shape = RoundedCornerShape(14.dp),
                    color = GoldContainer,
                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$pendingDepositCount pending deposit request(s) to review",
                            style = MaterialTheme.typography.labelLarge,
                            color = OnGoldContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Review",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldPrimary
                        )
                    }
                }
            }
        }

        // Quick Stats row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatCard(
                    label = "Matches",
                    value = profile.matchesPlayed.toString(),
                    icon = Icons.Rounded.Casino,
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    label = "Wins",
                    value = profile.matchesWon.toString(),
                    icon = Icons.Rounded.EmojiEvents,
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    label = "Win Rate",
                    value = if (profile.matchesPlayed == 0) "0%"
                    else "${(profile.matchesWon * 100) / profile.matchesPlayed}%",
                    icon = Icons.Rounded.MonetizationOn,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Opponent Mode Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Choose Opponent",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeToggleCard(
                        title = "Vs Bot",
                        subtitle = "Instant solo match",
                        icon = Icons.Rounded.SmartToy,
                        selected = selectedVsBot,
                        onClick = { onModeChanged(true) },
                        testTag = "mode_vs_bot",
                        modifier = Modifier.weight(1f)
                    )
                    ModeToggleCard(
                        title = "2 Players",
                        subtitle = "Pass & play here",
                        icon = Icons.Rounded.Group,
                        selected = !selectedVsBot,
                        onClick = { onModeChanged(false) },
                        testTag = "mode_2_player",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Entry stake list header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select Table",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("create_custom_table_text_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Custom")
                }
            }
        }

        items(challenges, key = { it.id }) { challenge ->
            StakeChallengeCard(
                challenge = challenge,
                isVsBot = selectedVsBot,
                canAfford = profile.coinBalance >= challenge.stake,
                onPlay = { onStartMatch(challenge.title, challenge.stake, selectedVsBot) },
                onAddCoins = onOpenWallet
            )
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    if (showCreateDialog) {
        CreateCustomTableDialog(
            balance = profile.coinBalance,
            defaultVsBot = selectedVsBot,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, stake, vsBot ->
                showCreateDialog = false
                onStartMatch(name, stake, vsBot)
            }
        )
    }
}

@Composable
private fun HeroMatchCard(
    onQuickPlay: () -> Unit,
    onCreateTable: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ludo_hero)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(22.dp))
    ) {
        AsyncImage(
            model = R.drawable.img_ludo_hero,
            contentDescription = "Ludo Arena board illustration",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            EmeraldDeep.copy(alpha = 0.94f),
                            EmeraldDeep.copy(alpha = 0.72f),
                            EmeraldDeep.copy(alpha = 0.25f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = SaffronGold.copy(alpha = 0.95f)
            ) {
                Text(
                    text = "QUICK LUDO • 1v1",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = OnGoldContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.fillMaxWidth(0.72f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onQuickPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SaffronGold,
                        contentColor = OnGoldContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("hero_play_now_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.btn_play_now))
                }
                OutlinedButton(
                    onClick = onCreateTable,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("hero_create_table_button")
                ) {
                    Text(stringResource(R.string.btn_create_table))
                }
            }
        }
    }
}

@Composable
private fun MiniStatCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModeToggleCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (selected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StakeChallengeCard(
    challenge: StakeChallenge,
    isVsBot: Boolean,
    canAfford: Boolean,
    onPlay: () -> Unit,
    onAddCoins: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = challenge.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = if (isVsBot) "VS BOT" else "2P",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "Entry ${formatCoins(challenge.stake)} • Win ${formatCoins(challenge.stake * 2)} coins",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = LudoGreen
                )
                Text(
                    text = challenge.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Button(
                onClick = if (canAfford) onPlay else onAddCoins,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canAfford) EmeraldPrimary else SaffronGold,
                    contentColor = if (canAfford) Color.White else OnGoldContainer
                ),
                modifier = Modifier.testTag("play_challenge_${challenge.id}")
            ) {
                Text(if (canAfford) "Play ${challenge.stake}" else "Add Coins")
            }
        }
    }
}

@Composable
private fun CreateCustomTableDialog(
    balance: Int,
    defaultVsBot: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, Int, Boolean) -> Unit
) {
    var tableName by remember { mutableStateOf("Friendly Match") }
    var stakeText by remember { mutableStateOf("100") }
    var vsBot by remember { mutableStateOf(defaultVsBot) }
    val stake = stakeText.toIntOrNull() ?: 0
    val isValid = tableName.isNotBlank() && stake in 10..balance

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Table") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = tableName,
                    onValueChange = { tableName = it },
                    label = { Text("Table Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stakeText,
                    onValueChange = { stakeText = it.filter(Char::isDigit) },
                    label = { Text("Entry Coins (min 10, max $balance)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Winning pot: ${formatCoins(stake * 2)} coins",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModeToggleCard(
                        title = "Vs Bot",
                        subtitle = "Solo",
                        icon = Icons.Rounded.SmartToy,
                        selected = vsBot,
                        onClick = { vsBot = true },
                        testTag = "dialog_mode_bot",
                        modifier = Modifier.weight(1f)
                    )
                    ModeToggleCard(
                        title = "2P Local",
                        subtitle = "Same phone",
                        icon = Icons.Rounded.Group,
                        selected = !vsBot,
                        onClick = { vsBot = false },
                        testTag = "dialog_mode_2p",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(tableName.trim(), stake, vsBot) },
                enabled = isValid,
                modifier = Modifier.testTag("confirm_create_table_button")
            ) {
                Text("Start Match")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
