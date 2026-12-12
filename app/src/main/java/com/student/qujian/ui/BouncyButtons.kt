package com.student.qujian.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

/**
 * 带统一弹性反馈的按钮包装层：与 Material3 原生组件参数对齐，
 * 内部注入共享 interactionSource + [bouncyPress]，按下有弹性缩放与轻触觉，
 * 同时完整保留原生 ripple、形状与配色。用于让全 App 所有按钮动效一致。
 */

@Composable
fun BouncyIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    IconButton(
        onClick = onClick,
        modifier = modifier.bouncyPress(src, enabled),
        enabled = enabled,
        interactionSource = src,
        content = content
    )
}

@Composable
fun BouncyTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val src = remember { MutableInteractionSource() }
    TextButton(
        onClick = onClick,
        modifier = modifier.bouncyPress(src, enabled),
        enabled = enabled,
        interactionSource = src,
        content = content
    )
}

@Composable
fun BouncyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit
) {
    val src = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier.bouncyPress(src, enabled),
        enabled = enabled,
        shape = shape,
        colors = colors,
        interactionSource = src,
        content = content
    )
}

@Composable
fun BouncyOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    content: @Composable RowScope.() -> Unit
) {
    val src = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.bouncyPress(src, enabled),
        enabled = enabled,
        shape = shape,
        interactionSource = src,
        content = content
    )
}
