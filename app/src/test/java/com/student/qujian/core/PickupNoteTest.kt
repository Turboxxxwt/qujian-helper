package com.student.qujian.core

import com.student.qujian.model.ImportSource
import com.student.qujian.model.Pickup
import com.student.qujian.model.PickupLog
import com.student.qujian.model.Platform
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** 备注字段的序列化与旧数据兼容测试 */
class PickupNoteTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `备注可写入并读出`() {
        val item = Pickup(
            id = "1", code = "65160171", platform = Platform.JINLINBAO,
            rawText = "取件码 65160171", timestamp = 1_000L,
            note = "帮同事取的"
        )
        val restored = json.decodeFromString<Pickup>(json.encodeToString(item))
        assertEquals("帮同事取的", restored.note)
    }

    @Test
    fun `旧数据没有note字段时默认为空`() {
        // 模拟 v6.2 及以前持久化的 JSON（无 note 字段）
        val oldJson = "{\"id\":\"1\",\"code\":\"65160171\",\"platform\":\"JINLINBAO\"," +
            "\"rawText\":\"取件码 65160171\",\"timestamp\":1000}"
        val item = json.decodeFromString<Pickup>(oldJson)
        assertEquals("", item.note)
    }

    @Test
    fun `日志备注可写入并读出`() {
        val log = PickupLog(
            id = "1", code = "65160171", platform = Platform.JINLINBAO,
            rawText = "取件码 65160171", pickedAt = 1_000L,
            note = "冷冻食品"
        )
        val restored = json.decodeFromString<PickupLog>(json.encodeToString(log))
        assertEquals("冷冻食品", restored.note)
    }

    @Test
    fun `导入渠道可写入并读出`() {
        val item = Pickup(
            id = "1", code = "65160171", platform = Platform.JINLINBAO,
            rawText = "取件码 65160171", timestamp = 1_000L,
            source = ImportSource.RECENT_IMAGE
        )
        val restored = json.decodeFromString<Pickup>(json.encodeToString(item))
        assertEquals(ImportSource.RECENT_IMAGE, restored.source)
    }

    @Test
    fun `旧数据没有source字段时默认为未知`() {
        val oldJson = "{\"id\":\"1\",\"code\":\"65160171\",\"platform\":\"JINLINBAO\"," +
            "\"rawText\":\"取件码 65160171\",\"timestamp\":1000}"
        val item = json.decodeFromString<Pickup>(oldJson)
        assertEquals(ImportSource.UNKNOWN, item.source)
    }

    @Test
    fun `日志导入渠道可写入并读出`() {
        val log = PickupLog(
            id = "1", code = "65160171", platform = Platform.JINLINBAO,
            rawText = "取件码 65160171", pickedAt = 1_000L,
            source = ImportSource.SMS
        )
        val restored = json.decodeFromString<PickupLog>(json.encodeToString(log))
        assertEquals(ImportSource.SMS, restored.source)
    }
}
