package com.example.calculator.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calculator.engine.MathEngine
import com.example.calculator.engine.UnitCategory
import com.example.calculator.engine.UnitConverterEngine
import com.example.calculator.engine.UnitDefinition
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCalculatorPalette
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow

private enum class ToolMode(val label: String) {
    CONVERTER("Unit Converter"),
    EQUATIONS("Equation Solver"),
    FINANCE("Tip & Finance"),
    DATE_CONSTANTS("Date & Constants")
}

@Composable
fun ToolsScreen(
    onInsertIntoCalculator: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var selectedTool by remember { mutableStateOf(ToolMode.CONVERTER) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column {
                    Text("Calculator Utilities", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Converters, equation solvers, tip/loan math & constants",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedTool == mode,
                        onClick = { selectedTool = mode },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("tool_tab_${mode.name.lowercase()}")
                    )
                }
            }

            when (selectedTool) {
                ToolMode.CONVERTER -> UnitConverterSection(onInsertIntoCalculator)
                ToolMode.EQUATIONS -> EquationSolverSection()
                ToolMode.FINANCE -> FinanceSection()
                ToolMode.DATE_CONSTANTS -> DateAndConstantsSection(onInsertIntoCalculator)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitConverterSection(onLoadInCalc: (String) -> Unit) {
    val palette = LocalCalculatorPalette.current
    var category by remember { mutableStateOf(UnitCategory.LENGTH) }
    var fromUnit by remember(category) { mutableStateOf(category.units[0]) }
    var toUnit by remember(category) { mutableStateOf(category.units.getOrElse(1) { category.units[0] }) }
    var inputText by remember { mutableStateOf("1") }

    val inputVal = inputText.toDoubleOrNull()
    val converted = inputVal?.let { UnitConverterEngine.convert(it, category, fromUnit, toUnit) }
    val convertedFormatted = converted?.let { MathEngine.formatReal(it, 6, useThousands = true) } ?: "—"

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                UnitCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = cat == category,
                        onClick = { category = cat },
                        label = { Text(cat.title) }
                    )
                }
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("Value (${fromUnit.symbol})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            UnitDropdown(
                label = "From",
                selected = fromUnit,
                options = category.units,
                onSelect = { fromUnit = it }
            )

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                IconButton(onClick = {
                    val tmp = fromUnit
                    fromUnit = toUnit
                    toUnit = tmp
                }) {
                    Icon(Icons.Outlined.SwapVert, contentDescription = "Swap units", tint = palette.accentCyan)
                }
            }

            UnitDropdown(
                label = "To",
                selected = toUnit,
                options = category.units,
                onSelect = { toUnit = it }
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.accentCyan.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Result (${toUnit.symbol})", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "$convertedFormatted ${toUnit.symbol}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.accentCyan
                        )
                    }
                    if (converted != null) {
                        FilledTonalButton(onClick = {
                            onLoadInCalc(MathEngine.formatReal(converted, 8, useThousands = false))
                        }) {
                            Icon(Icons.Outlined.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Use")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitDropdown(
    label: String,
    selected: UnitDefinition,
    options: List<UnitDefinition>,
    onSelect: (UnitDefinition) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = "${selected.name} (${selected.symbol})",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { unit ->
                DropdownMenuItem(
                    text = { Text("${unit.name} (${unit.symbol})") },
                    onClick = {
                        onSelect(unit)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun EquationSolverSection() {
    val palette = LocalCalculatorPalette.current

    // Quadratic ax^2 + bx + c = 0
    var aText by remember { mutableStateOf("1") }
    var bText by remember { mutableStateOf("-5") }
    var cText by remember { mutableStateOf("6") }

    val quadSolution = remember(aText, bText, cText) {
        val a = aText.toDoubleOrNull()
        val b = bText.toDoubleOrNull()
        val c = cText.toDoubleOrNull()
        if (a != null && b != null && c != null) MathEngine.solveQuadratic(a, b, c) else null
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Quadratic Equation: ax² + bx + c = 0", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = aText, onValueChange = { aText = it }, label = { Text("a") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bText, onValueChange = { bText = it }, label = { Text("b") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cText, onValueChange = { cText = it }, label = { Text("c") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
            }
            if (quadSolution != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accentCyan.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(quadSolution.nature, style = MaterialTheme.typography.labelMedium, color = palette.accentAmber)
                        quadSolution.roots.forEach { root ->
                            Text(
                                root,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = palette.accentCyan
                            )
                        }
                        Text(
                            "Discriminant Δ = ${MathEngine.formatReal(quadSolution.discriminant, 4)} · Vertex = ${quadSolution.vertex}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // 2x2 Linear System
    var a1 by remember { mutableStateOf("2") }
    var b1 by remember { mutableStateOf("1") }
    var c1 by remember { mutableStateOf("5") }
    var a2 by remember { mutableStateOf("1") }
    var b2 by remember { mutableStateOf("-1") }
    var c2 by remember { mutableStateOf("1") }

    val linSol = remember(a1, b1, c1, a2, b2, c2) {
        val vals = listOf(a1, b1, c1, a2, b2, c2).mapNotNull { it.toDoubleOrNull() }
        if (vals.size == 6) MathEngine.solveLinear2x2(vals[0], vals[1], vals[2], vals[3], vals[4], vals[5]) else null
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("2×2 Linear System: a₁x + b₁y = c₁, a₂x + b₂y = c₂", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = a1, onValueChange = { a1 = it }, label = { Text("a₁") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = b1, onValueChange = { b1 = it }, label = { Text("b₁") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = c1, onValueChange = { c1 = it }, label = { Text("c₁") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = a2, onValueChange = { a2 = it }, label = { Text("a₂") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = b2, onValueChange = { b2 = it }, label = { Text("b₂") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = c2, onValueChange = { c2 = it }, label = { Text("c₂") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (linSol != null) "x = ${linSol.first}   |   y = ${linSol.second}" else "No unique solution (det = 0)",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.accentCyan,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun FinanceSection() {
    val palette = LocalCalculatorPalette.current

    // Tip & Split Calculator
    var billText by remember { mutableStateOf("85.00") }
    var tipText by remember { mutableStateOf("18") }
    var splitText by remember { mutableStateOf("2") }

    val bill = billText.toDoubleOrNull() ?: 0.0
    val tipPct = tipText.toDoubleOrNull() ?: 0.0
    val split = (splitText.toIntOrNull() ?: 1).coerceAtLeast(1)
    val tipAmt = bill * (tipPct / 100.0)
    val totalBill = bill + tipAmt
    val perPerson = totalBill / split

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Tip & Bill Split", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = billText, onValueChange = { billText = it }, label = { Text("Bill ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = tipText, onValueChange = { tipText = it }, label = { Text("Tip (%)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = splitText, onValueChange = { splitText = it }, label = { Text("People") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.accentCyan.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Tip", style = MaterialTheme.typography.labelSmall)
                        Text("$${MathEngine.formatReal(tipAmt, 2)}", style = MaterialTheme.typography.titleMedium)
                    }
                    Column {
                        Text("Total", style = MaterialTheme.typography.labelSmall)
                        Text("$${MathEngine.formatReal(totalBill, 2)}", style = MaterialTheme.typography.titleMedium)
                    }
                    Column {
                        Text("Each", style = MaterialTheme.typography.labelSmall)
                        Text(
                            "$${MathEngine.formatReal(perPerson, 2)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accentCyan
                        )
                    }
                }
            }
        }
    }

    // Loan / EMI Calculator
    var principalText by remember { mutableStateOf("25000") }
    var aprText by remember { mutableStateOf("6.5") }
    var monthsText by remember { mutableStateOf("60") }

    val p = principalText.toDoubleOrNull() ?: 0.0
    val r = (aprText.toDoubleOrNull() ?: 0.0) / 100.0 / 12.0
    val n = (monthsText.toIntOrNull() ?: 1).coerceAtLeast(1)
    val monthly = if (r == 0.0) p / n else p * (r * (1 + r).pow(n)) / ((1 + r).pow(n) - 1)
    val totalPaid = monthly * n
    val totalInterest = (totalPaid - p).coerceAtLeast(0.0)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Loan & Interest Calculator", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = principalText, onValueChange = { principalText = it }, label = { Text("Amount") }, singleLine = true, modifier = Modifier.weight(1.2f))
                OutlinedTextField(value = aprText, onValueChange = { aprText = it }, label = { Text("APR %") }, singleLine = true, modifier = Modifier.weight(0.9f))
                OutlinedTextField(value = monthsText, onValueChange = { monthsText = it }, label = { Text("Months") }, singleLine = true, modifier = Modifier.weight(0.9f))
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Monthly", style = MaterialTheme.typography.labelSmall)
                        Text("$${MathEngine.formatReal(monthly, 2)}", style = MaterialTheme.typography.titleMedium, color = palette.accentCyan)
                    }
                    Column {
                        Text("Interest", style = MaterialTheme.typography.labelSmall)
                        Text("$${MathEngine.formatReal(totalInterest, 2)}", style = MaterialTheme.typography.titleMedium, color = palette.accentAmber)
                    }
                    Column {
                        Text("Total Paid", style = MaterialTheme.typography.labelSmall)
                        Text("$${MathEngine.formatReal(totalPaid, 2)}", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun DateAndConstantsSection(onInsertConstant: (String) -> Unit) {
    val palette = LocalCalculatorPalette.current
    var startDateText by remember { mutableStateOf(LocalDate.now().toString()) }
    var endDateText by remember { mutableStateOf(LocalDate.now().plusDays(30).toString()) }

    val diffResult = remember(startDateText, endDateText) {
        runCatching {
            val d1 = LocalDate.parse(startDateText.trim())
            val d2 = LocalDate.parse(endDateText.trim())
            val days = ChronoUnit.DAYS.between(d1, d2)
            val weeks = days / 7.0
            "$days days (${MathEngine.formatReal(weeks, 2)} weeks)"
        }.getOrElse { "Enter dates as YYYY-MM-DD" }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Date Difference", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = startDateText, onValueChange = { startDateText = it }, label = { Text("Start (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = endDateText, onValueChange = { endDateText = it }, label = { Text("End (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Text(diffResult, style = MaterialTheme.typography.titleMedium, color = palette.accentCyan)
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Math & Physics Constants (Tap to Insert)", style = MaterialTheme.typography.titleMedium)
            UnitConverterEngine.constants.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onInsertConstant(item.insertExpr) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                item.symbol,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = palette.accentCyan
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(item.name, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            item.valueText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
