package com.student.qujian.core

import com.student.qujian.model.Pickup
import com.student.qujian.model.Platform
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 分享文本隐私测试：只含取件码与位置，不含原始短信/单号/商品信息 */
class ShareHelperTest {

    private fun pickup() = Pickup(
        id = "1",
        code = "21437960",
        platform = Platform.JINLINBAO,
        station = "航院近邻宝",
        area = "室外快递柜",
        spot = "3号柜",
        slot = "D23",
        rawText = "【航院近邻宝】您的包裹取件码21437960，商品：苹果手机 订单号 9823876055293",
        timestamp = System.currentTimeMillis(),
        expressCompany = "邮政",
        trackingNumber = "9823876055293"
    )

    @Test
    fun `分享文本包含取件码与位置`() {
        val text = ShareHelper.buildText(pickup())
        assertTrue(text.contains("21437960"))
        assertTrue(text.contains("3号柜"))
        assertTrue(text.contains("D23"))
        assertTrue(text.contains("邮政"))
    }

    @Test
    fun `分享文本不含商品信息单号与原始短信`() {
        val text = ShareHelper.buildText(pickup())
        assertFalse(text.contains("苹果手机"))
        assertFalse(text.contains("9823876055293"))
        assertFalse(text.contains("商品"))
        assertFalse(text.contains("订单号"))
    }

    @Test
    fun `多条分享文本包含全部取件码与件数`() {
        val list = listOf(pickup(), pickup().copy(id = "2", code = "004-6-6007"))
        val text = ShareHelper.buildList(list)
        assertTrue(text.contains("共 2 件"))
        assertTrue(text.contains("21437960"))
        assertTrue(text.contains("004-6-6007"))
    }

    @Test
    fun `快递公司为其他时分享文本不显示快递行`() {
        val text = ShareHelper.buildText(pickup().copy(expressCompany = "其他"))
        assertFalse(text.contains("快递："))
        assertFalse(text.contains("其他"))
    }
}
