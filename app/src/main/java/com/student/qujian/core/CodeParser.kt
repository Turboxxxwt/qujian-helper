package com.student.qujian.core

import com.student.qujian.model.CustomRule
import com.student.qujian.model.Platform

/**
 * 取件码解析器。
 *
 * 设计原则：宁可漏，不可错。优先匹配带明确关键词的文案，
 * 避免把手机号、订单号误当成取件码。
 *
 * 三级分类：
 * - area 一级区域：室外快递柜 / 室内货架区 / 其他
 * - spot 二级柜组：5号柜 / 009货架
 * - slot 三级柜号/层位：O12 / 2排3070
 */
object CodeParser {

    data class Result(
        val code: String,
        val station: String?,
        val cabinet: String?, // 旧版单级柜号，保留兼容
        val area: String?,    // 一级：区域类型
        val spot: String?,    // 二级：柜组/货架
        val slot: String?,    // 三级：柜号/层位
        val platform: Platform?,
        val isIdentityCode: Boolean,
        val confidence: Int, // 0-100，越高越可信
        val expressCompany: String? = null, // 快递公司（中通/圆通/顺丰等）
        val trackingNumber: String? = null  // 快递单号（物流运单号）
    )

    /** 取件码候选字符集：字母、数字、短横线，长度 3-16 */
    private val TOKEN = "[A-Za-z0-9][A-Za-z0-9\\-]{2,15}"

    /** 取件码常见的包裹符：中英文引号、书名号、方括号、圆括号 */
    private val WRAP = "[「『\"'《\\[（(]?"
    private val WRAP_END = "[」』\"'》\\]）)]?"

    /** 高并发规则：关键词 + 码 */
    private val rules = listOf(
        // 取件码：xxxx / 取件码 xxxx / 取件码为 xxxx
        Rule(
            Regex("取件码(?:是|为|[:：])?\\s*#?\\s*($TOKEN)"),
            confidence = 95,
            identity = false
        ),
        // 近邻宝书名号两段码：凭「0899-5113」到…【5号柜】O12取件（去横线后为完整取件码）
        Rule(
            Regex("凭\\s*$WRAP(\\d{3,6}-\\d{3,6})$WRAP_END\\s*到[^，。；]{0,24}号柜"),
            confidence = 96,
            identity = false
        ),
        // 凭 xxxx 取件 / 凭「xxxx」取件 / 凭取件码 xxxx 取件（近邻宝常用书名号包裹）
        Rule(
            Regex("凭(?:取件码)?\\s*$WRAP#?\\s*($TOKEN)\\s*$WRAP_END\\s*(?:到|取件|领取)"),
            confidence = 92,
            identity = false
        ),
        // 货架定位码：004-6-6007（室内货架区，货架号统一 3 位，如 001/002/004）。
        // 首段严格 3 位 + 左边界：避免从「004」中间截出「04-6-6007」造成同一码被识别成两个。
        Rule(
            Regex("(?<![0-9])(\\d{3}-\\d{1,2}-\\d{3,4})"),
            confidence = 88,
            identity = false
        ),
        // 身份码 / 验证码
        Rule(
            Regex("(?:身份码|验证码)(?:是|为|[:：])?\\s*($TOKEN)"),
            confidence = 90,
            identity = true
        ),
        // 取件凭证 / 密码
        Rule(
            Regex("(?:取件凭证|取货密码|包裹密码)(?:是|为|[:：])?\\s*($TOKEN)"),
            confidence = 85,
            identity = false
        ),
        // 英文通知兜底：pickup code: xxxx
        Rule(
            Regex("(?:pickup|collection)\\s*code[:：]?\\s*($TOKEN)", RegexOption.IGNORE_CASE),
            confidence = 80,
            identity = false
        )
    )

    private data class Rule(
        val regex: Regex,
        val confidence: Int,
        val identity: Boolean
    )

    // ===== 用户自定义识别规则 =====

    /**
     * 用户规则由 PickupStore 在初始化/变更时推送。
     * @Volatile 保证后台服务线程与 UI 线程看到一致的最新规则。
     * 置信度 97 高于所有内置规则，确保同类文案以用户规则为准。
     */
    @Volatile
    private var userRules: List<Rule> = emptyList()

