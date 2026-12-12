package com.student.qujian.core

import android.content.Context
import android.content.SharedPreferences
import com.student.qujian.model.CustomRule
import com.student.qujian.model.Pickup
import com.student.qujian.model.PickupLog
import com.student.qujian.model.Platform
import com.student.qujian.model.ThemeMode
import com.student.qujian.service.PickupWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * 本地仓库：所有数据只存在用户手机上，不联网、不上传。
 * 用 StateFlow 驱动 UI，无需数据库，保持足够简单。
 */
object PickupStore {

    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var prefs: SharedPreferences
    /** 应用上下文：桌面组件数据刷新需要（在 init 中注入） */
    private var appContext: Context? = null

    private val _pickups = MutableStateFlow<List<Pickup>>(emptyList())
    val pickups: StateFlow<List<Pickup>> = _pickups.asStateFlow()

    /** 取件日志：已完成取件的历史记录，按完成时间倒序 */
    private val _logs = MutableStateFlow<List<PickupLog>>(emptyList())
    val logs: StateFlow<List<PickupLog>> = _logs.asStateFlow()

    private val _smsEnabled = MutableStateFlow(false)
    val smsEnabled: StateFlow<Boolean> = _smsEnabled.asStateFlow()

    /** 后台守护：前台服务保活，让 App 未打开时也能监听通知与短信 */
    private val _guardEnabled = MutableStateFlow(false)
    val guardEnabled: StateFlow<Boolean> = _guardEnabled.asStateFlow()

    /** 外观模式：跟随系统 / 浅色 / 深色 */
    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    /** 用户自定义识别规则：优先于内置规则，解决各家驿站文案模板差异 */
    private val _customRules = MutableStateFlow<List<CustomRule>>(emptyList())
    val customRules: StateFlow<List<CustomRule>> = _customRules.asStateFlow()

    fun init(context: Context) {
        appContext = context.applicationContext
        prefs = context.applicationContext.getSharedPreferences("qujian", Context.MODE_PRIVATE)

        prefs.getString("pickups", null)?.let { raw ->
            runCatching {
                _pickups.value = json.decodeFromString<List<Pickup>>(raw)
            }
        }
        prefs.getString("pickup_logs", null)?.let { raw ->
            runCatching {
                _logs.value = json.decodeFromString<List<PickupLog>>(raw)
            }
        }
        _smsEnabled.value = prefs.getBoolean("sms_enabled", false)
        _guardEnabled.value = prefs.getBoolean("guard_enabled", false)
        prefs.getString("theme_mode", null)?.let { name ->
            runCatching { _themeMode.value = ThemeMode.valueOf(name) }
        }
        prefs.getString("custom_rules", null)?.let { raw ->
            runCatching {
                _customRules.value = json.decodeFromString<List<CustomRule>>(raw)
            }
        }
        // 把已保存的用户规则推送给解析器（后台服务也会用到）
        CodeParser.setCustomRules(_customRules.value)
        // 进程重建/开机后按当前待取数据刷新桌面组件
        refreshWidget()
    }

    // ===== 自定义识别规则 =====

