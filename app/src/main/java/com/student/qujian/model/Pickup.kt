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

/** 取件码的导入渠道（来源），与来源平台是两个不同维度 */
@Serializable
enum class ImportSource(val label: String) {
    NOTIFICATION("通知读取"),
    SMS("短信"),
    IMAGE("图片识别"),
    MANUAL_SMS("手动导入"),
    CLIPBOARD("剪贴板"),
    RECENT_IMAGE("最近图片"),
    MANUAL("手动添加"),
    UNKNOWN("未知")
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
    val trackingNumber: String? = null,   // 快递单号（物流运单号）
    val note: String = "",                // 用户自定义备注（随归档带入日志）
    val source: ImportSource = ImportSource.UNKNOWN // 导入渠道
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
    val trackingNumber: String? = null,  // 快递单号
    val note: String = "",               // 用户自定义备注（从取件码归档时带入）
    val source: ImportSource = ImportSource.UNKNOWN // 导入渠道
) {
    val timeLabel: String get() = pickedAt.toTimeLabel()
}

/**
 * 用于展示的快递公司：为空或「其他」（识别不到）时返回 null，界面直接不显示。
 * 数据层仍保留原始值以维持去重/合并的哨兵语义，仅在展示时统一过滤。
 */
fun String?.displayExpressCompany(): String? =
    this?.trim()?.takeIf { it.isNotEmpty() && it != "其他" }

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
