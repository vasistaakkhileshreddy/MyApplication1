package com.aegis.mobile.feature.history.domain

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.aegis.mobile.feature.history.data.ScanHistoryEntity
import com.aegis.mobile.feature.riskengine.model.RiskDeduction
import com.aegis.mobile.feature.riskengine.model.UnassessedCheck
import java.io.OutputStream

class PdfReportGenerator {

    fun generateReport(scan: ScanHistoryEntity, outputStream: OutputStream) {
        val pdfDocument = PdfDocument()

        val pageWidth = 595
        val pageHeight = 842
        val marginX = 40f
        val contentWidth = pageWidth - (2 * marginX).toInt()
        val marginTop = 40f
        val marginBottom = 790f

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var currentPage = pdfDocument.startPage(pageInfo)
        var canvas = currentPage.canvas
        var currentY = marginTop

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B") // Dark Slate
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#991B1B") // Crimson
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10f
            typeface = Typeface.DEFAULT
        }

        val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            style = Paint.Style.FILL
        }

        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val tagBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FEF2F2")
            style = Paint.Style.FILL
        }

        val tagBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FCA5A5")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        fun drawHeader() {
            canvas.drawText("AEGIS SECURITY SCAN REPORT", marginX, currentY + 18f, titlePaint)
            currentY += 24f
            canvas.drawText("DEFEND EVERY LAYER  •  EXPERT ANALYSIS", marginX, currentY + 10f, subtitlePaint)
            currentY += 16f
            canvas.drawLine(marginX, currentY, marginX + contentWidth, currentY, linePaint)
            currentY += 16f
        }

        fun drawFooter() {
            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 8f
                typeface = Typeface.DEFAULT
            }
            canvas.drawLine(marginX, 800f, marginX + contentWidth, 800f, linePaint)
            canvas.drawText("AEGIS Security Intelligence System  |  Rules v${scan.scoringRulesVersion}", marginX, 814f, footerPaint)
            val pageStr = "Page $pageNumber"
            val pageStrWidth = footerPaint.measureText(pageStr)
            canvas.drawText(pageStr, marginX + contentWidth - pageStrWidth, 814f, footerPaint)
        }

        fun checkNewPage(neededHeight: Float) {
            if (currentY + neededHeight > marginBottom) {
                drawFooter()
                pdfDocument.finishPage(currentPage)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                currentPage = pdfDocument.startPage(pageInfo)
                canvas = currentPage.canvas
                currentY = marginTop
                drawHeader()
            }
        }

        drawHeader()

        // 1. Scan Metadata Box
        checkNewPage(90f)
        val metaBoxHeight = 80f
        canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + metaBoxHeight, 8f, 8f, cardBgPaint)
        canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + metaBoxHeight, 8f, 8f, cardBorderPaint)

        val col1X = marginX + 16f
        val col2X = marginX + (contentWidth / 2f) + 8f
        var metaY = currentY + 20f

        canvas.drawText("DEVICE MODEL:", col1X, metaY, labelPaint)
        canvas.drawText(scan.deviceModel, col1X + 90f, metaY, boldBodyPaint)
        canvas.drawText("SCAN DATE:", col2X, metaY, labelPaint)
        canvas.drawText(scan.formattedDateTime, col2X + 85f, metaY, boldBodyPaint)

        metaY += 20f
        canvas.drawText("ANDROID VER:", col1X, metaY, labelPaint)
        canvas.drawText("Android ${scan.androidVersion}", col1X + 90f, metaY, boldBodyPaint)
        canvas.drawText("RULES VERSION:", col2X, metaY, labelPaint)
        canvas.drawText("v${scan.scoringRulesVersion}", col2X + 85f, metaY, boldBodyPaint)

        metaY += 20f
        canvas.drawText("SECURITY SCORE:", col1X, metaY, labelPaint)
        val scoreStr = scan.score?.let { "$it / 100" } ?: "Insufficient data"
        canvas.drawText(scoreStr, col1X + 90f, metaY, boldBodyPaint)
        canvas.drawText("COVERAGE:", col2X, metaY, labelPaint)
        canvas.drawText("${scan.coveragePercentage}%", col2X + 85f, metaY, boldBodyPaint)

        currentY += metaBoxHeight + 20f

        // 2. Overview Banner
        checkNewPage(50f)
        canvas.drawText("RISK RATING: ${scan.rating.replace('_', ' ')}", marginX, currentY + 12f, headingPaint)
        currentY += 24f

        val deductions = scan.getDeductionsList()
        val unassessed = scan.getUnassessedChecksList()

        // 3. Security Findings & Recommendations
        checkNewPage(30f)
        canvas.drawText("SECURITY FINDINGS (${deductions.size})", marginX, currentY + 12f, subtitlePaint)
        currentY += 20f

        if (deductions.isEmpty()) {
            checkNewPage(40f)
            canvas.drawText("No security deductions found. All assessed checks passed.", marginX, currentY + 12f, bodyPaint)
            currentY += 24f
        } else {
            for (d in deductions) {
                val titleLayout = buildLayout(d.title, boldBodyPaint, contentWidth - 120)
                val reasonLayout = buildLayout("Finding: ${d.reason}", bodyPaint, contentWidth - 32)
                val recLayout = buildLayout("Recommendation: ${d.recommendation}", bodyPaint, contentWidth - 32)
                val evidenceStr = if (d.isHeuristic) "Evidence: Heuristic Check (Half Weight)" else "Evidence: Verified Finding"
                val evidenceLayout = buildLayout(evidenceStr, labelPaint, contentWidth - 32)

                val cardHeight = 28f + titleLayout.height + reasonLayout.height + recLayout.height + evidenceLayout.height
                checkNewPage(cardHeight + 12f)

                canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + cardHeight, 6f, 6f, cardBgPaint)
                canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + cardHeight, 6f, 6f, cardBorderPaint)

                var cardY = currentY + 14f

                // Title and Deduction tag
                canvas.save()
                canvas.translate(marginX + 14f, cardY)
                titleLayout.draw(canvas)
                canvas.restore()

                val tagText = "-${d.pointsDeducted} pts [${d.severity.name}]"
                val tagWidth = labelPaint.measureText(tagText) + 12f
                val tagX = marginX + contentWidth - tagWidth - 14f
                canvas.drawRoundRect(tagX, cardY - 2f, tagX + tagWidth, cardY + 14f, 4f, 4f, tagBgPaint)
                canvas.drawRoundRect(tagX, cardY - 2f, tagX + tagWidth, cardY + 14f, 4f, 4f, tagBorderPaint)
                canvas.drawText(tagText, tagX + 6f, cardY + 10f, subtitlePaint)

                cardY += titleLayout.height + 6f

                // Evidence Type
                canvas.save()
                canvas.translate(marginX + 14f, cardY)
                evidenceLayout.draw(canvas)
                canvas.restore()

                cardY += evidenceLayout.height + 6f

                // Reason
                canvas.save()
                canvas.translate(marginX + 14f, cardY)
                reasonLayout.draw(canvas)
                canvas.restore()

                cardY += reasonLayout.height + 6f

                // Recommendation
                canvas.save()
                canvas.translate(marginX + 14f, cardY)
                recLayout.draw(canvas)
                canvas.restore()

                currentY += cardHeight + 12f
            }
        }

        // 4. Limitations & Unassessed Checks
        if (unassessed.isNotEmpty()) {
            checkNewPage(30f)
            canvas.drawText("LIMITATIONS & UNASSESSED CHECKS (${unassessed.size})", marginX, currentY + 12f, subtitlePaint)
            currentY += 20f

            for (u in unassessed) {
                val nameLayout = buildLayout(u.checkName, boldBodyPaint, contentWidth - 32)
                val reasonLayout = buildLayout("Reason: ${u.reason}", bodyPaint, contentWidth - 32)
                val evidenceLayout = buildLayout("Evidence: Unavailable / Unassessed", labelPaint, contentWidth - 32)

                val cardHeight = 20f + nameLayout.height + reasonLayout.height + evidenceLayout.height
                checkNewPage(cardHeight + 10f)

                canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + cardHeight, 6f, 6f, cardBgPaint)
                canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + cardHeight, 6f, 6f, cardBorderPaint)

                var cardY = currentY + 12f

                canvas.save()
                canvas.translate(marginX + 14f, cardY)
                nameLayout.draw(canvas)
                canvas.restore()

                cardY += nameLayout.height + 4f

                canvas.save()
                canvas.translate(marginX + 14f, cardY)
                evidenceLayout.draw(canvas)
                canvas.restore()

                cardY += evidenceLayout.height + 4f

                canvas.save()
                canvas.translate(marginX + 14f, cardY)
                reasonLayout.draw(canvas)
                canvas.restore()

                currentY += cardHeight + 10f
            }
        }

        // Finish drawing last footer & output PDF
        drawFooter()
        pdfDocument.finishPage(currentPage)

        try {
            pdfDocument.writeTo(outputStream)
        } finally {
            pdfDocument.close()
        }
    }

    private fun buildLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        val safeWidth = kotlin.math.max(100, width)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.1f)
            .setIncludePad(false)
            .build()
    }
}
