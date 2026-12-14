package com.jisuanyusuiji.toolbox.tools.calc

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jisuanyusuiji.toolbox.tools.graph.GraphParser
import com.jisuanyusuiji.toolbox.ui.components.ChoiceChips
import com.jisuanyusuiji.toolbox.ui.components.ErrorText
import com.jisuanyusuiji.toolbox.ui.components.InfoRow
import com.jisuanyusuiji.toolbox.ui.components.LabeledField
import com.jisuanyusuiji.toolbox.ui.components.ResultText
import com.jisuanyusuiji.toolbox.ui.components.SectionCard
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt
import java.math.BigDecimal
import java.math.RoundingMode

/** 数值显示：最多保留两位小数、不显示多余的 0；极小/极大数使用科学计数法。 */
internal fun fmtNum(v: Double): String {
    if (v.isNaN()) return "NaN"
    if (v.isInfinite()) return if (v > 0) "∞" else "-∞"
    return prettyNumber(v)
}

private data class UnitGroup(val name: String, val units: List<Pair<String, Double>>)

private val UNIT_GROUPS = listOf(
    UnitGroup("长度", listOf("米 m" to 1.0, "千米 km" to 1000.0, "厘米 cm" to 0.01, "毫米 mm" to 0.001, "英寸 in" to 0.0254, "英尺 ft" to 0.3048, "英里 mi" to 1609.344, "海里 nmi" to 1852.0)),
    UnitGroup("质量", listOf("千克 kg" to 1.0, "克 g" to 0.001, "毫克 mg" to 1e-6, "吨 t" to 1000.0, "斤" to 0.5, "磅 lb" to 0.45359237, "盎司 oz" to 0.028349523)),
    UnitGroup("面积", listOf("平方米 m²" to 1.0, "平方千米 km²" to 1e6, "平方厘米 cm²" to 1e-4, "公顷 ha" to 1e4, "亩" to 2000.0 / 3.0, "英亩 acre" to 4046.8564224)),
    UnitGroup("体积", listOf("立方米 m³" to 1.0, "升 L" to 0.001, "毫升 mL" to 1e-6, "立方厘米 cm³" to 1e-6, "加仑 gal(US)" to 0.003785411784)),
    UnitGroup("速度", listOf("米/秒 m/s" to 1.0, "千米/时 km/h" to 1.0 / 3.6, "英里/时 mph" to 0.44704, "节 kn" to 0.514444)),
    UnitGroup("压力", listOf("帕 Pa" to 1.0, "千帕 kPa" to 1000.0, "兆帕 MPa" to 1e6, "巴 bar" to 1e5, "标准大气压 atm" to 101325.0, "毫米汞柱 mmHg" to 133.322)),
    UnitGroup("能量", listOf("焦耳 J" to 1.0, "千焦 kJ" to 1000.0, "卡 cal" to 4.184, "千卡 kcal" to 4184.0, "瓦时 Wh" to 3600.0, "千瓦时 kWh" to 3.6e6)),
    UnitGroup("功率", listOf("瓦 W" to 1.0, "千瓦 kW" to 1000.0, "马力 hp" to 745.7, "千卡/时 kcal/h" to 1.163))
)

