package com.student.qujian.ui

import com.student.qujian.ui.BouncyIconButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 关于页中的法律/说明类文档 */
enum class LegalDoc(val title: String) {
    LICENSE("许可与使用限制"),
    OPEN_SOURCE("开源软件声明"),
    PERMISSIONS("权限申请与使用情况说明"),
    DISCLAIMER("免责声明")
}

data class LegalSection(val title: String, val body: String)

/**
 * 把 **加粗** 标记解析为真正加粗的富文本。
 * 协议中「禁止倒卖、转售、出租、二次分发、商用」等条款用 ** 包裹以强调。
 */
fun String.asRichText(): AnnotatedString = buildAnnotatedString {
    val parts = this@asRichText.split("**")
    parts.forEachIndexed { index, part ->
        if (index % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) }
        else append(part)
    }
}

/**
 * 许可与使用限制：首次启动强制同意的协议正文，同时用于「关于APP → 许可与使用限制」。
 * 两处共用同一数据源，保证内容一致。
 */
val licenseSections = listOf(
    LegalSection(
        "一、授权范围",
        "本应用由个人开发者独立开发并免费提供，仅供个人用户下载、安装和使用。开发者授予您一项**非独占的、不可转让的、不可再许可的**个人使用许可，仅限用于查看与整理您本人的取件码信息。"
    ),
    LegalSection(
        "二、使用限制",
        "**未经开发者书面授权，严禁对本应用进行倒卖、转售、出租、二次分发，或将本应用用于任何商业用途。**\n\n" +
            "**前述禁止行为包括但不限于：以任何形式收费转让本应用或其安装包、在第三方平台售卖、打包进其他应用或固件分发、作为商业服务对外提供、以及未经授权的商业化运营。**\n\n" +
            "违反上述限制的，开发者有权追究相应责任，并保留依法维权的权利。"
    ),
    LegalSection(
        "三、知识产权",
        "本应用的代码、界面设计、图标及文案的著作权归开发者所有。除本协议明确授予的个人使用权外，任何未授权的使用、复制、修改、反编译、分发行为均被禁止。"
    ),
    LegalSection(
        "四、数据与隐私",
        "本应用不申请网络权限，不联网、不上传任何取件码、短信或通知数据，所有信息仅保存在您的设备本地。详见「权限与隐私说明」。"
    ),
    LegalSection(
        "五、免责声明",
        "取件码由文本规则自动识别，可能存在误识别或漏识别，请以官方信息为准。因使用本应用产生的任何直接或间接损失，开发者在法律允许范围内不承担责任。"
    ),
    LegalSection(
        "六、协议的变更",
        "本协议如有更新，将在应用内重新提示，您继续使用即视为接受更新后的协议。若您不同意本协议，请勿使用本应用。"
    )
)

private val openSourceSections = listOf(
    LegalSection(
        "开源组件",
        "本应用基于以下开源项目构建，各项目的著作权归其原作者所有，并依照各自的开源许可证发布：\n\n" +
            "• Jetpack Compose / Material 3（Google，Apache License 2.0）\n" +
            "• AndroidX Core / Activity / Lifecycle / Splashscreen（Google，Apache License 2.0）\n" +
            "• Kotlin 及 Kotlinx Serialization（JetBrains，Apache License 2.0）\n" +
            "• ML Kit 中文文字识别（Google，遵循 Google 开发者服务条款）\n" +
            "• Material Icons（Google，Apache License 2.0）"
    ),
    LegalSection(
        "许可与署名",
        "上述开源组件的使用、修改与分发均遵循其对应许可证。完整许可证文本可在各项目官方网站查阅。本应用未修改上述组件的源码，仅以其作为依赖库调用。"
    ),
    LegalSection(
        "字体与图标",
        "界面图标来自 Material Icons 开源图标集；未内置任何第三方商业字体，界面文字使用系统默认字体。"
    )
)

