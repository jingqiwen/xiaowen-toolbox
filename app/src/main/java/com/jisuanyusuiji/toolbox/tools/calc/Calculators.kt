package com.jisuanyusuiji.toolbox.tools.calc

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jisuanyusuiji.toolbox.data.JsonStore
import com.jisuanyusuiji.toolbox.tools.graph.GraphParser
import com.jisuanyusuiji.toolbox.ui.components.ChoiceChips
import com.jisuanyusuiji.toolbox.ui.components.LabeledField
import com.jisuanyusuiji.toolbox.ui.components.SectionCard
import org.json.JSONArray
import java.math.BigDecimal
import java.math.RoundingMode

private fun formatNumber(v: Double): String = if (v.isFinite()) prettyNumber(v) else "无定义"

// ============================================================
// 10. 基础计算器
// ============================================================
@Composable
fun BasicCalculatorTool() {
    val context = LocalContext.current
    val store = remember { JsonStore(context, "basic_calc") }
    var expression by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("") }
    var history by remember { mutableStateOf(loadCalcHistory(store)) }

    fun press(key: String) {
        when (key) {
            "C" -> { expression = ""; resultText = "" }
            "⌫" -> expression = expression.dropLast(1)
            "=" -> {
                if (expression.isBlank()) return
                val r = CalcExpr.evaluate(expression)
                if (r.ok && r.value != null) {
                    resultText = formatNumber(r.value)
                    history = listOf("$expression = $resultText") + history
                    saveCalcHistory(store, history.take(50))
                } else {
                    resultText = r.error ?: "错误"
                }
            }
            else -> {
                expression += key
                resultText = ""
            }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(110.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                Modifier.fillMaxWidth().padding(14.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    expression.ifBlank { "0" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 3
                )
                Text(
                    resultText,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    maxLines = 2
                )
            }
        }

        val rows = listOf(
            listOf("C", "⌫", "(", ")"),
            listOf("7", "8", "9", "÷"),
            listOf("4", "5", "6", "×"),
            listOf("1", "2", "3", "-"),
            listOf("0", ".", "%", "+"),
            listOf("π", "e", "=")
        )
        rows.forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { key ->
                    val accent = key == "=" || key == "C" || key in listOf("÷", "×", "-", "+")
                    if (accent) {
                        Button(onClick = { press(key) }, modifier = Modifier.weight(1f)) {
                            Text(key, fontSize = 20.sp)
                        }
                    } else {
                        Button(
                            onClick = { press(key) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) { Text(key, fontSize = 20.sp) }
                    }
                }
            }
        }

        SectionCard(title = "计算历史（本地保存，最多 50 条）") {
            if (history.isEmpty()) {
                Text("暂无历史", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(history.take(10).joinToString("\n"), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = {
                    history = emptyList()
                    saveCalcHistory(store, history)
                }) { Text("清空历史") }
            }
        }
    }
}

