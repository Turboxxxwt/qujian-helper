package com.student.qujian.core

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.student.qujian.service.PickupNotificationListener

object NotificationHelper {

    /**
     * 检查用户是否已在系统设置中授予通知读取权限。
     * 用 Support 库的 NotificationManagerCompat 交叉验证，并兼容不同 ROM 对组件名
     * 大小写/空格/顺序的差异，避免设置里已开启却被误判为未开启。
     */
    fun isGranted(context: Context): Boolean {
        val targetComponent = ComponentName(context, PickupNotificationListener::class.java)

        // 1) 官方 Support API：已启用的监听器包名集合（按包名比对，绕过组件名格式差异）
        try {
            val enabledPackages = androidx.core.app.NotificationManagerCompat
                .getEnabledListenerPackages(context)
            if (enabledPackages.any { it == context.packageName }) return true
        } catch (_: Exception) {
            // 极少数机型抛异常，回退到 Secure 查询
        }

        // 2) 回退：读 Secure 设置项，规范化后比对（去空格、忽略大小写）
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        // 兼容整串组件名，也兼容只写包名的 ROM
        val targetFlat = targetComponent.flattenToString().trim().lowercase()
        val targetPkg = context.packageName.trim().lowercase()
        return flat.split(":").any { entry ->
            val e = entry.trim().lowercase()
            e == targetFlat || e.startsWith("$targetPkg/") || e == targetPkg
        }
    }

    /** 跳转到系统「通知使用权」设置页 */
    fun openSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
