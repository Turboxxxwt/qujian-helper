package com.student.qujian.core

import android.content.Context
import android.content.Intent
import com.student.qujian.model.Pickup
import com.student.qujian.model.displayExpressCompany

/**
 * 取件码分享：把取件码与必要位置信息生成纯文本，交给系统分享面板发送给好友。
 *
 * 隐私设计（对标菜鸟「代取只显示取件码、隐藏商品信息」）：
 * - 只分享取件码、区域/柜组/层位、快递公司、驿站名（便于朋友找到）
 * - 绝不分享原始短信全文、快递单号、商品信息、身份码
 */
object ShareHelper {

    /** 单条取件码的分享文本 */
    fun buildText(pickup: Pickup): String = buildList(pickups = listOf(pickup))

    /** 多条取件码的分享文本（用于「分享全部」） */
    fun buildList(pickups: List<Pickup>): String {
        if (pickups.isEmpty()) return ""
        val sb = StringBuilder()
        sb.append("【取件助手】取件码分享\n")
        if (pickups.size > 1) sb.append("共 ${pickups.size} 件\n")
        sb.append("────────\n")
        pickups.forEachIndexed { index, p ->
            if (index > 0) sb.append("\n")
            sb.append("取件码：${p.code}\n")
            val location = listOfNotNull(p.station, p.area, p.spot, p.slot)
                .map { it.trim() }
                .filter { it.isNotBlank() && it != "其他" }
                .distinct()
                .joinToString(" · ")
            if (location.isNotBlank()) sb.append("位置：$location\n")
            p.expressCompany.displayExpressCompany()?.let {
                sb.append("快递：$it\n")
            }
        }
        sb.append("────────\n")
        sb.append("来自取件助手")
        return sb.toString()
    }

    /** 调起系统分享面板（好友、微信、QQ 等由用户在面板中选择） */
    fun share(context: Context, text: String) {
        if (text.isBlank()) return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, "取件码分享")
        }
        val chooser = Intent.createChooser(intent, "分享取件码给好友")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    /** 分享单条 */
    fun share(context: Context, pickup: Pickup) = share(context, buildText(pickup))

    /** 分享多条 */
    fun shareAll(context: Context, pickups: List<Pickup>) = share(context, buildList(pickups))
}
