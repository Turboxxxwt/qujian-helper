package com.student.qujian.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.student.qujian.MainActivity
import com.student.qujian.R
import com.student.qujian.core.PickupStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * 后台守护前台服务。
 *
 * 目的：国产 ROM（MIUI/EMUI/ColorOS/OriginOS 等）在进程退到后台后会冻结甚至杀死进程，
 * 导致通知监听服务与短信 ContentObserver 停止工作。前台服务持有常驻通知，可显著提升
 * 进程优先级，让「不打开 App 也能实时识别取件码」在多数机型上成立。
 *
 * 常驻通知：
 * - 只显示待取包裹数量，不展示任何具体取件码，避免锁屏/下拉通知栏泄露取件信息
 * - 点击通知直达 App 查看取件码；通知栏按钮可直接关闭后台识别保持功能
 * - 服务本身不解析数据，只负责保活 + 展示状态；解析仍由通知监听/短信监听完成
 */
class GuardService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        // 待取数量变化时实时刷新常驻通知
        scope.launch {
            PickupStore.pickups.collect { updateNotification() }
        }
        // 前台服务起来后，补挂短信监听（若已授权），覆盖「开机后首次进入」场景
        SmsMonitor.start(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        // 仅停止服务自身；通知监听服务由系统管理，取件码数据已在本地持久化
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "取件守护",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "保持后台监听取件通知与短信，并显示待取数量"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(channel)
        }
    }

    /** 待取数量变化时刷新通知（前台服务的通知必须用同一 ID 调用 notify 更新） */
    private fun updateNotification() {
        try {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            nm.notify(NOTIFICATION_ID, buildNotification())
        } catch (_: Exception) {
            // 服务正在停止时忽略
        }
    }

    private fun buildNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            immutableFlag()
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, GuardService::class.java).setAction(ACTION_STOP),
            immutableFlag()
        )

        val count = PickupStore.pickups.value.size
        // 只在通知栏显示待取包裹数量，不展示任何具体取件码或位置，打开 App 才能看到详情
        val title = if (count > 0) "取件助手 · $count 件待取" else "取件助手正在守护"
        val content = if (count > 0) "点击打开取件助手查看" else "未打开应用也能识别取件通知与短信"

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationCompat.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            NotificationCompat.Builder(this)
        }
        return builder
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setContentTitle(title)
            .setContentText(content)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(R.drawable.ic_stat_guard, "关闭守护", stop)
            .build()
    }

    private fun immutableFlag(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            // 通知栏点击「关闭守护」：同步关闭开关并停止服务（通知随之消失）
            PickupStore.setGuardEnabled(false)
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    companion object {
        const val CHANNEL_ID = "qujian_guard"
        const val NOTIFICATION_ID = 2001
        const val ACTION_STOP = "com.student.qujian.action.STOP_GUARD"

        fun start(context: Context) {
            val intent = Intent(context, GuardService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, GuardService::class.java))
        }
    }
}
