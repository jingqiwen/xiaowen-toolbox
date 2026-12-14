package com.jisuanyusuiji.toolbox.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.jisuanyusuiji.toolbox.tools.calc.*
import com.jisuanyusuiji.toolbox.ui.components.CopyButton
import com.jisuanyusuiji.toolbox.ui.components.SectionCard
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jisuanyusuiji.toolbox.data.ToolRegistry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(onOpenTool: (String) -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(Unit) { focus.requestFocus() }
    androidx.compose.runtime.LaunchedEffect(query) { list.scrollToItem(0) }
    val results = remember(query) {
        val terms = query.lowercase().trim().split(Regex("""\s+"""))
        ToolRegistry.all.filter { tool ->
            val haystack = listOf(tool.name, tool.category.title, tool.desc, tool.id, aliases[tool.id].orEmpty()).joinToString(" ").lowercase()
            terms.all { it in haystack }
        }.sortedByDescending { it.name.contains(query.trim(), true) }
    }
    val answer = remember(query) {
        val q = query.trim().removeSuffix("=")
        quickConversion(q) ?: if (!q.contains(Regex("""\d\s+\d""")) && q.any(Char::isDigit) && q.any { it in "+-×÷*/^!%²³()π" })
            CalcExpr.evaluate(q).value?.let(::prettyNumber) else null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("全局搜索") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("‹ 返回") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(180) },
                trailingIcon = { if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("清除") } },
                label = { Text("名称、关键词、算式、单位") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp).focusRequester(focus),
                singleLine = true
            )
            LazyColumn(
                state = list,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (answer != null) item {
                    SectionCard("快速结果 · 三角函数使用弧度") {
                        Text(answer, style = MaterialTheme.typography.headlineSmall)
                        CopyButton(answer)
                    }
                }
                if (query.isBlank()) item {
                    SectionCard("试一试") {
                        Row {
                            listOf("5英尺转米", "2^8+1", "图片 压缩").forEach { sample ->
                                TextButton(onClick = { query = sample }) { Text(sample) }
                            }
                        }
                    }
                }
                items(results, key = { it.id }) { tool ->
                    Card(onClick = { onOpenTool(tool.id) }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp)) {
                            Image(painterResource(tool.iconRes), null, Modifier.size(42.dp))
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(tool.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${tool.category.title} · ${tool.desc}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (results.isEmpty() && answer == null) {
                    item { Text("试试更短的关键词，或输入 1GB转MiB、(23+7)×4", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}

private val aliases = mapOf(
    "casio_calc" to "fx991cw fx999cn casio 卡西欧 计算器 微积分 进制 逻辑 不等式 牛顿 solver",
    "casio_pro" to "fx999cn 电子表格 回归 平均数 方差 标准差 统计 计算器",
    "graph_2d" to "函数 画图 曲线 坐标 图形计算器",
    "graph_3d" to "三维 3d 曲面 图形计算器",
    "unit_converter" to "存储 容量 时间 公斤 角度 温度 长度 压力 力 速度 功率 英寸 面积 频率 能量",
    "vocab" to "六级 四级 英语 英文 记忆 复习 单词 cet4 cet6",
    "qr_code" to "扫码 识别 二维码 生成 qr",
    "aa_split" to "平摊 聚餐 分账 账单 均分",
    "fuel" to "汽车 汽油 百公里 加油",
    "picker" to "抽人 抽奖 名单",
    "notes" to "记事本 笔记 便签",
    "id_photo" to "报名照 证件照片 寸照",
    "color_picker" to "吸管 取色器 调色板"
)
