package org.example.jwaleatorio

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import android.view.View
import kotlin.math.min

/** Animação indeterminada leve: não representa uma porcentagem fictícia de download. */
class LoadingIndicator(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val arc = RectF()
    private val play = Path()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val size = min(w, h).toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val radius = size * 0.43f
        arc.set(cx - radius, cy - radius, cx + radius, cy + radius)
        play.reset()
        play.moveTo(cx - size * 0.09f, cy - size * 0.15f)
        play.lineTo(cx - size * 0.09f, cy + size * 0.15f)
        play.lineTo(cx + size * 0.16f, cy)
        play.close()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height).toFloat()
        if (size <= 0f) return
        val phase = (SystemClock.uptimeMillis() % 1600L).toFloat() / 1600f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = size * 0.044f
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = Color.rgb(47, 67, 86)
        canvas.drawArc(arc, 0f, 360f, false, paint)
        paint.color = Color.rgb(145, 202, 230)
        canvas.drawArc(arc, phase * 360f - 90f, 95f, false, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(235, 245, 252)
        canvas.drawPath(play, paint)
        // Redesenha apenas o pequeno indicador e somente enquanto estiver visível.
        if (isShown && windowVisibility == VISIBLE) postInvalidateDelayed(33L)
    }
}