// ============================================================
// 11. 科学计算器
// ============================================================
@Composable
fun ScientificCalculatorTool() {
    var expression by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("") }
    var complexMode by remember { mutableStateOf(false) }
    var secondMode by remember { mutableStateOf(false) }

    fun press(key: String) {
        when (key) {
            "C" -> { expression = ""; resultText = "" }
            "⌫" -> expression = expression.dropLast(1)
            "=" -> {
                if (expression.isBlank()) return
                if (complexMode) {
                    val r = ComplexCalc.evaluate(expression)
                    resultText = r.error ?: r.value.toString()
                } else {
                    val r = CalcExpr.evaluate(expression)
                    resultText = if (r.ok && r.value != null) formatNumber(r.value) else (r.error ?: "错误")
                }
            }
            "sin", "cos", "tan", "asin", "acos", "atan", "log", "ln", "lb", "exp" -> expression += "$key("
            "√" -> expression += "sqrt("
            "x²" -> expression += "^2"
            "xⁿ" -> expression += "^"
            "π" -> expression += "pi"
            else -> expression += key
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(120.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                Modifier.fillMaxWidth().padding(14.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    expression.ifBlank { "0" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 4
                )
                Text(
                    resultText,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    maxLines = 2
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("2nd 模式（arc / exp）", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "开启后 sin/cos/tan 变为 asin/acos/atan，log 变为 exp，ln 变为 lb（以 2 为底）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = secondMode, onCheckedChange = { secondMode = it })
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("复数模式", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "支持 (1+2i)*(3-4i) 形式的 + - × ÷ 运算",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = complexMode, onCheckedChange = { complexMode = it })
        }

        val trigRow = if (secondMode) listOf("asin", "acos", "atan", "exp", "lb")
        else listOf("sin", "cos", "tan", "log", "ln")
        val rows = listOf(
            listOf("C", "⌫", "(", ")", "÷"),
            trigRow,
            listOf("7", "8", "9", "×", "√"),
            listOf("4", "5", "6", "-", "x²"),
            listOf("1", "2", "3", "+", "xⁿ"),
            listOf("0", ".", "π", "e", "%"),
            listOf("=")
        )
        rows.forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { key ->
                    val function = key in setOf("sin", "cos", "tan", "asin", "acos", "atan", "log", "ln", "lb", "exp", "√", "x²", "xⁿ")
                    val accent = key == "=" || key == "C"
                    Button(
                        onClick = { press(key) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                accent -> MaterialTheme.colorScheme.primary
                                function -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = when {
                                accent -> MaterialTheme.colorScheme.onPrimary
                                function -> MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    ) { Text(key, fontSize = if (key.length > 1) 14.sp else 20.sp) }
                }
            }
        }

        SectionCard(title = "输入格式说明") {
            Text(
                "· 支持隐式乘法：2(3+1)、9π、2pi、3sin(2)、(1+2)(3+4)\n" +
                    "· 括号右括号可省略：tan(2pi 会自动补成 tan(2pi)\n" +
                    "· 常量：π、pi、e 都可以直接写（e 是自然常数 2.718…）\n" +
                    "· 对数：log(x) 为常用对数（以 10 为底），log(真数, 底数) 可指定底数；ln(x) 为自然对数，lb(x) 为以 2 为底\n" +
                    "· 其他函数：sqrt、cbrt、abs、exp；反三角：asin/arcsin、acos、atan\n" +
                    "· 复数模式支持 (1+2i)*(3-4i) 这类写法",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ============================================================
// 12. 卡西欧风格模拟器计算器
// ============================================================
@Composable
fun CasioCalculatorTool() {
    var expression by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("") }
    var angle by remember { mutableStateOf("DEG") }
    var mode by remember { mutableStateOf("科学键盘") }
    var menu by remember { mutableStateOf(false) }
    var alpha by remember { mutableStateOf(false) }
    var display by remember { mutableStateOf("Norm") }
    var digits by remember { mutableStateOf(5) }
    var valid by remember { mutableStateOf(false) }
    val variables = remember { androidx.compose.runtime.mutableStateMapOf<String, Double>() }
    var shift by remember { mutableStateOf(false) }
    var memory by remember { mutableStateOf(0.0) }
    var ans by remember { mutableStateOf(0.0) }
    var error by remember { mutableStateOf("") }
    var showAdvanced by remember { mutableStateOf(false) }

    if (menu) ModeMenu({ mode = it; menu = false }, { menu = false })
    if (mode != "科学键盘") {
        ModeContent(mode, { menu = true }, { mode = "科学键盘" })
        return
    }
    fun evaluate() {
        if (expression.isBlank()) return
        val r = CalcExpr.evaluate(expression, degrees = angle == "DEG", grads = angle == "GRA")
        valid = r.value != null
        if (r.value != null) {
            ans = r.value
            resultText = displayNumber(ans, display, digits)
        } else {
            error = r.error ?: "请检查算式"
            resultText = ""
        }
    }
    fun press(key: String) {
        error = ""
        when (key) {
            "AC" -> { expression = ""; resultText = ""; valid = false }
            "DEL", "⌫" -> expression = expression.dropLast(1)
            "=" -> evaluate()
            "SHIFT" -> shift = !shift
            "MODE" -> menu = true
            "ALPHA" -> alpha = true
            "DEG/RAD" -> {
                angle = when (angle) { "DEG" -> "RAD"; "RAD" -> "GRA"; else -> "DEG" }
                valid = false
                resultText = ""
            }
            "M+" -> memory += ans
            "M-" -> memory -= ans
            "MR" -> expression += "($memory)"
            "MC" -> memory = 0.0
            "Ans" -> expression += "($ans)"
            "nCr" -> expression += "ncr("
            "nPr" -> expression += "npr("
            "10^" -> expression += "10^("
            "e^" -> expression += "e^("
            else -> expression += key
        }
    }

    val keyRows = listOf(
        listOf("SHIFT", "ALPHA", "MODE", angle, "DEL", "AC"),
        listOf(if (shift) "sin⁻¹" else "sin", if (shift) "cos⁻¹" else "cos", if (shift) "tan⁻¹" else "tan", if (shift) "10^" else "log", if (shift) "e^" else "ln"),
        listOf("x²", "x³", "xⁿ", "√", "∛"),
        listOf("nCr", "nPr", "π", "e", "!", ","),
        listOf("7", "8", "9", "(", ")"),
        listOf("4", "5", "6", "×", "÷"),
        listOf("1", "2", "3", "+", "-"),
        listOf("0", ".", "Ans", "%", "="),
        listOf("M+", "M-", "MR", "MC", "1/x")
    )

    fun keyAction(key: String) {
        if (key !in setOf("MODE", "ALPHA", "SHIFT", "M+", "M-", "MC", "=", "DEG", "RAD", "GRA")) {
            if (valid && key != "DEL") expression = if (key in listOf("+", "-", "×", "÷", "!", "%", "x²", "x³", "xⁿ", "1/x")) "($ans)" else ""
            valid = false
            error = ""
            resultText = ""
        }
        when (key) {
            "SHIFT" -> press("SHIFT")
            "DEG", "RAD", "GRA" -> press("DEG/RAD")
            "sin", "cos", "tan" -> expression += "$key("
            "sin⁻¹" -> expression += "asin("
            "cos⁻¹" -> expression += "acos("
            "tan⁻¹" -> expression += "atan("
            "log" -> expression += "log("
            "ln" -> expression += "ln("
            "10^" -> expression += "10^("
            "e^" -> expression += "e^("
            "√" -> expression += "sqrt("
            "∛" -> expression += "cbrt("
            "x²" -> expression += "^2"
            "x³" -> expression += "^3"
            "xⁿ" -> expression += "^"
            "1/x" -> expression = if (expression.isBlank()) "1/(" else "1/($expression)"
            "!" -> expression += "!"
            "π" -> expression += "pi"
            else -> press(key)
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(shape = RoundedCornerShape(22.dp), color = Color(0xFF122C53), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("小温   /   SCIENTIFIC", fontSize = 12.sp, color = Color(0xFFB8DCF9))
                    Text(listOfNotNull(if (shift) "SHIFT" else null, if (memory != 0.0) "M" else null, angle, display).joinToString("   "),
                        fontSize = 12.sp, color = Color(0xFF78F5DB))
                }
                Spacer(Modifier.height(12.dp))
                Text(expression.ifBlank { "0" }.takeLast(100), fontSize = 20.sp, color = Color(0xFFD7E6FF), textAlign = TextAlign.End)
                Text(resultText.ifBlank { " " }, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.End)
            }
        }
        if (error.isNotBlank()) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        keyRows.forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { key ->
                    val colors = MaterialTheme.colorScheme
                    val container = when {
                        key == "SHIFT" && shift -> Color(0xFFFFC162)
                        key == "AC" || key == "DEL" -> colors.errorContainer
                        key == "=" || key == "MODE" -> colors.primary
                        key in listOf("×", "÷", "+", "-", "SHIFT", "ALPHA", angle) -> colors.primaryContainer
                        key.length == 1 && key.first() in "0123456789." -> colors.surfaceContainerHighest
                        else -> colors.secondaryContainer
                    }
                    Button(
                        onClick = { keyAction(key) },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = container,
                            contentColor = when (container) {
                                colors.primary -> colors.onPrimary
                                colors.errorContainer -> colors.onErrorContainer
                                colors.primaryContainer -> colors.onPrimaryContainer
                                Color(0xFFFFC162) -> Color(0xFF132F53)
                                else -> colors.onSurface
                            }),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        Text(
                            key,
                            fontSize = if (key.length > 3) 11.sp else if (key.length > 2) 13.sp else 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { menu = true }, Modifier.weight(1f)) { Text("模式目录") }
            OutlinedButton(onClick = { showAdvanced = true }, Modifier.weight(1f)) { Text("高级运算") }
        }
        SectionCard("表达式与显示") {
            LabeledField(expression, { expression = it.take(512); valid = false; resultText = ""; error = "" }, "可编辑或粘贴算式")
            ChoiceChips(listOf("Norm", "Fix", "Sci", "Eng", "分数", "度分秒"), display, {
                display = it
                if (valid) resultText = displayNumber(ans, display, digits)
            }, { it })
            if (display == "Fix" || display == "Sci") {
                com.jisuanyusuiji.toolbox.ui.components.Stepper("小数位", digits, {
                    digits = it
                    if (valid) resultText = displayNumber(ans, display, digits)
                }, 0..12)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { error = ""; evaluate() }) { Text("计算") }
                com.jisuanyusuiji.toolbox.ui.components.CopyButton(resultText)
            }
        }
        SectionCard("常用函数") {
            listOf(
                listOf("sinh","cosh","tanh","asinh","acosh","atanh"),
                listOf("abs","int","floor","ceil","round","sgn"),
                listOf("mod","root","min","max","randint")
            ).forEach { row ->
                ChoiceChips(row, "", { key ->
                    if (valid) expression = ""
                    expression += "$key("
                    valid = false
                    error = ""
                    resultText = ""
                }, { it })
            }
            Text("MODE 切换计算模式，ALPHA 存取变量。按角度键切换度、弧度和百分度。双参数示例可输入 ncr(5,2)、root(8,3)、randint(1,6)。",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (alpha) AlertDialog(
        onDismissRequest = { alpha = false }, title = { Text("变量 · 本次使用") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("按等号后可将结果存入变量。读取时会把数值插入算式。")
                for (slot in listOf("A","B","C","D","E","F","x","y","z")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$slot  " + (variables[slot]?.let(::prettyNumber) ?: "—"), Modifier.weight(1f))
                        TextButton(enabled = valid, onClick = { variables[slot] = ans }) { Text("存入") }
                        TextButton(enabled = slot in variables, onClick = {
                            expression = (if (valid) "" else expression) + "(${variables[slot]})"
                            valid = false
                            error = ""
                            resultText = ""
                            alpha = false
                        }) { Text("读取") }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { alpha = false }) { Text("完成") } }
    )

    if (showAdvanced) {
        AdvancedCalcDialog(onDismiss = { showAdvanced = false })
    }
}

@Composable
private fun AdvancedCalcDialog(onDismiss: () -> Unit) {
    var mode by remember { mutableStateOf("数值微分") }
    var f1 by remember { mutableStateOf("x^2") }
    var f2 by remember { mutableStateOf("0") }
    var f3 by remember { mutableStateOf("1") }
    var result by remember { mutableStateOf(listOf<String>()) }
    var error by remember { mutableStateOf("") }

    fun evalF(expr: String, varName: String, value: Double): Double? = try {
        GraphParser(expr) { name -> if (name == varName) value else null }.parse().takeIf { it.isFinite() }
    } catch (_: Exception) { null }

    fun calc() {
        error = ""
        result = emptyList()
        try {
            when (mode) {
                "数值微分" -> {
                    val x0 = f2.toDoubleOrNull() ?: throw IllegalArgumentException("x0 无效")
                    val h = 1e-6
                    val y1 = evalF(f1, "x", x0 + h) ?: throw IllegalArgumentException("函数在 x0 附近无定义")
                    val y2 = evalF(f1, "x", x0 - h) ?: throw IllegalArgumentException("函数在 x0 附近无定义")
                    result = listOf("f'($x0) ≈ ${"%.8f".format((y1 - y2) / (2 * h))}")
                }
                "定积分" -> {
                    val a = f2.toDoubleOrNull() ?: throw IllegalArgumentException("下限 a 无效")
                    val b = f3.toDoubleOrNull() ?: throw IllegalArgumentException("上限 b 无效")
                    val n = 1000
                    val h = (b - a) / n
                    var sum = 0.0
                    for (i in 0..n) {
                        val y = evalF(f1, "x", a + i * h) ?: throw IllegalArgumentException("函数在区间内无定义")
                        sum += if (i == 0 || i == n) y else if (i % 2 == 0) 2 * y else 4 * y
                    }
                    result = listOf("∫[$a,$b] f(x)dx ≈ ${"%.8f".format(sum * h / 3)}")
                }
                "求和 Σ", "求积 Π" -> {
                    val from = f2.toIntOrNull() ?: throw IllegalArgumentException("起始 k 无效")
                    val to = f3.toIntOrNull() ?: throw IllegalArgumentException("结束 k 无效")
                    require(to >= from && to.toLong() - from <= 10000) { "范围需递增且不超过 10001 项" }
                    val product = mode == "求积 Π"
                    var total = if (product) 1.0 else 0.0
                    for (k in from..to) {
                        val v = evalF(f1, "k", k.toDouble()) ?: error("表达式在 k=$k 处无定义")
                        total = if (product) total * v else total + v
                        require(total.isFinite()) { "结果溢出或函数无定义" }
                    }
                    result = listOf("$mode (k=$from..$to) ≈ ${prettyNumber(total)}")
                }
                "GCD / LCM" -> {
                    val a = f1.toLongOrNull() ?: throw IllegalArgumentException("a 无效")
                    val b = f2.toLongOrNull() ?: throw IllegalArgumentException("b 无效")
                    val g = a.toBigInteger().gcd(b.toBigInteger())
                    val l = if (g.signum() == 0) g else (a.toBigInteger() / g * b.toBigInteger()).abs()
                    result = listOf("gcd($a, $b) = $g", "lcm($a, $b) = $l")
                }
                "质因数分解" -> {
                    var n = f1.toLongOrNull() ?: throw IllegalArgumentException("整数 n 无效")
                    require(n in 2..1_000_000_000_000L) { "请输入 2 至 10¹² 的整数" }
                    val factors = mutableListOf<Long>()
                    var divisor = 2L
                    while (divisor * divisor <= n) {
                        while (n % divisor == 0L) { factors.add(divisor); n /= divisor }
                        divisor++
                    }
                    if (n > 1) factors.add(n)
                    result = listOf("$f1 = " + factors.joinToString(" × "))
                }
                "取整 / 绝对值" -> {
                    val x = f1.toDoubleOrNull() ?: throw IllegalArgumentException("x 无效")
                    result = listOf(
                        "floor = ${kotlin.math.floor(x)}",
                        "ceil = ${kotlin.math.ceil(x)}",
                        "round = ${kotlin.math.round(x)}",
                        "|x| = ${kotlin.math.abs(x)}"
                    )
                }
                "直角→极坐标" -> {
                    val x = f1.toDoubleOrNull() ?: throw IllegalArgumentException("x 无效")
                    val y = f2.toDoubleOrNull() ?: throw IllegalArgumentException("y 无效")
                    val r = kotlin.math.sqrt(x * x + y * y)
                    val theta = Math.toDegrees(kotlin.math.atan2(y, x))
                    result = listOf("r = ${"%.6f".format(r)}", "θ = ${"%.6f".format(theta)}°")
                }
                else -> {
                    val r = f1.toDoubleOrNull() ?: throw IllegalArgumentException("r 无效")
                    val theta = f2.toDoubleOrNull() ?: throw IllegalArgumentException("θ 无效")
                    val rad = Math.toRadians(theta)
                    result = listOf("x = ${"%.6f".format(r * kotlin.math.cos(rad))}", "y = ${"%.6f".format(r * kotlin.math.sin(rad))}")
                }
            }
        } catch (e: Exception) {
            error = e.message ?: "输入错误"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("高级运算") },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                ChoiceChips(
                    listOf("数值微分", "定积分", "求和 Σ", "求积 Π", "GCD / LCM", "质因数分解", "取整 / 绝对值", "直角→极坐标", "极坐标→直角"),
                    mode,
                    { mode = it; result = emptyList(); error = "" },
                    { it }
                )
                Spacer(Modifier.height(10.dp))
                when (mode) {
                    "GCD / LCM" -> {
                        LabeledField(f1, { f1 = it }, "整数 a", keyboardType = KeyboardType.Number)
                        LabeledField(f2, { f2 = it }, "整数 b", keyboardType = KeyboardType.Number)
                    }
                    "质因数分解", "取整 / 绝对值" -> LabeledField(f1, { f1 = it }, "输入", keyboardType = KeyboardType.Decimal)
                    "直角→极坐标" -> {
                        LabeledField(f1, { f1 = it }, "x", keyboardType = KeyboardType.Decimal)
                        LabeledField(f2, { f2 = it }, "y", keyboardType = KeyboardType.Decimal)
                    }
                    "极坐标→直角" -> {
                        LabeledField(f1, { f1 = it }, "r", keyboardType = KeyboardType.Decimal)
                        LabeledField(f2, { f2 = it }, "θ（度）", keyboardType = KeyboardType.Decimal)
                    }
                    "数值微分" -> {
                        LabeledField(f1, { f1 = it }, "f(x) 表达式")
                        LabeledField(f2, { f2 = it }, "x0", keyboardType = KeyboardType.Decimal)
                    }
                    "定积分" -> {
                        LabeledField(f1, { f1 = it }, "f(x) 表达式")
                        LabeledField(f2, { f2 = it }, "下限 a", keyboardType = KeyboardType.Decimal)
                        LabeledField(f3, { f3 = it }, "上限 b", keyboardType = KeyboardType.Decimal)
                    }
                    "求和 Σ", "求积 Π" -> {
                        LabeledField(f1, { f1 = it }, "含 k 的表达式，如 k^2")
                        LabeledField(f2, { f2 = it }, "起始 k", keyboardType = KeyboardType.Number)
                        LabeledField(f3, { f3 = it }, "结束 k", keyboardType = KeyboardType.Number)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = { calc() }, modifier = Modifier.fillMaxWidth()) { Text("计算") }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                result.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}


// ---------- 历史存储 ----------

private fun loadCalcHistory(store: JsonStore): List<String> {
    val arr = store.getArray("history")
    return (0 until arr.length()).mapNotNull { i ->
        try {
            arr.getString(i)
        } catch (_: Exception) {
            null
        }
    }
}

private fun saveCalcHistory(store: JsonStore, items: List<String>) {
    val arr = JSONArray()
    items.forEach { arr.put(it) }
    store.putArray("history", arr)
}
