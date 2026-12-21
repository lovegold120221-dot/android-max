package com.maxos.app.overlay

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.maxos.app.R
import com.maxos.app.access.Pt
import com.maxos.app.core.AgentState
import com.maxos.app.core.AgentStateHolder
import com.maxos.app.core.PendingConfirmation
import com.maxos.app.service.MaxOsForegroundService
import com.maxos.app.storage.AgentSettings
import com.maxos.app.voice.VoiceStore
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Semantic state displayed by the floating orb halo and status pill. */
enum class OrbMood {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    EXECUTING,
    PAUSED,
    ERROR,
    DISCONNECTED
}

fun orbMood(s: AgentState): OrbMood = when {
    s.error != null -> OrbMood.ERROR

    !s.active -> OrbMood.IDLE

    s.takenOver -> OrbMood.PAUSED

    s.phase == com.maxos.app.core.AgentPhase.Connecting ||
        s.phase == com.maxos.app.core.AgentPhase.Reconnecting ||
        s.phase == com.maxos.app.core.AgentPhase.Ending -> OrbMood.DISCONNECTED

    !s.workingIn.isNullOrBlank() -> OrbMood.EXECUTING

    s.phase == com.maxos.app.core.AgentPhase.Speaking -> OrbMood.SPEAKING

    s.phase == com.maxos.app.core.AgentPhase.Thinking -> OrbMood.THINKING

    else -> OrbMood.LISTENING
}

/** Pure geometry helpers for clamping, edge-snapping, and rotation-preserving orb placement. */
object OrbArea {
    fun snapToEdge(x: Int, y: Int, widthPx: Int, heightPx: Int, sizePx: Int, marginPx: Int = 0): Pair<Int, Int> {
        val maxX = (widthPx - sizePx - marginPx).coerceAtLeast(marginPx)
        val minX = marginPx.coerceAtMost(maxX)
        val maxY = (heightPx - sizePx - marginPx).coerceAtLeast(marginPx)
        val minY = marginPx.coerceAtMost(maxY)
        val centerX = x + sizePx / 2
        val snappedX = if (centerX < widthPx / 2) minX else maxX
        val clampedY = y.coerceIn(minY, maxY)
        return snappedX to clampedY
    }

    fun toRatio(x: Int, y: Int, widthPx: Int, heightPx: Int, sizePx: Int): Pair<Float, Float> {
        val spanX = (widthPx - sizePx).coerceAtLeast(1)
        val spanY = (heightPx - sizePx).coerceAtLeast(1)
        return (x.toFloat() / spanX).coerceIn(0f, 1f) to (y.toFloat() / spanY).coerceIn(0f, 1f)
    }

    fun fromRatio(xRatio: Float, yRatio: Float, widthPx: Int, heightPx: Int, sizePx: Int, marginPx: Int = 0): Pair<Int, Int> {
        val spanX = (widthPx - sizePx).coerceAtLeast(0)
        val spanY = (heightPx - sizePx).coerceAtLeast(0)
        val rawX = (xRatio.coerceIn(0f, 1f) * spanX).toInt()
        val rawY = (yRatio.coerceIn(0f, 1f) * spanY).toInt()
        return snapToEdge(rawX, rawY, widthPx, heightPx, sizePx, marginPx)
    }
}

/** Floating orb plus the Approve/Cancel card, drawn over other apps. */
class OrbOverlay(private val context: Context) {
    private val keyguard = context.getSystemService(KeyguardManager::class.java)
    private val wm = context.getSystemService(WindowManager::class.java)
    private val settings = AgentSettings(context)
    private val density = context.resources.displayMetrics.density
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val orb = OrbView(context)
    private val editor = FloatingEditor(context)
    private var pendingEditor = false
    private val voices = VoiceStore(context)
    private var card: View? = null
    private var cardId: String? = null
    private var chip: TextView? = null
    private var chipText: String? = null
    private var shown = false
    private var appVisible = false
    private var capturing = false
    private val hideError = Runnable { renderChip(null) }
    private var homeX: Int? = null

    private val params = LayoutParams(
        dp(56),
        dp(56),
        LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        val dm = context.resources.displayMetrics
        val size = dp(56)
        val margin = dp(8)
        if (settings.orbSpotX >= 0f && settings.orbSpotY >= 0f) {
            val (px, py) = OrbArea.fromRatio(settings.orbSpotX, settings.orbSpotY, dm.widthPixels, dm.heightPixels, size, margin)
            x = px
            y = py
        } else {
            x = dm.widthPixels - size - margin
            y = dm.heightPixels / 3
        }
    }

