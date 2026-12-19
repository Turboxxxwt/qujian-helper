package com.student.qujian.core

import com.student.qujian.model.ImportSource
import com.student.qujian.model.Pickup
import com.student.qujian.model.Platform

/**
 * 取件码去重与信息合并。
 *
 * 背景：同一条取件短信可能同时被「通知读取」和「短信读取」两条通道捕获，
 * 也可能先被其它平台（如拼多多）以无位置信息的短文案导入，再被取件点
 * （如近邻宝）以带柜号/格口的完整文案导入。旧版按「取件码 + 平台」去重，
 * 平台不同就会入库两次，界面上出现两条一模一样的取件码。
 *
 * 规则：
 * - 去重键只看取件码，不看平台/来源；
 * - 命中重复时不简单丢弃，而是把信息更全的一条（位置、快递公司、单号）
 *   合并进已有记录，避免「先导入的残缺记录」永久占位；
 * - 历史数据一次性折叠，窗口内同码合并为一条，窗口外保留（避免把
 *   相隔很久、真实复用的相同码错误合并）。
 */
object PickupDedup {

    /** 实时去重窗口：与旧版一致，5 分钟内同码视为同一件 */
    const val DEDUP_WINDOW_MS = 5 * 60 * 1000L

    /** 历史折叠窗口：升级时清理近 24 小时内产生的重复记录 */
    const val MIGRATION_WINDOW_MS = 24 * 60 * 60 * 1000L

    /** 是否同一取件码（仅比较码 + 时间窗，忽略平台） */
    fun isDuplicate(
        existing: Pickup,
        code: String,
        now: Long = System.currentTimeMillis(),
        windowMs: Long = DEDUP_WINDOW_MS
    ): Boolean = existing.code == code && now - existing.timestamp <= windowMs

    /**
     * 信息丰富度：位置信息权重最高，其次平台、单号、快递公司。
     * 合并时以评分高的一条为主，确保「6号柜/U20」这类完整定位不会被
     * 无位置的短文案覆盖。
     */
    private fun richness(p: Pickup): Int {
        var score = 0
        if (p.area.isMeaningful()) score += 4
        if (p.spot.isMeaningful()) score += 2
        if (p.slot.isMeaningful()) score += 1
        if (!p.station.isNullOrBlank()) score += 1
        if (p.platform != Platform.OTHER) score += 1
        if (!p.trackingNumber.isNullOrBlank()) score += 1
        if (p.expressCompany.isMeaningful()) score += 1
        return score
    }

    private fun String?.isMeaningful(): Boolean =
        !isNullOrBlank() && this != "其他"

    /** 取更可用的字段：优先非「其他」/非空，其次保留原值 */
    private fun better(a: String?, b: String?): String? =
        a?.takeIf { it.isMeaningful() }
            ?: b?.takeIf { it.isMeaningful() }
            ?: a ?: b

    /**
     * 备注是用户手写内容，自动导入不该覆盖。优先保留已有的非空备注，
     * 已有为空时才采用新记录里的备注（例如历史折叠时从较新一条继承）。
     */
    private fun betterNote(a: String, b: String): String =
        a.takeIf { it.isNotBlank() } ?: b

    /** 导入渠道：优先保留已有记录的真实来源，UNKNOWN 时采用新记录的有效来源 */
    private fun betterSource(a: ImportSource, b: ImportSource): ImportSource =
        if (a != ImportSource.UNKNOWN) a else b

    /**
     * 把 incoming 合并进 existing，返回一条记录。
     * 保留 existing 的 id 与类型（身份码/取件码）以维持列表 key 与语义稳定。
     */
    fun merge(existing: Pickup, incoming: Pickup): Pickup {
        val incomingIsBetter = richness(incoming) > richness(existing)
        val winner = if (incomingIsBetter) incoming else existing
        val loser = if (incomingIsBetter) existing else incoming
        return existing.copy(
            platform = if (winner.platform != Platform.OTHER) winner.platform else loser.platform,
            station = better(winner.station, loser.station),
            cabinet = better(winner.cabinet, loser.cabinet),
            area = better(winner.area, loser.area),
            spot = better(winner.spot, loser.spot),
            slot = better(winner.slot, loser.slot),
            rawText = winner.rawText,
            timestamp = minOf(existing.timestamp, incoming.timestamp),
            isIdentityCode = existing.isIdentityCode,
            isRead = existing.isRead || incoming.isRead,
            wasPickedBefore = existing.wasPickedBefore || incoming.wasPickedBefore,
            expressCompany = better(winner.expressCompany, loser.expressCompany) ?: "其他",
            trackingNumber = better(winner.trackingNumber, loser.trackingNumber),
            note = betterNote(existing.note, incoming.note),
            source = betterSource(existing.source, incoming.source)
        )
    }

    /**
     * 折叠历史重复数据：按码分组，时间窗内的相邻记录合并为一条。
     * 窗口外的相同码保留原样，避免把长期复用同一码的不同包裹错误合并。
     */
    fun collapse(
        list: List<Pickup>,
        now: Long = System.currentTimeMillis(),
        windowMs: Long = MIGRATION_WINDOW_MS
    ): List<Pickup> {
        if (list.size < 2) return list
        val groups = LinkedHashMap<String, MutableList<Pickup>>()
        for (p in list) groups.getOrPut(p.code) { mutableListOf() }.add(p)

        val result = ArrayList<Pickup>(list.size)
        for (group in groups.values) {
            if (group.size == 1) {
                result.add(group[0])
                continue
            }
            // 由旧到新扫描，只有相邻两条都在窗口内才合并
            var acc: Pickup? = null
            for (p in group.sortedBy { it.timestamp }) {
                val prev = acc
                if (prev == null) {
                    acc = p
                } else if (now - p.timestamp <= windowMs && now - prev.timestamp <= windowMs) {
                    acc = merge(prev, p)
                } else {
                    result.add(prev)
                    acc = p
                }
            }
            acc?.let { result.add(it) }
        }
        return result.sortedByDescending { it.timestamp }
    }
}
