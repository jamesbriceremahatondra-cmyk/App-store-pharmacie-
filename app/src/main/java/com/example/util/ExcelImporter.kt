package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.ProductEntity
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

object ExcelImporter {

    data class ImportResult(
        val success: Boolean,
        val products: List<ProductEntity>,
        val errorMessage: String? = null,
        val skippedLines: Int = 0
    )

    /**
     * Parse un fichier depuis un Uri (supporte .xlsx, .csv, .tsv, .txt)
     */
    fun importFromUri(context: Context, uri: Uri): ImportResult {
        return try {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri) ?: ""
            val fileName = uri.lastPathSegment?.lowercase() ?: ""

            val inputStream = contentResolver.openInputStream(uri)
                ?: return ImportResult(false, emptyList(), "Impossible d'ouvrir le fichier")

            if (fileName.endsWith(".xlsx") || mimeType.contains("spreadsheetml") || isZipStream(context, uri)) {
                importFromXlsx(inputStream)
            } else {
                importFromTextStream(inputStream)
            }
        } catch (e: Exception) {
            ImportResult(false, emptyList(), "Erreur lors de la lecture du fichier : ${e.localizedMessage}")
        }
    }

    private fun isZipStream(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(4)
                val read = stream.read(header)
                // ZIP magic number: 0x50, 0x4B, 0x03, 0x04 (PK..)
                read == 4 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Parse les données textuelles (séparateur tabulation, point-virgule ou virgule)
     */
    fun importFromText(text: String): ImportResult {
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return ImportResult(false, emptyList(), "Le texte est vide")
        }

        return parseTableLines(lines)
    }

    private fun importFromTextStream(inputStream: InputStream): ImportResult {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
        val lines = reader.readLines().filter { it.isNotBlank() }
        return parseTableLines(lines)
    }

    private fun parseTableLines(lines: List<String>): ImportResult {
        if (lines.isEmpty()) return ImportResult(false, emptyList(), "Aucune ligne à traiter")

        // Détection du délimiteur sur la première ligne
        val firstLine = lines.first()
        val delimiter = when {
            firstLine.contains("\t") -> "\t"
            firstLine.contains(";") -> ";"
            firstLine.contains(",") -> ","
            else -> "\t"
        }

        val rows = lines.map { line ->
            line.split(delimiter).map { it.trim().trim('"', '\'') }
        }

        return parseRows(rows)
    }

    /**
     * Parse un classeur Excel moderne .xlsx via ZipInputStream et XML
     */
    private fun importFromXlsx(inputStream: InputStream): ImportResult {
        val sharedStrings = mutableListOf<String>()
        val sheetRows = mutableListOf<Map<Int, String>>()

        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                when {
                    entry.name.equals("xl/sharedStrings.xml", ignoreCase = true) -> {
                        parseSharedStrings(zip, sharedStrings)
                    }
                    entry.name.equals("xl/worksheets/sheet1.xml", ignoreCase = true) -> {
                        parseWorksheet(zip, sharedStrings, sheetRows)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        if (sheetRows.isEmpty()) {
            return ImportResult(false, emptyList(), "Aucune feuille ou ligne trouvée dans le fichier Excel")
        }

        // Convertir la structure de colonnes (indexées) en liste de lignes
        val maxCol = sheetRows.maxOfOrNull { rowMap -> rowMap.keys.maxOrNull() ?: 0 } ?: 4
        val rows = sheetRows.map { rowMap ->
            (0..maxCol).map { colIdx -> rowMap[colIdx] ?: "" }
        }

        return parseRows(rows)
    }

    private fun parseSharedStrings(stream: InputStream, outStrings: MutableList<String>) {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.setInput(stream, "UTF-8")

        var eventType = parser.eventType
        var currentText = StringBuilder()
        var insideT = false

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "t") {
                        insideT = true
                        currentText.clear()
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideT) {
                        currentText.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "t") {
                        insideT = false
                    } else if (parser.name == "si") {
                        outStrings.add(currentText.toString().trim())
                        currentText.clear()
                    }
                }
            }
            eventType = parser.next()
        }
    }

    private fun parseWorksheet(
        stream: InputStream,
        sharedStrings: List<String>,
        outRows: MutableList<Map<Int, String>>
    ) {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.setInput(stream, "UTF-8")

        var eventType = parser.eventType
        var currentRow = mutableMapOf<Int, String>()
        var currentColIndex = 0
        var isStringCell = false
        var insideValue = false
        var cellValue = StringBuilder()

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            currentRow = mutableMapOf()
                        }
                        "c" -> {
                            val r = parser.getAttributeValue(null, "r") ?: ""
                            currentColIndex = columnLetterToIndex(r)
                            val t = parser.getAttributeValue(null, "t") ?: ""
                            isStringCell = (t == "s")
                            cellValue.clear()
                        }
                        "v" -> {
                            insideValue = true
                            cellValue.clear()
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideValue) {
                        cellValue.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> {
                            insideValue = false
                            val rawVal = cellValue.toString().trim()
                            val textValue = if (isStringCell) {
                                val stringIndex = rawVal.toIntOrNull() ?: -1
                                if (stringIndex in sharedStrings.indices) {
                                    sharedStrings[stringIndex]
                                } else rawVal
                            } else {
                                rawVal
                            }
                            currentRow[currentColIndex] = textValue
                        }
                        "row" -> {
                            if (currentRow.isNotEmpty()) {
                                outRows.add(currentRow)
                            }
                        }
                    }
                }
            }
            eventType = parser.next()
        }
    }

    private fun columnLetterToIndex(cellRef: String): Int {
        var col = 0
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else {
                break
            }
        }
        return if (col > 0) col - 1 else 0
    }

    private fun parseRows(rows: List<List<String>>): ImportResult {
        if (rows.isEmpty()) return ImportResult(false, emptyList(), "Aucune donnée disponible")

        // Déterminer s'il y a un en-tête
        val firstRow = rows.first()
        var headerRowIndex = -1
        var colLibele = 0
        var colQuantite = 1
        var colPrix1 = 2
        var colPrix2 = 3
        var colPrix3 = 4

        for (i in firstRow.indices) {
            val title = firstRow[i].lowercase()
            when {
                title.contains("libel") || title.contains("produit") || title.contains("nom") || title.contains("designation") -> colLibele = i
                title.contains("quant") || title.contains("qte") || title.contains("stock") -> colQuantite = i
                title == "prix" || title == "prix1" || title.contains("prix 1") || title.contains("tarif 1") -> colPrix1 = i
                title == "prix2" || title.contains("prix 2") || title.contains("tarif 2") -> colPrix2 = i
                title == "prix3" || title.contains("prix 3") || title.contains("tarif 3") -> colPrix3 = i
            }
        }

        val hasHeader = firstRow.any { col ->
            val c = col.lowercase()
            c.contains("libel") || c.contains("quant") || c.contains("prix") || c.contains("produit")
        }

        val startIndex = if (hasHeader) 1 else 0
        val products = mutableListOf<ProductEntity>()
        var skipped = 0

        for (i in startIndex until rows.size) {
            val row = rows[i]
            if (row.all { it.isBlank() }) continue

            val libele = row.getOrNull(colLibele)?.trim() ?: ""
            if (libele.isBlank()) {
                skipped++
                continue
            }

            val quantiteStr = row.getOrNull(colQuantite)?.trim() ?: "0"
            val quantite = quantiteStr.replace(" ", "").toIntOrNull() ?: 0

            val prix1Str = row.getOrNull(colPrix1)?.trim() ?: "0"
            val prix1 = cleanPrice(prix1Str)

            val prix2Str = row.getOrNull(colPrix2)?.trim() ?: prix1Str
            val prix2 = cleanPrice(prix2Str)

            val prix3Str = row.getOrNull(colPrix3)?.trim() ?: prix1Str
            val prix3 = cleanPrice(prix3Str)

            products.add(
                ProductEntity(
                    libele = libele,
                    quantite = quantite,
                    prix = prix1,
                    prix2 = prix2,
                    prix3 = prix3
                )
            )
        }

        return if (products.isEmpty()) {
            ImportResult(false, emptyList(), "Aucun produit valide trouvé dans les données")
        } else {
            ImportResult(true, products, skippedLines = skipped)
        }
    }

    private fun cleanPrice(priceStr: String): Long {
        // Enlève 'Ar', 'MGA', les espaces, les virgules/points pour convertir en Long entier
        val clean = priceStr.replace("Ar", "", ignoreCase = true)
            .replace("MGA", "", ignoreCase = true)
            .replace(" ", "")
            .replace("\u00A0", "")
            .replace(",", ".")
            .trim()

        return clean.toDoubleOrNull()?.toLong() ?: 0L
    }
}
