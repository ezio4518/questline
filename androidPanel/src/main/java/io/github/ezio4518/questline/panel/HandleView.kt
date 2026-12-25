package io.github.ezio4518.questline.panel

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import io.github.ezio4518.questline.core.words.PanelTexts
import io.github.ezio4518.questline.feature.panel.PanelState

internal const val HANDLE_WIDTH_DP = 20
internal const val HANDLE_LENGTH_DP = 120
private const val VISIBLE_WIDTH_DP = 4
private const val COMMIT_DP = 24
private const val FAST_DP = 400
private const val HALF_SEEN = 128
private const val A_SECOND = 1000

/**
 * The strip at the edge. The finger moves the panel through it, also when it has left the strip,
 * because Android keeps sending a touch to the view that it started on.
 */
@SuppressLint("ViewConstructor")
internal class HandleView(
    context: Context,
    private val panel: PanelState,
    private val panelWidth: () -> Float
) : View(context) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var pull: HandlePull? = null
    private var speed: VelocityTracker? = null
    private var downX = 0f

    init {
        contentDescription = PanelTexts.OPEN_PANEL
        // For TalkBack. A tap of a finger is too easily an accident at the edge.
        setOnClickListener { panel.open() }
    }

    fun setColor(color: Int) {
        paint.color = color
        paint.alpha = HALF_SEEN
        invalidate()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        // Without it, a swipe from the edge is the Back gesture.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            systemGestureExclusionRects = listOf(Rect(0, 0, width, height))
        }
    }

    override fun onDraw(canvas: Canvas) {
        val visible = VISIBLE_WIDTH_DP * density
        val end = width.toFloat()
        canvas.drawRoundRect(end - visible, 0f, end, height.toFloat(), visible, visible, paint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        // The window stays where it is, so the numbers of the screen tell the way of the finger.
        val inward = downX - event.rawX
        speed?.addMovement(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> start(event)
            MotionEvent.ACTION_MOVE -> pull?.opennessAt(inward)?.let(panel::pull)
            MotionEvent.ACTION_UP -> end(inward)
            MotionEvent.ACTION_CANCEL -> end(inward = 0f)
        }
        return true
    }

    private fun start(event: MotionEvent) {
        downX = event.rawX
        speed = VelocityTracker.obtain().apply { addMovement(event) }
        pull = HandlePull(
            slop = ViewConfiguration.get(context).scaledTouchSlop.toFloat(),
            commit = COMMIT_DP * density,
            panelWidth = panelWidth(),
            fast = FAST_DP * density
        )
    }

    private fun end(inward: Float) {
        speed?.computeCurrentVelocity(A_SECOND)
        when (pull?.opensAt(inward, inwardSpeed = -(speed?.xVelocity ?: 0f))) {
            true -> panel.open()
            false -> panel.close()
            null -> Unit
        }
        speed?.recycle()
        speed = null
        pull = null
    }
}
