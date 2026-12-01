package com.example.data.local

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.domain.ExpenseCategory
import com.example.domain.Formatters
import com.example.domain.PaymentMethod
import com.example.domain.ReportData
import com.example.domain.SavingsBucket
import com.example.domain.SavingsType
import java.io.OutputStream

object ReportExporter {

    fun writeCsvReport(
        outputStream: OutputStream,
        reportData: ReportData,
        expenses: List<ExpenseEntity>,
        incomes: List<IncomeEntity>,
        charities: List<CharityRecordEntity>,
        savings: List<SavingsTransactionEntity>
    ) {
        val sb = StringBuilder()
        sb.append('\uFEFF')

        sb.appendLine("تقرير ميزانيتي - أمان البيت")
        sb.appendLine("الفترة,${escapeCsv(reportData.period.titleAr)},من,${Formatters.formatDateTimeShort(reportData.startMillis)},إلى,${Formatters.formatDateTimeShort(reportData.endMillis)}")
        sb.appendLine()
        sb.appendLine("ملخص الفترة,القيمة (ج.م)")
        sb.appendLine("إجمالي الدخل,${reportData.totalIncome}")
        sb.appendLine("إجمالي المصروفات,${reportData.totalExpenses}")
        sb.appendLine("إجمالي الصدقات,${reportData.totalCharity}")
        sb.appendLine("صافي الادخار,${reportData.totalNetSavings}")
        sb.appendLine()

        sb.appendLine("مقارنة الميزانية المخططة بالفعلية")
        sb.appendLine("البند,المخطط (ج.م),الفعلي (ج.م),الفرق (ج.م)")
        reportData.budgetComparison.forEach { item ->
            sb.appendLine("${escapeCsv(item.titleAr)},${item.planned},${item.actual},${item.planned - item.actual}")
        }
        sb.appendLine()

        sb.appendLine("تفاصيل المصروفات")
        sb.appendLine("التاريخ والوقت,التصنيف,الوصف,طريقة الدفع,المبلغ (ج.م)")
        expenses.filter { it.dateMillis in reportData.startMillis..reportData.endMillis }
            .sortedByDescending { it.dateMillis }
            .forEach { e ->
                sb.appendLine(
                    "${Formatters.formatDateTimeShort(e.dateMillis)}," +
                        "${escapeCsv(ExpenseCategory.fromName(e.category).titleAr)}," +
                        "${escapeCsv(e.description)}," +
                        "${escapeCsv(PaymentMethod.fromName(e.paymentMethod).titleAr)}," +
                        "${e.amount}"
                )
            }
        sb.appendLine()

        sb.appendLine("تفاصيل الدخل")
        sb.appendLine("التاريخ والوقت,المصدر,ملاحظات,المبلغ (ج.م)")
        incomes.filter { it.dateMillis in reportData.startMillis..reportData.endMillis }
            .sortedByDescending { it.dateMillis }
            .forEach { i ->
                sb.appendLine(
                    "${Formatters.formatDateTimeShort(i.dateMillis)}," +
                        "${escapeCsv(i.source)}," +
                        "${escapeCsv(i.notes)}," +
                        "${i.amount}"
                )
            }
        sb.appendLine()

        sb.appendLine("تفاصيل الصدقات")
        sb.appendLine("التاريخ والوقت,المستفيد/الجهة,ملاحظات,المبلغ (ج.م)")
        charities.filter { it.dateMillis in reportData.startMillis..reportData.endMillis }
            .sortedByDescending { it.dateMillis }
            .forEach { c ->
                sb.appendLine(
                    "${Formatters.formatDateTimeShort(c.dateMillis)}," +
                        "${escapeCsv(c.recipient.ifBlank { "غير محدد" })}," +
                        "${escapeCsv(c.notes)}," +
                        "${c.amount}"
                )
            }
        sb.appendLine()

        sb.appendLine("حركات الادخار والطوارئ")
        sb.appendLine("التاريخ والوقت,النوع,الحساب,السبب,المبلغ (ج.م)")
        savings.filter { it.dateMillis in reportData.startMillis..reportData.endMillis }
            .sortedByDescending { it.dateMillis }
            .forEach { s ->
                sb.appendLine(
                    "${Formatters.formatDateTimeShort(s.dateMillis)}," +
                        "${escapeCsv(SavingsType.fromName(s.type).titleAr)}," +
                        "${escapeCsv(SavingsBucket.fromName(s.bucket).titleAr)}," +
                        "${escapeCsv(s.reason)}," +
                        "${s.amount}"
                )
            }

        outputStream.writer(Charsets.UTF_8).use { writer ->
            writer.write(sb.toString())
            writer.flush()
        }
    }