    fun show() {
        if (shown) return
        shown = true
        orb.setOnClickListener { onTap() }
        orb.setOnLongClickListener {
            openEditor()
            true
        }
        orb.setOnTouchListener(DragOrTap())
        wm.addView(orb, params)
        scope.launch { voices.current.collect { orb.name(it.displayName) } }
        scope.launch {
            AgentStateHolder.state.collect {
                orb.render(it)
                watchTouches(it.yieldOnTouch && !appVisible && homeX == null)
                renderCard(it.confirmation)
                if (editor.inSession != it.active || (it.active && !it.takenOver)) editor.close()
                if (!it.active) pendingEditor = false
                if (pendingEditor && it.takenOver && !it.screenShare && !it.camera) {
                    pendingEditor = false
                    editor.open(it)
                }
                renderChip(
                    when {
                        it.takenOver -> "Paused · Hold to steer"
                        it.screenShare -> "Sharing screen · Tap orb to stop"
                        it.error != null -> it.error
                        it.textOnly && settings.captionsEnabled && it.captions.isNotEmpty() -> it.captions.last()
                        it.textOnly -> it.activity ?: "Text · Hold to steer"
                        else -> it.activity
                    }
                )
            }
        }
    }

    /** Re-clamps orb and chip placement when display orientation or metrics change. */
    fun onConfigurationChanged() {
        if (!shown) return
        val dm = context.resources.displayMetrics
        val size = dp(56)
        val margin = dp(8)
        val (nx, ny) = if (settings.orbSpotX >= 0f && settings.orbSpotY >= 0f) {
            OrbArea.fromRatio(settings.orbSpotX, settings.orbSpotY, dm.widthPixels, dm.heightPixels, size, margin)
        } else {
            OrbArea.snapToEdge(params.x, params.y, dm.widthPixels, dm.heightPixels, size, margin)
        }
        params.x = nx
        params.y = ny
        wm.updateViewLayout(orb, params)
        chip?.let(::placeChip)
    }

    fun hide() {
        if (!shown) return
        shown = false
        scope.cancel()
        orb.removeCallbacks(hideError)
        editor.close()
        renderCard(null)
        renderChip(null)
        wm.removeView(orb)
    }

    /** Lets touches through while Max gestures, and leaves the spot if a stroke crosses it. */
    suspend fun stepAside(points: List<Pt>) = withContext(Dispatchers.Main.immediate) {
        if (!shown) return@withContext
        val size = dp(56)
        val inTheWay = points.any { it.x >= params.x - dp(16) && it.x <= params.x + size + dp(16) && it.y >= params.y - dp(16) && it.y <= params.y + size + dp(16) } || crosses(points, size)
        homeX = params.x
        params.flags = (params.flags or LayoutParams.FLAG_NOT_TOUCHABLE) and LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH.inv()
        val width = context.resources.displayMetrics.widthPixels
        if (inTheWay) params.x = if (params.x > width / 2) 0 else width - size
        wm.updateViewLayout(orb, params)
        if (inTheWay) delay(50) // until the window has moved
    }

    private fun crosses(points: List<Pt>, size: Int) = points.zipWithNext().any { (a, b) ->
        (0..10).any { i ->
            val x = a.x + (b.x - a.x) * i / 10
            val y = a.y + (b.y - a.y) * i / 10
            x >= params.x && x <= params.x + size && y >= params.y && y <= params.y + size
        }
    }

    suspend fun comeBack() = withContext(NonCancellable + Dispatchers.Main.immediate) {
        if (!shown) return@withContext
        params.flags = params.flags and LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        homeX?.let { params.x = it }
        homeX = null
        wm.updateViewLayout(orb, params)
        watchTouches(AgentStateHolder.state.value.yieldOnTouch && !appVisible)
    }

    /** Receive just the outside-down signal while working. Never inspect coordinates or consume the app's gesture. */
    private fun watchTouches(enabled: Boolean) {
        val flag = LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        if (!shown || (params.flags and flag != 0) == enabled) return
        params.flags = if (enabled) params.flags or flag else params.flags and flag.inv()
        wm.updateViewLayout(orb, params)
    }

    fun setAppVisible(visible: Boolean) {
        appVisible = visible
        watchTouches(AgentStateHolder.state.value.yieldOnTouch && !visible && homeX == null)
        refreshChip()
    }

    fun onWindowChanged() {
        if (keyguard.isDeviceLocked) editor.close()
        refreshChip()
    }

    fun showChip(visible: Boolean) {
        capturing = !visible
        refreshChip()
    }

