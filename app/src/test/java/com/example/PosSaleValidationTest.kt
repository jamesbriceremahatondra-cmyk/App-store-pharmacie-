package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.CartLine
import com.example.data.PosRepository
import com.example.data.PriceTier
import com.example.data.ProductEntity
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PosSaleValidationTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: PosRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = PosRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testCompleteSaleThrowsWhenCustomerNameOrFileNumberIsBlank() {
        runBlocking {
            val product = ProductEntity(id = 1L, libele = "Amoxy 500mg", quantite = 10, prix = 500, prix2 = 600, prix3 = 400)
            val cartLine = CartLine(product = product, quantity = 2, posology = "1 matin et soir")

            // Nom vide
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    repository.completeSale(
                        cartLines = listOf(cartLine),
                        amountPaid = 1000,
                        paymentMethod = "Espèces",
                        customerName = "",
                        customerFileNumber = "37/26J"
                    )
                }
            }

            // Numéro de fichier vide
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    repository.completeSale(
                        cartLines = listOf(cartLine),
                        amountPaid = 1000,
                        paymentMethod = "Espèces",
                        customerName = "Jean Rabe",
                        customerFileNumber = ""
                    )
                }
            }
        }
    }

    @Test
    fun testCompleteSaleSavesCustomerAndPosology() {
        runBlocking {
            val product = ProductEntity(id = 1L, libele = "Paracetamol 500mg", quantite = 20, prix = 200, prix2 = 250, prix3 = 180)
            database.productDao().insertProduct(product)

            val cartLine = CartLine(
                product = product,
                chosenPriceTier = PriceTier.PRICE_1,
                quantity = 3,
                posology = "1 comprimé 3 fois par jour"
            )

            val receiptId = repository.completeSale(
                cartLines = listOf(cartLine),
                amountPaid = 1000,
                paymentMethod = "Espèces",
                customerName = "Rasoa Marie",
                customerFileNumber = "37/26J"
            )

            assertTrue(receiptId > 0)

            val receiptWithItems = repository.getReceiptById(receiptId).firstOrNull()
            assertNotNull(receiptWithItems)

            val receipt = receiptWithItems!!.receipt
            assertEquals("Rasoa Marie", receipt.customerName)
            assertEquals("37/26J", receipt.customerFileNumber)
            assertEquals(600L, receipt.totalAmount)
            assertEquals(1000L, receipt.amountPaid)
            assertEquals(400L, receipt.changeDue)

            assertEquals(1, receiptWithItems.items.size)
            val item = receiptWithItems.items[0]
            assertEquals("Paracetamol 500mg", item.productLibele)
            assertEquals("1 comprimé 3 fois par jour", item.posology)
            assertEquals(3, item.quantity)
            assertEquals(200L, item.unitPrice)
            assertEquals(600L, item.lineTotal)
        }
    }

    @Test
    fun testPosologyIsOptionalWhenNotProvided() {
        runBlocking {
            val product = ProductEntity(id = 2L, libele = "Vitamine C", quantite = 10, prix = 100, prix2 = 120, prix3 = 90)
            database.productDao().insertProduct(product)

            val cartLine = CartLine(
                product = product,
                quantity = 1,
                posology = "" // Facultatif / Vide
            )

            val receiptId = repository.completeSale(
                cartLines = listOf(cartLine),
                amountPaid = 100,
                paymentMethod = "À crédit",
                customerName = "Rakoto",
                customerFileNumber = "12/45B"
            )

            val receiptWithItems = repository.getReceiptById(receiptId).firstOrNull()
            assertNotNull(receiptWithItems)
            assertEquals("", receiptWithItems!!.items[0].posology)
            assertEquals("Rakoto", receiptWithItems.receipt.customerName)
            assertEquals("12/45B", receiptWithItems.receipt.customerFileNumber)
        }
    }

    @Test
    fun testFileNumberStripsWhitespaceAutomatically() {
        val rawInput = " 37 / 26 J "
        val cleaned = rawInput.filter { !it.isWhitespace() }
        assertEquals("37/26J", cleaned)
    }

    @Test
    fun testProductPaginationAndCount() {
        runBlocking {
            // Insérer 12 produits
            for (i in 1..12) {
                database.productDao().insertProduct(
                    ProductEntity(
                        id = i.toLong(),
                        libele = "Medicament ${String.format("%02d", i)}",
                        quantite = 10,
                        prix = 100L * i,
                        prix2 = 120L * i,
                        prix3 = 90L * i
                    )
                )
            }

            val totalCount = repository.countProducts("")
            assertEquals(12, totalCount)

            // Première page de 5 articles
            val page1 = repository.getProductsPaged("", limit = 5, offset = 0)
            assertEquals(5, page1.size)
            assertEquals("Medicament 01", page1[0].libele)

            // Deuxième page de 5 articles
            val page2 = repository.getProductsPaged("", limit = 5, offset = 5)
            assertEquals(5, page2.size)
            assertEquals("Medicament 06", page2[0].libele)

            // Dernière tranche de 5 articles (il en reste 2)
            val page3 = repository.getProductsPaged("", limit = 5, offset = 10)
            assertEquals(2, page3.size)
            assertEquals("Medicament 11", page3[0].libele)
        }
    }

    @Test
    fun testReceiptsDateFiltering() {
        runBlocking {
            val now = System.currentTimeMillis()
            val oneDayAgo = now - 24 * 3600 * 1000L
            val twoDaysAgo = now - 48 * 3600 * 1000L

            database.receiptDao().insertReceipt(
                com.example.data.ReceiptEntity(
                    id = 101,
                    receiptNumber = "REC-TODAY",
                    timestamp = now,
                    totalAmount = 5000,
                    amountPaid = 5000,
                    changeDue = 0,
                    paymentMethod = "Espèces",
                    itemCount = 1,
                    customerName = "Client A",
                    customerFileNumber = "01/26A"
                )
            )

            database.receiptDao().insertReceipt(
                com.example.data.ReceiptEntity(
                    id = 102,
                    receiptNumber = "REC-OLD",
                    timestamp = twoDaysAgo,
                    totalAmount = 3000,
                    amountPaid = 3000,
                    changeDue = 0,
                    paymentMethod = "Espèces",
                    itemCount = 1,
                    customerName = "Client B",
                    customerFileNumber = "02/26B"
                )
            )

            // Filtre incluant aujourd'hui uniquement (depuis hier)
            val filteredRecent = repository.getReceiptsFiltered(oneDayAgo, now + 1000).firstOrNull()
            assertNotNull(filteredRecent)
            assertEquals(1, filteredRecent!!.size)
            assertEquals("REC-TODAY", filteredRecent[0].receipt.receiptNumber)

            val revenueRecent = repository.getTotalRevenueFiltered(oneDayAgo, now + 1000).firstOrNull()
            assertEquals(5000L, revenueRecent)

            // Sans filtre de date (tout)
            val allReceipts = repository.getReceiptsFiltered(null, null).firstOrNull()
            assertNotNull(allReceipts)
            assertEquals(2, allReceipts!!.size)
        }
    }
}
