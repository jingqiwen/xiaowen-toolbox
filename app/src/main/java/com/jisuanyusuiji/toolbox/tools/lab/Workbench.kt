package com.jisuanyusuiji.toolbox.tools.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.jisuanyusuiji.toolbox.tools.calc.prettyNumber
import com.jisuanyusuiji.toolbox.ui.components.*
import kotlin.math.*

private data class Experiment(val fields: String, val example: String, val note: String)
private val experiments = mapOf(
    "sale" to Experiment("商品原价（元）|折扣（8.5 表示八五折）|优惠券（元）|满减门槛（元）", "299|8.5|30|200", "分别比较先打折与先减券。满减资格按使用券时的金额判断。"),
    "price" to Experiment("A 总价（元）|A 总量|B 总价（元）|B 总量", "39.9|750|55|1000", "两个包装请使用相同单位，如克、毫升或件。"),
    "electricity" to Experiment("平均功率（W）|每天使用（小时）|电价（元/度）|天数", "80|8|0.56|30", "按平均功率和固定电价估算，不含阶梯计价。"),
    "battery" to Experiment("容量（mAh）|标称电压（V）|负载（W）|转换效率（%）", "10000|3.7|10|85", "假设负载恒定。实际续航也会受温度、电芯老化与截止电压影响。"),
    "ohm" to Experiment("电压 U（V）|电流 I（A）|电阻 R（Ω）|功率 P（W）", "5||1000|", "适用于直流纯电阻电路。只填任意两项，留空另外两项。"),
    "parallel" to Experiment("阻值（Ω），用空格或逗号分隔", "100 220 330", "按理想电阻计算。输入两个或更多正阻值。"),
    "rc" to Experiment("电阻（kΩ）|电容（μF）|阶跃电压（V）", "10|4.7|5", "一阶 RC 电路，从零电压开始充电。曲线显示 0 到 5τ。"),
    "print_size" to Experiment("宽度（px）|高度（px）|打印分辨率（PPI）", "4032|3024|300", "计算原始比例下的纸面尺寸，不包含留白或裁剪。"),
    "distance" to Experiment("起点纬度|起点经度|终点纬度|终点经度", "39.9042|116.4074|31.2304|121.4737", "北纬、东经为正，单位为度。按球面大圆估算，不代表道路里程。"),
    "exposure" to Experiment("原光圈 f/|原快门秒数（可填 1/125）|原 ISO|目标光圈 f/|目标 ISO", "2.8|1/125|100|5.6|400", "以相同场景亮度为前提，保持曝光量对应的画面亮度。")
)

