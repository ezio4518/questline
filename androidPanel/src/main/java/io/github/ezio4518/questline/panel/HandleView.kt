package io.github.ezio4518.questline.panel

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import io.github.ezio4518.questline.core.model.HandleColor
import io.github.ezio4518.questline.core.model.PanelSettings
import io.github.ezio4518.questline.core.model.PanelSide
import io.github.ezio4518.questline.core.words.PanelTexts
import io.github.ezio4518.questline.feature.panel.PanelState

private const val COMMIT_DP = 24
private const val FAST_DP = 400
private const val OPAQUE = 255
private const val PERCENT = 100
private const val A_SECOND = 1000

/**
 * The strip at the edge. The finger moves the panel through it, also when it has left the strip,
 * because Android keeps sending a touch to the view that it started on.
 */
@SuppressLint("ViewConstructor")
internal class HandleView(
    context: Context,
    private val panel: PanelState,
    private val panelWidth: () -> Float,
    private val onWindowChange: () -> Unit
) : View(context) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var settings = PanelSettings()
    private var isFullScreen = false
    private val keyboard =
        KeyboardWatch(this, context.getSystemService(WindowManager::class.java)) {
            hideOrShow()
            onWindowChange()
        }
    private var pull: HandlePull? = null
    private var speed: VelocityTracker? = null
    private var downX = 0f

    init {
        contentDescription = PanelTexts.OPEN_PANEL
        // For TalkBack. A tap of a finger is too easily an accident at the edge.
        setOnClickListener { panel.open() }
    }

    /** The window has to stay, because only a window hears that the keyboard is gone again. */
    var isHidden = false
        private set

    /** Whether the window has to ask Android for the insets of the keyboard. */
    val needsKeyboardInsets: Boolean get() = settings.hideWithKeyboard && keyboard.needsInsets

    fun show(settings: PanelSettings, accent: Int) {
        this.settings = settings
        paint.color = when (settings.handle.color) {
            HandleColor.ACCENT -> accent
            HandleColor.WHITE -> Color.WHITE
            HandleColor.GREY -> Color.GRAY
        }
        paint.alpha = settings.handle.opacity * OPAQUE / PERCENT
        hideOrShow()
        invalidate()
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            keyboard.onInsets(insets)
            isFullScreen = !insets.isVisible(WindowInsets.Type.statusBars())
            hideOrShow()
        }
        return super.onApplyWindowInsets(insets)
    }

    private fun hideOrShow() {
        val hides = settings.hideWithKeyboard &&
            keyboard.isOpen ||
            settings.hideInFullScreen &&
            isFullScreen
        if (hides == isHidden) return
        isHidden = hides
        onWindowChange()
    }

    override fun onDetachedFromWindow() {
        keyboard.stop()
        super.onDetachedFromWindow()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        // Without it, a swipe from the edge is the Back gesture.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            systemGestureExclusionRects = listOf(Rect(0, 0, width, height))
        }
    }

    override fun onDraw(canvas: Canvas) {
        val visible = settings.handle.visibleWidth * density
        val left = if (settings.handle.side == PanelSide.LEFT) 0f else width - visible
        canvas.drawRoundRect(
            left,
            0f,
            left + visible,
            height.toFloat(),
            visible,
            visible,
            paint
        )
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        // The window stays where it is, so the numbers of the screen tell the way of the finger.
        val inward = inward(event.rawX - downX)
        speed?.addMovement(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> start(event)
            MotionEvent.ACTION_MOVE -> pull?.opennessAt(inward)?.let(panel::pull)
            MotionEvent.ACTION_UP -> end(inward)
            MotionEvent.ACTION_CANCEL -> end(inward = 0f)
        }
        return true
    }

    private fun inward(toTheRight: Float) =
        if (settings.handle.side == PanelSide.LEFT) toTheRight else -toTheRight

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
        when (pull?.opensAt(inward, inwardSpeed = inward(speed?.xVelocity ?: 0f))) {
            true -> panel.open()
            false -> panel.close()
            null -> Unit
        }
        speed?.recycle()
        speed = null
        pull = null
    }
}
