package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entité Produit avec support multi-tarifs (Prix 1, Prix 2, Prix 3)
 * et gestion des quantités disponibles en stock.
 */
@Entity(
    tableName = "products",
    indices = [Index(value = ["libele"])]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val libele: String,
    val quantite: Int,   // Stock disponible
    val prix: Long,      // Prix 1 en Ariary (MGA)
    val prix2: Long,     // Prix 2 en Ariary (MGA)
    val prix3: Long,     // Prix 3 en Ariary (MGA)
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Entité Reçu (Historique de vente) stocké dans la base SQL
 */
@Entity(
    tableName = "receipts",
    indices = [Index(value = ["timestamp"])]
)
data class ReceiptEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val receiptNumber: String, // ex: "REC-20260910-001"
    val timestamp: Long = System.currentTimeMillis(),
    val totalAmount: Long,     // Total en Ariary
    val amountPaid: Long,      // Montant remis par le client en Ariary
    val changeDue: Long,       // Monnaie rendue en Ariary
    val paymentMethod: String, // Espèces, À crédit, etc.
    val itemCount: Int,        // Nombre total d'articles vendus
    val note: String = "",
    val customerName: String = "",       // Nom du client (obligatoire à la vente)
    val customerFileNumber: String = "", // Numéro de fichier du client (ex: 37/26J, obligatoire à la vente)
    val customerPhone: String = ""       // Numéro de téléphone du client (facultatif / historique)
)

/**
 * Entité Ligne de reçu liée au reçu SQL
 */
@Entity(
    tableName = "receipt_items",
    foreignKeys = [
        ForeignKey(
            entity = ReceiptEntity::class,
            parentColumns = ["id"],
            childColumns = ["receiptId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["receiptId"])]
)
data class ReceiptItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val receiptId: Long,
    val productId: Long?,
    val productLibele: String,
    val chosenPriceTier: String, // "PRIX_1", "PRIX_2", "PRIX_3"
    val unitPrice: Long,         // Prix unitaire appliqué en Ariary
    val quantity: Int,          // Quantité vendue
    val lineTotal: Long,        // Total de la ligne en Ariary
    val posology: String = ""   // Posologie par article (facultatif)
)