    fun addCustomRule(name: String, pattern: String, example: String) {
        val rule = CustomRule(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "自定义规则" },
            pattern = pattern.trim(),
            example = example.trim()
        )
        _customRules.value = listOf(rule) + _customRules.value
        persistCustomRules()
    }

    fun updateCustomRule(rule: CustomRule) {
        _customRules.value = _customRules.value.map { if (it.id == rule.id) rule else it }
        persistCustomRules()
    }

    fun removeCustomRule(id: String) {
        _customRules.value = _customRules.value.filterNot { it.id == id }
        persistCustomRules()
    }

    fun setCustomRuleEnabled(id: String, enabled: Boolean) {
        _customRules.value = _customRules.value.map {
            if (it.id == id) it.copy(enabled = enabled) else it
        }
        persistCustomRules()
    }

    private fun persistCustomRules() {
        prefs.edit().putString("custom_rules", json.encodeToString(_customRules.value)).apply()
        CodeParser.setCustomRules(_customRules.value)
    }

    /** 数据变化后主动刷新桌面组件（无桌面组件时为空操作） */
    private fun refreshWidget() {
        appContext?.let { ctx ->
            runCatching { com.student.qujian.service.PickupWidgetProvider.refresh(ctx) }
        }
    }

    /** 上次已展示过公告的版本号；0 表示首次安装 */
    fun lastSeenVersion(): Int = prefs.getInt("last_seen_version", 0)

    fun markVersionSeen(versionCode: Int) {
        prefs.edit().putInt("last_seen_version", versionCode).apply()
    }

    /** 用户是否已同意《用户使用协议》；未同意时应用不可使用 */
    fun agreementAccepted(): Boolean = prefs.getBoolean("agreement_accepted", false)

    fun markAgreementAccepted() {
        prefs.edit().putBoolean("agreement_accepted", true).apply()
    }

    /**
     * 新增一条取件码。5 分钟内同平台同码视为重复，避免通知更新导致刷屏。
     */
    fun add(result: CodeParser.Result, rawText: String): Boolean {
        val now = System.currentTimeMillis()
        val duplicate = _pickups.value.any { existing ->
            existing.code == result.code &&
                existing.platform == (result.platform ?: Platform.OTHER) &&
                now - existing.timestamp < 5 * 60 * 1000L
        }
        if (duplicate) return false

        val item = Pickup(
            id = UUID.randomUUID().toString(),
            code = result.code,
            platform = result.platform ?: Platform.OTHER,
            station = result.station,
            cabinet = result.cabinet,
            area = result.area,
            spot = result.spot,
            slot = result.slot,
            rawText = rawText,
            timestamp = now,
            isIdentityCode = result.isIdentityCode,
            wasPickedBefore = hasPickedBefore(result.code),
            expressCompany = result.expressCompany,
            trackingNumber = result.trackingNumber
        )
        _pickups.value = listOf(item) + _pickups.value
        persist()
        return true
    }

    /** 日志中是否存在相同取件码（历史已取过） */
    fun hasPickedBefore(code: String): Boolean =
        _logs.value.any { it.code == code }

    /**
     * 将一条取件码归档为日志（用户完成取件时调用）。
     * @return 归档后的日志，若日志中已存在相同码且较近，则不重复归档，返回 null
     */
    fun archive(item: Pickup): PickupLog? {
        // 同一取件码短期内只记一条日志，避免重复完成造成刷屏
        if (_logs.value.any {
                it.code == item.code && System.currentTimeMillis() - it.pickedAt < 60 * 60 * 1000L
            }) return null
        val log = PickupLog(
            id = UUID.randomUUID().toString(),
            code = item.code,
            platform = item.platform,
            station = item.station,
            area = item.area,
            spot = item.spot,
            slot = item.slot,
            rawText = item.rawText,
            pickedAt = System.currentTimeMillis(),
            receivedAt = item.timestamp,
            expressCompany = item.expressCompany,
            trackingNumber = item.trackingNumber
        )
        _logs.value = listOf(log) + _logs.value
        persistLogs()
        return log
    }

    /** 撤销归档：删除指定日志 */
    fun removeLog(logId: String) {
        _logs.value = _logs.value.filterNot { it.id == logId }
        persistLogs()
    }

    fun clearLogs() {
        _logs.value = emptyList()
        persistLogs()
    }

    private fun persistLogs() {
        prefs.edit().putString("pickup_logs", json.encodeToString(_logs.value)).apply()
        refreshWidget()
    }

    /** 手动添加（无解析结果时） */
    fun addManual(code: String, platform: Platform, station: String?, identity: Boolean = false) {
        val item = Pickup(
            id = UUID.randomUUID().toString(),
            code = code.trim(),
            platform = platform,
            station = station?.trim()?.takeIf { it.isNotEmpty() },
            rawText = "手动添加",
            timestamp = System.currentTimeMillis(),
            isIdentityCode = identity
        )
        _pickups.value = listOf(item) + _pickups.value
        persist()
    }

    fun remove(id: String) {
        _pickups.value = _pickups.value.filterNot { it.id == id }
        persist()
    }

    /** 撤销删除：把原记录按原时间放回 */
    fun restore(item: Pickup) {
        if (item.id in _pickups.value.map { it.id }) return
        _pickups.value = (listOf(item) + _pickups.value).sortedByDescending { it.timestamp }
        persist()
    }

    fun markRead(id: String) {
        _pickups.value = _pickups.value.map { if (it.id == id) it.copy(isRead = true) else it }
        persist()
    }

    fun clear() {
        _pickups.value = emptyList()
        persist()
    }

    fun setSmsEnabled(enabled: Boolean) {
        _smsEnabled.value = enabled
        prefs.edit().putBoolean("sms_enabled", enabled).apply()
    }

    fun setGuardEnabled(enabled: Boolean) {
        _guardEnabled.value = enabled
        prefs.edit().putBoolean("guard_enabled", enabled).apply()
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    private fun persist() {
        prefs.edit().putString("pickups", json.encodeToString(_pickups.value)).apply()
        refreshWidget()
    }
}
