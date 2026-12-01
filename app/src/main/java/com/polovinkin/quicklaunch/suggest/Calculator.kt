package com.polovinkin.quicklaunch.suggest

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs
import kotlin.math.floor

/**
 * Arithmetic for the search box: `3x3`, `(12+4)/2`, `2^10`, `15% * 80`, `sqrt(2)`, `2pi`.
 * Pure Kotlin and allocation-light so it can run on every keystroke. Returns null for anything that
 * is not a complete expression with at least one operation, so app names never trigger it.
 */
object Calculator {

    /** Quick reject before parsing: only digits, operators, brackets, letters and spaces. */
    fun looksLikeMath(s: String): Boolean {
        var digit = false
        for (c in s) {
            when {
                c in '0'..'9' -> digit = true
                c in "+-*/x×÷^%!().,· " || c == 'π' || c in 'a'..'z' || c in 'A'..'Z' -> {}
                else -> return false
            }
        }
        return digit
    }

    fun evaluate(input: String): Double? {
        val s = input.trim()
        if (s.isEmpty() || !looksLikeMath(s)) return null
        val p = Parser(s)
        val v = try {
            p.parse()
        } catch (e: ParseException) {
            return null
        }
        if (p.ops == 0 || v.isNaN() || v.isInfinite()) return null
        return v
    }

    /** At most 12 significant digits, so 0.1+0.2 shows 0.3. Plain notation unless huge or tiny. */
    fun format(v: Double): String {
        if (v == 0.0) return "0"
        val bd = BigDecimal(v).round(MathContext(12)).stripTrailingZeros()
        val a = abs(v)
        return if (a >= 1e15 || a < 1e-9) bd.toString() else bd.toPlainString()
    }

    private class ParseException : Exception() {
        override fun fillInStackTrace(): Throwable = this
    }

    private class Parser(private val s: String) {
        private var i = 0
        /** Operations applied; a bare number is not a calculation. */
        var ops = 0

        fun parse(): Double {
            val v = expr()
            skipSpaces()
            if (i != s.length) fail()
            return v
        }

        private fun fail(): Nothing = throw ParseException()

        private fun skipSpaces() {
            while (i < s.length && s[i] == ' ') i++
        }

        private fun peek(): Char {
            skipSpaces()
            return if (i < s.length) s[i] else '\u0000'
        }

        private fun expr(): Double {
            var v = term()
            while (true) {
                when (peek()) {
                    '+' -> { i++; ops++; v += term() }
                    '-' -> { i++; ops++; v -= term() }
                    else -> return v
                }
            }
        }

        private fun term(): Double {
            var v = unary()
            while (true) {
                val c = peek()
                when {
                    c == '*' || c == '×' || c == '·' || isTimesX() -> { i++; ops++; v *= unary() }
                    c == '/' || c == '÷' -> { i++; ops++; v /= unary() }
                    // Implicit multiplication: 2pi, 3(4+1), 2sqrt(2). Never between two plain numbers.
                    c == '(' || c == 'π' || c.isLetter() -> { ops++; v *= unary() }
                    else -> return v
                }
            }
        }

        /** "x" as an operator: `3x3`, `3 x 3`. Not the start of a longer word. */
        private fun isTimesX(): Boolean {
            if (i >= s.length || (s[i] != 'x' && s[i] != 'X')) return false
            return i + 1 >= s.length || !s[i + 1].isLetter()
        }

        private fun unary(): Double = when (peek()) {
            '-' -> { i++; -unary() }
            '+' -> { i++; unary() }
            else -> power()
        }

        private fun power(): Double {
            val base = postfix()
            if (peek() == '^') {
                i++
                ops++
                return Math.pow(base, unary())
            }
            return base
        }

        private fun postfix(): Double {
            var v = primary()
            while (true) {
                when (peek()) {
                    '%' -> { i++; ops++; v /= 100 }
                    '!' -> { i++; ops++; v = factorial(v) }
                    else -> return v
                }
            }
        }

        private fun primary(): Double {
            val c = peek()
            if (c == '(') {
                i++
                val v = expr()
                if (peek() != ')') fail()
                i++
                return v
            }
            if (c == 'π') {
                i++
                return Math.PI
            }
            if (c in '0'..'9' || c == '.' || c == ',') return number()
            if (c.isLetter()) return word()
            fail()
        }

        /** Digits with one decimal separator; a comma counts as one too (3,5 = 3.5). */
        private fun number(): Double {
            val start = i
            var sep = false
            while (i < s.length) {
                val c = s[i]
                if (c in '0'..'9') {
                    i++
                } else if ((c == '.' || c == ',') && !sep) {
                    sep = true
                    i++
                } else {
                    break
                }
            }
            val text = s.substring(start, i).replace(',', '.')
            if (text == ".") fail()
            return text.toDouble()
        }

        private fun word(): Double {
            val start = i
            while (i < s.length && s[i].isLetter()) i++
            var name = s.substring(start, i).lowercase()
            if (name == "log" && i < s.length && s[i] == '2') {
                i++
                name = "log2"
            }
            when (name) {
                "pi" -> return Math.PI
                "e" -> return Math.E
            }
            val fn = FUNCTIONS[name] ?: fail()
            ops++
            // Brackets optional for a simple argument: sqrt 16, sin pi.
            return fn(if (peek() == '(') primary() else postfix())
        }

        private fun factorial(v: Double): Double {
            if (v < 0 || v > 170 || v != floor(v)) fail()
            var r = 1.0
            for (k in 2..v.toInt()) r *= k
            return r
        }
    }

    private val FUNCTIONS: Map<String, (Double) -> Double> = hashMapOf(
        "sqrt" to Math::sqrt,
        "cbrt" to Math::cbrt,
        "abs" to Math::abs,
        "sin" to Math::sin,
        "cos" to Math::cos,
        "tan" to Math::tan,
        "asin" to Math::asin,
        "acos" to Math::acos,
        "atan" to Math::atan,
        "ln" to Math::log,
        "log" to Math::log10,
        "log2" to { v -> Math.log(v) / Math.log(2.0) },
        "exp" to Math::exp,
        "round" to { v -> Math.round(v).toDouble() },
        "floor" to Math::floor,
        "ceil" to Math::ceil,
    )
}