    /** 由外部（PickupStore）加载并应用用户自定义规则；非法正则自动忽略，不影响内置规则 */
    fun setCustomRules(rules: List<CustomRule>) {
        userRules = rules.filter { it.enabled }.mapNotNull { r ->
            runCatching { Rule(Regex(r.pattern), confidence = 97, identity = false) }.getOrNull()
        }
    }

    /** 仅用于单元测试重置状态 */
    internal fun clearCustomRulesForTest() {
        userRules = emptyList()
    }

    /** 用用户规则扫描归一化文本，按码去重、保留置信度最高者 */
    private fun matchUserRules(norm: String, packageName: String?): List<Result> {
        if (userRules.isEmpty()) return emptyList()
        val found = LinkedHashMap<String, Result>()
        for (rule in userRules) {
            for (match in rule.regex.findAll(norm)) {
                val raw = match.groupValues.getOrNull(1) ?: continue
                val code = normalizeCode(raw)
                if (isInvalid(code)) continue
                val codePos = match.groups[1]?.range?.first ?: match.range.first
                val candidate = buildResult(code, norm, packageName, rule, codePos)
                val existing = found[candidate.code]
                if (existing == null || candidate.confidence > existing.confidence) {
                    found[candidate.code] = candidate
                }
            }
        }
        return found.values.toList()
    }

    /**
     * 裸码兜底正则：独立的 4-12 位数字或字母数字 token。
     * 仅当关键词规则未命中时启用，用于 OCR 把「取件码」三字完全漏掉的场景
     * （如图片里只有一行加粗的「21437960」）。
     * 前后用边界断言，避免从更长串（手机号/单号）中间截取。
     */
    private val BARE_CODE = Regex("(?<![0-9A-Za-z])([0-9A-Za-z][0-9A-Za-z\\-]{3,11})(?![0-9A-Za-z])")
    private val BARE_RULE = Rule(BARE_CODE, confidence = 55, identity = false)

    /**
     * 裸码候选是否足够安全：
     * - 非全数字长串（>=11 位多为手机号/单号，由 isInvalid 拦截）
     * - 排除纯字母（如英文单词被误抓）
     * - 排除日期/时间/价格
     * - 纯数字时要求 4-10 位（取件码常见长度）
     * - 字母数字混合时要求含数字且以字母或数字开头（如 A1234、O12）
     */
    private fun isBareCodeSafe(code: String): Boolean {
        val c = code.trim('-')
        if (c.length !in 4..12) return false
        if (c.all { it.isLetter() }) return false // 纯字母多为噪声
        val allDigits = c.all { it.isDigit() }
        if (allDigits && c.length !in 4..10) return false
        if (c.matches(Regex("\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}"))) return false // 日期
        if (c.matches(Regex("\\d{1,2}:\\d{2}"))) return false // 时间
        if (c.all { it == '0' }) return false
        return true
    }

