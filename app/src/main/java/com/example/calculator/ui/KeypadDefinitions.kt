package com.example.calculator.ui

import com.example.calculator.model.BaseMode
import com.example.calculator.model.CalculatorKey
import com.example.calculator.model.KeyType
import com.example.calculator.model.KeypadPage

object KeypadDefinitions {

    fun getRowsForPage(
        page: KeypadPage,
        isSecondFn: Boolean,
        baseMode: BaseMode,
    ): List<List<CalculatorKey>> {
        return when (page) {
            KeypadPage.BASIC -> basicRows()
            KeypadPage.SCIENTIFIC -> scientificRows(isSecondFn)
            KeypadPage.CALCULUS_ALGEBRA -> calculusAlgebraRows()
            KeypadPage.LOGIC_GREEK -> logicGreekRows()
            KeypadPage.PROGRAMMER -> programmerRows(baseMode)
        }
    }

    private fun basicRows(): List<List<CalculatorKey>> = listOf(
        listOf(
            CalculatorKey("ANS", "ANS", KeyType.CONSTANT, testTag = "key_ans"),
            CalculatorKey("x²", "²", KeyType.OPERATOR, testTag = "key_square"),
            CalculatorKey("√", "√(", KeyType.FUNCTION, testTag = "key_sqrt"),
            CalculatorKey("π", "π", KeyType.CONSTANT, testTag = "key_pi"),
            CalculatorKey("⌫", "", KeyType.ACTION_BACKSPACE, testTag = "key_backspace"),
        ),
        listOf(
            CalculatorKey("AC", "", KeyType.ACTION_CLEAR, testTag = "key_clear"),
            CalculatorKey("(", "(", KeyType.OPERATOR, testTag = "key_lparen"),
            CalculatorKey(")", ")", KeyType.OPERATOR, testTag = "key_rparen"),
            CalculatorKey("%", "%", KeyType.OPERATOR, testTag = "key_percent"),
            CalculatorKey("÷", "÷", KeyType.OPERATOR, testTag = "key_div"),
        ),
        listOf(
            CalculatorKey("7", "7", KeyType.DIGIT, testTag = "key_7"),
            CalculatorKey("8", "8", KeyType.DIGIT, testTag = "key_8"),
            CalculatorKey("9", "9", KeyType.DIGIT, testTag = "key_9"),
            CalculatorKey("×", "×", KeyType.OPERATOR, testTag = "key_mul"),
        ),
        listOf(
            CalculatorKey("4", "4", KeyType.DIGIT, testTag = "key_4"),
            CalculatorKey("5", "5", KeyType.DIGIT, testTag = "key_5"),
            CalculatorKey("6", "6", KeyType.DIGIT, testTag = "key_6"),
            CalculatorKey("−", "−", KeyType.OPERATOR, testTag = "key_sub"),
        ),
        listOf(
            CalculatorKey("1", "1", KeyType.DIGIT, testTag = "key_1"),
            CalculatorKey("2", "2", KeyType.DIGIT, testTag = "key_2"),
            CalculatorKey("3", "3", KeyType.DIGIT, testTag = "key_3"),
            CalculatorKey("+", "+", KeyType.OPERATOR, testTag = "key_add"),
        ),
        listOf(
            CalculatorKey("±", "±", KeyType.OPERATOR, testTag = "key_negate"),
            CalculatorKey("0", "0", KeyType.DIGIT, testTag = "key_0"),
            CalculatorKey(".", ".", KeyType.DIGIT, testTag = "key_dot"),
            CalculatorKey("=", "", KeyType.ACTION_EQUALS, testTag = "key_equals"),
        ),
    )

