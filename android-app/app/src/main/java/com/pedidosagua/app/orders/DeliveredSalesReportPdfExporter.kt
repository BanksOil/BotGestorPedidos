package com.pedidosagua.app.orders

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.pedidosagua.app.R
import com.pedidosagua.app.data.model.OrderSummary
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

fun shareDeliveredSalesReportPdf(
    context: Context,
    report: DeliveredSalesReport
): Result<File> = runCatching {
    val outputFile = createDeliveredSalesReportPdf(context, report)
    val fileUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        outputFile
    )

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_SUBJECT, "Reporte de ventas ${report.reportDate}")
        putExtra(Intent.EXTRA_STREAM, fileUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    context.startActivity(
        Intent.createChooser(shareIntent, "Compartir reporte PDF")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

    outputFile
}

private fun createDeliveredSalesReportPdf(
    context: Context,
    report: DeliveredSalesReport
): File {
    val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
    val outputFile = File(reportsDir, "reporte-ventas-${report.reportDate}.pdf")
    if (outputFile.exists()) {
        outputFile.delete()
    }

    val document = PdfDocument()
    val writer = ReportPdfWriter(
        context = context,
        document = document,
        title = "Reporte de ventas",
        subtitle = formatReportDate(report.reportDate)
    )

    writer.drawExecutiveSummary(report)
    writer.drawFlavorHighlights(report.flavorTotals)
    writer.drawOrdersDetail(report.orders)
    writer.finish()

    FileOutputStream(outputFile).use { stream ->
        document.writeTo(stream)
    }
    document.close()
    return outputFile
}

private class ReportPdfWriter(
    context: Context,
    private val document: PdfDocument,
    private val title: String,
    private val subtitle: String
) {
    private val logoBitmap: Bitmap? = BitmapFactory.decodeResource(context.resources, R.drawable.app_start_logo)

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 22f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(220, 255, 255, 255)
        textSize = 11f
    }
    private val sectionTagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(173, 58, 105)
        textSize = 10f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(87, 24, 54)
        textSize = 17f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val sectionBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(95, 78, 90)
        textSize = 10.5f
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(66, 52, 61)
        textSize = 10.5f
    }
    private val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(66, 52, 61)
        textSize = 10.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val metricValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(79, 16, 51)
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val metricLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(117, 93, 110)
        textSize = 9f
    }
    private val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(132, 116, 125)
        textSize = 8.5f
    }
    private val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(220, 46, 118)
    }
    private val heroSecondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 139, 62)
    }
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        setShadowLayer(8f, 0f, 2f, Color.argb(20, 82, 24, 46))
    }
    private val softCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 247, 251)
    }
    private val accentLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 186, 75)
    }
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(237, 225, 233)
        strokeWidth = 1f
    }

    private val pageWidth = 595
    private val pageHeight = 842
    private val marginLeft = 34f
    private val marginRight = 34f
    private val marginTop = 32f
    private val marginBottom = 30f
    private val contentWidth = pageWidth - marginLeft - marginRight
    private val cardGap = 12f

    private var pageNumber = 0
    private var currentPage = startPage()
    private var canvas = currentPage.canvas
    private var currentY = marginTop

    init {
        drawPageChrome(firstPage = true)
    }

    fun drawExecutiveSummary(report: DeliveredSalesReport) {
        drawSectionHeader(
            tag = "RESUMEN EJECUTIVO",
            title = "Corte corporativo del dia",
            description = "Vista consolidada de entregas, botellas y venta total para la fecha seleccionada."
        )

        val cards = listOf(
            MetricCard("Fecha", formatReportDate(report.reportDate), Color.rgb(255, 237, 245)),
            MetricCard("Pedidos entregados", report.totalOrders.toString(), Color.rgb(240, 247, 255)),
            MetricCard("Botellas vendidas", report.totalBottles.toString(), Color.rgb(243, 251, 241)),
            MetricCard("Venta total", report.totalAmount.toPdfCurrency(), Color.rgb(255, 246, 230))
        )
        drawMetricCards(cards)
        drawSpacer(16f)
    }

    fun drawFlavorHighlights(flavorTotals: List<FlavorBottleSummary>) {
        drawSectionHeader(
            tag = "SABORES DESTACADOS",
            title = "Composicion por sabor",
            description = if (flavorTotals.isEmpty()) {
                "No hay sabores registrados para la fecha elegida."
            } else {
                "Distribucion de botellas vendidas por sabor para facilitar seguimiento de demanda."
            }
        )

        if (flavorTotals.isEmpty()) {
            drawEmptyState("No hay sabores para mostrar en este reporte.")
            drawSpacer(10f)
            return
        }

        val columnWidth = (contentWidth - cardGap) / 2f
        var column = 0
        var rowTop = currentY
        var rowHeight = 0f

        flavorTotals.forEach { item ->
            val cardHeight = estimateFlavorCardHeight(item, columnWidth)
            ensureSpaceForCard(cardHeight)
            if (column == 0) {
                rowTop = currentY
                rowHeight = cardHeight
            } else {
                rowHeight = max(rowHeight, cardHeight)
            }

            val x = marginLeft + (column * (columnWidth + cardGap))
            drawFlavorCard(item, x, rowTop, columnWidth, cardHeight)
            column += 1

            if (column == 2) {
                currentY = rowTop + rowHeight + 10f
                column = 0
            }
        }

        if (column != 0) {
            currentY = rowTop + rowHeight + 10f
        }

        drawSpacer(8f)
    }

    fun drawOrdersDetail(orders: List<OrderSummary>) {
        drawSectionHeader(
            tag = "DETALLE OPERATIVO",
            title = "Pedidos entregados",
            description = if (orders.isEmpty()) {
                "No hay pedidos entregados para la fecha seleccionada."
            } else {
                "Cada tarjeta resume cliente, folio, monto y sabores entregados para un seguimiento claro."
            }
        )

        if (orders.isEmpty()) {
            drawEmptyState("No hay pedidos entregados para la fecha seleccionada.")
            return
        }

        orders.forEachIndexed { index, order ->
            val height = estimateOrderCardHeight(index + 1, order, order.toOrderTotalAmount())
            ensureSpaceForCard(height)
            drawOrderCard(index + 1, order, order.toOrderTotalAmount(), height)
            currentY += height + 10f
        }
    }

    fun finish() {
        finishPage()
    }

    private fun drawPageChrome(firstPage: Boolean) {
        canvas.drawColor(Color.rgb(252, 248, 251))
        currentY = marginTop

        if (firstPage) {
            val heroRect = RectF(marginLeft, currentY, pageWidth - marginRight, currentY + 118f)
            canvas.drawRoundRect(heroRect, 26f, 26f, heroPaint)

            val highlightRect = RectF(
                heroRect.right - 180f,
                heroRect.top + 12f,
                heroRect.right - 16f,
                heroRect.bottom - 12f
            )
            canvas.drawRoundRect(highlightRect, 24f, 24f, heroSecondaryPaint)

            canvas.drawText(title, heroRect.left + 18f, heroRect.top + 34f, titlePaint)
            canvas.drawText(subtitle, heroRect.left + 18f, heroRect.top + 52f, subtitlePaint)
            drawWrappedText(
                text = "Fruta Mix · Reporte de ventas y entregas con enfoque operativo y comercial.",
                x = heroRect.left + 18f,
                y = heroRect.top + 76f,
                maxWidth = 250f,
                paint = subtitlePaint
            )

            logoBitmap?.let { bitmap ->
                val rect = RectF(
                    heroRect.right - 140f,
                    heroRect.top + 16f,
                    heroRect.right - 20f,
                    heroRect.bottom - 16f
                )
                canvas.drawBitmap(bitmap, null, rect, null)
            }

            currentY = heroRect.bottom + 22f
        } else {
            val barRect = RectF(marginLeft, currentY, pageWidth - marginRight, currentY + 40f)
            canvas.drawRoundRect(barRect, 18f, 18f, softCardPaint)
            canvas.drawText("Reporte de ventas · Fruta Mix", barRect.left + 14f, barRect.top + 24f, sectionTitlePaint)
            canvas.drawText(subtitle, barRect.right - 110f, barRect.top + 24f, smallPaint)
            currentY = barRect.bottom + 18f
        }
    }

    private fun drawSectionHeader(tag: String, title: String, description: String) {
        ensureSpace(62f)
        canvas.drawText(tag, marginLeft, currentY, sectionTagPaint)
        currentY += sectionTagPaint.lineHeight()
        canvas.drawText(title, marginLeft, currentY, sectionTitlePaint)
        currentY += sectionTitlePaint.lineHeight()
        currentY = drawWrappedText(
            text = description,
            x = marginLeft,
            y = currentY,
            maxWidth = contentWidth,
            paint = sectionBodyPaint
        )
        currentY += 8f
    }

    private fun drawMetricCards(cards: List<MetricCard>) {
        val cardWidth = (contentWidth - cardGap) / 2f
        val cardHeight = 68f
        cards.chunked(2).forEach { row ->
            ensureSpaceForCard(cardHeight)
            row.forEachIndexed { index, metric ->
                val left = marginLeft + (index * (cardWidth + cardGap))
                val rect = RectF(left, currentY, left + cardWidth, currentY + cardHeight)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = metric.backgroundColor }
                canvas.drawRoundRect(rect, 20f, 20f, bgPaint)
                canvas.drawRoundRect(rect, 20f, 20f, cardPaint)
                canvas.drawRoundRect(rect, 20f, 20f, bgPaint)
                canvas.drawText(metric.label, rect.left + 12f, rect.top + 22f, metricLabelPaint)
                drawWrappedText(
                    text = metric.value,
                    x = rect.left + 12f,
                    y = rect.top + 46f,
                    maxWidth = rect.width() - 24f,
                    paint = metricValuePaint
                )
            }
            currentY += cardHeight + 10f
        }
    }

    private fun drawFlavorCard(
        item: FlavorBottleSummary,
        left: Float,
        top: Float,
        width: Float,
        height: Float
    ) {
        val rect = RectF(left, top, left + width, top + height)
        canvas.drawRoundRect(rect, 18f, 18f, softCardPaint)

        val badgeRect = RectF(rect.left + 12f, rect.top + 12f, rect.left + 58f, rect.top + 36f)
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(231, 240, 255) }
        canvas.drawRoundRect(badgeRect, 12f, 12f, badgePaint)
        canvas.drawText(item.totalBottles.toString(), badgeRect.left + 10f, badgeRect.top + 16f, bodyBoldPaint)

        var textY = rect.top + 58f
        textY = drawWrappedText(
            text = item.flavorName,
            x = rect.left + 12f,
            y = textY,
            maxWidth = rect.width() - 24f,
            paint = bodyBoldPaint
        )
        drawWrappedText(
            text = "Botellas registradas en el corte del dia.",
            x = rect.left + 12f,
            y = textY + 4f,
            maxWidth = rect.width() - 24f,
            paint = smallPaint
        )
    }

    private fun drawOrderCard(number: Int, order: OrderSummary, amount: Double, height: Float) {
        val rect = RectF(marginLeft, currentY, pageWidth - marginRight, currentY + height)
        canvas.drawRoundRect(rect, 22f, 22f, cardPaint)

        val accentRect = RectF(rect.left, rect.top, rect.left + 10f, rect.bottom)
        canvas.drawRoundRect(accentRect, 22f, 22f, heroPaint)
        canvas.drawRect(accentRect.right - 5f, accentRect.top, accentRect.right, accentRect.bottom, heroPaint)

        val headerBadge = RectF(rect.left + 22f, rect.top + 14f, rect.left + 58f, rect.top + 38f)
        val headerBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 234, 242) }
        canvas.drawRoundRect(headerBadge, 12f, 12f, headerBadgePaint)
        canvas.drawText(number.toString(), headerBadge.left + 13f, headerBadge.top + 16f, bodyBoldPaint)

        var textY = rect.top + 32f
        textY = drawWrappedText(
            text = order.customerName,
            x = rect.left + 68f,
            y = textY,
            maxWidth = rect.width() - 180f,
            paint = sectionTitlePaint
        )

        canvas.drawText(
            order.orderNumber ?: "Pedido sin folio",
            rect.right - 124f,
            rect.top + 32f,
            bodyBoldPaint
        )

        canvas.drawLine(rect.left + 22f, rect.top + 48f, rect.right - 22f, rect.top + 48f, dividerPaint)

        var contentY = rect.top + 66f
        contentY = drawWrappedText(
            text = "Entrega: ${order.deliveredAt.toPdfFriendlyTime()}   ·   Botellas: ${order.totalBottles}   ·   Sabores: ${order.items.size}",
            x = rect.left + 22f,
            y = contentY,
            maxWidth = rect.width() - 44f,
            paint = bodyPaint
        )
        contentY = drawWrappedText(
            text = "Monto total: ${amount.toPdfCurrency()}",
            x = rect.left + 22f,
            y = contentY + 4f,
            maxWidth = rect.width() - 44f,
            paint = bodyBoldPaint
        )
        drawWrappedText(
            text = "Sabores: ${order.items.joinToString(", ") { item -> "${item.flavorNameSnapshot} x${item.quantity}" }}",
            x = rect.left + 22f,
            y = contentY + 6f,
            maxWidth = rect.width() - 44f,
            paint = bodyPaint
        )
    }

    private fun drawEmptyState(message: String) {
        val rect = RectF(marginLeft, currentY, pageWidth - marginRight, currentY + 58f)
        ensureSpaceForCard(rect.height())
        canvas.drawRoundRect(rect, 18f, 18f, softCardPaint)
        drawWrappedText(
            text = message,
            x = rect.left + 14f,
            y = rect.top + 24f,
            maxWidth = rect.width() - 28f,
            paint = bodyPaint
        )
        currentY = rect.bottom + 10f
    }

    private fun drawFooter() {
        val footerY = pageHeight - 14f
        canvas.drawLine(marginLeft, footerY - 12f, pageWidth - marginRight, footerY - 12f, dividerPaint)
        canvas.drawText("Fruta Mix · Otro nivel de sabor", marginLeft, footerY, smallPaint)
        val pageText = "Pagina $pageNumber"
        canvas.drawText(
            pageText,
            pageWidth - marginRight - smallPaint.measureText(pageText),
            footerY,
            smallPaint
        )
    }

    private fun drawWrappedText(
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: Paint
    ): Float {
        var localY = y
        wrapText(text, paint, maxWidth).forEach { line ->
            ensureSpace(paint.lineHeight())
            canvas.drawText(line, x, localY, paint)
            localY += paint.lineHeight()
        }
        return localY
    }

    private fun estimateFlavorCardHeight(item: FlavorBottleSummary, width: Float): Float {
        val titleLines = wrapText(item.flavorName, bodyBoldPaint, width - 24f).size
        return 74f + (titleLines * bodyBoldPaint.lineHeight())
    }

    private fun estimateOrderCardHeight(number: Int, order: OrderSummary, amount: Double): Float {
        val headerLines = wrapText(order.customerName, sectionTitlePaint, contentWidth - 190f).size
        val infoLines = wrapText(
            "Entrega: ${order.deliveredAt.toPdfFriendlyTime()}   ·   Botellas: ${order.totalBottles}   ·   Sabores: ${order.items.size}",
            bodyPaint,
            contentWidth - 44f
        ).size
        val amountLines = wrapText(
            "Monto total: ${amount.toPdfCurrency()}",
            bodyBoldPaint,
            contentWidth - 44f
        ).size
        val flavorsLines = wrapText(
            "Sabores: ${order.items.joinToString(", ") { item -> "${item.flavorNameSnapshot} x${item.quantity}" }}",
            bodyPaint,
            contentWidth - 44f
        ).size
        val linesHeight =
            (headerLines * sectionTitlePaint.lineHeight()) +
            (infoLines * bodyPaint.lineHeight()) +
            (amountLines * bodyBoldPaint.lineHeight()) +
            (flavorsLines * bodyPaint.lineHeight())
        return max(122f, 62f + linesHeight)
    }

    private fun drawSpacer(height: Float) {
        ensureSpace(height)
        currentY += height
    }

    private fun ensureSpaceForCard(requiredHeight: Float) {
        ensureSpace(requiredHeight + 4f)
    }

    private fun ensureSpace(requiredHeight: Float) {
        if (currentY + requiredHeight <= pageHeight - marginBottom) {
            return
        }
        finishPage()
        currentPage = startPage()
        canvas = currentPage.canvas
        drawPageChrome(firstPage = false)
    }

    private fun finishPage() {
        drawFooter()
        document.finishPage(currentPage)
    }

    private fun startPage(): PdfDocument.Page {
        pageNumber += 1
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        return document.startPage(pageInfo)
    }

    private data class MetricCard(
        val label: String,
        val value: String,
        val backgroundColor: Int
    )
}

