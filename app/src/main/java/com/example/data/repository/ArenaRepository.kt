package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.DepositRequestEntity
import com.example.data.local.LudoDao
import com.example.data.local.MatchRecordEntity
import com.example.data.local.WalletProfileEntity
import com.example.data.local.WalletTransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ArenaRepository(
    private val context: Context,
    private val dao: LudoDao
) {
    val profileFlow: Flow<WalletProfileEntity> = dao.observeProfile().map { it ?: WalletProfileEntity() }
    val depositRequestsFlow: Flow<List<DepositRequestEntity>> = dao.observeDepositRequests()
    val matchRecordsFlow: Flow<List<MatchRecordEntity>> = dao.observeMatchRecords()
    val transactionsFlow: Flow<List<WalletTransactionEntity>> = dao.observeTransactions()

    suspend fun ensureInitialized() = withContext(Dispatchers.IO) {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(WalletProfileEntity())
            dao.insertTransaction(
                WalletTransactionEntity(
                    title = "Starter Practice Coins",
                    subtitle = "Local device balance",
                    amountDelta = 500,
                    type = WalletTransactionEntity.TYPE_STARTER
                )
            )
        }
    }

    suspend fun updatePlayerName(name: String) = withContext(Dispatchers.IO) {
        ensureInitialized()
        dao.updatePlayerName(name.trim().ifEmpty { "Player 1" })
    }

    suspend fun updateOwnerPaymentDetails(ownerName: String, upiId: String) =
        withContext(Dispatchers.IO) {
            ensureInitialized()
            dao.updateOwnerPaymentDetails(
                ownerName = ownerName.trim().ifEmpty { "Ludo Arena Owner" },
                upiId = upiId.trim()
            )
        }

    suspend fun saveOwnerQrFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInitialized()
            val savedPath = copyUriToInternalStorage(uri, "owner_qr_${System.currentTimeMillis()}.jpg")
            dao.updateOwnerQrPath(savedPath, System.currentTimeMillis())
            savedPath
        }
    }

    suspend fun clearOwnerQr() = withContext(Dispatchers.IO) {
        ensureInitialized()
        dao.updateOwnerQrPath(null, 0L)
    }

    suspend fun submitDepositRequest(
        amount: Int,
        utrRef: String,
        screenshotUri: Uri?,
        note: String
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            require(amount >= 10) { "Minimum deposit is 10 coins." }
            require(utrRef.trim().length >= 4) { "Enter a valid UTR or reference ID." }
            ensureInitialized()
            val screenshotPath = screenshotUri?.let {
                copyUriToInternalStorage(it, "deposit_${System.currentTimeMillis()}.jpg")
            }
            dao.insertDepositRequest(
                DepositRequestEntity(
                    amount = amount,
                    utrRef = utrRef.trim(),
                    screenshotPath = screenshotPath,
                    note = note.trim(),
                    status = DepositRequestEntity.STATUS_PENDING
                )
            )
        }
    }

    suspend fun approveDeposit(requestId: Long, reviewNote: String = "Verified by owner"): Boolean =
        withContext(Dispatchers.IO) {
            dao.approveDepositAtomic(requestId, reviewNote.trim().ifEmpty { "Verified by owner" })
        }

    suspend fun rejectDeposit(requestId: Long, reviewNote: String = "Could not verify reference"): Boolean =
        withContext(Dispatchers.IO) {
            dao.rejectDepositAtomic(
                requestId,
                reviewNote.trim().ifEmpty { "Could not verify reference" }
            )
        }

    suspend fun startMatchCharge(tableName: String, stake: Int): Boolean =
        withContext(Dispatchers.IO) {
            ensureInitialized()
            dao.chargeEntryFeeAtomic(tableName, stake)
        }

    suspend fun finishMatch(
        tableName: String,
        opponentType: String,
        stake: Int,
        result: String
    ) = withContext(Dispatchers.IO) {
        ensureInitialized()
        dao.recordMatchResultAtomic(tableName, opponentType, stake, result)
    }

    private fun copyUriToInternalStorage(uri: Uri, fileName: String): String {
        val dir = File(context.filesDir, "arena_media").apply { mkdirs() }
        val target = File(dir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Could not read selected image.")
        return target.absolutePath
    }
}