@Composable
fun CasioProTool(initialMode: String = "统计") {
    var mode by remember { mutableStateOf(initialMode) }
    var text by remember { mutableStateOf("1,2,3,4,5,6,7,8,9,10") }
    var text2 by remember { mutableStateOf("1,2\n2,4\n3,6\n4,8\n5,10") }
    var secondExpr by remember { mutableStateOf("") }
    var expr by remember { mutableStateOf("x^2") }
    var p1 by remember { mutableStateOf("1") }
    var p2 by remember { mutableStateOf("10") }
    var p3 by remember { mutableStateOf("1") }
    var result by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var error by remember { mutableStateOf("") }

    fun nums(s: String): List<Double> =
        Regex("-?\\d+(\\.\\d+)?([eE][-+]?\\d+)?").findAll(s).mapNotNull { it.value.toDoubleOrNull() }.toList()

    fun calcStats() {
        val v = nums(text)
        if (v.size < 2) throw IllegalArgumentException("至少输入两个数字")
        val m = v.sum() / v.size
        val sampleVar = v.sumOf { (it - m) * (it - m) } / (v.size - 1)
        val popVar = v.sumOf { (it - m) * (it - m) } / v.size
        val sorted = v.sorted()
        fun q(p: Double): Double {
            val pos = (sorted.size - 1) * p
            val lo = pos.toInt(); val hi = (lo + 1).coerceAtMost(sorted.size - 1)
            return sorted[lo] * (1 - (pos - lo)) + sorted[hi] * (pos - lo)
        }
        result = listOf(
            "样本数 n" to "${v.size}",
            "平均值 x̄" to fmtNum(m),
            "总体方差 σ²" to fmtNum(popVar),
            "总体标准差 σ" to fmtNum(sqrt(popVar)),
            "样本方差 s²" to fmtNum(sampleVar),
            "样本标准差 s" to fmtNum(sqrt(sampleVar)),
            "标准误 SEM" to fmtNum(sqrt(sampleVar / v.size)),
            "最小值" to fmtNum(sorted.first()),
            "Q1" to fmtNum(q(0.25)),
            "中位数" to fmtNum(q(0.5)),
            "Q3" to fmtNum(q(0.75)),
            "最大值" to fmtNum(sorted.last()),
            "极差" to fmtNum(sorted.last() - sorted.first())
        )
    }

    fun linfit(x: List<Double>, y: List<Double>): DoubleArray {
        val n = x.size
        val mx = x.sum() / n; val my = y.sum() / n
        val sxx = x.sumOf { (it - mx) * (it - mx) }
        val sxy = x.indices.sumOf { (x[it] - mx) * (y[it] - my) }
        require(sxx > 0) { "自变量不能完全相同" }
        val b = sxy / sxx
        val a = my - b * mx
        val ssTot = y.sumOf { (it - my) * (it - my) }
        val ssRes = y.indices.sumOf { val p = a + b * x[it]; (y[it] - p) * (y[it] - p) }
        val r2 = if (ssTot < 1e-12) 1.0 else 1 - ssRes / ssTot
        return doubleArrayOf(a, b, r2)
    }

    fun calcRegression(regMode: String) {
        val pairs = text2.lines().filter { it.isNotBlank() }.mapIndexed { i, line ->
            val values = line.trim().split(Regex("""[\s,，;；]+""")).map { it.toDoubleOrNull() }
            require(values.size == 2 && values.all { it != null && it.isFinite() }) { "第 ${i+1} 行需要两个有效数字" }
            values[0]!! to values[1]!!
        }
        require(pairs.size >= (if (regMode.startsWith("二次")) 3 else 2)) { "数据不足，二次回归至少需要 3 组，其他回归至少 2 组" }
        val x = pairs.map { it.first }; val y = pairs.map { it.second }
        if (regMode.startsWith("幂") || regMode.startsWith("对数")) require(x.all { it > 0 }) { "x 必须为正" }
        if (regMode.startsWith("幂") || regMode.startsWith("指数")) require(y.all { it > 0 }) { "y 必须为正" }
        when (regMode) {
            "反比 y=a+b/x" -> {
                require(x.none { it == 0.0 }) { "反比模型的 x 不能为 0" }
                val f = linfit(x.map { 1 / it }, y)
                result = listOf("a" to fmtNum(f[0]), "b" to fmtNum(f[1]), "R²" to fmtNum(f[2]))
            }
            "指数 y=a·b^x" -> {
                val f = linfit(x, y.map { ln(it) })
                result = listOf("a" to fmtNum(exp(f[0])), "b" to fmtNum(exp(f[1])), "对数空间 R²" to fmtNum(f[2]))
            }
            "线性 y=a+bx" -> {
                val f = linfit(x, y)
                result = listOf("a（截距）" to fmtNum(f[0]), "b（斜率）" to fmtNum(f[1]), "R²" to fmtNum(f[2]))
            }
            "二次 y=a+bx+cx²" -> {
                val n = x.size
                val sx = x.sum(); val sx2 = x.sumOf { it * it }; val sx3 = x.sumOf { it * it * it }; val sx4 = x.sumOf { it.pow(4) }
                val sy = y.sum(); val sxy = x.indices.sumOf { x[it] * y[it] }; val sx2y = x.indices.sumOf { x[it] * x[it] * y[it] }
                val m = arrayOf(
                    doubleArrayOf(n.toDouble(), sx, sx2, sy),
                    doubleArrayOf(sx, sx2, sx3, sxy),
                    doubleArrayOf(sx2, sx3, sx4, sx2y)
                )
                for (i in 0..2) {
                    var pivot = i
                    for (j in i + 1..2) if (abs(m[j][i]) > abs(m[pivot][i])) pivot = j
                    require(abs(m[pivot][i]) > 1e-14) { "数据不足以确定二次曲线" }
                    val t = m[i]; m[i] = m[pivot]; m[pivot] = t
                    for (j in i + 1..2) {
                        val f = m[j][i] / m[i][i]
                        for (k in i..3) m[j][k] -= f * m[i][k]
                    }
                }
                val c2 = m[2][3] / m[2][2]
                val b2 = (m[1][3] - m[1][2] * c2) / m[1][1]
                val a2 = (m[0][3] - m[0][1] * b2 - m[0][2] * c2) / m[0][0]
                val my = y.sum() / n
                val ssTot = y.sumOf { (it - my) * (it - my) }
                val ssRes = x.indices.sumOf { val p = a2 + b2 * x[it] + c2 * x[it] * x[it]; (y[it] - p) * (y[it] - p) }
                result = listOf("a" to fmtNum(a2), "b" to fmtNum(b2), "c" to fmtNum(c2), "R²" to fmtNum(if (ssTot < 1e-12) 1.0 else 1 - ssRes / ssTot))
            }
            "指数 y=a·e^(bx)" -> {
                val ly = y.map { ln(it) }
                val f = linfit(x, ly)
                result = listOf("a" to fmtNum(exp(f[0])), "b" to fmtNum(f[1]), "R²" to fmtNum(f[2]))
            }
            "对数 y=a+b·ln(x)" -> {
                val lx = x.map { ln(it) }
                val f = linfit(lx, y)
                result = listOf("a" to fmtNum(f[0]), "b" to fmtNum(f[1]), "R²" to fmtNum(f[2]))
            }
            else -> {
                val lx = x.map { ln(it) }; val ly = y.map { ln(it) }
                val f = linfit(lx, ly)
                result = listOf("a" to fmtNum(exp(f[0])), "b（指数）" to fmtNum(f[1]), "R²" to fmtNum(f[2]))
            }
        }
    }

    fun calcTable() {
        val start = p1.toDoubleOrNull() ?: throw IllegalArgumentException("起始 x 无效")
        val end = p2.toDoubleOrNull() ?: throw IllegalArgumentException("结束 x 无效")
        val step = p3.toDoubleOrNull() ?: throw IllegalArgumentException("步长无效")
        val count = (end - start) / step
        require(step.isFinite() && count in 0.0..499.00000001) { "检查步长方向和范围，最多 500 行" }
        val both = secondExpr.isNotBlank()
        result = (0..kotlin.math.floor(count + 1e-10).toInt()).map { i ->
            val x = start + i * step
            fun eval(s: String) = runCatching {
                val y = GraphParser(s) { if (it == "x") x else null }.parse()
                if (y.isFinite()) fmtNum(y) else "无定义"
            }.getOrDefault("无定义")
            fmtNum(x) to (eval(expr) + if (both) "   |   " + eval(secondExpr) else "")
        }
        require(result.any { !it.second.startsWith("无定义") }) { "请检查 f(x) 及其定义域" }
    }

    fun calcVector(op: String) {
        val a = nums(p1)
        val b = nums(p2)
        if (a.size < 2) throw IllegalArgumentException("向量 A 至少需要 2 个分量（示例：1,2,3 或 (1,2,3)）")
        if (op != "模长 |A|" && op != "单位向量 A/|A|" && b.size < 2) {
            throw IllegalArgumentException("向量 B 至少需要 2 个分量（示例：4,5,6）")
        }
        require(a.size <= 3 && a.all { it.isFinite() }) { "向量 A 仅支持二维或三维" }
        if (op !in listOf("模长 |A|", "单位向量 A/|A|")) {
            require(a.size == b.size && b.all { it.isFinite() }) { "两个向量的维数必须相同" }
        }
        if (op == "夹角" || op == "单位向量 A/|A|") require(a.any { it != 0.0 } && (op != "夹角" || b.any { it != 0.0 })) { "零向量没有方向" }
        fun dot(u: List<Double>, v: List<Double>) = u.indices.sumOf { u[it] * v.getOrElse(it) { 0.0 } }
        fun norm(u: List<Double>) = sqrt(u.sumOf { it * it })
        fun vecText(u: List<Double>) = "(" + u.joinToString(", ") { fmtNum(it) } + ")"
        fun add(): List<Double> = a.indices.map { a[it] + b.getOrElse(it) { 0.0 } }
        fun sub(): List<Double> = a.indices.map { a[it] - b.getOrElse(it) { 0.0 } }
        fun angleText(): String {
            val cosT = (dot(a, b) / (norm(a) * norm(b))).coerceIn(-1.0, 1.0)
            return fmtNum(Math.toDegrees(kotlin.math.acos(cosT))) + "°"
        }
        fun crossOrNull(): List<Double>? = if (a.size >= 3 && b.size >= 3) {
            listOf(
                a[1] * b[2] - a[2] * b[1],
                a[2] * b[0] - a[0] * b[2],
                a[0] * b[1] - a[1] * b[0]
            )
        } else null

        result = when (op) {
            "全部结果" -> buildList {
                add("A" to vecText(a))
                add("B" to vecText(b))
                add("|A|" to fmtNum(norm(a)))
                add("|B|" to fmtNum(norm(b)))
                add("A + B" to vecText(add()))
                add("A − B" to vecText(sub()))
                add("A·B（点积）" to fmtNum(dot(a, b)))
                add("A 的单位向量" to if (norm(a) == 0.0) "无定义" else vecText(a.map { it / norm(a) }))
                add("A、B 夹角" to angleText())
                crossOrNull()?.let { add("A×B（叉积）" to vecText(it)) }
            }
            "A + B" -> listOf("A+B" to vecText(add()))
            "A − B" -> listOf("A−B" to vecText(sub()))
            "点积 A·B" -> listOf("A·B" to fmtNum(dot(a, b)))
            "模长 |A|" -> listOf("|A|" to fmtNum(norm(a)), "|B|" to if (b.size >= 2) fmtNum(norm(b)) else "—")
            "单位向量 A/|A|" -> listOf("A 的单位向量" to vecText(a.map { it / norm(a) }))
            "夹角" -> {
                val cosT = dot(a, b) / (norm(a) * norm(b))
                listOf("cosθ" to fmtNum(cosT), "θ" to angleText())
            }
            else -> {
                val cross = crossOrNull() ?: throw IllegalArgumentException("叉积需要 3 维向量")
                listOf("A×B" to vecText(cross))
            }
        }
    }

    fun calcInequality(op: String) {
        val a = p1.toDoubleOrNull() ?: throw IllegalArgumentException("a 无效")
        val b = p2.toDoubleOrNull() ?: throw IllegalArgumentException("b 无效")
        val c = p3.toDoubleOrNull() ?: throw IllegalArgumentException("c 无效")
        val greater = op.contains(">") || op.contains("≥")   // 解集在“大于”一侧
        val strict = !op.contains("≥") && !op.contains("≤")   // 是否为严格不等式

        if (a == 0.0) {
            if (b == 0.0) {
                val holds = if (greater) c > 0 else c < 0
                result = listOf("这是一次（退化）不等式" to if (holds) "解集：全体实数 R" else "解集：空集 ∅")
                return
            }
            val r = -c / b
            val ans = when {
                b > 0 && greater -> if (strict) "x > ${fmtNum(r)}" else "x ≥ ${fmtNum(r)}"
                b > 0 -> if (strict) "x < ${fmtNum(r)}" else "x ≤ ${fmtNum(r)}"
                greater -> if (strict) "x < ${fmtNum(r)}" else "x ≤ ${fmtNum(r)}"
                else -> if (strict) "x > ${fmtNum(r)}" else "x ≥ ${fmtNum(r)}"
            }
            result = listOf("这是一次不等式（a=0）" to "解集：$ans")
            return
        }

        val delta = b * b - 4 * a * c
        val eps = 1e-12
        val r1 = if (delta > -eps) (-b - sqrt(maxOf(delta, 0.0))) / (2 * a) else Double.NaN
        val r2 = if (delta > -eps) (-b + sqrt(maxOf(delta, 0.0))) / (2 * a) else Double.NaN
        val lo = minOf(r1, r2)
        val hi = maxOf(r1, r2)

        val ans = when {
            delta < -eps -> if (a > 0) {
                if (greater) "全体实数 R（开口向上且恒大于 0）" else "空集 ∅（开口向上，恒大于 0）"
            } else {
                if (greater) "空集 ∅（开口向下，恒小于 0）" else "全体实数 R（开口向下且恒小于 0）"
            }
            delta <= eps -> {
                val r = -b / (2 * a)
                if (a > 0) {
                    when {
                        greater -> if (strict) "x ≠ ${fmtNum(r)}" else "全体实数 R"
                        else -> if (strict) "空集 ∅" else "x = ${fmtNum(r)}"
                    }
                } else {
                    when {
                        greater -> if (strict) "空集 ∅" else "x = ${fmtNum(r)}"
                        else -> if (strict) "x ≠ ${fmtNum(r)}" else "全体实数 R"
                    }
                }
            }
            else -> {
                val between = if (strict) "${fmtNum(lo)} < x < ${fmtNum(hi)}" else "${fmtNum(lo)} ≤ x ≤ ${fmtNum(hi)}"
                val outside = if (strict) "x < ${fmtNum(lo)} 或 x > ${fmtNum(hi)}" else "x ≤ ${fmtNum(lo)} 或 x ≥ ${fmtNum(hi)}"
                if (a > 0) (if (greater) outside else between) else (if (greater) between else outside)
            }
        }
        result = listOf(
            "判别式 Δ = b²-4ac" to fmtNum(delta),
            "对应方程 ax²+bx+c=0 的根" to when {
                delta < -eps -> "无实根"
                delta <= eps -> "x₁ = x₂ = ${fmtNum(-b / (2 * a))}"
                else -> "x₁ = ${fmtNum(lo)}，x₂ = ${fmtNum(hi)}"
            },
            "解集（直接答案）" to ans
        )
    }

    val modes = listOf("统计", "回归", "函数表格", "电子表格", "常量表", "单位换算", "向量", "二次不等式", "变量存储")

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionCard(title = "fx-999 专业模式") {
            ChoiceChips(modes, mode, { mode = it; result = emptyList(); error = "" }, { it })
        }

        when (mode) {
            "统计" -> SectionCard(title = "列表式统计（逗号/空格分隔）") {
                LabeledField(text, { text = it }, "数据", singleLine = false, minLines = 4)
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    error = ""
                    result = emptyList()
                    try { calcStats() } catch (e: Exception) { error = e.message ?: "错误" }
                }, modifier = Modifier.fillMaxWidth()) { Text("计算统计量") }
            }
            "回归" -> SectionCard(title = "回归分析（每行一组 x,y）") {
                LabeledField(text2, { text2 = it }, "数据", singleLine = false, minLines = 4)
                Spacer(Modifier.height(8.dp))
                regTypes.forEach { type ->
                    Button(onClick = {
                        error = ""
                        result = emptyList()
                        try { calcRegression(type) } catch (e: Exception) { error = e.message ?: "错误" }
                    }, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) { Text(type) }
                }
            }
            "函数表格" -> SectionCard(title = "函数表格 f(x)") {
                LabeledField(expr, { expr = it }, "f(x) 表达式")
                LabeledField(secondExpr, { secondExpr = it }, "g(x) 表达式（可选）")
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledField(p1, { p1 = it }, "起始 x", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    LabeledField(p2, { p2 = it }, "结束 x", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                }
                LabeledField(p3, { p3 = it }, "步长", keyboardType = KeyboardType.Decimal)
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    error = ""
                    result = emptyList()
                    try { calcTable() } catch (e: Exception) { error = e.message ?: "错误" }
                }, modifier = Modifier.fillMaxWidth()) { Text("生成表格") }
            }
            "常量表" -> SectionCard(title = "科学常数表（共 ${com.jisuanyusuiji.toolbox.tools.knowledge.ScienceConstants.all.size} 条）") {
                Text(
                    "提示：完整带搜索的常量表在【学习查询 → 科学常量表】里。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                com.jisuanyusuiji.toolbox.tools.knowledge.ScienceConstants.all
                    .groupBy { it.group }
                    .forEach { (groupName, list) ->
                        Text(
                            groupName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                        list.forEach { c ->
                            InfoRow("${c.name}（${c.symbol}）", "${c.value} ${c.unit}")
                        }
                    }
            }
            "电子表格" -> SpreadsheetSection()
            "单位换算" -> UnitConversionSection()
            "向量" -> SectionCard(title = "二维/三维向量") {
                LabeledField(p1, { p1 = it }, "向量 A（可写 1,2,3、(1,2,3)、1 2 3）")
                LabeledField(p2, { p2 = it }, "向量 B（如 4,5,6；只算 |A| / 单位向量时可留空）")
                Spacer(Modifier.height(6.dp))
                Text(
                    "支持逗号、空格、括号、负号与小数，例如 A = (1, -2.5, 3)；直接点“全部结果”一次算出所有量。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                listOf("全部结果", "A + B", "A − B", "点积 A·B", "模长 |A|", "单位向量 A/|A|", "叉积 A×B", "夹角").forEach { op ->
                    Button(onClick = {
                        error = ""
                        result = emptyList()
                        try { calcVector(op) } catch (e: Exception) { error = e.message ?: "错误" }
                    }, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) { Text(op) }
                }
            }
            "二次不等式" -> SectionCard(title = "一元二次不等式 ax²+bx+c（直接给解集）") {
                LabeledField(p1, { p1 = it }, "a（二次项系数）", keyboardType = KeyboardType.Decimal)
                LabeledField(p2, { p2 = it }, "b（一次项系数）", keyboardType = KeyboardType.Decimal)
                LabeledField(p3, { p3 = it }, "c（常数项）", keyboardType = KeyboardType.Decimal)
                Spacer(Modifier.height(6.dp))
                Text(
                    "点下面的不等号即可直接得到解集（自动判断 Δ 与开口方向，a=0 时按一次不等式处理）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                listOf("ax²+bx+c > 0", "ax²+bx+c < 0", "ax²+bx+c ≥ 0", "ax²+bx+c ≤ 0").forEach { op ->
                    Button(onClick = {
                        error = ""
                        try { calcInequality(op) } catch (e: Exception) { error = e.message ?: "错误" }
                    }, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) { Text(op) }
                }
            }
            else -> VariableStoreSection()
        }

        ErrorText(error)
        if (result.isNotEmpty() && mode != "单位换算") {
            SectionCard(title = "结果") {
                com.jisuanyusuiji.toolbox.ui.components.CopyButton(result.joinToString("\n") { "${it.first}\t${it.second}" })
                result.forEach { (k, v) -> InfoRow(if (k.isBlank()) "" else "$k：", v) }
            }
        }
    }
}

