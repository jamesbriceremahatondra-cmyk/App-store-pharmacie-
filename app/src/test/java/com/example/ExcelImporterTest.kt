package com.example

import com.example.util.ExcelImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExcelImporterTest {

    @Test
    fun testStandardTsvImport() {
        val data = """
            libele	quantite	prix	prix2	prix3
            ACT 6-13 ans	7	1300	1400	1000
            ACT Ad	1	2500	2800	1700
            Albenda 400mg	422	1200	1500	1039
        """.trimIndent()

        val result = ExcelImporter.importFromText(data)
        assertTrue(result.success)
        assertEquals(3, result.products.size)

        val p1 = result.products[0]
        assertEquals("ACT 6-13 ans", p1.libele)
        assertEquals(7, p1.quantite)
        assertEquals(1300L, p1.prix)
        assertEquals(1400L, p1.prix2)
        assertEquals(1000L, p1.prix3)
    }

    @Test
    fun testImportWithIdColumnDoesNotUseIdAsLibele() {
        // Cas fréquent où la colonne 0 est un numéro / code (ex: 1, 2, 3) et la colonne 1 est le libellé
        val data = """
            N°	Désignation	Stock	Prix 1	Prix 2	Prix 3
            1	ACT 6-13 ans	7	1300	1400	1000
            2	ACT Ad	1	2500	2800	1700
            3	Albenda 400mg	422	1200	1500	1039
        """.trimIndent()

        val result = ExcelImporter.importFromText(data)
        assertTrue(result.success)
        assertEquals(3, result.products.size)

        // Doit avoir pris "ACT 6-13 ans" et JAMAIS "1" !
        assertEquals("ACT 6-13 ans", result.products[0].libele)
        assertEquals("ACT Ad", result.products[1].libele)
        assertEquals("Albenda 400mg", result.products[2].libele)
    }

    @Test
    fun testImportWithoutHeaderWhereCol0IsNumeric() {
        // Données brutes sans en-tête avec colonne 0 = index numérique
        val data = """
            1	Amoxy 500mg	1645	280	350	193
            2	Ampi 500mg	4170	300	350	141
        """.trimIndent()

        val result = ExcelImporter.importFromText(data)
        assertTrue(result.success)
        assertEquals(2, result.products.size)

        assertEquals("Amoxy 500mg", result.products[0].libele)
        assertEquals(1645, result.products[0].quantite)
        assertEquals(280L, result.products[0].prix)
        assertEquals("Ampi 500mg", result.products[1].libele)
    }

    @Test
    fun testImportWithFrenchFormatsAndAriarySuffix() {
        val data = """
            Médicament;Quantité;Tarif 1;Tarif 2;Tarif 3
            Paracétamol 500mg;15.0;1 500 Ar;1 800 Ar;1 200 Ar
            Apdyl-H sp;81;18 000 MGA;18 500 MGA;12 500 MGA
        """.trimIndent()

        val result = ExcelImporter.importFromText(data)
        assertTrue(result.success)
        assertEquals(2, result.products.size)

        val p1 = result.products[0]
        assertEquals("Paracétamol 500mg", p1.libele)
        assertEquals(15, p1.quantite)
        assertEquals(1500L, p1.prix)
        assertEquals(1800L, p1.prix2)
        assertEquals(1200L, p1.prix3)

        val p2 = result.products[1]
        assertEquals("Apdyl-H sp", p2.libele)
        assertEquals(81, p2.quantite)
        assertEquals(18000L, p2.prix)
        assertEquals(18500L, p2.prix2)
        assertEquals(12500L, p2.prix3)
    }
}
