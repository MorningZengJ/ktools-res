package com.morningzeng.ktools.enums

import android.content.Context
import android.widget.ImageView
import com.morningzeng.ktools.utils.DrawUtils
import java.io.Serializable

/**
 * @author Morning Zeng
 * @since 2025-02-18
 */
enum class HolidayType(code: Int, name: String) : Serializable {
    /**
     * 生日
     */
    BIRTHDAY(10001, "生日") {
        override fun render(context: Context, imageView: ImageView) {
        }
    },

    /**
     * 红节
     */
    RED_FESTIVAL(10002, "红节") {
        override fun render(context: Context, imageView: ImageView) {
            imageView.setImageDrawable(
                DrawUtils.drawTextBitmap(
                    context,
                    "RED",
                    50f,
                    android.R.color.holo_red_dark
                )
            )
        }
    },

    /**
     * 其他节日
     */
    OTHER_FESTIVAL(10003, "其他节日") {
        override fun render(context: Context, imageView: ImageView) {
            imageView.setImageDrawable(
                DrawUtils.drawTextBitmap(
                    context,
                    "OTHER",
                    50f,
                    android.R.color.holo_blue_dark
                )
            )
        }
    },

    /**
     * 营销节日
     */
    MARKETING_FESTIVAL(10004, "营销节日") {
        override fun render(context: Context, imageView: ImageView) {
            imageView.setImageDrawable(
                DrawUtils.drawTextBitmap(
                    context,
                    "营",
                    50f,
                    android.R.color.holo_green_dark
                )
            )
        }
    },

    /**
     * 逝世周年纪念日
     */
    DEAD_ANNIVERSARY(10005, "逝世周年纪念日") {
        override fun render(context: Context, imageView: ImageView) {
            imageView.setImageDrawable(DrawUtils.drawTextBitmap(context, "逝", 50f, 0xFF00FF))
        }
    },

    /**
     * 续订
     */
    SUBSCRIPTION_RENEWAL(10006, "续订") {
        override fun render(context: Context, imageView: ImageView) {
            imageView.setImageDrawable(
                DrawUtils.drawTextBitmap(
                    context,
                    "续",
                    50f,
                    android.R.color.holo_purple
                )
            )
        }
    },

    /**
     * 中国节日
     */
    CN(86, "中国节日") {
        override fun render(context: Context, imageView: ImageView) {
        }
    },

    ;

    abstract fun render(context: Context, imageView: ImageView)

}