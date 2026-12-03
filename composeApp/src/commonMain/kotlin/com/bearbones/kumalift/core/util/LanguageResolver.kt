package com.bearbones.kumalift.core.util

import com.bearbones.kumalift.domain.model.AppLanguage

expect fun getSystemLanguageCode(): String

fun resolveIsEnglish(preference: AppLanguage): Boolean {
    return when (preference) {
        AppLanguage.EN -> true
        AppLanguage.ID -> false
        AppLanguage.SYSTEM -> {
            val code = getSystemLanguageCode().lowercase()
            code != "id" && code != "in"
        }
    }
}