    private fun scientificRows(second: Boolean): List<List<CalculatorKey>> = listOf(
        listOf(
            CalculatorKey(
                label = if (second) "2nd*" else "2nd",
                insertText = "",
                type = KeyType.ACTION_TOGGLE,
                testTag = "key_2nd"
            ),
            CalculatorKey(
                label = if (second) "sin⁻¹" else "sin",
                insertText = if (second) "sin⁻¹(" else "sin(",
                type = KeyType.FUNCTION,
                testTag = "key_sin"
            ),
            CalculatorKey(
                label = if (second) "cos⁻¹" else "cos",
                insertText = if (second) "cos⁻¹(" else "cos(",
                type = KeyType.FUNCTION,
                testTag = "key_cos"
            ),
            CalculatorKey(
                label = if (second) "tan⁻¹" else "tan",
                insertText = if (second) "tan⁻¹(" else "tan(",
                type = KeyType.FUNCTION,
                testTag = "key_tan"
            ),
            CalculatorKey("⌫", "", KeyType.ACTION_BACKSPACE),
        ),
        listOf(
            CalculatorKey(if (second) "sinh" else "csc", if (second) "sinh(" else "csc(", KeyType.FUNCTION),
            CalculatorKey(if (second) "cosh" else "sec", if (second) "cosh(" else "sec(", KeyType.FUNCTION),
            CalculatorKey(if (second) "tanh" else "cot", if (second) "tanh(" else "cot(", KeyType.FUNCTION),
            CalculatorKey(if (second) "10ˣ" else "log", if (second) "10^(" else "log(", KeyType.FUNCTION),
            CalculatorKey(if (second) "eˣ" else "ln", if (second) "e^(" else "ln(", KeyType.FUNCTION),
        ),
        listOf(
            CalculatorKey("log₂", "log₂(", KeyType.FUNCTION),
            CalculatorKey("logₐ", "logₐ(", KeyType.FUNCTION),
            CalculatorKey("xʸ", "^", KeyType.OPERATOR),
            CalculatorKey("x³", "³", KeyType.OPERATOR),
            CalculatorKey("∛", "∛(", KeyType.FUNCTION),
        ),
        listOf(
            CalculatorKey("ⁿ√", "ⁿ√(", KeyType.FUNCTION),
            CalculatorKey("n!", "!", KeyType.OPERATOR),
            CalculatorKey("nPr", "nPr", KeyType.OPERATOR),
            CalculatorKey("nCr", "nCr", KeyType.OPERATOR),
            CalculatorKey("mod", " mod ", KeyType.OPERATOR),
        ),
        listOf(
            CalculatorKey("|x|", "abs(", KeyType.FUNCTION),
            CalculatorKey("1/x", "⁻¹", KeyType.OPERATOR),
            CalculatorKey("e", "e", KeyType.CONSTANT),
            CalculatorKey("τ", "τ", KeyType.CONSTANT),
            CalculatorKey("φ", "φ", KeyType.CONSTANT),
        ),
        listOf(
            CalculatorKey("AC", "", KeyType.ACTION_CLEAR),
            CalculatorKey("(", "(", KeyType.OPERATOR),
            CalculatorKey(",", ",", KeyType.OPERATOR),
            CalculatorKey(")", ")", KeyType.OPERATOR),
            CalculatorKey("=", "", KeyType.ACTION_EQUALS),
        ),
    )

    private fun calculusAlgebraRows(): List<List<CalculatorKey>> = listOf(
        listOf(
            CalculatorKey("x", "x", KeyType.SYMBOL),
            CalculatorKey("y", "y", KeyType.SYMBOL),
            CalculatorKey("z", "z", KeyType.SYMBOL),
            CalculatorKey("i", "i", KeyType.CONSTANT),
            CalculatorKey("∞", "∞", KeyType.CONSTANT),
            CalculatorKey("⌫", "", KeyType.ACTION_BACKSPACE),
        ),
        listOf(
            CalculatorKey("∫", "∫(", KeyType.FUNCTION, testTag = "key_integral"),
            CalculatorKey("d/dx", "d/dx(", KeyType.FUNCTION),
            CalculatorKey("∂", "∂", KeyType.SYMBOL),
            CalculatorKey("∑", "∑(", KeyType.FUNCTION, testTag = "key_sum"),
            CalculatorKey("∏", "∏(", KeyType.FUNCTION),
            CalculatorKey("lim", "lim(", KeyType.SYMBOL),
        ),
        listOf(
            CalculatorKey("Δ", "Δ", KeyType.SYMBOL),
            CalculatorKey("∇", "∇", KeyType.SYMBOL),
            CalculatorKey("→", "→", KeyType.SYMBOL),
            CalculatorKey("=", "=", KeyType.SYMBOL),
            CalculatorKey("≠", "≠", KeyType.SYMBOL),
            CalculatorKey("≈", "≈", KeyType.SYMBOL),
        ),
        listOf(
            CalculatorKey("<", "<", KeyType.SYMBOL),
            CalculatorKey(">", ">", KeyType.SYMBOL),
            CalculatorKey("≤", "≤", KeyType.SYMBOL),
            CalculatorKey("≥", "≥", KeyType.SYMBOL),
            CalculatorKey("⌊x⌋", "⌊", KeyType.FUNCTION),
            CalculatorKey("⌋", "⌋", KeyType.FUNCTION),
        ),
        listOf(
            CalculatorKey("⌈x⌉", "⌈", KeyType.FUNCTION),
            CalculatorKey("⌉", "⌉", KeyType.FUNCTION),
            CalculatorKey("gcd", "gcd(", KeyType.FUNCTION),
            CalculatorKey("lcm", "lcm(", KeyType.FUNCTION),
            CalculatorKey("∠", "∠", KeyType.OPERATOR),
            CalculatorKey("Re", "Re(", KeyType.FUNCTION),
        ),
        listOf(
            CalculatorKey("Im", "Im(", KeyType.FUNCTION),
            CalculatorKey("∈", "∈", KeyType.SYMBOL),
            CalculatorKey("⊂", "⊂", KeyType.SYMBOL),
            CalculatorKey("∪", "∪", KeyType.SYMBOL),
            CalculatorKey("∩", "∩", KeyType.SYMBOL),
            CalculatorKey("∀", "∀", KeyType.SYMBOL),
        ),
        listOf(
            CalculatorKey("AC", "", KeyType.ACTION_CLEAR),
            CalculatorKey("∉", "∉", KeyType.SYMBOL),
            CalculatorKey("∅", "∅", KeyType.SYMBOL),
            CalculatorKey("∃", "∃", KeyType.SYMBOL),
            CalculatorKey(",", ",", KeyType.OPERATOR),
            CalculatorKey("=", "", KeyType.ACTION_EQUALS),
        ),
    )

