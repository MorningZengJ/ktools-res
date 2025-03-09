package com.morningzeng.ktools.enums

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.morningzeng.ktools.R
import java.io.Serializable

/**
 * @author Morning Zeng
 * @since 2025-02-18
 */
enum class HolidayType(val code: Int, val desc: String) : Serializable {
    /**
     * 生日
     */
    BIRTHDAY(10001, "生日") {
        @Composable
        override fun painter(): Painter {
            return painterResource(R.drawable.outline_cake_24)
        }
    },

    /**
     * 红节
     */
    RED_FESTIVAL(10002, "红节") {
        @Composable
        override fun painter(): Painter {
            return painterResource(R.drawable.outline_baby_changing_station_24)
        }
    },

    /**
     * 其他节日
     */
    OTHER_FESTIVAL(10003, "其他节日") {
        @Composable
        override fun painter(): Painter {
            return painterResource(R.drawable.outline_send_time_extension_24)
        }
    },

    /**
     * 营销节日
     */
    MARKETING_FESTIVAL(10004, "营销节日") {
        @Composable
        override fun painter(): Painter {
            return painterResource(R.drawable.outline_shopping_bag_24)
        }
    },

    /**
     * 逝世周年纪念日
     */
    DEAD_ANNIVERSARY(10005, "逝世周年纪念日") {
        @Composable
        override fun painter(): Painter {
            return painterResource(R.drawable.gravestone_24)
        }
    },

    /**
     * 续订
     */
    SUBSCRIPTION_RENEWAL(10006, "续订") {
        @Composable
        override fun painter(): Painter {
            return painterResource(R.drawable.subscribe_24)
        }
    },

    /**
     * 中国节日
     */
    CN(86, "中国节日") {
        @Composable
        override fun painter(): Painter {
            return painterResource(id = R.drawable.cn_24)
        }
    },

    ;

    @Composable
    abstract fun painter(): Painter

}