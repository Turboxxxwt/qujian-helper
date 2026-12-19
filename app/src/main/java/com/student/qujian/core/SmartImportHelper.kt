package com.student.qujian.core

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 进入 App 时的智能导入：
 * 1) 读取剪贴板纯文本；
 * 2) 读取本机最近修改的一张图片（MediaStore），本地 OCR；
 * 3) 用现有 CodeParser 识别取件码，过滤已在待取列表中的码；
 * 4) 生成内容指纹，保证同一批取件码只提示一次，避免每次进 App 反复打扰。
 *
 * 全部解析在本地完成，不联网、不上传剪贴板或图片内容。
 */
object SmartImportHelper {

    /** 已提示/已处理过的内容指纹集合（只存指纹，不存原文） */
    private const val PREF_SEEN = "smart_import_seen"

    /** 指纹最多保留条数，超出后丢弃最旧的，避免无限增长 */
    private const val MAX_SEEN = 100

    enum class Source(val label: String) {
        CLIPBOARD("剪贴板"),
        RECENT_IMAGE("最近图片")
    }

    /**
     * 一条候选取件码：携带解析结果与来源，供确认弹窗展示、去重与入库。
     */
    data class Candidate(
        val id: String,
        val source: Source,
        val result: CodeParser.Result,
        val rawText: String
    )

    /** 当前系统需要申请的图片读取权限 */
    fun imagePermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun hasImagePermission(context: Context): Boolean =
        androidx.core.content.ContextCompat.checkSelfPermission(context, imagePermission()) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    /**
     * 读取剪贴板文本。Android 10+ 仅前台应用可访问，异常时静默返回空串。
     */
    fun readClipboard(context: Context): String = try {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip
        if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).text?.toString()?.trim().orEmpty()
        } else {
            ""
        }
    } catch (_: SecurityException) {
        ""
    } catch (_: Exception) {
        ""
    }

    /**
     * 查询本机最近修改的一张图片的 Uri。无图片或无权限时返回 null。
     */
    fun queryLatestImage(context: Context): Uri? = try {
        val projection = arrayOf(MediaStore.Images.Media._ID)
        val cursor = context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
        )
        cursor?.use {
            if (it.moveToFirst()) {
                val id = it.getLong(it.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    .buildUpon()
                    .appendPath(id.toString())
                    .build()
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
    }

    /**
     * 综合检查剪贴板与最近一张图片，返回可导入的取件码候选。
     * 同一取件码只保留一份（剪贴板优先），已在待取列表中的码直接过滤。
     */
    suspend fun inspect(context: Context): List<Candidate> = withContext(Dispatchers.IO) {
        val found = LinkedHashMap<String, Candidate>()

        // 1) 剪贴板：无需权限，前台即可读取
        val clip = readClipboard(context)
        if (clip.isNotBlank()) {
            for (result in CodeParser.parseAll(clip)) {
                if (alreadyInStore(result.code)) continue
                found.putIfAbsent(
                    result.code,
                    Candidate("clip-${result.code}", Source.CLIPBOARD, result, clip)
                )
            }
        }

        // 2) 最近一张图片：有权限才读，OCR 全程本地
        if (hasImagePermission(context)) {
            val uri = queryLatestImage(context)
            if (uri != null) {
                val results = try {
                    ImageRecognizer.recognizePickups(context, uri)
                } catch (_: Exception) {
                    emptyList()
                }
                for (result in results) {
                    if (alreadyInStore(result.code)) continue
                    found.putIfAbsent(
                        result.code,
                        Candidate("img-${result.code}", Source.RECENT_IMAGE, result, result.code)
                    )
                }
            }
        }

        found.values.toList()
    }

    private fun alreadyInStore(code: String): Boolean =
        PickupStore.pickups.value.any { it.code == code }

    /**
     * 内容指纹：按来源分组、取件码排序后拼接。
     * 同一批取件码无论读取顺序如何，指纹稳定一致，用于去重防打扰。
     */
    fun fingerprint(candidates: List<Candidate>): String = candidates
        .groupBy { it.source }
        .toList()
        .sortedBy { (source, _) -> source.ordinal }
        .joinToString("|") { (source, list) ->
            source.name + ":" + list.map { it.result.code }.sorted().joinToString(",")
        }

    fun isSeen(context: Context, fp: String): Boolean {
        if (fp.isBlank()) return false
        return context.getSharedPreferences("qujian", Context.MODE_PRIVATE)
            .getStringSet(PREF_SEEN, emptySet())?.contains(fp) == true
    }

    fun markSeen(context: Context, fp: String) {
        if (fp.isBlank()) return
        val prefs = context.getSharedPreferences("qujian", Context.MODE_PRIVATE)
        val set = prefs.getStringSet(PREF_SEEN, emptySet())?.toMutableSet() ?: mutableSetOf()
        set.add(fp)
        if (set.size > MAX_SEEN) {
            val trimmed = set.toList().takeLast(MAX_SEEN).toSet()
            prefs.edit().putStringSet(PREF_SEEN, trimmed).apply()
        } else {
            prefs.edit().putStringSet(PREF_SEEN, set).apply()
        }
    }
}
