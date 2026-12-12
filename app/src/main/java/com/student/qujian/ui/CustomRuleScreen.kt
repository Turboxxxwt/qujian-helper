package com.student.qujian.ui

import com.student.qujian.ui.BouncyIconButton
import com.student.qujian.ui.BouncyTextButton
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.student.qujian.core.CustomRuleGenerator
import com.student.qujian.core.PickupStore
import com.student.qujian.model.CustomRule

/**
 * 自定义识别规则管理页。
 * 用户粘贴一条识别失败的短信并标出取件码，App 自动提炼关键词锚点生成规则，
 * 之后同模板短信即可识别——从根上减少「每家驿站都要改一次正则」的问题。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomRuleScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val rules by PickupStore.customRules.collectAsState()
    var editing by remember { mutableStateOf<CustomRule?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CustomRule?>(null) }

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
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = Accent)
                }
                Text(
                    "识别规则",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                BouncyIconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "新增规则", tint = Accent)
                }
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

            if (rules.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Rule,
                            contentDescription = null,
                            tint = Subtle,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Text("还没有自定义规则", fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "点右上角 + 添加一条，识别会更懂你的取件短信",
                            fontSize = 13.sp, color = Subtle
                        )
                    }
                }
            } else {
                IosSectionHeader("已启用 ${rules.count { it.enabled }} 条 · 共 ${rules.size} 条")
                rules.forEach { rule ->
                    IosCard {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    rule.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (rule.enabled) MaterialTheme.colorScheme.onSurface else Subtle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    rule.pattern,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Subtle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (rule.example.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "示例：${rule.example.replace(Regex("\\s+"), " ").take(28)}",
                                        fontSize = 12.sp,
                                        color = Subtle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            IosSwitch(rule.enabled) {
                                PickupStore.setCustomRuleEnabled(rule.id, it)
                            }
                            BouncyIconButton(onClick = { editing = rule }) {
                                Text("编辑", fontSize = 13.sp, color = Accent)
                            }
                            BouncyIconButton(onClick = { pendingDelete = rule }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "删除", tint = IosRed)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "自定义规则优先于内置规则。添加后请重新扫描短信或重新导入图片；已入库的取件码不会自动重解析。规则只保存在本机，不上传。",
                fontSize = 13.sp,
                color = Subtle,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(40.dp))
        }
    }

    if (showAdd) {
        RuleEditorDialog(
            existing = null,
            onDismiss = { showAdd = false },
            onSave = { name, pattern, example ->
                PickupStore.addCustomRule(name, pattern, example)
                Toast.makeText(context, "规则已保存，同类短信现在可以识别", Toast.LENGTH_SHORT).show()
                showAdd = false
            }
        )
    }
    editing?.let { rule ->
        RuleEditorDialog(
            existing = rule,
            onDismiss = { editing = null },
            onSave = { name, pattern, example ->
                PickupStore.updateCustomRule(rule.copy(name = name, pattern = pattern, example = example))
                Toast.makeText(context, "规则已更新", Toast.LENGTH_SHORT).show()
                editing = null
            }
        )
    }
    pendingDelete?.let { rule ->
        androidx.compose.ui.window.Dialog(onDismissRequest = { pendingDelete = null }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("删除规则「${rule.name}」？", fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Text("删除后由内置规则重新接管这类短信。", fontSize = 13.sp, color = Subtle)
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                    BouncyTextButton(onClick = { pendingDelete = null }) {
                        Text("取消", color = Subtle, fontSize = 15.sp)
                    }
                    BouncyTextButton(onClick = {
                        PickupStore.removeCustomRule(rule.id)
                        pendingDelete = null
                    }) {
                        Text("删除", color = IosRed, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * 规则编辑弹窗：
 * - 普通模式：粘贴示例 + 填入正确取件码 → 自动生成并实时预览正则
 * - 高级模式：直接编辑正则（供懂正则的用户微调）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RuleEditorDialog(
    existing: CustomRule?,
    onDismiss: () -> Unit,
    onSave: (name: String, pattern: String, example: String) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var example by remember { mutableStateOf(existing?.example ?: "") }
    var code by remember { mutableStateOf("") }
    var advanced by remember { mutableStateOf(existing != null) }
    var manualPattern by remember { mutableStateOf(existing?.pattern ?: "") }

    // 普通模式实时生成
    val generated = remember(example, code) {
        if (example.isBlank() || code.isBlank()) null
        else CustomRuleGenerator.fromExample(example, code)
    }
    val effectivePattern = if (advanced) manualPattern.trim() else (generated?.pattern ?: "")
    val preview = remember(effectivePattern, example) {
        if (effectivePattern.isBlank() || example.isBlank()) null
        else runCatching {
            Regex(effectivePattern).find(example)?.groupValues?.getOrNull(1)
        }.getOrNull()
    }
    val canSave = name.isNotBlank() && effectivePattern.isNotBlank() &&
        runCatching { Regex(effectivePattern) }.isSuccess &&
        runCatching { Regex(effectivePattern) }.getOrNull()?.pattern?.contains("(") == true

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(20.dp)
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                if (existing == null) "新增识别规则" else "编辑识别规则",
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("规则名称") },
                placeholder = { Text("如：XX驿站取件通知") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = example, onValueChange = { example = it },
                label = { Text("示例短信（粘贴一条识别失败的原文）") },
                placeholder = { Text("把整条短信文字粘贴到这里") },
                minLines = 4, maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            if (!advanced) {
                OutlinedTextField(
                    value = code, onValueChange = { code = it },
                    label = { Text("这条短信里的正确取件码") },
                    placeholder = { Text("如：21437960") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "填写示例和取件码后，App 会自动提炼关键词，无需懂正则。",
                    fontSize = 12.sp, color = Subtle
                )
            } else {
                OutlinedTextField(
                    value = manualPattern, onValueChange = { manualPattern = it },
                    label = { Text("正则表达式（第 1 个括号捕获取件码）") },
                    placeholder = { Text("如：取件密码[^0-9]{0,16}?([A-Za-z0-9-]{3,16})") },
                    minLines = 3, maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("高级：直接编辑正则", fontSize = 13.sp, color = Subtle, modifier = Modifier.weight(1f))
                IosSwitch(advanced) { advanced = it }
            }

            Spacer(Modifier.height(10.dp))
            IosCard {
                Column(Modifier.padding(12.dp)) {
                    Text("规则预览", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        effectivePattern.ifBlank { "填写左侧信息后自动生成" },
                        fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = Subtle,
                        maxLines = 3, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            effectivePattern.isBlank() -> "等待生成规则"
                            preview != null -> "✓ 可从示例中识别出取件码：$preview"
                            else -> "✗ 暂未从示例中匹配到取件码，请检查填写是否正确"
                        },
                        fontSize = 13.sp,
                        color = when {
                            effectivePattern.isBlank() -> Subtle
                            preview != null -> IosGreen
                            else -> IosRed
                        }
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                BouncyTextButton(onClick = onDismiss) { Text("取消", color = Subtle, fontSize = 15.sp) }
                BouncyTextButton(
                    onClick = {
                        if (canSave) onSave(name.trim(), effectivePattern, example.trim())
                        else Toast.makeText(
                            context, "请先填写示例与取件码，或用高级模式输入合法正则", Toast.LENGTH_SHORT
                        ).show()
                    },
                    enabled = canSave
                ) { Text("保存", color = if (canSave) Accent else Subtle, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
