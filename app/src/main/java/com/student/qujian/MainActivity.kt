package com.student.qujian

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.student.qujian.core.AppLinks
import com.student.qujian.core.PickupStore
import com.student.qujian.core.ShortcutHelper
import com.student.qujian.service.GuardService
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.student.qujian.ui.AboutScreen
import com.student.qujian.ui.AgreementDialog
import com.student.qujian.ui.FeatureIntroScreen
import com.student.qujian.ui.HomeScreen
import com.student.qujian.ui.LegalDoc
import com.student.qujian.ui.LegalScreen
import com.student.qujian.ui.PickupLogScreen
import com.student.qujian.ui.QujianTheme
import com.student.qujian.ui.ReleaseNote
import com.student.qujian.ui.ReleaseNotes
import com.student.qujian.ui.ReleaseNotesScreen
import com.student.qujian.ui.SettingsScreen
import com.student.qujian.ui.SmsLibraryScreen
import com.student.qujian.ui.SourceSettingsScreen
import com.student.qujian.ui.UpdateAnnouncementDialog
import com.student.qujian.ui.SplashScreen
import com.student.qujian.ui.rememberReduceMotion

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // 必须先于 super.onCreate：用定制的启动窗口替代默认白底+白方块图标
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // 桌面长按图标的快捷入口：直接跳转身份码后关闭，不停留在空白主界面
        if (handleShortcut(intent)) {
            finish()
            return
        }

        setContent {
            QujianTheme {
                AppContent()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 国产 ROM（MIUI/EMUI/ColorOS 等）可能在进程回收或桌面重启后清除动态快捷方式，
        // 每次回到前台重新注册一遍（幂等），确保长按桌面图标始终能显示三个入口。
        ShortcutHelper.register(this)
        // Android 13+ 前台服务通知权限：守护开启但缺权限时弹一次授权
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            PickupStore.guardEnabled.value &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }
        // 守护开启但服务被 ROM 杀掉时，回到前台补拉一次（前台服务重复启动幂等）
        if (PickupStore.guardEnabled.value) {
            runCatching { GuardService.start(this) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // App 已在后台时，从桌面快捷方式再次进入
        if (handleShortcut(intent)) finish()
    }

    /** 处理桌面快捷方式 action，返回是否已消费该意图 */
    private fun handleShortcut(intent: Intent?): Boolean {
        // 上报使用，让系统提升这些入口的排序与保活优先级
        ShortcutHelper.reportUsed(this, intent?.action ?: "")
        when (intent?.action) {
            ACTION_SHORTCUT_PDD -> {
                if (!AppLinks.openPdd(this)) {
                    Toast.makeText(this, "未安装拼多多", Toast.LENGTH_SHORT).show()
                }
            }
            ACTION_SHORTCUT_TAOBAO -> {
                if (!AppLinks.openTaobaoCainiao(this)) {
                    Toast.makeText(this, "未安装淘宝", Toast.LENGTH_SHORT).show()
                }
            }
            ACTION_SHORTCUT_SCAN -> {
                when (AppLinks.openWeChatScan(this)) {
                    AppLinks.WeChatScanResult.OPENED_SCAN -> Unit
                    AppLinks.WeChatScanResult.OPENED_WECHAT ->
                        Toast.makeText(this, "请点击微信右上角「+」→ 扫一扫", Toast.LENGTH_LONG).show()
                    AppLinks.WeChatScanResult.NOT_INSTALLED ->
                        Toast.makeText(this, "未安装微信", Toast.LENGTH_SHORT).show()
                }
            }
            else -> return false
        }
        return true
    }

    companion object {
        private const val ACTION_SHORTCUT_PDD = ShortcutHelper.ACTION_PDD
        private const val ACTION_SHORTCUT_TAOBAO = ShortcutHelper.ACTION_TAOBAO
        private const val ACTION_SHORTCUT_SCAN = ShortcutHelper.ACTION_SCAN
    }
}

@Composable
private fun AppContent() {
    var screen by remember { mutableStateOf(Screen.Home) }
    // 短信库可从首页扫描弹层或取件来源页进入，返回时回到进来时的页面
    var smsLibraryFrom by remember { mutableStateOf(Screen.Source) }
    // 关于页进入的声明文档类型
    var legalDoc by remember { mutableStateOf(LegalDoc.OPEN_SOURCE) }
    var showSplash by remember { mutableStateOf(true) }
    var showExitConfirm by remember { mutableStateOf(false) }
    val reduce = rememberReduceMotion()
    val context = LocalContext.current

    // 统一退出：仅结束界面并从「最近任务」列表中移除卡片，解决退出后后台任务仍残留的问题。
    // 注意：绝不能停 GuardService / 关守护开关 / 注销短信监听——那会让「未打开 App 也能识别」失效。
    // 后台守护与识别能力独立于界面存在，退出界面后继续在后台运行。
    val exitApp: () -> Unit = {
        (context as? Activity)?.let { activity ->
            activity.finishAndRemoveTask()
        }
    }

    var pendingUpdate by remember { mutableStateOf<ReleaseNote?>(null) }
    // 首次启动强制同意《用户使用协议》，未同意前 App 不可用
    var agreementAccepted by remember { mutableStateOf(PickupStore.agreementAccepted()) }

    // 开屏结束后判断：版本升级后首次进入弹更新公告（每个版本只弹一次）
    LaunchedEffect(showSplash) {
        if (showSplash) return@LaunchedEffect
        val last = PickupStore.lastSeenVersion()
        val current = BuildConfig.VERSION_CODE
        // 首次安装（last == 0）只记录版本，不弹公告；老用户升级才弹
        val isUpdate = last in 1 until current
        if (last != current) PickupStore.markVersionSeen(current)
        if (isUpdate) {
            pendingUpdate = ReleaseNotes.history.firstOrNull { it.version == BuildConfig.VERSION_NAME }
                ?: ReleaseNotes.history.firstOrNull()
        }
    }

    // 导航方向：由 transitionSpec 在每次切换时写入，供 content 判断页面层级。
    // 前进时新页在上层；返回时当前页（退出页）在上层，才能让底层视差滑入可见。
    var navigatingForward by remember { mutableStateOf(true) }

    Box(Modifier.fillMaxSize()) {
        // 主界面作为底层，开屏淡出后自然露出
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                // iOS 导航转场 + 视差：
                // 前进 — 新页整屏右滑入（上层），旧页向左视差（下层）
                // 返回 — 当前页整屏右滑出（上层），父页从左视差滑入（下层）
                navigatingForward = targetState.ordinal > initialState.ordinal
                val spec = if (reduce) {
                    tween<IntOffset>(durationMillis = 0)
                } else {
                    tween<IntOffset>(durationMillis = 420, easing = FastOutSlowInEasing)
                }
                if (navigatingForward) {
                    (slideInHorizontally(animationSpec = spec) { it }) togetherWith
                        (slideOutHorizontally(animationSpec = spec) { -it / 3 })
                } else {
                    (slideInHorizontally(animationSpec = spec) { -it / 3 }) togetherWith
                        (slideOutHorizontally(animationSpec = spec) { it })
                }
            },
            label = "screen"
        ) { target ->
            // 退出页提到上层：前进时进入页在上、返回时退出页在上，视差才不会互相遮挡
            val isEntering = this.transition.targetState != EnterExitState.PostExit
            val onTop = if (navigatingForward) isEntering else !isEntering
            Box(Modifier.zIndex(if (onTop) 1f else 0f)) {
            when (target) {
                Screen.Home -> HomeScreen(
                    onSettings = { screen = Screen.Settings },
                    onSmsLibrary = { smsLibraryFrom = Screen.Home; screen = Screen.SmsLibrary }
                )
                Screen.Settings -> SettingsScreen(
                    onBack = { screen = Screen.Home },
                    onAbout = { screen = Screen.About },
                    onReleaseNotes = { screen = Screen.ReleaseNotes },
                    onPickupLog = { screen = Screen.PickupLog },
                    onSource = { screen = Screen.Source },
                    onFeatureIntro = { screen = Screen.FeatureIntro }
                )
                Screen.FeatureIntro -> FeatureIntroScreen(onBack = { screen = Screen.Settings })
                Screen.Source -> SourceSettingsScreen(
                    onBack = { screen = Screen.Settings },
                    onSmsLibrary = { smsLibraryFrom = Screen.Source; screen = Screen.SmsLibrary }
                )
                Screen.SmsLibrary -> SmsLibraryScreen(onBack = { screen = smsLibraryFrom })
                Screen.About -> AboutScreen(
                    onBack = { screen = Screen.Settings },
                    onLegal = { doc -> legalDoc = doc; screen = Screen.Legal }
                )
                Screen.Legal -> LegalScreen(doc = legalDoc, onBack = { screen = Screen.About })
                Screen.ReleaseNotes -> ReleaseNotesScreen(onBack = { screen = Screen.Settings })
                Screen.PickupLog -> PickupLogScreen(onBack = { screen = Screen.Settings })
            }
            }
        }

        // 开屏覆盖在最上层：品牌动画结束后淡出，露出主界面
        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(if (reduce) 0 else 220))
        ) {
            SplashScreen(reduce = reduce, onFinished = { showSplash = false })
        }

        // 主界面返回退出确认：iOS 风格居中卡片，提示语随后台识别开关状态变化
        if (showExitConfirm) {
            ExitConfirmDialog(
                guardOn = PickupStore.guardEnabled.value,
                onDismiss = { showExitConfirm = false },
                onExit = exitApp
            )
        }

        // 首次启动强制《用户使用协议》：不同意直接退出，同意后才可使用 App
        if (!agreementAccepted && !showSplash) {
            AgreementDialog(
                onAgree = {
                    PickupStore.markAgreementAccepted()
                    agreementAccepted = true
                },
                onDisagree = exitApp
            )
        }

        // 版本更新公告：协议同意后才弹，避免与协议弹窗叠加
        if (agreementAccepted) {
            pendingUpdate?.let { note ->
                UpdateAnnouncementDialog(
                    note = note,
                    onDismiss = { pendingUpdate = null }
                )
            }
        }

    }

    // 系统返回键：
    // - 正在显示退出确认时，再按一次直接退出（"再返回一次即可退出"）；
    // - 子页面（公告/日志/关于/取件来源）返回设置页；设置页返回主界面；
    // - 主界面返回时弹出确认对话框，不再直接退出。
    BackHandler(enabled = !showSplash) {
        // 未同意协议时按返回键视为「不同意」，直接退出，不能绕过协议进入 App
        if (!agreementAccepted) {
            exitApp()
            return@BackHandler
        }
        if (showExitConfirm) {
            exitApp()
            return@BackHandler
        }
        screen = when (screen) {
            Screen.Home -> {
                showExitConfirm = true
                Screen.Home
            }
            Screen.Settings -> Screen.Home
            Screen.SmsLibrary -> smsLibraryFrom
            Screen.Source, Screen.FeatureIntro, Screen.About, Screen.ReleaseNotes, Screen.PickupLog -> Screen.Settings
            Screen.Legal -> Screen.About
        }
    }
}

/** iOS 风格退出确认卡片 */
@Composable
private fun ExitConfirmDialog(guardOn: Boolean, onDismiss: () -> Unit, onExit: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "退出取件助手？",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (guardOn) "仅关闭界面，后台守护继续识别取件通知"
                else "当前未开启后台识别，退出后将停止识别",
                fontSize = 14.sp,
                color = androidx.compose.ui.graphics.Color(0xFF8E8E93),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = onDismiss) {
                    Text("取消", fontSize = 16.sp, color = androidx.compose.ui.graphics.Color(0xFF8E8E93))
                }
                TextButton(onClick = onExit) {
                    Text("退出", fontSize = 16.sp, color = androidx.compose.ui.graphics.Color(0xFFFF3B30), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private enum class Screen { Home, Settings, FeatureIntro, Source, SmsLibrary, About, Legal, ReleaseNotes, PickupLog }