    private fun refreshChip() {
        chip?.visibility = if (appVisible || capturing || keyguard.isDeviceLocked) View.INVISIBLE else View.VISIBLE
    }

    fun flash() {
        orb.post { orb.flash() }
    }

    private fun openEditor() {
        val s = AgentStateHolder.state.value
        if (keyguard.isDeviceLocked) return
        if (!s.active || s.takenOver) {
            editor.open(s)
        } else if (s.ready) {
            pendingEditor = true
            MaxOsForegroundService.takeOver(context)
        }
    }

    private fun onTap() {
        editor.close()
        if (AgentStateHolder.state.value.active) MaxOsForegroundService.stop(context) else MaxOsForegroundService.start(context)
    }

    @SuppressLint("SetTextI18n")
    private fun renderChip(text: String?) {
        val clean = text?.takeIf { it.isNotBlank() }?.let { if (it.length > 70) it.take(69) + "…" else it }
        if (clean == chipText) return
        chipText = clean
        orb.removeCallbacks(hideError)
        if (clean != null && !AgentStateHolder.state.value.active) orb.postDelayed(hideError, 5000)
        val existing = chip
        if (clean == null) {
            existing?.let(wm::removeView)
            chip = null
            return
        }
        val view = existing ?: TextView(context).apply {
            typeface = context.resources.getFont(R.font.inter)
            textSize = 12f
            setTextColor(TEXT)
            maxLines = 3
            maxWidth = dp(220)
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                setColor(CARD)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), 0x40FF8A3D)
            }
            val lp = LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.TOP or Gravity.START }
            wm.addView(this, lp)
            chip = this
            refreshChip()
        }
        view.text = clean
        placeChip(view)
    }

    /** Keeps the activity chip beside the orb, wherever the user dragged it. */
    private fun placeChip(view: TextView) {
        val lp = view.layoutParams as? LayoutParams ?: return
        val width = context.resources.displayMetrics.widthPixels
        lp.x = (params.x - dp(40)).coerceIn(0, (width - dp(220)).coerceAtLeast(0))
        lp.y = (params.y + dp(64)).coerceIn(0, context.resources.displayMetrics.heightPixels - dp(48))
        wm.updateViewLayout(view, lp)
    }

    @SuppressLint("SetTextI18n")
    private fun renderCard(c: PendingConfirmation?) {
        if (c?.id == cardId) return
        card?.let(wm::removeView)
        card = null
        cardId = c?.id
        if (c == null) return
        val view = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(12))
            background = GradientDrawable().apply {
                setColor(CARD)
                setStroke(dp(1), EMBER)
                cornerRadius = dp(18).toFloat()
            }
            elevation = dp(8).toFloat()
            addView(
                TextView(context).apply {
                    text = "${voices.currentNow().displayName} needs your OK"
                    textSize = 12f
                    setTextColor(EMBER)
                    typeface = context.resources.getFont(R.font.inter)
                    setPadding(0, 0, 0, dp(8))
                }
            )
            addView(
                TextView(context).apply {
                    typeface = context.resources.getFont(R.font.inter)
                    text = c.question
                    textSize = 17f
                    setTextColor(TEXT)
                }
            )
            addView(
                LinearLayout(context).apply {
                    gravity = Gravity.END
                    addView(
                        Button(context).apply {
                            text = "Cancel"
                            style(filled = false)
                            setOnClickListener { MaxOsForegroundService.answer(context, c.id, false) }
                        }
                    )
                    addView(
                        Button(context).apply {
                            text = "Approve"
                            style(filled = true)
                            setOnClickListener {
                                isEnabled = false
                                MaxOsForegroundService.answer(context, c.id, true)
                            }
                        }
                    )
                }
            )
        }
        val lp = LayoutParams(
            minOf(context.resources.displayMetrics.widthPixels - dp(32), dp(480)),
            LayoutParams.WRAP_CONTENT,
            LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(48)
        }
        wm.addView(view, lp)
        card = view
    }

    private fun Button.style(filled: Boolean) {
        isAllCaps = false
        typeface = context.resources.getFont(R.font.inter)
        stateListAnimator = null
        setTextColor(if (filled) INK else TEXT)
        background = GradientDrawable().apply {
            setColor(if (filled) EMBER else Color.TRANSPARENT)
            cornerRadius = dp(24).toFloat()
        }
    }

    private fun dp(v: Int) = (v * density).toInt()

    private inner class DragOrTap : View.OnTouchListener {
        private var downX = 0f
        private var downY = 0f
        private var startX = 0
        private var startY = 0
        private var dragging = false
        private var held = false
        private val hold = Runnable {
            held = true
            orb.performLongClick()
        }
        private val slop = ViewConfiguration.get(context).scaledTouchSlop

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.action) {
                MotionEvent.ACTION_OUTSIDE -> {
                    if (homeX == null && !appVisible && AgentStateHolder.state.value.yieldOnTouch) {
                        MaxOsForegroundService.takeOver(context)
                    }
                    return false
                }

                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    startX = params.x
                    startY = params.y
                    dragging = false
                    held = false
                    v.postDelayed(hold, ViewConfiguration.getLongPressTimeout().toLong())
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (abs(dx) > slop || abs(dy) > slop) dragging = true
                    if (dragging) {
                        v.removeCallbacks(hold)
                        params.x = (startX + dx.toInt()).coerceIn(0, (context.resources.displayMetrics.widthPixels - dp(56)).coerceAtLeast(0))
                        params.y = (startY + dy.toInt()).coerceIn(0, (context.resources.displayMetrics.heightPixels - dp(100)).coerceAtLeast(0))
                        wm.updateViewLayout(orb, params)
                        chip?.let(::placeChip)
                    }
                }

                MotionEvent.ACTION_CANCEL -> v.removeCallbacks(hold)

                MotionEvent.ACTION_UP -> {
                    v.removeCallbacks(hold)
                    if (dragging) {
                        val dm = context.resources.displayMetrics
                        val size = dp(56)
                        val (nx, ny) = OrbArea.snapToEdge(params.x, params.y, dm.widthPixels, dm.heightPixels, size, dp(8))
                        params.x = nx
                        params.y = ny
                        wm.updateViewLayout(orb, params)
                        chip?.let(::placeChip)
                        val (rx, ry) = OrbArea.toRatio(nx, ny, dm.widthPixels, dm.heightPixels, size)
                        settings.orbSpotX = rx
                        settings.orbSpotY = ry
                    } else if (!held) {
                        v.performClick()
                    }
                }
            }
            return true
        }
    }
}

