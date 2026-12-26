package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY libele COLLATE NOCASE ASC")
    fun getAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE libele LIKE '%' || :query || '%' ORDER BY libele COLLATE NOCASE ASC")
    fun searchProducts(query: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE libele = :libele LIMIT 1")
    suspend fun findByLibele(libele: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("UPDATE products SET quantite = :newQuantity, updatedAt = :timestamp WHERE id = :id")
    suspend fun updateStock(id: Long, newQuantity: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE products SET quantite = MAX(0, quantite - :quantitySold), updatedAt = :timestamp WHERE id = :id")
    suspend fun decrementStock(id: Long, quantitySold: Int, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM products")
    suspend fun deleteAllProducts()

    @Query("SELECT COUNT(*) FROM products")
    suspend fun countProducts(): Int

    @Query("SELECT * FROM products WHERE (:query = '' OR libele LIKE '%' || :query || '%') ORDER BY libele COLLATE NOCASE ASC LIMIT :limit OFFSET :offset")
    suspend fun getProductsPaged(query: String, limit: Int, offset: Int): List<ProductEntity>

    @Query("SELECT COUNT(*) FROM products WHERE (:query = '' OR libele LIKE '%' || :query || '%')")
    suspend fun countProductsFiltered(query: String): Int
}

@Dao
interface ReceiptDao {
    @Transaction
    @Query("SELECT * FROM receipts ORDER BY timestamp DESC")
    fun getAllReceiptsWithItems(): Flow<List<ReceiptWithItems>>

    @Transaction
    @Query("""
        SELECT * FROM receipts 
        WHERE (:startTime IS NULL OR timestamp >= :startTime) 
          AND (:endTime IS NULL OR timestamp <= :endTime) 
        ORDER BY timestamp DESC
    """)
    fun getReceiptsFiltered(startTime: Long?, endTime: Long?): Flow<List<ReceiptWithItems>>

    @Transaction
    @Query("SELECT * FROM receipts WHERE id = :id")
    fun getReceiptWithItemsById(id: Long): Flow<ReceiptWithItems?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(receipt: ReceiptEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceiptItems(items: List<ReceiptItemEntity>)

    @Delete
    suspend fun deleteReceipt(receipt: ReceiptEntity)

    @Query("SELECT COUNT(*) FROM receipts")
    suspend fun countReceipts(): Int

    @Query("SELECT COALESCE(SUM(totalAmount), 0) FROM receipts")
    fun getTotalRevenue(): Flow<Long>

    @Query("""
        SELECT COALESCE(SUM(totalAmount), 0) FROM receipts 
        WHERE (:startTime IS NULL OR timestamp >= :startTime) 
          AND (:endTime IS NULL OR timestamp <= :endTime)
    """)
    fun getTotalRevenueFiltered(startTime: Long?, endTime: Long?): Flow<Long>
}
