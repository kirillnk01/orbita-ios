package ru.csho.diary.ui.report

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import ru.csho.diary.R
import ru.csho.diary.domain.GradeCalculator
import ru.csho.diary.domain.ReportCardAspect
import ru.csho.diary.domain.ReportCardBuilder
import ru.csho.diary.domain.ReportCardRow
import ru.csho.diary.domain.ReportCardTable
import ru.csho.diary.ui.theme.GradeColors
import java.util.Locale

data class ReportCardColors(
    val background: Int,
    val surface: Int,
    val surfaceVariant: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val primary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val outline: Int,
)

data class ReportCardRenderInput(
    val table: ReportCardTable,
    val studentName: String,
    val studentClass: String,
    val school: String,
    val showName: Boolean,
    val showClass: Boolean,
    val showAverage: Boolean,
    val aspect: ReportCardAspect,
    val colors: ReportCardColors,
    val emptyText: String = "Нет предметов для табеля",
)

/**
 * Рисует карточку табеля напрямую в Bitmap через Canvas. Один и тот же
 * рендер используется для живого предпросмотра и для экспорта PNG, поэтому
 * картинка в галерее совпадает с тем, что видно на экране.
 */
object ReportCardRenderer {
    const val WIDTH = 1080

    private const val BASE_WIDTH = 1080f
    private const val PAD = 56f
    private const val HEADER_H = 88f
    private const val GAP_HEADER = 26f
    private const val TITLE_H = 66f
    private const val PERIOD_H = 40f
    private const val GAP_TITLE = 24f
    private const val NAME_H = 70f
    private const val META_H = 36f
    private const val GAP_IDENTITY = 22f
    private const val BADGE_H = 56f
    private const val GAP_BADGE = 26f
    private const val TABLE_HEADER_H = 58f
    private const val ROW_H = 76f
    private const val CELL_H = 122f
    private const val CELL_GAP_X = 20f
    private const val CELL_GAP_Y = 10f
    private const val EMPTY_H = 96f
    private const val GAP_FOOTER = 30f
    private const val FOOTER_H = 36f
    private const val BOTTOM_PAD = 48f

