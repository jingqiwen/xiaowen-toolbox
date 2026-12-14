package com.jisuanyusuiji.toolbox.tools.lab

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jisuanyusuiji.toolbox.ui.components.*
import java.util.UUID
import kotlin.math.*

@Composable
fun LevelPanel() {
    val activity = LocalContext.current
    val manager = remember { activity.getSystemService(SensorManager::class.java) }
    val sensor = remember { manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    var reading by remember { mutableStateOf<Offset?>(null) }
    var zero by remember { mutableStateOf(Offset.Zero) }
    var locked by remember { mutableStateOf(false) }
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(sensor, locked) {
        val listener = object : SensorEventListener {
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                val length = sqrt(x*x + y*y + z*z)
                if (length < 1f) return
                val raw = when (view.display?.rotation) {
                    Surface.ROTATION_90 -> Offset(-y, -x)
                    Surface.ROTATION_180 -> Offset(-x, y)
                    Surface.ROTATION_270 -> Offset(y, x)
                    else -> Offset(x, -y)
                } / length
                val next = Offset(Math.toDegrees(asin(raw.x.coerceIn(-1f,1f)).toDouble()).toFloat(),
                    Math.toDegrees(asin(raw.y.coerceIn(-1f,1f)).toDouble()).toFloat())
                reading = reading?.let { it * .8f + next * .2f } ?: next
            }
        }
        if (!locked && sensor != null) manager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { manager?.unregisterListener(listener) }
    }
    LabPage {
        if (sensor == null) ErrorText("这台设备没有加速度计")
        else {
            val angle = (reading ?: Offset.Zero) - zero
            val level = angle.getDistance() < .5f
            SectionCard(if (reading == null) "等待读数" else if (locked) "已锁定" else if (level) "接近水平" else "实时倾角") {
                Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                    val r = size.minDimension * .48f
                    drawCircle(Brush.radialGradient(listOf(Color(0xFF14416A), Color(0xFF031323))), r)
                    val ink = Color(0xFF60BDDC)
                    for (i in 1..4) drawCircle(ink.copy(alpha = .48f), i * r / 4, style = Stroke(1.dp.toPx()))
                    for (i in 0 until 72) {
                        val rad = i * Math.PI / 36
                        val v = Offset(cos(rad).toFloat(), sin(rad).toFloat())
                        drawLine(ink, center + v * r, center + v * r * (if (i % 6 == 0) .88f else .95f), 1.5.dp.toPx())
                    }
                    drawLine(ink, center - Offset(r,0f), center + Offset(r,0f))
                    drawLine(ink, center - Offset(0f,r), center + Offset(0f,r))
                    val point = center + angle * (.86f * r / max(10f,angle.getDistance()))
                    drawCircle(Brush.radialGradient(listOf(Color.White, if (level) Color(0xFF36FBA0) else ink, Color(0xFF1275AC)),
                        point - Offset(r*.04f,r*.04f), r*.16f), r*.12f, point)
                }
                Text("横向 %.1f°    纵向 %.1f°".format(angle.x, -angle.y), style = MaterialTheme.typography.titleLarge)
                Row {
                    TextButton(enabled = !locked && reading != null, onClick = { zero = reading ?: Offset.Zero }) { Text("相对校零") }
                    TextButton(enabled = reading != null, onClick = { locked = !locked }) { Text(if (locked) "解锁" else "锁定") }
                    TextButton(onClick = { zero = Offset.Zero }) { Text("重置") }
                }
                Text("屏幕朝上放平并保持静止。圆盘在 10° 时达到边缘，数值继续更新。适合日常找平，精度取决于传感器和机身平整度。")
            }
        }
    }
}

internal fun cleanLines(input: String, trim: Boolean, unique: Boolean, sort: Boolean, number: Boolean): String {
    var lines = input.lines()
    if (trim) lines = lines.map { it.trim().replace(Regex("""[ \t]+"""), " ") }.filter { it.isNotEmpty() }
    if (unique) lines = lines.distinct()
    if (sort) lines = lines.sorted()
    if (number) lines = lines.mapIndexed { i, s -> "${i + 1}. $s" }
    return lines.joinToString("\n")
}

