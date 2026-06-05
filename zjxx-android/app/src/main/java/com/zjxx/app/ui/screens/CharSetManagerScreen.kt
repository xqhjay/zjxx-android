package com.zjxx.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zjxx.app.game.CharSet

/**
 * 字集管理界面
 *
 * @param charSets 所有字集列表
 * @param currentCharSetId 当前选中的字集ID
 * @param onCharSetSelected 选择字集
 * @param onCreateCharSet 创建新字集
 * @param onEditCharSet 编辑字集
 * @param onDeleteCharSet 删除字集
 * @param onResetCharSet 重置内置字集
 * @param onBack 返回
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharSetManagerScreen(
    charSets: List<CharSet>,
    currentCharSetId: String?,
    onCharSetSelected: (String) -> Unit,
    onCreateCharSet: (String, List<String>) -> Unit,
    onEditCharSet: (String, String, List<String>) -> Unit,
    onDeleteCharSet: (String) -> Unit,
    onResetCharSet: (String) -> Unit,
    onBack: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCharSet by remember { mutableStateOf<CharSet?>(null) }
    var showDeleteConfirm by remember { mutableStateOf<CharSet?>(null) }

    val accentColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val backgroundColor = MaterialTheme.colorScheme.background

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("字集管理", color = accentColor) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回", tint = accentColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = accentColor,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("新建字集")
            }
        },
        containerColor = backgroundColor
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // 当前选中提示
            val selectedCharSet = charSets.find { it.id == currentCharSetId }
            if (selectedCharSet != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = accentColor.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "当前练习: ${selectedCharSet.name} (${selectedCharSet.chars.size}字)",
                            style = TextStyle(color = accentColor, fontWeight = FontWeight.Medium)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // 字集列表
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(charSets, key = { it.id }) { charSet ->
                    CharSetItem(
                        charSet = charSet,
                        isSelected = charSet.id == currentCharSetId,
                        onSelect = { onCharSetSelected(charSet.id) },
                        onEdit = { editingCharSet = charSet },
                        onDelete = if (!charSet.isBuiltIn) {
                            { showDeleteConfirm = charSet }
                        } else null,
                        onReset = if (charSet.isBuiltIn) {
                            { onResetCharSet(charSet.id) }
                        } else null,
                        accentColor = accentColor,
                        surfaceColor = surfaceColor,
                        textColor = textColor
                    )
                }
            }
        }
    }

    // 新建字集对话框
    if (showCreateDialog) {
        CharSetEditDialog(
            title = "新建字集",
            initialName = "",
            initialChars = emptyList(),
            isBuiltIn = false,
            onDismiss = { showCreateDialog = false },
            onSave = { name, chars ->
                onCreateCharSet(name, chars)
                showCreateDialog = false
            }
        )
    }

    // 编辑字集对话框
    editingCharSet?.let { charSet ->
        CharSetEditDialog(
            title = if (charSet.isBuiltIn) "编辑内置字集" else "编辑字集",
            initialName = charSet.name,
            initialChars = charSet.chars,
            isBuiltIn = charSet.isBuiltIn,
            onDismiss = { editingCharSet = null },
            onSave = { name, chars ->
                onEditCharSet(charSet.id, name, chars)
                editingCharSet = null
            }
        )
    }

    // 删除确认对话框
    showDeleteConfirm?.let { charSet ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            title = { Text("删除字集") },
            text = { Text("确定要删除字集「${charSet.name}」吗？此操作不可撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCharSet(charSet.id)
                        showDeleteConfirm = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun CharSetItem(
    charSet: CharSet,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?,
    onReset: (() -> Unit)?,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) accentColor.copy(alpha = 0.15f) else surfaceColor
        ),
        border = if (isSelected) BorderStroke(2.dp, accentColor) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = charSet.name,
                        style = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) accentColor else textColor
                        )
                    )
                    if (charSet.isBuiltIn) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = accentColor.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "内置",
                                style = TextStyle(fontSize = 10.sp, color = accentColor),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (!charSet.isBuiltIn) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF4CAF50).copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "自定义",
                                style = TextStyle(fontSize = 10.sp, color = Color(0xFF4CAF50)),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${charSet.chars.size}个汉字",
                    style = TextStyle(fontSize = 12.sp, color = textColor.copy(alpha = 0.6f))
                )
            }

            Row {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "编辑",
                        tint = textColor.copy(alpha = 0.7f)
                    )
                }
                if (onReset != null) {
                    IconButton(onClick = onReset) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "重置",
                            tint = accentColor
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "删除",
                            tint = Color.Red.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CharSetEditDialog(
    title: String,
    initialName: String,
    initialChars: List<String>,
    isBuiltIn: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var charsText by remember { mutableStateOf(initialChars.joinToString("")) }
    var tab by remember { mutableStateOf(0) } // 0: 手动输入, 1: 从文件导入

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // 读取文件内容
            // 实际实现需要在ViewModel或Repository中处理
        }
    }

    val accentColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = surfaceColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // 标题
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 名称输入
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("字集名称") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        focusedLabelColor = accentColor
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 切换标签
                TabRow(
                    selectedTabIndex = tab,
                    containerColor = Color.Transparent,
                    contentColor = accentColor
                ) {
                    Tab(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        text = { Text("手动输入") }
                    )
                    Tab(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        text = { Text("从文件导入") }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (tab) {
                    0 -> {
                        // 手动输入汉字
                        OutlinedTextField(
                            value = charsText,
                            onValueChange = { charsText = it },
                            label = { Text("汉字列表（每行一个或逗号分隔）") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp),
                            textStyle = TextStyle(
                                fontSize = 16.sp,
                                lineHeight = 24.sp
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                focusedLabelColor = accentColor
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // 字符统计
                        val parsedChars = charsText
                            .replace(",", "")
                            .replace("，", "")
                            .replace(" ", "")
                            .replace("\n", "")
                            .replace("\t", "")
                            .split("")
                            .filter { it.isNotEmpty() }
                            .distinct()

                        Text(
                            text = "共 ${parsedChars.size} 个不重复的汉字",
                            style = TextStyle(fontSize = 12.sp, color = textColor.copy(alpha = 0.6f))
                        )
                    }
                    1 -> {
                        // 文件导入说明
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.FileOpen,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "支持 .txt 文件",
                                style = TextStyle(color = textColor.copy(alpha = 0.7f))
                            )
                            Text(
                                text = "每行一个汉字或逗号分隔",
                                style = TextStyle(fontSize = 12.sp, color = textColor.copy(alpha = 0.5f))
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { filePicker.launch("text/plain") },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("选择文件")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 按钮行
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("取消")
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                val chars = charsText
                                    .replace(",", "")
                                    .replace("，", "")
                                    .replace(" ", "")
                                    .replace("\n", "\t")
                                    .replace("\t", "")
                                    .split("")
                                    .filter { it.isNotEmpty() }
                                    .distinct()
                                if (chars.isNotEmpty()) {
                                    onSave(name, chars)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = name.isNotBlank() && charsText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                    ) {
                        Text("保存", color = Color.White)
                    }
                }
            }
        }
    }
}