private val regTypes = listOf("线性 y=a+bx", "二次 y=a+bx+cx²", "指数 y=a·e^(bx)", "对数 y=a+b·ln(x)", "幂函数 y=a·x^b", "反比 y=a+b/x", "指数 y=a·b^x")

@Composable
private fun SpreadsheetSection() {
    val cols = listOf("A", "B", "C", "D", "E")
    val rows = 45
    val cells = remember { mutableStateMapOf<String, String>() }
    var computed by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var error by remember { mutableStateOf("") }
    fun ref(c: Int, r: Int) = "${cols[c]}${r + 1}"

    fun evalCell(ref: String, cache: MutableMap<String, Double>, visiting: MutableSet<String>): Double? {
        cache[ref]?.let { return it }
        if (!visiting.add(ref)) throw IllegalArgumentException("循环引用：$ref")
        try {
            val raw = cells[ref]?.trim().orEmpty()
            if (raw.isEmpty()) return null
            val value = if (!raw.startsWith("=")) {
                raw.toDoubleOrNull() ?: throw IllegalArgumentException("$ref 不是数字：$raw")
            } else {
                var expr = raw.substring(1)
                val rangeRegex = Regex("(SUM|AVERAGE|MIN|MAX|COUNT)\\(\\$?([A-E])\\$?(\\d+):\\$?([A-E])\\$?(\\d+)\\)", RegexOption.IGNORE_CASE)
                expr = rangeRegex.replace(expr) { m ->
                    val fn = m.groupValues[1].uppercase()
                    val c1 = cols.indexOf(m.groupValues[2].uppercase()); val r1 = m.groupValues[3].toInt() - 1
                    val c2 = cols.indexOf(m.groupValues[4].uppercase()); val r2 = m.groupValues[5].toInt() - 1
                    require(r1 in 0 until rows && r2 in 0 until rows) { "引用超出第 1 至 45 行" }
                    val values = mutableListOf<Double>()
                    for (c in minOf(c1, c2)..maxOf(c1, c2)) {
                        for (r in minOf(r1, r2)..maxOf(r1, r2)) {
                            evalCell(ref(c, r), cache, visiting)?.let { values.add(it) }
                        }
                    }
                    val res = when (fn) {
                        "SUM" -> values.sum()
                        "AVERAGE" -> if (values.isEmpty()) 0.0 else values.sum() / values.size
                        "MIN" -> values.minOrNull() ?: 0.0
                        "MAX" -> values.maxOrNull() ?: 0.0
                        else -> values.size.toDouble()
                    }
                    res.toString()
                }
                expr = Regex("\\$?([A-E])\\$?(\\d+)").replace(expr) { m ->
                    require(m.groupValues[2].toInt() in 1..rows) { "引用超出第 1 至 45 行" }
                    val target = "${m.groupValues[1]}${m.groupValues[2]}"
                    (evalCell(target, cache, visiting) ?: 0.0).toString()
                }
                val r = CalcExpr.evaluate(expr)
                if (!r.ok || r.value == null) throw IllegalArgumentException("$ref 公式错误：${r.error}")
                r.value
            }
            cache[ref] = value
            return value
        } finally {
            visiting.remove(ref)
        }
    }

    Column {
        SectionCard(title = "电子表格（5 列 × 45 行，支持 =SUM(A1:A5)、=A1+B1*2）") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                Text("行", Modifier.width(40.dp))
                cols.forEach { c -> Text(c, Modifier.width(86.dp), style = MaterialTheme.typography.titleMedium) }
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items((0 until rows).toList()) { r ->
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        Text("${r + 1}", Modifier.width(40.dp), style = MaterialTheme.typography.bodySmall)
                        cols.forEachIndexed { c, name ->
                            val key = ref(c, r)
                            OutlinedTextField(
                                value = cells[key].orEmpty(),
                                onValueChange = { cells[key] = it },
                                modifier = Modifier.width(86.dp).padding(horizontal = 2.dp),
                                singleLine = true
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                error = ""
                try {
                    val cache = mutableMapOf<String, Double>()
                    val results = mutableListOf<Pair<String, String>>()
                    for (refKey in cells.keys) {
                        val v = evalCell(refKey, cache, mutableSetOf())
                        if (v != null) results.add(refKey to fmtNum(v))
                    }
                    computed = results.sortedBy { it.first }
                } catch (e: Exception) {
                    error = e.message ?: "计算错误"
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("计算全部公式") }
        }
        ErrorText(error)
        if (computed.isNotEmpty()) {
            SectionCard(title = "计算结果") {
                computed.take(100).forEach { (k, v) -> InfoRow("$k =", v) }
            }
        }
        Text("支持：四则运算、括号、^、SUM/AVERAGE/MIN/MAX/COUNT、区域 A1:A5、绝对引用 \$A\$1（效果相同）。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun UnitConversionSection() {
    var groupIndex by remember { mutableStateOf(0) }
    var fromIndex by remember { mutableStateOf(0) }
    var toIndex by remember { mutableStateOf(1) }
    var valueText by remember { mutableStateOf("1") }
    var output by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val group = UNIT_GROUPS[groupIndex]

    Column {
        SectionCard(title = "单位换算（${UNIT_GROUPS.size} 类）") {
            ChoiceChips(UNIT_GROUPS.indices.toList(), groupIndex, { groupIndex = it; fromIndex = 0; toIndex = 1 }, { UNIT_GROUPS[it].name })
            Spacer(Modifier.height(8.dp))
            ChoiceChips(group.units.indices.toList(), fromIndex, { fromIndex = it }, { group.units[it].first })
            Spacer(Modifier.height(6.dp))
            ChoiceChips(group.units.indices.toList(), toIndex, { toIndex = it }, { group.units[it].first })
            Spacer(Modifier.height(8.dp))
            LabeledField(valueText, { valueText = it }, "数值", keyboardType = KeyboardType.Decimal)
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                error = ""
                val v = valueText.toDoubleOrNull()
                if (v == null) { error = "数值无效"; return@Button }
                val base = v * group.units[fromIndex].second
                val out = base / group.units[toIndex].second
                output = fmtNum(out)
            }, modifier = Modifier.fillMaxWidth()) { Text("换算") }
        }
        if (output.isNotBlank()) {
            SectionCard(title = "结果") { ResultText("$valueText ${group.units[fromIndex].first} = $output ${group.units[toIndex].first}") }
        }
        ErrorText(error)
    }
}

@Composable
private fun VariableStoreSection() {
    var exprText by remember { mutableStateOf("A+B") }
    val vars = remember { mutableStateMapOf<String, Double>() }
    var slot by remember { mutableStateOf("A") }
    var valueText by remember { mutableStateOf("0") }
    var output by remember { mutableStateOf("") }
    Column {
        SectionCard(title = "变量存储 A~F（可参与表达式）") {
            ChoiceChips(listOf("A", "B", "C", "D", "E", "F"), slot, { slot = it }, { it })
            Spacer(Modifier.height(6.dp))
            LabeledField(valueText, { valueText = it }, "数值", keyboardType = KeyboardType.Decimal)
            Spacer(Modifier.height(6.dp))
            Button(onClick = { valueText.toDoubleOrNull()?.let { vars[slot] = it } }, modifier = Modifier.fillMaxWidth()) { Text("存入 $slot") }
            Spacer(Modifier.height(10.dp))
            LabeledField(exprText, { exprText = it }, "表达式（如 A*B+C）")
            Spacer(Modifier.height(6.dp))
            Button(onClick = {
                output = try {
                    val v = GraphParser(exprText) { name -> vars[name.uppercase()] ?: vars[name] }.parse()
                    fmtNum(v)
                } catch (e: Exception) { "错误：${e.message}" }
            }, modifier = Modifier.fillMaxWidth()) { Text("计算") }
            Spacer(Modifier.height(8.dp))
            vars.forEach { (k, v) -> InfoRow("$k =", fmtNum(v)) }
            if (output.isNotBlank()) Text("结果：$output", fontWeight = FontWeight.Bold)
            Text("提示：变量只保存在本页面，退出后清空。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}
