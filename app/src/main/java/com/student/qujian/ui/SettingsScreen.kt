package com.student.qujian.ui

import com.student.qujian.ui.BouncyIconButton
import android.Manifest
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.student.qujian.core.GuardHelper
import com.student.qujian.core.NotificationHelper
import com.student.qujian.core.PickupStore
import com.student.qujian.model.ThemeMode
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onAbout: () -> Unit,
    onReleaseNotes: () -> Unit,
    onPickupLog: () -> Unit,
    onSource: () -> Unit,
    onFeatureIntro: () -> Unit,
    onCustomRule: () -> Unit
) {
    val context = LocalContext.current
    val granted = NotificationHelper.isGranted(context)
    val sms by PickupStore.smsEnabled.collectAsState()
    val themeMode by PickupStore.themeMode.collectAsState()
    var showThemePicker by remember { mutableStateOf(false) }

    // 一行概览：把通知读取与短信读取的状态合并展示
    val sourceSummary = when {
        granted && sms -> "已开启"
        granted || sms -> "部分开启"
        else -> "未开启"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp)
                    .padding(top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BouncyIconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "返回",
                        tint = Accent
                    )
                }
                Text(
                    "设置",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // 所有板块从上到下依次排开为一张连续列表：
            // 功能介绍 → 更新公告 → 外观 → 取件来源 → 识别规则 → 取件日志 → 关于APP
            IosCard {
                IosRow(
                    title = "功能介绍",
                    leading = { IosLeadingIcon(Icons.Outlined.Lightbulb) },
                    trailing = { IosChevron() },
                    onClick = onFeatureIntro
                )
                IosDivider()
                IosRow(
                    title = "更新公告",
                    leading = { IosLeadingIcon(Icons.Outlined.Campaign) },
                    trailing = { IosChevron() },
                    onClick = onReleaseNotes
                )
                IosDivider()
                IosRow(
                    title = "外观",
                    leading = { IosLeadingIcon(Icons.Outlined.Palette) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(themeMode.label, fontSize = 14.sp, color = Subtle)
                            Spacer(Modifier.width(6.dp))
                            IosChevron()
                        }
                    },
                    onClick = { showThemePicker = true }
                )
                IosDivider()
                IosRow(
                    title = "取件来源",
                    leading = { IosLeadingIcon(Icons.Outlined.RssFeed) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(sourceSummary, fontSize = 14.sp, color = Subtle)
                            Spacer(Modifier.width(6.dp))
                            IosChevron()
                        }
                    },
                    onClick = onSource
                )
                IosDivider()
                IosRow(
                    title = "识别规则",
                    leading = { IosLeadingIcon(Icons.AutoMirrored.Outlined.Rule) },
                    trailing = { IosChevron() },
                    onClick = onCustomRule
                )
                IosDivider()
                IosRow(
                    title = "取件日志",
                    leading = { IosLeadingIcon(Icons.Outlined.History) },
                    trailing = { IosChevron() },
                    onClick = onPickupLog
                )
                IosDivider()
                IosRow(
                    title = "关于APP",
                    leading = { IosLeadingIcon(Icons.Outlined.Info) },
                    trailing = { IosChevron() },
                    onClick = onAbout
                )
            }

            Spacer(Modifier.height(40.dp))
        }
    }

    if (showThemePicker) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showThemePicker = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    "外观模式",
                    fontSize = 13.sp,
                    color = Subtle,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                ThemeMode.entries.forEach { mode ->
                    IosRow(
                        title = mode.label,
                        titleColor = Accent,
                        trailing = {
                            if (mode == themeMode) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = Accent,
                                    modifier = Modifier.size(22.dp))
                            }
                        },
                        onClick = {
                            PickupStore.setThemeMode(mode)
                            showThemePicker = false
                        },
                        minHeight = 52.dp
                    )
                }
            }
        }
    }

}

