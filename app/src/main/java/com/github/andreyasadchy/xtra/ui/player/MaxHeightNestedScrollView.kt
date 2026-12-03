package com.github.andreyasadchy.xtra.ui.player

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.core.widget.NestedScrollView

internal class MaxHeightNestedScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : NestedScrollView(context, attrs, defStyleAttr) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxHeight = (resources.displayMetrics.heightPixels * 0.45f).toInt()
        val parentMode = View.MeasureSpec.getMode(heightMeasureSpec)
        val parentHeight = if (parentMode == View.MeasureSpec.UNSPECIFIED) {
            maxHeight
        } else {
            minOf(View.MeasureSpec.getSize(heightMeasureSpec), maxHeight)
        }
        val boundedHeightSpec = View.MeasureSpec.makeMeasureSpec(parentHeight, View.MeasureSpec.AT_MOST)
        super.onMeasure(widthMeasureSpec, boundedHeightSpec)
    }
}
