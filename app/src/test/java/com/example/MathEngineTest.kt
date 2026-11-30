package com.example

import com.example.calculator.engine.EvalOutcome
import com.example.calculator.engine.MathEngine
import com.example.calculator.engine.UnitCategory
import com.example.calculator.engine.UnitConverterEngine
import com.example.calculator.model.AngleUnit
import com.example.calculator.model.BaseMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MathEngineTest {

    @Test
    fun `basic arithmetic and order of operations`() {
        val outcome = MathEngine.evaluate("2 + 3 × 4 − 10 ÷ 2")
        assertTrue(outcome is EvalOutcome.Numeric)
        assertEquals("9", (outcome as EvalOutcome.Numeric).formatted)
    }

    @Test
    fun `trig respects angle units`() {
        val deg = MathEngine.evaluate("sin(30)", angleUnit = AngleUnit.DEG) as EvalOutcome.Numeric
        assertEquals("0.5", deg.formatted)
        assertEquals("1/2", deg.fractionForm)

        val rad = MathEngine.evaluate("cos(π)", angleUnit = AngleUnit.RAD) as EvalOutcome.Numeric
        assertEquals("-1", rad.formatted)
    }

    @Test
    fun `complex arithmetic and square root of negative`() {
        val sqrtNeg = MathEngine.evaluate("√(-9)") as EvalOutcome.Numeric
        assertEquals("3i", sqrtNeg.formatted)

        val prod = MathEngine.evaluate("(3+4i)×(1-2i)") as EvalOutcome.Numeric
        assertEquals("11 - 2i", prod.formatted)
    }

    @Test
    fun `numerical calculus integral and derivative`() {
        val integral = MathEngine.evaluate("∫(x^2, 0, 3)") as EvalOutcome.Numeric
        assertTrue(abs(integral.value.re - 9.0) < 1e-6)

        val deriv = MathEngine.evaluate("d/dx(x^3, 2)") as EvalOutcome.Numeric
        assertTrue(abs(deriv.value.re - 12.0) < 1e-4)

        val sum = MathEngine.evaluate("∑(x, 1, 10)") as EvalOutcome.Numeric
        assertEquals("55", sum.formatted)
    }

    @Test
    fun `programmer base-n bitwise operations`() {
        val res = MathEngine.evaluateBaseN("FF AND 0F", BaseMode.HEX).getOrThrow()
        assertEquals(15L, res.first)
        assertEquals("F", res.second.hex)
        assertEquals("1111", res.second.bin)
    }

    @Test
    fun `quadratic solver finds real and complex roots`() {
        val realSol = MathEngine.solveQuadratic(1.0, -5.0, 6.0)
        assertNotNull(realSol)
        assertEquals(listOf("x₁ = 3", "x₂ = 2"), realSol!!.roots)

        val complexSol = MathEngine.solveQuadratic(1.0, 0.0, 4.0)
        assertNotNull(complexSol)
        assertEquals(listOf("x₁ = 2i", "x₂ = -2i"), complexSol!!.roots)
    }

    @Test
    fun `temperature unit conversion works accurately`() {
        val c = UnitCategory.TEMPERATURE.units.first { it.id == "c" }
        val f = UnitCategory.TEMPERATURE.units.first { it.id == "f" }
        val boilingF = UnitConverterEngine.convert(100.0, UnitCategory.TEMPERATURE, c, f)
        assertEquals(212.0, boilingF, 1e-6)
    }
}
