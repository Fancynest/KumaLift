package com.bearbones.kumalift.data.local

private fun readClasspathResource(name: String): String? {
    val stream = Thread.currentThread().contextClassLoader?.getResourceAsStream(name)
        ?: ExerciseDataset::class.java.classLoader?.getResourceAsStream(name)
        ?: ExerciseDataset::class.java.getResourceAsStream("/$name")
        ?: return null
    return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
}

actual fun readExercisesJson(): String =
    readClasspathResource("exercises.json")
        ?: throw IllegalStateException("exercises.json resource not found in classpath")

actual fun readExercisesIdJson(): String =
    readClasspathResource("exercises_id.json") ?: "{}"

actual fun readExerciseLoggingTypeOverridesJson(): String =
    readClasspathResource("exercise_logging_type_overrides.json") ?: "{}"
