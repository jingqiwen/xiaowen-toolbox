package com.jisuanyusuiji.toolbox.tools.random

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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jisuanyusuiji.toolbox.ui.Sfx
import com.jisuanyusuiji.toolbox.ui.components.ChoiceChips
import com.jisuanyusuiji.toolbox.ui.components.CopyButton
import com.jisuanyusuiji.toolbox.ui.components.ErrorText
import com.jisuanyusuiji.toolbox.ui.components.LabeledField
import com.jisuanyusuiji.toolbox.ui.components.ResultText
import com.jisuanyusuiji.toolbox.ui.components.SectionCard
import com.jisuanyusuiji.toolbox.ui.components.Stepper
import java.math.BigDecimal
import java.math.BigInteger
import kotlin.random.Random

@Composable
fun RandomNumberTool() {
    var minText by remember { mutableStateOf("1") }
    var maxText by remember { mutableStateOf("100") }
    var decimal by remember { mutableStateOf(false) }
    var allowRepeat by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(2) }
    var count by remember { mutableStateOf(5) }
    var error by remember { mutableStateOf("") }
    var result by remember { mutableStateOf(listOf<String>()) }

    fun generate() {
        error = ""
        result = emptyList()
        Sfx.tick()

        try {
            result = drawNumbers(minText, maxText, if (decimal) digits else 0, count, allowRepeat)
        } catch (e: IllegalArgumentException) {
            error = e.message ?: "范围无效"
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionCard(title = "参数设置") {
            ChoiceChips(
                options = listOf(false, true),
                selected = decimal,
                onSelect = { decimal = it },
                label = { if (it) "小数" else "整数" }
            )
            Spacer(Modifier.height(10.dp))
            if (decimal) {
                Text("小数位数")
                ChoiceChips((1..6).toList(), digits, { digits = it }, { it.toString() })
            }
            LabeledField(
                value = minText,
                onChange = { minText = it },
                label = "最小值",
                keyboardType = KeyboardType.Text
            )
            Spacer(Modifier.height(8.dp))
            LabeledField(
                value = maxText,
                onChange = { maxText = it },
                label = "最大值",
                keyboardType = KeyboardType.Text
            )
            Spacer(Modifier.height(10.dp))
            Stepper("生成数量", count, { count = it }, 1..100)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("是否允许重复", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "包含上下限，按所选精度等概率抽取",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = allowRepeat, onCheckedChange = { allowRepeat = it })
            }
        }

        ErrorText(error)
        Button(onClick = { generate() }, modifier = Modifier.fillMaxWidth()) {
            Text("🎲 生成随机数", style = MaterialTheme.typography.titleMedium)
        }

        if (result.isNotEmpty()) {
            SectionCard(title = "结果（${result.size} 个）") {
                ResultText(result.joinToString(", "))
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CopyButton(result.joinToString(", "), label = "复制逗号分隔", modifier = Modifier.weight(1f))
                    CopyButton(result.joinToString("\n"), label = "复制分行", modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// 把有限小数映射到整数格点。稀疏 Fisher–Yates 在区间很大或接近抽完时也只做 count 次交换。
internal fun drawNumbers(
    min: String, max: String, scale: Int, count: Int, repeat: Boolean, rng: Random = Random.Default
): List<String> {
    require(scale in 0..6 && count in 1..100)
    fun scaled(text: String): BigInteger {
        val value = text.trim().replace('−', '-')
        require(value.length <= 40 && Regex("[+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)").matches(value)) { "请输入有效数字（最多 40 字符）" }
        val n = BigDecimal(value).stripTrailingZeros()
        require(n.scale() <= scale) { if (scale == 0) "整数模式请使用整数" else "请提高小数位数或缩短输入小数" }
        return n.movePointRight(scale).toBigIntegerExact()
    }
    val lo = scaled(min)
    val size = scaled(max) - lo + BigInteger.ONE
    require(size.signum() > 0) { "最小值不能大于最大值" }
    require(repeat || size >= count.toBigInteger()) { "此区间最多可生成 $size 个不同的数" }
    val swaps = mutableMapOf<BigInteger, BigInteger>()
    return List(count) { i ->
        val bound = if (repeat) size else size - i.toBigInteger()
        val bits = (bound - BigInteger.ONE).bitLength()
        var index: BigInteger
        do {
            index = BigInteger(1, rng.nextBytes((bits + 7) / 8)).shiftRight((8 - bits % 8) % 8)
        } while (index >= bound)
        val picked = swaps[index] ?: index
        if (!repeat) {
            val last = bound - BigInteger.ONE
            swaps[index] = swaps[last] ?: last
        }
        BigDecimal(lo + picked, scale).toPlainString()
    }
}
