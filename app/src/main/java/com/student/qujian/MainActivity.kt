package com.student.qujian

import com.student.qujian.ui.BouncyTextButton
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
import com.student.qujian.core.PendingImportStore
import com.student.qujian.core.PickupStore
import com.student.qujian.core.ShortcutHelper
import com.student.qujian.core.SmartImportHelper
import com.student.qujian.model.ImportSource
import com.student.qujian.service.GuardService
import com.student.qujian.service.PickupWidgetProvider
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.student.qujian.ui.AboutScreen
import com.student.qujian.ui.AgreementDialog
import com.student.qujian.ui.CustomRuleScreen
import com.student.qujian.ui.FeatureIntroScreen
import com.student.qujian.ui.HomeScreen
import com.student.qujian.ui.LegalDoc
import com.student.qujian.ui.LegalScreen
import com.student.qujian.ui.PendingImportDialog
import com.student.qujian.ui.PickupLogScreen
import com.student.qujian.ui.QujianTheme
import com.student.qujian.ui.ReleaseNote
import com.student.qujian.ui.ReleaseNotes
import com.student.qujian.ui.ReleaseNotesScreen
import com.student.qujian.ui.SettingsScreen
import com.student.qujian.ui.SmartImportDialog
import com.student.qujian.ui.SourceSettingsScreen
import com.student.qujian.ui.UpdateAnnouncementDialog
import com.student.qujian.ui.SplashScreen
import com.student.qujian.ui.Motion
import com.student.qujian.ui.rememberReduceMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
        // 回到前台同步一次桌面组件（后台可能新增了取件码）
        PickupWidgetProvider.refresh(this)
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
    // 关于页进入的声明文档类型
    var legalDoc by remember { mutableStateOf(LegalDoc.OPEN_SOURCE) }
    var showSplash by remember { mutableStateOf(true) }
    var showExitConfirm by remember { mutableStateOf(false) }
    val reduce = rememberReduceMotion()
    val context = LocalContext.current

    // 导航方向只在「点击事件/返回键」回调里写入，组合期只读，避免在 transitionSpec/composition
    // 里写 state 造成竞争与 zIndex 抖动。ordinal 越大层级越深，前进=true，后退=false。
    var navigatingForward by remember { mutableStateOf(true) }
    val navigateTo: (Screen) -> Unit = { next ->
        navigatingForward = next.ordinal > screen.ordinal
        screen = next
    }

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

    // 后台识别（通知/短信）暂存的待确认取件码
    val pendingPickups by PendingImportStore.pending.collectAsState()

    // ===== 进入 App 智能导入：剪贴板 + 最近一张图片，识别到取件码时让用户确认 =====
    var smartCandidates by remember { mutableStateOf<List<SmartImportHelper.Candidate>>(emptyList()) }
    // 每次回到前台自增，作为「进入 App」的检查触发信号
    var resumeTick by remember { mutableIntStateOf(0) }
    // 图片权限申请结果回调后自增，避免回调持有过期的状态
    var permissionTick by remember { mutableIntStateOf(0) }
    // 图片权限只主动询问一次；用户拒绝后只用剪贴板，不再反复弹权限框
    var imagePermissionAsked by remember { mutableStateOf(false) }
    // 已检查过的触发标识，防止重组/配置变化导致重复识别
    var lastSmartInspectKey by remember { mutableStateOf("") }

    val requestImagePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permissionTick++ }

    val smartLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(smartLifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        smartLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { smartLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 等开屏、协议、更新公告都处理完再检查，避免多个弹窗叠加；
    // 无图片权限时先申请一次，回调后再继续（拒绝则退化为只读剪贴板）。
    LaunchedEffect(resumeTick, permissionTick, showSplash, agreementAccepted, pendingUpdate) {
        if (showSplash || !agreementAccepted || pendingUpdate != null) return@LaunchedEffect
        val key = "$resumeTick-$permissionTick"
        if (lastSmartInspectKey == key) return@LaunchedEffect
        if (!SmartImportHelper.hasImagePermission(context) && !imagePermissionAsked) {
            imagePermissionAsked = true
            requestImagePermission.launch(SmartImportHelper.imagePermission())
            return@LaunchedEffect
        }
        lastSmartInspectKey = key
        val found = withContext(Dispatchers.IO) { SmartImportHelper.inspect(context) }
        if (found.isNotEmpty() && !SmartImportHelper.isSeen(context, SmartImportHelper.fingerprint(found))) {
            smartCandidates = found
        }
    }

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

    Box(Modifier.fillMaxSize()) {
        // 主界面作为底层，开屏淡出后自然露出
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                // 覆盖式水平转场 + 物理弹簧 + 轻微缩放淡入（iOS 导航的顺滑实现）：
                // 前进 — 新页整屏从右滑入并轻微放大浮现，盖住旧页；旧页静止保持可见。
                // 返回 — 当前页整屏右滑出并轻微缩小淡出，露出下方始终静止的父页。
                // 用弹簧替代固定时长，跟随刷新率物理趋近，起停更自然无顿挫；
                // 对侧位移为 0、无缩放淡出，避免中间态两页各露一半、出现竖直分界的撕裂感。
                val forward = navigatingForward
                val spec = Motion.page<IntOffset>(reduce)
                val scaleSpec = Motion.page<Float>(reduce)
                val fadeSpec = if (reduce) tween<Float>(0) else tween<Float>(180)
                if (forward) {
                    (slideInHorizontally(animationSpec = spec) { it } +
                        scaleIn(initialScale = 0.97f, animationSpec = scaleSpec) +
                        fadeIn(animationSpec = fadeSpec)) togetherWith
                        (slideOutHorizontally(animationSpec = spec) { 0 })
                } else {
                    (slideInHorizontally(animationSpec = spec) { 0 }) togetherWith
                        (slideOutHorizontally(animationSpec = spec) { it } +
                            scaleOut(targetScale = 0.97f, animationSpec = scaleSpec) +
                            fadeOut(animationSpec = fadeSpec))
                }
            },
            label = "screen"
        ) { target ->
            // 层级由导航时写入的方向 state 决定（组合期只读），避免 zIndex 抖动。
            // 前进时进入页在上盖住旧页；返回时退出页在上滑走、露出静止的父页。
            val forward = navigatingForward
            val isEntering = transition.targetState != EnterExitState.PostExit
            val onTop = if (forward) isEntering else !isEntering
            Box(Modifier.zIndex(if (onTop) 1f else 0f)) {
                when (target) {
                    Screen.Home -> HomeScreen(
                        onSettings = { navigateTo(Screen.Settings) }
                    )
                    Screen.Settings -> SettingsScreen(
                        onBack = { navigateTo(Screen.Home) },
                        onAbout = { navigateTo(Screen.About) },
                        onReleaseNotes = { navigateTo(Screen.ReleaseNotes) },
                        onPickupLog = { navigateTo(Screen.PickupLog) },
                        onSource = { navigateTo(Screen.Source) },
                        onFeatureIntro = { navigateTo(Screen.FeatureIntro) },
                        onCustomRule = { navigateTo(Screen.CustomRule) }
                    )
                    Screen.FeatureIntro -> FeatureIntroScreen(onBack = { navigateTo(Screen.Settings) })
                    Screen.CustomRule -> CustomRuleScreen(onBack = { navigateTo(Screen.Settings) })
                    Screen.Source -> SourceSettingsScreen(
                        onBack = { navigateTo(Screen.Settings) }
                    )
                    Screen.About -> AboutScreen(
                        onBack = { navigateTo(Screen.Settings) },
                        onLegal = { doc -> legalDoc = doc; navigateTo(Screen.Legal) }
                    )
                    Screen.Legal -> LegalScreen(doc = legalDoc, onBack = { navigateTo(Screen.About) })
                    Screen.ReleaseNotes -> ReleaseNotesScreen(onBack = { navigateTo(Screen.Settings) })
                    Screen.PickupLog -> PickupLogScreen(onBack = { navigateTo(Screen.Settings) })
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

        // 智能导入确认：与协议/公告互斥，同一批内容处理过后不再提示
        if (agreementAccepted && pendingUpdate == null && smartCandidates.isNotEmpty()) {
            val candidates = smartCandidates
            val fp = SmartImportHelper.fingerprint(candidates)
            SmartImportDialog(
                candidates = candidates,
                onDismiss = {
                    SmartImportHelper.markSeen(context, fp)
                    smartCandidates = emptyList()
                },
                onImport = { chosen ->
                    var added = 0
                    chosen.forEach { c ->
                        val src = when (c.source) {
                            SmartImportHelper.Source.CLIPBOARD -> ImportSource.CLIPBOARD
                            SmartImportHelper.Source.RECENT_IMAGE -> ImportSource.RECENT_IMAGE
                        }
                        if (PickupStore.add(c.result, c.rawText, src)) added++
                    }
                    SmartImportHelper.markSeen(context, fp)
                    smartCandidates = emptyList()
                    Toast.makeText(context, "已导入 $added 条取件码", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // 后台待确认导入：与协议/公告/智能导入互斥，智能导入处理完后才弹
        if (agreementAccepted && pendingUpdate == null && smartCandidates.isEmpty() &&
            pendingPickups.isNotEmpty()
        ) {
            PendingImportDialog(
                items = pendingPickups,
                onDismiss = { PendingImportStore.dismissAll() },
                onImport = { ids ->
                    val added = PendingImportStore.confirm(ids)
                    Toast.makeText(context, "已导入 $added 条取件码", Toast.LENGTH_SHORT).show()
                }
            )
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
        if (smartCandidates.isNotEmpty()) {
            SmartImportHelper.markSeen(context, SmartImportHelper.fingerprint(smartCandidates))
            smartCandidates = emptyList()
            return@BackHandler
        }
        if (showExitConfirm) {
            exitApp()
            return@BackHandler
        }
        val next = when (screen) {
            Screen.Home -> {
                showExitConfirm = true
                Screen.Home
            }
            Screen.Settings -> Screen.Home
            Screen.Source, Screen.FeatureIntro, Screen.CustomRule, Screen.About, Screen.ReleaseNotes, Screen.PickupLog -> Screen.Settings
            Screen.Legal -> Screen.About
        }
        navigateTo(next)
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
                BouncyTextButton(onClick = onDismiss) {
                    Text("取消", fontSize = 16.sp, color = androidx.compose.ui.graphics.Color(0xFF8E8E93))
                }
                BouncyTextButton(onClick = onExit) {
                    Text("退出", fontSize = 16.sp, color = androidx.compose.ui.graphics.Color(0xFFFF3B30), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private enum class Screen { Home, Settings, FeatureIntro, Source, CustomRule, About, Legal, ReleaseNotes, PickupLog }
