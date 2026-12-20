package dev.keel.launcher.core.search

import kotlin.math.abs
import kotlin.math.round

object QuickSearchEngine {
    /**
     * Safe arithmetic evaluator (no script engine, no shell eval).
     * Supports +, -, *, /, %, decimals, unary +/-, and parentheses.
     */
    fun evaluateMath(raw: String): String? {
        val input = raw.trim().replace('×', '*').replace('÷', '/').replace(" ", "")
        if (input.isEmpty() || input.length > 48) return null
        if (input.none { it in "+-*/%()" }) return null
        if (input.any { it !in "0123456789.+-*/%()" }) return null

        var pos = 0
        fun peek(): Char? = if (pos < input.length) input[pos] else null

        fun parseNumber(): Double? {
            val start = pos
            var dot = false
            while (pos < input.length) {
                val c = input[pos]
                if (c in '0'..'9') pos++
                else if (c == '.' && !dot) { dot = true; pos++ }
                else break
            }
            if (pos == start) return null
            return input.substring(start, pos).toDoubleOrNull()
        }

        lateinit var parseExpr: () -> Double?
        fun parseFactor(): Double? = when (peek()) {
            '+' -> { pos++; parseFactor() }
            '-' -> { pos++; parseFactor()?.let { -it } }
            '(' -> {
                pos++
                val v = parseExpr()
                if (v == null || peek() != ')') null else { pos++; v }
            }
            else -> parseNumber()
        }

        fun parseTerm(): Double? {
            var left = parseFactor() ?: return null
            while (peek() in listOf('*', '/', '%')) {
                val op = input[pos++]
                val right = parseFactor() ?: return null
                if ((op == '/' || op == '%') && right == 0.0) return null
                left = when (op) { '*' -> left * right; '/' -> left / right; else -> left % right }
            }
            return left
        }

        parseExpr = {
            var left = parseTerm()
            if (left != null) {
                while (peek() in listOf('+', '-')) {
                    val op = input[pos++]
                    val right = parseTerm()
                    if (right == null) {
                        left = null
                        break
                    }
                    val leftValue = left ?: break
                    left = if (op == '+') leftValue + right else leftValue - right
                }
            }
            left
        }

        val value = parseExpr() ?: return null
        if (pos != input.length || !value.isFinite()) return null
        val rounded = round(value * 1_000_000.0) / 1_000_000.0
        return if (abs(rounded % 1.0) < 1e-9) rounded.toLong().toString() else rounded.toString()
    }

    /**
     * Ranks an app search match: exact label (100), prefix (80), word-boundary (60),
     * acronym/initials (50), substring (40), package match (20), or no match (0).
     */
    fun scoreMatch(label: String, pkg: String, query: String): Int {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return 1
        val lbl = label.lowercase()
        val p = pkg.lowercase()
        val words = lbl.split(' ', '-', '_', '.').filter { it.isNotEmpty() }
        val initials = words.map { it[0] }.joinToString("")
        return when {
            lbl == q -> 100
            lbl.startsWith(q) -> 80
            words.any { it.startsWith(q) } -> 60
            q.length >= 2 && initials.startsWith(q) -> 50
            lbl.contains(q) -> 40
            p.contains(q) -> 20
            else -> 0
        }
    }
}
