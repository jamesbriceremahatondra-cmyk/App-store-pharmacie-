package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.ProductEntity
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedReader
import java.io.ByteArrayInputStream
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
            val mimeType = contentResolver.getType(uri)?.lowercase() ?: ""
            val fileName = uri.lastPathSegment?.lowercase() ?: ""

            val isXlsx = fileName.endsWith(".xlsx") ||
                    mimeType.contains("spreadsheetml") ||
                    mimeType.contains("excel") ||
                    isZipStream(context, uri)

            val inputStream = contentResolver.openInputStream(uri)
                ?: return ImportResult(false, emptyList(), "Impossible d'ouvrir le fichier")

            if (isXlsx) {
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

        // Trouver la première ligne non vide pour détecter le délimiteur
        val sampleLine = lines.firstOrNull { it.isNotBlank() } ?: lines.first()
        val delimiter = when {
            sampleLine.contains("\t") -> "\t"
            sampleLine.contains(";") -> ";"
            sampleLine.contains(",") -> ","
            else -> "\t"
        }

        val rows = lines.map { line ->
            line.split(delimiter).map { it.trim().trim('"', '\'') }
        }

        return parseRows(rows)
    }

    /**
     * Parse un classeur Excel moderne .xlsx via ZipInputStream et XML.
     * Met en mémoire tampon les entrées critiques afin de s'assurer que sharedStrings.xml
     * est TOUJOURS analysé avant la feuille de calcul (sheet1.xml).
     */
    private fun importFromXlsx(inputStream: InputStream): ImportResult {
        val zipEntries = mutableMapOf<String, ByteArray>()

        try {
            ZipInputStream(inputStream).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val entryName = entry.name.lowercase()
                    if (entryName.endsWith("sharedstrings.xml") ||
                        entryName.contains("worksheets/sheet") ||
                        entryName.endsWith(".xml")
                    ) {
                        zipEntries[entryName] = zip.readBytes()
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } catch (e: Exception) {
            return ImportResult(false, emptyList(), "Fichier Excel endommagé ou non lisible : ${e.localizedMessage}")
        }

        if (zipEntries.isEmpty()) {
            return ImportResult(false, emptyList(), "Aucun contenu trouvé dans le classeur Excel")
        }

        // 1. Analyser les chaînes partagées (sharedStrings.xml) EN PREMIER
        val sharedStrings = mutableListOf<String>()
        val sharedStringsKey = zipEntries.keys.firstOrNull { it.endsWith("sharedstrings.xml") }
        if (sharedStringsKey != null) {
            val bytes = zipEntries[sharedStringsKey]
            if (bytes != null && bytes.isNotEmpty()) {
                parseSharedStrings(ByteArrayInputStream(bytes), sharedStrings)
            }
        }

        // 2. Trouver la feuille principale (sheet1.xml ou la première feuille trouvée)
        val sheetKey = zipEntries.keys.firstOrNull { it.contains("sheet1.xml") }
            ?: zipEntries.keys.firstOrNull { it.contains("worksheets/sheet") && it.endsWith(".xml") }

        if (sheetKey == null) {
            return ImportResult(false, emptyList(), "Aucune feuille de calcul trouvée dans le fichier Excel")
        }

        val sheetBytes = zipEntries[sheetKey]
            ?: return ImportResult(false, emptyList(), "Feuille de calcul vide")

        val sheetRows = mutableListOf<Map<Int, String>>()
        parseWorksheet(ByteArrayInputStream(sheetBytes), sharedStrings, sheetRows)

        if (sheetRows.isEmpty()) {
            return ImportResult(false, emptyList(), "Aucune ligne de données trouvée dans la feuille Excel")
        }

        // Convertir la structure de colonnes (indexées) en liste de lignes
        val maxCol = sheetRows.maxOfOrNull { rowMap -> rowMap.keys.maxOrNull() ?: 0 } ?: 4
        val rows = sheetRows.map { rowMap ->
            (0..maxCol).map { colIdx -> rowMap[colIdx] ?: "" }
        }

        return parseRows(rows)
    }

    /**
     * Lit sharedStrings.xml en extrayant l'ensemble des fragments textuels <t> à l'intérieur de chaque <si>
     */
    private fun parseSharedStrings(stream: InputStream, outStrings: MutableList<String>) {
        try {
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = false
            val parser = factory.newPullParser()
            parser.setInput(stream, "UTF-8")

            var eventType = parser.eventType
            val currentSiText = StringBuilder()
            var insideSi = false
            var insideT = false

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tagName = parser.name.lowercase()
                        when (tagName) {
                            "si" -> {
                                insideSi = true
                                currentSiText.clear()
                            }
                            "t" -> {
                                if (insideSi) {
                                    insideT = true
                                }
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (insideSi && insideT) {
                            currentSiText.append(parser.text)
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tagName = parser.name.lowercase()
                        when (tagName) {
                            "t" -> {
                                insideT = false
                            }
                            "si" -> {
                                insideSi = false
                                outStrings.add(currentSiText.toString().trim())
                                currentSiText.clear()
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
            // Tolérance aux erreurs de syntaxe XML mineures
        }
    }

    /**
     * Lit la feuille de calcul sheet*.xml.
     * Gère:
     * - t="s" (Index de chaîne partagée résolu via sharedStrings)
     * - t="inlineStr" (Chaîne inline dans <is><t>...</t></is>)
     * - t="str" (Chaîne directe dans <v>...</v>)
     * - Valeurs numériques / standard dans <v>...</v>
     */
    private fun parseWorksheet(
        stream: InputStream,
        sharedStrings: List<String>,
        outRows: MutableList<Map<Int, String>>
    ) {
        try {
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = false
            val parser = factory.newPullParser()
            parser.setInput(stream, "UTF-8")

            var eventType = parser.eventType
            var currentRow = mutableMapOf<Int, String>()
            var currentColIndex = 0
            var cellType = ""
            var insideValue = false
            var insideInlineText = false
            val valueBuffer = StringBuilder()

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tagName = parser.name.lowercase()
                        when (tagName) {
                            "row" -> {
                                currentRow = mutableMapOf()
                                currentColIndex = 0
                            }
                            "c" -> {
                                val r = parser.getAttributeValue(null, "r") ?: ""
                                currentColIndex = if (r.isNotBlank()) {
                                    columnLetterToIndex(r)
                                } else {
                                    currentColIndex + 1
                                }
                                cellType = parser.getAttributeValue(null, "t")?.lowercase() ?: ""
                                valueBuffer.clear()
                            }
                            "v" -> {
                                insideValue = true
                                valueBuffer.clear()
                            }
                            "t" -> {
                                if (cellType == "inlinestr") {
                                    insideInlineText = true
                                }
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (insideValue || insideInlineText) {
                            valueBuffer.append(parser.text)
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tagName = parser.name.lowercase()
                        when (tagName) {
                            "v" -> {
                                insideValue = false
                                val rawVal = valueBuffer.toString().trim()
                                val resolvedVal = if (cellType == "s") {
                                    val stringIndex = rawVal.toIntOrNull() ?: -1
                                    if (stringIndex in sharedStrings.indices) {
                                        sharedStrings[stringIndex]
                                    } else {
                                        rawVal
                                    }
                                } else {
                                    rawVal
                                }
                                currentRow[currentColIndex] = resolvedVal
                            }
                            "t" -> {
                                if (insideInlineText) {
                                    insideInlineText = false
                                    currentRow[currentColIndex] = valueBuffer.toString().trim()
                                }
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
        } catch (_: Exception) {
            // Tolérance aux erreurs XML
        }
    }

    private fun columnLetterToIndex(cellRef: String): Int {
        var col = 0
        for (ch in cellRef.uppercase()) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else {
                break
            }
        }
        return if (col > 0) col - 1 else 0
    }

    /**
     * Analyse les lignes du tableau avec détection intelligente des colonnes :
     * 1. Détection de l'en-tête (cherche 'libele', 'nom', 'designation', 'article', 'medicament', 'prix', etc.)
     * 2. Exclusion explicite des colonnes ID / N° pour le libellé
     * 3. Vérification du contenu des lignes de données : si la colonne choisie pour libellé
     *    contient majoritairement des chiffres et qu'une autre colonne contient du texte alphabétique,
     *    la colonne de texte est automatiquement choisie comme libellé !
     */
    fun parseRows(rows: List<List<String>>): ImportResult {
        if (rows.isEmpty()) return ImportResult(false, emptyList(), "Aucune donnée disponible")

        // 1. Trouver la ligne d'en-tête (parmi les 15 premières lignes)
        var headerRowIndex = -1
        val maxHeaderSearch = minOf(15, rows.size)

        for (rIdx in 0 until maxHeaderSearch) {
            val row = rows[rIdx]
            val hasLibeleHeader = row.any { col ->
                val c = col.lowercase().trim()
                c.contains("libel") || c.contains("designation") || c.contains("produit") ||
                        c.contains("article") || c.contains("nom") || c.contains("medicament") ||
                        c.contains("dci") || c.contains("description") || c.contains("item")
            }
            val hasPriceOrStockHeader = row.any { col ->
                val c = col.lowercase().trim()
                c.contains("prix") || c.contains("quant") || c.contains("qte") ||
                        c.contains("stock") || c.contains("tarif") || c.contains("pv") || c.contains("pu")
            }

            if (hasLibeleHeader || (hasPriceOrStockHeader && row.size >= 3)) {
                headerRowIndex = rIdx
                break
            }
        }

        var colLibele: Int? = null
        var colQuantite: Int? = null
        var colPrix1: Int? = null
        var colPrix2: Int? = null
        var colPrix3: Int? = null

        val idColumns = mutableSetOf<Int>()

        if (headerRowIndex != -1) {
            val headerRow = rows[headerRowIndex]
            for (i in headerRow.indices) {
                val title = headerRow[i].lowercase().trim()
                when {
                    // Colonnes identifiants / codes / numéros à ne JAMAIS prendre pour le libellé
                    title == "id" || title == "n°" || title == "no" || title == "num" ||
                            title == "code" || title == "ref" || title == "reference" ||
                            title.startsWith("id_") || title.startsWith("code_") -> {
                        idColumns.add(i)
                    }

                    // Libellé produit
                    title.contains("libel") || title.contains("designation") || title.contains("produit") ||
                            title.contains("article") || title.contains("nom") || title.contains("medicament") ||
                            title.contains("dci") || title.contains("description") || title == "item" -> {
                        if (colLibele == null) colLibele = i
                    }

                    // Quantité / Stock
                    title.contains("quant") || title.contains("qte") || title.contains("stock") ||
                            title.contains("dispo") || title.contains("reste") || title.contains("nombre") -> {
                        if (colQuantite == null) colQuantite = i
                    }

                    // Prix 1
                    title == "prix" || title == "prix1" || title == "p1" || title == "pv" ||
                            title == "pu" || title.contains("prix 1") || title.contains("tarif 1") ||
                            title.contains("prix unitaire") || title.contains("vente") -> {
                        if (colPrix1 == null) colPrix1 = i
                    }

                    // Prix 2
                    title == "prix2" || title == "p2" || title.contains("prix 2") ||
                            title.contains("tarif 2") || title.contains("demi-gros") || title.contains("gros") -> {
                        if (colPrix2 == null) colPrix2 = i
                    }

                    // Prix 3
                    title == "prix3" || title == "p3" || title.contains("prix 3") ||
                            title.contains("tarif 3") || title.contains("achat") || title.contains("cout") -> {
                        if (colPrix3 == null) colPrix3 = i
                    }
                }
            }
        }

        val dataStartIndex = if (headerRowIndex != -1) headerRowIndex + 1 else 0
        val dataRows = rows.drop(dataStartIndex).filter { row -> row.any { it.isNotBlank() } }

        if (dataRows.isEmpty()) {
            return ImportResult(false, emptyList(), "Aucune ligne de produit trouvée")
        }

        // 2. Validation / Détection automatique par analyse du contenu des colonnes
        // Si colLibele est indéfini OU pointe vers une colonne ID / numérique
        val maxCols = dataRows.maxOfOrNull { it.size } ?: 5
        val colStats = (0 until maxCols).map { cIdx ->
            val nonBlankCells = dataRows.mapNotNull { it.getOrNull(cIdx)?.trim() }.filter { it.isNotBlank() }
            val numericCount = nonBlankCells.count { isNumeric(it) }
            val textCount = nonBlankCells.count { hasLetters(it) }
            val avgLen = if (nonBlankCells.isNotEmpty()) nonBlankCells.map { it.length }.average() else 0.0
            Triple(numericCount.toDouble() / maxOf(1, nonBlankCells.size), textCount.toDouble() / maxOf(1, nonBlankCells.size), avgLen)
        }

        // Vérifier si la colonne choisie pour libellé est principalement numérique (> 60% nombres)
        val selectedLibeleIsNumeric = colLibele?.let { idx ->
            colStats.getOrNull(idx)?.first ?: 0.0 > 0.6
        } ?: true

        // Trouver la meilleure colonne texte (forte présence de lettres, excluant les colonnes ID)
        val bestTextCol = (0 until maxCols)
            .filter { it !in idColumns }
            .filter { colStats.getOrNull(it)?.second ?: 0.0 > 0.4 } // Plus de 40% de cellules avec des lettres
            .maxByOrNull { colStats.getOrNull(it)?.second ?: 0.0 }

        if (colLibele == null || selectedLibeleIsNumeric) {
            colLibele = bestTextCol ?: colLibele ?: 0
        }

        // Si la colonne 0 est numérique et que le libellé est à un index supérieur,
        // la colonne 0 est un numéro d'ordre / ID de ligne et ne doit pas être prise pour la quantité
        if (colLibele > 0 && (colStats.getOrNull(0)?.first ?: 0.0) > 0.8) {
            idColumns.add(0)
        }

        // Si colQuantite n'est pas trouvée par l'en-tête, chercher une colonne numérique
        if (colQuantite == null) {
            colQuantite = (0 until maxCols)
                .filter { it != colLibele && it !in idColumns }
                .firstOrNull { colStats.getOrNull(it)?.first ?: 0.0 > 0.5 }
                ?: (if (colLibele == 0) 1 else if (colLibele == 1) 2 else 1)
        }

        // Si colPrix1 n'est pas trouvée, chercher la première colonne numérique après libellé et quantité
        if (colPrix1 == null) {
            val usedCols = setOfNotNull(colLibele, colQuantite).plus(idColumns)
            colPrix1 = (0 until maxCols)
                .filter { it !in usedCols }
                .firstOrNull { colStats.getOrNull(it)?.first ?: 0.0 > 0.5 }
                ?: (colQuantite + 1)
        }

        if (colPrix2 == null) {
            val candidate = colPrix1 + 1
            if (candidate < maxCols && candidate != colLibele && candidate != colQuantite) {
                colPrix2 = candidate
            } else {
                colPrix2 = colPrix1
            }
        }

        if (colPrix3 == null) {
            val candidate = colPrix2 + 1
            if (candidate < maxCols && candidate != colLibele && candidate != colQuantite) {
                colPrix3 = candidate
            } else {
                colPrix3 = colPrix1
            }
        }

        val products = mutableListOf<ProductEntity>()
        var skipped = 0

        for (row in dataRows) {
            val libele = row.getOrNull(colLibele)?.trim() ?: ""
            if (libele.isBlank() || isHeaderEcho(libele)) {
                skipped++
                continue
            }

            val quantiteStr = row.getOrNull(colQuantite)?.trim() ?: "0"
            val quantite = cleanQuantite(quantiteStr)

            val prix1Str = row.getOrNull(colPrix1)?.trim() ?: "0"
            val prix1 = cleanPrice(prix1Str)

            val prix2Str = row.getOrNull(colPrix2)?.trim() ?: prix1Str
            val prix2 = cleanPrice(prix2Str).takeIf { it > 0L } ?: prix1

            val prix3Str = row.getOrNull(colPrix3)?.trim() ?: prix1Str
            val prix3 = cleanPrice(prix3Str).takeIf { it > 0L } ?: prix1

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

    private fun isHeaderEcho(text: String): Boolean {
        val lower = text.lowercase()
        return lower == "libele" || lower == "libellé" || lower == "designation" ||
                lower == "désignation" || lower == "article" || lower == "nom" ||
                lower == "produit" || lower == "item"
    }

    private fun isNumeric(str: String): Boolean {
        val clean = str.replace(" ", "")
            .replace("\u00A0", "")
            .replace(",", ".")
            .replace("Ar", "", ignoreCase = true)
            .replace("MGA", "", ignoreCase = true)
            .trim()
        return clean.toDoubleOrNull() != null
    }

    private fun hasLetters(str: String): Boolean {
        return str.any { it in 'a'..'z' || it in 'A'..'Z' || it in 'à'..'ÿ' }
    }

    private fun cleanQuantite(quantiteStr: String): Int {
        val clean = quantiteStr.replace(" ", "")
            .replace("\u00A0", "")
            .replace(",", ".")
            .trim()
        return clean.toDoubleOrNull()?.toInt() ?: clean.toIntOrNull() ?: 0
    }

    private fun cleanPrice(priceStr: String): Long {
        // Enlève 'Ar', 'MGA', 'Fmg', les espaces, séparateurs de milliers
        val clean = priceStr.replace("Ar", "", ignoreCase = true)
            .replace("MGA", "", ignoreCase = true)
            .replace("Fmg", "", ignoreCase = true)
            .replace(" ", "")
            .replace("\u00A0", "")
            .replace(",", ".")
            .trim()

        return clean.toDoubleOrNull()?.toLong() ?: 0L
    }
}
