package com.student.qujian.core

import com.student.qujian.model.displayExpressCompany
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 快递公司展示过滤：识别不到（其他/空）时不显示 */
class ExpressCompanyDisplayTest {

    @Test
    fun `识别到快递公司时原样显示`() {
        assertEquals("中通", "中通".displayExpressCompany())
        assertEquals("顺丰", " 顺丰 ".displayExpressCompany())
    }

    @Test
    fun `其他不显示`() {
        assertNull("其他".displayExpressCompany())
    }

    @Test
    fun `空值与空白不显示`() {
        assertNull(null.displayExpressCompany())
        assertNull("".displayExpressCompany())
        assertNull("   ".displayExpressCompany())
    }
}
