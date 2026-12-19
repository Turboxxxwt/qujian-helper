package com.student.qujian

import android.app.Application
import com.student.qujian.core.PendingImportStore
import com.student.qujian.core.PickupStore
import com.student.qujian.core.ShortcutHelper
import com.student.qujian.service.GuardService
import com.student.qujian.service.SmsMonitor

class QujianApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PickupStore.init(this)
        // 后台识别待确认队列：与 PickupStore 同进程，需先初始化
        PendingImportStore.init(this)
        // 若已授权短信权限，启动 ContentObserver 兜底监听（一加15 上广播可能被 ROM 拦截）
        SmsMonitor.start(this)
        // 动态注册桌面快捷方式：静态 shortcuts.xml + 动态注册双通道，
        // 覆盖华为/小米/OPPO/vivo 等所有品牌 ROM 的桌面长按入口。
        ShortcutHelper.register(this)
        // 进程重建（开机/被杀后拉起）时，若用户开了守护则恢复前台服务。
        // 若服务已在运行，startForegroundService 只是重复 onStartCommand，幂等。
        if (PickupStore.guardEnabled.value) {
            runCatching { GuardService.start(this) }
        }
    }
}
