package com.jisuanyusuiji.toolbox.tools.calc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jisuanyusuiji.toolbox.ui.components.CopyButton
import com.jisuanyusuiji.toolbox.ui.components.ErrorText
import com.jisuanyusuiji.toolbox.ui.components.LabeledField
import com.jisuanyusuiji.toolbox.ui.components.SectionCard
import com.jisuanyusuiji.toolbox.ui.components.SelectorField
import java.math.BigDecimal
import java.math.RoundingMode

internal data class UnitDef(val name: String, val factor: Double)

internal data class UnitCategory(val name: String, val units: List<UnitDef>, val temp: Boolean = false)

internal val UNIT_CATEGORIES = listOf(
    UnitCategory("长度", listOf(
        UnitDef("米 m", 1.0), UnitDef("厘米 cm", 0.01), UnitDef("毫米 mm", 0.001),
        UnitDef("微米 μm", 1e-6), UnitDef("纳米 nm", 1e-9), UnitDef("分米 dm", 0.1), UnitDef("千米 km", 1000.0), UnitDef("英寸 in", 0.0254),
        UnitDef("英尺 ft", 0.3048), UnitDef("码 yd", 0.9144), UnitDef("英里 mi", 1609.344),
        UnitDef("海里 nmi", 1852.0), UnitDef("里", 500.0), UnitDef("丈", 10.0 / 3.0),
        UnitDef("尺", 1.0 / 3.0), UnitDef("寸", 1.0 / 30.0)
    )),
    UnitCategory("重量", listOf(
        UnitDef("毫克 mg", 0.000001), UnitDef("克 g", 0.001), UnitDef("千克 kg", 1.0),
        UnitDef("吨 t", 1000.0), UnitDef("斤", 0.5), UnitDef("两", 0.05),
        UnitDef("盎司 oz", 0.028349523125), UnitDef("磅 lb", 0.45359237)
    )),
    UnitCategory("面积", listOf(
        UnitDef("平方厘米 cm²", 0.0001), UnitDef("平方米 m²", 1.0), UnitDef("公顷 ha", 10000.0),
        UnitDef("平方千米 km²", 1000000.0), UnitDef("亩", 2000.0 / 3.0),
        UnitDef("平方英尺 ft²", 0.09290304), UnitDef("平方英寸 in²", 0.00064516), UnitDef("英亩 acre", 4046.8564224)
    )),
    UnitCategory("体积", listOf(
        UnitDef("毫升 mL", 0.001), UnitDef("立方厘米 cm³", 0.001), UnitDef("升 L", 1.0),
        UnitDef("立方米 m³", 1000.0), UnitDef("美制加仑 gal", 3.785411784), UnitDef("英制加仑 impgal", 4.54609)
    )),
    UnitCategory("速度", listOf(
        UnitDef("米/秒 m/s", 1.0), UnitDef("千米/时 km/h", 1.0 / 3.6), UnitDef("英里/时 mph", 0.44704),
        UnitDef("节 kn", 1852.0 / 3600), UnitDef("英尺/秒 ft/s", 0.3048)
    )),
    UnitCategory("压力", listOf(
        UnitDef("帕 Pa", 1.0), UnitDef("千帕 kPa", 1000.0), UnitDef("兆帕 MPa", 1000000.0),
        UnitDef("巴 bar", 100000.0), UnitDef("标准大气压 atm", 101325.0),
        UnitDef("毫米汞柱 mmHg", 133.322), UnitDef("磅/平方英寸 psi", 6894.76)
    )),
    UnitCategory("功率", listOf(
        UnitDef("瓦 W", 1.0), UnitDef("千瓦 kW", 1000.0), UnitDef("公制马力 PS", 735.499),
        UnitDef("英制马力 hp", 745.7), UnitDef("千卡/时 kcal/h", 1.163)
    )),
    UnitCategory("能量", listOf(
        UnitDef("焦耳 J", 1.0), UnitDef("千焦 kJ", 1000.0), UnitDef("卡 cal", 4.184),
        UnitDef("千卡 kcal", 4184.0), UnitDef("瓦时 Wh", 3600.0), UnitDef("千瓦时 kWh", 3600000.0),
        UnitDef("英热单位 BTU", 1055.06), UnitDef("电子伏特 eV", 1.602176634e-19)
    )),
    UnitCategory("温度", listOf(
        UnitDef("摄氏度 °C", 1.0), UnitDef("华氏度 °F", 1.0), UnitDef("开尔文 K", 1.0)
    ), temp = true),
    UnitCategory("时间", listOf(
        UnitDef("小时 h", 3600.0),
        UnitDef("分钟 min", 60.0),
        UnitDef("秒 s", 1.0),
        UnitDef("毫秒 ms", 0.001),
        UnitDef("天 d", 86400.0),
        UnitDef("周 wk", 604800.0)
    )),
    UnitCategory("存储", listOf(
        UnitDef("字节 B", 1.0),
        UnitDef("比特 bit", 0.125),
        UnitDef("千字节 kB", 1e3),
        UnitDef("兆字节 MB", 1e6),
        UnitDef("吉字节 GB", 1e9),
        UnitDef("太字节 TB", 1e12),
        UnitDef("二进制千字节 KiB", 1024.0),
        UnitDef("二进制兆字节 MiB", 1048576.0),
        UnitDef("二进制吉字节 GiB", 1073741824.0),
        UnitDef("二进制太字节 TiB", 1099511627776.0)
    )),
    UnitCategory("角度", listOf(
        UnitDef("度 °", 1.0),
        UnitDef("弧度 rad", 180 / Math.PI),
        UnitDef("圈 turn", 360.0),
        UnitDef("角分", 1.0 / 60),
        UnitDef("角秒", 1.0 / 3600)
    )),
    UnitCategory("频率", listOf(
        UnitDef("赫兹 Hz", 1.0),
        UnitDef("千赫 kHz", 1e3),
        UnitDef("兆赫 MHz", 1e6),
        UnitDef("吉赫 GHz", 1e9)
    )),
    UnitCategory("力", listOf(
        UnitDef("牛顿 N", 1.0),
        UnitDef("千牛 kN", 1e3),
        UnitDef("千克力 kgf", 9.80665),
        UnitDef("磅力 lbf", 4.4482216152605)
    ))
)

