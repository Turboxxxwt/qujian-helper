package com.student.qujian.core

import android.content.Context
import android.content.SharedPreferences
import com.student.qujian.model.ImportSource
import com.student.qujian.model.PendingPickup
import com.student.qujian.model.Platform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * 后台识别待确认队列。
 *
 * 通知监听 / 短信广播 / 短信 ContentObserver 识别到取件码后不直接入库，
 * 而是先存入本队列（持久化到 SharedPreferences，跨进程/重启保留）。
 * 用户进入 App 后逐条勾选确认，才真正转入 PickupStore，避免误识别的取件码
 * 被静默写入待取列表。
 *
 * 用户主动触发的导入（图片识别 / 手动扫描短信 / 手动输入 / 智能导入）不经过这里，
 * 仍按原有逻辑直接入库或已有弹窗确认。
 */
object PendingImportStore {

    private val json = Json { ignoreUnknownKeys = true }
    private const val KEY_PENDING = "pending_imports"
    private lateinit var prefs: SharedPreferences

    private val _pending = MutableStateFlow<List<PendingPickup>>(emptyList())
    val pending: StateFlow<List<PendingPickup>> = _pending.asStateFlow()

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences("qujian", Context.MODE_PRIVATE)
        prefs.getString(KEY_PENDING, null)?.let { raw ->
            runCatching {
                _pending.value = json.decodeFromString<List<PendingPickup>>(raw)
            }
        }
    }

    private fun persist() {
        prefs.edit().putString(KEY_PENDING, json.encodeToString(_pending.value)).apply()
    }

    /**
     * 后台识别到取件码 → 暂存待确认。返回是否新增。
     * 去重：已在待取列表 / 取件日志 / 待确认队列中的同码都不再入队。
     */
    fun enqueue(result: CodeParser.Result, rawText: String, source: ImportSource): Boolean {
        if (result.code.isBlank()) return false
        val code = result.code
        if (PickupStore.pickups.value.any { it.code == code }) return false
        if (PickupStore.logs.value.any { it.code == code }) return false
        if (_pending.value.any { it.code == code }) return false

        val item = PendingPickup(
            id = UUID.randomUUID().toString(),
            code = code,
            platform = result.platform ?: Platform.OTHER,
            station = result.station,
            cabinet = result.cabinet,
            area = result.area,
            spot = result.spot,
            slot = result.slot,
            rawText = rawText,
            detectedAt = System.currentTimeMillis(),
            isIdentityCode = result.isIdentityCode,
            expressCompany = result.expressCompany,
            trackingNumber = result.trackingNumber,
            source = source
        )
        _pending.value = listOf(item) + _pending.value
        persist()
        return true
    }

    /** 用户在弹窗中勾选确认：把选中的待确认项转入正式待取列表 */
    fun confirm(ids: Set<String>): Int {
        val chosen = _pending.value.filter { it.id in ids }
        var added = 0
        for (p in chosen) {
            val result = CodeParser.Result(
                code = p.code,
                station = p.station,
                cabinet = p.cabinet,
                area = p.area,
                spot = p.spot,
                slot = p.slot,
                platform = p.platform,
                isIdentityCode = p.isIdentityCode,
                confidence = 100,
                expressCompany = p.expressCompany,
                trackingNumber = p.trackingNumber
            )
            if (PickupStore.add(result, p.rawText, p.source)) added++
        }
        _pending.value = _pending.value.filterNot { it.id in ids }
        persist()
        return added
    }

    /** 忽略（移除）指定待确认项 */
    fun dismiss(ids: Set<String>) {
        if (ids.isEmpty()) return
        _pending.value = _pending.value.filterNot { it.id in ids }
        persist()
    }

    /** 全部忽略 */
    fun dismissAll() = dismiss(_pending.value.map { it.id }.toSet())

    /** 某取件码是否已暂存待确认（供主动扫描去重） */
    fun containsCode(code: String): Boolean = _pending.value.any { it.code == code }
}
