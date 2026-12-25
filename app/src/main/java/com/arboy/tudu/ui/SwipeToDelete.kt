package com.arboy.tudu.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import androidx.appcompat.content.res.AppCompatResources
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.arboy.tudu.R
import com.google.android.material.color.MaterialColors
import kotlin.math.abs

class SwipeToDelete(
    context: Context,
    private val onDelete: (position: Int) -> Unit
) : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.START or ItemTouchHelper.END) {

    private val density = context.resources.displayMetrics.density
    private val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MaterialColors.getColor(
            context, com.google.android.material.R.attr.colorErrorContainer, 0
        )
    }
    private val icon = AppCompatResources.getDrawable(context, R.drawable.ic_delete)!!.mutate()
        .apply {
            setTint(
                MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorOnErrorContainer, 0
                )
            )
        }

    override fun getSwipeDirs(list: RecyclerView, holder: RecyclerView.ViewHolder) =
        if (holder is TaskAdapter.TaskHolder) super.getSwipeDirs(list, holder) else 0

    override fun onMove(
        list: RecyclerView, holder: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder
    ) = false

    override fun onSwiped(holder: RecyclerView.ViewHolder, direction: Int) =
        onDelete(holder.bindingAdapterPosition)

    override fun onChildDraw(
        canvas: Canvas, list: RecyclerView, holder: RecyclerView.ViewHolder,
        dX: Float, dY: Float, actionState: Int, isActive: Boolean
    ) {
        if (abs(dX) > 0f) {
            val view = holder.itemView
            val radius = 16 * density
            canvas.drawRoundRect(
                view.left.toFloat(), view.top.toFloat(), view.right.toFloat(),
                view.bottom.toFloat(), radius, radius, background
            )
            val size = (24 * density).toInt()
            val margin = (20 * density).toInt()
            val left = if (dX > 0) view.left + margin else view.right - margin - size
            val top = view.top + (view.height - size) / 2
            icon.setBounds(left, top, left + size, top + size)
            icon.draw(canvas)
        }
        super.onChildDraw(canvas, list, holder, dX, dY, actionState, isActive)
    }
}