@Composable
fun TextPipeline() {
    var input by remember { mutableStateOf("  牛奶\n鸡蛋\n牛奶\n\n  苹果 ") }
    var ops by remember { mutableStateOf(listOf(true,true,false,true)) }
    val result = remember(input, ops) { cleanLines(input, ops[0], ops[1], ops[2], ops[3]) }
    LabPage {
        SectionCard("原文") {
            LabeledField(input, { input = it }, "粘贴名单、清单或文稿", singleLine = false, minLines = 4)
            TextButton(onClick = { input = "" }) { Text("清空") }
            listOf("去空行并整理空格","按行去重","字典排序","添加序号").forEachIndexed { i, name ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, Modifier.weight(1f))
                    Switch(ops[i], { v -> ops = ops.toMutableList().apply { set(i,v) } })
                }
            }
        }
        if (result.isNotEmpty()) Output(result, "实时预览  ·  ${result.lines().size} 行")
    }
}

@Composable
fun JsonPanel() {
    var input by remember { mutableStateOf("""{"app":"小温工具箱","offline":true}""") }
    var formatted by remember { mutableStateOf(true) }
    val output = remember(input, formatted) { runCatching {
        val parser = org.json.JSONTokener(input)
        val value = parser.nextValue()
        require(parser.nextClean() == '\u0000')
        when (value) {
            is org.json.JSONObject -> if (formatted) value.toString(2) else value.toString()
            is org.json.JSONArray -> if (formatted) value.toString(2) else value.toString()
            else -> error("需要对象或数组")
        }
    }.getOrNull() }
    LabPage {
        SectionCard("JSON 对象 / 数组") {
            LabeledField(input, { input = it }, "输入内容", singleLine = false, minLines = 4)
            ChoiceChips(listOf(true,false), formatted, { formatted = it }, { if (it) "缩进" else "紧凑" })
            Text("使用 Android 兼容解析器，可能接受部分非标准写法。", style = MaterialTheme.typography.bodySmall)
        }
        if (output == null) ErrorText("请检查括号、引号和分隔符") else Output(output)
    }
}

@Composable
fun UuidPanel() {
    var count by remember { mutableIntStateOf(5) }
    var dash by remember { mutableStateOf(true) }
    var batch by remember { mutableIntStateOf(0) }
    val ids = remember(count,batch) { List(count) { UUID.randomUUID().toString() } }
    LabPage {
        SectionCard("UUID v4") {
            Stepper("数量", count, { count = it }, 1..100)
            ChoiceChips(listOf(true,false), dash, { dash = it }, { if (it) "带连字符" else "紧凑" })
            Button(onClick = { batch++ }, Modifier.fillMaxWidth()) { Text("换一批") }
        }
        Output(ids.joinToString("\n") { if (dash) it else it.replace("-", "") })
    }
}

internal fun histogram(values: List<Double>, bins: Int): List<Int> {
    require(bins in 2..30 && values.isNotEmpty() && values.all { it.isFinite() })
    val lo = values.min()
    val span = values.max() - lo
    require(span.isFinite())
    if (span == 0.0) return listOf(values.size)
    val counts = IntArray(bins)
    values.forEach { counts[((it - lo) / span * bins).toInt().coerceIn(0, bins - 1)]++ }
    return counts.toList()
}

@Composable
fun HistogramPanel() {
    var input by remember { mutableStateOf("56,61,72,75,76,77,78,81,82,87,90,96") }
    var bins by remember { mutableIntStateOf(6) }
    val data = remember(input) { runCatching {
        input.trim().split(Regex("""[,\s，；;]+""")).map { it.toDouble() }.sorted()
    }.getOrDefault(emptyList()) }
    val counts = remember(data,bins) { runCatching { histogram(data,bins) }.getOrNull() }
    LabPage {
        SectionCard("数据") {
            LabeledField(input,{ input = it },"用逗号或空格分隔", singleLine = false, minLines = 3)
            Stepper("分箱数", bins, { bins = it }, 2..20)
        }
        if (counts == null) ErrorText("请检查数字和分隔符") else SectionCard("频数分布") {
            val ink = MaterialTheme.colorScheme.primary
            Canvas(Modifier.fillMaxWidth().height(190.dp)) {
                val w = size.width / counts.size
                val maximum = counts.max()
                counts.forEachIndexed { i, v ->
                    val h = size.height * v / maximum
                    drawRect(Brush.verticalGradient(listOf(ink,Color(0xFF228BC9))), Offset(i*w,size.height-h), Size(w*.95f,h))
                }
            }
            val n = data.size
            val median = data[(n-1)/2] / 2 + data[n/2] / 2
            Text("n = $n     均值 %.5g     中位数 %.5g".format(data.average(),median))
            val step = (data.last() - data.first()) / counts.size
            counts.forEachIndexed { i, v ->
                val right = if (i == counts.lastIndex) "]" else ")"
                InfoRow("[%.5g, %.5g$right".format(data.first()+i*step, data.first()+(i+1)*step), "$v")
            }
        }
    }
}