    /**
     * OCR 文本归一化：ML Kit 中文识别模型对截图输出存在多种变体，
     * 这里在不改变语义的前提下统一格式，显著提升图片识别命中率。
     *
     * 处理：
     * 1. 全角数字/字母 → 半角（如「２１４３７９６０」→「21437960」）
     * 2. 全角冒号、顿号等 → 半角
     * 3. 关键词被 OCR 拆字（如「取 件 码」「取件 码」）→ 合并为「取件码」
     * 4. 数字码内部被空格切开（如「2 143 7960」）→ 去掉数字之间的空格
     * 5. 易混淆字符纠正仅在明确的数字码上下文中进行，避免破坏字母码
     */
    private fun normalizeOcrText(raw: String): String {
        var s = raw
        // 1) 全角 ASCII（！～～）统一到半角：全角 = 半角码点 + 0xFEE0
        val sb = StringBuilder(s.length)
        for (ch in s) {
            val c = ch.code
            sb.append(
                if (c in 0xFF01..0xFF5E) (c - 0xFEE0).toChar()
                else when (ch) {
                    '\u3000' -> ' ' // 全角空格
                    '\u00A0' -> ' ' // 不间断空格
                    else -> ch
                }
            )
        }
        s = sb.toString()
        // 2) 关键词拆字合并：取 件 码 / 取件 码 / 取 件码 → 取件码（仅吞掉单空格）
        s = s.replace(Regex("取\\s+件\\s+码"), "取件码")
        s = s.replace(Regex("取件\\s+码"), "取件码")
        s = s.replace(Regex("取\\s+件码"), "取件码")
        // 其它常见关键词
        s = s.replace(Regex("快递\\s+单号"), "快递单号")
        s = s.replace(Regex("运\\s+单号"), "运单号")
        s = s.replace(Regex("取件\\s+凭证"), "取件凭证")
        // 极兔速递 OCR 变体：中文被拆字（极 兔 速 递）、「兔」误认为「免」，
        // 以及「J&T / J&T Express」写法统一到「极兔」，避免快递公司显示为「其他」。
        // 先处理全称，再处理简称，避免「极兔速递」被提前截成「极兔」后丢失全称。
        s = s.replace(Regex("极\\s*[兔免]\\s*速\\s*递"), "极兔速递")
        s = s.replace(Regex("极\\s*[兔免]\\s*快\\s*递"), "极兔快递")
        s = s.replace(Regex("极\\s*[兔免]"), "极兔")
        s = s.replace(Regex("J\\s*&\\s*T\\s*Express", RegexOption.IGNORE_CASE), "极兔速递")
        s = s.replace(Regex("J\\s*&\\s*T", RegexOption.IGNORE_CASE), "极兔速递")
        // 3) 数字之间被空格切开（含全角已转半角）：仅当空格两侧均为数字时去掉
        //    循环处理「2 143 7960」→「21437960」，不影响「12 号柜」这类文字
        repeat(3) {
            s = s.replace(Regex("(?<=\\d) +(?=\\d)"), "")
        }
        return s
    }

    /**
     * 规范化取件码：
     * 1. 近邻宝「5940-3017」「0899-5113」这类两段数字码 → 去横线 8 位（59403017 / 08995113）。
     * 2. 三段式货架码（室内货架区）：货架号统一补零为 3 位，如
     *    「4-6-6007」→「004-6-6007」、「04-6-6007」→「004-6-6007」。
     *    这样多条规则捕获同一货架码时归一到同一字符串，去重后只保留一个。
     * 3. 数字码中的易混淆字符纠正（O→0、l/I→1、S→5、B→8、Z→2、G→6），
     *    仅在「码几乎全为数字、只夹了 1~2 个易混淆字母」时进行，避免破坏 A1234 等字母码。
     */
    private fun normalizeCode(code: String): String {
        val raw = code.trim().trim('-')
        val twoPart = Regex("^(\\d{3,6})-(\\d{3,6})$").find(raw)
        if (twoPart != null) return twoPart.groupValues[1] + twoPart.groupValues[2]

        val threePart = Regex("^(\\d{1,3})-(\\d{1,2})-(\\d{3,4})$").find(raw)
        if (threePart != null) {
            val shelf = threePart.groupValues[1].padStart(3, '0')
            return "$shelf-${threePart.groupValues[2]}-${threePart.groupValues[3]}"
        }
        // 混淆字符纠正：仅针对「本应全是数字」的码，把被 OCR 误认成字母的字符换回数字。
        // 例：2143796O → 21437960、21G37960 → 21637960、l2345678 → 12345678。
        //
        // 关键约束（v5.1 修复）：字母货架区/柜区码的首字母是有意义的区号，不是误认的数字。
        // 例如 G2-12-24（字母货架区）、C4-12-18、D23 中的 G/C/D 都是真实区号，
        // 绝不能按 G→6 规则改成 62-12-24。识别这类码的标志：含字母区号 + 多段结构。
        // 因此只要码里出现「字母后紧跟数字并构成区号段」，就整体跳过混淆纠正。
        val segmentHasLetterPrefix = Regex("[A-Za-z]\\d*[-]").containsMatchIn(raw) ||
            Regex("^[A-Za-z]\\d{1,4}$").matches(raw)
        if (segmentHasLetterPrefix) return raw

        val confusable = mapOf(
            'O' to '0', 'o' to '0',
            'l' to '1', 'I' to '1', 'i' to '1',
            'S' to '5', 's' to '5', 'B' to '8', 'Z' to '2', 'z' to '2', 'G' to '6'
        )
        val hasDigit = raw.any { it.isDigit() }
        val nonDigits = raw.filter { !it.isDigit() && it != '-' }
        if (hasDigit && nonDigits.isNotEmpty() && nonDigits.all { it in confusable }) {
            val fixed = raw.map { confusable[it] ?: it }.joinToString("")
            // 仅在纠正结果仍满足基本码形（长度未变、非全零）时采纳
            if (fixed.length == raw.length && !fixed.all { it == '0' }) return fixed
        }
        return raw
    }