    private fun logicGreekRows(): List<List<CalculatorKey>> = listOf(
        listOf(
            CalculatorKey("∧", "∧", KeyType.SYMBOL),
            CalculatorKey("∨", "∨", KeyType.SYMBOL),
            CalculatorKey("¬", "¬", KeyType.SYMBOL),
            CalculatorKey("⊕", "⊕", KeyType.SYMBOL),
            CalculatorKey("⇒", "⇒", KeyType.SYMBOL),
            CalculatorKey("⌫", "", KeyType.ACTION_BACKSPACE),
        ),
        listOf(
            CalculatorKey("⇔", "⇔", KeyType.SYMBOL),
            CalculatorKey("⊤", "⊤", KeyType.SYMBOL),
            CalculatorKey("⊥", "⊥", KeyType.SYMBOL),
            CalculatorKey("∴", "∴", KeyType.SYMBOL),
            CalculatorKey("∵", "∵", KeyType.SYMBOL),
            CalculatorKey("∝", "∝", KeyType.SYMBOL),
        ),
        listOf(
            CalculatorKey("≡", "≡", KeyType.SYMBOL),
            CalculatorKey("≅", "≅", KeyType.SYMBOL),
            CalculatorKey("α", "α", KeyType.SYMBOL),
            CalculatorKey("β", "β", KeyType.SYMBOL),
            CalculatorKey("γ", "γ", KeyType.SYMBOL),
            CalculatorKey("δ", "δ", KeyType.SYMBOL),
        ),
        listOf(
            CalculatorKey("ε", "ε", KeyType.SYMBOL),
            CalculatorKey("θ", "θ", KeyType.SYMBOL, testTag = "key_theta"),
            CalculatorKey("λ", "λ", KeyType.SYMBOL),
            CalculatorKey("μ", "μ", KeyType.SYMBOL),
            CalculatorKey("ρ", "ρ", KeyType.SYMBOL),
            CalculatorKey("σ", "σ", KeyType.SYMBOL),
        ),
        listOf(
            CalculatorKey("ω", "ω", KeyType.SYMBOL),
            CalculatorKey("Ω", "Ω", KeyType.SYMBOL),
            CalculatorKey("Σ", "Σ", KeyType.SYMBOL),
            CalculatorKey("Π", "Π", KeyType.SYMBOL),
            CalculatorKey("Φ", "Φ", KeyType.SYMBOL),
            CalculatorKey("Ψ", "Ψ", KeyType.SYMBOL),
        ),
        listOf(
            CalculatorKey("°", "°", KeyType.OPERATOR),
            CalculatorKey("′", "′", KeyType.SYMBOL),
            CalculatorKey("″", "″", KeyType.SYMBOL),
            CalculatorKey("‰", "‰", KeyType.SYMBOL),
            CalculatorKey("±", "±", KeyType.SYMBOL),
            CalculatorKey("∓", "∓", KeyType.SYMBOL),
        ),
        listOf(
            CalculatorKey("AC", "", KeyType.ACTION_CLEAR),
            CalculatorKey("·", "·", KeyType.OPERATOR),
            CalculatorKey("‖", "|", KeyType.OPERATOR),
            CalculatorKey("⊆", "⊆", KeyType.SYMBOL),
            CalculatorKey("(", "(", KeyType.OPERATOR),
            CalculatorKey("=", "", KeyType.ACTION_EQUALS),
        ),
    )

