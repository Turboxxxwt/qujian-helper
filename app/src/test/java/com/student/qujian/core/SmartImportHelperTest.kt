package com.student.qujian.core

import com.student.qujian.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * 智能导入去重逻辑测试：指纹只关心「来源 + 取件码集合」，
 * 不随候选 id、原文、遍历顺序变化，避免每次进 App 重复提示。
 */
class SmartImportHelperTest {

    private fun result(code: String) = CodeParser.Result(
        code = code,
        station = null,
        cabinet = null,
        area = null,
        spot = null,
        slot = null,
        platform = Platform.OTHER,
        isIdentityCode = false,
        confidence = 80
    )

    @Test
    fun `同一批内容指纹稳定且与顺序无关`() {
        val a = SmartImportHelper.Candidate("id-a", SmartImportHelper.Source.CLIPBOARD, result("G2-12-24"), "raw-a")
        val b = SmartImportHelper.Candidate("id-b", SmartImportHelper.Source.CLIPBOARD, result("21437960"), "raw-b")

        val first = SmartImportHelper.fingerprint(listOf(a, b))
        val second = SmartImportHelper.fingerprint(
            listOf(b.copy(id = "x", rawText = "raw-x"), a.copy(id = "y", rawText = "raw-y"))
        )
        assertEquals(first, second)
    }

    @Test
    fun `来源不同则指纹不同`() {
        val clip = SmartImportHelper.Candidate("1", SmartImportHelper.Source.CLIPBOARD, result("G2-12-24"), "raw")
        val image = clip.copy(id = "2", source = SmartImportHelper.Source.RECENT_IMAGE)
        assertNotEquals(
            SmartImportHelper.fingerprint(listOf(clip)),
            SmartImportHelper.fingerprint(listOf(image))
        )
    }

    @Test
    fun `取件码集合不同则指纹不同`() {
        val one = SmartImportHelper.Candidate("1", SmartImportHelper.Source.CLIPBOARD, result("G2-12-24"), "raw")
        val two = one.copy(id = "2", result = result("21437960"))
        assertNotEquals(
            SmartImportHelper.fingerprint(listOf(one)),
            SmartImportHelper.fingerprint(listOf(two))
        )
    }
}
