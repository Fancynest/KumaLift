package com.bearbones.kumalift.data.local

import com.bearbones.kumalift.core.logging.KumaLogger
import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.IdStrings
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.ExerciseLoggingType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ExercisesIdPayload(
    val source: String = "machine-translated",
    val exercises: Map<String, List<String>> = emptyMap()
)

object ExerciseDataset {
    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    val allExercises: List<Exercise> by lazy {
        try {
            val json = readExercisesJson().trim().removePrefix("\uFEFF")
            jsonParser.decodeFromString<List<Exercise>>(json)
        } catch (e: Throwable) {
            KumaLogger.e("ExerciseDataset", "Failed loading exercises.json: ${e.message}", e)
            emptyList()
        }
    }

    val allExerciseIds: Set<String> by lazy {
        allExercises.map { it.id }.toSet()
    }

    private val indonesianInstructions: Map<String, List<String>> by lazy {
        try {
            val json = readExercisesIdJson().trim().removePrefix("\uFEFF")
            if (json.isBlank() || json == "{}") emptyMap()
            else {
                val payload = jsonParser.decodeFromString<ExercisesIdPayload>(json)
                payload.exercises
            }
        } catch (e: Throwable) {
            KumaLogger.e("ExerciseDataset", "Failed loading exercises_id.json: ${e.message}", e)
            emptyMap()
        }
    }

    fun getIndonesianSteps(id: String): List<String>? = indonesianInstructions[id]

    fun getLocalizedSteps(id: String, s: AppStrings): List<String>? {
        if (s is IdStrings) {
            val idSteps = getIndonesianSteps(id)
            if (!idSteps.isNullOrEmpty()) return idSteps
        }
        return null
    }

    /**
     * Explicit per-exercise logging type overrides keyed by dataset exercise ID.
     * Absence defaults to [ExerciseLoggingType.REPS].
     */
    val loggingTypeOverrides: Map<String, ExerciseLoggingType> by lazy {
        parseLoggingTypeOverrides(readExerciseLoggingTypeOverridesJson())
    }

    fun parseLoggingTypeOverrides(rawJson: String): Map<String, ExerciseLoggingType> {
        val cleaned = rawJson.trim().removePrefix("\uFEFF")
        if (cleaned.isBlank() || cleaned == "{}") return emptyMap()
        return try {
            jsonParser.decodeFromString<Map<String, String>>(cleaned)
                .mapNotNull { (id, value) ->
                    val type = runCatching { ExerciseLoggingType.valueOf(value.trim().uppercase()) }.getOrNull()
                    if (id.isNotBlank() && type != null) id to type else null
                }
                .toMap()
        } catch (e: Throwable) {
            println("ERROR loading exercise_logging_type_overrides.json: ${e.message}")
            emptyMap()
        }
    }

    fun getLoggingTypeOverride(id: String): ExerciseLoggingType =
        loggingTypeOverrides[id] ?: ExerciseLoggingType.REPS

    val indonesianInstructionsPayload: ExercisesIdPayload? by lazy {
        try {
            val json = readExercisesIdJson().trim().removePrefix("\uFEFF")
            if (json.isBlank() || json == "{}") null
            else jsonParser.decodeFromString<ExercisesIdPayload>(json)
        } catch (e: Throwable) {
            null
        }
    }
}
