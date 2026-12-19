package com.student.qujian.ui

import com.student.qujian.ui.BouncyIconButton
import com.student.qujian.ui.BouncyTextButton
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.QrCode
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 书籍的一节 */
private data class BookSection(val title: String, val body: String)

/** 书籍的一章 */
private data class BookChapter(
    val number: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val sections: List<BookSection>
)

/** 功能介绍的全部章节：像一本书一样，先目录后详情 */
private val BOOK = listOf(
    BookChapter(
        1, "身份码快捷入口", "拼多多 / 菜鸟 / 微信扫一扫，一步直达", Icons.Outlined.QrCode,
        listOf(
            BookSection("首页一键直达", "「身份码」板块提供拼多多、菜鸟驿站、微信扫一扫三个入口。点击拼多多或菜鸟，直接打开对应平台的取件身份码页面；点击微信扫一扫，会尝试唤起微信的扫一扫功能。若系统无法一步直达，App 会打开微信并给出明确指引：点击右上角「+」→ 扫一扫，继续扫码取件。"),
            BookSection("桌面长按入口", "长按桌面上的取件助手图标，可看到三个快捷入口：拼多多身份码、淘宝身份码、微信扫一扫。采用静态声明与动态注册双通道，适配华为、荣耀、小米、红米、OPPO、一加、realme、vivo、iQOO 等所有主流安卓 ROM。动态注册在每次回到前台时自动刷新，避免国产系统回收动态快捷方式后入口消失。"),
            BookSection("使用场景", "到驿站前先打开身份码，排队时出示二维码，取件更快。常见场景：拼多多/淘宝包裹到菜鸟驿站后，直接用对应身份码扫码开柜。"
            )
        )
    ),
    BookChapter(
        2, "取件码自动识别", "通知 + 短信双通道，本地智能解析", Icons.Outlined.AutoAwesome,
        listOf(
            BookSection("通知读取", "开启系统通知使用权后，所有来源的取件通知都会自动解析——不设应用白名单，近邻宝、微信、快递 App 等来源同样识别。收到通知的瞬间即可提取取件码，但不会直接入库，而是先暂存为待确认项，等你进入 App 后逐条核对、勾选导入，防止识别错误。入口在「设置 → 取件来源 → 通知读取」。"),
            BookSection("短信读取", "授权后通过「静态广播 + ContentObserver」双通道监听新短信。国产 ROM 常拦截或延迟第三方静态广播，ContentObserver 直接观察系统短信数据库，只要 App 进程在就能补上漏掉的取件码。后台识别到的短信取件码同样先暂存待确认，进 App 后由你核对导入；主动扫描与手动导入则直接入库。"),
            BookSection("智能解析", "按关键词与置信度提取取件码，自动过滤手机号、订单号、日期时间等噪声；对 OCR 常见的全角数字、拆字关键词、数字被空格切开、O/0 混淆等变体做了归一化处理。支持拼多多、淘宝、京东、菜鸟、丰巢、近邻宝、韵达、中通、圆通、申通、顺丰等平台，三段货架码（004-6-6007）与近邻宝书名号两段码（0899-5113）均可识别，还能提取快递公司与快递单号。"),
            BookSection("三级定位", "取件码自动附带三级位置：区域（室外快递柜 / 室内货架区）→ 柜组（5号柜 / 009货架）→ 柜号层位（D23 / 2排3070）。到件后按位置提示就能快速找到包裹，不必逐个翻找。")
        )
    ),
    BookChapter(
        3, "手动获取取件码", "扫描历史、图片识别、粘贴导入", Icons.Outlined.Image,
        listOf(
            BookSection("扫描短信", "首页顶部短信按钮可扫描最近 1 天、3 天或 7 天的历史取件短信，也能指定某个历史日期之前一次性补扫。系统短信解析后自动去重，已入库的取件码不会重复加入。适合找回被 ROM 拦截或遗漏的取件码。"),
            BookSection("图片识别", "点击首页图片按钮，可从相册一次选择多张取件短信或取件码截图，逐张本地 OCR 识别后批量导入。全程离线完成，不联网、不上传。识别支持多张图中相同取件码自动去重，进度实时可见。"),
            BookSection("智能导入", "每次进入 App 时，自动读取剪贴板内容与本机最近一张图片，本地识别其中的取件码后弹窗提示，可逐条勾选导入或整体忽略。同一批内容只提示一次，已在待取列表中的码不会重复提醒，未同意的取件码不会被悄悄入库。识别全程在本机完成，剪贴板与图片内容不联网、不上传；仅首次读取图片时申请一次权限，拒绝后仍可使用剪贴板识别。"),
            BookSection("导入短信", "点击首页「导入短信」，直接粘贴一条或多条短信（用空行分隔），逐条解析入库。适合手动补录从别处复制来的取件短信，无需授予短信权限。")
        )
    ),
    BookChapter(
        4, "取件管理", "分组、完成、复制、分享、日志", Icons.Outlined.CheckCircleOutline,
        listOf(
            BookSection("智能分组", "取件码按「区域 → 柜组 → 柜号层位」三级分类展示，位置按数字自然排序（2号柜排在10号柜前），到件后按分组快速定位包裹。"),
            BookSection("完成取件", "点击条目右侧的对勾，会先弹出确认卡片显示取件码与位置，确认后才完成取件并归档到取件日志；底部提示条可立即撤销，误点也不怕。已取消左滑误触完成。"),
            BookSection("一键分享", "每条取件码右侧有分享按钮，也可在「取件码」标题栏点「分享全部」。通过系统分享面板发给好友，内容仅含取件码、位置与快递公司，不含商品信息、快递单号和原始短信，帮室友代取更安心。"),
            BookSection("长按复制", "长按任意取件码即可复制到剪贴板，方便在驿站出示或粘贴到其它应用。"),
            BookSection("取件日志", "完成取件的历史记录按时间倒序展示，长按单条可删除，也支持一键清空。新取件码入库时会自动比对日志，对曾取过的码提示「曾取过 · 请核对」，避免重复取件。")
        )
    ),
    BookChapter(
        5, "自定义识别规则", "自己教 App 认识新的短信模板", Icons.AutoMirrored.Outlined.Rule,
        listOf(
            BookSection("为什么需要", "各家驿站和快递柜的短信模板千差万别，内置规则无法穷举。自定义规则让你不必等 App 更新，自己就能解决某类短信识别不出的问题。"),
            BookSection("从示例生成", "粘贴一条识别失败的短信原文，填入其中正确的取件码，App 会自动提炼紧邻取件码的关键词作为锚点，生成识别规则并实时预览能否抓回该码。之后同模板短信都能识别。"),
            BookSection("管理与优先级", "规则支持启用/停用开关、编辑、删除，全部保存在本机。用户规则置信度高于所有内置规则，同类文案以你的规则为准；即使短信里没有「取件」等关键词也能识别。"),
            BookSection("高级模式", "懂正则的用户可开启高级模式，直接编辑正则表达式（第 1 个括号捕获取件码），做更精细的匹配。入口在「设置 → 识别规则」。")
        )
    ),
    BookChapter(
        6, "后台实时守护", "不打开 App 也能识别取件码", Icons.Outlined.Shield,
        listOf(
            BookSection("守护机制", "开启后通过前台常驻服务提升进程优先级，让通知监听与短信监听在后台持续工作。支持开机自启、回到前台自动补拉，显著提升国产 ROM 上的后台存活率。"),
            BookSection("常驻通知", "守护开启时通知栏显示常驻提示，只显示待取包裹数量，不展示具体取件码，避免锁屏或下拉通知栏时泄露取件信息。点击通知直达取件助手查看取件码，也可在通知栏直接点「关闭守护」。入口在「设置 → 取件来源 → 后台识别保持功能」。"),
            BookSection("电池优化白名单", "国产 ROM 的电池优化会冻结后台进程。提供一键跳转到各品牌的后台高耗电/自启动/省电策略设置页（适配华为、荣耀、小米、OPPO、一加、vivo、三星、魅族等），加入白名单后后台识别更稳定。"),
            BookSection("退出行为", "从主界面退出只关闭界面、从最近任务移除卡片，不会停止后台守护——后台识别能力独立于界面继续运行。")
        )
    ),
    BookChapter(
        7, "桌面小组件", "不打开 App 也能看待取数量", Icons.Outlined.Widgets,
        listOf(
            BookSection("显示内容", "桌面小组件显示待取包裹数量与最近三条取件码，点击整张卡片可直接打开取件助手。数据随取件码增删实时刷新，进程重建或回到前台也会同步。"),
            BookSection("添加方法", "在桌面空白处长按 → 添加小组件/插件 → 找到「取件助手」拖到桌面。ColorOS（OPPO/一加/realme）：桌面双指捏合 → 添加插件 → 取件助手；其他国产系统：桌面编辑模式 → 添加小组件 → 取件助手。"),
            BookSection("系统适配", "采用标准安卓小组件机制，兼容原生系统及 ColorOS、EMUI、MIUI、FuntouchOS 等主流 ROM，支持 2×2 与 4×2 网格、拖动调整大小，并提供深色模式配色。")
        )
    ),
    BookChapter(
        8, "外观、隐私与关于", "主题切换、纯本地存储、版本信息", Icons.Outlined.Lock,
        listOf(
            BookSection("外观模式", "「设置 → 外观」可切换跟随系统、浅色模式、深色模式，切换即时生效并记忆选择。深色模式采用 iOS 系统色板，状态栏图标明暗自动适配。"),
            BookSection("设置板块", "设置按功能分块：功能介绍、外观、更新公告、取件日志、识别规则为一组；取件来源独立管理通知/短信读取与后台守护；关于APP 置于最后。各子页返回都回到设置页。"),
            BookSection("纯本地存储", "所有取件码、日志、识别规则只保存在手机本地，无账号、不联网、不上传、不备份。清除应用数据即彻底删除。OCR 识别与规则解析全部在设备本地完成。"),
            BookSection("更新公告与关于", "版本升级后首次进入自动弹出更新公告并标注作者；关于页提供作者抖音、QQ、反馈邮箱、开源仓库入口，以及开源软件声明、权限与隐私说明、免责声明、许可与使用限制等文档。")
        )
    )
)

