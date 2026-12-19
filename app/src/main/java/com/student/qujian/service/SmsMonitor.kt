package com.student.qujian.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.student.qujian.core.CodeParser
import com.student.qujian.core.PendingImportStore
import com.student.qujian.core.PickupStore
import com.student.qujian.model.ImportSource

/**
 * 短信监听兜底：通过 ContentObserver 监听系统短信数据库变化。
 *
 * 为什么需要它：一加 15（ColorOS / Android 16）等定制系统会拦截或延迟第三方
 * 静态广播，仅靠 SMS_RECEIVED 广播会漏收。ContentObserver 直接观察短信库，
 * 只要 App 进程在（或广播唤醒进程后）就能补上漏掉的取件码短信。
 *
 * 双通道（广播 + 本监控器）都汇入 PickupStore.add，其 5 分钟同码去重保证不会重复。
 */
object SmsMonitor {
    private var observer: ContentObserver? = null
    private var lastSmsTime = 0L

    fun start(context: Context) {
        if (observer != null) return
        val app = context.applicationContext
        if (!hasReadSms(app)) return

        // 只处理注册之后到达的新短信，不翻历史
        lastSmsTime = System.currentTimeMillis()
        observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = scanLatest(app)
        }
        try {
            app.contentResolver.registerContentObserver(
                Telephony.Sms.CONTENT_URI, true, observer!!
            )
        } catch (_: Exception) {
            observer = null
        }
    }

    /** 停止监听：退出应用时注销 ContentObserver，避免进程继续驻留后台 */
    fun stop(context: Context) {
        observer?.let {
            runCatching { context.applicationContext.contentResolver.unregisterContentObserver(it) }
        }
        observer = null
    }

    private fun hasReadSms(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
            PackageManager.PERMISSION_GRANTED

    private fun existingCodes(): MutableSet<String> =
        (PickupStore.pickups.value.map { it.code } +
            PickupStore.logs.value.map { it.code } +
            PendingImportStore.pending.value.map { it.code }).toMutableSet()

    /**
     * 主动读取最近 N 天的短信并解析取件码。
     * 用已存在的取件码集合去重，避免每次启动都把同一批历史短信重复加入。
     * @param days 扫描最近多少天（1 / 3 / 7），默认 3 天
     * @return 本次新增条数
     */
    fun scanRecent(context: Context, days: Int = 3): Int {
        val codes = existingCodes()
        val since = System.currentTimeMillis() - days.coerceAtLeast(1) * 24 * 60 * 60 * 1000L
        var added = 0
        if (hasReadSms(context)) {
            val selection =
                "${Telephony.Sms.DATE} >= ? AND ${Telephony.Sms.TYPE} = ${Telephony.Sms.MESSAGE_TYPE_INBOX}"
            added += scanSystem(context, selection, arrayOf(since.toString()), codes)
        }
        return added
    }

    /**
     * 主动读取指定截止时间【之前】的短信并解析取件码。
     *
     * 与 scanRecent（最近 N 天）互补：scanRecent 只能扫描最近的短信，
     * 本方法可扫描某个历史日期之前的所有短信，用于补扫被 ROM 拦截、
     * 或用户想一次性导入更早的取件短信。
     *
     * @param beforeMillis 截止时间戳（毫秒），只扫描 DATE < beforeMillis 的短信。
     *                     传入所选日期次日 00:00 即可覆盖该日期及更早的全部短信。
     * @return 本次新增条数
     */
    fun scanBefore(context: Context, beforeMillis: Long): Int {
        val codes = existingCodes()
        var added = 0
        if (hasReadSms(context)) {
            val selection =
                "${Telephony.Sms.DATE} < ? AND ${Telephony.Sms.TYPE} = ${Telephony.Sms.MESSAGE_TYPE_INBOX}"
            added += scanSystem(context, selection, arrayOf(beforeMillis.toString()), codes)
        }
        return added
    }

    /** 查询系统短信并解析；无权限或无结果时安全返回 0 */
    private fun scanSystem(
        context: Context,
        selection: String,
        args: Array<String>,
        codes: MutableSet<String>
    ): Int {
        val app = context.applicationContext
        val cursor = try {
            app.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                arrayOf(Telephony.Sms.DATE, Telephony.Sms.BODY),
                selection,
                args,
                "${Telephony.Sms.DATE} DESC"
            )
        } catch (_: Exception) {
            null
        } ?: return 0

        var added = 0
        var latest = lastSmsTime
        cursor.use { c ->
            val dateIdx = c.getColumnIndex(Telephony.Sms.DATE)
            val bodyIdx = c.getColumnIndex(Telephony.Sms.BODY)
            while (c.moveToNext()) {
                val date = if (dateIdx >= 0) c.getLong(dateIdx) else continue
                if (date > latest) latest = date
                val body = if (bodyIdx >= 0) c.getString(bodyIdx).orEmpty() else continue
                val result = CodeParser.parse(body) ?: continue
                if (result.code in codes) continue
                if (PickupStore.add(result, body, ImportSource.SMS)) {
                    added++
                    codes.add(result.code)
                }
            }
        }
        if (latest > lastSmsTime) lastSmsTime = latest
        return added
    }

    private fun scanLatest(context: Context) {
        if (!PickupStore.smsEnabled.value || !hasReadSms(context)) return
        val selection = "${Telephony.Sms.DATE} > ? AND ${Telephony.Sms.TYPE} = ${Telephony.Sms.MESSAGE_TYPE_INBOX}"
        val cursor = try {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                arrayOf(Telephony.Sms.DATE, Telephony.Sms.BODY),
                selection,
                arrayOf(lastSmsTime.toString()),
                "${Telephony.Sms.DATE} DESC"
            )
        } catch (_: Exception) {
            null
        } ?: return

        cursor.use { c ->
            val dateIdx = c.getColumnIndex(Telephony.Sms.DATE)
            val bodyIdx = c.getColumnIndex(Telephony.Sms.BODY)
            while (c.moveToNext()) {
                val date = if (dateIdx >= 0) c.getLong(dateIdx) else continue
                if (date > lastSmsTime) lastSmsTime = date
                val body = if (bodyIdx >= 0) c.getString(bodyIdx).orEmpty() else continue
                val result = CodeParser.parse(body) ?: continue
                // 后台识别不直接入库，先暂存待确认，进 App 后由用户勾选导入
                PendingImportStore.enqueue(result, body, ImportSource.SMS)
            }
        }
    }
}
