package com.aditya.moneyish.core.export

import android.content.Context
import android.util.Log
import com.aditya.moneyish.BuildConfig
import com.aditya.moneyish.core.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

data class AutoBackupSnapshot(
    val file: File,
    val timestamp: Long,
    val sizeBytes: Long,
    val transactionCount: Int,
    val isEncrypted: Boolean = true,
)

class AutoBackupManager(
    private val context: Context,
    private val backupManager: BackupManager,
    private val settingsRepository: SettingsRepository,
) {
    companion object {
        const val TAG = "AutoBackupManager"
        const val BACKUP_DIR = "auto_backups"
        const val MAX_RETENTION = 3 // Keep rolling last 3 backup files
        const val FILE_PREFIX = "moneyish_autobackup_"
        const val FILE_EXTENSION = ".mbak"
    }

    val backupDir: File
        get() = File(context.filesDir, BACKUP_DIR).apply { if (!exists()) mkdirs() }

    suspend fun performAutoBackup(): Result<AutoBackupSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val enabled = settingsRepository.observeAutoBackupEnabled().first()
            if (!enabled) {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Auto backup is disabled. Skipping.")
                }
                error("Auto backup is disabled")
            }

            val backup = backupManager.buildBackup()
            val json = BackupCodec.encode(backup)
            val encryptedBytes = BackupCrypto.encrypt(json.toByteArray(Charsets.UTF_8))

            val timestamp = System.currentTimeMillis()
            val txCount = backup.transactions.size
            val file = File(backupDir, "${FILE_PREFIX}${timestamp}_${txCount}${FILE_EXTENSION}")
            file.writeBytes(encryptedBytes)

            // Update timestamps
            settingsRepository.setLastAutoBackupTimestamp(timestamp)
            settingsRepository.setLastBackupTimestamp(timestamp)

            // Prune old snapshots
            pruneSnapshots()

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Auto backup completed successfully: ${file.name} (${encryptedBytes.size} bytes)")
            }
            AutoBackupSnapshot(
                file = file,
                timestamp = timestamp,
                sizeBytes = file.length(),
                transactionCount = txCount,
                isEncrypted = true,
            )
        }
    }

    suspend fun checkAndRunIfNeeded(): Boolean = withContext(Dispatchers.IO) {
        val enabled = settingsRepository.observeAutoBackupEnabled().first()
        if (!enabled) return@withContext false

        val lastBackup = settingsRepository.observeLastAutoBackupTimestamp().first()
        val now = System.currentTimeMillis()
        val oneDayMillis = 24 * 60 * 60 * 1000L

        if (lastBackup == null || (now - lastBackup) >= oneDayMillis) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Running scheduled auto backup (last backup: $lastBackup, now: $now)")
            }
            performAutoBackup().isSuccess
        } else {
            false
        }
    }

    fun listSnapshots(): List<AutoBackupSnapshot> {
        val dir = backupDir
        if (!dir.exists()) return emptyList()

        pruneSnapshots()

        return dir.listFiles { file -> file.isFile && file.name.startsWith(FILE_PREFIX) }
            ?.mapNotNull { file ->
                val nameWithoutExt = file.name.removePrefix(FILE_PREFIX).removeSuffix(FILE_EXTENSION)
                val parts = nameWithoutExt.split("_")
                val timestamp = parts.getOrNull(0)?.toLongOrNull() ?: file.lastModified()
                val txCount = parts.getOrNull(1)?.toIntOrNull() ?: 0
                val sample = runCatching {
                    file.inputStream().use { it.readNBytes(BackupCrypto.MIN_ENCRYPTED_BYTES) }
                }.getOrNull()
                val isEncrypted = sample != null && BackupCrypto.isEncrypted(sample)
                AutoBackupSnapshot(
                    file = file,
                    timestamp = timestamp,
                    sizeBytes = file.length(),
                    transactionCount = txCount,
                    isEncrypted = isEncrypted,
                )
            }
            ?.sortedByDescending { it.timestamp }
            ?: emptyList()
    }

    suspend fun restoreSnapshot(file: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(file.exists()) { "Backup file does not exist: ${file.absolutePath}" }
            val rawBytes = file.readBytes()
            val decryptedBytes = BackupCrypto.decrypt(rawBytes)
            val jsonText = decryptedBytes.toString(Charsets.UTF_8)
            backupManager.restore(jsonText)
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Restored snapshot successfully: ${file.name}")
            }
            Unit
        }
    }

    private fun pruneSnapshots() {
        val files = backupDir.listFiles { file -> file.isFile && file.name.startsWith(FILE_PREFIX) }
            ?.sortedByDescending { file ->
                val nameWithoutExt = file.name.removePrefix(FILE_PREFIX).removeSuffix(FILE_EXTENSION)
                val parts = nameWithoutExt.split("_")
                parts.getOrNull(0)?.toLongOrNull() ?: file.lastModified()
            } ?: return

        if (files.size > MAX_RETENTION) {
            files.drop(MAX_RETENTION).forEach { oldFile ->
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Pruning old auto backup: ${oldFile.name}")
                }
                oldFile.delete()
            }
        }
    }
}