private fun toBase(category: UnitCategory, unit: UnitDef, value: Double): Double = when {
    category.temp && unit.name.startsWith("华") -> (value - 32.0) * 5.0 / 9.0
    category.temp && unit.name.startsWith("开") -> value - 273.15
    else -> value * unit.factor
}

private fun fromBase(category: UnitCategory, unit: UnitDef, base: Double): Double = when {
    category.temp && unit.name.startsWith("华") -> base * 9.0 / 5.0 + 32.0
    category.temp && unit.name.startsWith("开") -> base + 273.15
    else -> base / unit.factor
}

internal fun prettyNumber(value: Double): String {
    if (value == 0.0) return "0"
    val decimal = BigDecimal.valueOf(value).round(java.math.MathContext(14, RoundingMode.HALF_UP)).stripTrailingZeros()
    return if (kotlin.math.abs(value) in 1e-8..1e14) decimal.toPlainString() else decimal.toString()
}

internal fun convertUnit(category: UnitCategory, from: UnitDef, to: UnitDef, n: Double): Double {
    require(n.isFinite()) { "请输入有效数字" }
    val base = toBase(category, from, n)
    if (category.temp) {
        val lower = when (from.name.last()) {
            'F' -> -459.67
            'K' -> 0.0
            else -> -273.15
        }
        require(n >= lower) { "不能低于绝对零度（0 K）" }
    }
    val result = if (from == to) n else fromBase(category, to, base)
    require(result.isFinite()) { "数值超出范围" }
    return if (category.temp && kotlin.math.abs(result) < 1e-12 && from != to) 0.0 else result
}

