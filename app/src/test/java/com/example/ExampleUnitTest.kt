package com.example

import com.example.util.ExcelImporter
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun testAriaryFormatting() {
        assertEquals("1 300 Ar", Formatters.formatAriary(1300))
        assertEquals("13 000 Ar", Formatters.formatAriary(13000))
        assertEquals("250 Ar", Formatters.formatAriary(250))
        assertEquals("0 Ar", Formatters.formatAriary(0))
    }

    @Test
    fun testExcelImporterPastedTsv() {
        val sampleTsv = """libele	quantite	prix	prix2	prix3
ACT 6-13 ans	7	1300	1400	1000
ACT Ad	1	2500	2800	1700
Albenda 400mg	422	1200	1500	1039"""

        val result = ExcelImporter.importFromText(sampleTsv)
        assertTrue(result.success)
        assertEquals(3, result.products.size)

        val p1 = result.products[0]
        assertEquals("ACT 6-13 ans", p1.libele)
        assertEquals(7, p1.quantite)
        assertEquals(1300L, p1.prix)
        assertEquals(1400L, p1.prix2)
        assertEquals(1000L, p1.prix3)
    }
}
