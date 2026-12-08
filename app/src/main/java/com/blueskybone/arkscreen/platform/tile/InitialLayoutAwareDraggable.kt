package com.blueskybone.arkscreen.platform.tile

import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewTreeObserver
import com.hjq.window.EasyWindow
import com.hjq.window.draggable.MovingDraggable

/** Do not rotate EasyWindow's zero-initialized coordinates before its first layout. */
internal class InitialLayoutAwareDraggable : MovingDraggable() {
    private var positionReady = false

    override fun start(easyWindow: EasyWindow<*>) {
        positionReady = false
        super.start(easyWindow)
        val view = decorView
        view.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (view.width <= 0 || view.height <= 0) return true
                refreshWindowInfo()
                refreshLocationCoordinate()
                if (windowWidth <= 0 || windowHeight <= 0) return true
                val inset = (12 * view.resources.displayMetrics.density).toInt()
                updateLocation((windowWidth - view.width - inset).coerceAtLeast(0).toFloat(),
                    ((windowHeight - view.height) / 2f).coerceAtLeast(0f))
                positionReady = true
                view.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
    }

    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var dragging = false

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                startX = easyWindow.windowParams.x
                startY = easyWindow.windowParams.y
                dragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (!dragging) dragging = kotlin.math.hypot(dx, dy) > ViewConfiguration.get(view.context).scaledTouchSlop
                if (dragging) updateLocation(startX + dx, startY + dy)
            }
            MotionEvent.ACTION_UP -> if (!dragging) view.performClick()
        }
        return true
    }

    override fun onScreenOrientationChange() {
        // Initial configuration delivery is not a rotation of an established position.
        // Let WindowManager place the window; pre-draw then captures valid coordinates.
        if (!positionReady) return
        super.onScreenOrientationChange()
    }
}