/**
 * 功能介绍：像一本书一样，先显示目录，点击章节跳转到详情，详情可返回目录。
 * 内容全面详细，覆盖身份码、自动识别、手动获取、取件管理、自定义规则、
 * 后台守护、桌面组件、外观与隐私全部功能。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureIntroScreen(onBack: () -> Unit) {
    var chapter by remember { mutableStateOf<Int?>(null) }

    // 在章节详情时，系统返回键先回到目录
    BackHandler(enabled = chapter != null) { chapter = null }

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
                BouncyIconButton(onClick = { if (chapter != null) chapter = null else onBack() }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = Accent)
                }
                Text(
                    if (chapter == null) "功能介绍" else BOOK[chapter!!].title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = chapter,
            transitionSpec = {
                val forward = targetState != null && initialState == null
                if (forward) {
                    (slideInHorizontally { it } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 3 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it } + fadeOut())
                }
            },
            label = "feature-book"
        ) { idx ->
            if (idx == null) {
                BookCatalog(
                    modifier = Modifier.padding(padding),
                    onOpen = { chapter = it }
                )
            } else {
                BookChapterDetail(
                    modifier = Modifier.padding(padding),
                    chapter = BOOK[idx],
                    onPrev = { if (idx > 0) chapter = idx - 1 },
                    onNext = { if (idx < BOOK.lastIndex) chapter = idx + 1 },
                    hasPrev = idx > 0,
                    hasNext = idx < BOOK.lastIndex
                )
            }
        }
    }
}

/** 目录页：书籍封面 + 章节列表 */
@Composable
private fun BookCatalog(modifier: Modifier, onOpen: (Int) -> Unit) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        // 书籍封面
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(vertical = 30.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Accent, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("取件助手使用指南", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            Text("从入门到精通 · 完整功能手册", fontSize = 13.sp, color = Subtle)
            Spacer(Modifier.height(4.dp))
            Text("共 ${BOOK.size} 章 · 点击目录可跳转阅读", fontSize = 12.sp, color = Subtle)
        }

        Spacer(Modifier.height(24.dp))
        IosSectionHeader("目录")
        IosCard {
            BOOK.forEachIndexed { i, ch ->
                if (i > 0) IosDivider()
                IosRow(
                    title = "${ch.number}. ${ch.title}",
                    leading = {
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Accent.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(ch.icon, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
                        }
                    },
                    trailing = { IosChevron() },
                    onClick = { onOpen(i) },
                    minHeight = 60.dp
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "小提示：阅读章节时，顶部标题栏或系统返回键都可回到目录；章末可翻到上一章或下一章。",
            fontSize = 12.sp, color = Subtle, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        )
        Spacer(Modifier.height(40.dp))
    }
}

/** 章节详情页：章节标题 + 各小节正文 + 上下章翻页 */
@Composable
private fun BookChapterDetail(
    modifier: Modifier,
    chapter: BookChapter,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    hasPrev: Boolean,
    hasNext: Boolean
) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(chapter.icon, contentDescription = null, tint = Accent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("第 ${chapter.number} 章", fontSize = 12.sp, color = Subtle, fontWeight = FontWeight.Medium)
                Text(chapter.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(chapter.subtitle, fontSize = 14.sp, color = Subtle)
        Spacer(Modifier.height(20.dp))

        IosCard {
            chapter.sections.forEachIndexed { i, section ->
                if (i > 0) IosDivider()
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) {
                    Text(section.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Accent)
                    Spacer(Modifier.height(8.dp))
                    Text(section.body, fontSize = 14.sp, lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BouncyTextButton(onClick = onPrev, enabled = hasPrev) {
                Text("← 上一章", color = if (hasPrev) Accent else Subtle, fontSize = 14.sp)
            }
            BouncyTextButton(onClick = onNext, enabled = hasNext) {
                Text("下一章 →", color = if (hasNext) Accent else Subtle, fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}
