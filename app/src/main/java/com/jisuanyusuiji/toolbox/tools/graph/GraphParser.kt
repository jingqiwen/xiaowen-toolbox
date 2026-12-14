package com.jisuanyusuiji.toolbox.tools.graph

import kotlin.math.pow

/**
 * 本地函数表达式解析器，支持变量和常用数学函数。
 * 变量通过 variables 回调获取（x、y、t、theta、a、b、c、d 等）。
 * 兼容隐式乘法（2x、3sinx、2(x+1)）与省略括号写法（sinx = sin(x)、lnx = ln(x)）。
 */
class GraphParser(
    private val src: String,
    private val variables: (String) -> Double?
) {
    private val s = src.lowercase()
        .replace("π", "pi")
        .replace("−", "-")
        .replace("（", "(").replace("）", ")").replace("，", ",")
        .replace("²", "^2").replace("³", "^3").replace("×", "*")
        .replace("÷", "/")
    private var pos = 0

    private companion object {
        /** 可以“省略括号”使用的单参数函数（sinx、lnx、tan2x ...） */
        val UNARY_FUNCTIONS = listOf(
            "asin", "acos", "atan", "sinh", "cosh", "tanh",
            "sqrt", "cbrt", "floor", "ceil", "round",
            "sin", "cos", "tan", "log2", "log", "ln", "abs", "exp", "sign"
        )
    }

    fun parse(): Double {
        require(s.length <= 512) { "表达式过长" }
        val v = expression()
        skipSpaces()
        if (pos < s.length) fail("存在无法识别的字符")
        return v
    }

    private fun expression(): Double {
        var v = term()
        while (true) {
            skipSpaces()
            when (peek()) {
                '+' -> { pos++; v += term() }
                '-' -> { pos++; v -= term() }
                else -> return v
            }
        }
    }

    private fun term(): Double {
        var v = unary()
        while (true) {
            skipSpaces()
            when (val c = peek()) {
                '*' -> { pos++; v *= unary() }
                '/' -> {
                    pos++
                    val d = unary()
                    if (d == 0.0) throw IllegalArgumentException("除数不能为 0")
                    v /= d
                }
                // 隐式乘法：2x、3sinx、2(x+1)、(x+1)(x-1)
                '(' -> v *= unary()
                else -> {
                    if (c != null && (c.isLetter() || c.isDigit() || c == '.')) v *= unary()
                    else return v
                }
            }
        }
    }

    private fun power(): Double {
        val base = postfix()
        skipSpaces()
        if (peek() == '^') {
            pos++
            return base.pow(unary())
        }
        return base
    }

    private fun unary(): Double {
        skipSpaces()
        return when (peek()) {
            '+' -> { pos++; unary() }
            '-' -> { pos++; -unary() }
            else -> power()
        }
    }

    private fun postfix(): Double {
        var v = primary()
        while (true) {
            skipSpaces()
            when (peek()) {
                '!' -> {
                    pos++
                    if (v < 0 || v != v.toLong().toDouble() || v > 170) throw IllegalArgumentException("阶乘参数无效")
                    var r = 1.0
                    for (i in 2..v.toInt()) r *= i
                    v = r
                }
                '%' -> { pos++; v /= 100.0 }
                else -> return v
            }
        }
    }

    private fun primary(): Double {
        skipSpaces()
        val c = peek() ?: throw IllegalArgumentException("表达式不完整")
        if (c == '(') {
            pos++
            val v = expression()
            skipSpaces()
            expect(')')
            return v
        }
        if (c.isDigit() || c == '.') return number()
        if (c.isLetter()) return identifier()
        throw IllegalArgumentException("意外的字符：$c")
    }

    private fun number(): Double {
        val start = pos
        while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
        if (pos < s.length && s[pos] == 'e') {
            val save = pos
            pos++
            if (pos < s.length && (s[pos] == '+' || s[pos] == '-')) pos++
            val eStart = pos
            while (pos < s.length && s[pos].isDigit()) pos++
            if (pos == eStart) pos = save
        }
        return s.substring(start, pos).toDoubleOrNull() ?: throw IllegalArgumentException("数字格式错误")
    }

    private fun identifier(): Double {
        val start = pos
        while (pos < s.length && (s[pos].isLetter() || s[pos] == '_')) pos++
        if (s.startsWith("log2", start) || s.startsWith("atan2", start)) pos++
        val name = s.substring(start, pos)
        if (name == "pi") return Math.PI
        if (name == "e") return Math.E
        variables(name)?.let { return it }
        skipSpaces()
        if (peek() == '(') {
            pos++
            val args = mutableListOf<Double>()
            skipSpaces()
            if (peek() != ')') {
                args.add(expression())
                skipSpaces()
                while (peek() == ',') {
                    pos++
                    args.add(expression())
                    skipSpaces()
                }
            }
            expect(')')
            return call(name, args)
        }
        return when (name) {
            "pi" -> Math.PI
            "e" -> Math.E
            "inf" -> Double.POSITIVE_INFINITY
            else -> variables(name) ?: run {
                // 兼容 sinx、lnx、tan2x 等省略括号写法
                val fn = UNARY_FUNCTIONS
                    .filter { name.startsWith(it) && name.length > it.length }
                    .maxByOrNull { it.length }
                if (fn != null) {
                    pos = start + fn.length
                    call(fn, listOf(term()))
                } else {
                    throw IllegalArgumentException("未知变量或函数：$name（函数请写成 sin(x)，变量可用 x、y、t、a、b、c、d）")
                }
            }
        }
    }

    private fun call(name: String, args: List<Double>): Double {
        val arity = when (name) {
            "min", "max", "pow", "mod", "atan2" -> 2
            "if" -> 3
            else -> 1
        }
        require(args.size == arity) { "$name 需要 $arity 个参数" }
        fun one() = args[0]
        fun two() = args[0] to args[1]
        return when (name) {
            "sin" -> kotlin.math.sin(one())
            "cos" -> kotlin.math.cos(one())
            "tan" -> kotlin.math.tan(one())
            "asin" -> kotlin.math.asin(one())
            "acos" -> kotlin.math.acos(one())
            "atan" -> kotlin.math.atan(one())
            "sinh" -> kotlin.math.sinh(one())
            "cosh" -> kotlin.math.cosh(one())
            "tanh" -> kotlin.math.tanh(one())
            "ln" -> kotlin.math.ln(one())
            "log" -> kotlin.math.log10(one())
            "log2" -> kotlin.math.ln(one()) / kotlin.math.ln(2.0)
            "sqrt" -> kotlin.math.sqrt(one())
            "cbrt" -> Math.cbrt(one())
            "abs" -> kotlin.math.abs(one())
            "exp" -> kotlin.math.exp(one())
            "floor" -> kotlin.math.floor(one())
            "ceil" -> kotlin.math.ceil(one())
            "round" -> kotlin.math.round(one())
            "sign" -> kotlin.math.sign(one())
            "min" -> { val (a, b) = two(); kotlin.math.min(a, b) }
            "max" -> { val (a, b) = two(); kotlin.math.max(a, b) }
            "pow" -> { val (a, b) = two(); a.pow(b) }
            "mod" -> { val (a, b) = two(); a % b }
            "atan2" -> { val (a, b) = two(); kotlin.math.atan2(a, b) }
            "if" -> { if (args[0] != 0.0) args[1] else args[2] }
            else -> throw IllegalArgumentException("不支持的函数：$name")
        }
    }

    private fun peek(): Char? = if (pos < s.length) s[pos] else null

    private fun expect(c: Char) {
        skipSpaces()
        if (peek() != c) throw IllegalArgumentException("缺少 $c")
        pos++
    }

    private fun skipSpaces() {
        while (pos < s.length && s[pos].isWhitespace()) pos++
    }

    private fun fail(msg: String): Nothing = throw IllegalArgumentException(msg)
}