    /** 明显不是取件码的 token */
    private fun isInvalid(code: String): Boolean {
        val digits = code.filter { it.isDigit() }
        return when {
            code.length < 3 || code.length > 16 -> true
            digits.length >= 11 -> true // 手机号 / 订单号
            code.matches(Regex("\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}")) -> true // 日期
            code.matches(Regex("\\d{1,2}:\\d{2}")) -> true // 时间
            code.all { it == '0' } -> true
            else -> false
        }
    }

    /**
     * 快递公司识别：按全称优先、简称兜底，避免「中通」先于「中通快递」命中导致截断。
     * 返回的统一为简称展示（如「中通快递」→「中通」），便于界面一行显示。
     */
    private val expressCompanies: List<Pair<Regex, String>> = listOf(
        Regex("顺丰速运|顺丰快递|SF[ -]?Express") to "顺丰",
        Regex("京东物流|京东快递|京东商城") to "京东",
        Regex("中通快递|中通速递|中通") to "中通",
        Regex("圆通速递|圆通快递|圆通") to "圆通",
        Regex("韵达快递|韵达速递|韵达") to "韵达",
        Regex("申通快递|申通速递|申通") to "申通",
        Regex("J&T[ -]?Express|J&T|极兔速递|极兔快递|极兔|极免速递|极免快递|极免", RegexOption.IGNORE_CASE) to "极兔",
        Regex("百世汇通|百世快递|百世") to "百世",
        Regex("德邦快递|德邦物流|德邦") to "德邦",
        Regex("EMS|中国邮政|邮政快递|邮政") to "邮政",
        Regex("天天快递|天天") to "天天",
        Regex("宅急送") to "宅急送",
        Regex("跨越速运|跨越") to "跨越",
        Regex("安能物流|安能") to "安能"
    )

    /**
     * 从文本中提取快递公司简称。
     *
     * 只识别文本里「明确标注」的真实快递公司（顺丰/中通/圆通/邮政等）。
     * 「近邻宝 / 菜鸟驿站 / 丰巢」是取件点 / 驿站品牌，不是快递公司名称，
     * 因此不再作为快递公司展示；识别不到时统一返回「其他」。
     *
     * 快递公司几乎总出现在取件码之前，因此只在锚点（码位置）之前的文本里搜索，
     * 避免图片多码时串到下一条的快递公司；多条码各自以自身位置为锚点。
     */
    fun extractExpressCompany(text: String, anchor: Int = 0): String {
        val scope = if (anchor in 0..text.length) text.substring(0, anchor) else text
        var bestLabel: String? = null
        var bestIndex = -1
        for ((regex, label) in expressCompanies) {
            for (m in regex.findAll(scope)) {
                if (m.range.first > bestIndex) {
                    bestIndex = m.range.first
                    bestLabel = label
                }
            }
        }
        return bestLabel ?: "其他"
    }

