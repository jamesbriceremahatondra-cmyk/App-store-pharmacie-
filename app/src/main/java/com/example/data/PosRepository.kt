package com.example.data

import androidx.room.withTransaction
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Données représentant une ligne du panier dans la caisse
 */
data class CartLine(
    val product: ProductEntity,
    val chosenPriceTier: PriceTier = PriceTier.PRICE_1,
    val quantity: Int = 1,
    val posology: String = ""
) {
    val unitPrice: Long get() = chosenPriceTier.getPrice(product)
    val lineTotal: Long get() = unitPrice * quantity
}

class PosRepository(
    private val database: AppDatabase
) {
    private val productDao = database.productDao()
    private val receiptDao = database.receiptDao()

    val allProducts: Flow<List<ProductEntity>> = productDao.getAllProducts()
    val allReceipts: Flow<List<ReceiptWithItems>> = receiptDao.getAllReceiptsWithItems()
    val totalRevenue: Flow<Long> = receiptDao.getTotalRevenue()

    fun getReceiptsFiltered(startTime: Long?, endTime: Long?): Flow<List<ReceiptWithItems>> =
        receiptDao.getReceiptsFiltered(startTime, endTime)

    fun getTotalRevenueFiltered(startTime: Long?, endTime: Long?): Flow<Long> =
        receiptDao.getTotalRevenueFiltered(startTime, endTime)

    suspend fun getProductsPaged(query: String, limit: Int, offset: Int): List<ProductEntity> =
        withContext(Dispatchers.IO) {
            productDao.getProductsPaged(query, limit, offset)
        }

    suspend fun countProducts(query: String): Int =
        withContext(Dispatchers.IO) {
            productDao.countProductsFiltered(query)
        }

    fun searchProducts(query: String): Flow<List<ProductEntity>> =
        productDao.searchProducts(query)

    fun getReceiptById(id: Long): Flow<ReceiptWithItems?> =
        receiptDao.getReceiptWithItemsById(id)

    suspend fun saveProduct(product: ProductEntity) = withContext(Dispatchers.IO) {
        if (product.id == 0L) {
            productDao.insertProduct(product)
        } else {
            productDao.updateProduct(product)
        }
    }

    suspend fun deleteProduct(product: ProductEntity) = withContext(Dispatchers.IO) {
        productDao.deleteProduct(product)
    }

    suspend fun updateProductStock(productId: Long, newQuantity: Int) = withContext(Dispatchers.IO) {
        productDao.updateStock(productId, newQuantity)
    }

    /**
     * Importe une liste de produits issus d'un fichier Excel / CSV
     * Permet soit de remplacer le catalogue complet, soit de fusionner/mettre à jour les prix et stocks.
     */
    suspend fun importProducts(
        products: List<ProductEntity>,
        replaceAll: Boolean
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            if (replaceAll) {
                productDao.deleteAllProducts()
                productDao.insertProducts(products)
            } else {
                for (p in products) {
                    val existing = productDao.findByLibele(p.libele)
                    if (existing != null) {
                        productDao.updateProduct(
                            existing.copy(
                                quantite = p.quantite,
                                prix = p.prix,
                                prix2 = p.prix2,
                                prix3 = p.prix3,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    } else {
                        productDao.insertProduct(p)
                    }
                }
            }
        }
    }

    /**
     * Validation d'une vente en caisse :
     * 1. Décrémente / supprime les quantités vendues du stock disponible (Room SQL)
     * 2. Enregistre le reçu et ses lignes dans la base SQL
     */
    suspend fun completeSale(
        cartLines: List<CartLine>,
        amountPaid: Long,
        paymentMethod: String,
        customerName: String,
        customerFileNumber: String,
        customerPhone: String = "",
        note: String = ""
    ): Long = withContext(Dispatchers.IO) {
        if (cartLines.isEmpty()) throw IllegalArgumentException("Le panier est vide")
        if (customerName.isBlank() || customerFileNumber.isBlank()) {
            throw IllegalArgumentException("Le nom du client et le numéro de fichier sont obligatoires")
        }

        val totalAmount = cartLines.sumOf { it.lineTotal }
        val effectivePaid = if (amountPaid < totalAmount) totalAmount else amountPaid
        val changeDue = maxOf(0L, effectivePaid - totalAmount)
        val totalItemsCount = cartLines.sumOf { it.quantity }

        val receiptCount = receiptDao.countReceipts()
        val receiptNumber = Formatters.generateReceiptNumber(receiptCount + 1)

        val receipt = ReceiptEntity(
            receiptNumber = receiptNumber,
            timestamp = System.currentTimeMillis(),
            totalAmount = totalAmount,
            amountPaid = effectivePaid,
            changeDue = changeDue,
            paymentMethod = paymentMethod,
            itemCount = totalItemsCount,
            note = note,
            customerName = customerName.trim(),
            customerFileNumber = customerFileNumber.trim(),
            customerPhone = customerPhone.trim()
        )

        var createdReceiptId = 0L

        database.withTransaction {
            // 1. Insérer le reçu
            createdReceiptId = receiptDao.insertReceipt(receipt)

            // 2. Insérer les lignes du reçu avec posologie
            val receiptItems = cartLines.map { line ->
                ReceiptItemEntity(
                    receiptId = createdReceiptId,
                    productId = if (line.product.id > 0) line.product.id else null,
                    productLibele = line.product.libele,
                    chosenPriceTier = line.chosenPriceTier.name,
                    unitPrice = line.unitPrice,
                    quantity = line.quantity,
                    lineTotal = line.lineTotal,
                    posology = line.posology.trim()
                )
            }
            receiptDao.insertReceiptItems(receiptItems)

            // 3. Déduire les quantités du stock ("on supprime les quantités disponibles")
            for (line in cartLines) {
                if (line.product.id > 0) {
                    productDao.decrementStock(line.product.id, line.quantity)
                }
            }
        }

        createdReceiptId
    }

    suspend fun deleteReceipt(receipt: ReceiptEntity) = withContext(Dispatchers.IO) {
        receiptDao.deleteReceipt(receipt)
    }

    suspend fun resetToSampleData() = withContext(Dispatchers.IO) {
        database.withTransaction {
            productDao.deleteAllProducts()
            AppDatabase.populateInitialProducts(productDao)
        }
    }
}
