package com.example.calculator.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.calculator.model.AngleUnit
import com.example.calculator.model.CalculatorSettings
import com.example.calculator.model.HistoryEntry
import com.example.calculator.model.PhotoSolveResult
import com.example.calculator.model.ThemePreference
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "CalculatorRepository"

private val Context.calculatorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cool_calculator_prefs"
)

class CalculatorRepository(private val context: Context) {

    private object Keys {
        val ANGLE_UNIT = stringPreferencesKey("angle_unit")
        val THEME_PREF = stringPreferencesKey("theme_preference")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val DECIMAL_PRECISION = intPreferencesKey("decimal_precision")
        val USE_THOUSANDS = booleanPreferencesKey("use_thousands")
        val SCIENTIFIC_NOTATION = booleanPreferencesKey("scientific_notation")
        val HISTORY_JSON = stringPreferencesKey("history_json")
        val MEMORY_VALUE = stringPreferencesKey("memory_value")
        val HAS_MEMORY = booleanPreferencesKey("has_memory")
    }

    val settingsFlow: Flow<CalculatorSettings> = context.calculatorDataStore.data.map { prefs ->
        CalculatorSettings(
            angleUnit = prefs[Keys.ANGLE_UNIT]?.let { name ->
                AngleUnit.entries.firstOrNull { it.name == name }
            } ?: AngleUnit.DEG,
            themePreference = prefs[Keys.THEME_PREF]?.let { name ->
                ThemePreference.entries.firstOrNull { it.name == name }
            } ?: ThemePreference.DARK,
            hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            decimalPrecision = prefs[Keys.DECIMAL_PRECISION] ?: 8,
            useThousandsSeparator = prefs[Keys.USE_THOUSANDS] ?: true,
            scientificNotation = prefs[Keys.SCIENTIFIC_NOTATION] ?: false,
        )
    }

    val historyFlow: Flow<List<HistoryEntry>> = context.calculatorDataStore.data.map { prefs ->
        val raw = prefs[Keys.HISTORY_JSON] ?: return@map emptyList()
        parseHistoryJson(raw)
    }

    val memoryFlow: Flow<Pair<Boolean, Double>> = context.calculatorDataStore.data.map { prefs ->
        val hasMem = prefs[Keys.HAS_MEMORY] ?: false
        val value = prefs[Keys.MEMORY_VALUE]?.toDoubleOrNull() ?: 0.0
        hasMem to value
    }

    suspend fun updateSettings(settings: CalculatorSettings) {
        context.calculatorDataStore.edit { prefs ->
            prefs[Keys.ANGLE_UNIT] = settings.angleUnit.name
            prefs[Keys.THEME_PREF] = settings.themePreference.name
            prefs[Keys.HAPTIC_ENABLED] = settings.hapticEnabled
            prefs[Keys.DECIMAL_PRECISION] = settings.decimalPrecision
            prefs[Keys.USE_THOUSANDS] = settings.useThousandsSeparator
            prefs[Keys.SCIENTIFIC_NOTATION] = settings.scientificNotation
        }
    }

