package com.student.qujian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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

/**
 * 备注编辑弹窗：iOS 风格居中卡片。
 * @param onSave 传回 trim 后的文本，空串表示清空备注。
 */
@Composable
fun NoteEditDialog(
    code: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialNote) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Text(
                "取件码备注",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                code,
                fontSize = 15.sp,
                fontFamily = FontFamily.Monospace,
                color = Subtle
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 200) text = it },
                placeholder = { Text("例如：帮同事取的 / 冷冻食品", fontSize = 14.sp) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                minLines = 3,
                maxLines = 5
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "备注只保存在本机，可留空",
                fontSize = 12.sp,
                color = Subtle
            )
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (initialNote.isNotBlank()) {
                    BouncyTextButton(onClick = { onSave("") }) {
                        Text("清空", fontSize = 15.sp, color = IosRed)
                    }
                }
                Spacer(Modifier.weight(1f))
                BouncyTextButton(onClick = onDismiss) {
                    Text("取消", fontSize = 16.sp, color = Subtle)
                }
                Spacer(Modifier.width(8.dp))
                BouncyTextButton(onClick = { onSave(text) }) {
                    Text("保存", fontSize = 16.sp, color = Accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
