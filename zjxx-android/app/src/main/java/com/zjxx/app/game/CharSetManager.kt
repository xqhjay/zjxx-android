package com.zjxx.app.game

import android.content.Context
import android.net.Uri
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
 * @param id        字符集唯一标识（文件名作为ID）
 * @param name      字符集显示名称
 * @param chars     字符列表
 * @param isBuiltIn 是否为内置字集
 */
data class CharSet(
    val id: String,
    val name: String,
    val chars: List<String>,
    val isBuiltIn: Boolean = false
)

/**
 * 字符集管理器
 *
 * 从 assets/data/ 目录加载内置字符集，
 * 从 filesDir/charsets/ 目录加载自定义字符集，
 * 支持创建、编辑、删除、重置字符集。
 */
class CharSetManager(private val context: Context) {

    private var charSets: Map<String, CharSet> = emptyMap()
    private var activeCharSetId: String? = null
    private var builtInCharSets: Map<String, CharSet> = emptyMap() // 保存内置字集原始数据

    /** 获取当前活跃字符集 */
    fun getActiveCharSet(): CharSet? {
        return activeCharSetId?.let { charSets[it] }
    }

    /** 获取当前活跃字符列表 */
    fun getActiveChars(): List<String> {
        return getActiveCharSet()?.chars ?: emptyList()
    }

    /** 获取所有已加载的字符集（按创建时间排序） */
    fun getAllCharSets(): List<CharSet> = charSets.values.toList()

    /** 获取内置字集 */
    fun getBuiltInCharSets(): List<CharSet> = builtInCharSets.values.toList()