    /**
     * 从文本中提取快递单号（物流运单号）。
     *
     * 快递单号通常为 6-24 位、字母数字混合；必须带明确关键词（运单号/快递单号/
     * 物流单号/单号/编号），避免把手机号、取件码、订单号误当成单号。
     * 与取件码本身重复时返回 null，避免同一串数字既显示成取件码又显示成单号。
     */
    fun extractTrackingNumber(text: String, pickupCode: String, anchor: Int = 0): String? {
        val keyword = Regex(
            "(?:快递单号|物流单号|运单号|运单编号|快递编号|包裹单号|单号|物流编号)" +
                "\\s*[:：]?\\s*#?\\s*([A-Za-z0-9-]{6,24})"
        )
        val scope = if (anchor in 0..text.length) text.substring(0, anchor) else text
        var best: String? = null
        var bestIndex = -1
        for (match in keyword.findAll(scope)) {
            val candidate = match.groupValues[1].trim('-')
            if (!isTrackingCandidate(candidate, pickupCode)) continue
            if (match.range.first > bestIndex) {
                bestIndex = match.range.first
                best = candidate
            }
        }
        return best
    }

    /** 单号合法性：6-24 位、非纯取件码、非 11 位手机号、非全零 */
    private fun isTrackingCandidate(value: String, pickupCode: String): Boolean {
        if (value.length !in 6..24) return false
        if (value.equals(pickupCode, ignoreCase = true)) return false
        if (value.all { it == '0' }) return false
        if (value.matches(Regex("1\\d{10}"))) return false // 手机号
        if (value.matches(Regex("\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}"))) return false // 日期
        if (value.replace("-", "").equals(pickupCode.replace("-", ""), ignoreCase = true)) return false
        return true
    }

    /** 从文案中提取驿站/柜子名称 */
    private fun extractStation(text: String): String? {
        val patterns = listOf(
            Regex("([^，。；,\\s]{2,12}(?:驿站|快递柜|取件点|代收点|服务中心))"),
            Regex("到([^，。；,\\s]{2,12})(?:取件|领取)"),
            Regex("([^，。；,\\s]{2,10}学院|[^，。；,\\s]{2,10}大学)[^，。；,\\s]{0,6}(?:驿站|点)")
        )
        for (p in patterns) {
            p.find(text)?.let { raw ->
                return raw.groupValues[1]
                    .trim()
                    .removePrefix("到")
                    .removePrefix("在")
                    .removePrefix("至")
            }
        }
        return null
    }

    /**
     * 从文本与解析出的码里提取柜号/柜组，用于按柜分类。
     * 优先级：显式「X号柜/X区」> 货架码首段（2-1-1305 中的 2）。
     */
    fun extractCabinet(text: String, code: String): String? {
        Regex("[0-9]{1,3}\\s*号柜").find(text)?.let { m ->
            val num = m.value.filter { it.isDigit() }
            return "${num}号柜"
        }
        Regex("(?<![A-Za-z0-9])([A-Za-z])\\s*区(?:柜)?").find(text)?.let { m ->
            return "${m.groupValues[1].uppercase()}区"
        }
        Regex("柜号\\s*[:：]?\\s*([0-9A-Za-z]{1,3})").find(text)?.let { m ->
            return m.groupValues[1].uppercase()
        }
        Regex("^(\\d{1,3})-\\d{1,2}-\\d{3,4}$").find(code)?.let { m ->
            return "${m.groupValues[1].padStart(3, '0')}货架"
        }
        return null
    }

