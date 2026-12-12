package com.student.qujian.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Apple 流体交互参数，对齐 WWDC：
 * - 普通 UI：阻尼比 1.0（临界阻尼，无弹跳）
 * - 手势抛动 / 抽屉：阻尼比 0.8（轻微弹跳）
 * - 按压反馈：按下快、回弹带一点回弹感，干脆又跟手
 * 弹簧没有固定时长，靠物理趋近目标，正好匹配高刷屏，不会掉帧。
 */
object Motion {
    fun <T> normal(reduce: Boolean): FiniteAnimationSpec<T> =
        if (reduce) snap() else spring(dampingRatio = 1.0f, stiffness = 260f)

    fun <T> bouncy(reduce: Boolean): FiniteAnimationSpec<T> =
        if (reduce) snap() else spring(dampingRatio = 0.8f, stiffness = 320f)

    /** 按下：更快更干脆的收缩 */
    fun <T> pressDown(reduce: Boolean): FiniteAnimationSpec<T> =
        if (reduce) snap() else spring(dampingRatio = 1.0f, stiffness = 700f)

    /** 抬起：带一点回弹的舒展，手松开有“弹回来”的质感 */
    fun <T> pressUp(reduce: Boolean): FiniteAnimationSpec<T> =
        if (reduce) snap() else spring(dampingRatio = 0.7f, stiffness = 420f)

    /** 页面转场：顺滑且略带回弹，跟随刷新率物理趋近，避免固定时长的顿挫感 */
    fun <T> page(reduce: Boolean): FiniteAnimationSpec<T> =
        if (reduce) snap() else spring(dampingRatio = 0.92f, stiffness = 300f)
}

/** 尊重系统「动画时长比例」：用户开了减弱动效（值为 0）时关闭动画 */
@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * 按压缩放核心：监听 [InteractionSource] 的按下状态，驱动 scale 动画与轻触觉。
 * 抽成独立函数，让 [bouncyClick] 与 [bouncyPress] 共用同一套质感，全 App 一致。
 *
 * @param pressed 当前是否按下
 * @param reduce 是否减弱动效
 * @param scale 驱动缩放的 Animatable
 * @param hapticPerPress 是否在按下瞬间触发轻触觉
 */
@Composable
private fun PressScaleEffect(
    pressed: Boolean,
    reduce: Boolean,
    scale: Animatable<Float, *>,
    hapticPerPress: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(pressed) {
        if (reduce) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        if (pressed) {
            if (hapticPerPress) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            scale.animateTo(0.94f, animationSpec = Motion.pressDown(reduce))
        } else {
            scale.animateTo(1f, animationSpec = Motion.pressUp(reduce))
        }
    }
}

/**
 * 按下即反馈（自包含点击）：弹簧缩放 + 轻触觉；抬起时从实时位置回弹，可随时打断。
 * 用于列表行、圆形图标按钮等自定义可点击元素。
 */
@Composable
fun Modifier.bouncyClick(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val reduce = rememberReduceMotion()
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }

    PressScaleEffect(pressed, reduce, scale)

    return this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled
        ) {
            // 触觉放在真正触发点击时，语义更准确，也避免按下即震动过频
            if (!reduce) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        }
}

/**
 * 为 Material3 原生按钮（IconButton / TextButton / Button 等）附加统一缩放反馈。
 * 传入与原生组件**共享**的 [interactionSource]，即可在不破坏原生 ripple 与点击逻辑的前提下，
 * 让按钮按下时同样有弹性缩放 + 轻触觉。用法：
 *
 * ```
 * val src = remember { MutableInteractionSource() }
 * TextButton(
 *     onClick = { ... },
 *     interactionSource = src,
 *     modifier = Modifier.bouncyPress(src)
 * ) { ... }
 * ```
 */
@Composable
fun Modifier.bouncyPress(
    interactionSource: InteractionSource,
    enabled: Boolean = true
): Modifier {
    val reduce = rememberReduceMotion()
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }

    PressScaleEffect(pressed, reduce, scale, hapticPerPress = true)

    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
