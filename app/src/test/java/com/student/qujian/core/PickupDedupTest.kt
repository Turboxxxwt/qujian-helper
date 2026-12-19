package com.student.qujian.core

import com.student.qujian.model.ImportSource
import com.student.qujian.model.Pickup
import com.student.qujian.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PickupDedupTest {

    private fun pickup(
        code: String = "65160171",
        platform: Platform = Platform.PINDUODUO,
        area: String? = null,
        spot: String? = null,
        slot: String? = null,
        timestamp: Long = 1_000L,
        express: String? = "其他",
        note: String = "",
        source: ImportSource = ImportSource.UNKNOWN
    ) = Pickup(
        id = "${platform.name}-$timestamp",
        code = code,
        platform = platform,
        area = area,
        spot = spot,
        slot = slot,
        rawText = "取件码 $code",
        timestamp = timestamp,
        expressCompany = express,
        note = note,
        source = source
    )

    @Test
    fun `同码不同平台视为重复`() {
        val a = pickup(platform = Platform.PINDUODUO)
        val b = pickup(platform = Platform.JINLINBAO)
        assertTrue(PickupDedup.isDuplicate(a, b.code, 2_000L))
    }

    @Test
    fun `超出时间窗的同码不算重复`() {
        val a = pickup()
        assertFalse(
            PickupDedup.isDuplicate(a, "65160171", a.timestamp + PickupDedup.DEDUP_WINDOW_MS + 1)
        )
    }

    @Test
    fun `不同码不算重复`() {
        assertFalse(PickupDedup.isDuplicate(pickup(), "12345678", 2_000L))
    }

    @Test
    fun `合并时保留信息更全的定位与平台`() {
        // 旧的拼多多记录无位置；新的近邻宝记录带 6号柜/U20
        val old = pickup(platform = Platform.PINDUODUO, area = "其他", spot = "其他", slot = "其他")
        val full = pickup(
            platform = Platform.JINLINBAO,
            area = "室外快递柜",
            spot = "6号柜",
            slot = "U20",
            timestamp = 2_000L
        )
        val merged = PickupDedup.merge(old, full)
        assertEquals("65160171", merged.code)
        assertEquals(Platform.JINLINBAO, merged.platform)
        assertEquals("室外快递柜", merged.area)
        assertEquals("6号柜", merged.spot)
        assertEquals("U20", merged.slot)
        // 保留原记录 id 与最早时间，列表 key 与顺序稳定
        assertEquals(old.id, merged.id)
        assertEquals(old.timestamp, merged.timestamp)
    }

    @Test
    fun `合并时反向导入顺序也得到同样结果`() {
        val old = pickup(platform = Platform.PINDUODUO, area = "其他", spot = "其他")
        val full = pickup(platform = Platform.JINLINBAO, area = "室外快递柜", spot = "6号柜", slot = "U20", timestamp = 2_000L)
        val merged = PickupDedup.merge(full, old)
        assertEquals("室外快递柜", merged.area)
        assertEquals("6号柜", merged.spot)
        assertEquals("U20", merged.slot)
    }

    @Test
    fun `历史重复数据折叠为一条`() {
        val dupA = pickup(platform = Platform.PINDUODUO, area = "其他", spot = "其他", timestamp = 1_000L)
        val dupB = pickup(
            platform = Platform.JINLINBAO,
            area = "室外快递柜",
            spot = "6号柜",
            slot = "U20",
            timestamp = 2_000L
        )
        val other = pickup(code = "12345678", platform = Platform.YUNDA, timestamp = 3_000L)
        val collapsed = PickupDedup.collapse(listOf(dupB, dupA, other), now = 10_000L)
        assertEquals(2, collapsed.size)
        val merged = collapsed.first { it.code == "65160171" }
        assertEquals(Platform.JINLINBAO, merged.platform)
        assertEquals("6号柜", merged.spot)
        assertEquals("U20", merged.slot)
    }

    @Test
    fun `超出历史窗口的相同码不被折叠`() {
        val a = pickup(timestamp = 1_000L)
        val b = pickup(platform = Platform.JINLINBAO, timestamp = 10_000L)
        val now = a.timestamp + PickupDedup.MIGRATION_WINDOW_MS + 20_000L
        assertEquals(2, PickupDedup.collapse(listOf(a, b), now = now).size)
    }

    @Test
    fun `合并时保留已有备注不被自动导入覆盖`() {
        val noted = pickup(note = "帮同事取的")
        val incoming = pickup(platform = Platform.JINLINBAO, area = "室外快递柜", spot = "6号柜", timestamp = 2_000L)
        assertEquals("帮同事取的", PickupDedup.merge(noted, incoming).note)
    }

    @Test
    fun `已有备注为空时采用新记录的备注`() {
        val empty = pickup(note = "")
        val incoming = pickup(platform = Platform.JINLINBAO, timestamp = 2_000L, note = "冷冻")
        assertEquals("冷冻", PickupDedup.merge(empty, incoming).note)
    }

    @Test
    fun `合并时保留已有真实来源不被覆盖`() {
        val existing = pickup(source = ImportSource.SMS)
        val incoming = pickup(platform = Platform.JINLINBAO, timestamp = 2_000L, source = ImportSource.IMAGE)
        assertEquals(ImportSource.SMS, PickupDedup.merge(existing, incoming).source)
    }

    @Test
    fun `已有来源未知时采用新记录的有效来源`() {
        val existing = pickup(source = ImportSource.UNKNOWN)
        val incoming = pickup(platform = Platform.JINLINBAO, timestamp = 2_000L, source = ImportSource.RECENT_IMAGE)
        assertEquals(ImportSource.RECENT_IMAGE, PickupDedup.merge(existing, incoming).source)
    }
}
