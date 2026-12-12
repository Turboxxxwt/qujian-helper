package com.student.qujian.ui

import com.student.qujian.ui.BouncyIconButton
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.student.qujian.BuildConfig
import com.student.qujian.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val DOUYIN_URL = "https://v.douyin.com/_I6YwkdV5zw/"
private const val FEEDBACK_EMAIL = "turboxwt@outlook.com"
private const val GITHUB_URL = "https://github.com/Turboxxxwt/TURBOcheck"
private const val AUTHOR_QQ = "2215135631"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit, onLegal: (LegalDoc) -> Unit) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current

    Scaffold(
        snackbarHost = { IosSnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            androidx.compose.foundation.layout.Row(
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
                    "关于APP",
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
            Spacer(Modifier.height(24.dp))

            // 品牌区：图标 + 名称 + 版本
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.mipmap.ic_launcher),
                    contentDescription = "取件助手图标",
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "取件助手",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "版本 ${BuildConfig.VERSION_NAME}",
                    fontSize = 14.sp,
                    color = Subtle
                )
            }

            Spacer(Modifier.height(32.dp))

            IosSectionHeader("作者")
            IosCard {
                IosRow(
                    title = "APP作者:Turboxxxwt",
                    leading = { IosLeadingIcon(Icons.Outlined.Person) }
                )
            }

            Spacer(Modifier.height(24.dp))

            IosSectionHeader("联系")
            IosCard {
                IosRow(
                    title = "作者抖音主页",
                    leading = { IosLeadingIcon(Icons.Outlined.Link) },
                    trailing = { IosChevron() },
                    onClick = {
                        openUrl(context, DOUYIN_URL, "无法打开抖音主页")
                    }
                )
                IosDivider()
                IosRow(
                    title = "APP问题反馈邮箱",
                    leading = { IosLeadingIcon(Icons.Outlined.Email) },
                    trailing = { IosChevron() },
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:$FEEDBACK_EMAIL")
                            putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_EMAIL))
                            putExtra(Intent.EXTRA_SUBJECT, "取件助手 问题反馈")
                        }
                        try {
                            context.startActivity(
                                Intent.createChooser(intent, "发送反馈邮件")
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: ActivityNotFoundException) {
                            scope.launch { snackbar.showSnackbar("未安装邮件应用") }
                        }
                    }
                )
                IosDivider()
                IosRow(
                    title = "GitHub 仓库",
                    leading = { IosLeadingIcon(Icons.Outlined.Code) },
                    trailing = { IosChevron() },
                    onClick = { openUrl(context, GITHUB_URL, "无法打开浏览器") }
                )
                IosDivider()
                IosRow(
                    title = "作者QQ: $AUTHOR_QQ",
                    leading = { IosLeadingIcon(Icons.Outlined.Person) },
                    trailing = { IosChevron() },
                    onClick = { openAuthorQq(context, clipboardManager, scope, snackbar) }
                )
            }

            Spacer(Modifier.height(24.dp))

            IosSectionHeader("说明与声明")
            IosCard {
                IosRow(
                    title = "许可与使用限制",
                    leading = { IosLeadingIcon(Icons.Outlined.Description) },
                    trailing = { IosChevron() },
                    onClick = { onLegal(LegalDoc.LICENSE) }
                )
                IosDivider()
                IosRow(
                    title = "开源软件声明",
                    leading = { IosLeadingIcon(Icons.Outlined.Code) },
                    trailing = { IosChevron() },
                    onClick = { onLegal(LegalDoc.OPEN_SOURCE) }
                )
                IosDivider()
                IosRow(
                    title = "权限与隐私说明",
                    leading = { IosLeadingIcon(Icons.Outlined.Lock) },
                    trailing = { IosChevron() },
                    onClick = { onLegal(LegalDoc.PERMISSIONS) }
                )
                IosDivider()
                IosRow(
                    title = "免责声明",
                    leading = { IosLeadingIcon(Icons.Outlined.Gavel) },
                    trailing = { IosChevron() },
                    onClick = { onLegal(LegalDoc.DISCLAIMER) }
                )
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}

/**
 * 跳转 QQ 并打开作者资料卡（可直接加好友）。
 * 优先资料卡 scheme，失败则退回临时会话；都没装 QQ 时复制号码并提示。
 */
private fun openAuthorQq(
    context: android.content.Context,
    clipboardManager: ClipboardManager,
    scope: CoroutineScope,
    snackbar: SnackbarHostState
) {
    val schemes = listOf(
        "mqq://card/show_pslcard?src_type=internal&version=1&uin=$AUTHOR_QQ&card_type=person",
        "mqq://im/chat?chat_type=wpa&uin=$AUTHOR_QQ&version=1&src_type=web"
    )
    var opened = false
    for (scheme in schemes) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(scheme)).apply {
                setPackage("com.tencent.mobileqq")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            opened = true
            break
        } catch (_: ActivityNotFoundException) {
            // 未安装 QQ 或该 scheme 不受理，尝试下一个
        } catch (_: Exception) {
            // 同样回退
        }
    }
    if (!opened) {
        clipboardManager.setText(AnnotatedString(AUTHOR_QQ))
        scope.launch { snackbar.showSnackbar("未安装QQ，已复制作者QQ：$AUTHOR_QQ") }
    }
}

private fun openUrl(context: android.content.Context, url: String, error: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: ActivityNotFoundException) {
        android.widget.Toast.makeText(context, error, android.widget.Toast.LENGTH_SHORT).show()
    }
}
