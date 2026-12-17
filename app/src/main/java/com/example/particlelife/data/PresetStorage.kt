package com.example.particlelife.data

import android.content.Context
import com.example.particlelife.model.BoundaryMode
import com.example.particlelife.model.MatrixPreset
import com.example.particlelife.model.SpawnPattern
import org.json.JSONArray
import org.json.JSONObject

class PresetStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadCustomPresets(): List<MatrixPreset> {
        val raw = prefs.getString(KEY_CUSTOM_PRESETS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    parsePreset(arr.getJSONObject(i))?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomPresets(presets: List<MatrixPreset>) {
        val arr = JSONArray()
        presets.forEach { preset ->
            arr.put(serializePreset(preset))
        }
        prefs.edit().putString(KEY_CUSTOM_PRESETS, arr.toString()).apply()
    }

    fun loadRemovedBuiltInIds(): Set<String> {
        val raw = prefs.getString(KEY_REMOVED_BUILTIN_IDS, null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    add(arr.getString(i))
                }
            }
        }.getOrDefault(emptySet())
    }

    fun saveRemovedBuiltInIds(ids: Set<String>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs.edit().putString(KEY_REMOVED_BUILTIN_IDS, arr.toString()).apply()
    }

    private fun serializePreset(p: MatrixPreset): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("subtitle", p.subtitle)
        put("tag", p.tag)
        put("speciesCount", p.speciesCount)
        put("particleCount", p.particleCount)
        put("rMax", p.rMax.toDouble())
        put("rMin", p.rMin.toDouble())
        put("beta", p.beta.toDouble())
        put("forceFactor", p.forceFactor.toDouble())
        put("frictionHalfLife", p.frictionHalfLife.toDouble())
        put("spawnPattern", p.spawnPattern.name)
        put("boundaryMode", p.boundaryMode.name)
        put("symmetric", p.symmetric)
        put("worldScale", p.worldScale.toDouble())
        put("matrix", JSONArray().apply { p.matrix.forEach { put(it.toDouble()) } })
        p.maxRadiusMatrix?.let { list ->
            put("maxRadiusMatrix", JSONArray().apply { list.forEach { put(it.toDouble()) } })
        }
        p.minRadiusMatrix?.let { list ->
            put("minRadiusMatrix", JSONArray().apply { list.forEach { put(it.toDouble()) } })
        }
        p.speciesColorArgbs?.let { list ->
            put("speciesColorArgbs", JSONArray().apply { list.forEach { put(it) } })
        }
    }

    private fun parsePreset(obj: JSONObject): MatrixPreset? {
        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return null
        val name = obj.optString("name").takeIf { it.isNotBlank() } ?: "Custom Preset"
        val speciesCount = obj.optInt("speciesCount", 6).coerceIn(1, 8)
        val rMax = obj.optDouble("rMax", 115.0).toFloat()
        val beta = obj.optDouble("beta", 0.30).toFloat()
        val rMin = obj.optDouble("rMin", (rMax * beta).toDouble()).toFloat()

        return MatrixPreset(
            id = id,
            name = name,
            subtitle = obj.optString("subtitle", "Custom saved simulation rules"),
            tag = obj.optString("tag", "Custom"),
            speciesCount = speciesCount,
            particleCount = obj.optInt("particleCount", 900),
            rMax = rMax,
            rMin = rMin,
            beta = beta,
            forceFactor = obj.optDouble("forceFactor", 12.0).toFloat(),
            frictionHalfLife = obj.optDouble("frictionHalfLife", 0.045).toFloat(),
            spawnPattern = runCatching {
                SpawnPattern.valueOf(obj.optString("spawnPattern", "UNIFORM"))
            }.getOrDefault(SpawnPattern.UNIFORM),
            boundaryMode = runCatching {
                BoundaryMode.valueOf(obj.optString("boundaryMode", "WRAP"))
            }.getOrDefault(BoundaryMode.WRAP),
            symmetric = obj.optBoolean("symmetric", false),
            matrix = parseFloatList(obj.optJSONArray("matrix")),
            maxRadiusMatrix = obj.optJSONArray("maxRadiusMatrix")?.let(::parseFloatList),
            minRadiusMatrix = obj.optJSONArray("minRadiusMatrix")?.let(::parseFloatList),
            worldScale = obj.optDouble("worldScale", 1.0).toFloat().coerceIn(0.5f, 3.0f),
            speciesColorArgbs = obj.optJSONArray("speciesColorArgbs")?.let(::parseIntList),
            isCustom = true,
        )
    }

    private fun parseFloatList(arr: JSONArray?): List<Float> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) add(arr.optDouble(i, 0.0).toFloat())
        }
    }

    private fun parseIntList(arr: JSONArray): List<Int> = buildList(arr.length()) {
        for (i in 0 until arr.length()) add(arr.optInt(i))
    }

    private companion object {
        const val PREFS_NAME = "particle_life_presets"
        const val KEY_CUSTOM_PRESETS = "custom_presets_json"
        const val KEY_REMOVED_BUILTIN_IDS = "removed_builtin_ids_json"
    }
}
