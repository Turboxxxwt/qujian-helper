package com.student.qujian.core

/**
 * 从用户提供的「失败短信 + 正确取件码」自动提炼识别规则。
 *
 * 设计目标：用户不需要懂正则。原理是取件码前紧邻的一段中文/字母通常是
 * 这类短信的固定关键词（如「取件密码为」「您的包裹码」），把它作为锚点，
 * 后面允许少量非数字字符，再接取件码 token，即可覆盖同模板的所有短信。
 */
object CustomRuleGenerator {

    /** 与 CodeParser 保持一致的取件码字符集 */
    private const val TOKEN = "[A-Za-z0-9][A-Za-z0-9\\-]{2,15}"

    /** 生成结果 */
    data class Generated(
        val pattern: String,
        val anchor: String?,
        val matchedCode: String?
    )

    /**
     * @param example 用户粘贴的完整短信文案
     * @param code 用户标出的正确取件码
     * @return 生成结果；无法可靠提炼时返回 null
     */
    fun fromExample(example: String, codeRaw: String): Generated? {
        val code = codeRaw.trim()
        if (example.isBlank() || code.length < 3) return null

        // 定位取件码：先直接匹配，再尝试忽略空格/横线匹配 OCR 变体
        val idx = findCodeIndex(example, code) ?: return null

        // 锚点：取码之前最后一段连续中文/字母（最多 8 字），作为关键词前缀
        val anchor = findAnchor(example.substring(0, idx))
        val pattern = if (anchor != null) {
            // 锚点后允许非数字分隔（空格、冒号、中文连接词），不跨数字避免抓到下一条码
            Regex.escape(anchor) + "[^0-9]{0,16}?($TOKEN)"
        } else {
            // 码在文本最开头、前面没有关键词时，退化为带边界的裸码规则
            "(?<![0-9A-Za-z])($TOKEN)(?![0-9A-Za-z])"
        }

        val compiled = runCatching { Regex(pattern) }.getOrNull() ?: return null
        val matched = compiled.find(example)?.groupValues?.getOrNull(1)
        // 只有在能从示例中重新抓回同一个码时才采纳，避免生成无效规则
        if (matched == null || !sameCode(matched, code)) return null
        return Generated(pattern = pattern, anchor = anchor, matchedCode = matched)
    }

    /** 在示例中定位取件码，兼容空格/横线被 OCR 拆开的情况 */
    private fun findCodeIndex(text: String, code: String): Int? {
        text.indexOf(code, ignoreCase = true).takeIf { it >= 0 }?.let { return it }
        val compact = Regex("[^0-9A-Za-z]").replace(code, "")
        var i = 0
        while (i < text.length) {
            var j = i
            val sb = StringBuilder()
            while (j < text.length && sb.length < compact.length) {
                val ch = text[j]
                if (ch.isDigit() || ch.isLetter()) sb.append(ch)
                j++
            }
            if (sb.toString().equals(compact, ignoreCase = true)) return i
            i++
        }
        return null
    }

    /** 取最后一段连续中文或字母，截断为最多 8 个字符；过短则舍弃 */
    private fun findAnchor(before: String): String? {
        val matches = Regex("[\\u4e00-\\u9fa5A-Za-z]+").findAll(before).toList()
        val last = matches.lastOrNull()?.value?.trim() ?: return null
        if (last.length < 2) return null
        return last.takeLast(8)
    }

    /** 比较取件码是否一致（忽略大小写、横线与空格） */
    private fun sameCode(a: String, b: String): Boolean {
        fun norm(s: String) = Regex("[^0-9A-Za-z]").replace(s, "").uppercase()
        return norm(a) == norm(b)
    }
}