internal fun evaluateProject(id: String, inputs: List<String>): String {
    fun number(s: String): Double {
        val parts = s.trim().split("/")
        val n = when (parts.size) {
            1 -> parts[0].toDouble()
            2 -> parts[0].toDouble() / parts[1].toDouble()
            else -> error("请使用数字或分数")
        }
        require(n.isFinite()) { "请检查输入，分母不能为 0" }
        return n
    }
    fun fmt(v: Double): String {
        require(v.isFinite()) { "结果超出范围" }
        return prettyNumber(v)
    }
    fun money(v: Double): String {
        require(v.isFinite()) { "结果超出范围" }
        return java.math.BigDecimal.valueOf(v).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()
    }
    if (id == "parallel") {
        val rs = inputs.first().trim().split(Regex("""[，,\s]+""")).map(::number)
        require(rs.size >= 2 && rs.all { it > 0 }) { "至少需要两个正阻值" }
        return "串联  ${fmt(rs.sum())} Ω\n并联  ${fmt(1 / rs.sumOf { 1 / it })} Ω"
    }
    if (id == "ohm") {
        val vs = inputs.map { if (it.isBlank()) null else number(it) }
        require(vs.filterNotNull().size == 2 && vs.filterNotNull().all { it > 0 }) { "请填写两个正数" }
        val (u, i, r, p) = vs
        val v = u ?: if (i != null) r?.times(i) ?: (p!! / i) else sqrt(p!! * r!!)
        val current = i ?: if (r != null) v / r else p!! / v
        return "U   ${fmt(v)} V\nI   ${fmt(current)} A\nR   ${fmt(v / current)} Ω\nP   ${fmt(v * current)} W"
    }
    val all = inputs.map(::number)
    if (id !in listOf("distance","sale")) require(all.all { it > 0 }) { "请输入正数" }
    val a = all[0]
    val b = all[1]
    val c = all[2]
    val d = all.getOrElse(3) { 0.0 }
    return when (id) {
        "sale" -> {
            require(a > 0 && b in 0.0..10.0 && c >= 0 && d >= 0) { "检查金额，折扣范围为 0 至 10" }
            fun coupon(v: Double) = if (v >= d) max(0.0, v - c) else v
            val first = coupon(a * b / 10)
            val second = coupon(a) * b / 10
            "先折后减  ¥${money(first)}\n先减后折  ¥${money(second)}\n最多节省  ¥${money(a - min(first, second))}"
        }
        "price" -> {
            val x = a / b
            val y = c / d
            val cheaper = if (abs(x - y) < 1e-12 * max(x, y)) "两者单价相同" else if (x < y) "A 更划算" else "B 更划算"
            "$cheaper\n每 100 单位\nA   ¥${money(100 * x)}\nB   ¥${money(100 * y)}"
        }
        "electricity" -> {
            require(b <= 24) { "一天最多 24 小时" }
            val energy = a * b * d / 1000
            "用电量  ${fmt(energy)} kWh\n电费  ¥${money(energy * c)}"
        }
        "battery" -> {
            require(d <= 100) { "转换效率不能超过 100%" }
            val capacity = a * b / 1000
            "标称电量  ${fmt(capacity)} Wh\n可用电量  ${fmt(capacity * d / 100)} Wh\n预计续航  ${money(capacity * d / 100 / c)} 小时"
        }
        "rc" -> {
            val t = a * b / 1000
            "τ   ${fmt(t)} s\n截止频率  ${fmt(1 / (2 * PI * t))} Hz\n5τ 后电压  ${fmt(c * (1 - exp(-5.0)))} V"
        }
        "print_size" -> "${money(a / c * 2.54)} × ${money(b / c * 2.54)} cm\n${money(a / c)} × ${money(b / c)} 英寸\n${money(a * b / 1e6)} MP"
        "distance" -> {
            require(max(abs(a), abs(c)) <= 90 && max(abs(b), abs(d)) <= 180) { "纬度 ±90°，经度 ±180°" }
            val la = Math.toRadians(a)
            val lb = Math.toRadians(c)
            val dx = Math.toRadians(d - b)
            val h = sin((lb - la) / 2).pow(2) + cos(la) * cos(lb) * sin(dx / 2).pow(2)
            val arc = 2 * asin(sqrt(h.coerceIn(0.0, 1.0)))
            val bearing = Math.toDegrees(atan2(sin(dx) * cos(lb), cos(la) * sin(lb) - sin(la) * cos(lb) * cos(dx)))
            val az = if (abs(sin(arc)) < 1e-10) "不唯一" else money((bearing + 360) % 360) + "°"
            "球面距离  ${money(6371.0088 * arc)} km\n初始方位  $az"
        }
        "exposure" -> {
            val t = b * (d / a).pow(2) * c / all[4]
            val reciprocal = if (t < 1) "  ≈ 1/${money(1 / t)} s" else ""
            "快门  ${fmt(t)} s$reciprocal\nEV100   ${money(log2(a * a / b * 100 / c))}"
        }
        else -> error("未知工具")
    }
}

@Composable
fun LabPage(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
fun Output(value: String, title: String = "结果") {
    SectionCard(title) {
        ResultText(value)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CopyButton(value)
            ShareButton(value)
        }
    }
}

@Composable
fun Workbench(id: String) {
    val experiment = experiments.getValue(id)
    val fields = experiment.fields.split("|")
    var values by remember(id) { mutableStateOf(experiment.example.split("|")) }
    val result = remember(values) { runCatching { evaluateProject(id, values) } }
    LabPage {
        SectionCard {
            Text(experiment.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            fields.forEachIndexed { i, label ->
                Spacer(Modifier.height(8.dp))
                LabeledField(values[i], { v -> values = values.toMutableList().apply { set(i, v.take(512)) } }, label)
            }
            Row {
                TextButton(onClick = { values = List(fields.size) { "" } }) { Text("清空") }
                TextButton(onClick = { values = experiment.example.split("|") }) { Text("恢复示例") }
            }
        }
        val answer = result.getOrNull()
        if (answer != null) {
            Output(answer)
            if (id == "rc") SectionCard("充电电压 · 0 至 5τ") {
                val ink = MaterialTheme.colorScheme.primary
                val grid = MaterialTheme.colorScheme.outlineVariant
                Canvas(Modifier.fillMaxWidth().height(130.dp)) {
                    for (i in 0..5) drawLine(grid, Offset(i * size.width / 5, 0f), Offset(i * size.width / 5, size.height))
                    fun point(i: Int) = Offset(i * size.width / 200, (exp(-i / 40.0) * size.height).toFloat())
                    for (i in 1..200) drawLine(ink, point(i - 1), point(i), 3.dp.toPx())
                }
            }
        } else if (values.any { it.isNotBlank() }) {
            val e = result.exceptionOrNull()
            ErrorText(if (e is NumberFormatException) "请补全有效数值" else e?.message ?: "请检查输入")
        }
    }
}