private val permissionSections = listOf(
    LegalSection(
        "通知使用权（可选）",
        "用于读取快递类 App 的通知并提取取件码。开启后，系统会将其它应用的通知内容提供给本应用解析；本应用仅在设备本地进行文本匹配，不会存储通知原文、不会上传任何数据，也不会拦截、修改或删除通知。可在「设置 → 取件来源 → 通知读取」中关闭。"
    ),
    LegalSection(
        "短信权限（可选）",
        "包括接收短信（RECEIVE_SMS）与读取短信（READ_SMS）两项。仅用于识别取件短信中的取件码，通过广播与本地短信扫描两种方式工作。所有解析在本地完成，不上传、不备份短信内容。可在「设置 → 取件来源 → 短信读取」中关闭。"
    ),
    LegalSection(
        "通知权限（Android 13+）",
        "仅在开启「后台实时守护」时申请，用于显示常驻通知，告知用户守护服务正在运行。该通知可手动停止，停止即关闭守护。"
    ),
    LegalSection(
        "开机自启与后台服务",
        "仅当用户主动开启「后台实时守护」后，才会使用开机自启（RECEIVE_BOOT_COMPLETED）与前台服务恢复监听，以便未打开应用时也能识别取件码。用户随时可在设置中关闭，关闭后不再自启。"
    ),
    LegalSection(
        "电池优化白名单（可选）",
        "引导用户将本应用加入电池优化白名单，仅为提升后台存活率，由用户自行决定是否授权，不影响应用核心功能。"
    ),
    LegalSection(
        "网络与隐私",
        "本应用不申请网络（INTERNET）权限，不联网、无账号、不上传任何取件码、短信或通知数据。所有信息仅保存在本机，清除应用数据即彻底删除。点击「抖音主页」「GitHub 仓库」等链接会跳转到系统浏览器，由浏览器接管网络访问。"
    )
)

private val disclaimerSections = listOf(
    LegalSection(
        "应用性质",
        "本应用为个人开发者制作的工具类应用，旨在帮助整理取件码信息，仅供个人学习交流使用。与拼多多、淘宝、菜鸟驿站、近邻宝、微信、QQ 等平台无任何官方关联或授权关系。"
    ),
    LegalSection(
        "识别准确性",
        "取件码、驿站名称与柜号均通过文本规则自动识别，可能受文案格式差异、系统版本或 ROM 限制影响，存在误识别或漏识别的可能。请以驿站、快递柜或快递平台的官方信息为准；重要取件凭证请核对原始短信或通知。"
    ),
    LegalSection(
        "数据处理",
        "本应用所有数据仅存储于用户设备本地，不上传服务器。请自行保管好设备与应用数据；因设备丢失、系统清理、卸载应用或清除数据导致的信息丢失，开发者不承担责任。"
    ),
    LegalSection(
        "第三方服务",
        "通过本应用跳转至拼多多、淘宝、微信、QQ、浏览器等第三方应用或网站后，相关行为受第三方服务条款与隐私政策约束，本应用不对其内容、安全性或可用性负责。"
    ),
    LegalSection(
        "使用责任",
        "用户应遵守所在平台的相关规定，合法使用本应用。因使用本应用产生的任何直接或间接损失，开发者在法律允许范围内不承担责任。本声明如有更新，将以应用内版本为准。"
    )
)

/**
 * 法律与说明文档页：标题 + 分节正文，风格与「功能介绍」一致。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalScreen(doc: LegalDoc, onBack: () -> Unit) {
    val sections = when (doc) {
        LegalDoc.LICENSE -> licenseSections
        LegalDoc.OPEN_SOURCE -> openSourceSections
        LegalDoc.PERMISSIONS -> permissionSections
        LegalDoc.DISCLAIMER -> disclaimerSections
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
                    doc.title,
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
            sections.forEach { section ->
                IosSectionHeader(section.title)
                IosCard {
                    Text(
                        section.body.asRichText(),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(18.dp))
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}
