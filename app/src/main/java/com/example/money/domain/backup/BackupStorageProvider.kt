package com.example.money.domain.backup

sealed class BackupStorageException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

class BackupStorageSizeLimitException(
    val maxBytes: Long,
    val actualBytes: Long?,
) : BackupStorageException(
    buildString {
        append("Backup exceeds the ")
        append(maxBytes)
        append("-byte size limit")
        actualBytes?.let {
            append(" (actual: ")
            append(it)
            append(" bytes)")
        }
    },
)

class BackupStorageAccessException(
    val operation: String,
    cause: Throwable,
) : BackupStorageException("Unable to $operation the selected backup document", cause)