private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
    if (text.isBlank()) return listOf("")
    val lines = mutableListOf<String>()
    var remaining = text.trim()

    while (remaining.isNotEmpty()) {
        var count = paint.breakText(remaining, true, maxWidth, null)
        if (count >= remaining.length) {
            lines += remaining
            break
        }

        val candidate = remaining.substring(0, count)
        val breakIndex = candidate.lastIndexOf(' ')
        if (breakIndex > 0) {
            count = breakIndex
        }

        lines += remaining.substring(0, count).trimEnd()
        remaining = remaining.substring(count).trimStart()
    }

    return lines
}

private fun Paint.lineHeight(): Float {
    val metrics = fontMetrics
    return ceil((metrics.descent - metrics.ascent).toDouble()).toFloat() + 3f
}

private fun formatReportDate(rawDate: String): String {
    return runCatching {
        LocalDate.parse(rawDate).format(
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("es", "MX"))
        )
    }.getOrDefault(rawDate)
}

private fun Double.toPdfCurrency(): String {
    return String.format(Locale("es", "MX"), "$%,.2f", this)
}

private fun String?.toPdfFriendlyTime(): String {
    if (this.isNullOrBlank()) return "Sin hora"
    return runCatching {
        val instant = Instant.parse(this)
        val formatter = DateTimeFormatter.ofPattern("HH:mm", Locale("es", "MX"))
            .withZone(ZoneId.systemDefault())
        formatter.format(instant)
    }.getOrElse { "Sin hora" }
}
