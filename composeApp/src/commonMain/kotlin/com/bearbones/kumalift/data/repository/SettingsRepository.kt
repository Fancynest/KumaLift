package com.bearbones.kumalift.data.repository

import com.bearbones.kumalift.domain.model.AppearanceSettings
import com.bearbones.kumalift.domain.model.CalculationSettings
import com.bearbones.kumalift.domain.model.DataBackupSettings
import com.bearbones.kumalift.domain.model.EquipmentSettings
import com.bearbones.kumalift.domain.model.HealthSettings
import com.bearbones.kumalift.domain.model.SmartwatchSettings
import com.bearbones.kumalift.domain.model.LoggingSettings
import com.bearbones.kumalift.domain.model.NotificationSettings
import com.bearbones.kumalift.domain.model.ProfileSettings
import com.bearbones.kumalift.domain.model.SecuritySettings
import com.bearbones.kumalift.domain.model.UnitSettings
import com.bearbones.kumalift.domain.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SettingsRepository(
    initialSettings: UserSettings = UserSettings(),
    private val onSave: ((UserSettings) -> Unit)? = null
) {
    private val _settings = MutableStateFlow(initialSettings)
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    fun update(transform: (UserSettings) -> UserSettings) {
        _settings.update { current ->
            transform(current)
        }
        onSave?.invoke(_settings.value)
    }

    fun updateProfile(transform: (ProfileSettings) -> ProfileSettings) {
        update { it.copy(profile = transform(it.profile)) }
    }

    fun save(settings: UserSettings) {
        update { settings }
    }

    fun reload(settings: UserSettings) {
        _settings.value = settings
    }

    fun resetAll() {
        update { UserSettings() }
    }

    fun resetProfile() {
        update { it.copy(profile = ProfileSettings()) }
    }

    fun setExerciseImplementCount(exerciseId: String, implementCount: Int) {
        val normalized = implementCount.coerceIn(1, 2)
        update { current ->
            current.copy(
                logging = current.logging.copy(
                    implementCountOverrides = current.logging.implementCountOverrides + (exerciseId to normalized)
                )
            )
        }
    }
}
