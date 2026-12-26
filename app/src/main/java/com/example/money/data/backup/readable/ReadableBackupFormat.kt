package com.example.money.data.backup.readable

enum class ReadableBackupFormat(
    val extension: String,
    val mimeType: String,
) {
    PDF("pdf", "application/pdf"),
    TXT("txt", "text/plain"),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    ;

    companion object {
        val importMimeTypes: Array<String> = arrayOf(
            PDF.mimeType,
            TXT.mimeType,
            "text/plain",
            "application/json",
            XLSX.mimeType,
            "application/vnd.ms-excel",
            "application/octet-stream",
            "*/*",
        )

        fun fromFileName(fileName: String?): ReadableBackupFormat? {
            val name = fileName?.substringAfterLast('/')?.lowercase().orEmpty()
            return entries.firstOrNull { name.endsWith(".${it.extension}") }
        }

        fun detect(bytes: ByteArray, fileName: String? = null): ReadableBackupFormat {
            fromFileName(fileName)?.let { return it }
            if (bytes.size >= 4 && bytes[0] == '%'.code.toByte() &&
                bytes[1] == 'P'.code.toByte() &&
                bytes[2] == 'D'.code.toByte() &&
                bytes[3] == 'F'.code.toByte()
            ) {
                return PDF
            }
            if (bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) {
                return XLSX
            }
            return TXT
        }
    }
}
