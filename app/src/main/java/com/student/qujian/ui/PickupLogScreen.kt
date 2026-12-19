package com.student.qujian.ui

import com.student.qujian.ui.BouncyIconButton
import com.student.qujian.ui.BouncyTextButton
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.student.qujian.core.PickupStore
import com.student.qujian.model.PickupLog
import com.student.qujian.model.displayExpressCompany
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * 取件日志：按完成日期分组展示历史取件记录（倒序），iOS inset grouped 风格。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickupLogScreen(onBack: () -> Unit) {
    val logs by PickupStore.logs.collectAsState()
    val groups = remember(logs) { groupByDate(logs) }
    var pendingDelete by remember { mutableStateOf<PickupLog?>(null) }
    var noteEditing by remember { mutableStateOf<PickupLog?>(null) }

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
                    "取件日志",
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

            if (logs.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("暂无取件记录", fontSize = 15.sp, color = Subtle)
                }
            } else {
                groups.forEachIndexed { gIndex, group ->
                    IosSectionHeader("${group.label} · ${group.items.size} 件")
                    IosCard {
                        group.items.forEachIndexed { index, log ->
                            LogRow(
                                log,
                                onLongClick = { pendingDelete = log },
                                onEditNote = { noteEditing = log }
                            )
                            if (index < group.items.lastIndex) IosDivider()
                        }
                    }
                    if (gIndex < groups.lastIndex) Spacer(Modifier.height(20.dp))
                }

                Spacer(Modifier.height(28.dp))
                IosCard {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .bouncyClick(onClick = { PickupStore.clearLogs() }),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("清空日志", fontSize = 17.sp, color = IosRed)
                    }
                }
            }

            Spacer(Modifier.height(40.dp))
        }
    }

    // 备注编辑弹窗
    noteEditing?.let { log ->
        NoteEditDialog(
            code = log.code,
            initialNote = log.note,
            onDismiss = { noteEditing = null },
            onSave = { text ->
                PickupStore.updateLogNote(log.id, text)
                noteEditing = null
            }
        )
    }

    // 长按日志后的删除确认：iOS 风格居中卡片，避免误删
    pendingDelete?.let { log ->
        Dialog(onDismissRequest = { pendingDelete = null }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "删除这条取件记录？",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "取件码 ${log.code}\n删除后不可恢复",
                    fontSize = 14.sp,
                    color = Subtle,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    BouncyTextButton(onClick = { pendingDelete = null }) {
                        Text("取消", fontSize = 16.sp, color = Subtle)
                    }
                    BouncyTextButton(onClick = {
                        PickupStore.removeLog(log.id)
                        pendingDelete = null
                    }) {
                        Text("删除", fontSize = 16.sp, color = IosRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LogRow(log: PickupLog, onLongClick: () -> Unit, onEditNote: () -> Unit) {
    // 快递公司默认显示在取件码后面；识别到的快递单号暂不展示
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .combinedClickable(onClick = {}, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                buildAnnotatedString {
                    append(log.code)
                    log.expressCompany.displayExpressCompany()?.let { company ->
                        withStyle(SpanStyle(fontSize = 12.sp, color = Subtle, fontWeight = FontWeight.Normal, fontFamily = FontFamily.Default)) {
                            append("  $company")
                        }
                    }
                },
                fontFamily = FontFamily.Monospace,
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // 只展示导入渠道：短信/图片识别/通知/剪贴板等，不再附带来源平台
            val sourceText = "来源：${log.source.label}"
            Text(
                text = sourceText,
                fontSize = 12.sp,
                color = Subtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val location = listOfNotNull(
                log.station,
                log.area?.takeIf { it != "其他" },
                log.spot,
                log.slot?.takeIf { it != "其他" }
            ).distinct().joinToString(" · ")
            if (location.isNotEmpty()) {
                Text(location, fontSize = 13.sp, color = Subtle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = log.note.takeIf { it.isNotBlank() }?.let { "备注：$it" } ?: "＋ 添加备注",
                fontSize = 12.sp,
                color = if (log.note.isNotBlank()) Subtle else Accent.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .bouncyClick(onClick = onEditNote)
                    .padding(vertical = 2.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(logTime(log.pickedAt), fontSize = 13.sp, color = Subtle)
    }
}

private data class DateGroup(val label: String, val items: List<PickupLog>)

/** 按完成日期分组，最新的组在前；组内按时间倒序 */
private fun groupByDate(logs: List<PickupLog>): List<DateGroup> {
    val sorted = logs.sortedByDescending { it.pickedAt }
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val today = fmt.format(Calendar.getInstance().time)
    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val yesterday = fmt.format(cal.time)

    val linked = LinkedHashMap<String, MutableList<PickupLog>>()
    for (log in sorted) {
        val key = fmt.format(java.util.Date(log.pickedAt))
        linked.getOrPut(key) { mutableListOf() }.add(log)
    }
    return linked.map { (key, items) ->
        val label = when (key) {
            today -> "今天"
            yesterday -> "昨天"
            else -> {
                val c = Calendar.getInstance().apply { time = java.util.Date(logTimeToMillis(key)) }
                "${c.get(Calendar.MONTH) + 1}月${c.get(Calendar.DAY_OF_MONTH)}日"
            }
        }
        DateGroup(label, items)
    }
}

private fun logTimeToMillis(key: String): Long =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(key)?.time ?: 0L

private fun logTime(ts: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(ts))
