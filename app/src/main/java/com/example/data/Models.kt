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
