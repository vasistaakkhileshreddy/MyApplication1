package com.aegis.mobile.feature.apkfilescanner.domain

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.aegis.mobile.feature.apkfilescanner.model.FileInspectionReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.security.MessageDigest

class FileInspector(
    private val contentResolver: ContentResolver? = null
) {

    suspend fun inspectFile(uri: Uri): FileInspectionReport = withContext(Dispatchers.IO) {
        val resolver = contentResolver ?: throw IllegalStateException("ContentResolver not provided")
        var fileName = "unknown_file"
        var fileSize = 0L

        resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIndex >= 0) fileName = cursor.getString(nameIndex) ?: "unknown_file"
                if (sizeIndex >= 0) fileSize = cursor.getLong(sizeIndex)
            }
        }

        val headerBytes = ByteArray(12)
        var bytesRead = 0
        val sha256Digest = MessageDigest.getInstance("SHA-256")

        resolver.openInputStream(uri)?.use { inputStream ->
            // Read header
            bytesRead = inputStream.read(headerBytes)

            // Read remaining in chunks for SHA-256 and size
            val buffer = ByteArray(8192)
            // Reset or re-read? Since we consumed first bytesRead, let's hash headerBytes first
            if (bytesRead > 0) {
                sha256Digest.update(headerBytes, 0, bytesRead)
            }
            var total = bytesRead.toLong().coerceAtLeast(0L)
            var read: Int
            while (inputStream.read(buffer).also { read = it } != -1) {
                if (read > 0) {
                    sha256Digest.update(buffer, 0, read)
                    total += read
                }
            }
            if (fileSize <= 0) fileSize = total
        }

        val sha256Hex = sha256Digest.digest().joinToString("") { "%02x".format(it) }.lowercase()
        val detectedHeader = detectHeaderType(headerBytes, bytesRead)
        val flags = mutableListOf<String>()

        // Check double extension
        val lowerName = fileName.lowercase()
        if (hasDoubleExtension(lowerName)) {
            flags.add("Double extension detected (e.g. suspicious masking such as .jpg.apk)")
        }

        // Check extension mismatch
        val extension = lowerName.substringAfterLast('.', "")
        if (extension.isNotEmpty() && detectedHeader != "Unknown / Other") {
            val isMismatch = when (extension) {
                "jpg", "jpeg" -> detectedHeader != "JPEG Image"
                "png" -> detectedHeader != "PNG Image"
                "pdf" -> detectedHeader != "PDF Document"
                "apk", "zip", "jar" -> detectedHeader != "ZIP Archive / APK" && detectedHeader != "DEX Bytecode"
                else -> false
            }
            if (isMismatch) {
                flags.add("Extension mismatch: file extension is '.$extension' but header bytes indicate '$detectedHeader'.")
            }
        }

        FileInspectionReport(
            fileName = fileName,
            fileSize = fileSize,
            reportedType = contentResolver.getType(uri) ?: "application/octet-stream",
            sha256 = sha256Hex,
            flags = flags,
            detectedHeaderType = detectedHeader
        )
    }

    fun detectHeaderType(header: ByteArray, length: Int): String {
        if (length < 2) return "Unknown / Other"

        // JPEG: FF D8 FF
        if (length >= 3 && header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()) {
            return "JPEG Image"
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (length >= 4 && header[0] == 0x89.toByte() && header[1] == 0x50.toByte() && header[2] == 0x4E.toByte() && header[3] == 0x47.toByte()) {
            return "PNG Image"
        }
        // PDF: %PDF (25 50 44 46)
        if (length >= 4 && header[0] == 0x25.toByte() && header[1] == 0x50.toByte() && header[2] == 0x44.toByte() && header[3] == 0x46.toByte()) {
            return "PDF Document"
        }
        // ZIP / APK / JAR: PK (50 4B 03 04)
        if (length >= 4 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() && header[2] == 0x03.toByte() && header[3] == 0x04.toByte()) {
            return "ZIP Archive / APK"
        }
        // DEX: dex\n (64 65 78 0A)
        if (length >= 4 && header[0] == 0x64.toByte() && header[1] == 0x65.toByte() && header[2] == 0x78.toByte() && header[3] == 0x0A.toByte()) {
            return "DEX Bytecode"
        }
        // ELF: \x7FELF (7F 45 4C 46)
        if (length >= 4 && header[0] == 0x7F.toByte() && header[1] == 0x45.toByte() && header[2] == 0x4C.toByte() && header[3] == 0x46.toByte()) {
            return "ELF Binary"
        }

        return "Unknown / Other"
    }

    fun hasDoubleExtension(fileName: String): Boolean {
        val parts = fileName.split('.')
        if (parts.size < 3) return false
        val commonDangerous = setOf("apk", "exe", "bat", "scr", "sh", "jar", "dex")
        val last = parts.last()
        val secondLast = parts[parts.size - 2]
        return commonDangerous.contains(last) && (secondLast == "jpg" || secondLast == "png" || secondLast == "pdf" || secondLast == "txt" || secondLast == "doc" || secondLast == "docx")
    }
}
