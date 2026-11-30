package com.example.calculator.engine

import com.example.calculator.model.AngleUnit
import com.example.calculator.model.BaseMode
import com.example.calculator.model.BaseReadout
import java.math.BigDecimal
import java.math.MathContext
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.acosh
import kotlin.math.asin
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.atanh
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

data class Complex(val re: Double, val im: Double = 0.0) {
    val isReal: Boolean get() = abs(im) < 1e-11
    val magnitude: Double get() = hypot(re, im)
    val phaseRad: Double get() = atan2(im, re)

    operator fun plus(o: Complex) = Complex(re + o.re, im + o.im)
    operator fun minus(o: Complex) = Complex(re - o.re, im - o.im)
    operator fun unaryMinus() = Complex(-re, -im)
    operator fun times(o: Complex) = Complex(re * o.re - im * o.im, re * o.im + im * o.re)
    operator fun div(o: Complex): Complex {
        val denom = o.re * o.re + o.im * o.im
        if (denom == 0.0) throw ArithmeticException("Division by zero")
        return Complex((re * o.re + im * o.im) / denom, (im * o.re - re * o.im) / denom)
    }

    fun pow(exponent: Complex): Complex {
        if (isReal && exponent.isReal) {
            if (re == 0.0 && exponent.re == 0.0) return Complex(1.0)
            if (re >= 0.0) return Complex(re.pow(exponent.re))
            // Negative base with integer exponent
            if (abs(exponent.re - round(exponent.re)) < 1e-11) {
                return Complex(re.pow(round(exponent.re)))
            }
        }
        if (re == 0.0 && im == 0.0) {
            return if (exponent.re > 0.0) Complex(0.0) else throw ArithmeticException("Zero to non-positive power")
        }
        val lnZ = Complex(ln(magnitude), phaseRad)
        val prod = exponent * lnZ
        val r = exp(prod.re)
        return Complex(r * cos(prod.im), r * sin(prod.im))
    }

    fun sqrtC(): Complex {
        if (isReal && re >= 0.0) return Complex(sqrt(re))
        if (isReal && re < 0.0) return Complex(0.0, sqrt(-re))
        val r = magnitude
        val realPart = sqrt((r + re) / 2.0)
        val imagPart = sign(if (im == 0.0) 1.0 else im) * sqrt((r - re) / 2.0)
        return Complex(realPart, imagPart)
    }
}

sealed interface EvalOutcome {
    data class Numeric(
        val value: Complex,
        val formatted: String,
        val fractionForm: String?,
    ) : EvalOutcome

    data class SymbolicHint(val message: String) : EvalOutcome
    data class Error(val message: String) : EvalOutcome
}

object MathEngine {

    private const val TAU = 2.0 * PI
    private const val PHI = 1.618033988749895

    fun containsSymbolicOnlyTokens(expr: String): Boolean {
        val symbolicChars = setOf(
            '∀', '∃', '∈', '∉', '⊂', '⊆', '∪', '∩', '∅',
            '∧', '∨', '¬', '⊕', '⇒', '⇔', '⊤', '⊥', '∴', '∵',
            '≠', '≤', '≥', '≈', '∝', '≡', '≅', '∂', '∇', '→',
            'α', 'β', 'γ', 'θ', 'λ', 'μ', 'σ', 'ω', 'Ω', 'Σ', 'Π', 'Φ', 'Ψ', 'ρ', 'ε', 'δ'
        )
        if (expr.any { it in symbolicChars }) return true
        // Standalone '=' or equation variables y, z, or standalone x outside calculus functions
        if (expr.contains('=')) return true
        return false
    }

    fun evaluate(
        expression: String,
        angleUnit: AngleUnit = AngleUnit.DEG,
        ans: Complex = Complex(0.0),
        precision: Int = 8,
        useThousands: Boolean = true,
        scientificNotation: Boolean = false,
        showFraction: Boolean = false,
    ): EvalOutcome {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return EvalOutcome.Error("Empty")

        if (containsSymbolicOnlyTokens(trimmed)) {
            return EvalOutcome.SymbolicHint("Symbolic expression — tap Solve with AI")
        }

        return try {
            val value = evaluateComplex(trimmed, angleUnit, ans, emptyMap())
            if (!value.re.isFinite() || !value.im.isFinite()) {
                return EvalOutcome.Error("Math error (undefined)")
            }
            val fraction = if (value.isReal) toFractionString(value.re) else null
            val formatted = if (showFraction && fraction != null) {
                fraction
            } else {
                formatComplex(value, precision, useThousands, scientificNotation)
            }
            EvalOutcome.Numeric(value, formatted, fraction)
        } catch (e: UnboundVariableException) {
            EvalOutcome.SymbolicHint("Contains variable '${e.name}' — tap Graph or Solve with AI")
        } catch (e: ArithmeticException) {
            EvalOutcome.Error(e.message ?: "Math error")
        } catch (e: IllegalArgumentException) {
            EvalOutcome.Error(e.message ?: "Syntax error")
        } catch (_: Exception) {
            EvalOutcome.Error("Syntax error")
        }
    }

