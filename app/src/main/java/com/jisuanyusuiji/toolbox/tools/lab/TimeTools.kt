package com.jisuanyusuiji.toolbox.tools.lab

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.jisuanyusuiji.toolbox.ui.components.*
import kotlinx.coroutines.delay
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

internal fun elapsed(value: Long): String =
    String.format(Locale.ROOT, "%02d:%02d:%02d.%02d", value / 3600000, value / 60000 % 60, value / 1000 % 60, value / 10 % 100)

@Composable
fun ClockPanel(countdown: Boolean) {
    var running by rememberSaveable { mutableStateOf(false) }
    var start by rememberSaveable { mutableLongStateOf(0L) }
    var base by rememberSaveable { mutableLongStateOf(0L) }
    var time by rememberSaveable { mutableLongStateOf(0L) }
    var minutes by rememberSaveable { mutableStateOf("25") }
    val laps = remember { mutableStateListOf<Long>() }
    val target = (minutes.toIntOrNull()?.takeIf { it in 1..1440 } ?: 0) * 60000L
    val done = countdown && target > 0 && time >= target
    fun reset() {
        running = false
        time = 0L
        base = 0L
        laps.clear()
    }
    LaunchedEffect(running) {
        while (running) {
            time = base + (SystemClock.elapsedRealtime() - start).coerceAtLeast(0)
            if (countdown && time >= target) {
                running = false
                time = target
                com.jisuanyusuiji.toolbox.ui.Sfx.tick()
            }
            delay(if (countdown) 100 else 32)
        }
    }
    LabPage {
        if (countdown && !running && time == 0L) SectionCard("时长") {
            ChoiceChips(listOf(1, 5, 15, 25, 45, 60), minutes.toIntOrNull() ?: 0, { minutes = it.toString() }, { "$it 分" })
            LabeledField(minutes, { minutes = it.take(4) }, "自定义分钟（1 至 1440）")
        }
        SectionCard(if (done) "时间到" else if (countdown) "剩余时间" else "累计时间") {
            val label = if (countdown) elapsed((target - time).coerceAtLeast(0)).substringBefore(".") else elapsed(time)
            Text(label, style = MaterialTheme.typography.headlineLarge, fontFamily = FontFamily.Monospace)
            if (countdown && target > 0) {
                LinearProgressIndicator(progress = { (time.toFloat() / target).coerceIn(0f,1f) }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(enabled = !countdown || target > 0, onClick = {
                    if (running) {
                        base += SystemClock.elapsedRealtime() - start
                        time = base
                        running = false
                    } else {
                        if (done) reset()
                        start = SystemClock.elapsedRealtime()
                        running = true
                    }
                }) { Text(if (running) "暂停" else if (done) "再来" else if (time > 0) "继续" else "开始") }
                if (!countdown) OutlinedButton(enabled = running && laps.size < 100, onClick = {
                    laps.add(base + SystemClock.elapsedRealtime() - start)
                }) { Text("计圈") }
                TextButton(onClick = { reset() }) { Text("重置") }
            }
            Text("仅在此页面计时，离开工具将结束计时。倒计时不发送后台闹铃。", style = MaterialTheme.typography.bodySmall)
        }
        if (laps.isNotEmpty()) Output(laps.mapIndexed { i, t ->
            "第 ${i+1} 圈  ${elapsed(t - (laps.getOrNull(i - 1) ?: 0))}"
        }.reversed().joinToString("\n"), "分圈时间")
    }
}

private val dateTimeFormat = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss", Locale.ROOT)
    .withResolverStyle(java.time.format.ResolverStyle.STRICT)

@Composable
fun WorldClock() {
    val zones = remember {
        (listOf(ZoneId.systemDefault().id,"Asia/Shanghai","Europe/Berlin","Europe/London","America/New_York",
            "America/Los_Angeles","Asia/Tokyo","Asia/Singapore","UTC") + ZoneId.getAvailableZoneIds().sorted()).distinct()
    }
    var selected by remember { mutableStateOf(zones[0]) }
    var target by remember { mutableStateOf("America/New_York") }
    var anchor by remember { mutableStateOf(Instant.now()) }
    var offset by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (true) { anchor = Instant.now(); delay(1000) } }
    LabPage {
        SectionCard("会议时间预览") {
            SelectorField("出发时区", selected, zones, { selected = it })
            SelectorField("对照时区", target, zones, { target = it })
            Text("从现在起  ${offset.toInt()} 小时")
            Slider(offset, { offset = it }, valueRange = 0f..48f, steps = 47)
            TextButton(onClick = { offset = 0f }) { Text("回到现在") }
        }
        Output((listOf(selected,target) + zones.take(8)).distinct().joinToString("\n\n") { name ->
            val t = anchor.plusSeconds(offset.toLong()*3600).atZone(ZoneId.of(name))
            "$name  ${t.offset}\n${t.format(dateTimeFormat)}"
        }, "当地时间 · 已按时区规则换算")
    }
}

@Composable
fun EpochTool() {
    val zone = ZoneId.systemDefault()
    var input by remember { mutableStateOf(Instant.now().epochSecond.toString()) }
    var mode by remember { mutableStateOf("秒") }
    LabPage {
        SectionCard(zone.id) {
            ChoiceChips(listOf("秒","毫秒","日期"), mode, { mode = it; input = "" }, { it })
            LabeledField(input, { input = it }, if (mode == "日期") "yyyy-MM-dd HH:mm:ss" else "Unix 时间戳")
            TextButton(onClick = {
                input = when(mode) {
                    "秒" -> Instant.now().epochSecond.toString()
                    "毫秒" -> System.currentTimeMillis().toString()
                    else -> LocalDateTime.now().format(dateTimeFormat)
                }
            }) { Text("填入当前时间") }
        }
        val text = runCatching {
            val t = when (mode) {
                "秒" -> Instant.ofEpochSecond(input.trim().toLong())
                "毫秒" -> Instant.ofEpochMilli(input.trim().toLong())
                else -> {
                    val local = LocalDateTime.parse(input.trim(), dateTimeFormat)
                    require(zone.rules.getValidOffsets(local).size == 1)
                    local.atZone(zone).toInstant()
                }
            }
            "本地  ${t.atZone(zone).format(dateTimeFormat)}\nUTC   $t\n秒    ${t.epochSecond}\n毫秒  ${t.toEpochMilli()}"
        }.getOrNull()
        if (text != null) Output(text) else ErrorText("请输入有效时间，避开夏令时跳过或重复的时段。")
    }
}

@Composable
fun AgeTool() {
    var date by remember { mutableStateOf("2000-01-01") }
    LabPage {
        SectionCard("出生日期") { LabeledField(date, { date = it }, "yyyy-MM-dd") }
        val today = LocalDate.now()
        val birth = runCatching { LocalDate.parse(date) }.getOrNull()
        if (birth == null || birth > today || birth.year < 1) ErrorText("请填写有效的出生日期")
        else {
            var next = birth.withYear(today.year)
            if (next < today) next = birth.withYear(today.year + 1)
            val age = today.year - birth.year - (if (birth.withYear(today.year) > today) 1 else 0)
            Output("周岁  $age\n已经过  ${ChronoUnit.DAYS.between(birth, today)} 天\n下次生日  $next\n还有  ${ChronoUnit.DAYS.between(today,next)} 天")
            if (birth.monthValue == 2 && birth.dayOfMonth == 29) Text("非闰年按 2 月 28 日计算。")
        }
    }
}
