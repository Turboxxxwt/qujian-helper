package com.student.qujian.ui

import com.student.qujian.ui.BouncyTextButton
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.student.qujian.core.AppLinks
import com.student.qujian.core.CodeParser
import com.student.qujian.core.ImageRecognizer
import com.student.qujian.core.NotificationHelper
import com.student.qujian.core.PickupStore
import com.student.qujian.core.ShareHelper
import com.student.qujian.service.SmsMonitor
import com.student.qujian.model.ImportSource
import com.student.qujian.model.Pickup
import com.student.qujian.model.Platform
import com.student.qujian.model.displayExpressCompany
import com.student.qujian.model.areaOrderKey
import com.student.qujian.model.naturalCompare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onSettings: () -> Unit) {
    val pickups by PickupStore.pickups.collectAsState()
    val context = LocalContext.current
    var granted by remember { mutableStateOf(NotificationHelper.isGranted(context)) }
    var showImportSms by remember { mutableStateOf(false) }
    var recognizing by remember { mutableStateOf(false) }
    var recognizeProgress by remember { mutableStateOf("") }
    var showScanDays by remember { mutableStateOf(false) }
    var showScanDate by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    // 取件完成确认：点击对勾先弹确认，确认后才归档（不再支持左滑完成）
    var pendingDone by remember { mutableStateOf<Pickup?>(null) }
    // 备注编辑：当前正在编辑备注的取件码
    var noteEditing by remember { mutableStateOf<Pickup?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current

    // 长按取件码复制：写入系统剪贴板并给出轻量反馈
    val onCopyCode: (String) -> Unit = { code ->
        clipboardManager.setText(AnnotatedString(code))
        scope.launch { snackbar.showSnackbar("已复制取件码") }
    }

    // 单条分享：调起系统分享面板，仅含取件码与位置，不含商品信息/单号
    val onShare: (Pickup) -> Unit = { item ->
        ShareHelper.share(context, item)
    }

    // 确认取件完成：归档到日志并从列表移除，提供撤销
    val completePickup: (Pickup) -> Unit = { item ->
        val log = PickupStore.archive(item)
        PickupStore.remove(item.id)
        scope.launch {
            val result = snackbar.showSnackbar("已取件，已记入日志", "撤销")
            if (result == SnackbarResult.ActionPerformed) {
                PickupStore.restore(item)
                if (log != null) PickupStore.removeLog(log.id)
            }
        }
    }

    fun hasReadSms(): Boolean = ContextCompat.checkSelfPermission(
        context, Manifest.permission.READ_SMS
    ) == PackageManager.PERMISSION_GRANTED

    // 扫描短信权限申请：授予后按所选天数扫描
    val smsScanLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { ok ->
        if (ok) showScanDays = true
        else scope.launch { snackbar.showSnackbar("需要短信读取权限才能扫描") }
    }

    fun runScan(days: Int) {
        showScanDays = false
        scanning = true
        scope.launch(Dispatchers.IO) {
            val added = try {
                SmsMonitor.scanRecent(context, days)
            } catch (e: Exception) {
                0
            }
            withContext(Dispatchers.Main) {
                scanning = false
                val msg = if (added > 0) "已扫描最近 $days 天，新增 $added 条取件码"
                          else "已扫描最近 $days 天，无新增取件码"
                snackbar.showSnackbar(msg)
            }
        }
    }

    // 扫描指定日期之前的短信：beforeMillis 为所选日期次日 00:00（本地时区）
    fun runScanBefore(beforeMillis: Long, dateLabel: String) {
        showScanDate = false
        scanning = true
        scope.launch(Dispatchers.IO) {
            val added = try {
                SmsMonitor.scanBefore(context, beforeMillis)
            } catch (e: Exception) {
                0
            }
            withContext(Dispatchers.Main) {
                scanning = false
                val msg = if (added > 0) "已扫描 $dateLabel 之前，新增 $added 条取件码"
                          else "已扫描 $dateLabel 之前，无新增取件码"
                snackbar.showSnackbar(msg)
            }
        }
    }

    // 相册多选图片 → 逐张本地 OCR → 汇总解析入库（多图间相同取件码由 add 的 5 分钟去重兜底）
    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        recognizing = true
        recognizeProgress = "正在识别 1/${uris.size} 张"
        scope.launch(Dispatchers.IO) {
            var added = 0
            var duplicated = 0
            var rePicked = 0
            var recognizedImages = 0
            uris.forEachIndexed { index, uri ->
                withContext(Dispatchers.Main) {
                    recognizeProgress = "正在识别 ${index + 1}/${uris.size} 张"
                }
                val results = try {
                    ImageRecognizer.recognizePickups(context, uri)
                } catch (e: Exception) {
                    emptyList()
                }
                if (results.isNotEmpty()) recognizedImages++
                for (result in results) {
                    if (PickupStore.hasPickedBefore(result.code)) rePicked++
                    if (PickupStore.add(result, result.code, ImportSource.IMAGE)) added++ else duplicated++
                }
            }
            val base = when {
                added > 0 && duplicated > 0 -> "已识别导入 $added 条，跳过重复 $duplicated 条"
                added > 0 -> "已识别导入 $added 条取件码（$recognizedImages/${uris.size} 张有码）"
                duplicated > 0 -> "重复，未导入"
                else -> "未识别到取件码"
            }
            val msg = if (rePicked > 0) "$base，其中 $rePicked 条曾取过" else base
            withContext(Dispatchers.Main) {
                recognizing = false
                snackbar.showSnackbar(msg)
            }
        }
    }

    // 通知读取权限可能在系统设置页里变更；页面每次回到前台都重新读取真实状态，
    // 避免「已授权却仍显示开启入口」或「跳转设置后假装已授权」的错位。
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = NotificationHelper.isGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        snackbarHost = { IosSnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // 关键修复：edge-to-edge 下为状态栏/中置挖孔让位，标题不再被遮挡
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "取件助手",
                    modifier = Modifier.weight(1f),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                HintCircleButton(
                    Icons.Outlined.Sms,
                    label = "扫描短信",
                    onClick = {
                        if (hasReadSms()) showScanDays = true
                        else smsScanLauncher.launch(Manifest.permission.READ_SMS)
                    }
                )
                Spacer(Modifier.width(8.dp))
                HintCircleButton(
                    Icons.Outlined.Image,
                    label = "图片识别",
                    onClick = { pickImage.launch("image/*") }
                )
                Spacer(Modifier.width(8.dp))
                HintCircleButton(
                    Icons.Outlined.Add,
                    label = "导入短信",
                    onClick = { showImportSms = true }
                )
                Spacer(Modifier.width(8.dp))
                HintCircleButton(
                    Icons.Outlined.Settings,
                    label = "设置",
                    onClick = onSettings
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
            IosSectionHeader("身份码")
            IosCard {
                IosRow(
                    title = "拼多多",
                    leading = { PlatformDot(Platform.PINDUODUO) },
                    trailing = { IosChevron() },
                    onClick = {
                        if (!AppLinks.openPdd(context)) {
                            scope.launch { snackbar.showSnackbar("未安装拼多多") }
                        }
                    }
                )
                IosDivider()
                IosRow(
                    title = "菜鸟驿站",
                    leading = { Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFF6A00))) },
                    trailing = { IosChevron() },
                    onClick = {
                        if (!AppLinks.openTaobaoCainiao(context)) {
                            scope.launch { snackbar.showSnackbar("未安装淘宝") }
                        }
                    }
                )
                IosDivider()
                IosRow(
                    title = "微信扫一扫",
                    leading = { Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF07C160))) },
                    trailing = { IosChevron() },
                    onClick = {
                        when (AppLinks.openWeChatScan(context)) {
                            AppLinks.WeChatScanResult.OPENED_SCAN -> Unit
                            AppLinks.WeChatScanResult.OPENED_WECHAT ->
                                scope.launch { snackbar.showSnackbar("请点击微信右上角「+」→ 扫一扫") }
                            AppLinks.WeChatScanResult.NOT_INSTALLED ->
                                scope.launch { snackbar.showSnackbar("未安装微信") }
                        }
                    }
                )
            }

            Spacer(Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) { IosSectionHeader("取件码") }
                if (pickups.isNotEmpty()) {
                    Text(
                        "分享全部",
                        fontSize = 13.sp,
                        color = Accent,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .bouncyClick(onClick = { ShareHelper.shareAll(context, pickups) })
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }
            }
            when {
                pickups.isEmpty() && !granted -> IosCard {
                    IosRow(
                        title = "开启通知读取",
                        titleColor = Accent,
                        trailing = { IosChevron() },
                        onClick = {
                            // 只跳转系统设置，不臆测授权结果；返回前台时由 ON_RESUME 读取真实状态
                            NotificationHelper.openSettings(context)
                        }
                    )
                }

                pickups.isEmpty() -> Unit

                else -> {
                    // 点击对勾 → 弹确认框；真正归档在确认后执行（见 completePickup）
                    val onDone: (Pickup) -> Unit = { item -> pendingDone = item }
                    // 三级智能分类：区域 → 柜组/货架 → 柜号/层位，全部自然排序（2<10）
                    val byArea = pickups.groupBy { it.areaKey }
                    val areas = byArea.keys.sortedWith(
                        compareBy<String> { areaOrderKey(it) }.thenComparator { a, b -> naturalCompare(a, b) }
                    )
                    areas.forEachIndexed { aIndex, area ->
                        IosSectionHeader(area)
                        val bySpot = byArea.getValue(area).groupBy { it.spotKey }
                        val spots = bySpot.keys.sortedWith { a, b ->
                            val ao = if (a == "其他") 1 else 0
                            val bo = if (b == "其他") 1 else 0
                            if (ao != bo) ao.compareTo(bo) else naturalCompare(a, b)
                        }
                        spots.forEachIndexed { sIndex, spot ->
                            // 二级：柜组/货架标题
                            Text(
                                spot,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 6.dp),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            val bySlot = bySpot.getValue(spot).groupBy { it.slotKey }
                            val slots = bySlot.keys.sortedWith { a, b ->
                                val ao = if (a == "其他") 1 else 0
                                val bo = if (b == "其他") 1 else 0
                                if (ao != bo) ao.compareTo(bo) else naturalCompare(a, b)
                            }
                            slots.forEachIndexed { lIndex, slot ->
                                // 三级：柜号/层位子标题（多个柜号时显示；仅"其他"时省略避免冗余）
                                if (!(slots.size == 1 && slot == "其他")) {
                                    Text(
                                        "· $slot",
                                        modifier = Modifier.padding(start = 10.dp, top = 2.dp, bottom = 6.dp),
                                        fontSize = 13.sp,
                                        color = Subtle
                                    )
                                }
                                IosCard {
                                    val items = bySlot.getValue(slot)
                                    items.forEachIndexed { index, item ->
                                        // 关键：用 id 作为 key，避免左滑删除后位置复用导致滑动状态残留
                                        key(item.id) {
                                            PickupRow(
                                                item = item,
                                                onDone = { onDone(item) },
                                                onCopy = onCopyCode,
                                                onShare = { onShare(item) },
                                                onEditNote = { noteEditing = item }
                                            )
                                        }
                                        if (index < items.lastIndex) IosDivider()
                                    }
                                }
                                if (lIndex < slots.lastIndex) Spacer(Modifier.height(10.dp))
                            }
                            if (sIndex < spots.lastIndex) Spacer(Modifier.height(14.dp))
                        }
                        if (aIndex < areas.lastIndex) Spacer(Modifier.height(20.dp))
                    }
                }
            }

            Spacer(Modifier.height(40.dp))
        }
    }

    if (showImportSms) ImportSmsDialog(
        onDismiss = { showImportSms = false },
        onImported = { added, duplicated, rePicked ->
            val base = when {
                added > 0 && duplicated > 0 -> "已导入 $added 条，跳过重复 $duplicated 条"
                added > 0 -> "已导入 $added 条取件码"
                duplicated > 0 -> "重复，未导入"
                else -> "未识别到取件码"
            }
            val msg = if (rePicked > 0) "$base，其中 $rePicked 条曾取过" else base
            scope.launch { snackbar.showSnackbar(msg) }
        }
    )

    if (recognizing) RecognizingDialog(progress = recognizeProgress)
    if (showScanDays) ScanDaysDialog(
        onDismiss = { showScanDays = false },
        onScan = { runScan(it) },
        onPickDate = { showScanDays = false; showScanDate = true }
    )
    if (showScanDate) ScanDateDialog(
        onDismiss = { showScanDate = false },
        onConfirm = { beforeMillis, label -> runScanBefore(beforeMillis, label) }
    )
    if (scanning) ScanningDialog()

    // 备注编辑弹窗
    noteEditing?.let { item ->
        NoteEditDialog(
            code = item.code,
            initialNote = item.note,
            onDismiss = { noteEditing = null },
            onSave = { text ->
                PickupStore.updateNote(item.id, text)
                noteEditing = null
            }
        )
    }

    // 取件完成确认：iOS 风格居中卡片，避免误触对勾直接归档
    pendingDone?.let { item ->
        Dialog(onDismissRequest = { pendingDone = null }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "确认已完成取件？",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "取件码 ${item.code}",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = Accent
                )
                val loc = listOfNotNull(item.area, item.spot, item.slot)
                    .filter { it.isNotBlank() && it != "其他" }
                    .distinct()
                    .joinToString(" · ")
                if (loc.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(loc, fontSize = 13.sp, color = Subtle)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "确认后将记入取件日志，可从底部提示撤销。",
                    fontSize = 13.sp,
                    color = Subtle,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    BouncyTextButton(onClick = { pendingDone = null }) {
                        Text("取消", fontSize = 16.sp, color = Subtle)
                    }
                    BouncyTextButton(onClick = {
                        completePickup(item)
                        pendingDone = null
                    }) {
                        Text("确认取件", fontSize = 16.sp, color = Accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** 扫描范围选择：iOS 风格 action sheet 卡片 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScanDaysDialog(
    onDismiss: () -> Unit,
    onScan: (Int) -> Unit,
    onPickDate: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(vertical = 8.dp)
        ) {
            Text(
                "扫描短信取件码",
                fontSize = 13.sp,
                color = Subtle,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            listOf(1, 3, 7).forEach { days ->
                IosRow(
                    title = "最近 $days 天",
                    titleColor = Accent,
                    onClick = { onScan(days) },
                    minHeight = 52.dp
                )
            }
            IosDivider(startPadding = 0.dp)
            IosRow(
                title = "指定日期之前…",
                titleColor = Accent,
                onClick = onPickDate,
                minHeight = 52.dp
            )
            IosDivider(startPadding = 0.dp)
            IosRow(title = "取消", onClick = onDismiss, minHeight = 52.dp)
        }
    }
}

/**
 * 指定日期选择：Material3 DatePicker 包在 iOS 风格卡片里。
 * 选中的日期会换算成「次日 00:00（本地时区）」作为扫描上界，
 * 即扫描该日期当天及更早的全部短信。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScanDateDialog(onDismiss: () -> Unit, onConfirm: (Long, String) -> Unit) {
    val state = rememberDatePickerState()
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
        ) {
            DatePicker(state = state)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                BouncyTextButton(onClick = onDismiss) { Text("取消", color = Subtle) }
                Spacer(Modifier.width(8.dp))
                BouncyTextButton(onClick = {
                    val selected = state.selectedDateMillis ?: return@BouncyTextButton
                    // DatePicker 返回的是 UTC 当日 00:00，按本地时区解析出年月日
                    val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                        timeInMillis = selected
                    }
                    val y = utc.get(java.util.Calendar.YEAR)
                    val m = utc.get(java.util.Calendar.MONTH)
                    val d = utc.get(java.util.Calendar.DAY_OF_MONTH)
                    // 次日 00:00 本地时间：扫描 DATE < 该值，即覆盖所选日期全天及更早
                    val local = java.util.Calendar.getInstance().apply {
                        clear()
                        set(y, m, d)
                        add(java.util.Calendar.DAY_OF_MONTH, 1)
                    }
                    onConfirm(local.timeInMillis, "${y}年${m + 1}月${d}日")
                }) {
                    Text("扫描", color = Accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** 扫描中的轻量遮罩 */
@Composable
private fun ScanningDialog() {
    Dialog(onDismissRequest = {}) {
        Column(
            Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 32.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(color = Accent, strokeWidth = 3.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                "正在扫描短信",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** 图片识别中的轻量遮罩：iOS 风格居中卡片 + 转圈 + 多选进度 */
@Composable
private fun RecognizingDialog(progress: String = "") {
    Dialog(onDismissRequest = {}) {
        Column(
            Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 32.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(color = Accent, strokeWidth = 3.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                if (progress.isNotBlank()) progress else "正在识别取件码",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * 自定义气泡定位：优先显示在按钮正下方并留出间距，水平居中且夹在屏幕内；
 * 若下方空间不足则翻到按钮上方。避免默认定位把气泡压在按钮上导致遮挡。
 */
@Composable
private fun rememberBelowAnchorTooltipPosition(): PopupPositionProvider {
    val spacing = 12
    return remember(spacing) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                // 水平：气泡中心对齐按钮中心，并夹在屏幕内
                var x = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
                x = x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))

                // 垂直：优先按钮下方 spacing；下方放不下则翻到按钮上方
                val below = anchorBounds.bottom + spacing
                val y = if (below + popupContentSize.height <= windowSize.height) {
                    below
                } else {
                    anchorBounds.top - popupContentSize.height - spacing
                }
                return IntOffset(x, y)
            }
        }
    }
}

/**
 * 圆形图标按钮 + 长按功能提示。
 * 用 TooltipBox 提供长按手势，气泡内容替换为 iOS 风格卡片（白底圆角 + 柔和阴影），
 * 与 IosSnackbar / IosCard 保持一致的视觉语言，避免 Material 深色小方块突兀。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HintCircleButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    TooltipBox(
        positionProvider = rememberBelowAnchorTooltipPosition(),
        tooltip = {
            Box(
                Modifier
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(10.dp),
                        ambientColor = Color.Black.copy(alpha = 0.18f),
                        spotColor = Color.Black.copy(alpha = 0.18f)
                    )
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(
                    label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        state = rememberTooltipState()
    ) {
        IosCircleButton(icon, onClick = onClick, description = label)
    }
}

@Composable
private fun PlatformDot(platform: Platform) {
    Box(Modifier.size(10.dp).clip(CircleShape).background(platformColor(platform)))
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PickupRow(
    item: Pickup,
    onDone: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: () -> Unit,
    onEditNote: () -> Unit
) {
    // 快递公司默认显示在取件码后面；识别到的快递单号暂不展示
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier
                .weight(1f)
                .combinedClickable(
                    onClick = {},
                    onLongClick = { onCopy(item.code) }
                )
        ) {
            Text(
                buildAnnotatedString {
                    append(item.code)
                    item.expressCompany.displayExpressCompany()?.let { company ->
                        withStyle(SpanStyle(fontSize = 13.sp, color = Subtle, fontWeight = FontWeight.Normal, fontFamily = FontFamily.Default)) {
                            append("  $company")
                        }
                    }
                },
                fontFamily = FontFamily.Monospace,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.wasPickedBefore) {
                Text(
                    "曾取过 · 请核对",
                    fontSize = 12.sp,
                    color = Color(0xFFFF9500),
                    fontWeight = FontWeight.Medium
                )
            }
            // 备注：有内容时展示，点击可编辑；无内容时显示轻量「添加备注」入口
            Text(
                text = item.note.takeIf { it.isNotBlank() }?.let { "备注：$it" } ?: "＋ 添加备注",
                fontSize = 12.sp,
                color = if (item.note.isNotBlank()) Subtle else Accent.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .bouncyClick(onClick = onEditNote)
                    .padding(vertical = 2.dp)
            )
        }
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .bouncyClick(onClick = onShare),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Share,
                contentDescription = "分享取件码",
                tint = Accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(4.dp))
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .bouncyClick(onClick = onDone),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Check,
                contentDescription = "完成",
                tint = Accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun platformColor(platform: Platform): Color = when (platform) {
    Platform.PINDUODUO -> Color(0xFFE02E24)
    Platform.TAOBAO -> Color(0xFFFF5000)
    Platform.JD -> Color(0xFFE1251B)
    Platform.CAINIAO -> Color(0xFF1E9E55)
    Platform.FENGCHAO -> Color(0xFF2B7FFF)
    Platform.JINLINBAO -> Color(0xFF009944)
    Platform.YUNDA -> Color(0xFFE60012)
    Platform.ZHONGTONG -> Color(0xFF005BAC)
    Platform.YUANTONG -> Color(0xFF0066B3)
    Platform.SHENTONG -> Color(0xFF00843D)
    Platform.SHUNFENG -> Color(0xFF1A1A1A)
    Platform.OTHER -> Subtle
}

/** 手动导入短信：粘贴一条或多条短信（空行分隔），逐条解析入库。 */
@Composable
private fun ImportSmsDialog(
    onDismiss: () -> Unit,
    onImported: (added: Int, duplicated: Int, rePicked: Int) -> Unit
) {
    var text by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(20.dp)
        ) {
            Text(
                "导入取件短信",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "粘贴短信内容，多条请用空行分隔",
                fontSize = 13.sp,
                color = Subtle
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("取件码 ...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                shape = RoundedCornerShape(10.dp),
                maxLines = 12
            )
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                BouncyTextButton(onClick = onDismiss) { Text("取消", color = Subtle) }
                Spacer(Modifier.width(8.dp))
                BouncyTextButton(onClick = {
                    val blocks = text
                        .split(Regex("\\n\\s*\\n"))
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    var added = 0
                    var duplicated = 0
                    var rePicked = 0
                    for (block in blocks) {
                        val result = CodeParser.parse(block) ?: continue
                        if (PickupStore.hasPickedBefore(result.code)) rePicked++
                        if (PickupStore.add(result, block, ImportSource.MANUAL_SMS)) added++ else duplicated++
                    }
                    onDismiss()
                    onImported(added, duplicated, rePicked)
                }) {
                    Text("导入", color = Accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
