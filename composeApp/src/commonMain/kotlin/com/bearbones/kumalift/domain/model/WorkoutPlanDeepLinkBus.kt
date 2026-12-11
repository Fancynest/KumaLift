package com.bearbones.kumalift.domain.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object WorkoutPlanDeepLinkBus {
    private val _pendingPlanInput = MutableStateFlow<String?>(null)
    val pendingPlanInput: StateFlow<String?> = _pendingPlanInput.asStateFlow()

    fun submit(rawInput: String?) {
        val trimmed = rawInput?.trim().orEmpty()
        if (trimmed.isNotBlank() && WorkoutPlanShareCodec.decodePlanInput(trimmed) != null) {
            _pendingPlanInput.value = trimmed
        }
    }

    fun consume(): String? {
        val current = _pendingPlanInput.value
        _pendingPlanInput.value = null
        return current
    }
}

enum class WorkoutWidgetAction {
    QUICK_START,
    RESUME_ACTIVE,
    OPEN_HOME
}

object WorkoutWidgetLaunchBus {
    private val _pendingAction = MutableStateFlow<WorkoutWidgetAction?>(null)
    val pendingAction: StateFlow<WorkoutWidgetAction?> = _pendingAction.asStateFlow()

    fun submit(action: WorkoutWidgetAction?) {
        if (action != null) {
            _pendingAction.value = action
        }
    }

    fun consume(): WorkoutWidgetAction? {
        val current = _pendingAction.value
        _pendingAction.value = null
        return current
    }
}
