package com.example.coach.data

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class CheatnyZnakResult(
    val rawValue: String,
    val gtin: String?,
    val serialNumber: String?,
    val expiryDate: String?,
    val batchNumber: String?
)

object CheatnyZnakScanner {

    /**
     * Запускает сканирование Data Matrix и возвращает распарсенный результат.
     * Использует GmsBarcodeScanning (ML Kit).
     */
    suspend fun scan(context: Context): CheatnyZnakResult? {
        return suspendCancellableCoroutine { continuation ->
            val scanner = GmsBarcodeScanning.getClient(context)
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    val raw = barcode.rawValue ?: ""
                    val parsed = parseDataMatrix(raw)
                    if (parsed != null) {
                        continuation.resume(parsed)
                    } else {
                        continuation.resume(null)
                    }
                }
                .addOnFailureListener {
                    continuation.resume(null)
                }
                .addOnCanceledListener {
                    continuation.resume(null)
                }
        }
    }

    /**
     * Парсит GS1 Data Matrix строку.
     * Пример: 0104601234567890215ABC123\u001D17250101
     */
    private fun parseDataMatrix(raw: String): CheatnyZnakResult? {
        if (raw.isBlank()) return null

        // GS1 разделитель — символ 0x1D (Group Separator)
        val gs = "\u001D"
        val parts = raw.split(gs)

        var gtin: String? = null
        var serial: String? = null
        var expiry: String? = null
        var batch: String? = null

        for (part in parts) {
            // AI (01) — GTIN, 14 цифр
            if (part.startsWith("01") && part.length >= 16) {
                gtin = part.substring(2, 16)
            }
            // AI (21) — серийный номер
            if (part.startsWith("21") && part.length > 2) {
                serial = part.substring(2)
            }
            // AI (17) — срок годности (ГГММДД)
            if (part.startsWith("17") && part.length >= 8) {
                expiry = part.substring(2, 8)
            }
            // AI (10) — номер партии
            if (part.startsWith("10") && part.length > 2) {
                batch = part.substring(2)
            }
        }

        return CheatnyZnakResult(
            rawValue = raw,
            gtin = gtin,
            serialNumber = serial,
            expiryDate = expiry,
            batchNumber = batch
        )
    }
}