    private fun programmerRows(baseMode: BaseMode): List<List<CalculatorKey>> {
        val r = baseMode.radix
        fun d(ch: String, minRadix: Int): CalculatorKey =
            CalculatorKey(ch, ch, KeyType.DIGIT, enabled = r >= minRadix)

        return listOf(
            listOf(
                CalculatorKey("HEX", "HEX", KeyType.ACTION_BASE_MODE, enabled = baseMode != BaseMode.HEX),
                CalculatorKey("DEC", "DEC", KeyType.ACTION_BASE_MODE, enabled = baseMode != BaseMode.DEC),
                CalculatorKey("OCT", "OCT", KeyType.ACTION_BASE_MODE, enabled = baseMode != BaseMode.OCT),
                CalculatorKey("BIN", "BIN", KeyType.ACTION_BASE_MODE, enabled = baseMode != BaseMode.BIN),
                CalculatorKey("⌫", "", KeyType.ACTION_BACKSPACE),
            ),
            listOf(
                d("A", 16), d("B", 16), d("C", 16),
                CalculatorKey("AND", " AND ", KeyType.OPERATOR),
                CalculatorKey("OR", " OR ", KeyType.OPERATOR),
            ),
            listOf(
                d("D", 16), d("E", 16), d("F", 16),
                CalculatorKey("XOR", " XOR ", KeyType.OPERATOR),
                CalculatorKey("NOT", "NOT ", KeyType.FUNCTION),
            ),
            listOf(
                d("7", 8), d("8", 10), d("9", 10),
                CalculatorKey("<<", "<<", KeyType.OPERATOR),
                CalculatorKey(">>", ">>", KeyType.OPERATOR),
            ),
            listOf(
                d("4", 8), d("5", 8), d("6", 8),
                CalculatorKey("NAND", " NAND ", KeyType.OPERATOR),
                CalculatorKey("NOR", " NOR ", KeyType.OPERATOR),
            ),
            listOf(
                d("1", 2), d("2", 8), d("3", 8),
                CalculatorKey("+", "+", KeyType.OPERATOR),
                CalculatorKey("−", "−", KeyType.OPERATOR),
            ),
            listOf(
                CalculatorKey("AC", "", KeyType.ACTION_CLEAR),
                d("0", 2),
                CalculatorKey("MOD", " MOD ", KeyType.OPERATOR),
                CalculatorKey("ROL", " ROL ", KeyType.OPERATOR),
                CalculatorKey("=", "", KeyType.ACTION_EQUALS),
            ),
        )
    }

    data class SymbolCatalogItem(
        val symbol: String,
        val insertText: String,
        val name: String,
        val category: String,
    )

