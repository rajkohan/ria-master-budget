package com.example.domain

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.ui.FinanceUiState
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ReportExporter {

    fun exportPdfToUri(
        context: Context,
        uri: Uri,
        profileName: String,
        state: FinanceUiState,
        year: Int,
        month: Int?,
        fromDateIso: String? = null,
        toDateIso: String? = null
    ): Result<Unit> = runCatching {
        val rate = state.settings.exchangeRate.coerceAtLeast(1.0)
        val useRange = fromDateIso != null || toDateIso != null
        val prihodi = state.prihodi.filter {
            if (useRange) {
                (fromDateIso == null || it.dateIso >= fromDateIso) && (toDateIso == null || it.dateIso <= toDateIso)
            } else {
                it.year.toInt() == year && (month == null || it.month.toInt() == month)
            }
        }
        val rashodi = state.rashodi.filter {
            if (useRange) {
                (fromDateIso == null || it.dateIso >= fromDateIso) && (toDateIso == null || it.dateIso <= toDateIso)
            } else {
                it.year.toInt() == year && (month == null || it.month.toInt() == month)
            }
        }
        val ustedjeno = state.ustedjeno.filter {
            val dIso = it.dateIso.ifBlank { FinanceFormatter.buildIsoDate(it.year.toInt(), it.month.toInt(), it.day.toInt()) }
            if (useRange) {
                (fromDateIso == null || dIso >= fromDateIso) && (toDateIso == null || dIso <= toDateIso)
            } else {
                it.year.toInt() == year && (month == null || it.month.toInt() == month)
            }
        }
        val dugovanja = state.dugovanja

        val totalInc = prihodi.sumOf { it.amountRsd }
        val totalExp = rashodi.sumOf { it.amountRsd }
        val totalSavRsd = FinanceFormatter.eurToRsd(ustedjeno.sumOf { it.amountEur }, rate)
        val totalAvail = totalInc - totalExp - totalSavRsd

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#08112C")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#3A4FFF")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
        }

        var y = 44f
        fun ensureSpace(needed: Float = 24f) {
            if (y + needed > pageHeight - 40f) {
                doc.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                y = 44f
            }
        }

        val periodTitle = when {
            useRange -> "Izveštaj (${fromDateIso?.let { FinanceFormatter.formatDateSr(it) } ?: "..."} – ${toDateIso?.let { FinanceFormatter.formatDateSr(it) } ?: "..."})"
            month == null -> "Godišnji izveštaj • $year"
            else -> "Mesečni izveštaj • ${FinanceFormatter.monthName(month)} $year"
        }
        canvas.drawText("RiA - MASTER BUDGET", 36f, y, titlePaint)
        y += 18f
        canvas.drawText(periodTitle, 36f, y, subPaint)
        y += 18f
        canvas.drawText("Profil: $profileName | Kurs EUR: ${FinanceFormatter.formatRate(rate)} RSD", 36f, y, bodyPaint)
        y += 24f

        canvas.drawText("SUMARNI PREGLED", 36f, y, subPaint)
        y += 18f
        canvas.drawText("Prihodi: ${FinanceFormatter.formatRsd(totalInc)} (${FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(totalInc, rate))})", 36f, y, bodyPaint)
        y += 16f
        canvas.drawText("Rashodi: ${FinanceFormatter.formatRsd(totalExp)} (${FinanceFormatter.formatEur(FinanceFormatter.rsdToEur(totalExp, rate))})", 36f, y, bodyPaint)
        y += 16f
        canvas.drawText("Ušteđeno: ${FinanceFormatter.formatRsd(totalSavRsd)} (${FinanceFormatter.formatEur(ustedjeno.sumOf { it.amountEur })})", 36f, y, bodyPaint)
        y += 16f
        canvas.drawText("Za Trošak (Prihodi - Rashodi - Ušteđeno): ${FinanceFormatter.formatRsd(totalAvail)}", 36f, y, bodyPaint)
        y += 24f

        canvas.drawText("PRIHODI (${prihodi.size})", 36f, y, subPaint)
        y += 16f
        if (prihodi.isEmpty()) {
            canvas.drawText("Nema unetih prihoda za izabrani period.", 36f, y, bodyPaint)
            y += 16f
        } else {
            prihodi.forEach { item ->
                ensureSpace()
                canvas.drawText("${FinanceFormatter.formatDateSr(item.dateIso)} | ${item.description} | ${FinanceFormatter.formatRsd(item.amountRsd)}", 36f, y, bodyPaint)
                y += 15f
            }
        }

        y += 14f
        ensureSpace(32f)
        canvas.drawText("RASHODI (${rashodi.size})", 36f, y, subPaint)
        y += 16f
        if (rashodi.isEmpty()) {
            canvas.drawText("Nema unetih rashoda za izabrani period.", 36f, y, bodyPaint)
            y += 16f
        } else {
            rashodi.forEach { item ->
                ensureSpace()
                canvas.drawText("${FinanceFormatter.formatDateSr(item.dateIso)} | ${item.category} | ${item.description} | -${FinanceFormatter.formatRsd(item.amountRsd)}", 36f, y, bodyPaint)
                y += 15f
            }
        }

        y += 14f
        ensureSpace(32f)
        canvas.drawText("DUGOVANJA (${dugovanja.size})", 36f, y, subPaint)
        y += 16f
        if (dugovanja.isEmpty()) {
            canvas.drawText("Nema evidentiranih dugovanja.", 36f, y, bodyPaint)
            y += 16f
        } else {
            dugovanja.forEach { d ->
                ensureSpace()
                canvas.drawText("${FinanceFormatter.formatDateSr(d.dateIso)} | ${d.person} | ${d.status} | ${FinanceFormatter.formatRsd(d.amountRsd)}", 36f, y, bodyPaint)
                y += 15f
            }
        }

        doc.finishPage(page)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            doc.writeTo(out)
        } ?: error("Nije moguće upisati PDF fajl.")
        doc.close()
    }

    fun exportXlsxToUri(
        context: Context,
        uri: Uri,
        profileName: String,
        state: FinanceUiState,
        year: Int,
        month: Int?,
        fromDateIso: String? = null,
        toDateIso: String? = null
    ): Result<Unit> = runCatching {
        val rate = state.settings.exchangeRate.coerceAtLeast(1.0)
        val useRange = fromDateIso != null || toDateIso != null
        val prihodi = state.prihodi.filter {
            if (useRange) {
                (fromDateIso == null || it.dateIso >= fromDateIso) && (toDateIso == null || it.dateIso <= toDateIso)
            } else {
                it.year.toInt() == year && (month == null || it.month.toInt() == month)
            }
        }
        val rashodi = state.rashodi.filter {
            if (useRange) {
                (fromDateIso == null || it.dateIso >= fromDateIso) && (toDateIso == null || it.dateIso <= toDateIso)
            } else {
                it.year.toInt() == year && (month == null || it.month.toInt() == month)
            }
        }
        val ustedjeno = state.ustedjeno.filter {
            val dIso = it.dateIso.ifBlank { FinanceFormatter.buildIsoDate(it.year.toInt(), it.month.toInt(), it.day.toInt()) }
            if (useRange) {
                (fromDateIso == null || dIso >= fromDateIso) && (toDateIso == null || dIso <= toDateIso)
            } else {
                it.year.toInt() == year && (month == null || it.month.toInt() == month)
            }
        }
        val totalInc = prihodi.sumOf { it.amountRsd }
        val totalExp = rashodi.sumOf { it.amountRsd }
        val totalSavEur = ustedjeno.sumOf { it.amountEur }
        val totalSavRsd = FinanceFormatter.eurToRsd(totalSavEur, rate)
        val totalAvail = totalInc - totalExp - totalSavRsd

        val periodLabel = when {
            useRange -> "${fromDateIso ?: "..."} - ${toDateIso ?: "..."}"
            month != null -> "${FinanceFormatter.monthName(month)} $year"
            else -> "Cela godina $year"
        }

        val sheet1Rows = listOf(
            listOf("RiA - MASTER BUDGET — Izveštaj", "Profil: $profileName", "Period: $periodLabel", ""),
            listOf("Kategorija", "Iznos RSD", "Iznos EUR", "Napomena"),
            listOf("Prihodi", totalInc.toString(), FinanceFormatter.rsdToEur(totalInc, rate).toString(), "Ukupni prihodi"),
            listOf("Rashodi", totalExp.toString(), FinanceFormatter.rsdToEur(totalExp, rate).toString(), "Ukupni rashodi"),
            listOf("Ušteđeno", totalSavRsd.toString(), totalSavEur.toString(), "Kurs $rate"),
            listOf("Za Trošak", totalAvail.toString(), FinanceFormatter.rsdToEur(totalAvail, rate).toString(), "Prihodi - Rashodi - Ušteđeno")
        )
        val sheet2Rows = listOf(listOf("Datum", "Opis prihoda", "Iznos RSD")) +
            prihodi.map { listOf(it.dateIso, it.description, it.amountRsd.toString()) }
        val sheet3Rows = listOf(listOf("Datum", "Kategorija", "Opis", "Iznos RSD")) +
            rashodi.map { listOf(it.dateIso, it.category, it.description, it.amountRsd.toString()) }
        val sheet4Rows = listOf(listOf("Datum", "EUR", "Kurs", "RSD")) +
            ustedjeno.map {
                val dIso = it.dateIso.ifBlank { FinanceFormatter.buildIsoDate(it.year.toInt(), it.month.toInt(), it.day.toInt()) }
                listOf(dIso, it.amountEur.toString(), it.exchangeRate.toString(), it.amountRsd.toString())
            }
        val sheet5Rows = listOf(listOf("Datum", "Ime", "Smer", "Status", "Iznos RSD")) +
            state.dugovanja.map { listOf(it.dateIso, it.person, it.direction, it.status, it.amountRsd.toString()) }

        val bytes = buildXlsxWorkbook(
            listOf(
                "Pregled" to sheet1Rows,
                "Prihodi" to sheet2Rows,
                "Rashodi" to sheet3Rows,
                "Ustedjeno" to sheet4Rows,
                "Dugovanja" to sheet5Rows
            )
        )
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
        } ?: error("Nije moguće upisati Excel fajl.")
    }

    private fun buildXlsxWorkbook(sheets: List<Pair<String, List<List<String>>>>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            val sheetOverrides = sheets.indices.joinToString("") { idx ->
                """<Override PartName="/xl/worksheets/sheet${idx + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            zip.putNextEntry(ZipEntry("[Content_Types].xml"))
            zip.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                    <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                    <Default Extension="xml" ContentType="application/xml"/>
                    <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                    $sheetOverrides
                </Types>""".trimIndent().toByteArray(Charsets.UTF_8)
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("_rels/.rels"))
            zip.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>""".trimIndent().toByteArray(Charsets.UTF_8)
            )
            zip.closeEntry()

            val sheetTags = sheets.mapIndexed { idx, (name, _) ->
                """<sheet name="${escapeXml(name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>"""
            }.joinToString("")
            zip.putNextEntry(ZipEntry("xl/workbook.xml"))
            zip.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                    <sheets>$sheetTags</sheets>
                </workbook>""".trimIndent().toByteArray(Charsets.UTF_8)
            )
            zip.closeEntry()

            val sheetRels = sheets.indices.joinToString("") { idx ->
                """<Relationship Id="rId${idx + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${idx + 1}.xml"/>"""
            }
            zip.putNextEntry(ZipEntry("xl/_rels/workbook.xml.rels"))
            zip.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    $sheetRels
                </Relationships>""".trimIndent().toByteArray(Charsets.UTF_8)
            )
            zip.closeEntry()

            sheets.forEachIndexed { idx, (_, rows) ->
                zip.putNextEntry(ZipEntry("xl/worksheets/sheet${idx + 1}.xml"))
                zip.write(buildSheetXml(rows).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    private fun buildSheetXml(rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            sb.append("""<row r="$rNum">""")
            row.forEachIndexed { cIdx, cellVal ->
                val colRef = ('A' + (cIdx % 26)).toString() + rNum
                val asDouble = cellVal.toDoubleOrNull()
                if (asDouble != null && !cellVal.startsWith("202")) {
                    sb.append("""<c r="$colRef"><v>$asDouble</v></c>""")
                } else {
                    sb.append("""<c r="$colRef" t="inlineStr"><is><t>${escapeXml(cellVal)}</t></is></c>""")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun escapeXml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