    /** 获取自定义字集 */
    fun getCustomCharSets(): List<CharSet> = charSets.values.filter { !it.isBuiltIn }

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
                val charSet = parseCharSetJson(fileName, jsonStr, isBuiltIn = true)
                if (charSet != null) {
                    loadedSets[charSet.id] = charSet
                }
            } catch (_: Exception) {
                // 跳过无法解析的文件
            }
        }

        // 保存内置字集原始数据
        builtInCharSets = loadedSets

        // 如果当前活跃字符集不在加载结果中，自动选择第一个
        if (activeCharSetId == null || !charSets.containsKey(activeCharSetId)) {
            activeCharSetId = charSets.keys.firstOrNull()
        }
    }

    /**
     * 解析单个字符集 JSON（兼容原始Web项目格式）
     */
    private fun parseCharSetJson(fileName: String, jsonStr: String, isBuiltIn: Boolean = false): CharSet? {
        return try {
            val json = Json.parseToJsonElement(jsonStr).jsonObject
            val title = json["title"]?.jsonPrimitive?.content ?: fileName
            val wordsArray = json["words"]?.jsonArray
            val words = wordsArray?.map { it.jsonPrimitive.content } ?: emptyList()
            CharSet(id = fileName, name = title, chars = words, isBuiltIn = isBuiltIn)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * 从 filesDir/charsets/ 加载自定义字符集
     */
    suspend fun loadCustomCharSets() = withContext(Dispatchers.IO) {
        val charsetsDir = File(context.filesDir, "charsets")
        if (!charsetsDir.exists()) return@withContext

        val files = charsetsDir.listFiles { f -> f.extension == "json" } ?: return@withContext
        val currentSets = charSets.toMutableMap()

        for (file in files) {
            try {
                val jsonStr = file.readText()
                val charSet = parseCharSetJson(file.name, jsonStr, isBuiltIn = false)
                if (charSet != null) {
                    currentSets[charSet.id] = charSet
                }
            } catch (_: Exception) {
            }
        }
        charSets = currentSets
    }

    /**
     * 合并内置字集和自定义字集
     */
    suspend fun mergeCharSets() = withContext(Dispatchers.IO) {
        charSets = builtInCharSets + charSets.filterValues { !it.isBuiltIn }

        // 如果当前活跃字符集不在加载结果中，自动选择第一个
        if (activeCharSetId == null || !charSets.containsKey(activeCharSetId)) {
            activeCharSetId = charSets.keys.firstOrNull()
        }
    }

    /**
     * 创建新字符集
     * @return 新字符集的ID，失败返回null
     */
    suspend fun createCharSet(name: String, chars: List<String>): String? = withContext(Dispatchers.IO) {
        if (name.isBlank() || chars.isEmpty()) return@withContext null

        val fileName = "custom_${System.currentTimeMillis()}.json"
        val titleEscaped = name.replace("\\", "\\\\").replace("\"", "\\\"")
        val wordsJson = chars.joinToString(", ") { word ->
            val escaped = word.replace("\\", "\\\\").replace("\"", "\\\"")
            "\"$escaped\""
        }
        val jsonStr = """{"title": "$titleEscaped", "words": [$wordsJson]}"""

        val file = File(context.filesDir, "charsets/$fileName")
        file.parentFile?.mkdirs()
        try {
            file.writeText(jsonStr)
            val charSet = CharSet(id = fileName, name = name, chars = chars, isBuiltIn = false)
            charSets = charSets + (fileName to charSet)
            activeCharSetId = fileName
            fileName
        } catch (_: Exception) {
            null
        }
    }

    /**
     * 更新字符集
     * @return 是否更新成功
     */
    suspend fun updateCharSet(id: String, name: String, chars: List<String>): Boolean = withContext(Dispatchers.IO) {
        val existing = charSets[id] ?: return@withContext false
        if (name.isBlank() || chars.isEmpty()) return@withContext false

        if (existing.isBuiltIn) {
            // 内置字集：保存到自定义目录（覆盖副本）
            val fileName = "edited_${id}"
            val titleEscaped = name.replace("\\", "\\\\").replace("\"", "\\\"")
            val wordsJson = chars.joinToString(", ") { word ->
                val escaped = word.replace("\\", "\\\\").replace("\"", "\\\"")
                "\"$escaped\""
            }
            val jsonStr = """{"title": "$titleEscaped", "words": [$wordsJson]}"""

            val file = File(context.filesDir, "charsets/$fileName")
            file.parentFile?.mkdirs()
            try {
                file.writeText(jsonStr)
                val updatedCharSet = CharSet(id = fileName, name = name, chars = chars, isBuiltIn = false)
                charSets = charSets + (fileName to updatedCharSet)
                if (activeCharSetId == id) {
                    activeCharSetId = fileName
                }
                true
            } catch (_: Exception) {
                false
            }
        } else {
            // 自定义字集：直接更新文件
            val file = File(context.filesDir, "charsets/$id")
            if (!file.exists()) return@withContext false

            val titleEscaped = name.replace("\\", "\\\\").replace("\"", "\\\"")
            val wordsJson = chars.joinToString(", ") { word ->
                val escaped = word.replace("\\", "\\\\").replace("\"", "\\\"")
                "\"$escaped\""
            }
            val jsonStr = """{"title": "$titleEscaped", "words": [$wordsJson]}"""

            try {
                file.writeText(jsonStr)
                val updatedCharSet = CharSet(id = id, name = name, chars = chars, isBuiltIn = false)
                charSets = charSets + (id to updatedCharSet)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    /**
     * 删除字符集
     * @return 是否删除成功
     */
    suspend fun deleteCharSet(id: String): Boolean = withContext(Dispatchers.IO) {
        val existing = charSets[id] ?: return@withContext false
        if (existing.isBuiltIn) return@withContext false // 内置字集不能删除

        val file = File(context.filesDir, "charsets/$id")
        if (file.exists()) {
            try {
                file.delete()
                charSets = charSets - id
                if (activeCharSetId == id) {
                    activeCharSetId = charSets.keys.firstOrNull()
                }
                true
            } catch (_: Exception) {
                false
            }
        } else {
            charSets = charSets - id
            if (activeCharSetId == id) {
                activeCharSetId = charSets.keys.firstOrNull()
            }
            true
        }
    }

    /**
     * 重置内置字集为默认状态
     * @return 是否重置成功
     */
    suspend fun resetBuiltInCharSet(id: String): Boolean = withContext(Dispatchers.IO) {
        val original = builtInCharSets[id] ?: return@withContext false

        // 删除编辑后的副本
        val editedFile = File(context.filesDir, "charsets/edited_$id")
        if (editedFile.exists()) {
            editedFile.delete()
        }

        // 删除自定义版本
        val customFile = File(context.filesDir, "charsets/$id")
        if (customFile.exists()) {
            customFile.delete()
        }

        // 更新内存中的数据
        charSets = charSets - id
        if (activeCharSetId == id || activeCharSetId == "edited_$id") {
            activeCharSetId = id
        }
        true
    }

    /**
     * 从文件内容创建字符集
     * @param uri 文件URI
     * @return 解析出的字符列表，失败返回null
     */
    suspend fun parseCharSetFromFile(uri: Uri): List<String>? = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val content = inputStream.bufferedReader().use { it.readText() }
            parseWordsFromText(content)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * 从文本内容解析字符列表
     */
    fun parseWordsFromText(content: String): List<String> {
        return content
            .replace(",", "\n")
            .replace("，", "\n")
            .replace(" ", "\n")
            .replace("\t", "\n")
            .split("\n", "\r\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.length == 1 }
    }
}