private val conversionQuery = Regex(
    """^([+-]?(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?)\s*(\S+?)\s*(?:转为|换成|转|等于|=|→|到|to)\s*(\S+)$""", RegexOption.IGNORE_CASE
)

internal fun quickConversion(text: String): String? {
    val (value, left, right) = conversionQuery.matchEntire(text.trim())?.destructured ?: return null
    fun matches(unit: UnitDef, raw: String): Boolean {
        val key = when (raw.lowercase()) {
            "公斤" -> "kg"
            "公里" -> "km"
            "摄氏", "℃", "c" -> "°C"
            "华氏", "℉", "f" -> "°F"
            "时" -> "h"
            "分" -> "min"
            "deg" -> "°"
            "b" -> if (raw == "B") "B" else "bit"
            "米每秒" -> "m/s"
            "公里每小时" -> "km/h"
            else -> raw.replace("2", "²").replace("3", "³")
        }
        return unit.name.split(" ").any { it.equals(key, ignoreCase = true) }
    }
    for (cat in UNIT_CATEGORIES) {
        val from = cat.units.firstOrNull { matches(it, left) } ?: continue
        val to = cat.units.firstOrNull { matches(it, right) } ?: continue
        val n = value.toDoubleOrNull() ?: return null
        return runCatching { prettyNumber(convertUnit(cat, from, to, n)) + " " + to.name.substringAfterLast(' ') }.getOrNull()
    }
    return null
}

@Composable
fun UnitConverterTool() {
    var categoryIndex by remember { mutableStateOf(0) }
    val category = UNIT_CATEGORIES[categoryIndex]
    var fromUnit by remember(category.name) { mutableStateOf(category.units.first()) }
    var toUnit by remember(category.name) { mutableStateOf(category.units[1]) }
    var input by remember { mutableStateOf("1") }
    val value = input.trim().replace('−', '-').toDoubleOrNull()
    val conversion = runCatching { convertUnit(category, fromUnit, toUnit, requireNotNull(value) { "请输入有效数字" }) }
    val result = conversion.getOrNull()

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionCard {
            SelectorField("换算类别", category.name, UNIT_CATEGORIES.map { it.name }, {
                categoryIndex = UNIT_CATEGORIES.indexOfFirst { c -> c.name == it }
            })
            Spacer(Modifier.height(12.dp))
            LabeledField(
                value = input,
                onChange = { input = it },
                label = "数值（支持负数和科学计数法）",
                keyboardType = KeyboardType.Text
            )
            Spacer(Modifier.height(10.dp))
            SelectorField(
                label = "从",
                value = fromUnit.name,
                options = category.units.map { it.name },
                onSelect = { name -> fromUnit = category.units.first { it.name == name } }
            )
            Spacer(Modifier.height(10.dp))
            SelectorField(
                label = "到",
                value = toUnit.name,
                options = category.units.map { it.name },
                onSelect = { name -> toUnit = category.units.first { it.name == name } }
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                val old = fromUnit
                fromUnit = toUnit
                toUnit = old
                if (result != null) input = prettyNumber(result)
            }, modifier = Modifier.fillMaxWidth()) { Text("⇅  对调单位和数值") }
        }
        if (result == null) {
            if (input.isNotBlank()) ErrorText(conversion.exceptionOrNull()?.message ?: "换算失败")
        } else {
            val number = prettyNumber(result)
            SectionCard(title = "实时换算") {
                Text("$number ${toUnit.name}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CopyButton(number, label = "复制数值")
                    CopyButton("$input ${fromUnit.name} = $number ${toUnit.name}", label = "复制等式")
                }
            }
            SectionCard("其他单位") {
                category.units.filter { it != toUnit && it != fromUnit }.forEach { unit ->
                    val v = runCatching { prettyNumber(convertUnit(category, fromUnit, unit, value!!)) }.getOrNull()
                    if (v != null) androidx.compose.material3.TextButton(onClick = { toUnit = unit }, modifier = Modifier.fillMaxWidth()) {
                        Text(unit.name, Modifier.weight(1f))
                        Text(v)
                    }
                }
            }
        }
    }
}
