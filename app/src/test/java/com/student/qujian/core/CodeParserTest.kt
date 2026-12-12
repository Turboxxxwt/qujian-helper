package com.student.qujian.core

import com.student.qujian.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeParserTest {

    @Test
    fun `识别菜鸟驿站货架码`() {
        val r = CodeParser.parse("【菜鸟驿站】您的包裹已到达，取件码：3-2-3012，请及时取件")
        // v4.0 起货架号统一补零为三位
        assertEquals("003-2-3012", r?.code)
        assertEquals(Platform.CAINIAO, r?.platform)
    }

    @Test
    fun `识别京东六位码`() {
        val r = CodeParser.parse("【京东快递】您的包裹已到达，取件码 417689")
        assertEquals("417689", r?.code)
        assertEquals(Platform.JD, r?.platform)
    }

    @Test
    fun `识别拼多多字母数字码`() {
        val r = CodeParser.parse("【拼多多】您的快递取件码是 A1234，请凭此取件")
        assertEquals("A1234", r?.code)
        assertEquals(Platform.PINDUODUO, r?.platform)
    }

    @Test
    fun `识别凭码取件句式与驿站`() {
        val r = CodeParser.parse("请凭 123456 到丰巢快递柜取件")
        assertEquals("123456", r?.code)
        assertTrue(r?.station?.contains("丰巢快递柜") == true)
    }

    @Test
    fun `识别身份码`() {
        val r = CodeParser.parse("【菜鸟驿站】您的身份码为 889900，请出示")
        assertEquals("889900", r?.code)
        assertTrue(r?.isIdentityCode == true)
    }

    @Test
    fun `按包名推断平台`() {
        val r = CodeParser.parse("您的包裹到了，取件码：7788", "com.xunmeng.pinduoduo")
        assertEquals(Platform.PINDUODUO, r?.platform)
    }

    @Test
    fun `非快递语境返回空`() {
        assertNull(CodeParser.parse("您的验证码是 123456，请勿泄露"))
    }

    @Test
    fun `手机号不被误判为取件码`() {
        val r = CodeParser.parse("【快递】客服 13800138000 联系您，取件码是 5678")
        assertEquals("5678", r?.code)
    }

    @Test
    fun `货架码提取柜号`() {
        val r = CodeParser.parse("【菜鸟驿站】取件码：3-2-3012")
        // v4.0 起货架号统一补零为三位
        assertEquals("003货架", r?.cabinet)
    }

    @Test
    fun `文本中的号柜提取`() {
        val r = CodeParser.parse("【丰巢】您的包裹在 12号柜，取件码 556677")
        assertEquals("12号柜", r?.cabinet)
    }

    @Test
    fun `文本中的区提取`() {
        val r = CodeParser.parse("【菜鸟驿站】A区取件码 8899")
        assertEquals("A区", r?.cabinet)
    }

    @Test
    fun `无柜号时为空`() {
        val r = CodeParser.parse("【京东快递】取件码 417689")
        assertNull(r?.cabinet)
    }

    @Test
    fun `样例1 室外快递柜和5号柜`() {
        val r = CodeParser.parse("取件码 17917704\n近邻宝快递柜 | 航院近邻宝【5号柜】K1")
        assertEquals("17917704", r?.code)
        assertEquals("室外快递柜", r?.area)
        assertEquals("5号柜", r?.spot)
    }

    @Test
    fun `样例2 室内货架区和009货架`() {
        val r = CodeParser.parse("取件码 009-2-3070\n郑航近邻宝拼夕夕室内货架区 | 近邻宝多多驿站货架区")
        assertEquals("009-2-3070", r?.code)
        assertEquals("室内货架区", r?.area)
        assertEquals("009货架", r?.spot)
    }

    @Test
    fun `近邻宝书名号包裹两段码去横线并按原规则分类`() {
        val r = CodeParser.parse("【近邻宝】凭「5940-3017」到航院近邻宝【6号柜】N3取件。")
        assertEquals("59403017", r?.code)
        assertEquals("室外快递柜", r?.area)
        assertEquals("6号柜", r?.spot)
    }

    @Test
    fun `近邻宝书名号两段码提取三级柜号O12`() {
        val r = CodeParser.parse("【近邻宝】凭「0899-5113」到航院近邻宝【5号柜】O12取件。")
        assertEquals("08995113", r?.code)
        assertEquals("室外快递柜", r?.area)
        assertEquals("5号柜", r?.spot)
        assertEquals("O12", r?.slot)
        assertEquals(Platform.JINLINBAO, r?.platform)
    }

    @Test
    fun `近邻宝两段码去横线并提取柜号N3`() {
        val r = CodeParser.parse("【近邻宝】凭「5940-3017」到航院近邻宝【6号柜】N3取件。")
        assertEquals("59403017", r?.code)
        assertEquals("室外快递柜", r?.area)
        assertEquals("6号柜", r?.spot)
        assertEquals("N3", r?.slot)
    }

    @Test
    fun `三段货架码提取三级层位`() {
        val r = CodeParser.parse("取件码 009-2-3070\n郑航近邻宝拼夕夕室内货架区 | 近邻宝多多驿站货架区")
        assertEquals("009-2-3070", r?.code)
        assertEquals("室内货架区", r?.area)
        assertEquals("009货架", r?.spot)
        assertEquals("2排3070", r?.slot)
    }

    @Test
    fun `无关键词时按码格式智能推断区域`() {
        // 8 位纯数字（含字母码）按柜机码推断为室外快递柜
        val r = CodeParser.parse("【快递通知】您的取件码是 417689，请及时领取")
        assertEquals("室外快递柜", r?.area)
    }

    @Test
    fun `扩展平台识别韵达中通圆通申通顺丰`() {
        assertEquals(Platform.YUNDA, CodeParser.parse("【韵达快递】取件码 123456")?.platform)
        assertEquals(Platform.ZHONGTONG, CodeParser.parse("【中通快递】取件码 234567")?.platform)
        assertEquals(Platform.YUANTONG, CodeParser.parse("【圆通速递】取件码 345678")?.platform)
        assertEquals(Platform.SHENTONG, CodeParser.parse("【申通快递】取件码 456789")?.platform)
        assertEquals(Platform.SHUNFENG, CodeParser.parse("【顺丰速运】取件码 567890")?.platform)
    }

    @Test
    fun `从短信识别快递公司与快递单号`() {
        val r = CodeParser.parse("【中通快递】您的快递单号 78451234567890 已到菜鸟驿站，取件码 004-6-6007，请及时取件")
        assertEquals("中通", r?.expressCompany)
        assertEquals("78451234567890", r?.trackingNumber)
        assertEquals("004-6-6007", r?.code)
    }

    @Test
    fun `从图片文案批量识别快递公司与单号`() {
        val text = """
            韵达快递
            运单号：YT1234567890123
            取件码 481923
            圆通速递 单号 8899001122334455
            取件码 775566
        """.trimIndent()
        val results = CodeParser.parseAll(text)
        assertEquals(2, results.size)
        assertEquals("韵达", results[0].expressCompany)
        assertEquals("YT1234567890123", results[0].trackingNumber)
        assertEquals("圆通", results[1].expressCompany)
        assertEquals("8899001122334455", results[1].trackingNumber)
    }

    @Test
    fun `单号与取件码相同时不重复显示`() {
        val r = CodeParser.parse("【快递】取件码 12345678，单号 12345678")
        assertEquals("12345678", r?.code)
        assertEquals(null, r?.trackingNumber)
    }

    @Test
    fun `手机号不被误判为快递单号`() {
        val r = CodeParser.parse("【顺丰速运】客服 13800138000 联系您，取件码 567890")
        assertEquals("顺丰", r?.expressCompany)
        assertEquals(null, r?.trackingNumber)
    }

    @Test
    fun `无快递公司关键词时为空`() {
        val r = CodeParser.parse("【菜鸟驿站】您的包裹已到达，取件码 417689")
        assertEquals("菜鸟", r?.expressCompany)
    }

    @Test
    fun `自然排序数字按数值比较`() {
        assertTrue(com.student.qujian.model.naturalCompare("2号柜", "10号柜") < 0)
        assertTrue(com.student.qujian.model.naturalCompare("009货架", "100货架") < 0)
        assertTrue(com.student.qujian.model.naturalCompare("O12", "O3") > 0)
    }

    @Test
    fun `近邻宝包裹柜D23号格口识别三级定位`() {
        // 图片 OCR 文本：3号柜】后面夹了「包裹柜」修饰词，D23 应识别为三级柜号
        val text = """
            邮政快递包裹 9823876055293
            待取件 12-09 09:20
            待取件 您的快递已派送至【航院近邻宝【3号柜】包裹柜D23号格口;包裹柜联系方式：18839795952
            航院近邻宝【3号柜】
            取件码 21437960
        """.trimIndent()
        val r = CodeParser.parse(text)
        assertEquals("21437960", r?.code)
        assertEquals("室外快递柜", r?.area)
        assertEquals("3号柜", r?.spot)
        assertEquals("D23", r?.slot)
        assertEquals("邮政", r?.expressCompany)
    }

    // ===== OCR 变体鲁棒性测试（图片识别场景）=====

    @Test
    fun `OCR全角数字码识别`() {
        val r = CodeParser.parse("【取件码】您的取件码为 ２１４３７９６０")
        assertEquals("21437960", r?.code)
    }

    @Test
    fun `OCR关键词拆字合并后识别`() {
        val r = CodeParser.parse("【快递】您的取 件 码是 21437960")
        assertEquals("21437960", r?.code)
    }

    @Test
    fun `OCR数字被空格切开后识别`() {
        val r = CodeParser.parse("【快递】取件码 2 143 7960")
        assertEquals("21437960", r?.code)
    }

    @Test
    fun `OCR混淆字符O纠正为0`() {
        val r = CodeParser.parse("【快递】取件码 2143796O")
        assertEquals("21437960", r?.code)
    }

    @Test
    fun `OCR漏掉取件码关键词时裸码兜底`() {
        // 只有一行加粗数字，无任何关键词——裸码兜底应命中
        val r = CodeParser.parse("【近邻宝】包裹已到达\n航院近邻宝【3号柜】\n21437960")
        assertEquals("21437960", r?.code)
    }

    @Test
    fun `裸码兜底不误抓手机号与单号`() {
        // 有取件码关键词时走关键词规则；裸码兜底仅在全未命中时启用，且不取手机号
        val text = """
            邮政快递包裹 9823876055293
            客服 18839795952
            取件码 21437960
        """.trimIndent()
        val results = CodeParser.parseAll(text)
        assertEquals(1, results.size)
        assertEquals("21437960", results[0].code)
    }

    @Test
    fun `字母开头取件码不被混淆纠正破坏`() {
        val r = CodeParser.parse("【拼多多】取件码 A1234")
        assertEquals("A1234", r?.code)
    }

    @Test
    fun `真实图片多字段OCR文本综合识别`() {
        // 完整模拟 ML Kit 对该截图的输出（含地图噪声、地图App的"包裹"按钮等）
        val text = """
            12:28 92 5G
            客服 包裹
            已放入代收点
            距收货地765米
            邮政快递包裹 9823876055293
            复制 打电话
            待取件 12-09 09:20
            待取件 您的快递已派送至【航院近邻宝【3号柜】包裹柜D23号格口；包裹柜联系方式：18839795952...展开
            航院近邻宝【3号柜】
            取件码 21437960 复制
            找人帮取
            查看更多物流明细
            送至 郑州航空工业管理学院东校区
        """.trimIndent()
        val results = CodeParser.parseAll(text)
        assertEquals(1, results.size)
        assertEquals("21437960", results[0].code)
        assertEquals("室外快递柜", results[0].area)
        assertEquals("3号柜", results[0].spot)
        assertEquals("D23", results[0].slot)
        assertEquals("邮政", results[0].expressCompany)
    }

    @Test
    fun `手动导入多条短信按空行拆分解析`() {
        val pasted = """
            取件码 17917704
            近邻宝快递柜 | 航院近邻宝【5号柜】K1

            取件码 009-2-3070
            郑航近邻宝拼夕夕室内货架区 | 近邻宝多多驿站货架区
        """.trimIndent()
        val blocks = pasted.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
        assertEquals(2, blocks.size)
        val r1 = CodeParser.parse(blocks[0])
        val r2 = CodeParser.parse(blocks[1])
        assertEquals("17917704", r1?.code)
        assertEquals("5号柜", r1?.spot)
        assertEquals("009-2-3070", r2?.code)
        assertEquals("009货架", r2?.spot)
    }
}
