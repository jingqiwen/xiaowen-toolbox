package com.jisuanyusuiji.toolbox.tools.calc

import com.jisuanyusuiji.toolbox.tools.graph.GraphParser
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.*

internal fun displayNumber(n: Double, mode: String, digits: Int): String {
    require(n.isFinite() && digits in 0..12)
    return when (mode) {
        "Fix" -> BigDecimal.valueOf(n).setScale(digits, RoundingMode.HALF_UP).toPlainString()
        "Sci" -> String.format(Locale.ROOT, "%.${digits}e", n)
        "Eng" -> {
            val exp = if (n == 0.0) 0 else (floor(log10(abs(n)) / 3) * 3).toInt()
            val mantissa = BigDecimal.valueOf(n).scaleByPowerOfTen(-exp).stripTrailingZeros()
            "${mantissa.toPlainString()} × 10^$exp"
        }
        "度分秒" -> {
            val seconds = BigDecimal.valueOf(abs(n)).multiply(BigDecimal(3600)).setScale(4, RoundingMode.HALF_UP)
            val deg = seconds.divideToIntegralValue(BigDecimal(3600)).toBigInteger()
            val min = seconds.remainder(BigDecimal(3600)).toInt() / 60
            val sec = seconds.remainder(BigDecimal(60)).stripTrailingZeros().toPlainString()
            (if (n < 0) "−" else "") + "$deg° $min′ $sec″"
        }
        "分数" -> fractionDisplay(n)
        else -> prettyNumber(n)
    }
}

private fun fractionDisplay(n: Double): String {
    if (abs(n) >= 1e10 || n % 1.0 == 0.0) return prettyNumber(n)
    var x = abs(n)
    var p = 0L
    var q = 1L
    var prevP = 1L
    var prevQ = 0L
    // 收敛分数。分母超过百万或误差太大时，保留十进制。
    repeat(40) {
        if (x > 1e10) return prettyNumber(n)
        val a = floor(x).toLong()
        val nextQ = a * prevQ + q
        if (nextQ > 1_000_000) return prettyNumber(n)
        val nextP = a * prevP + p
        if (abs(nextP.toDouble() / nextQ - abs(n)) < abs(n) * 1e-13) {
            return (if (n < 0) "−" else "") + "$nextP/$nextQ"
        }
        p = prevP
        q = prevQ
        prevP = nextP
        prevQ = nextQ
        x = 1 / (x - a)
    }
    return prettyNumber(n)
}

internal fun solveInterval(expr: String, lower: Double, upper: Double): Double {
    require(lower.isFinite() && upper.isFinite() && lower < upper) { "请输入递增的有限区间" }
    val sides = expr.split('=')
    require(sides.size in 1..2) { "只支持一个等号" }
    fun value(x: Double): Double {
        fun eval(s: String) = GraphParser(s) { if (it == "x") x else null }.parse()
        val y = eval(sides[0]) - (sides.getOrNull(1)?.let(::eval) ?: 0.0)
        require(y.isFinite()) { "函数在区间内无定义" }
        return y
    }
    var lo = lower
    var hi = upper
    var left = value(lo)
    val right = value(hi)
    if (left == 0.0) return lo
    if (right == 0.0) return hi
    require(left.sign != right.sign) { "请选择连续且两端异号的区间，或让端点正好是根" }
    repeat(120) {
        val mid = lo / 2 + hi / 2
        val y = value(mid)
        if (y == 0.0) return mid
        if (y.sign == left.sign) { lo = mid; left = y } else hi = mid
    }
    val root = if (abs(left) < abs(value(hi))) lo else hi
    require(abs(value(root)) <= 1e-7) { "没有收敛到零，检查区间内是否存在间断点" }
    return root
}

internal class Polynomial(private val c: List<Double>) {
    init {
        require(c.size in 2..5 && c.all { it.isFinite() } && c.first() != 0.0) { "按降幂输入一至四次多项式系数，首项非零" }
    }
    private val degree = c.lastIndex
    private val bound = 1.0 + c.drop(1).maxOf { abs(it / c.first()) }
    private fun at(x: Double) = c.fold(0.0) { a, b -> a * x + b }
    private fun zero(x: Double): Boolean {
        val scale = c.fold(0.0) { a, b -> a * abs(x) + abs(b) }
        return abs(at(x)) <= 1e-13 * scale
    }

    // 驻点将实轴分成单调区间，单独检查驻点，保留偶数重根。
    fun roots(): List<Double> {
        require(bound.isFinite() && bound <= 1e14) { "系数量级相差过大" }
        if (degree == 1) return listOf(-c[1] / c[0])
        val derivative = Polynomial(c.dropLast(1).mapIndexed { i, a -> a * (degree - i) })
        val edges = listOf(-bound) + derivative.roots().filter { abs(it) < bound } + bound
        val found = edges.filter(::zero).toMutableList()
        for ((a, b) in edges.zipWithNext()) {
            if (zero(a) || zero(b) || at(a).sign == at(b).sign) continue
            var l = a
            var r = b
            val sign = at(a).sign
            repeat(160) {
                val mid = (l + r) / 2
                if (at(mid).sign == sign) l = mid else r = mid
            }
            found += (l + r) / 2
        }
        return found.sorted()
    }

    fun inequality(op: String): String {
        val roots = roots()
        val edges = listOf(-bound) + roots + bound
        val parts = mutableListOf<String>()
        val positive = op == ">" || op == "≥"
        val inclusive = op == "≥" || op == "≤"
        for ((i, range) in edges.zipWithNext().withIndex()) {
            val (a, b) = range
            if ((at((a + b) / 2) > 0) == positive) {
                val left = if (i == 0) "(−∞" else "(" + prettyNumber(a)
                val right = if (i == roots.size) "+∞)" else prettyNumber(b) + ")"
                parts += "$left, $right"
            }
            if (inclusive && i < roots.size) parts += "{${prettyNumber(b)}}"
        }
        return parts.joinToString(" ∪ ").ifEmpty { "∅" }
    }
}

internal fun bitResult(a: String, b: String, radix: Int, op: String): String {
    fun parse(s: String): Int {
        val n = s.trim().toLongOrNull(radix) ?: error("请使用选定进制的数字")
        require(n in Int.MIN_VALUE.toLong()..0xffffffffL) { "超出 32 位范围" }
        return n.toInt()
    }
    val x = parse(a)
    val y = if (op in listOf("NOT", "NEG")) 0 else parse(b)
    val z = when (op) {
        "AND" -> x and y
        "OR" -> x or y
        "XOR" -> x xor y
        "XNOR" -> (x xor y).inv()
        "NOT" -> x.inv()
        "NEG" -> -x
        else -> error("未知运算")
    }
    val bits = z.toUInt()
    return "DEC   $z\nHEX   ${bits.toString(16).uppercase()}\nOCT   ${bits.toString(8)}\nBIN   ${bits.toString(2).padStart(32,'0').chunked(4).joinToString(" ")}"
}

internal fun complexReport(expr: String): String {
    val data = ComplexCalc.evaluate(expr)
    val z = requireNotNull(data.value) { data.error ?: "输入有误" }
    val modulus = hypot(z.re, z.im)
    require(modulus.isFinite()) { "数值超出范围" }
    val angle = if (modulus == 0.0) "无定义" else prettyNumber(Math.toDegrees(atan2(z.im, z.re))) + "°"
    return "z = $z\n模  ${prettyNumber(modulus)}\n辐角  $angle\n共轭  ${Complex(z.re, -z.im)}\n实部  ${prettyNumber(z.re)}\n虚部  ${prettyNumber(z.im)}"
}
