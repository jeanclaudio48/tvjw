package org.example.jwaleatorio

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min

/** Native, offline rendering of the approved 960 x 540 artwork. No WebView or video decoder. */
class LoadingScene(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val wordmark = BitmapFactory.decodeResource(resources, R.drawable.loading_wordmark)
    private val wordmarkBounds = RectF(300f, 89f, 660f, 134f)
    private val bold = Typeface.create("sans-serif", Typeface.BOLD)
    private val regular = Typeface.create("sans-serif", Typeface.NORMAL)
    private val start = SystemClock.uptimeMillis()
    private val bg = LinearGradient(0f, 0f, 960f, 540f,
        intArrayOf(c(0x15254d), c(0x0b1233), c(0x101d47)), floatArrayOf(0f, .47f, 1f), Shader.TileMode.CLAMP)
    private val light = radial(0x347bda, .57f)
    private val light2 = radial(0x1358bc, .48f)
    private val waveAura = RadialGradient(0f, 0f, 1f,
        intArrayOf(c(0x4793ff,.36f), c(0x347bea,.16f), c(0x347bea,0f)), floatArrayOf(0f,.4f,1f), Shader.TileMode.CLAMP)
    private val spark = RadialGradient(0f, 0f, 1f,
        intArrayOf(c(0xd1f2ff), c(0x8bc8ff,.9f), c(0x398fff,0f)), floatArrayOf(0f,.3f,1f), Shader.TileMode.CLAMP)
    private val glow = RadialGradient(0f, 0f, 1f,
        intArrayOf(c(0x459fff,0f), c(0x459fff,0f), c(0x459fff,.20f), c(0x459fff,0f)), floatArrayOf(0f,.5f,.77f,1f), Shader.TileMode.CLAMP)
    private val arc = LinearGradient(421f,281f,539f,163f,
        intArrayOf(c(0x4079c7,.1f), c(0x6dbfff), c(0xe6faff)), floatArrayOf(0f,.5f,1f), Shader.TileMode.CLAMP)
    private val ringBounds = RectF(421f,163f,539f,281f)
    private val play = Path().apply {
        moveTo(465f,201f); quadTo(462f,199f,462f,205f); lineTo(462f,239f)
        quadTo(462f,245f,468f,242f); lineTo(500f,225f); quadTo(505f,222f,500f,219f); close()
    }
    private val ribbonA = ribbon(0x5e9ce9,.36f,0x3977c9,.17f,0x173c83,.025f,.52f,446f)
    private val ribbonB = ribbon(0x77b5ff,.27f,0x306bd0,.12f,0x1b408c,.025f,.6f,390f)
    private val ribbonC = ribbon(0x689ff4,.19f,0x234b9c,.10f,0x234b9c,.025f,.5f,452f)
    private val edgeA = edge(intArrayOf(c(0x609cf1,.25f),c(0x91c9ff,.87f),c(0xbbdfff,.75f),c(0x5594ed,.21f),c(0x74b3ff,.43f)),floatArrayOf(0f,.2f,.35f,.62f,1f))
    private val edgeB = edge(intArrayOf(c(0x6cafff,.35f),c(0x669ef0,.30f),c(0x8fc4ff,.66f),c(0xdaefff),c(0x8ebfff,.78f)),floatArrayOf(0f,.48f,.75f,.85f,1f))
    private val edgeC = edge(intArrayOf(c(0x7db2ff,.25f),c(0x7db2ff,.45f),c(0xa6d6ff,.58f),c(0x5899ff,.20f)),floatArrayOf(0f,.4f,.7f,1f))
    private val waves = arrayOf(
        Wave(21f,
            floatArrayOf(-80.00f, 485.00f, -28.33f, 483.95f, 23.33f, 478.00f, 75.00f, 478.00f, 190.00f, 478.00f, 305.00f, 503.00f, 420.00f, 503.00f, 525.00f, 503.00f, 630.00f, 452.00f, 735.00f, 452.00f, 836.67f, 452.00f, 938.33f, 475.00f, 1040.00f, 482.00f),
            floatArrayOf(-80.00f, 470.00f, -28.33f, 468.50f, 23.33f, 460.00f, 75.00f, 460.00f, 190.00f, 460.00f, 305.00f, 517.00f, 420.00f, 517.00f, 525.00f, 517.00f, 630.00f, 472.00f, 735.00f, 472.00f, 836.67f, 472.00f, 938.33f, 462.80f, 1040.00f, 460.00f), ribbonC, edgeC),
        Wave(17f,
            floatArrayOf(-80.00f, 463.00f, -28.33f, 460.45f, 23.33f, 446.00f, 75.00f, 446.00f, 190.00f, 446.00f, 305.00f, 521.00f, 420.00f, 521.00f, 525.00f, 521.00f, 630.00f, 472.00f, 735.00f, 472.00f, 836.67f, 472.00f, 938.33f, 508.03f, 1040.00f, 519.00f),
            floatArrayOf(-80.00f, 447.00f, -28.33f, 444.75f, 23.33f, 432.00f, 75.00f, 432.00f, 190.00f, 432.00f, 305.00f, 508.00f, 420.00f, 508.00f, 525.00f, 508.00f, 630.00f, 490.00f, 735.00f, 490.00f, 836.67f, 490.00f, 938.33f, 499.20f, 1040.00f, 502.00f), ribbonA, edgeA),
        Wave(14f,
            floatArrayOf(-80.00f, 548.00f, -28.33f, 541.55f, 23.33f, 505.00f, 75.00f, 505.00f, 190.00f, 505.00f, 305.00f, 523.00f, 420.00f, 523.00f, 525.00f, 523.00f, 630.00f, 451.00f, 735.00f, 451.00f, 836.67f, 451.00f, 938.33f, 404.23f, 1040.00f, 390.00f),
            floatArrayOf(-80.00f, 524.00f, -28.33f, 517.10f, 23.33f, 478.00f, 75.00f, 478.00f, 190.00f, 478.00f, 305.00f, 505.00f, 420.00f, 505.00f, 525.00f, 505.00f, 630.00f, 466.00f, 735.00f, 466.00f, 836.67f, 466.00f, 938.33f, 421.53f, 1040.00f, 408.00f), ribbonB, edgeB)
    )
    private val particles = arrayOf(floatArrayOf(85f,108f,5f,0f),floatArrayOf(125f,329f,6f,3f),floatArrayOf(67f,395f,4f,5f),floatArrayOf(835f,103f,6f,2f),floatArrayOf(778f,157f,4f,4f),floatArrayOf(883f,302f,5f,1f))

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = "JW On Demand. Preparando o vídeo. A reprodução começará automaticamente."
        isFocusable = false
        isClickable = false
    }

    private fun c(rgb: Int, alpha: Float = 1f): Int = ((alpha.coerceIn(0f,1f)*255f+.5f).toInt() shl 24) or rgb
    private fun radial(rgb: Int, alpha: Float) = RadialGradient(0f,0f,1f,c(rgb,alpha),c(rgb,0f),Shader.TileMode.CLAMP)
    private fun edge(colors: IntArray, stops: FloatArray) = LinearGradient(0f,0f,960f,0f,colors,stops,Shader.TileMode.CLAMP)
    private fun ribbon(a:Int, aa:Float, b:Int, ba:Float, z:Int, za:Float, stop:Float, top:Float) = LinearGradient(0f,top,0f,680f,intArrayOf(c(a,aa),c(b,ba),c(z,za)),floatArrayOf(0f,stop,1f),Shader.TileMode.CLAMP)
    private fun cycle(t: Float, period: Float): Float = (.5 - .5 * cos(2 * PI * (t % period) / period)).toFloat()
    private fun fill(shader: Shader?, color: Int = Color.WHITE, opacity: Float = 1f) {
        paint.shader = shader; paint.style = Paint.Style.FILL; paint.color = color
        if (shader != null) paint.alpha = (255f * opacity).toInt()
    }
    private fun ellipse(canvas: Canvas, shader: Shader, x:Float,y:Float,rx:Float,ry:Float,opacity:Float) {
        canvas.save(); canvas.translate(x,y); canvas.scale(rx,ry); fill(shader, opacity=opacity)
        canvas.drawCircle(0f,0f,1f,paint); canvas.restore()
    }
    private inner class Wave(val period: Float, val a:FloatArray, val b:FloatArray, val ribbon:Shader,val edge:Shader) {
        val line = Path(); val area = Path()
        private fun value(i:Int,u:Float)=a[i]+(b[i]-a[i])*u
        fun draw(canvas:Canvas,t:Float) {
            val u=cycle(t,period); line.rewind(); line.moveTo(value(0,u),value(1,u))
            var i=2
            while(i<a.size) {
                line.cubicTo(value(i,u),value(i+1,u),value(i+2,u),value(i+3,u),value(i+4,u),value(i+5,u)); i+=6
            }
            area.set(line); area.lineTo(1040f,680f); area.lineTo(-80f,680f); area.close()
            fill(ribbon); canvas.drawPath(area,paint)
            paint.shader=edge; paint.color=Color.WHITE; paint.style=Paint.Style.STROKE; paint.strokeCap=Paint.Cap.ROUND
            // Layered strokes reproduce the glow without expensive blur filters or offscreen layers.
            paint.strokeWidth=17f; paint.alpha=10; canvas.drawPath(line,paint)
            paint.strokeWidth=10f; paint.alpha=19; canvas.drawPath(line,paint)
            paint.strokeWidth=5f; paint.alpha=38; canvas.drawPath(line,paint)
            paint.strokeWidth=1.4f; paint.alpha=237; canvas.drawPath(line,paint)
        }
    }
    private fun text(canvas:Canvas,value:String,y:Float,size:Float,color:Int,typeface:Typeface) {
        fill(null,color); paint.textSize=size; paint.typeface=typeface; paint.textAlign=Paint.Align.CENTER
        canvas.drawText(value,480f,y,paint)
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        val t = (SystemClock.uptimeMillis()-start)/1000f
        canvas.drawColor(c(0x030916))
        val scale=min(width/960f,height/540f)
        canvas.save(); canvas.translate((width-960f*scale)/2f,(height-540f*scale)/2f); canvas.scale(scale,scale); canvas.clipRect(0f,0f,960f,540f)
        fill(bg); canvas.drawRect(0f,0f,960f,540f,paint)
        val ambient=cycle(t,32f); val dx=-30f+105f*ambient; val dy=-15f+60f*ambient
        ellipse(canvas,light,60f+dx,30f+dy,450f,315f,.75f+.25f*ambient)
        ellipse(canvas,light2,860f+dx,420f+dy,480f,345f,.75f+.25f*ambient)
        for (p in particles) {
            val u=cycle(t+p[3],14f); ellipse(canvas,spark,p[0],p[1]+4f-14f*u,p[2],p[2],.25f+.60f*u)
        }
        val pulse=.4f+.55f*cycle(t,4f)
        ellipse(canvas,waveAura,830f,453f,192f,92f,pulse)
        ellipse(canvas,waveAura,253f,476f,155f,65f,pulse*.62f)
        for (w in waves) w.draw(canvas,t)
        fill(null); canvas.drawBitmap(wordmark,null,wordmarkBounds,paint)
        ellipse(canvas,glow,480f,222f,85f,85f,pulse)
        fill(null,c(0x0d2149,.36f)); canvas.drawCircle(480f,222f,59f,paint)
        paint.style=Paint.Style.STROKE; paint.strokeWidth=7f; paint.color=c(0x365985); canvas.drawCircle(480f,222f,59f,paint)
        canvas.save(); canvas.rotate((t%2.5f)*144f,480f,222f)
        paint.strokeCap=Paint.Cap.ROUND; paint.strokeWidth=13f; paint.color=c(0x55aaff,.15f); canvas.drawArc(ringBounds,-90f,180f,false,paint)
        paint.shader=arc; paint.color=Color.WHITE; paint.strokeWidth=7f; canvas.drawArc(ringBounds,-90f,180f,false,paint)
        fill(null,c(0xe6faff)); canvas.drawCircle(480f,163f,3.5f,paint); canvas.restore()
        fill(null,Color.WHITE); canvas.drawPath(play,paint)
        text(canvas,"Preparando o vídeo",349f,40f,c(0xf6f8ff),bold)
        text(canvas,"A reprodução começará automaticamente.",386f,23f,c(0xbfd6f4),regular)
        canvas.restore()
        // At most ~25 fps, only while shown. No timers or work in the playback script.
        if (isShown && windowVisibility == VISIBLE) postInvalidateDelayed(40L)
    }
    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == VISIBLE) invalidate()
    }
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) invalidate()
    }
}