    /**
     * 智能三级分类：区域类型 → 柜组/货架 → 柜号/层位。
     *
     * 区域判断优先级：
     * 1. 文本关键词：「室内货架/货架区」→ 室内货架区；「快递柜/号柜」→ 室外快递柜
     * 2. 码格式（D 智能推断）：三段码 → 室内货架区；两段/纯数字/字母码 → 室外快递柜
     * 3. 都不匹配 → 其他
     */
    fun extractAreaSpot(text: String, code: String): Triple<String, String?, String?> {
        val isShelf = text.contains("室内货架") || text.contains("货架区")
        val isCabinet = text.contains("快递柜") || Regex("[0-9]{1,3}\\s*号柜").containsMatchIn(text)
        val shelfCode = Regex("^(\\d{1,3})-(\\d{1,2})-(\\d{3,4})$").find(code)
        val twoPartCode = Regex("^\\d{4,12}$").matches(code) ||
            Regex("^[A-Za-z][A-Za-z0-9]{2,10}$").matches(code)

        // 一级区域：关键词优先，其次按码格式智能推断
        val area = when {
            isShelf || shelfCode != null -> "室内货架区"
            isCabinet -> "室外快递柜"
            twoPartCode -> "室外快递柜" // 柜机码（含去横线后的 8 位数字）多为室外柜
            else -> "其他"
        }

        // 二级柜组：货架码首段 → 009货架（室内货架区统一补零为 3 位）；文本「X号柜」→ 5号柜
        val spot = when {
            shelfCode != null -> "${shelfCode.groupValues[1].padStart(3, '0')}货架"
            isCabinet -> Regex("([0-9]{1,3})\\s*号柜").find(text)
                ?.let { "${it.groupValues[1]}号柜" }
                ?: Regex("([A-Za-z][0-9]?)\\s*柜").find(text)
                    ?.let { "${it.groupValues[1].uppercase()}柜" }
            text.contains("货架") -> Regex("([0-9]{2,4})\\s*货架").find(text)
                ?.let { "${it.groupValues[1]}货架" }
            else -> null
        }

        // 三级柜号/层位：【N号柜】后的字母数字标识 → O12；三段码 → 2排3070；文本 X排Y → 2排3012
        // 近邻宝文案常见写法（按优先级）：
        //   a) 「包裹柜D23号格口」「包裹柜O12号格口」——号柜】后夹修饰词
        //   b) 「格口D23」「D23号格口」——格口作前缀或后缀
        //   c) 「【5号柜】O12」——最简，号柜后直接跟字母数字
        // 统一取「字母+1~4位数字」的格口号，允许跳过包裹柜/包裹/柜/格口等修饰词。
        val cabinetSlot = Regex("号柜\\s*[】\\]]?\\s*(?:包裹柜|包裹|柜|格口)?\\s*([A-Za-z]\\d{1,4})")
        val slot = when {
            cabinetSlot.find(text) != null ->
                cabinetSlot.find(text)!!.groupValues[1].uppercase()
            // 「格口D23」「格口 A12」
            Regex("格口\\s*([A-Za-z]\\d{1,4})").find(text) != null ->
                Regex("格口\\s*([A-Za-z]\\d{1,4})").find(text)!!.groupValues[1].uppercase()
            // 「D23号格口」「A12格口」
            Regex("([A-Za-z]\\d{1,4})\\s*号?格口").find(text) != null ->
                Regex("([A-Za-z]\\d{1,4})\\s*号?格口").find(text)!!.groupValues[1].uppercase()
            shelfCode != null ->
                "${shelfCode.groupValues[2]}排${shelfCode.groupValues[3]}"
            Regex("([0-9]{1,2})\\s*排\\s*([0-9]{2,4})").find(text) != null ->
                Regex("([0-9]{1,2})\\s*排\\s*([0-9]{2,4})").find(text)!!.let {
                    "${it.groupValues[1]}排${it.groupValues[2]}"
                }
            else -> null
        }
        return Triple(area, spot, slot)
    }

    /**
     * 由单条规则匹配构造解析结果，供 parse / parseAll 复用。
     * @param anchor 取件码在 text 中的位置，用于选取离该码最近的快递公司与单号
     */
    private fun buildResult(
        code: String,
        text: String,
        packageName: String?,
        rule: Rule,
        anchor: Int = 0
    ): Result {
        val (area, spot, slot) = extractAreaSpot(text, code)
        return Result(
            code = code,
            station = extractStation(text),
            cabinet = extractCabinet(text, code),
            area = area,
            spot = spot,
            slot = slot,
            platform = Platform.fromPackage(packageName)
                .takeIf { it != Platform.OTHER }
                ?: Platform.fromText(text)
                ?: Platform.OTHER,
            isIdentityCode = rule.identity,
            confidence = rule.confidence,
            expressCompany = extractExpressCompany(text, anchor),
            trackingNumber = extractTrackingNumber(text, code, anchor)
        )
    }

