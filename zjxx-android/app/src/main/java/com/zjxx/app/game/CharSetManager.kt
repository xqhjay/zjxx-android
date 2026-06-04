package com.zjxx.app.game

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * 字符集数据类
 *
 * @param id    字符集唯一标识（文件名作为ID）
 * @param name  字符集显示名称
 * @param chars 字符列表
 */
data class CharSet(
    val id: String,
    val name: String,
    val chars: List<String>
)

/**
 * 字符集管理器
 *
 * 从 assets/data/ 目录加载 JSON 格式的字符集文件，
 * 支持切换当前活跃字符集。
 *
 * JSON 格式示例（与原始Web项目兼容）：
 * ```json
 * {
 *   "title": "常用字500",
 *   "words": ["的", "一", "是", ...],
 *   "wordsPerGroup": 10
 * }
 * ```
 */
class CharSetManager(private val context: Context) {

    private var charSets: Map<String, CharSet> = emptyMap()
    private var activeCharSetId: String? = null

    /** 获取当前活跃字符集 */
    fun getActiveCharSet(): CharSet? {
        return activeCharSetId?.let { charSets[it] }
    }

    /** 获取当前活跃字符列表 */
    fun getActiveChars(): List<String> {
        return getActiveCharSet()?.chars ?: emptyList()
    }

    /** 获取所有已加载的字符集 */
    fun getAllCharSets(): List<CharSet> = charSets.values.toList()

    /** 获取活跃字符集 ID */
    fun getActiveCharSetId(): String? = activeCharSetId

    /**
     * 切换活跃字符集
     *
     * @param id 字符集 ID
     * @return 是否切换成功
     */
    fun switchCharSet(id: String): Boolean {
        return if (charSets.containsKey(id)) {
            activeCharSetId = id
            true
        } else {
            false
        }
    }

    /**
     * 从 assets/data/ 目录加载所有字符集 JSON 文件
     */
    suspend fun loadCharSets(dataDir: String = "data") = withContext(Dispatchers.IO) {
        val assetManager = context.assets
        val manifestFile = "$dataDir/char-sets.json"

        // 读取清单文件获取字符集文件名列表
        val fileNames = try {
            val manifestStream = assetManager.open(manifestFile)
            val manifestJson = manifestStream.bufferedReader().use { it.readText() }
            val json = Json.parseToJsonElement(manifestJson)
            json.jsonArray.map { it.jsonPrimitive.content }
        } catch (e: Exception) {
            // 如果清单不存在，直接扫描目录
            assetManager.list(dataDir)?.filter { it.endsWith(".json") && it != "char-sets.json" } ?: emptyList()
        }

        val loadedSets = mutableMapOf<String, CharSet>()

        for (fileName in fileNames) {
            try {
                val inputStream = assetManager.open("$dataDir/$fileName")
                val jsonStr = inputStream.bufferedReader().use { it.readText() }
                val charSet = parseCharSetJson(fileName, jsonStr)
                if (charSet != null) {
                    loadedSets[charSet.id] = charSet
                }
            } catch (_: Exception) {
                // 跳过无法解析的文件
            }
        }

        charSets = loadedSets

        // 如果当前活跃字符集不在加载结果中，自动选择第一个
        if (activeCharSetId == null || !charSets.containsKey(activeCharSetId)) {
            activeCharSetId = charSets.keys.firstOrNull()
        }
    }

    /**
     * 解析单个字符集 JSON（兼容原始Web项目格式）
     */
    private fun parseCharSetJson(fileName: String, jsonStr: String): CharSet? {
        return try {
            val json = Json.parseToJsonElement(jsonStr).jsonObject
            val title = json["title"]?.jsonPrimitive?.content ?: fileName
            val wordsArray = json["words"]?.jsonArray
            val words = wordsArray?.map { it.jsonPrimitive.content } ?: emptyList()
            CharSet(id = fileName, name = title, chars = words)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * 导入自定义字集
     * @return 导入的字集ID（文件名），失败返回null
     */
    suspend fun importCustomCharSet(context: Context, name: String, words: List<String>): String? = withContext(Dispatchers.IO) {
        val fileName = "custom_${System.currentTimeMillis()}.json"
        // 手动构建JSON字符串，避免序列化问题
        val titleEscaped = name.replace("\\", "\\\\").replace("\"", "\\\"")
        val wordsJson = words.joinToString(", ") { word ->
            val escaped = word.replace("\\", "\\\\").replace("\"", "\\\"")
            "\"$escaped\""
        }
        val jsonStr = """{"title": "$titleEscaped", "words": [$wordsJson]}"""
        val file = File(context.filesDir, "charsets/$fileName")
        file.parentFile?.mkdirs()
        file.writeText(jsonStr)
        fileName
    }

    /**
     * 从 filesDir/charsets/ 加载自定义字集
     */
    suspend fun loadCustomCharSets() = withContext(Dispatchers.IO) {
        val charsetsDir = File(context.filesDir, "charsets")
        if (!charsetsDir.exists()) return@withContext

        val files = charsetsDir.listFiles { f -> f.extension == "json" } ?: return@withContext
        val currentSets = charSets.toMutableMap()

        for (file in files) {
            try {
                val jsonStr = file.readText()
                val charSet = parseCharSetJson(file.name, jsonStr)
                if (charSet != null) {
                    currentSets[charSet.id] = charSet
                }
            } catch (_: Exception) {
            }
        }
        charSets = currentSets
    }
}
