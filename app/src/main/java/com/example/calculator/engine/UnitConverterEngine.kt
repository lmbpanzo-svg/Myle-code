package com.example.calculator.engine

data class UnitDefinition(
    val id: String,
    val name: String,
    val symbol: String,
    val toBaseFactor: Double = 1.0,
)

enum class UnitCategory(val title: String, val units: List<UnitDefinition>) {
    LENGTH(
        "Length",
        listOf(
            UnitDefinition("m", "Meter", "m", 1.0),
            UnitDefinition("km", "Kilometer", "km", 1000.0),
            UnitDefinition("cm", "Centimeter", "cm", 0.01),
            UnitDefinition("mm", "Millimeter", "mm", 0.001),
            UnitDefinition("mi", "Mile", "mi", 1609.344),
            UnitDefinition("yd", "Yard", "yd", 0.9144),
            UnitDefinition("ft", "Foot", "ft", 0.3048),
            UnitDefinition("in", "Inch", "in", 0.0254),
            UnitDefinition("nmi", "Nautical Mile", "nmi", 1852.0),
        )
    ),
    MASS(
        "Mass & Weight",
        listOf(
            UnitDefinition("kg", "Kilogram", "kg", 1.0),
            UnitDefinition("g", "Gram", "g", 0.001),
            UnitDefinition("mg", "Milligram", "mg", 1e-6),
            UnitDefinition("lb", "Pound", "lb", 0.45359237),
            UnitDefinition("oz", "Ounce", "oz", 0.028349523125),
            UnitDefinition("t", "Metric Ton", "t", 1000.0),
        )
    ),
    TEMPERATURE(
        "Temperature",
        listOf(
            UnitDefinition("c", "Celsius", "°C"),
            UnitDefinition("f", "Fahrenheit", "°F"),
            UnitDefinition("k", "Kelvin", "K"),
        )
    ),
    AREA(
        "Area",
        listOf(
            UnitDefinition("m2", "Square Meter", "m²", 1.0),
            UnitDefinition("km2", "Square Kilometer", "km²", 1_000_000.0),
            UnitDefinition("cm2", "Square Centimeter", "cm²", 0.0001),
            UnitDefinition("ha", "Hectare", "ha", 10_000.0),
            UnitDefinition("acre", "Acre", "ac", 4046.8564224),
            UnitDefinition("ft2", "Square Foot", "ft²", 0.09290304),
            UnitDefinition("in2", "Square Inch", "in²", 0.00064516),
        )
    ),
    VOLUME(
        "Volume",
        listOf(
            UnitDefinition("l", "Liter", "L", 1.0),
            UnitDefinition("ml", "Milliliter", "mL", 0.001),
            UnitDefinition("m3", "Cubic Meter", "m³", 1000.0),
            UnitDefinition("gal", "US Gallon", "gal", 3.785411784),
            UnitDefinition("qt", "US Quart", "qt", 0.946352946),
            UnitDefinition("cup", "US Cup", "cup", 0.2365882365),
            UnitDefinition("floz", "Fluid Ounce", "fl oz", 0.0295735295625),
        )
    ),
    SPEED(
        "Speed",
        listOf(
            UnitDefinition("mps", "Meters/sec", "m/s", 1.0),
            UnitDefinition("kph", "Kilometers/hr", "km/h", 1.0 / 3.6),
            UnitDefinition("mph", "Miles/hr", "mph", 0.44704),
            UnitDefinition("kn", "Knot", "kn", 0.5144444444),
        )
    ),
    TIME(
        "Time",
        listOf(
            UnitDefinition("s", "Second", "s", 1.0),
            UnitDefinition("ms", "Millisecond", "ms", 0.001),
            UnitDefinition("min", "Minute", "min", 60.0),
            UnitDefinition("h", "Hour", "h", 3600.0),
            UnitDefinition("d", "Day", "d", 86400.0),
            UnitDefinition("wk", "Week", "wk", 604800.0),
            UnitDefinition("yr", "Year (365d)", "yr", 31536000.0),
        )
    ),
    DATA(
        "Data Storage",
        listOf(
            UnitDefinition("b", "Byte", "B", 1.0),
            UnitDefinition("kb", "Kilobyte (1024)", "KB", 1024.0),
            UnitDefinition("mb", "Megabyte", "MB", 1024.0 * 1024.0),
            UnitDefinition("gb", "Gigabyte", "GB", 1024.0 * 1024.0 * 1024.0),
            UnitDefinition("tb", "Terabyte", "TB", 1024.0 * 1024.0 * 1024.0 * 1024.0),
            UnitDefinition("bit", "Bit", "bit", 0.125),
        )
    ),
    ENERGY(
        "Energy",
        listOf(
            UnitDefinition("j", "Joule", "J", 1.0),
            UnitDefinition("kj", "Kilojoule", "kJ", 1000.0),
            UnitDefinition("cal", "Calorie", "cal", 4.184),
            UnitDefinition("kcal", "Kilocalorie", "kcal", 4184.0),
            UnitDefinition("wh", "Watt-hour", "Wh", 3600.0),
            UnitDefinition("kwh", "Kilowatt-hour", "kWh", 3_600_000.0),
        )
    ),
    PRESSURE(
        "Pressure",
        listOf(
            UnitDefinition("pa", "Pascal", "Pa", 1.0),
            UnitDefinition("kpa", "Kilopascal", "kPa", 1000.0),
            UnitDefinition("bar", "Bar", "bar", 100_000.0),
            UnitDefinition("atm", "Atmosphere", "atm", 101_325.0),
            UnitDefinition("psi", "PSI", "psi", 6894.757293168),
        )
    ),
    ANGLE(
        "Angle",
        listOf(
            UnitDefinition("deg", "Degree", "°", 1.0),
            UnitDefinition("rad", "Radian", "rad", 180.0 / Math.PI),
            UnitDefinition("grad", "Gradian", "grad", 0.9),
            UnitDefinition("turn", "Revolution", "rev", 360.0),
        )
    ),
}