    fun evaluateForGraph(expression: String, x: Double, angleUnit: AngleUnit = AngleUnit.RAD): Double? {
        return try {
            val res = evaluateComplex(expression, angleUnit, Complex(0.0), mapOf("x" to Complex(x)))
            if (res.isReal && res.re.isFinite()) res.re else null
        } catch (_: Exception) {
            null
        }
    }

    fun evaluateBaseN(expression: String, baseMode: BaseMode): Result<Pair<Long, BaseReadout>> {
        return runCatching {
            val cleaned = expression.trim()
            if (cleaned.isEmpty()) return@runCatching 0L to formatBaseReadout(0L)
            val parser = BaseNParser(cleaned, baseMode)
            val value = parser.parse()
            value to formatBaseReadout(value)
        }
    }

    fun formatBaseReadout(value: Long): BaseReadout {
        val hex = java.lang.Long.toHexString(value).uppercase(Locale.US)
        val oct = java.lang.Long.toOctalString(value)
        val binRaw = java.lang.Long.toBinaryString(value)
        val binGrouped = binRaw.reversed().chunked(4).joinToString(" ").reversed()
        return BaseReadout(
            hex = hex,
            dec = value.toString(),
            oct = oct,
            bin = binGrouped
        )
    }

    fun formatComplex(
        c: Complex,
        precision: Int = 8,
        useThousands: Boolean = true,
        scientificNotation: Boolean = false,
    ): String {
        val reClean = if (abs(c.re) < 1e-12) 0.0 else c.re
        val imClean = if (abs(c.im) < 1e-12) 0.0 else c.im
        if (imClean == 0.0) {
            return formatReal(reClean, precision, useThousands, scientificNotation)
        }
        val imAbs = abs(imClean)
        val imStr = if (abs(imAbs - 1.0) < 1e-11) "i" else "${formatReal(imAbs, precision, useThousands, scientificNotation)}i"
        return if (reClean == 0.0) {
            if (imClean < 0) "-$imStr" else imStr
        } else {
            val reStr = formatReal(reClean, precision, useThousands, scientificNotation)
            val sign = if (imClean < 0) " - " else " + "
            "$reStr$sign$imStr"
        }
    }

