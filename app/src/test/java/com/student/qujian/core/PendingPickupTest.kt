package com.student.qujian.core

import com.student.qujian.model.ImportSource
import com.student.qujian.model.PendingPickup
import com.student.qujian.model.Platform
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 后台待确认取件码的序列化持久化与展示测试 */
class PendingPickupTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun pending() = PendingPickup(
        id = "1",
        code = "65160171",
        platform = Platform.JINLINBAO,
        area = "室外快递柜",
        spot = "6号柜",
        slot = "U20",
        rawText = "【近邻宝】凭「6516-0171」到航院近邻宝【6号柜】U20取件",
        detectedAt = 1_000L,
        expressCompany = "其他",
        source = ImportSource.NOTIFICATION
    )

    @Test
    fun `待确认项可序列化并完整还原`() {
        val restored = json.decodeFromString<PendingPickup>(json.encodeToString(pending()))
        assertEquals("65160171", restored.code)
        assertEquals(ImportSource.NOTIFICATION, restored.source)
        assertEquals(Platform.JINLINBAO, restored.platform)
        assertEquals("6号柜", restored.spot)
    }

    @Test
    fun `待确认项列表可序列化并完整还原`() {
        val list = listOf(pending(), pending().copy(id = "2", code = "21437960", source = ImportSource.SMS))
        val restored = json.decodeFromString<List<PendingPickup>>(json.encodeToString(list))
        assertEquals(2, restored.size)
        assertEquals(ImportSource.SMS, restored[1].source)
    }

    @Test
    fun `展示详情包含来源与位置但不显示其他快递公司`() {
        val detail = pending().detail()
        assertTrue(detail.contains("通知读取"))
        assertTrue(detail.contains("6号柜"))
        assertTrue(detail.contains("U20"))
        assertEquals(false, detail.contains("其他"))
    }

    @Test
    fun `展示详情在有快递公司时包含快递公司`() {
        val detail = pending().copy(expressCompany = "中通").detail()
        assertTrue(detail.contains("中通"))
    }
}
