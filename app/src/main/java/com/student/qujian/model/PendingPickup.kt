package com.student.qujian.model

import kotlinx.serialization.Serializable

/**
 * 后台识别到的待确认取件码。
 *
 * 后台服务（通知监听/短信）识别到取件码后不直接入库，而是暂存为待确认项；
 * 用户进入 App 后可逐条勾选导入，避免 OCR/文案误判的取件码被静默写入。
 * 需要跨进程持久化，因此所有字段可序列化（不直接复用 CodeParser.Result）。
 */
@Serializable
data class PendingPickup(
    val id: String,
    val code: String,
    val platform: Platform,
    val station: String? = null,
    val cabinet: String? = null,
    val area: String? = null,
    val spot: String? = null,
    val slot: String? = null,
    val rawText: String,
    val detectedAt: Long,
    val isIdentityCode: Boolean = false,
    val expressCompany: String? = null,
    val trackingNumber: String? = null,
    val source: ImportSource = ImportSource.UNKNOWN
) {
    /** 展示用：来源渠道 + 位置 + 快递公司 */
    fun detail(): String {
        val location = listOfNotNull(
            area?.takeIf { it.isNotBlank() && it != "其他" },
            spot?.takeIf { it.isNotBlank() && it != "其他" },
            slot?.takeIf { it.isNotBlank() && it != "其他" }
        ).distinct().joinToString(" · ")
        val company = expressCompany.displayExpressCompany()
        return listOfNotNull(source.label, location.ifBlank { null }, company)
            .joinToString(" · ")
    }
}