    fun formatReal(
        value: Double,
        precision: Int = 8,
        useThousands: Boolean = true,
        scientificNotation: Boolean = false,
    ): String {
        if (value.isNaN()) return "NaN"
        if (value.isInfinite()) return if (value > 0) "∞" else "-∞"
        val clean = if (abs(value) < 1e-13) 0.0 else value

        val symbols = DecimalFormatSymbols(Locale.US)
        if (scientificNotation || (clean != 0.0 && (abs(clean) >= 1e12 || abs(clean) < 1e-7))) {
            val pattern = "0." + "#".repeat(precision.coerceIn(1, 10)) + "E0"
            val df = DecimalFormat(pattern, symbols)
            return df.format(clean)
        }

        // Round using BigDecimal to prevent 0.1+0.2=0.30000000000000004 artifacts
        val bd = BigDecimal.valueOf(clean)
            .setScale(precision.coerceIn(1, 12), java.math.RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val pattern = if (useThousands) "#,##0." + "#".repeat(precision.coerceIn(1, 12))
        else "0." + "#".repeat(precision.coerceIn(1, 12))
        val df = DecimalFormat(pattern, symbols)
        val result = df.format(bd)
        return if (result == "-0") "0" else result
    }

    fun toFractionString(value: Double, maxDenom: Long = 10000L): String? {
        if (!value.isFinite()) return null
        if (abs(value - round(value)) < 1e-10) return null
        val sign = if (value < 0) -1L else 1L
        val x = abs(value)
        if (x > 1e7) return null

        var h1 = 1L
        var h2 = 0L
        var k1 = 0L
        var k2 = 1L
        var b = x
        for (iter in 0 until 32) {
            val a = floor(b).toLong()
            val auxH = a * h1 + h2
            val auxK = a * k1 + k2
            if (auxK > maxDenom) break
            h2 = h1
            h1 = auxH
            k2 = k1
            k1 = auxK
            val frac = b - a
            if (frac < 1e-11) break
            b = 1.0 / frac
        }
        if (k1 <= 1L) return null
        val approx = h1.toDouble() / k1.toDouble()
        return if (abs(x - approx) < 1e-9) {
            "${sign * h1}/$k1"
        } else null
    }

    private fun evaluateComplex(
        expr: String,
        angleUnit: AngleUnit,
        ans: Complex,
        vars: Map<String, Complex>,
    ): Complex {
        val tokens = tokenize(expr)
        val parser = ExprParser(tokens, angleUnit, ans, vars)
        val result = parser.parseExpression()
        if (!parser.isAtEnd()) {
            throw IllegalArgumentException("Unexpected token '${parser.peek().text}'")
        }
        return result
    }

    // --- Tokenizer ---

    private enum class TokType {
        NUMBER, IDENT, OP, LPAREN, RPAREN, COMMA, BAR, LFLOOR, RFLOOR, LCEIL, RCEIL,
        SUPERSCRIPT, FACTORIAL, PERCENT, EOF
    }

    private data class Tok(val type: TokType, val text: String, val startIdx: Int)

    private fun preprocess(raw: String): String {
        return raw
            .replace("−", "-")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("·", "*")
            .replace("sin⁻¹", "asin")
            .replace("cos⁻¹", "acos")
            .replace("tan⁻¹", "atan")
            .replace("sinh⁻¹", "asinh")
            .replace("cosh⁻¹", "acosh")
            .replace("tanh⁻¹", "atanh")
            .replace("d/dx", "deriv")
            .replace("log₂", "log2")
            .replace("logₐ", "logb")
            .replace("ⁿ√", "nroot")
            .replace("√", "sqrt")
            .replace("∛", "cbrt")
            .replace("∫", "integ")
            .replace("∑", "sum")
            .replace("∏", "prod")
            .replace("²", "^2")
            .replace("³", "^3")
            .replace("⁻¹", "^(-1)")
            .replace("°", "*deg2rad")
            .replace("π", "pi")
            .replace("τ", "tau")
            .replace("φ", "phi")
            .replace("∞", "inf")
            .replace("−", "-")
    }

    private fun tokenize(raw: String): List<Tok> {
        val s = preprocess(raw)
        val out = mutableListOf<Tok>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || (c == '.' && i + 1 < s.length && s[i + 1].isDigit()) -> {
                    val start = i
                    var hasDot = false
                    while (i < s.length && (s[i].isDigit() || (s[i] == '.' && !hasDot))) {
                        if (s[i] == '.') hasDot = true
                        i++
                    }
                    // Scientific notation e.g. 1.5E-3 or 2e5
                    if (i < s.length && (s[i] == 'E' || (s[i] == 'e' && i + 1 < s.length && (s[i + 1].isDigit() || s[i + 1] == '+' || s[i + 1] == '-')))) {
                        val save = i
                        i++
                        if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
                        if (i < s.length && s[i].isDigit()) {
                            while (i < s.length && s[i].isDigit()) i++
                        } else {
                            i = save
                        }
                    }
                    out.add(Tok(TokType.NUMBER, s.substring(start, i), start))
                }
                c.isLetter() || c == '_' -> {
                    val start = i
                    while (i < s.length && (s[i].isLetterOrDigit() || s[i] == '_')) i++
                    out.add(Tok(TokType.IDENT, s.substring(start, i), start))
                }
                c == '(' -> { out.add(Tok(TokType.LPAREN, "(", i)); i++ }
                c == ')' -> { out.add(Tok(TokType.RPAREN, ")", i)); i++ }
                c == ',' -> { out.add(Tok(TokType.COMMA, ",", i)); i++ }
                c == '|' -> { out.add(Tok(TokType.BAR, "|", i)); i++ }
                c == '⌊' -> { out.add(Tok(TokType.LFLOOR, "⌊", i)); i++ }
                c == '⌋' -> { out.add(Tok(TokType.RFLOOR, "⌋", i)); i++ }
                c == '⌈' -> { out.add(Tok(TokType.LCEIL, "⌈", i)); i++ }
                c == '⌉' -> { out.add(Tok(TokType.RCEIL, "⌉", i)); i++ }
                c == '!' -> { out.add(Tok(TokType.FACTORIAL, "!", i)); i++ }
                c == '%' -> { out.add(Tok(TokType.PERCENT, "%", i)); i++ }
                c in setOf('+', '-', '*', '/', '^', '∠') -> {
                    out.add(Tok(TokType.OP, c.toString(), i)); i++
                }
                else -> throw IllegalArgumentException("Unexpected symbol '$c'")
            }
        }
        out.add(Tok(TokType.EOF, "", s.length))
        return out
    }

    private class UnboundVariableException(val name: String) : RuntimeException()

    private class ExprParser(
        private val tokens: List<Tok>,
        private val angleUnit: AngleUnit,
        private val ans: Complex,
        private val vars: Map<String, Complex>,
    ) {
        private var pos = 0

        fun peek(offset: Int = 0): Tok = tokens.getOrElse(pos + offset) { tokens.last() }
        fun advance(): Tok = tokens[pos++]
        fun isAtEnd(): Boolean = peek().type == TokType.EOF

        fun parseExpression(): Complex = parseAddSub()

        private fun parseAddSub(): Complex {
            var left = parseMulDiv()
            while (peek().type == TokType.OP && (peek().text == "+" || peek().text == "-")) {
                val op = advance().text
                // Smart percentage: A + B% -> A + A*(B/100)
                val rightStartPos = pos
                val right = parseMulDiv()
                val usedPercent = pos > rightStartPos && tokens[pos - 1].type == TokType.PERCENT
                val adjustedRight = if (usedPercent && left.isReal && right.isReal) {
                    Complex(left.re * right.re)
                } else {
                    right
                }
                left = if (op == "+") left + adjustedRight else left - adjustedRight
            }
            return left
        }

        private fun parseMulDiv(): Complex {
            var left = parseUnary()
            while (true) {
                val t = peek()
                when {
                    t.type == TokType.OP && (t.text == "*" || t.text == "/") -> {
                        advance()
                        val right = parseUnary()
                        left = if (t.text == "*") left * right else left / right
                    }
                    t.type == TokType.OP && t.text == "∠" -> {
                        advance()
                        val angle = parseUnary()
                        if (!left.isReal || !angle.isReal) throw IllegalArgumentException("Polar form requires real magnitude & angle")
                        val rad = toRadians(angle.re)
                        left = Complex(left.re * cos(rad), left.re * sin(rad))
                    }
                    t.type == TokType.IDENT && t.text.equals("mod", ignoreCase = true) -> {
                        advance()
                        val right = parseUnary()
                        if (!left.isReal || !right.isReal) throw IllegalArgumentException("mod requires real numbers")
                        if (right.re == 0.0) throw ArithmeticException("Modulo by zero")
                        left = Complex(((left.re % right.re) + right.re) % right.re)
                    }
                    t.type == TokType.IDENT && (t.text == "nPr" || t.text == "nCr") -> {
                        val op = advance().text
                        val right = parseUnary()
                        if (!left.isReal || !right.isReal) throw IllegalArgumentException("$op requires real integers")
                        val n = round(left.re).toLong()
                        val r = round(right.re).toLong()
                        left = Complex(if (op == "nPr") nPr(n, r) else nCr(n, r))
                    }
                    // Implicit multiplication: 2pi, 2(3), (2)(3), 2sin(30)
                    canStartImplicitMul(t) -> {
                        val right = parseUnary()
                        left *= right
                    }
                    else -> break
                }
            }
            return left
        }

        private fun canStartImplicitMul(t: Tok): Boolean {
            return when (t.type) {
                TokType.LPAREN, TokType.LFLOOR, TokType.LCEIL -> true
                TokType.IDENT -> !t.text.equals("mod", true) && t.text != "nPr" && t.text != "nCr" && t.text != "deg2rad"
                TokType.NUMBER -> false
                else -> false
            }
        }

        private fun parseUnary(): Complex {
            val t = peek()
            if (t.type == TokType.OP && (t.text == "+" || t.text == "-")) {
                advance()
                val v = parseUnary()
                return if (t.text == "-") -v else v
            }
            return parsePower()
        }

        private fun parsePower(): Complex {
            val base = parsePostfix()
            if (peek().type == TokType.OP && peek().text == "^") {
                advance()
                val exp = parseUnary()
                return base.pow(exp)
            }
            return base
        }

        private fun parsePostfix(): Complex {
            var value = parsePrimary()
            while (true) {
                when (peek().type) {
                    TokType.FACTORIAL -> {
                        advance()
                        if (!value.isReal) throw IllegalArgumentException("Factorial requires real non-negative integer")
                        value = Complex(factorial(value.re))
                    }
                    TokType.PERCENT -> {
                        advance()
                        value = Complex(value.re / 100.0, value.im / 100.0)
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): Complex {
            val t = peek()
            return when (t.type) {
                TokType.NUMBER -> {
                    advance()
                    Complex(t.text.toDouble())
                }
                TokType.LPAREN -> {
                    advance()
                    val v = parseExpression()
                    if (peek().type != TokType.RPAREN) throw IllegalArgumentException("Missing ')'")
                    advance()
                    v
                }
                TokType.BAR -> {
                    advance()
                    val v = parseExpression()
                    if (peek().type != TokType.BAR) throw IllegalArgumentException("Missing '|'")
                    advance()
                    Complex(v.magnitude)
                }
                TokType.LFLOOR -> {
                    advance()
                    val v = parseExpression()
                    if (peek().type != TokType.RFLOOR) throw IllegalArgumentException("Missing '⌋'")
                    advance()
                    if (!v.isReal) throw IllegalArgumentException("Floor requires real value")
                    Complex(floor(v.re))
                }
                TokType.LCEIL -> {
                    advance()
                    val v = parseExpression()
                    if (peek().type != TokType.RCEIL) throw IllegalArgumentException("Missing '⌉'")
                    advance()
                    if (!v.isReal) throw IllegalArgumentException("Ceil requires real value")
                    Complex(ceil(v.re))
                }
                TokType.IDENT -> parseIdentifierOrCall()
                else -> throw IllegalArgumentException("Expected value near '${t.text}'")
            }
        }

        private fun parseIdentifierOrCall(): Complex {
            val ident = advance().text
            val lower = ident.lowercase(Locale.US)

            // Special calculus / series functions that take (exprWithX, a, b)
            if (lower in setOf("integ", "deriv", "sum", "prod") && peek().type == TokType.LPAREN) {
                return parseCalculusCall(lower)
            }

            // Standard function call: name(arg1, arg2, ...)
            if (peek().type == TokType.LPAREN) {
                advance()
                val args = mutableListOf<Complex>()
                if (peek().type != TokType.RPAREN) {
                    args.add(parseExpression())
                    while (peek().type == TokType.COMMA) {
                        advance()
                        args.add(parseExpression())
                    }
                }
                if (peek().type != TokType.RPAREN) throw IllegalArgumentException("Missing ')' after $ident")
                advance()
                return evalFunction(lower, args)
            }

            // Variable lookup
            vars[ident]?.let { return it }
            vars[lower]?.let { return it }

            // Built-in constants
            return when (lower) {
                "pi" -> Complex(PI)
                "e" -> Complex(Math.E)
                "tau" -> Complex(TAU)
                "phi" -> Complex(PHI)
                "i" -> Complex(0.0, 1.0)
                "ans" -> ans
                "inf" -> Complex(Double.POSITIVE_INFINITY)
                "deg2rad" -> Complex(PI / 180.0)
                else -> {
                    // Check if implicit prefix with sqrt/func failed or unbound variable like x
                    throw UnboundVariableException(ident)
                }
            }
        }

        private fun parseCalculusCall(fn: String): Complex {
            // Capture raw token slices inside (...) split at top-level commas
            advance() // consume '('
            val argTokenGroups = mutableListOf<MutableList<Tok>>()
            var current = mutableListOf<Tok>()
            var depth = 0
            while (!isAtEnd()) {
                val t = peek()
                if (t.type == TokType.RPAREN && depth == 0) {
                    advance()
                    break
                }
                if (t.type == TokType.COMMA && depth == 0) {
                    advance()
                    argTokenGroups.add(current)
                    current = mutableListOf()
                    continue
                }
                if (t.type == TokType.LPAREN || t.type == TokType.LFLOOR || t.type == TokType.LCEIL) depth++
                if (t.type == TokType.RPAREN || t.type == TokType.RFLOOR || t.type == TokType.RCEIL) depth--
                current.add(advance())
            }
            argTokenGroups.add(current)

            fun evalTokens(toks: List<Tok>, localVars: Map<String, Complex>): Complex {
                val subTokens = toks + Tok(TokType.EOF, "", 0)
                val p = ExprParser(subTokens, angleUnit, ans, vars + localVars)
                val v = p.parseExpression()
                if (!p.isAtEnd()) throw IllegalArgumentException("Syntax error in $fn argument")
                return v
            }

            return when (fn) {
                "deriv" -> {
                    if (argTokenGroups.size != 2) throw IllegalArgumentException("d/dx(expr, x0) requires 2 arguments")
                    val x0 = evalTokens(argTokenGroups[1], emptyMap())
                    if (!x0.isReal) throw IllegalArgumentException("x0 must be real")
                    val h = 1e-5 * maxOf(1.0, abs(x0.re))
                    val f1 = evalTokens(argTokenGroups[0], mapOf("x" to Complex(x0.re - 2 * h))).re
                    val f2 = evalTokens(argTokenGroups[0], mapOf("x" to Complex(x0.re - h))).re
                    val f3 = evalTokens(argTokenGroups[0], mapOf("x" to Complex(x0.re + h))).re
                    val f4 = evalTokens(argTokenGroups[0], mapOf("x" to Complex(x0.re + 2 * h))).re
                    Complex((f1 - 8 * f2 + 8 * f3 - f4) / (12.0 * h))
                }
                "integ" -> {
                    if (argTokenGroups.size != 3) throw IllegalArgumentException("∫(expr, a, b) requires 3 arguments")
                    val a = evalTokens(argTokenGroups[1], emptyMap()).re
                    val b = evalTokens(argTokenGroups[2], emptyMap()).re
                    if (a == b) return Complex(0.0)
                    val n = 200
                    val h = (b - a) / n
                    var sum = evalTokens(argTokenGroups[0], mapOf("x" to Complex(a))).re +
                        evalTokens(argTokenGroups[0], mapOf("x" to Complex(b))).re
                    for (k in 1 until n) {
                        val xk = a + k * h
                        val coeff = if (k % 2 == 0) 2.0 else 4.0
                        sum += coeff * evalTokens(argTokenGroups[0], mapOf("x" to Complex(xk))).re
                    }
                    Complex(sum * h / 3.0)
                }
                "sum", "prod" -> {
                    if (argTokenGroups.size != 3) throw IllegalArgumentException("$fn(expr, start, end) requires 3 arguments")
                    val start = round(evalTokens(argTokenGroups[1], emptyMap()).re).toInt()
                    val end = round(evalTokens(argTokenGroups[2], emptyMap()).re).toInt()
                    if (end - start > 10000) throw IllegalArgumentException("Range too large (max 10,000)")
                    var acc = if (fn == "sum") Complex(0.0) else Complex(1.0)
                    for (k in start..end) {
                        val term = evalTokens(argTokenGroups[0], mapOf("x" to Complex(k.toDouble()), "k" to Complex(k.toDouble())))
                        acc = if (fn == "sum") acc + term else acc * term
                    }
                    acc
                }
                else -> throw IllegalArgumentException("Unknown function $fn")
            }
        }

        private fun evalFunction(fn: String, args: List<Complex>): Complex {
            fun req1(): Complex {
                if (args.size != 1) throw IllegalArgumentException("$fn requires 1 argument")
                return args[0]
            }
            fun req1Real(): Double {
                val c = req1()
                if (!c.isReal) throw IllegalArgumentException("$fn requires a real argument")
                return c.re
            }
            fun req2Real(): Pair<Double, Double> {
                if (args.size != 2 || !args[0].isReal || !args[1].isReal) {
                    throw IllegalArgumentException("$fn requires 2 real arguments")
                }
                return args[0].re to args[1].re
            }

            return when (fn) {
                "sin" -> Complex(sin(toRadians(req1Real())))
                "cos" -> Complex(cos(toRadians(req1Real())))
                "tan" -> {
                    val rad = toRadians(req1Real())
                    val c = cos(rad)
                    if (abs(c) < 1e-15) throw ArithmeticException("tan undefined")
                    Complex(sin(rad) / c)
                }
                "csc" -> {
                    val s = sin(toRadians(req1Real()))
                    if (abs(s) < 1e-15) throw ArithmeticException("csc undefined")
                    Complex(1.0 / s)
                }
                "sec" -> {
                    val c = cos(toRadians(req1Real()))
                    if (abs(c) < 1e-15) throw ArithmeticException("sec undefined")
                    Complex(1.0 / c)
                }
                "cot" -> {
                    val rad = toRadians(req1Real())
                    val s = sin(rad)
                    if (abs(s) < 1e-15) throw ArithmeticException("cot undefined")
                    Complex(cos(rad) / s)
                }
                "asin" -> {
                    val x = req1Real()
                    if (x < -1.0 || x > 1.0) throw ArithmeticException("Domain error for sin⁻¹")
                    Complex(fromRadians(asin(x)))
                }
                "acos" -> {
                    val x = req1Real()
                    if (x < -1.0 || x > 1.0) throw ArithmeticException("Domain error for cos⁻¹")
                    Complex(fromRadians(acos(x)))
                }
                "atan" -> Complex(fromRadians(atan(req1Real())))
                "sinh" -> Complex(sinh(req1Real()))
                "cosh" -> Complex(cosh(req1Real()))
                "tanh" -> Complex(tanh(req1Real()))
                "asinh" -> Complex(asinh(req1Real()))
                "acosh" -> {
                    val x = req1Real()
                    if (x < 1.0) throw ArithmeticException("Domain error for cosh⁻¹")
                    Complex(acosh(x))
                }
                "atanh" -> {
                    val x = req1Real()
                    if (x <= -1.0 || x >= 1.0) throw ArithmeticException("Domain error for tanh⁻¹")
                    Complex(atanh(x))
                }
                "log" -> {
                    val x = req1Real()
                    if (x <= 0.0) throw ArithmeticException("log domain error")
                    Complex(log10(x))
                }
                "ln" -> {
                    val c = req1()
                    if (c.re == 0.0 && c.im == 0.0) throw ArithmeticException("ln(0) undefined")
                    if (c.isReal && c.re > 0.0) Complex(ln(c.re))
                    else Complex(ln(c.magnitude), c.phaseRad)
                }
                "log2" -> {
                    val x = req1Real()
                    if (x <= 0.0) throw ArithmeticException("log₂ domain error")
                    Complex(log2(x))
                }
                "logb" -> {
                    val (base, x) = req2Real()
                    if (base <= 0.0 || base == 1.0 || x <= 0.0) throw ArithmeticException("log base domain error")
                    Complex(ln(x) / ln(base))
                }
                "exp" -> {
                    val c = req1()
                    val r = exp(c.re)
                    Complex(r * cos(c.im), r * sin(c.im))
                }
                "sqrt" -> req1().sqrtC()
                "cbrt" -> Complex(cbrt(req1Real()))
                "nroot" -> {
                    val (n, x) = req2Real()
                    if (n == 0.0) throw ArithmeticException("0th root undefined")
                    if (x < 0.0 && abs(n % 2.0) == 1.0) Complex(-(-x).pow(1.0 / n))
                    else if (x < 0.0) throw ArithmeticException("Even root of negative")
                    else Complex(x.pow(1.0 / n))
                }
                "abs" -> Complex(req1().magnitude)
                "floor" -> Complex(floor(req1Real()))
                "ceil" -> Complex(ceil(req1Real()))
                "round" -> Complex(round(req1Real()))
                "sign" -> Complex(sign(req1Real()))
                "re" -> Complex(req1().re)
                "im" -> Complex(req1().im)
                "conj" -> {
                    val c = req1()
                    Complex(c.re, -c.im)
                }
                "gcd" -> {
                    val (a, b) = req2Real()
                    Complex(gcd(abs(round(a).toLong()), abs(round(b).toLong())).toDouble())
                }
                "lcm" -> {
                    val (a, b) = req2Real()
                    val la = abs(round(a).toLong())
                    val lb = abs(round(b).toLong())
                    if (la == 0L || lb == 0L) Complex(0.0)
                    else Complex(((la / gcd(la, lb)) * lb).toDouble())
                }
                "deg" -> Complex(req1Real() * 180.0 / PI)
                "rad" -> Complex(req1Real() * PI / 180.0)
                else -> throw IllegalArgumentException("Unknown function '$fn'")
            }
        }

        private fun toRadians(angle: Double): Double = when (angleUnit) {
            AngleUnit.DEG -> angle * PI / 180.0
            AngleUnit.RAD -> angle
            AngleUnit.GRAD -> angle * PI / 200.0
        }

        private fun fromRadians(rad: Double): Double = when (angleUnit) {
            AngleUnit.DEG -> rad * 180.0 / PI
            AngleUnit.RAD -> rad
            AngleUnit.GRAD -> rad * 200.0 / PI
        }

        private fun gcd(a: Long, b: Long): Long {
            var x = a
            var y = b
            while (y != 0L) {
                val t = x % y
                x = y
                y = t
            }
            return x
        }

        private fun factorial(x: Double): Double {
            if (x < 0 || abs(x - round(x)) > 1e-9) {
                throw ArithmeticException("Factorial requires non-negative integer")
            }
            val n = round(x).toInt()
            if (n > 170) throw ArithmeticException("Overflow")
            var acc = 1.0
            for (k in 2..n) acc *= k
            return acc
        }

        private fun nPr(n: Long, r: Long): Double {
            if (n < 0 || r < 0 || r > n || n > 170) throw ArithmeticException("Invalid nPr arguments")
            var acc = 1.0
            for (k in (n - r + 1)..n) acc *= k.toDouble()
            return acc
        }

        private fun nCr(n: Long, r: Long): Double {
            if (n < 0 || r < 0 || r > n || n > 170) throw ArithmeticException("Invalid nCr arguments")
            val k = minOf(r, n - r)
            var acc = 1.0
            for (i in 1..k) {
                acc = acc * (n - k + i) / i
            }
            return round(acc)
        }
    }

    // --- Programmer Base-N Parser ---

    private class BaseNParser(private val raw: String, private val baseMode: BaseMode) {
        private var pos = 0

        private fun skipWs() {
            while (pos < raw.length && raw[pos].isWhitespace()) pos++
        }

        fun parse(): Long {
            val v = parseOr()
            skipWs()
            if (pos < raw.length) throw IllegalArgumentException("Unexpected '${raw[pos]}'")
            return v
        }

        private fun matchKeyword(kw: String): Boolean {
            skipWs()
            if (pos + kw.length <= raw.length && raw.substring(pos, pos + kw.length).equals(kw, true)) {
                val end = pos + kw.length
                if (end == raw.length || !raw[end].isLetterOrDigit()) {
                    pos = end
                    return true
                }
            }
            return false
        }

        private fun matchOp(op: String): Boolean {
            skipWs()
            if (raw.startsWith(op, pos)) {
                pos += op.length
                return true
            }
            return false
        }

        private fun parseOr(): Long {
            var left = parseXor()
            while (true) {
                when {
                    matchKeyword("NOR") -> left = (left or parseXor()).inv()
                    matchKeyword("OR") -> left = left or parseXor()
                    else -> break
                }
            }
            return left
        }

        private fun parseXor(): Long {
            var left = parseAnd()
            while (matchKeyword("XOR")) {
                left = left xor parseAnd()
            }
            return left
        }

        private fun parseAnd(): Long {
            var left = parseShift()
            while (true) {
                when {
                    matchKeyword("NAND") -> left = (left and parseShift()).inv()
                    matchKeyword("AND") -> left = left and parseShift()
                    else -> break
                }
            }
            return left
        }

        private fun parseShift(): Long {
            var left = parseAddSub()
            while (true) {
                when {
                    matchOp("<<") -> left = left shl (parseAddSub().toInt() and 63)
                    matchOp(">>") -> left = left shr (parseAddSub().toInt() and 63)
                    matchKeyword("ROL") -> {
                        val s = parseAddSub().toInt() and 63
                        left = (left shl s) or (left ushr (64 - s))
                    }
                    matchKeyword("ROR") -> {
                        val s = parseAddSub().toInt() and 63
                        left = (left ushr s) or (left shl (64 - s))
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseAddSub(): Long {
            var left = parseMulDiv()
            while (true) {
                when {
                    matchOp("+") -> left += parseMulDiv()
                    matchOp("-") || matchOp("−") -> left -= parseMulDiv()
                    else -> break
                }
            }
            return left
        }

        private fun parseMulDiv(): Long {
            var left = parseUnary()
            while (true) {
                when {
                    matchOp("*") || matchOp("×") -> left *= parseUnary()
                    matchOp("/") || matchOp("÷") -> {
                        val r = parseUnary()
                        if (r == 0L) throw ArithmeticException("Division by zero")
                        left /= r
                    }
                    matchKeyword("MOD") -> {
                        val r = parseUnary()
                        if (r == 0L) throw ArithmeticException("Modulo by zero")
                        left %= r
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): Long {
            return when {
                matchKeyword("NOT") -> parseUnary().inv()
                matchOp("-") || matchOp("−") -> -parseUnary()
                matchOp("+") -> parseUnary()
                else -> parsePrimary()
            }
        }

        private fun parsePrimary(): Long {
            skipWs()
            if (pos >= raw.length) throw IllegalArgumentException("Unexpected end")
            if (raw[pos] == '(') {
                pos++
                val v = parseOr()
                skipWs()
                if (pos >= raw.length || raw[pos] != ')') throw IllegalArgumentException("Missing ')'")
                pos++
                return v
            }
            val start = pos
            while (pos < raw.length && (raw[pos].isDigit() || raw[pos].uppercaseChar() in 'A'..'F')) {
                pos++
            }
            if (pos == start) throw IllegalArgumentException("Expected number")
            val token = raw.substring(start, pos)
            return token.toLong(baseMode.radix)
        }
    }

    // --- Equation Solvers for Tools Screen ---

    data class QuadraticSolution(
        val discriminant: Double,
        val nature: String,
        val roots: List<String>,
        val vertex: String,
    )

    fun solveQuadratic(a: Double, b: Double, c: Double): QuadraticSolution? {
        if (a == 0.0) {
            if (b == 0.0) return null
            val root = -c / b
            return QuadraticSolution(
                discriminant = 0.0,
                nature = "Linear equation (a = 0)",
                roots = listOf("x = ${formatReal(root)}"),
                vertex = "N/A"
            )
        }
        val d = b * b - 4.0 * a * c
        val vx = -b / (2.0 * a)
        val vy = a * vx * vx + b * vx + c
        val vertexStr = "(${formatReal(vx, 4)}, ${formatReal(vy, 4)})"
        return when {
            d > 1e-11 -> {
                val r1 = (-b + sqrt(d)) / (2.0 * a)
                val r2 = (-b - sqrt(d)) / (2.0 * a)
                QuadraticSolution(
                    discriminant = d,
                    nature = "Two distinct real roots (Δ > 0)",
                    roots = listOf("x₁ = ${formatReal(r1)}", "x₂ = ${formatReal(r2)}"),
                    vertex = vertexStr
                )
            }
            abs(d) <= 1e-11 -> {
                val r = -b / (2.0 * a)
                QuadraticSolution(
                    discriminant = 0.0,
                    nature = "One repeated real root (Δ = 0)",
                    roots = listOf("x = ${formatReal(r)}"),
                    vertex = vertexStr
                )
            }
            else -> {
                val real = -b / (2.0 * a)
                val imag = sqrt(-d) / (2.0 * a)
                val c1 = Complex(real, imag)
                val c2 = Complex(real, -imag)
                QuadraticSolution(
                    discriminant = d,
                    nature = "Two complex conjugate roots (Δ < 0)",
                    roots = listOf("x₁ = ${formatComplex(c1, 6)}", "x₂ = ${formatComplex(c2, 6)}"),
                    vertex = vertexStr
                )
            }
        }
    }

    fun solveLinear2x2(
        a1: Double, b1: Double, c1: Double,
        a2: Double, b2: Double, c2: Double,
    ): Pair<String, String>? {
        val det = a1 * b2 - a2 * b1
        if (abs(det) < 1e-12) return null
        val x = (c1 * b2 - c2 * b1) / det
        val y = (a1 * c2 - a2 * c1) / det
        return formatReal(x) to formatReal(y)
    }
}