    fun writePdfReport(
        outputStream: OutputStream,
        reportData: ReportData,
        expenses: List<ExpenseEntity>
    ) {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = (pageWidth - margin * 2).toInt()

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin

        val headerBgPaint = Paint().apply { color = Color.rgb(12, 30, 60) }
        val accentPaint = Paint().apply { color = Color.rgb(29, 78, 137) }
        val dividerPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }
        val titlePaint = TextPaint().apply {
            color = Color.WHITE
            textSize = 20f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subtitlePaint = TextPaint().apply {
            color = Color.rgb(219, 234, 254)
            textSize = 12f
            isAntiAlias = true
        }
        val sectionPaint = TextPaint().apply {
            color = Color.rgb(12, 30, 60)
            textSize = 15f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = TextPaint().apply {
            color = Color.rgb(11, 22, 44)
            textSize = 11.5f
            isAntiAlias = true
        }

        fun drawRtlText(text: String, paint: TextPaint, topY: Float, width: Int = contentWidth): Float {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.15f)
                .build()
            canvas.save()
            canvas.translate(margin, topY)
            layout.draw(canvas)
            canvas.restore()
            return topY + layout.height
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - margin) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin
            }
        }

        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 74f, 12f, 12f, headerBgPaint)
        drawRtlText("تقرير ميزانيتي – أمان البيت", titlePaint, y + 14f, contentWidth - 24)
        drawRtlText(
            "الفترة: ${reportData.period.titleAr} (${Formatters.formatDateShort(reportData.startMillis)} - ${Formatters.formatDateShort(reportData.endMillis)})",
            subtitlePaint,
            y + 44f,
            contentWidth - 24
        )
        y += 92f

        y = drawRtlText("الملخص المالي", sectionPaint, y) + 6f
        val summaryLines = listOf(
            "إجمالي الدخل: ${Formatters.formatEgp(reportData.totalIncome)}",
            "إجمالي المصروفات: ${Formatters.formatEgp(reportData.totalExpenses)}",
            "إجمالي الصدقات المخرجة: ${Formatters.formatEgp(reportData.totalCharity)}",
            "صافي الادخار والطوارئ: ${Formatters.formatEgp(reportData.totalNetSavings)}"
        )
        summaryLines.forEach { line ->
            y = drawRtlText("• $line", bodyPaint, y) + 4f
        }
        y += 10f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 14f

        y = drawRtlText("مقارنة الميزانية المخططة بالإنفاق الفعلي", sectionPaint, y) + 6f
        reportData.budgetComparison.forEach { item ->
            ensureSpace(26f)
            val diff = item.planned - item.actual
            val line = "${item.titleAr}: المخطط ${Formatters.formatEgp(item.planned)} | الفعلي ${Formatters.formatEgp(item.actual)} | المتبقي ${Formatters.formatEgp(diff)}"
            y = drawRtlText(line, bodyPaint, y) + 5f
        }
        y += 10f
        canvas.drawLine(margin, y, pageWidth - margin, y, accentPaint)
        y += 14f

        y = drawRtlText("توزيع المصروفات حسب التصنيف", sectionPaint, y) + 6f
        if (reportData.expenseBreakdown.isEmpty()) {
            y = drawRtlText("لا توجد مصروفات مسجلة في هذه الفترة.", bodyPaint, y) + 6f
        } else {
            reportData.expenseBreakdown.forEach { b ->
                ensureSpace(24f)
                val line = "${b.category.titleAr}: ${Formatters.formatEgp(b.amount)} (${Formatters.formatPercent(b.percentage)})"
                y = drawRtlText("• $line", bodyPaint, y) + 4f
            }
        }
        y += 10f

        val periodExpenses = expenses
            .filter { it.dateMillis in reportData.startMillis..reportData.endMillis }
            .sortedByDescending { it.dateMillis }
        if (periodExpenses.isNotEmpty()) {
            ensureSpace(40f)
            y = drawRtlText("سجل المصروفات (${periodExpenses.size} عملية)", sectionPaint, y) + 6f
            periodExpenses.take(40).forEach { e ->
                ensureSpace(26f)
                val catName = ExpenseCategory.fromName(e.category).titleAr
                val desc = if (e.description.isBlank()) catName else "$catName - ${e.description}"
                val line = "${Formatters.formatDateTimeShort(e.dateMillis)} | $desc | ${Formatters.formatEgp(e.amount)}"
                y = drawRtlText(line, bodyPaint, y) + 4f
            }
        }

        document.finishPage(page)
        outputStream.use { document.writeTo(it) }
        document.close()
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return "\"$cleaned\""
    }
}
