package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.DepositRequestEntity
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.LudoGameScreen
import com.example.ui.screens.OwnerScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LudoArenaTheme
import com.example.ui.viewmodel.ArenaTab
import com.example.ui.viewmodel.ArenaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LudoArenaTheme {
                LudoArenaApp()
            }
        }
    }
}

@Composable
fun LudoArenaApp(viewModel: ArenaViewModel = viewModel()) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val deposits by viewModel.depositRequests.collectAsStateWithLifecycle()
    val matches by viewModel.matchRecords.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedVsBot by viewModel.selectedVsBot.collectAsStateWithLifecycle()
    val activeGame by viewModel.activeGame.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val pendingDepositCount = remember(deposits) {
        deposits.count { it.status == DepositRequestEntity.STATUS_PENDING }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val currentGame = activeGame
    if (currentGame != null) {
        LudoGameScreen(
            playerName = profile.playerName,
            state = currentGame,
            onRollDice = viewModel::rollDice,
            onTokenTapped = viewModel::onTokenTapped,
            onForfeitExit = viewModel::forfeitAndExitMatch,
            onFinishedExit = viewModel::exitFinishedMatch,
            onRematch = viewModel::rematch
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                NavigationBarItem(
                    selected = selectedTab == ArenaTab.PLAY,
                    onClick = { viewModel.selectTab(ArenaTab.PLAY) },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == ArenaTab.PLAY) Icons.Rounded.Casino else Icons.Outlined.Casino,
                            contentDescription = stringResource(R.string.tab_play)
                        )
                    },
                    label = { Text(stringResource(R.string.tab_play)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = EmeraldPrimary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.testTag("nav_tab_play")
                )
                NavigationBarItem(
                    selected = selectedTab == ArenaTab.WALLET,
                    onClick = { viewModel.selectTab(ArenaTab.WALLET) },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == ArenaTab.WALLET) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet,
                            contentDescription = stringResource(R.string.tab_wallet)
                        )
                    },
                    label = { Text(stringResource(R.string.tab_wallet)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = EmeraldPrimary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.testTag("nav_tab_wallet")
                )
                NavigationBarItem(
                    selected = selectedTab == ArenaTab.HISTORY,
                    onClick = { viewModel.selectTab(ArenaTab.HISTORY) },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == ArenaTab.HISTORY) Icons.Rounded.History else Icons.Outlined.History,
                            contentDescription = stringResource(R.string.tab_history)
                        )
                    },
                    label = { Text(stringResource(R.string.tab_history)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = EmeraldPrimary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.testTag("nav_tab_history")
                )
                NavigationBarItem(
                    selected = selectedTab == ArenaTab.OWNER,
                    onClick = { viewModel.selectTab(ArenaTab.OWNER) },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (pendingDepositCount > 0) {
                                    Badge { Text(pendingDepositCount.toString()) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selectedTab == ArenaTab.OWNER) Icons.Rounded.AdminPanelSettings else Icons.Outlined.AdminPanelSettings,
                                contentDescription = stringResource(R.string.tab_owner)
                            )
                        }
                    },
                    label = { Text(stringResource(R.string.tab_owner)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = EmeraldPrimary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.testTag("nav_tab_owner")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                ArenaTab.PLAY -> LobbyScreen(
                    profile = profile,
                    challenges = viewModel.stakeChallenges,
                    selectedVsBot = selectedVsBot,
                    pendingDepositCount = pendingDepositCount,
                    onModeChanged = viewModel::selectMode,
                    onStartMatch = viewModel::startMatch,
                    onOpenWallet = { viewModel.selectTab(ArenaTab.WALLET) },
                    onOpenOwner = { viewModel.selectTab(ArenaTab.OWNER) }
                )
                ArenaTab.WALLET -> WalletScreen(
                    profile = profile,
                    depositRequests = deposits,
                    onSubmitDeposit = viewModel::submitDeposit,
                    onOpenOwnerSetup = { viewModel.selectTab(ArenaTab.OWNER) }
                )
                ArenaTab.HISTORY -> HistoryScreen(
                    matchRecords = matches,
                    transactions = transactions
                )
                ArenaTab.OWNER -> OwnerScreen(
                    profile = profile,
                    depositRequests = deposits,
                    onUploadQr = viewModel::saveOwnerQr,
                    onClearQr = viewModel::clearOwnerQr,
                    onSaveOwnerDetails = viewModel::saveOwnerPaymentDetails,
                    onSavePlayerName = viewModel::savePlayerName,
                    onApproveDeposit = viewModel::approveDeposit,
                    onRejectDeposit = viewModel::rejectDeposit
                )
            }
        }
    }
}