data class MathConstantItem(
    val symbol: String,
    val name: String,
    val valueText: String,
    val insertExpr: String,
)

object UnitConverterEngine {

    fun convert(value: Double, category: UnitCategory, from: UnitDefinition, to: UnitDefinition): Double {
        if (category == UnitCategory.TEMPERATURE) {
            val celsius = when (from.id) {
                "c" -> value
                "f" -> (value - 32.0) * 5.0 / 9.0
                "k" -> value - 273.15
                else -> value
            }
            return when (to.id) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                "k" -> celsius + 273.15
                else -> celsius
            }
        }
        val baseValue = value * from.toBaseFactor
        return baseValue / to.toBaseFactor
    }

    val constants: List<MathConstantItem> = listOf(
        MathConstantItem("π", "Pi (Circle Ratio)", "3.14159265359", "π"),
        MathConstantItem("e", "Euler's Number", "2.71828182846", "e"),
        MathConstantItem("τ", "Tau (2π)", "6.28318530718", "τ"),
        MathConstantItem("φ", "Golden Ratio", "1.61803398875", "φ"),
        MathConstantItem("c", "Speed of Light (m/s)", "299792458", "299792458"),
        MathConstantItem("G", "Gravitational Constant", "6.67430E-11", "6.67430E-11"),
        MathConstantItem("h", "Planck Constant (J·s)", "6.62607015E-34", "6.62607015E-34"),
        MathConstantItem("Nₐ", "Avogadro Constant", "6.02214076E23", "6.02214076E23"),
        MathConstantItem("R", "Ideal Gas Constant", "8.314462618", "8.314462618"),
        MathConstantItem("g", "Standard Gravity (m/s²)", "9.80665", "9.80665"),
    )
}
