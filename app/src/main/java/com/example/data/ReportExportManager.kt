package com.example.data

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExportedReportResult(
    val fileName: String,
    val filePath: String,
    val format: String,
    val contentPreview: String
)

object ReportExportManager {
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    private val fileStampFormatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)

    /**
     * One CSV field (RFC 4180): quoted when it holds a comma, quote or line break, with quotes doubled.
     * Text that a spreadsheet would run as a formula (starting with = + - @, tab or carriage return)
     * gets a leading apostrophe, so a product or customer name cannot run anything in Excel or Sheets.
     * Numbers are written as they are.
     */
    fun csvField(value: Any?): String {
        if (value == null) return ""
        if (value is Number) return value.toString()
        var text = value.toString()
        if (text.isNotEmpty() && text[0] in FORMULA_PREFIXES) text = "'$text"
        val needsQuotes = text.any { it == ',' || it == '"' || it == '\n' || it == '\r' || it == ';' }
        return if (needsQuotes) "\"" + text.replace("\"", "\"\"") + "\"" else text
    }

    fun csvRow(vararg values: Any?): String = values.joinToString(",") { csvField(it) }

    private val FORMULA_PREFIXES = setOf('=', '+', '-', '@', '\t', '\r')

    fun exportCsv(
        context: Context,
        transactions: List<MerchantTransactionEntity>,
        products: List<MerchantProductEntity>,
        orders: List<OrderEntity>
    ): ExportedReportResult {
        val sb = StringBuilder()
        sb.appendLine("# BEAUTIZY DZ — RAPPORT FINANCIER & STOCKS (CSV)")
        sb.appendLine("# Date: ${dateFormatter.format(Date())}")
        sb.appendLine()
        sb.appendLine("SECTION_FINANCES")
        sb.appendLine("ID,TYPE,CATEGORY,DESCRIPTION,AMOUNT_DZD,REFERENCE,DATE")
        transactions.forEach { tx ->
            sb.appendLine(csvRow(tx.id, tx.type, tx.category, tx.description, tx.amountDzd, tx.referenceCode, dateFormatter.format(Date(tx.timestamp))))
        }
        sb.appendLine()
        sb.appendLine("SECTION_INVENTAIRE")
        sb.appendLine("SKU,NAME_FR,BRAND,COST_DZD,SALE_DZD,STOCK_QTY,MIN_ALERT")
        products.forEach { p ->
            sb.appendLine(csvRow(p.sku, p.nameFr, p.brand, p.costPriceDzd, p.salePriceDzd, p.stockQuantity, p.minStockAlert))
        }
        sb.appendLine()
        sb.appendLine("SECTION_COMMANDES")
        sb.appendLine("ORDER_CODE,SOURCE,CUSTOMER,WILAYA,TOTAL_DZD,STATUS")
        orders.forEach { o ->
            sb.appendLine(csvRow(o.orderCode, o.source, o.customerName, o.wilayaCode, o.totalDzd, o.status))
        }

        val content = sb.toString()
        val fileName = "beautizy_dz_report_${fileStampFormatter.format(Date())}.csv"
        val outFile = writeToExportsDir(context, fileName, content)
        return ExportedReportResult(
            fileName = fileName,
            filePath = outFile.absolutePath,
            format = "CSV",
            contentPreview = content
        )
    }

    fun exportTxt(
        context: Context,
        transactions: List<MerchantTransactionEntity>,
        products: List<MerchantProductEntity>,
        orders: List<OrderEntity>
    ): ExportedReportResult {
        val totalRev = transactions.filter { it.type == "REVENUE" }.sumOf { it.amountDzd }
        val totalExp = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amountDzd }
        val net = totalRev - totalExp

        val sb = StringBuilder()
        sb.appendLine("====================================================")
        sb.appendLine("         BEAUTIZY DZ — BILAN COMMERÇANT (TXT)       ")
        sb.appendLine("====================================================")
        sb.appendLine("Généré le : ${dateFormatter.format(Date())}")
        sb.appendLine("Recettes totales : $totalRev DA")
        sb.appendLine("Dépenses totales : $totalExp DA")
        sb.appendLine("Solde Net        : $net DA")
        sb.appendLine("Commandes        : ${orders.size}")
        sb.appendLine("Références Stock : ${products.size}")
        sb.appendLine("----------------------------------------------------")
        sb.appendLine("DERNIÈRES OPÉRATIONS:")
        transactions.take(15).forEach { tx ->
            val sign = if (tx.type == "REVENUE") "+" else "-"
            sb.appendLine("  [$sign${tx.amountDzd} DA] ${tx.category} — ${tx.description} (${tx.referenceCode})")
        }
        sb.appendLine("----------------------------------------------------")
        sb.appendLine("ÉTAT DES STOCKS:")
        products.forEach { p ->
            val alert = if (p.stockQuantity <= p.minStockAlert) " [ALERTE STOCK]" else ""
            sb.appendLine("  • ${p.sku} | ${p.nameFr} : ${p.stockQuantity} u. @ ${p.salePriceDzd} DA$alert")
        }
        sb.appendLine("====================================================")

        val content = sb.toString()
        val fileName = "beautizy_dz_bilan_${fileStampFormatter.format(Date())}.txt"
        val outFile = writeToExportsDir(context, fileName, content)
        return ExportedReportResult(
            fileName = fileName,
            filePath = outFile.absolutePath,
            format = "TXT",
            contentPreview = content
        )
    }

    fun exportDailyZReport(
        context: Context,
        transactions: List<MerchantTransactionEntity>,
        products: List<MerchantProductEntity>,
        orders: List<OrderEntity>
    ): ExportedReportResult {
        val posRev = orders.filter { it.source == "POS" && it.status != "CANCELLED" }.sumOf { it.totalDzd }
        val marketRev = orders.filter { it.source == "MARKETPLACE" && it.status != "CANCELLED" }.sumOf { it.totalDzd }
        val totalRev = transactions.filter { it.type == "REVENUE" }.sumOf { it.amountDzd }
        val totalExp = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amountDzd }
        val totalDiscounts = orders.sumOf { it.discountDzd }
        val netDrawer = totalRev - totalExp
        val lowStock = products.filter { it.stockQuantity <= it.minStockAlert }

        val sb = StringBuilder()
        sb.appendLine("====================================================")
        sb.appendLine("     BEAUTIZY DZ — CLÔTURE Z DE CAISSE DU JOUR      ")
        sb.appendLine("====================================================")
        sb.appendLine("Horodatage        : ${dateFormatter.format(Date())}")
        sb.appendLine("Ventes POS Caisse : $posRev DA")
        sb.appendLine("Commandes Boutique: $marketRev DA")
        sb.appendLine("Remises accordées : $totalDiscounts DA")
        sb.appendLine("Total Recettes    : $totalRev DA")
        sb.appendLine("Total Dépenses    : $totalExp DA")
        sb.appendLine("Fond de Caisse Net: $netDrawer DA")
        sb.appendLine("Nombre Commandes  : ${orders.size}")
        sb.appendLine("----------------------------------------------------")
        sb.appendLine("RÉASSORT PRIORITAIRE (${lowStock.size} réf.):")
        if (lowStock.isEmpty()) {
            sb.appendLine("  Aucun article sous le seuil d'alerte.")
        } else {
            lowStock.forEach { p ->
                sb.appendLine("  • ${p.sku} | ${p.nameFr} : ${p.stockQuantity}/${p.minStockAlert} u.")
            }
        }
        sb.appendLine("====================================================")

        val content = sb.toString()
        val fileName = "beautizy_dz_cloture_z_${fileStampFormatter.format(Date())}.txt"
        val outFile = writeToExportsDir(context, fileName, content)
        return ExportedReportResult(
            fileName = fileName,
            filePath = outFile.absolutePath,
            format = "CLÔTURE Z",
            contentPreview = content
        )
    }

    private fun writeToExportsDir(context: Context, fileName: String, content: String): File {
        val exportsDir = File(context.filesDir, "exports")
        if (!exportsDir.exists()) {
            exportsDir.mkdirs()
        }
        val file = File(exportsDir, fileName)
        file.writeText(content, Charsets.UTF_8)
        return file
    }
}
