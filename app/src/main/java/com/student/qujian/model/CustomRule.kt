package com.student.qujian.model

import kotlinx.serialization.Serializable

/**
 * 用户自定义取件码识别规则。
 *
 * 背景：各家驿站/快递柜的短信文案模板千差万别，内置规则无法穷举。
 * 用户只需粘贴一条「识别失败」的短信，并填入其中正确的取件码，
 * App 即可从示例中自动提炼出关键词锚点生成规则（见 CustomRuleGenerator），
 * 之后同类文案都能被识别——无需等待 App 更新。
 */
@Serializable
data class CustomRule(
    val id: String,
    val name: String,
    /** 正则表达式，第 1 个捕获组必须是取件码本体 */
    val pattern: String,
    /** 用户粘贴的参考示例，便于日后回忆这条规则解决的是哪类短信 */
    val example: String = "",
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
