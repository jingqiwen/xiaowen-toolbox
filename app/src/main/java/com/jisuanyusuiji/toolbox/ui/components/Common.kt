package com.jisuanyusuiji.toolbox.ui.components

import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.res.painterResource
import com.jisuanyusuiji.toolbox.MainActivity
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jisuanyusuiji.toolbox.data.Prefs
import com.jisuanyusuiji.toolbox.data.ToolDef

@Composable
fun FavoriteIcon(saved: Boolean, name: String) {
    if (saved) Image(painterResource(com.jisuanyusuiji.toolbox.R.drawable.art_favorite),
        "取消收藏$name", Modifier.size(22.dp))
    else Icon(Icons.Default.Star, "收藏$name", Modifier.size(21.dp), tint = MaterialTheme.colorScheme.outline.copy(alpha = .52f))
}

private fun pinTool(context: Context, tool: ToolDef) {
    val result = runCatching {
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return@runCatching false
        if (!manager.isRequestPinShortcutSupported) return@runCatching false
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(MainActivity.EXTRA_OPEN_TOOL, tool.id)
        }
        val shortcut = ShortcutInfo.Builder(context, tool.id).setShortLabel(tool.name)
            .setIcon(android.graphics.drawable.Icon.createWithResource(context, tool.iconRes))
            .setIntent(intent).build()
        manager.requestPinShortcut(shortcut, null)
    }.getOrDefault(false)
    if (!result) Toast.makeText(context, "当前桌面无法添加快捷方式", Toast.LENGTH_SHORT).show()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolHost(tool: ToolDef, onBack: () -> Unit) {
    var favorite by remember(tool.id) { mutableStateOf(Prefs.isFavorite(tool.id)) }

    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(false) }
    if (details) AlertDialog(
        onDismissRequest = { details = false },
        icon = { Image(painterResource(tool.iconRes), null, Modifier.size(80.dp)) },
        title = { Text(tool.name) }, text = { Text(tool.desc) },
        confirmButton = { TextButton(onClick = { details = false }) { Text("知道了") } }
    )
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(painterResource(tool.iconRes), null, Modifier.size(36.dp))
                        Text(tool.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
                },
                actions = {
                    IconButton(onClick = { favorite = Prefs.toggleFavorite(tool.id) }) {
                        FavoriteIcon(favorite, tool.name)
                    }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "更多操作") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("添加到桌面") }, onClick = {
                                menu = false
                                pinTool(context, tool)
                            })
                            DropdownMenuItem(text = { Text("工具说明") }, onClick = { menu = false; details = true })
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding).imePadding()
        ) {
            tool.screen()
        }
    }
}

@Composable
fun SectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            if (title != null) {
                Text(
                    title.replaceFirst(Regex("""^[^\p{L}\p{N}（(]+\s+"""), ""),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
    }
}

@Composable
fun LabeledField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        singleLine = singleLine,
        minLines = if (singleLine) 1 else minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
    )
}

@Composable
fun Stepper(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        FilledTonalButton(
            onClick = { if (value > range.first) onChange(value - 1) },
            modifier = Modifier.size(48.dp),
            contentPadding = PaddingValues(0.dp),
            enabled = value > range.first
        ) { Text("−", fontSize = 18.sp) }
        Text(
            "$value",
            modifier = Modifier.widthIn(min = 44.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        FilledTonalButton(
            onClick = { if (value < range.last) onChange(value + 1) },
            modifier = Modifier.size(48.dp),
            contentPadding = PaddingValues(0.dp),
            enabled = value < range.last
        ) { Text("+", fontSize = 18.sp) }
    }
}

/** 单选按钮组（可横向滚动）。 */
@Composable
fun <T> ChoiceChips(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            if (option == selected) {
                Button(
                    onClick = { onSelect(option) },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) { Text(label(option)) }
            } else {
                OutlinedButton(
                    onClick = { onSelect(option) },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) { Text(label(option)) }
            }
        }
    }
}

@Composable
fun CopyButton(text: String, enabled: Boolean = text.isNotBlank(), modifier: Modifier = Modifier, label: String = "复制") {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(text) { copied = false }
    LaunchedEffect(copied) {
        if (copied) {
            kotlinx.coroutines.delay(1600)
            copied = false
        }
    }
    OutlinedButton(
        onClick = {
            clipboard.setText(AnnotatedString(text))
            copied = true
        },
        enabled = enabled,
        modifier = modifier
    ) { Text(if (copied) "已复制" else label) }
}

@Composable
fun ShareButton(text: String, title: String = "分享文本", modifier: Modifier = Modifier) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = { shareText(context, text, title) },
        enabled = text.isNotBlank(),
        modifier = modifier
    ) { Text("分享") }
}

fun shareText(context: Context, text: String, title: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, title))
}

@Composable
fun ResultText(text: String, modifier: Modifier = Modifier) {
    androidx.compose.foundation.text.selection.SelectionContainer {
        Text(
            text,
            modifier = modifier,
            style = MaterialTheme.typography.bodyLarge,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun ErrorText(text: String, modifier: Modifier = Modifier) {
    if (text.isNotBlank()) {
        Text(
            text,
            modifier = modifier,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

/** 点击后弹出选项列表的选择框。 */
@Composable
fun SelectorField(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var show by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Surface(
            onClick = { show = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Text(
                value,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }

    if (show) {
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text("选择$label") },
            text = {
                Column {
                    var query by remember { mutableStateOf("") }
                    if (options.size >= 7) LabeledField(query, { query = it }, "搜索选项")
                    val filtered = options.filter { it.contains(query.trim(), ignoreCase = true) }
                    if (filtered.isEmpty()) Text("没有匹配项", Modifier.padding(12.dp))
                    LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(filtered) { option ->
                        TextButton(
                            onClick = {
                                onSelect(option)
                                show = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (option == value) "✓  $option" else option, modifier = Modifier.fillMaxWidth()) }
                    }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { show = false }) { Text("关闭") } }
        )
    }
}

/** 一行 “标签：值” 的结果展示。 */
@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.size(8.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}
