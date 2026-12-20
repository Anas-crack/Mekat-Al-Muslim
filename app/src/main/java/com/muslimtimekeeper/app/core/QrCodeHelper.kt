package com.muslimtimekeeper.app.core

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Pure ZXing QR Code generator & parser for instant Parent-Child Family Pairing.
 * Payload format: "MIQAT_FAMILY:<digits>"
 */
object QrCodeHelper {

    private const val PREFIX = "MIQAT_FAMILY:"

    fun buildFamilyPayload(familyCode: String): String = "$PREFIX${familyCode.trim()}"

    fun extractFamilyCode(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val trimmed = rawText.trim()
        val body = if (trimmed.startsWith(PREFIX, ignoreCase = true)) {
            trimmed.substring(PREFIX.length).trim()
        } else {
            trimmed
        }
        val digits = body.filter { it.isDigit() }
        return if (digits.length in 4..10) digits else null
    }

    fun generateFamilyQrBitmap(
        familyCode: String,
        sizePx: Int = 560,
        fgColor: Int = Color.parseColor("#0B4635"),
        bgColor: Int = Color.WHITE
    ): Bitmap? {
        return try {
            val payload = buildFamilyPayload(familyCode)
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 2
            )
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val w = matrix.width
            val h = matrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    pixels[offset + x] = if (matrix.get(x, y)) fgColor else bgColor
                }
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, w, 0, 0, w, h)
            }
        } catch (_: Exception) {
            null
        }
    }
}
