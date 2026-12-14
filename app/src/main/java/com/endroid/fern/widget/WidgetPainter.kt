package com.endroid.fern.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.text.TextPaint
import android.text.TextUtils
import com.endroid.fern.R

/** What one widget row or tile shows. */
internal class MetricData(
    val label: String,
    val icon: Int,
    val percent: Int,
    /** Pill value line and tile detail line, e.g. "7.7 GB / 10.8 GB". */
    val detail: String,
    /** Pill second line, e.g. "RAM, 71% used". */
    val status: String,
    /** The big number on a tile. */
    val big: String,
)

/**
 * Draws a whole widget into one bitmap at the widget's real size. Doing it this way means every launcher shows
 * exactly the same thing, and resizing never stretches a corner. Colours come from resources, so they follow
 * the wallpaper on Android 12 and later and Fern's green before that.
 */
internal class WidgetPainter(private val ctx: Context, private val wDp: Int, private val hDp: Int) {
    private val res = ctx.resources
    private val scale = WidgetMath.bitmapScale(
        (wDp * res.displayMetrics.density).toInt(), (hDp * res.displayMetrics.density).toInt()
    )
    private val d = res.displayMetrics.density * scale
    private val fontScale = res.configuration.fontScale.coerceIn(0.85f, 1.3f)
    private val w = (wDp * d).toInt().coerceAtLeast(2)
    private val h = (hDp * d).toInt().coerceAtLeast(2)

    private val bg = ctx.getColor(R.color.fern_widget_bg)
    private val fill = ctx.getColor(R.color.fern_widget_fill)
    private val ink = ctx.getColor(R.color.fern_widget_text)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val bold = Typeface.create("sans-serif", Typeface.BOLD)
    private val condensed = Typeface.create("sans-serif-condensed", Typeface.BOLD)

    private fun dp(v: Float) = v * d
    private fun sp(v: Float) = v * d * fontScale

    private fun cardRadius(): Float {
        val system = if (Build.VERSION.SDK_INT >= 31) {
            runCatching { res.getDimension(android.R.dimen.system_app_widget_background_radius) * scale }.getOrNull()
        } else null
        return minOf(system ?: dp(28f), h / 2f)
    }

