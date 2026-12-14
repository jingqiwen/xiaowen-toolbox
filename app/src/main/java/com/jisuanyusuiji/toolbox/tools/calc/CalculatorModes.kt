package com.jisuanyusuiji.toolbox.tools.calc

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.jisuanyusuiji.toolbox.data.ToolRegistry
import com.jisuanyusuiji.toolbox.ui.components.*

private val modes = linkedMapOf(
    "科学键盘" to "casio_calc", "统计" to "casio_pro", "回归" to "research_plot",
    "函数表格" to "graph_2d", "电子表格" to "matrix", "变量存储" to "casio_pro",
    "区间求根" to "equation", "多项式" to "equation", "方程与方程组" to "equation",
    "位运算" to "base_converter", "复数分析" to "scientific_calc", "矩阵与线性方程组" to "matrix",
    "向量" to "geometry", "函数绘图" to "graph_2d", "三维曲面" to "graph_3d",
    "概率分布" to "probability", "分数" to "fraction", "进制转换" to "base_converter",
    "比例" to "ratio", "单位换算" to "unit_converter", "科学常数" to "constants",
    "几何" to "geometry", "金融年金" to "annuity", "掷骰试验" to "dice", "抛币试验" to "coin",
    "数据直方图" to "histogram", "随机数" to "random_number", "二维码" to "qr_code"
)
private val professional = setOf("回归", "统计", "电子表格", "变量存储", "向量", "函数表格")

@Composable
internal fun ModeMenu(onSelect: (String) -> Unit, onClose: () -> Unit) {
    AlertDialog(onDismissRequest = onClose, title = { Text("计算模式") }, text = {
        Column {
            var query by remember { mutableStateOf("") }
            LabeledField(query, { query = it }, "搜索模式")
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(modes.entries.filter { it.key.contains(query.trim()) || (it.key == "多项式" && query == "不等式") }) { (title, id) ->
                    TextButton(onClick = { onSelect(title) }, Modifier.fillMaxWidth()) {
                        Image(painterResource(ToolRegistry.byId(id)!!.iconRes), null, Modifier.size(34.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(if (title == "多项式") "多项式方程与不等式" else title, Modifier.weight(1f))
                        Text("›")
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = onClose) { Text("关闭") } })
}

@Composable
internal fun ModeContent(mode: String, change: () -> Unit, exit: () -> Unit) {
    BackHandler(onBack = exit)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = exit) { Text("‹ 科学键盘") }
            Text(mode, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = change) { Text("切换") }
        }
        Box(Modifier.weight(1f)) {
            key(mode) {
                when (mode) {
                    "概率分布" -> com.jisuanyusuiji.toolbox.tools.probability.ProbabilityTool("分布计算")
                    in professional -> CasioProTool(mode)
                    "区间求根", "多项式", "位运算", "复数分析" -> SolverPanel(mode)
                    else -> ToolRegistry.byId(modes.getValue(mode))!!.screen()
                }
            }
        }
    }
}

@Composable
private fun SolverPanel(mode: String) {
    var field by remember { mutableStateOf(when (mode) {
        "多项式" -> "1, 0, -5, 0, 4"
        "位运算" -> "FF"
        "复数分析" -> "(1+2i)*(3-4i)"
        else -> "cos(x)=x"
    }) }
    var second by remember { mutableStateOf(if (mode == "位运算") "0F" else "0") }
    var third by remember { mutableStateOf("1") }
    var op by remember { mutableStateOf(if (mode == "位运算") "AND" else "=") }
    var radix by remember { mutableStateOf(16) }
    var result by remember(field, second, third, op, radix) { mutableStateOf("") }
    var error by remember(field, second, third, op, radix) { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            when (mode) {
                "多项式" -> {
                    Text("输入一至四次多项式的降幂系数，缺项补 0。只求实根，重复的根只列一次。")
                    LabeledField(field, { field = it }, "如 x⁴ − 5x² + 4")
                    ChoiceChips(listOf("=", ">", "<", "≥", "≤"), op, { op = it }, { "$it 0" })
                }
                "位运算" -> {
                    Text("32 位补码 · 输入进制")
                    ChoiceChips(listOf(2, 8, 10, 16), radix, { radix = it }, { it.toString() })
                    LabeledField(field, { field = it }, "A")
                    ChoiceChips(listOf("AND", "OR", "XOR", "XNOR", "NOT", "NEG"), op, { op = it }, { it })
                    if (op != "NOT" && op != "NEG") LabeledField(second, { second = it }, "B")
                }
                "复数分析" -> LabeledField(field, { field = it }, "复数四则运算（虚数单位 i）")
                else -> {
                    Text("用二分法求区间内的一个实根。函数须连续，两端函数值异号，角度用弧度。")
                    LabeledField(field, { field = it }, "方程或 f(x)")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LabeledField(second, { second = it }, "左端点", Modifier.weight(1f))
                        LabeledField(third, { third = it }, "右端点", Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                error = ""
                result = runCatching {
                    when (mode) {
                        "位运算" -> bitResult(field, second, radix, op)
                        "复数分析" -> complexReport(field)
                        "多项式" -> {
                            val poly = Polynomial(field.trim().split(Regex("""[,，\s]+""")).map { it.toDouble() })
                            if (op == "=") poly.roots().joinToString("\n") { "x ≈ " + prettyNumber(it) }.ifEmpty { "没有实根" }
                            else poly.inequality(op)
                        }
                        else -> "x ≈ " + prettyNumber(solveInterval(field, second.toDouble(), third.toDouble()))
                    }
                }.getOrElse {
                    error = if (it is NumberFormatException) "请检查数字格式" else it.message ?: "请检查输入"
                    ""
                }
            }, Modifier.fillMaxWidth()) { Text("计算") }
            ErrorText(error)
        }
        if (result.isNotEmpty()) SectionCard("结果") {
            ResultText(result)
            CopyButton(result)
        }
    }
}
