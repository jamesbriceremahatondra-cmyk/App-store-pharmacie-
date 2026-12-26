package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ProductEntity::class,
        ReceiptEntity::class,
        ReceiptItemEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun receiptDao(): ReceiptDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE receipts ADD COLUMN customerName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE receipts ADD COLUMN customerPhone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE receipt_items ADD COLUMN posology TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE receipts ADD COLUMN customerFileNumber TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_1_3 = object : Migration(1, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE receipts ADD COLUMN customerName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE receipts ADD COLUMN customerPhone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE receipts ADD COLUMN customerFileNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE receipt_items ADD COLUMN posology TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_receipts_timestamp ON receipts (timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_products_libele ON products (libele)")
            }
        }

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pos_ariary_database.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_1_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration()
                    .addCallback(DatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateInitialProducts(database.productDao())
                    }
                }
            }
        }

        /**
         * Données réelles initiales fournies par l'utilisateur
         */
        suspend fun populateInitialProducts(productDao: ProductDao) {
            val initialProducts = listOf(
                ProductEntity(libele = "ACT 6-13 ans", quantite = 7, prix = 1300, prix2 = 1400, prix3 = 1000),
                ProductEntity(libele = "ACT Ad", quantite = 1, prix = 2500, prix2 = 2800, prix3 = 1700),
                ProductEntity(libele = "Albenda 400mg", quantite = 422, prix = 1200, prix2 = 1500, prix3 = 1039),
                ProductEntity(libele = "Alerid sp 30ml", quantite = 0, prix = 5000, prix2 = 6000, prix3 = 2300),
                ProductEntity(libele = "Allopirunol", quantite = 565, prix = 300, prix2 = 400, prix3 = 162),
                ProductEntity(libele = "Consultation", quantite = 1, prix = 13000, prix2 = 13000, prix3 = 1),
                ProductEntity(libele = "Amino 100mg", quantite = 0, prix = 100, prix2 = 200, prix3 = 17),
                ProductEntity(libele = "Amoxy 250mg sp", quantite = 17, prix = 5890, prix2 = 6000, prix3 = 2640),
                ProductEntity(libele = "Amoxy 500mg", quantite = 1645, prix = 280, prix2 = 350, prix3 = 193),
                ProductEntity(libele = "Amoxyclanic 625mg", quantite = 286, prix = 1600, prix2 = 1900, prix3 = 824),
                ProductEntity(libele = "Ampi 500mg", quantite = 4170, prix = 300, prix2 = 350, prix3 = 141),
                ProductEntity(libele = "Anti-Acid cp", quantite = 4028, prix = 450, prix2 = 550, prix3 = 177),
                ProductEntity(libele = "Apdyl-H sp", quantite = 81, prix = 18000, prix2 = 18500, prix3 = 12500),
                ProductEntity(libele = "Azithromicyne 500mg cp", quantite = 231, prix = 4300, prix2 = 4500, prix3 = 2360)
            )
            productDao.insertProducts(initialProducts)
        }
    }
}
