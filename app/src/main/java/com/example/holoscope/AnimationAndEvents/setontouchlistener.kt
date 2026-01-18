package com.example.holoscope.AnimationAndEvents

import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View

open class OnSwipeTouchListener(context: Context?) : View.OnTouchListener {

    companion object {
        private const val SWIPE_THRESHOLD = 100
        private const val SWIPE_VELOCITY_THRESHOLD = 100
    }

    private val gestureDetector = GestureDetector(context, GestureListener())

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        return gestureDetector.onTouchEvent(event)
    }

    open fun onSwipeRight(): Boolean = false
    open fun onSwipeLeft(): Boolean = false
    open fun onSwipeUp(): Boolean = false
    open fun onSwipeDown(): Boolean = false

    private inner class GestureListener :
        GestureDetector.SimpleOnGestureListener() {

        override fun onDown(e: MotionEvent): Boolean = true

        override fun onFling(
            e1: MotionEvent?,
            e2: MotionEvent,
            velocityX: Float,
            velocityY: Float
        ): Boolean {

            val diffX = e2.x - (e1?.x ?: e2.x)
            val diffY = e2.y - (e1?.y ?: e2.y)

            return if (kotlin.math.abs(diffX) > kotlin.math.abs(diffY)) {
                // Horizontal swipe
                if (kotlin.math.abs(diffX) > SWIPE_THRESHOLD &&
                    kotlin.math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD
                ) {
                    if (diffX > 0) onSwipeRight() else onSwipeLeft()
                } else false
            } else {
                // Vertical swipe
                if (kotlin.math.abs(diffY) > SWIPE_THRESHOLD &&
                    kotlin.math.abs(velocityY) > SWIPE_VELOCITY_THRESHOLD
                ) {
                    if (diffY > 0) onSwipeDown() else onSwipeUp()
                } else false
            }
        }
    }
}
