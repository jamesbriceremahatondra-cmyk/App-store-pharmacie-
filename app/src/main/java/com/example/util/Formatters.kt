package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val ariaryFormat: DecimalFormat = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.FRENCH).apply {
        groupingSeparator = ' '
    })

    /**
     * Formate un montant en Ariary (MGA) avec le suffixe Ar
     * Ex: 1300 -> "1 300 Ar"
     */
    fun formatAriary(amount: Long): String {
        return "${ariaryFormat.format(amount)} Ar"
    }

    /**
     * Formate un timestamp en date et heure lisible
     */
    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRENCH)
        return sdf.format(Date(timestamp))
    }

    fun formatDateOnly(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale.FRENCH)
        return sdf.format(Date(timestamp))
    }

    fun formatDateShort(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.FRENCH)
        return sdf.format(Date(timestamp))
    }

    fun formatTimeOnly(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.FRENCH)
        return sdf.format(Date(timestamp))
    }

    /**
     * Génère un numéro de ticket / reçu unique
     */
    fun generateReceiptNumber(seq: Int): String {
        val datePart = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        return "REC-$datePart-${String.format(Locale.US, "%04d", seq)}"
    }
}