    /**
     * 解析一段通知/短信文本。
     * @param text 通知正文（标题 + 内容拼起来）
     * @param packageName 来源包名，可为空
     * @return 解析结果，无可用取件码时返回 null
     */
    fun parse(text: String, packageName: String? = null): Result? {
        if (text.isBlank()) return null

        // OCR 文本归一化：全角转半角、关键词拆字合并、数字空格合并
        val norm = normalizeOcrText(text)

        // 用户自定义规则优先：它本来就用于兜底内置规则的盲区，
        // 因此不受内置「快递语境」关键词限制，命中即采纳。
        val userHits = matchUserRules(norm, packageName)
        if (userHits.isNotEmpty()) return userHits.maxByOrNull { it.confidence }

        // 必须出现在快递语境里，避免误抓普通验证码
        val hasContext = norm.contains(Regex("取件|快递|驿站|包裹|配送|物流|丰巢|柜"))
        if (!hasContext) return null

        var best: Result? = null
        for (rule in rules) {
            val match = rule.regex.find(norm) ?: continue
            val code = normalizeCode(match.groupValues[1])
            if (isInvalid(code)) continue
            val codePos = match.groups[1]?.range?.first ?: match.range.first
            val candidate = buildResult(code, norm, packageName, rule, codePos)
            if (best == null || candidate.confidence > best.confidence) {
                best = candidate
            }
        }
        // 裸码兜底：关键词规则全未命中时，才用低置信度裸码，降低误抓风险
        if (best == null) {
            for (match in BARE_CODE.findAll(norm)) {
                val raw = match.groupValues[1]
                val code = normalizeCode(raw)
                if (isInvalid(code) || !isBareCodeSafe(code)) continue
                val codePos = match.groups[1]?.range?.first ?: match.range.first
                val candidate = buildResult(code, norm, packageName, BARE_RULE, codePos)
                if (best == null || candidate.confidence > best.confidence) best = candidate
            }
        }
        return best
    }

    /**
     * 从一段文本中批量解析所有取件码（图片 OCR 场景：一张截图可能含多条取件码）。
     * 按取件码去重，同一码保留置信度最高的结果；顺序按首次出现排列。
     */
    fun parseAll(text: String, packageName: String? = null): List<Result> {
        if (text.isBlank()) return emptyList()

        // OCR 文本归一化
        val norm = normalizeOcrText(text)
        val userHits = matchUserRules(norm, packageName)
        val hasContext = norm.contains(Regex("取件|快递|驿站|包裹|配送|物流|丰巢|柜|取货"))
        if (userHits.isEmpty() && !hasContext) return emptyList()

        val found = LinkedHashMap<String, Result>()
        // 用户规则先入库：内置规则抓到同码时只在置信度更高时才覆盖（用户规则 97 最高）
        for (hit in userHits) found[hit.code] = hit
        for (rule in rules) {
            for (match in rule.regex.findAll(norm)) {
                val code = normalizeCode(match.groupValues[1])
                if (isInvalid(code)) continue
                // 图片里多条取件码时，以该码在原文中的位置为锚点，
                // 选离它最近的快递公司与单号，避免串到相邻条目
                val codePos = match.groups[1]?.range?.first ?: match.range.first
                val candidate = buildResult(code, norm, packageName, rule, codePos)
                val existing = found[candidate.code]
                if (existing == null || candidate.confidence > existing.confidence) {
                    found[candidate.code] = candidate
                }
            }
        }
        // 裸码兜底：整图关键词规则一条都没命中时，才启用，且只取最可信的一条，
        // 避免把手机号、订单号、价格等噪声一次性灌入取件列表。
        if (found.isEmpty()) {
            var bare: Result? = null
            for (match in BARE_CODE.findAll(norm)) {
                val raw = match.groupValues[1]
                val code = normalizeCode(raw)
                if (isInvalid(code) || !isBareCodeSafe(code)) continue
                val codePos = match.groups[1]?.range?.first ?: match.range.first
                val candidate = buildResult(code, norm, packageName, BARE_RULE, codePos)
                if (bare == null || candidate.confidence > bare.confidence) bare = candidate
            }
            if (bare != null) found[bare.code] = bare
        }
        return found.values.toList()
    }
}
