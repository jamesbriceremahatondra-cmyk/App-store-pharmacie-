package com.example.data

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Relation entre un Reçu et l'ensemble de ses lignes de vente
 */
data class ReceiptWithItems(
    @Embedded
    val receipt: ReceiptEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "receiptId"
    )
    val items: List<ReceiptItemEntity>
)

/**
 * Paliers de prix disponibles pour chaque produit
 */
enum class PriceTier(val label: String, val shortLabel: String) {
    PRICE_1("Prix 1", "P1"),
    PRICE_2("Prix 2", "P2"),
    PRICE_3("Prix 3", "P3");

    fun getPrice(product: ProductEntity): Long = when (this) {
        PRICE_1 -> product.prix
        PRICE_2 -> product.prix2
        PRICE_3 -> product.prix3
    }

    companion object {
        fun fromKey(key: String): PriceTier = when (key) {
            "PRIX_2", "PRICE_2" -> PRICE_2
            "PRIX_3", "PRICE_3" -> PRICE_3
            else -> PRICE_1
        }
    }
}

/**
 * Raccourcis et filtres par date pour l'historique des reçus
 */
enum class DateFilterShortcut(val label: String) {
    ALL("Tous"),
    TODAY("Aujourd'hui"),
    LAST_7_DAYS("7 derniers jours"),
    THIS_MONTH("Ce mois-ci"),
    CUSTOM("Personnalisé");

    fun calculateTimestamps(customRange: Pair<Long?, Long?>): Pair<Long?, Long?> {
        return when (this) {
            ALL -> Pair(null, null)
            TODAY -> {
                val start = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.timeInMillis
                val end = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 23)
                    set(java.util.Calendar.MINUTE, 59)
                    set(java.util.Calendar.SECOND, 59)
                    set(java.util.Calendar.MILLISECOND, 999)
                }.timeInMillis
                Pair(start, end)
            }
            LAST_7_DAYS -> {
                val start = java.util.Calendar.getInstance().apply {
                    add(java.util.Calendar.DAY_OF_YEAR, -6)
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.timeInMillis
                val end = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 23)
                    set(java.util.Calendar.MINUTE, 59)
                    set(java.util.Calendar.SECOND, 59)
                    set(java.util.Calendar.MILLISECOND, 999)
                }.timeInMillis
                Pair(start, end)
            }
            THIS_MONTH -> {
                val start = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.DAY_OF_MONTH, 1)
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.timeInMillis
                val end = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.DAY_OF_MONTH, getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
                    set(java.util.Calendar.HOUR_OF_DAY, 23)
                    set(java.util.Calendar.MINUTE, 59)
                    set(java.util.Calendar.SECOND, 59)
                    set(java.util.Calendar.MILLISECOND, 999)
                }.timeInMillis
                Pair(start, end)
            }
            CUSTOM -> customRange
        }
    }
}

