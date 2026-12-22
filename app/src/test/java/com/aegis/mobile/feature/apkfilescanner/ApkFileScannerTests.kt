package com.aegis.mobile.feature.apkfilescanner

import com.aegis.mobile.feature.apkfilescanner.domain.FileInspector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkFileScannerTests {

    private val fileInspector = FileInspector(contentResolver = null)

    @Test
    fun testHeaderMagicBytesDetection() {
        // JPEG
        val jpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        assertEquals("JPEG Image", fileInspector.detectHeaderType(jpegBytes, 4))

        // PNG
        val pngBytes = byteArrayOf(0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte(), 0x0D.toByte(), 0x0A.toByte(), 0x1A.toByte(), 0x0A.toByte())
        assertEquals("PNG Image", fileInspector.detectHeaderType(pngBytes, 8))

        // PDF
        val pdfBytes = byteArrayOf(0x25.toByte(), 0x50.toByte(), 0x44.toByte(), 0x46.toByte())
        assertEquals("PDF Document", fileInspector.detectHeaderType(pdfBytes, 4))

        // ZIP / APK
        val zipBytes = byteArrayOf(0x50.toByte(), 0x4B.toByte(), 0x03.toByte(), 0x04.toByte())
        assertEquals("ZIP Archive / APK", fileInspector.detectHeaderType(zipBytes, 4))

        // DEX
        val dexBytes = byteArrayOf(0x64.toByte(), 0x65.toByte(), 0x78.toByte(), 0x0A.toByte())
        assertEquals("DEX Bytecode", fileInspector.detectHeaderType(dexBytes, 4))

        // Unknown
        val unknownBytes = byteArrayOf(0x00, 0x01, 0x02, 0x03)
        assertEquals("Unknown / Other", fileInspector.detectHeaderType(unknownBytes, 4))
    }

    @Test
    fun testDoubleExtensionDetection() {
        assertTrue(fileInspector.hasDoubleExtension("photo.jpg.apk"))
        assertTrue(fileInspector.hasDoubleExtension("document.pdf.exe"))
        assertTrue(fileInspector.hasDoubleExtension("invoice.txt.scr"))
        assertFalse(fileInspector.hasDoubleExtension("image.png"))
        assertFalse(fileInspector.hasDoubleExtension("application.apk"))
    }
}