    /** [frame] is null for a normal draw, or 0 to 3 while the refresh spinner turns. */
    fun render(rows: List<MetricData>, style: WidgetStyle, frame: Int?): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        when (style) {
            WidgetStyle.Pill -> pill(c, rows[0], frame)
            WidgetStyle.Tile -> tile(c, rows[0], frame)
            WidgetStyle.BatteryTile -> batteryTile(c, rows[0], frame)
            WidgetStyle.Overview -> overview(c, rows, frame)
        }
        return bmp
    }

    // ---- shared pieces ----

    private fun card(c: Canvas, radius: Float) {
        paint.style = Paint.Style.FILL
        paint.color = bg
        c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, paint)
    }

    private fun icon(c: Canvas, res: Int, cx: Float, cy: Float, size: Float, frame: Int?) {
        if (frame != null) {
            paint.style = Paint.Style.STROKE
            paint.color = ink
            paint.strokeWidth = dp(2.5f)
            paint.strokeCap = Paint.Cap.ROUND
            val r = size * 0.38f
            c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), frame * 90f, 250f, false, paint)
            paint.style = Paint.Style.FILL
            return
        }
        val dr = ctx.getDrawable(res)?.mutate() ?: return
        dr.setTint(ink)
        val half = (size / 2).toInt()
        dr.setBounds(cx.toInt() - half, cy.toInt() - half, cx.toInt() + half, cy.toInt() + half)
        dr.draw(c)
    }

    /** Draws [s] at [x], fitting it between [minSize] and [base], and returns the baseline-to-baseline height used. */
    private fun line(c: Canvas, s: String, x: Float, baseline: Float, maxW: Float, base: Float, min: Float, face: Typeface, alpha: Int = 255, center: Boolean = false) {
        text.typeface = face
        text.color = ink
        text.alpha = alpha
        val size = WidgetMath.fitTextSize(base, min, maxW) { text.textSize = it; text.measureText(s) }
        text.textSize = size
        val shown = TextUtils.ellipsize(s, text, maxW, TextUtils.TruncateAt.END).toString()
        val px = if (center) x - text.measureText(shown) / 2f else x
        c.drawText(shown, px, baseline, text)
    }

    private fun capsule(c: Canvas, inner: RectF, percent: Int, color: Int) {
        val fw = WidgetMath.capsuleWidth(inner.width(), inner.height(), percent)
        if (fw <= 0f) return
        paint.style = Paint.Style.FILL
        paint.color = color
        val r = inner.height() / 2f
        c.drawRoundRect(RectF(inner.left, inner.top, inner.left + fw, inner.bottom), r, r, paint)
    }

    // ---- styles ----

    /** One row: a usage capsule with the value and status on the left and the icon on the right. */
    private fun row(c: Canvas, m: MetricData, rect: RectF, frame: Int?, withTrack: Boolean) {
        val pad = dp(6f)
        val inner = RectF(rect.left + pad, rect.top + pad, rect.right - pad, rect.bottom - pad)
        val ih = inner.height()
        if (withTrack) {
            paint.style = Paint.Style.FILL
            paint.color = ink
            paint.alpha = 26
            c.drawRoundRect(inner, ih / 2f, ih / 2f, paint)
            paint.alpha = 255
        }
        capsule(c, inner, if (frame != null) 0 else m.percent, fill)
        icon(c, m.icon, inner.right - ih / 2f, inner.centerY(), minOf(dp(24f), ih * 0.55f), frame)

        val left = inner.left + dp(14f)
        val maxW = inner.right - ih - dp(4f) - left
        val vBase = minOf(sp(16f), ih * 0.36f)
        val sBase = minOf(sp(11f), ih * 0.25f)
        text.typeface = bold; text.textSize = vBase
        val vm = text.fontMetrics
        text.typeface = medium; text.textSize = sBase
        val sm = text.fontMetrics
        val vh = vm.descent - vm.ascent
        val sh = sm.descent - sm.ascent
        val total = vh + sh + dp(1f)
        val top = inner.centerY() - total / 2f
        line(c, m.detail, left, top - vm.ascent, maxW, vBase, dp(9f), bold)
        line(c, m.status, left, top + vh + dp(1f) - sm.ascent, maxW, sBase, dp(8f), medium, alpha = 200)
    }

    private fun pill(c: Canvas, m: MetricData, frame: Int?) {
        card(c, h / 2f)
        row(c, m, RectF(0f, 0f, w.toFloat(), h.toFloat()), frame, withTrack = false)
    }

    private fun overview(c: Canvas, rows: List<MetricData>, frame: Int?) {
        card(c, cardRadius())
        val n = minOf(WidgetMath.overviewRows(hDp), rows.size)
        val pad = dp(4f)
        val gap = dp(2f)
        val rowH = (h - 2 * pad - gap * (n - 1)) / n
        for (i in 0 until n) {
            val top = pad + i * (rowH + gap)
            row(c, rows[i], RectF(pad, top, w - pad, top + rowH), if (i == 0) frame else null, withTrack = true)
        }
    }

    private fun tile(c: Canvas, m: MetricData, frame: Int?) {
        val radius = cardRadius()
        card(c, radius)
        val pad = dp(6f)
        val inner = RectF(pad, pad, w - pad, h - pad)
        if (m.percent > 0 && frame == null) {
            val fh = (inner.height() * m.percent / 100f).coerceAtLeast(minOf(inner.width(), dp(48f))).coerceAtMost(inner.height())
            val r = maxOf(radius - pad, dp(12f))
            paint.style = Paint.Style.FILL
            paint.color = fill
            c.drawRoundRect(RectF(inner.left, inner.bottom - fh, inner.right, inner.bottom), r, r, paint)
        }
        val mx = dp(18f)
        val textW = w - 2 * mx

        icon(c, m.icon, w - mx - dp(12f), mx + dp(8f), dp(24f), frame)
        text.typeface = medium; text.textSize = sp(13f)
        line(c, m.label, mx, mx + dp(8f) - (text.fontMetrics.ascent + text.fontMetrics.descent) / 2f, textW - dp(40f), sp(13f), dp(9f), medium, alpha = 220)

        text.typeface = medium; text.textSize = sp(12f)
        val dm = text.fontMetrics
        val detailBase = h - mx - dm.descent
        line(c, m.detail, mx, detailBase, textW, sp(12f), dp(8f), medium, alpha = 220)

        val bigBase = minOf(h * 0.30f, w * 0.36f, sp(64f))
        text.typeface = condensed; text.textSize = bigBase
        val bm = text.fontMetrics
        line(c, m.big, mx, detailBase + dm.ascent - dp(2f) - bm.descent, textW, bigBase, dp(18f), condensed)
    }

    private fun batteryTile(c: Canvas, m: MetricData, frame: Int?) {
        card(c, cardRadius())
        val mx = dp(14f)
        val tipW = dp(7f)
        val bodyH = minOf(h * 0.40f, dp(72f))
        val body = RectF(mx, mx, w - mx - tipW - dp(2f), mx + bodyH)
        val br = minOf(dp(16f), bodyH / 2f)

        paint.style = Paint.Style.FILL
        paint.color = ink
        paint.alpha = 34
        c.drawRoundRect(body, br, br, paint)
        val tipH = bodyH * 0.38f
        c.drawRoundRect(RectF(body.right + dp(2f), body.centerY() - tipH / 2f, body.right + dp(2f) + tipW, body.centerY() + tipH / 2f), dp(3f), dp(3f), paint)
        paint.alpha = 255

        if (frame == null && m.percent > 0) {
            val level = body.left + body.width() * m.percent / 100f
            val clip = Path().apply { addRoundRect(body, br, br, Path.Direction.CW) }
            c.save()
            c.clipPath(clip)
            paint.color = fill
            c.drawRect(body.left, body.top, level, body.bottom, paint)
            if (m.percent in 4..96) {
                paint.color = ink
                paint.alpha = 200
                c.drawRect(level - dp(1f), body.top, level + dp(1f), body.bottom, paint)
                paint.alpha = 255
            }
            c.restore()
        }
        if (frame != null) icon(c, m.icon, body.centerX(), body.centerY(), dp(32f), frame)

        val cx = w / 2f
        val textW = w - 2 * mx
        text.typeface = medium; text.textSize = sp(12f)
        val dm = text.fontMetrics
        val detailBase = h - mx - dm.descent
        line(c, m.detail, cx, detailBase, textW, sp(12f), dp(8f), medium, alpha = 220, center = true)

        val bigBase = minOf(h * 0.30f, w * 0.30f, sp(64f))
        text.typeface = condensed; text.textSize = bigBase
        val bm = text.fontMetrics
        line(c, m.big, cx, detailBase + dm.ascent - dp(2f) - bm.descent, textW, bigBase, dp(18f), condensed, center = true)
    }
}