    fun render(
        context: Context,
        input: ReportCardRenderInput,
        width: Int = WIDTH,
        darkLogo: Boolean = false,
    ): Bitmap {
        val safeWidth = width.coerceAtLeast(360)
        val unit = safeWidth / BASE_WIDTH
        val columns = ReportCardBuilder.gridColumns(input.table, input.aspect)
        val height: Int
        val scale: Float
        if (input.aspect.fixed) {
            val target = (safeWidth * input.aspect.heightRatio / input.aspect.widthRatio).toInt()
            val base = baseHeight(input, columns) * unit
            height = target.coerceAtLeast(1)
            scale = if (base <= 0f) 1f else (height / base).coerceAtMost(1.6f)
        } else {
            scale = 1f
            height = (baseHeight(input, columns) * unit).toInt().coerceAtLeast(1)
        }
        val bitmap = Bitmap.createBitmap(safeWidth, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(input.colors.background)
        draw(canvas, context, input, safeWidth, columns, unit * scale, darkLogo)
        return bitmap
    }

    private fun baseHeight(input: ReportCardRenderInput, columns: Int): Float {
        val rows = input.table.rows.size
        var h = PAD + HEADER_H + GAP_HEADER + TITLE_H + PERIOD_H + GAP_TITLE
        if (input.showName || input.showClass) {
            if (input.showName) h += NAME_H
            if (input.showClass) h += META_H
            h += GAP_IDENTITY
        }
        if (input.table.badge != null || input.showAverage) h += BADGE_H + GAP_BADGE
        h += TABLE_HEADER_H
        if (rows == 0) {
            h += EMPTY_H
        } else if (columns == 1) {
            h += rows * ROW_H
        } else {
            val gridRows = ReportCardBuilder.gridRowsCount(rows, columns)
            h += gridRows * CELL_H + (gridRows - 1).coerceAtLeast(0) * CELL_GAP_Y
        }
        h += GAP_FOOTER + FOOTER_H + BOTTOM_PAD
        return h
    }

    private fun draw(
        canvas: Canvas,
        context: Context,
        input: ReportCardRenderInput,
        width: Int,
        columns: Int,
        s: Float,
        darkLogo: Boolean,
    ) {
        val colors = input.colors
        val w = width.toFloat()
        val pad = PAD * s
        val contentW = w - pad * 2f
        var y = pad

        // Шапка: логотип и название приложения.
        val logoSize = HEADER_H * s
        drawLogo(context, canvas, pad, y, logoSize, darkLogo)
        val appX = pad + logoSize + 22f * s
        val appPaint = textPaint(colors.onSurface, 34f * s, bold = true)
        drawLine(
            canvas,
            "Орбита",
            appX,
            y,
            logoSize * 0.58f,
            appPaint,
            contentW - logoSize - 22f * s,
        )
        val appSubPaint = textPaint(colors.onSurfaceVariant, 23f * s)
        drawLine(
            canvas,
            "Электронный дневник",
            appX,
            y + logoSize * 0.46f,
            logoSize * 0.54f,
            appSubPaint,
            contentW - logoSize - 22f * s,
        )
        y += (HEADER_H + GAP_HEADER) * s

        // Заголовок и период.
        val titlePaint = textPaint(colors.onSurface, 54f * s, bold = true)
        drawLine(canvas, "Табель успеваемости", pad, y, TITLE_H * s, titlePaint, contentW)
        y += TITLE_H * s
        val periodPaint = textPaint(colors.onSurfaceVariant, 29f * s)
        drawLine(canvas, input.table.periodLabel, pad, y, PERIOD_H * s, periodPaint, contentW)
        y += (PERIOD_H + GAP_TITLE) * s

        // Ученик, класс и школа (с учётом приватности).
        if (input.showName || input.showClass) {
            if (input.showName) {
                val namePaint = textPaint(colors.onSurface, 56f * s, bold = true)
                drawLine(
                    canvas,
                    input.studentName.ifBlank { "Ученик" },
                    pad,
                    y,
                    NAME_H * s,
                    namePaint,
                    contentW,
                )
                y += NAME_H * s
            }
            if (input.showClass) {
                val meta = listOf(input.studentClass, input.school)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (meta.isNotBlank()) {
                    val metaPaint = textPaint(colors.onSurfaceVariant, 27f * s)
                    drawLine(canvas, meta, pad, y, META_H * s, metaPaint, contentW)
                }
                y += META_H * s
            }
            y += GAP_IDENTITY * s
        }

        // Бейдж «Отличник» / «Хорошист» и общий средний балл.
        if (input.table.badge != null || input.showAverage) {
            val rowH = BADGE_H * s
            val badge = input.table.badge
            if (badge != null) {
                val paint = textPaint(colors.onPrimaryContainer, 29f * s, bold = true)
                val textW = paint.measureText(badge)
                val boxW = textW + 44f * s
                val rect = RectF(pad, y, pad + boxW, y + rowH)
                val boxPaint = fillPaint(colors.primaryContainer)
                canvas.drawRoundRect(rect, rowH / 2f, rowH / 2f, boxPaint)
                drawCentered(canvas, badge, rect.centerX(), y, rowH, paint)
            }
            if (input.showAverage) {
                val avg = input.table.overallAverage
                val text = "Средний балл " + if (avg > 0) {
                    String.format(Locale.US, "%.2f", GradeCalculator.round2(avg))
                } else {
                    "—"
                }
                val paint = textPaint(colors.onSurface, 28f * s, bold = true)
                val textW = paint.measureText(text)
                val boxW = textW + 40f * s
                val left = pad + contentW - boxW
                val rect = RectF(left, y, left + boxW, y + rowH)
                canvas.drawRoundRect(rect, rowH / 2f, rowH / 2f, fillPaint(colors.surfaceVariant))
                drawCentered(canvas, text, rect.centerX(), y, rowH, paint)
            }
            y += (BADGE_H + GAP_BADGE) * s
        }

        val table = input.table
        val rows = table.rows
        val markCols = table.columns.size
        val showAvg = input.showAverage
        val markColW = (if (markCols <= 1) 120f else 62f) * s
        val avgW = 96f * s
        val contentRight = pad + contentW
        val avgLeft = if (showAvg) contentRight - avgW else contentRight
        val marksWidth = markCols * markColW
        val marksStart = if (columns == 1) {
            avgLeft - marksWidth - (if (showAvg) 6f * s else 0f)
        } else {
            pad
        }

        // Шапка таблицы.
        val headerPaint = textPaint(colors.onSurfaceVariant, 22f * s, bold = true)
        val headerCanvas = canvas
        if (columns == 1) {
            drawLine(
                headerCanvas,
                "Предмет",
                pad,
                y,
                TABLE_HEADER_H * s,
                headerPaint,
                (marksStart - pad - 10f * s).coerceAtLeast(40f * s),
            )
            table.columns.forEachIndexed { index, label ->
                val cx = marksStart + (index + 0.5f) * markColW
                drawCenteredEllipsized(
                    headerCanvas,
                    label,
                    cx,
                    y,
                    TABLE_HEADER_H * s,
                    headerPaint,
                    markColW - 4f * s,
                )
            }
            if (showAvg) {
                drawCenteredEllipsized(
                    headerCanvas,
                    "Ср.",
                    avgLeft + avgW / 2f,
                    y,
                    TABLE_HEADER_H * s,
                    headerPaint,
                    avgW,
                )
            }
        } else {
            drawLine(
                headerCanvas,
                "Предмет",
                pad,
                y,
                TABLE_HEADER_H * s,
                headerPaint,
                contentW * 0.6f,
            )
            if (showAvg) {
                val avgPaint = textPaint(colors.onSurfaceVariant, 22f * s, bold = true, align = Paint.Align.RIGHT)
                drawLine(
                    headerCanvas,
                    "Ср. балл",
                    contentRight,
                    y,
                    TABLE_HEADER_H * s,
                    avgPaint,
                )
            }
        }
        y += TABLE_HEADER_H * s

        if (rows.isEmpty()) {
            val emptyPaint = textPaint(colors.onSurfaceVariant, 28f * s)
            drawCenteredEllipsized(
                canvas,
                input.emptyText,
                pad + contentW / 2f,
                y,
                EMPTY_H * s,
                emptyPaint,
                contentW,
            )
            y += EMPTY_H * s
        } else if (columns == 1) {
            val dividerPaint = StrokePaintFactory.divider(colors.outline)
            rows.forEachIndexed { index, row ->
                val top = y + index * ROW_H * s
                val rowH = ROW_H * s
                val namePaint = textPaint(colors.onSurface, 31f * s, bold = true)
                drawLine(
                    canvas,
                    row.name,
                    pad,
                    top,
                    rowH,
                    namePaint,
                    (marksStart - pad - 14f * s).coerceAtLeast(30f * s),
                )
                table.columns.forEachIndexed { columnIndex, _ ->
                    val mark = row.marks.getOrNull(columnIndex)
                    val cx = marksStart + (columnIndex + 0.5f) * markColW
                    drawMark(canvas, mark, cx, top, rowH, 44f * s)
                }
                if (showAvg) {
                    drawAverage(canvas, row, avgLeft + avgW / 2f, top, rowH, s, avgW, colors)
                }
                if (index < rows.lastIndex) {
                    val dy = top + rowH - 0.5f
                    dividerPaint.strokeWidth = 1.4f * s
                    canvas.drawLine(pad, dy, contentRight, dy, dividerPaint)
                }
            }
            y += rows.size * ROW_H * s
        } else {
            val cellW = (contentW - CELL_GAP_X * s) / 2f
            val gridRows = ReportCardBuilder.gridRowsCount(rows.size, 2)
            val cellBg = fillPaint(colors.surface)
            val cellBorder = StrokePaintFactory.outline(colors.outline)
            rows.forEachIndexed { index, row ->
                val gridRow = index / 2
                val col = index % 2
                val left = pad + col * (cellW + CELL_GAP_X * s)
                val top = y + gridRow * (CELL_H + CELL_GAP_Y) * s
                val rect = RectF(left, top, left + cellW, top + CELL_H * s)
                val radius = 20f * s
                canvas.drawRoundRect(rect, radius, radius, cellBg)
                cellBorder.strokeWidth = 1.4f * s
                canvas.drawRoundRect(rect, radius, radius, cellBorder)
                val innerX = left + 16f * s
                val innerW = cellW - 32f * s
                val namePaint = textPaint(colors.onSurface, 26f * s, bold = true)
                drawLine(canvas, row.name, innerX, top + 8f * s, 44f * s, namePaint, innerW)
                val mark = row.marks.firstOrNull()
                val bottomTop = top + 54f * s
                val bottomH = 54f * s
                drawMark(canvas, mark, innerX + 22f * s, bottomTop, bottomH, 42f * s)
                if (showAvg) {
                    drawAverage(
                        canvas,
                        row,
                        left + cellW - 16f * s - 46f * s,
                        bottomTop,
                        bottomH,
                        s,
                        92f * s,
                        colors,
                    )
                }
            }
            y += (gridRows * CELL_H + (gridRows - 1).coerceAtLeast(0) * CELL_GAP_Y) * s
        }

        // Подпись внизу карточки.
        y += GAP_FOOTER * s
        val footerPaint = textPaint(colors.onSurfaceVariant, 23f * s, align = Paint.Align.CENTER)
        footerPaint.alpha = 200
        drawCenteredEllipsized(
            canvas,
            ReportCardBuilder.FOOTER,
            pad + contentW / 2f,
            y,
            FOOTER_H * s,
            footerPaint,
            contentW,
        )
    }

    private fun drawMark(
        canvas: Canvas,
        mark: Int?,
        centerX: Float,
        top: Float,
        lineH: Float,
        size: Float,
    ) {
        if (mark == null) {
            val dashPaint = textPaint(0xFF9E9E9E.toInt(), 26f * (size / 44f), align = Paint.Align.CENTER)
            drawCenteredEllipsized(canvas, "—", centerX, top, lineH, dashPaint, size)
            return
        }
        val safe = mark.coerceIn(1, 5)
        val left = centerX - size / 2f
        val rect = RectF(left, top + (lineH - size) / 2f, left + size, top + (lineH + size) / 2f)
        val radius = 14f * (size / 44f)
        canvas.drawRoundRect(rect, radius, radius, fillPaint(GradeColors.container(safe).toArgb()))
        val paint = textPaint(
            GradeColors.onContainer(safe).toArgb(),
            27f * (size / 44f),
            bold = true,
            align = Paint.Align.CENTER,
        )
        drawCentered(canvas, safe.toString(), centerX, rect.top, rect.height(), paint)
    }

    private fun drawAverage(
        canvas: Canvas,
        row: ReportCardRow,
        centerX: Float,
        top: Float,
        lineH: Float,
        s: Float,
        columnW: Float,
        colors: ReportCardColors,
    ) {
        val avg = row.average
        val text = if (avg > 0) String.format(Locale.US, "%.2f", GradeCalculator.round2(avg)) else "—"
        val dark = Color(colors.background).luminance() < 0.5f
        val color = if (avg > 0) GradeColors.average(avg, dark).toArgb() else colors.onSurfaceVariant
        val paint = textPaint(color, 29f * (columnW / (96f * s)).coerceIn(0.8f, 1.15f) * s, bold = true)
        drawCenteredEllipsized(canvas, text, centerX, top, lineH, paint, columnW)
    }

    private fun drawLogo(
        context: Context,
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        darkLogo: Boolean = false,
    ) {
        val logoRes = if (darkLogo) R.drawable.ic_app_logo_dark else R.drawable.ic_app_logo
        val drawable = runCatching {
            ContextCompat.getDrawable(context, logoRes)
                ?.constantState
                ?.newDrawable()
                ?.mutate()
        }.getOrNull()
        val radius = size * 0.28f
        if (drawable != null) {
            val path = Path().apply {
                addRoundRect(left, top, left + size, top + size, radius, radius, Path.Direction.CW)
            }
            val save = canvas.save()
            canvas.clipPath(path)
            drawable.setBounds(
                left.toInt(),
                top.toInt(),
                (left + size).toInt(),
                (top + size).toInt(),
            )
            drawable.draw(canvas)
            canvas.restoreToCount(save)
        } else {
            val rect = RectF(left, top, left + size, top + size)
            canvas.drawRoundRect(rect, radius, radius, fillPaint(0xFF6544F2.toInt()))
            val paint = textPaint(0xFFFFFFFF.toInt(), size * 0.46f, bold = true, align = Paint.Align.CENTER)
            drawCentered(canvas, "О", left + size / 2f, top, size, paint)
        }
    }

    private fun fillPaint(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun textPaint(
        color: Int,
        size: Float,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT,
    ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size.coerceAtLeast(1f)
        textAlign = align
        typeface = if (bold) {
            Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        } else {
            Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
    }

    private fun drawLine(
        canvas: Canvas,
        text: String,
        x: Float,
        top: Float,
        lineH: Float,
        paint: TextPaint,
        maxWidth: Float? = null,
    ) {
        val fm = paint.fontMetrics
        val baseline = top + lineH / 2f - (fm.ascent + fm.descent) / 2f
        val shown = if (maxWidth != null && maxWidth > 0f) {
            TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
        } else {
            text
        }
        canvas.drawText(shown, x, baseline, paint)
    }

    private fun drawCentered(
        canvas: Canvas,
        text: String,
        centerX: Float,
        top: Float,
        lineH: Float,
        paint: Paint,
    ) {
        val fm = paint.fontMetrics
        val baseline = top + lineH / 2f - (fm.ascent + fm.descent) / 2f
        val savedAlign = paint.textAlign
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(text, centerX, baseline, paint)
        paint.textAlign = savedAlign
    }

    private fun drawCenteredEllipsized(
        canvas: Canvas,
        text: String,
        centerX: Float,
        top: Float,
        lineH: Float,
        paint: TextPaint,
        maxWidth: Float,
    ) {
        val shown = if (maxWidth > 0f) {
            TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
        } else {
            text
        }
        drawCentered(canvas, shown, centerX, top, lineH, paint)
    }

    private object StrokePaintFactory {
        fun divider(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            alpha = 64
            style = Paint.Style.STROKE
        }

        fun outline(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            alpha = 110
            style = Paint.Style.STROKE
        }
    }
}