/**
 * 取件来源二级页：把原先设置页里的「通知读取」与「短信读取」移到此处集中管理。
 * 两者机制不同——通知读取走系统通知使用权授权，短信读取走运行时权限 + App 内开关，
 * 因此合并入口而非合并成单个开关，避免无法真正统一控制。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val granted = NotificationHelper.isGranted(context)
    val sms by PickupStore.smsEnabled.collectAsState()
    val guard by PickupStore.guardEnabled.collectAsState()
    // 电池优化白名单状态需在回到页面时重新读取（用户可能刚从设置页返回）
    var batteryIgnored by remember { mutableStateOf(GuardHelper.isIgnoringBatteryOptimizations(context)) }
    // 从系统设置返回后刷新白名单状态
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(600)
            batteryIgnored = GuardHelper.isIgnoringBatteryOptimizations(context)
        }
    }

    val smsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        // 两个权限任一授予即可：RECEIVE_SMS 走广播，READ_SMS 走 ContentObserver 兜底
        val ok = result[Manifest.permission.RECEIVE_SMS] == true ||
            result[Manifest.permission.READ_SMS] == true
        PickupStore.setSmsEnabled(ok)
        if (ok) {
            com.student.qujian.service.SmsMonitor.start(context)
            // 授权成功后立即读取最近短信，不用等下一次进入 App
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                com.student.qujian.service.SmsMonitor.scanRecent(context)
            }
        }
    }

    // 开启守护前先申请通知权限（Android 13+），否则常驻通知不显示
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        GuardHelper.enable(context)
        Toast.makeText(context, "已开启后台守护", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp)
                    .padding(top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BouncyIconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "返回",
                        tint = Accent
                    )
                }
                Text(
                    "取件来源",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            IosCard {
                IosRow(
                    title = "通知读取",
                    leading = { IosLeadingIcon(Icons.Outlined.Notifications) },
                    trailing = { IosSwitch(granted, null) },
                    onClick = { NotificationHelper.openSettings(context) }
                )
                IosDivider()
                IosRow(
                    title = "短信读取",
                    leading = { IosLeadingIcon(Icons.Outlined.Sms) },
                    trailing = { IosSwitch(sms, null) },
                    onClick = {
                        if (sms) PickupStore.setSmsEnabled(false)
                        else smsLauncher.launch(
                            arrayOf(
                                Manifest.permission.RECEIVE_SMS,
                                Manifest.permission.READ_SMS
                            )
                        )
                    }
                )
            }

            Spacer(Modifier.height(24.dp))
            IosSectionHeader("后台实时守护")
            IosCard {
                IosRow(
                    title = "后台识别保持功能",
                    leading = { IosLeadingIcon(Icons.Outlined.Shield) },
                    trailing = { IosSwitch(guard, null) },
                    onClick = {
                        if (guard) {
                            GuardHelper.disable(context)
                            Toast.makeText(context, "已关闭后台守护", Toast.LENGTH_SHORT).show()
                        } else if (android.os.Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(
                                context, Manifest.permission.POST_NOTIFICATIONS
                            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            GuardHelper.enable(context)
                            Toast.makeText(context, "已开启后台守护", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                IosDivider()
                IosRow(
                    title = "电池优化白名单",
                    leading = { IosLeadingIcon(Icons.Outlined.BatterySaver) },
                    trailing = { IosSwitch(batteryIgnored, null) },
                    onClick = { GuardHelper.requestIgnoreBatteryOptimizations(context) }
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "开启守护后，App 会在通知栏显示常驻提示，只显示待取包裹数量、不显示具体取件码，点击可直达取件助手，也可在通知栏直接关闭守护。为确保锁屏后仍能监听，建议同时加入电池优化白名单。",
                fontSize = 13.sp,
                color = Subtle,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(Modifier.height(24.dp))
            Text(
                "两项均开启时，取件码可通过通知与短信两种途径自动识别。首页「扫描短信」可按需补扫最近 1/3/7 天或指定日期之前的历史短信。",
                fontSize = 13.sp,
                color = Subtle,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(Modifier.height(40.dp))
        }
    }
}
