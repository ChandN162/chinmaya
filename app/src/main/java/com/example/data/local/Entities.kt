package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wallet_profile")
data class WalletProfileEntity(
    @PrimaryKey val id: Int = 1,
    val playerName: String = "Player 1",
    val coinBalance: Int = 500,
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val ownerName: String = "Ludo Arena Owner",
    val upiId: String = "",
    val qrImagePath: String? = null,
    val qrUpdatedAt: Long = 0L
)

@Entity(tableName = "deposit_requests")
data class DepositRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Int,
    val utrRef: String,
    val screenshotPath: String? = null,
    val note: String = "",
    val status: String = STATUS_PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_APPROVED = "APPROVED"
        const val STATUS_REJECTED = "REJECTED"
    }
}

@Entity(tableName = "match_records")
data class MatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tableName: String,
    val opponentType: String,
    val stake: Int,
    val pot: Int,
    val result: String,
    val coinsDelta: Int,
    val playedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val OPPONENT_BOT = "BOT"
        const val OPPONENT_LOCAL_2P = "LOCAL_2P"
        const val RESULT_WIN = "WIN"
        const val RESULT_LOSS = "LOSS"
        const val RESULT_FORFEIT = "FORFEIT"
    }
}

@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String,
    val amountDelta: Int,
    val type: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_DEPOSIT = "DEPOSIT"
        const val TYPE_ENTRY_FEE = "ENTRY_FEE"
        const val TYPE_WIN_PRIZE = "WIN_PRIZE"
        const val TYPE_STARTER = "STARTER"
    }
}