/** The Ember Orb on its dark tile, with a halo that follows the voice. */
@SuppressLint("ViewConstructor")
private class OrbView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mark = checkNotNull(context.getDrawable(R.drawable.ic_launcher_foreground))
    private var state = AgentState()
    private var flashing = false
    private var name = "Max"

    fun name(n: String) {
        name = n
        describe()
    }

    private fun describe() {
        contentDescription = if (state.active) "Tap to stop $name. Hold to take over and type." else "Tap to talk to $name. Hold to type."
    }

    fun render(s: AgentState) {
        if (s.phase == state.phase &&
            s.screenShare == state.screenShare &&
            s.takenOver == state.takenOver &&
            s.error == state.error &&
            s.workingIn == state.workingIn &&
            abs(s.level - state.level) < 0.02f
        ) {
            return
        }
        state = s
        describe()
        invalidate()
    }

    fun flash() {
        flashing = true
        invalidate()
        postDelayed({
            flashing = false
            invalidate()
        }, 350)
    }

    override fun onDraw(canvas: Canvas) {
        val r = width / 2f
        val mood = orbMood(state)
        paint.color = when {
            flashing -> Color.WHITE
            mood == OrbMood.ERROR -> 0xFFEF4444.toInt()
            mood == OrbMood.EXECUTING || mood == OrbMood.THINKING -> 0xFF38BDF8.toInt()
            mood == OrbMood.PAUSED || mood == OrbMood.DISCONNECTED -> 0xFFF59E0B.toInt()
            else -> EMBER
        }
        paint.alpha = if (state.active || mood == OrbMood.ERROR || flashing) 165 else 0
        canvas.drawCircle(r, r, r * (0.86f + 0.14f * state.level), paint)
        paint.color = INK
        val tile = r * 0.8f
        canvas.drawCircle(r, r, tile, paint)
        // The icon's middle 72 of 108 units fill the tile.
        val half = (tile * 1.5f).toInt()
        mark.setBounds(r.toInt() - half, r.toInt() - half, r.toInt() + half, r.toInt() + half)
        mark.draw(canvas)
        if (state.screenShare) {
            // A red dot while Max can see the screen, opposite the mark's own spark.
            paint.color = 0xFFEF4444.toInt()
            canvas.drawCircle(r * 0.35f, r * 1.65f, r * 0.28f, paint)
        }
    }
}

private const val INK = 0xFF0B0C0E.toInt()
private const val CARD = 0xFF1C1F24.toInt()
private const val TEXT = 0xFFF3EFE9.toInt()
private const val EMBER = 0xFFFF8A3D.toInt()
