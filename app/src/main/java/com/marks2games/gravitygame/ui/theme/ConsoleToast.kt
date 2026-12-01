package com.marks2games.gravitygame.ui.theme

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.toArgb
import kotlin.math.roundToInt

@Suppress("DEPRECATION") // A custom foreground toast replaces Android's icon-bearing text toast.
internal fun showConsoleToast(context: Context, @StringRes message: Int) {
    val density = context.resources.displayMetrics.density
    val text = TextView(context).apply {
        setText(message)
        setTextColor(ConsoleColors.onSurface.toArgb())
        textSize = 14f
        setPadding(
            (16 * density).roundToInt(),
            (10 * density).roundToInt(),
            (16 * density).roundToInt(),
            (10 * density).roundToInt(),
        )
        background = ConsoleToastFrame(density)
    }
    Toast(context).apply {
        duration = Toast.LENGTH_SHORT
        view = text
        show()
    }
}

private class ConsoleToastFrame(private val density: Float) : Drawable() {
    private val path = Path()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ConsoleColors.surfaceContainerHigh.toArgb()
    }
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ConsoleColors.outline.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = density
    }

    override fun draw(canvas: Canvas) {
        val inset = outline.strokeWidth / 2f
        val left = bounds.left + inset
        val top = bounds.top + inset
        val right = bounds.right - inset
        val bottom = bounds.bottom - inset
        val cut = minOf(7 * density, (right - left) / 2f, (bottom - top) / 2f)
        path.rewind()
        path.moveTo(left, top)
        path.lineTo(right - cut, top)
        path.lineTo(right, top + cut)
        path.lineTo(right, bottom)
        path.lineTo(left + cut, bottom)
        path.lineTo(left, bottom - cut)
        path.close()
        canvas.drawPath(path, fill)
        canvas.drawPath(path, outline)
    }

    override fun setAlpha(alpha: Int) {
        fill.alpha = alpha
        outline.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fill.colorFilter = colorFilter
        outline.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Required by Drawable")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
