package com.student.qujian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.student.qujian.core.SmartImportHelper

/**
 * 智能导入确认弹窗：展示从剪贴板/最近图片识别到的取件码，默认全选，
 * 用户可逐条勾选后导入，或整体忽略。整体沿用 iOS 风格卡片。
 */
@Composable
fun SmartImportDialog(
    candidates: List<SmartImportHelper.Candidate>,
    onDismiss: () -> Unit,
    onImport: (List<SmartImportHelper.Candidate>) -> Unit
) {
    var selected by remember(candidates) { mutableStateOf(candidates.map { it.id }.toSet()) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Text(
                "发现取件码",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "检测到以下取件码，可选择导入",
                fontSize = 13.sp,
                color = Subtle
            )
            Spacer(Modifier.height(12.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                candidates.forEachIndexed { index, candidate ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .bouncyClick {
                                selected = if (candidate.id in selected) {
                                    selected - candidate.id
                                } else {
                                    selected + candidate.id
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = candidate.id in selected,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = Accent,
                                uncheckedColor = Subtle
                            )
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                candidate.result.code,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val location = listOfNotNull(
                                candidate.result.area,
                                candidate.result.spot,
                                candidate.result.slot
                            ).filter { it.isNotBlank() && it != "其他" }
                                .distinct()
                                .joinToString(" · ")
                            val company = candidate.result.expressCompany
                                ?.takeIf { it.isNotBlank() && it != "其他" }
                            val detail = listOfNotNull(
                                candidate.source.label,
                                location.ifBlank { null },
                                company
                            ).joinToString(" · ")
                            Text(detail, fontSize = 12.sp, color = Subtle)
                        }
                    }
                    if (index < candidates.lastIndex) IosDivider(startPadding = 0.dp)
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BouncyTextButton(onClick = onDismiss) {
                    Text("忽略", fontSize = 16.sp, color = Subtle)
                }
                BouncyButton(
                    onClick = { onImport(candidates.filter { it.id in selected }) },
                    enabled = selected.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("导入所选", fontSize = 16.sp)
                }
            }
        }
    }
}
