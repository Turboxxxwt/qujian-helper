package com.student.qujian.core

import com.student.qujian.model.CustomRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * 自定义识别规则测试：
 * 覆盖「从示例自动生成规则 → 写入解析器 → 识别同类短信」的完整链路，
 * 以及优先级、开关、非法正则容错等关键行为。
 */
class CustomRuleTest {

    @Before
    fun setUp() {
        CodeParser.clearCustomRulesForTest()
    }

    private fun rule(pattern: String, enabled: Boolean = true) = CustomRule(
        id = "test-rule",
        name = "测试规则",
        pattern = pattern,
        example = "",
        enabled = enabled
    )

    @Test
    fun `从失败短信示例自动生成规则`() {
        val sample = "【星辰驿站】您的包裹已到3号柜，取件密码为 882371，请及时领取"
        val gen = CustomRuleGenerator.fromExample(sample, "882371")
        assertNotNull(gen)
        assertEquals("882371", gen!!.matchedCode)
        // 锚点应为紧邻取件码的关键词，而非整段短信
        assertEquals("取件密码为", gen.anchor)
    }

    @Test
    fun `用户规则从多个候选数字中抓对取件码`() {
        // 内置裸码兜底会把开头的 8 位编号 20261209 误当作取件码；
        // 用户规则锚定「取件密码为」，能准确抓到真正的 882371。
        val sample = "编号20261209，【星辰驿站】您的包裹已到3号柜，取件密码为 882371，请及时领取"
        assertEquals("20261209", CodeParser.parse(sample)?.code)

        val gen = CustomRuleGenerator.fromExample(sample, "882371")!!
        CodeParser.setCustomRules(listOf(rule(gen.pattern)))
        val result = CodeParser.parse(sample)
        assertNotNull(result)
        assertEquals("882371", result!!.code)
    }

    @Test
    fun `用户规则可识别同模板的不同短信`() {
        val sample = "【星辰驿站】您的包裹已到3号柜，取件密码为 882371，请及时领取"
        val gen = CustomRuleGenerator.fromExample(sample, "882371")!!
        CodeParser.setCustomRules(listOf(rule(gen.pattern)))

        val another = "【星辰驿站】您的包裹已到8号柜，取件密码为 441029，请及时领取"
        assertEquals("441029", CodeParser.parse(another)?.code)
    }

    @Test
    fun `用户规则不受快递语境关键词限制`() {
        // 这条短信没有任何「取件/快递/驿站/柜」等内置语境词
        val sample = "系统密码是 990011，请妥善保管"
        val gen = CustomRuleGenerator.fromExample(sample, "990011")
        assertNotNull(gen)
        CodeParser.setCustomRules(listOf(rule(gen!!.pattern)))
        assertEquals("990011", CodeParser.parse(sample)?.code)
    }

    @Test
    fun `用户规则优先于内置规则`() {
        val sample = "取件码 111111；另有取件密码为 882371"
        CodeParser.setCustomRules(listOf(rule("取件密码为[^0-9]{0,16}?([A-Za-z0-9-]{3,16})")))
        // 内置规则会抓「取件码 111111」，用户规则置信度 97 更高，应优先返回 882371
        assertEquals("882371", CodeParser.parse(sample)?.code)
    }

    @Test
    fun `禁用的用户规则不生效并回退到内置解析`() {
        val sample = "编号20261209，【星辰驿站】取件密码为 882371"
        val pattern = "取件密码为[^0-9]{0,16}?([A-Za-z0-9-]{3,16})"
        CodeParser.setCustomRules(listOf(rule(pattern, enabled = false)))
        assertEquals("20261209", CodeParser.parse(sample)?.code)
    }

    @Test
    fun `非法正则被忽略且不影响内置规则`() {
        CodeParser.setCustomRules(listOf(rule("([unclosed")))
        assertEquals("21437960", CodeParser.parse("取件码 21437960")?.code)
    }

    @Test
    fun `批量解析时用户规则与其他规则共存去重`() {
        val sample = "取件码 111111；取件密码为 882371"
        CodeParser.setCustomRules(listOf(rule("取件密码为[^0-9]{0,16}?([A-Za-z0-9-]{3,16})")))
        val codes = CodeParser.parseAll(sample).map { it.code }
        assertEquals(setOf("111111", "882371"), codes.toSet())
        assertEquals(2, codes.size)
    }

    @Test
    fun `示例里找不到取件码时不生成规则`() {
        assertNull(CustomRuleGenerator.fromExample("取件码 21437960", "999999"))
    }
}
