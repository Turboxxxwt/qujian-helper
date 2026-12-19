package com.student.qujian.service

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.student.qujian.MainActivity
import com.student.qujian.R
import com.student.qujian.core.PickupStore
import com.student.qujian.model.displayExpressCompany
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 桌面小组件：显示待取包裹数量与最近三条取件码。
 *
 * 使用标准 AppWidgetProvider + RemoteViews，原生 Android 与
 * ColorOS / EMUI / MIUI / FuntouchOS 等主流 ROM 的桌面均支持添加。
 * 数据不依赖系统定时轮询：PickupStore 在取件码增删、归档时主动调用 refresh()。
 */
class PickupWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        refresh(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = buildViews(context)
        appWidgetIds.forEach { manager.updateAppWidget(it, views) }
    }

    companion object {
        /** 主动刷新桌面上所有本 App 的小组件；没有添加时为空操作 */
        fun refresh(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, PickupWidgetProvider::class.java)
                )
                if (ids.isEmpty()) return
                val views = buildViews(context)
                ids.forEach { manager.updateAppWidget(it, views) }
            } catch (_: Exception) {
                // 桌面组件刷新失败不应影响取件码识别主流程
            }
        }

        private fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_layout)
            val pickups = PickupStore.pickups.value

            views.setTextViewText(R.id.widget_count, pickups.size.toString())
            views.setTextViewText(
                R.id.widget_updated,
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            )

            val lineIds = intArrayOf(R.id.widget_line1, R.id.widget_line2, R.id.widget_line3)
            pickups.take(3).forEachIndexed { i, pickup ->
                val location = listOfNotNull(pickup.spot, pickup.slot)
                    .distinct()
                    .joinToString(" · ")
                val suffix = location.ifBlank { pickup.expressCompany.displayExpressCompany() ?: "" }
                views.setTextViewText(
                    lineIds[i],
                    if (suffix.isBlank()) pickup.code else "${pickup.code} · $suffix"
                )
                views.setViewVisibility(lineIds[i], View.VISIBLE)
            }
            for (i in pickups.size.coerceAtMost(3) until 3) {
                views.setViewVisibility(lineIds[i], View.GONE)
            }
            views.setViewVisibility(
                R.id.widget_empty,
                if (pickups.isEmpty()) View.VISIBLE else View.GONE
            )

            // 点击整张卡片或底部提示打开 App
            val open = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pi = PendingIntent.getActivity(
                context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            views.setOnClickPendingIntent(R.id.widget_hint, pi)
            return views
        }
    }
}