    suspend fun saveHistory(entries: List<HistoryEntry>) {
        val limited = entries.take(100)
        val arr = JSONArray()
        limited.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("expression", entry.expression)
                    put("result", entry.result)
                    put("angleUnit", entry.angleUnit.name)
                    put("timestampMillis", entry.timestampMillis)
                }
            )
        }
        context.calculatorDataStore.edit { prefs ->
            prefs[Keys.HISTORY_JSON] = arr.toString()
        }
    }

    suspend fun saveMemory(hasMemory: Boolean, value: Double) {
        context.calculatorDataStore.edit { prefs ->
            prefs[Keys.HAS_MEMORY] = hasMemory
            prefs[Keys.MEMORY_VALUE] = value.toString()
        }
    }

    private fun parseHistoryJson(raw: String): List<HistoryEntry> {
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val angle = AngleUnit.entries.firstOrNull {
                        it.name == obj.optString("angleUnit")
                    } ?: AngleUnit.DEG
                    add(
                        HistoryEntry(
                            id = obj.optString("id"),
                            expression = obj.optString("expression"),
                            result = obj.optString("result"),
                            angleUnit = angle,
                            timestampMillis = obj.optLong("timestampMillis"),
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse history", e)
            emptyList()
        }
    }

    // --- Firebase AI Logic: Photo Math Solver & Symbolic Expression Solver ---

    private val mathSchema = Schema.obj(
        properties = mapOf(
            "problemDetected" to Schema.string(
                description = "Clean mathematical transcription of the problem found in the image or prompt"
            ),
            "category" to Schema.string(
                description = "Math subject category such as Arithmetic, Algebra, Calculus, Geometry, Trigonometry, Logic, or Word Problem"
            ),
            "finalAnswer" to Schema.string(
                description = "The concise, clear final answer"
            ),
            "calculatorExpression" to Schema.string(
                description = "Optional clean numeric/scientific expression evaluatable in a scientific calculator (or empty string if non-numeric)",
                nullable = true
            ),
            "steps" to Schema.array(
                items = Schema.string(),
                description = "Clear step-by-step solution steps"
            ),
        ),
        optionalProperties = listOf("calculatorExpression")
    )

    private val mathModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mathSchema
            }
        )
    }

    private fun ensureFirebaseInitialized() {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        if (FirebaseApp.getApps(context).isEmpty()) {
            throw IllegalStateException(
                "Firebase is not configured in this APK (app/google-services.json was missing when built). " +
                    "Build the APK from AI Studio or include app/google-services.json in your GitHub build."
            )
        }
    }

    suspend fun solveMathFromImage(
        bitmap: Bitmap,
        userHint: String,
        angleUnit: AngleUnit,
    ): PhotoSolveResult {
        ensureFirebaseInitialized()
        val scaled = scaleBitmapForAi(bitmap, maxDim = 1600)
        val prompt = buildString {
            append("You are an expert mathematics tutor and solver. ")
            append("Read the math problem(s) in this image carefully (handwritten or printed, including equations, integrals, geometry diagrams, fractions, or word problems). ")
            append("Solve it accurately with clear, concise step-by-step working. ")
            append("Current calculator angle mode is ${angleUnit.label}. ")
            if (userHint.isNotBlank()) {
                append("User note: $userHint. ")
            }
            append("If the final answer can be expressed as a clean calculator expression (using +, -, *, /, ^, sqrt(), sin(), cos(), tan(), log(), ln(), pi), provide it in calculatorExpression; otherwise leave calculatorExpression empty.")
        }

        val response = try {
            withTimeout(60_000L) {
                mathModel.generateContent(
                    content {
                        image(scaled)
                        text(prompt)
                    }
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Photo math solver timed out", e)
            throw IllegalStateException("Solving timed out after 60 seconds. Please try again.")
        } catch (e: CancellationException) {
            throw e
        }

        val jsonStr = response.text
        if (jsonStr.isNullOrBlank()) {
            throw IllegalStateException("Model returned an empty response.")
        }
        return parsePhotoSolveResult(jsonStr)
    }

    suspend fun solveSymbolicExpression(
        expression: String,
        angleUnit: AngleUnit,
    ): PhotoSolveResult {
        ensureFirebaseInitialized()
        val prompt = buildString {
            append("Solve, simplify, or evaluate the following mathematical or logic expression step-by-step: ")
            append(expression)
            append(". Angle mode is ${angleUnit.label}. ")
            append("If it is an equation, solve for the variable(s). If it is calculus, compute the symbolic and/or numeric result. ")
            append("If it is logic or set theory, evaluate or simplify clearly.")
        }

        val response = try {
            withTimeout(60_000L) {
                mathModel.generateContent(prompt)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Symbolic math solver timed out", e)
            throw IllegalStateException("Solving timed out after 60 seconds. Please try again.")
        } catch (e: CancellationException) {
            throw e
        }

        val jsonStr = response.text
        if (jsonStr.isNullOrBlank()) {
            throw IllegalStateException("Model returned an empty response.")
        }
        return parsePhotoSolveResult(jsonStr)
    }

    private fun parsePhotoSolveResult(jsonString: String): PhotoSolveResult {
        val json = JSONObject(jsonString)
        val problemDetected = json.optString("problemDetected", "Math Problem")
        val category = json.optString("category", "Mathematics")
        val finalAnswer = json.optString("finalAnswer", "")
        val calcExpr = json.optString("calculatorExpression", "").takeIf { it.isNotBlank() && it != "null" }
        val stepsArray = json.optJSONArray("steps") ?: JSONArray()
        val steps = (0 until stepsArray.length()).map { idx -> stepsArray.optString(idx) }
            .filter { it.isNotBlank() }
        return PhotoSolveResult(
            problemDetected = problemDetected,
            category = category,
            finalAnswer = finalAnswer,
            calculatorExpression = calcExpr,
            steps = steps,
        )
    }

    private fun scaleBitmapForAi(source: Bitmap, maxDim: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxDim && h <= maxDim) return source
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, newW, newH, true)
    }
}
