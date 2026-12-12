package com.bearbones.kumalift.data.local

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSBundle
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile

@OptIn(ExperimentalForeignApi::class)
private fun readBundleJson(name: String, fallback: String): String {
    val path = NSBundle.mainBundle.pathForResource(name, "json") ?: return fallback
    return NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, null) as? String ?: fallback
}

actual fun readExercisesJson(): String = readBundleJson("exercises", "[]")

actual fun readExercisesIdJson(): String = readBundleJson("exercises_id", "{}")

actual fun readExerciseLoggingTypeOverridesJson(): String =
    readBundleJson("exercise_logging_type_overrides", "{}")
