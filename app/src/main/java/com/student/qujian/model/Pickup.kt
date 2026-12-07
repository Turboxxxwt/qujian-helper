package com.student.qujian.model

import kotlinx.serialization.Serializable

/** 取件来源平台 */
@Serializable
enum class Platform(val label: String) {
    PINDUODUO("拼多多"),
    TAOBAO("淘宝"),
    JD("京东"),
    CAINIAO("菜鸟"),
    FENGCHAO("丰巢"),
    JINLINBAO("近邻宝"),
    YUNDA("韵达"),
    ZHONGTONG("中通"),
    YUANTONG("圆通"),
    SHENTONG("申通"),
    SHUNFENG("顺丰"),
    OTHER("其他");

    companion object {
        /** 根据通知包名推断平台 */
        fun fromPackage(pkg: String?): Platform = when {
            pkg == null -> OTHER
            pkg.contains("pinduoduo") || pkg.contains("yangkeduo") -> PINDUODUO
            pkg.contains("taobao") || pkg.contains("tmall") || pkg.contains("cainiao") -> TAOBAO
            pkg.contains("jd.") || pkg.contains("jingdong") -> JD
            pkg.contains("jlb") -> JINLINBAO
            pkg.contains("yunda") -> YUNDA
            pkg.contains("zto") -> ZHONGTONG
            pkg.contains("yto") -> YUANTONG
            pkg.contains("sto.") || pkg.contains("shentong") -> SHENTONG
            pkg.contains("sfexpress") -> SHUNFENG
            else -> OTHER
        }

        /** 根据文本关键词推断平台（无包名时用） */
        fun fromText(text: String): Platform? = when {
            text.contains("拼多多") || text.contains("拼夕夕") -> PINDUODUO
            text.contains("淘宝") || text.contains("天猫") -> TAOBAO
            text.contains("京东") -> JD
            text.contains("丰巢") -> FENGCHAO
            text.contains("近邻宝") -> JINLINBAO
            text.contains("韵达") -> YUNDA
            text.contains("中通") -> ZHONGTONG
            text.contains("圆通") -> YUANTONG
            text.contains("申通") -> SHENTONG
            text.contains("顺丰") -> SHUNFENG
            text.contains("菜鸟") -> CAINIAO
            else -> null
        }
    }
}

/** 一条取件记录 */
@Serializable
data class Pickup(
    val id: String,
    val code: String,
    val platform: Platform,
    val station: String? = null,
    val cabinet: String? = null, // 旧版单级柜号，保留兼容历史数据
    val area: String? = null,    // 一级：区域类型（室外快递柜 / 室内货架区 / 其他）
    val spot: String? = null,    // 二级：柜组/货架（5号柜 / 009货架）
    val slot: String? = null,    // 三级：柜号/层位（O12 / 2排3070）
    val rawText: String,
    val timestamp: Long,
    val isIdentityCode: Boolean = false,
    val isRead: Boolean = false,
    val wasPickedBefore: Boolean = false, // 日志中已存在相同取件码（历史取过）
    val expressCompany: String? = null,   // 快递公司简称（中通/圆通/顺丰等）
    val trackingNumber: String? = null    // 快递单号（物流运单号）
) {
    /** 区域分组键 */
    val areaKey: String get() = area ?: "其他"
    /** 位置分组键 */
    val spotKey: String get() = spot ?: "其他"
    /** 柜号/层位分组键 */
    val slotKey: String get() = slot ?: "其他"
    /** 用于展示的简短描述 */
    val timeLabel: String get() = timestamp.toTimeLabel()
}

/**
 * 手动加入短信库的一条短信。
 * 与系统短信互补：网页端无法读系统短信，App 端则用短信库收纳用户粘贴的
 * 历史短信/截图文字，扫描时与系统短信一起参与日期过滤和取件码解析。
 */
@Serializable
data class SmsEntry(
    val id: String,
    val text: String,
    val date: Long
) {
    val timeLabel: String get() = date.toTimeLabel()
}

/** 一条已取件的历史日志 */
@Serializable
data class PickupLog(
    val id: String,
    val code: String,
    val platform: Platform,
    val station: String? = null,
    val area: String? = null,
    val spot: String? = null,
    val slot: String? = null,
    val rawText: String,
    val pickedAt: Long,      // 完成取件的时间
    val receivedAt: Long = 0, // 取件码最初收到/生成的时间
    val expressCompany: String? = null, // 快递公司简称
    val trackingNumber: String? = null  // 快递单号
) {
    val timeLabel: String get() = pickedAt.toTimeLabel()
}

/** 区域排序：室外柜 → 室内货架 → 其他 */
val AREA_ORDER = listOf("室外快递柜", "室内货架区", "其他")

fun areaOrderKey(area: String): Int = AREA_ORDER.indexOf(area).let { if (it < 0) AREA_ORDER.size else it }

/**
 * 自然排序键：把字符串拆成「数字段 + 非数字段」，数字按数值比较。
 * 例如 2号柜 < 10号柜、009货架 < 100货架，避免字符串序出现「10 < 2」的错位。
 * 返回一个等长比较用的可比对象（List<Comparable> 混合类型不可直接比，故用自定义比较器）。
 */
fun naturalCompare(a: String, b: String): Int {
    val pa = Regex("(\\d+|\\D+)").findAll(a).map { it.value }.toList()
    val pb = Regex("(\\d+|\\D+)").findAll(b).map { it.value }.toList()
    for (i in 0 until minOf(pa.size, pb.size)) {
        val x = pa[i]
        val y = pb[i]
        val xNum = x[0].isDigit()
        val yNum = y[0].isDigit()
        val cmp = when {
            xNum && yNum -> {
                val xn = x.toBigIntegerOrNull()
                val yn = y.toBigIntegerOrNull()
                when {
                    xn != null && yn != null -> xn.compareTo(yn)
                    else -> x.compareTo(y)
                }
            }
            xNum -> -1 // 数字段排在文字段前
            yNum -> 1
            else -> x.compareTo(y)
        }
        if (cmp != 0) return cmp
    }
    return pa.size.compareTo(pb.size)
}

private fun String.toBigIntegerOrNull(): java.math.BigInteger? = try {
    java.math.BigInteger(this)
} catch (_: NumberFormatException) {
    null
}

private fun Long.toTimeLabel(): String {
    val diff = System.currentTimeMillis() - this
    return when {
        diff < 60_000 -> "刚刚"
        diff < 3_600_000 -> "${diff / 60_000} 分钟前"
        diff < 86_400_000 -> "${diff / 3_600_000} 小时前"
        diff < 172_800_000 -> "昨天"
        else -> "${diff / 86_400_000} 天前"
    }
}