    val allSymbolsCatalog: List<SymbolCatalogItem> = listOf(
        SymbolCatalogItem("+", "+", "Plus / Addition", "Basic"),
        SymbolCatalogItem("−", "−", "Minus / Subtraction", "Basic"),
        SymbolCatalogItem("×", "×", "Multiply", "Basic"),
        SymbolCatalogItem("÷", "÷", "Divide", "Basic"),
        SymbolCatalogItem("%", "%", "Percent", "Basic"),
        SymbolCatalogItem("(", "(", "Open Parenthesis", "Basic"),
        SymbolCatalogItem(")", ")", "Close Parenthesis", "Basic"),
        SymbolCatalogItem(".", ".", "Decimal Point", "Basic"),
        SymbolCatalogItem("√", "√(", "Square Root", "Scientific"),
        SymbolCatalogItem("∛", "∛(", "Cube Root", "Scientific"),
        SymbolCatalogItem("ⁿ√", "ⁿ√(", "Nth Root: nroot(n, x)", "Scientific"),
        SymbolCatalogItem("x²", "²", "Square", "Scientific"),
        SymbolCatalogItem("x³", "³", "Cube", "Scientific"),
        SymbolCatalogItem("^", "^", "Exponent / Power", "Scientific"),
        SymbolCatalogItem("!", "!", "Factorial", "Scientific"),
        SymbolCatalogItem("nPr", "nPr", "Permutation", "Scientific"),
        SymbolCatalogItem("nCr", "nCr", "Combination", "Scientific"),
        SymbolCatalogItem("mod", " mod ", "Modulo Remainder", "Scientific"),
        SymbolCatalogItem("|x|", "abs(", "Absolute Value", "Scientific"),
        SymbolCatalogItem("sin", "sin(", "Sine", "Trigonometry"),
        SymbolCatalogItem("cos", "cos(", "Cosine", "Trigonometry"),
        SymbolCatalogItem("tan", "tan(", "Tangent", "Trigonometry"),
        SymbolCatalogItem("csc", "csc(", "Cosecant", "Trigonometry"),
        SymbolCatalogItem("sec", "sec(", "Secant", "Trigonometry"),
        SymbolCatalogItem("cot", "cot(", "Cotangent", "Trigonometry"),
        SymbolCatalogItem("sin⁻¹", "sin⁻¹(", "Arcsine", "Trigonometry"),
        SymbolCatalogItem("cos⁻¹", "cos⁻¹(", "Arccosine", "Trigonometry"),
        SymbolCatalogItem("tan⁻¹", "tan⁻¹(", "Arctangent", "Trigonometry"),
        SymbolCatalogItem("sinh", "sinh(", "Hyperbolic Sine", "Trigonometry"),
        SymbolCatalogItem("cosh", "cosh(", "Hyperbolic Cosine", "Trigonometry"),
        SymbolCatalogItem("tanh", "tanh(", "Hyperbolic Tangent", "Trigonometry"),
        SymbolCatalogItem("log", "log(", "Base-10 Logarithm", "Logarithms"),
        SymbolCatalogItem("ln", "ln(", "Natural Logarithm", "Logarithms"),
        SymbolCatalogItem("log₂", "log₂(", "Base-2 Logarithm", "Logarithms"),
        SymbolCatalogItem("logₐ", "logₐ(", "Custom Base Log: logb(base, x)", "Logarithms"),
        SymbolCatalogItem("π", "π", "Pi (3.14159...)", "Constants"),
        SymbolCatalogItem("e", "e", "Euler's Number (2.71828...)", "Constants"),
        SymbolCatalogItem("τ", "τ", "Tau (2π)", "Constants"),
        SymbolCatalogItem("φ", "φ", "Golden Ratio (1.61803...)", "Constants"),
        SymbolCatalogItem("i", "i", "Imaginary Unit", "Constants"),
        SymbolCatalogItem("∞", "∞", "Infinity", "Constants"),
        SymbolCatalogItem("∫", "∫(", "Definite Integral: ∫(expr, a, b)", "Calculus"),
        SymbolCatalogItem("d/dx", "d/dx(", "Derivative: d/dx(expr, x0)", "Calculus"),
        SymbolCatalogItem("∂", "∂", "Partial Derivative", "Calculus"),
        SymbolCatalogItem("∑", "∑(", "Summation: ∑(expr, a, b)", "Calculus"),
        SymbolCatalogItem("∏", "∏(", "Product Series: ∏(expr, a, b)", "Calculus"),
        SymbolCatalogItem("lim", "lim(", "Limit", "Calculus"),
        SymbolCatalogItem("Δ", "Δ", "Delta / Change", "Calculus"),
        SymbolCatalogItem("∇", "∇", "Nabla / Gradient", "Calculus"),
        SymbolCatalogItem("→", "→", "Approaches / Maps To", "Calculus"),
        SymbolCatalogItem("⌊", "⌊", "Floor Open", "Number Theory"),
        SymbolCatalogItem("⌋", "⌋", "Floor Close", "Number Theory"),
        SymbolCatalogItem("⌈", "⌈", "Ceiling Open", "Number Theory"),
        SymbolCatalogItem("⌉", "⌉", "Ceiling Close", "Number Theory"),
        SymbolCatalogItem("gcd", "gcd(", "Greatest Common Divisor", "Number Theory"),
        SymbolCatalogItem("lcm", "lcm(", "Least Common Multiple", "Number Theory"),
        SymbolCatalogItem("=", "=", "Equals", "Relations"),
        SymbolCatalogItem("≠", "≠", "Not Equal", "Relations"),
        SymbolCatalogItem("<", "<", "Less Than", "Relations"),
        SymbolCatalogItem(">", ">", "Greater Than", "Relations"),
        SymbolCatalogItem("≤", "≤", "Less Than or Equal", "Relations"),
        SymbolCatalogItem("≥", "≥", "Greater Than or Equal", "Relations"),
        SymbolCatalogItem("≈", "≈", "Approximately Equal", "Relations"),
        SymbolCatalogItem("∝", "∝", "Proportional To", "Relations"),
        SymbolCatalogItem("≡", "≡", "Identical / Congruent", "Relations"),
        SymbolCatalogItem("≅", "≅", "Congruent", "Relations"),
        SymbolCatalogItem("∈", "∈", "Element Of", "Sets & Logic"),
        SymbolCatalogItem("∉", "∉", "Not Element Of", "Sets & Logic"),
        SymbolCatalogItem("⊂", "⊂", "Proper Subset", "Sets & Logic"),
        SymbolCatalogItem("⊆", "⊆", "Subset or Equal", "Sets & Logic"),
        SymbolCatalogItem("∪", "∪", "Union", "Sets & Logic"),
        SymbolCatalogItem("∩", "∩", "Intersection", "Sets & Logic"),
        SymbolCatalogItem("∅", "∅", "Empty Set", "Sets & Logic"),
        SymbolCatalogItem("∀", "∀", "For All", "Sets & Logic"),
        SymbolCatalogItem("∃", "∃", "There Exists", "Sets & Logic"),
        SymbolCatalogItem("∧", "∧", "Logical AND", "Logic"),
        SymbolCatalogItem("∨", "∨", "Logical OR", "Logic"),
        SymbolCatalogItem("¬", "¬", "Logical NOT", "Logic"),
        SymbolCatalogItem("⊕", "⊕", "Logical XOR", "Logic"),
        SymbolCatalogItem("⇒", "⇒", "Implies", "Logic"),
        SymbolCatalogItem("⇔", "⇔", "If and Only If", "Logic"),
        SymbolCatalogItem("⊤", "⊤", "Tautology / True", "Logic"),
        SymbolCatalogItem("⊥", "⊥", "Contradiction / Perpendicular", "Logic"),
        SymbolCatalogItem("∴", "∴", "Therefore", "Logic"),
        SymbolCatalogItem("∵", "∵", "Because", "Logic"),
        SymbolCatalogItem("α", "α", "Alpha", "Greek"),
        SymbolCatalogItem("β", "β", "Beta", "Greek"),
        SymbolCatalogItem("γ", "γ", "Gamma", "Greek"),
        SymbolCatalogItem("δ", "δ", "Delta", "Greek"),
        SymbolCatalogItem("ε", "ε", "Epsilon", "Greek"),
        SymbolCatalogItem("θ", "θ", "Theta", "Greek"),
        SymbolCatalogItem("λ", "λ", "Lambda", "Greek"),
        SymbolCatalogItem("μ", "μ", "Mu", "Greek"),
        SymbolCatalogItem("ρ", "ρ", "Rho", "Greek"),
        SymbolCatalogItem("σ", "σ", "Sigma", "Greek"),
        SymbolCatalogItem("ω", "ω", "Omega (lowercase)", "Greek"),
        SymbolCatalogItem("Ω", "Ω", "Omega (uppercase)", "Greek"),
        SymbolCatalogItem("Σ", "Σ", "Sigma (uppercase)", "Greek"),
        SymbolCatalogItem("Π", "Π", "Pi (uppercase)", "Greek"),
        SymbolCatalogItem("Φ", "Φ", "Phi (uppercase)", "Greek"),
        SymbolCatalogItem("Ψ", "Ψ", "Psi (uppercase)", "Greek"),
        SymbolCatalogItem("°", "°", "Degree", "Units & Misc"),
        SymbolCatalogItem("′", "′", "Arcminute / Prime", "Units & Misc"),
        SymbolCatalogItem("″", "″", "Arcsecond / Double Prime", "Units & Misc"),
        SymbolCatalogItem("‰", "‰", "Per Mille", "Units & Misc"),
        SymbolCatalogItem("±", "±", "Plus-Minus", "Units & Misc"),
        SymbolCatalogItem("∓", "∓", "Minus-Plus", "Units & Misc"),
        SymbolCatalogItem("∠", "∠", "Polar Angle", "Units & Misc"),
    )
}
