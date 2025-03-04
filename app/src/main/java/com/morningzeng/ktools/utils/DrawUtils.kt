package com.morningzeng.ktools.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.core.content.ContextCompat

/**
 * @author Morning Zeng
 * @since 2025-02-18
 */
object DrawUtils {

    fun drawTextBitmap(
        context: Context,
        text: String,
        textSize: Float,
        rColor: Int
    ): BitmapDrawable {
        val typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ContextCompat.getColor(context, rColor)
            this.textSize = textSize
            this.typeface = typeface
        }
        val textWidth = paint.measureText(text)
        val textHeight = -paint.fontMetrics.top

        val bitmap =
            Bitmap.createBitmap(textWidth.toInt(), textHeight.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // 设置背景透明
        canvas.drawColor(Color.TRANSPARENT)
        canvas.drawText(text, 0f, textHeight, paint)
        return BitmapDrawable(context.resources, bitmap)
    }

}