package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LudoDao {

    @Query("SELECT * FROM wallet_profile WHERE id = 1")
    fun observeProfile(): Flow<WalletProfileEntity?>

    @Query("SELECT * FROM wallet_profile WHERE id = 1")
    suspend fun getProfileOnce(): WalletProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: WalletProfileEntity)

    @Query("UPDATE wallet_profile SET coinBalance = coinBalance + :delta WHERE id = 1")
    suspend fun adjustBalance(delta: Int)

    @Query("UPDATE wallet_profile SET matchesPlayed = matchesPlayed + 1, matchesWon = matchesWon + :wonIncrement WHERE id = 1")
    suspend fun incrementMatchStats(wonIncrement: Int)

    @Query("UPDATE wallet_profile SET playerName = :name WHERE id = 1")
    suspend fun updatePlayerName(name: String)

    @Query("UPDATE wallet_profile SET ownerName = :ownerName, upiId = :upiId WHERE id = 1")
    suspend fun updateOwnerPaymentDetails(ownerName: String, upiId: String)

    @Query("UPDATE wallet_profile SET qrImagePath = :path, qrUpdatedAt = :timestamp WHERE id = 1")
    suspend fun updateOwnerQrPath(path: String?, timestamp: Long)

    @Query("SELECT * FROM deposit_requests ORDER BY createdAt DESC")
    fun observeDepositRequests(): Flow<List<DepositRequestEntity>>

    @Query("SELECT * FROM deposit_requests WHERE id = :id")
    suspend fun getDepositById(id: Long): DepositRequestEntity?

    @Insert
    suspend fun insertDepositRequest(request: DepositRequestEntity): Long

    @Query("UPDATE deposit_requests SET status = :status, reviewedAt = :reviewedAt, note = :note WHERE id = :id")
    suspend fun updateDepositStatus(id: Long, status: String, reviewedAt: Long, note: String)

    @Query("SELECT * FROM match_records ORDER BY playedAt DESC")
    fun observeMatchRecords(): Flow<List<MatchRecordEntity>>

    @Insert
    suspend fun insertMatchRecord(record: MatchRecordEntity): Long

    @Query("SELECT * FROM wallet_transactions ORDER BY createdAt DESC")
    fun observeTransactions(): Flow<List<WalletTransactionEntity>>

    @Insert
    suspend fun insertTransaction(tx: WalletTransactionEntity): Long

    @Transaction
    suspend fun approveDepositAtomic(requestId: Long, reviewNote: String): Boolean {
        val req = getDepositById(requestId) ?: return false
        if (req.status != DepositRequestEntity.STATUS_PENDING) return false
        val now = System.currentTimeMillis()
        updateDepositStatus(requestId, DepositRequestEntity.STATUS_APPROVED, now, reviewNote)
        adjustBalance(req.amount)
        insertTransaction(
            WalletTransactionEntity(
                title = "QR Deposit Approved",
                subtitle = "Ref: ${req.utrRef}",
                amountDelta = req.amount,
                type = WalletTransactionEntity.TYPE_DEPOSIT,
                createdAt = now
            )
        )
        return true
    }

    @Transaction
    suspend fun rejectDepositAtomic(requestId: Long, reviewNote: String): Boolean {
        val req = getDepositById(requestId) ?: return false
        if (req.status != DepositRequestEntity.STATUS_PENDING) return false
        updateDepositStatus(
            id = requestId,
            status = DepositRequestEntity.STATUS_REJECTED,
            reviewedAt = System.currentTimeMillis(),
            note = reviewNote
        )
        return true
    }

    @Transaction
    suspend fun chargeEntryFeeAtomic(tableName: String, stake: Int): Boolean {
        if (stake <= 0) return true
        val profile = getProfileOnce() ?: return false
        if (profile.coinBalance < stake) return false
        adjustBalance(-stake)
        insertTransaction(
            WalletTransactionEntity(
                title = "Match Entry",
                subtitle = tableName,
                amountDelta = -stake,
                type = WalletTransactionEntity.TYPE_ENTRY_FEE
            )
        )
        return true
    }

    @Transaction
    suspend fun recordMatchResultAtomic(
        tableName: String,
        opponentType: String,
        stake: Int,
        result: String
    ) {
        val pot = stake * 2
        val won = result == MatchRecordEntity.RESULT_WIN
        val prize = if (won) pot else 0
        val coinsDelta = if (won) stake else -stake
        if (prize > 0) {
            adjustBalance(prize)
            insertTransaction(
                WalletTransactionEntity(
                    title = "Match Prize Won",
                    subtitle = tableName,
                    amountDelta = prize,
                    type = WalletTransactionEntity.TYPE_WIN_PRIZE
                )
            )
        }
        incrementMatchStats(if (won) 1 else 0)
        insertMatchRecord(
            MatchRecordEntity(
                tableName = tableName,
                opponentType = opponentType,
                stake = stake,
                pot = pot,
                result = result,
                coinsDelta = coinsDelta
            )
        )
    }
}
