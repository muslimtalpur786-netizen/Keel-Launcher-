package dev.keel.launcher.settings

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.theme.ThemeEngine

/** Modern Material 3 Expressive switch with spring thumb glide, subtle check icon, and color crossfade. */
class M3SwitchView(
    context: Context,
    initialChecked: Boolean,
    private val accentColor: Int,
    private val offTrackColor: Int,
    private val offBorderColor: Int,
    private val onThumbColor: Int,
    private val offThumbColor: Int,
    private val onToggle: (Boolean) -> Unit,
) : View(context) {

    var isChecked: Boolean = initialChecked
        private set

    private var progress: Float = if (initialChecked) 1f else 0f
    private var animator: ValueAnimator? = null
    private val density = resources.displayMetrics.density
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val trackRect = RectF()

    init {
        isClickable = true
        isFocusable = true
        contentDescription = if (isChecked) "On" else "Off"
        setOnClickListener {
            setChecked(!isChecked, animate = true)
            SpringPhysics.hapticClick(this, true)
            onToggle(isChecked)
        }
    }

    fun setChecked(checked: Boolean, animate: Boolean = true) {
        if (checked == isChecked) return
        isChecked = checked
        contentDescription = if (isChecked) "On" else "Off"
        animator?.cancel()
        val target = if (checked) 1f else 0f
        if (!animate) {
            progress = target
            invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(progress, target).apply {
            duration = 240
            interpolator = SpringPhysics.SNAPPY
            addUpdateListener {
                progress = (it.animatedValue as Float).coerceIn(0f, 1.15f)
                invalidate()
            }
            start()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension((52 * density).toInt(), (32 * density).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val clamped = progress.coerceIn(0f, 1f)
        val inset = 1.5f * density
        trackRect.set(inset, inset, w - inset, h - inset)
        val r = trackRect.height() / 2f

        trackPaint.color = ThemeEngine.blend(offTrackColor, accentColor, clamped)
        canvas.drawRoundRect(trackRect, r, r, trackPaint)

        if (clamped < 0.99f) {
            borderPaint.strokeWidth = 1.5f * density
            borderPaint.color = ThemeEngine.withAlpha(offBorderColor, ((1f - clamped) * 200).toInt())
            canvas.drawRoundRect(trackRect, r, r, borderPaint)
        }

        val thumbRadius = (8f + 4f * clamped) * density
        val minX = inset + h * 0.44f
        val maxX = w - inset - h * 0.44f
        val cx = minX + (maxX - minX) * progress
        val cy = h / 2f
        thumbPaint.color = ThemeEngine.blend(offThumbColor, onThumbColor, clamped)
        canvas.drawCircle(cx, cy, thumbRadius, thumbPaint)

        if (clamped > 0.35f) {
            iconPaint.color = ThemeEngine.withAlpha(accentColor, ((clamped - 0.35f) / 0.65f * 255).toInt())
            iconPaint.strokeWidth = 2f * density
            val s = 4.5f * density
            canvas.drawLine(cx - s * 0.85f, cy + s * 0.05f, cx - s * 0.15f, cy + s * 0.72f, iconPaint)
            canvas.drawLine(cx - s * 0.15f, cy + s * 0.72f, cx + s * 0.92f, cy - s * 0.52f, iconPaint)
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }
}
