package com.jisuanyusuiji.toolbox.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jisuanyusuiji.toolbox.R
import com.jisuanyusuiji.toolbox.data.*

@Composable
fun HomeScreen(onOpenTool: (String) -> Unit, onSearch: () -> Unit, onSettings: () -> Unit) {
    var filter by rememberSaveable { mutableStateOf("全部") }
    var favorites by remember { mutableStateOf(Prefs.favorites()) }
    var recents by remember { mutableStateOf(Prefs.recents()) }
    val categories = ToolCategory.entries
    val colors = MaterialTheme.colorScheme
    val grid = rememberLazyGridState()
    val groups = listOf("全部", "新增", "收藏", "最近") + categories.map { it.title }
    val visible = when (filter) {
        "全部" -> ToolRegistry.all
        "新增" -> ToolRegistry.all.takeLast(20)
        "收藏" -> favorites.mapNotNull(ToolRegistry::byId)
        "最近" -> recents.mapNotNull(ToolRegistry::byId)
        else -> ToolRegistry.all.filter { it.category.title == filter }
    }
    Scaffold { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(Modifier.padding(start = 16.dp, top = 8.dp, end = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Surface(onClick = onSearch, shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceContainerHighest, modifier = Modifier.weight(1f)) {
                    Row(Modifier.padding(horizontal = 16.dp).heightIn(min = 50.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Search, null, tint = colors.primary)
                        Spacer(Modifier.width(10.dp))
                        Text("搜索工具、算式或单位换算", style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "设置") }
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(groups) { label ->
                    FilterChip(selected = label == filter, onClick = {
                        filter = label
                        grid.requestScrollToItem(0)
                    }, label = { Text(label) }, shape = RoundedCornerShape(14.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.primary, selectedLabelColor = colors.onPrimary
                        ))
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp), state = grid,
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filter == "全部") {
                    item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)), contentAlignment = Alignment.CenterStart) {
                            Image(painterResource(R.drawable.home_sky), null,
                                Modifier.matchParentSize(), contentScale = ContentScale.Crop, alignment = Alignment.CenterEnd)
                            Column(Modifier.fillMaxWidth(0.61f).heightIn(min = 118.dp).padding(18.dp),
                                verticalArrangement = Arrangement.Center) {
                                Text("小温工具箱", fontWeight = FontWeight.ExtraBold, color = Color(0xFFF5FAFF),
                                    fontSize = 25.sp, letterSpacing = 0.5.sp)
                                Spacer(Modifier.height(6.dp))
                                Text("${ToolRegistry.all.size} 个工具   /   v${com.jisuanyusuiji.toolbox.BuildConfig.VERSION_NAME}",
                                    color = Color(0xFF7EDFFF), style = MaterialTheme.typography.labelLarge)
                                Text("作者：温景淇", color = Color(0xFFB2C8E2), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    val quick = (favorites + recents + listOf("casio_calc", "level", "timer", "pipeline", "vocab", "unit_converter", "qr_code"))
                        .distinct().take(12).mapNotNull(ToolRegistry::byId)
                    item(key = "quick", span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(quick, key = { it.id }) { tool ->
                                Surface(onClick = { onOpenTool(tool.id) }, color = colors.surfaceContainerHighest,
                                    shape = RoundedCornerShape(18.dp)) {
                                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Image(painterResource(tool.iconRes), null, Modifier.size(28.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(tool.name, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
                if (visible.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(painterResource(if (filter == "收藏") R.drawable.art_favorite else R.drawable.art_brand), null, Modifier.size(78.dp))
                        Text(if (filter == "收藏") "点工具旁的星标，常用工具会出现在这里" else "还没有使用记录", Modifier.padding(16.dp))
                        Button(onClick = { filter = "全部" }) { Text("浏览全部工具") }
                    }
                }
                val sections = if (filter == "全部") categories.map { it.title to ToolRegistry.byCategory(it) }
                    else listOf(filter to visible)
                sections.forEach { (title, tools) ->
                    if (tools.isNotEmpty()) item(key = "title$title", span = { GridItemSpan(maxLineSpan) }) {
                        Row(Modifier.heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text("  ${tools.size}", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                            if (title == "最近") {
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { Prefs.clearRecents(); recents = emptyList() }) { Text("清空最近使用") }
                            }
                        }
                    }
                    items(tools, key = { it.id }) { tool ->
                        Surface(onClick = { onOpenTool(tool.id) }, color = colors.surfaceContainerHighest,
                            shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = .55f))) {
                            Column(Modifier.padding(start = 14.dp, top = 10.dp, end = 8.dp, bottom = 14.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Image(painterResource(tool.iconRes), null, Modifier.size(46.dp))
                                    Spacer(Modifier.weight(1f))
                                    val saved = tool.id in favorites
                                    IconButton(onClick = {
                                        Prefs.toggleFavorite(tool.id)
                                        favorites = Prefs.favorites()
                                    }) { com.jisuanyusuiji.toolbox.ui.components.FavoriteIcon(saved, tool.name) }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(tool.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(3.dp))
                                Text(tool.desc, Modifier.padding(end = 6.dp), style = MaterialTheme.typography.bodySmall,
                                    minLines = 2, maxLines = 2, color = colors.onSurfaceVariant, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
