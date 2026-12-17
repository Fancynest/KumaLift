package com.bearbones.kumalift.domain.ai

import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.core.localization.label
import com.bearbones.kumalift.core.util.IdGenerator
import com.bearbones.kumalift.core.util.currentEpochMillis
import com.bearbones.kumalift.data.local.KumaDatabaseRepository
import com.bearbones.kumalift.data.repository.DailyReadinessRepository
import com.bearbones.kumalift.data.repository.ExerciseRepository
import com.bearbones.kumalift.data.repository.MesocycleRepository
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.ProgressPhotoRepository
import com.bearbones.kumalift.data.repository.RoutineRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.TrainingProgramRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.data.repository.WorkoutScheduleRepository
import com.bearbones.kumalift.domain.model.DailyReadinessCheckIn
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.ExerciseLoggingType
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.ExperienceLevel
import com.bearbones.kumalift.domain.model.MuscleRecoveryTracker
import com.bearbones.kumalift.domain.model.MuscleVolumeCalculator
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.RoutineExerciseConfig
import com.bearbones.kumalift.domain.model.RoutineSetConfig
import com.bearbones.kumalift.domain.model.RpeTier
import com.bearbones.kumalift.domain.model.ScheduleStatus
import com.bearbones.kumalift.domain.model.TrainingGoal
import com.bearbones.kumalift.domain.model.TrainingProgram
import com.bearbones.kumalift.domain.model.Workout
import com.bearbones.kumalift.domain.model.localizedTitle
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

@Serializable
private data class StageRoutineSetDto(
    val reps: Int = 10,
    val durationSeconds: Int? = null,
    val weightKg: Double? = null,
    val restTimerSeconds: Int? = null,
    val implementCount: Int? = null
)

@Serializable
private data class StageRoutineExerciseDto(
    val exerciseId: String,
    val targetSets: Int = 3,
    val targetReps: Int = 10,
    val targetDurationSeconds: Int? = null,
    val targetWeightKg: Double? = null,
    val targetImplementCount: Int? = null,
    val restTimerSeconds: Int = 90,
    val setConfigs: List<StageRoutineSetDto> = emptyList(),
    val preserveEmptySetConfigs: Boolean = false
)

@Serializable
private data class StageCreateRoutinePayload(
    val title: String,
    val splitCategory: String = "Custom",
    val muscleFocus: String = "",
    val estimatedDurationMinutes: Int = 45,
    val targetRpeTier: String = "moderate",
    val scheduledDays: List<Int> = emptyList(),
    val exercises: List<StageRoutineExerciseDto>
)

@Serializable
private data class StageUpdateRoutinePayload(
    val routineId: String,
    val title: String? = null,
    val splitCategory: String? = null,
    val muscleFocus: String? = null,
    val estimatedDurationMinutes: Int? = null,
    val scheduledDays: List<Int>? = null,
    val exercises: List<StageRoutineExerciseDto>? = null
)

@Serializable
private data class StageIdPayload(
    val id: String
)

@Serializable
private data class StageScheduleWorkoutPayload(
    val routineId: String,
    val scheduledDate: String,
    val notes: String? = null
)

@Serializable
private data class StageCancelOrDeleteSchedulePayload(
    val eventId: String,
    val deletePermanently: Boolean = false
)

@Serializable
private data class StageStartMesocyclePayload(
    val name: String,
    val totalWeeks: Int = 5,
    val deloadWeek: Int = 5,
    val notes: String = ""
)

@Serializable
private data class StageLogBodyweightPayload(
    val weightKg: Double
)

@Serializable
private data class StageUpdateGoalPayload(
    val goal: TrainingGoal
)

@Serializable
private data class StageTextPayload(
    val text: String
)

@Serializable
private data class StageCreateProgramPayload(
    val name: String,
    val description: String = "",
    val category: TrainingGoal = TrainingGoal.HYPERTROPHY,
    val activeDays: List<Int> = listOf(1, 3, 5),
    val setActive: Boolean = true
)

@Serializable
private data class StageCreateExercisePayload(
    val name: String,
    val primaryMuscle: MuscleGroup,
    val equipment: Equipment = Equipment.BARBELL,
    val secondaryMuscles: List<MuscleGroup> = emptyList(),
    val loggingType: ExerciseLoggingType = ExerciseLoggingType.REPS
)

@Serializable
private data class StageSaveExerciseNotePayload(
    val exerciseId: String,
    val note: String
)

@Serializable
private data class StageLogReadinessPayload(
    val sleep: Int,
    val soreness: Int,
    val energy: Int,
    val stress: Int,
    val notes: String = ""
)

@Serializable
private data class StageUpdateProgramPayload(
    val programId: String,
    val name: String? = null,
    val description: String? = null,
    val category: TrainingGoal? = null,
    val activeDays: List<Int>? = null,
    val setActive: Boolean = false
)

@Serializable
private data class StageRescheduleWorkoutPayload(
    val eventId: String,
    val scheduledDate: String,
    val notes: String? = null
)

@Serializable
private data class StageUpdateMesocyclePayload(
    val action: String,
    val forceDeloadActive: Boolean? = null
)

@Serializable
private data class StageStartWorkoutPayload(
    val routineId: String? = null,
    val title: String? = null
)

data class CommitExecutionResult(
    val success: Boolean,
    val detail: String,
    val taskSummary: AiTaskExecutionSummary
)

class KumaAiToolSessionState {
    val stagedOperations = mutableListOf<AiProposedOperation>()
    var nutritionCard: AiNutritionCardData? = null
    val assistantImages = mutableListOf<String>()
    val webSourceLinks = mutableListOf<AiWebSource>()
}

internal data class AiTodayContext(
    val isoDate: String,
    val yesterdayDate: String,
    val isoDayNumber: Int,
    val dayNameLocalized: String,
    val dayNameEn: String,
    val hhMm: String
)

private val EN_WEEKDAY_NAMES = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
)

internal fun buildAiTodayContext(nowDt: LocalDateTime, strings: AppStrings): AiTodayContext {
    val isoDay = nowDt.dayOfWeek.ordinal + 1
    val dayEn = EN_WEEKDAY_NAMES.getOrElse(isoDay - 1) { "Monday" }
    val dayLocal = strings.dayNamesFull.getOrElse(isoDay - 1) { dayEn }
    val hhMm = "${nowDt.hour.toString().padStart(2, '0')}:${nowDt.minute.toString().padStart(2, '0')}"
    val yesterday = nowDt.date.minus(DatePeriod(days = 1))
    return AiTodayContext(
        isoDate = nowDt.date.toString(),
        yesterdayDate = yesterday.toString(),
        isoDayNumber = isoDay,
        dayNameLocalized = dayLocal,
        dayNameEn = dayEn,
        hhMm = hhMm
    )
}

class KumaAiToolExecutor(
    private val exerciseRepository: ExerciseRepository,
    private val routineRepository: RoutineRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val workoutScheduleRepository: WorkoutScheduleRepository,
    private val mesocycleRepository: MesocycleRepository,
    private val dailyReadinessRepository: DailyReadinessRepository,
    private val personalRecordRepository: PersonalRecordRepository,
    private val workoutRepository: WorkoutRepository,
    private val settingsRepository: SettingsRepository,
    private val databaseRepo: KumaDatabaseRepository? = null,
    private val nowProvider: () -> LocalDateTime = {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    },
    private val progressPhotoRepository: ProgressPhotoRepository? = null
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun functionDeclarations(): JsonArray = buildJsonArray {
        add(fnDecl("get_user_overview", "Read user training goal, authoritative todayDate + yesterdayDate + todayDayOfWeek + todayIsoDayNumber, active program, todayScheduledWorkouts matching Home screen's Today's Schedule, todayCalendarEvents, mesocycle, and today's readiness."))
        add(fnDecl(
            name = "search_exercises",
            toolDoc = "Search KumaLift Exercise Library by name, muscleGroup, or equipment. Always call this before creating or updating routines to get real exerciseId values.",
            props = {
                putJsonObject("query") { put("type", "STRING"); put("description", "Optional exercise name filter") }
                putJsonObject("muscleGroup") { put("type", "STRING"); put("description", "Optional enum: CHEST, BACK, LEGS, SHOULDERS, ARMS, CORE, CARDIO, NECK, FULL_BODY") }
                putJsonObject("equipment") { put("type", "STRING"); put("description", "Optional enum: BARBELL, DUMBBELL, CABLE, BODYWEIGHT, MACHINE, SMITH_MACHINE, BAND, KETTLEBELL, OTHER") }
                putJsonObject("limit") { put("type", "INTEGER"); put("description", "Max results (default 30)") }
            }
        ))
        add(fnDecl("get_routines", "List all saved user routines with localized title, id, splitCategory, scheduledDays (1=Mon..7=Sun), isScheduledToday flag, and full exercise configs including targetSets, targetReps, targetWeightKg, and per-set setConfigs."))
        add(fnDecl("get_schedule_events", "List today's authoritative date/day, weekly routines scheduled for today, plus planned, completed, and cancelled calendar events."))
        add(fnDecl(
            name = "get_recent_workouts",
            toolDoc = "Read recent completed workout history sorted newest-first, with exact ISO date, dayOfWeek, time, relativeDay (TODAY/YESTERDAY), completed exercises, reps, and weights (kg).",
            props = {
                putJsonObject("limit") { put("type", "INTEGER"); put("description", "Max workouts to return (default 5)") }
            }
        ))
        add(fnDecl("get_personal_records", "List user personal records (weight, reps, estimated 1RM)."))
        add(fnDecl("get_muscle_recovery_and_volume", "Compute current muscle recovery percentages and 7-day volume landmark status per muscle group."))
        add(fnDecl("get_active_workout", "Inspect the currently active workout session if one is in progress."))

        add(fnDecl(
            name = "present_nutrition_analysis",
            toolDoc = "Display a structured nutrition breakdown card to the user after analyzing a food, drink, or nutrition label photo.",
            props = {
                putJsonObject("foodName") { put("type", "STRING") }
                putJsonObject("caloriesKcal") { put("type", "INTEGER") }
                putJsonObject("proteinGrams") { put("type", "INTEGER") }
                putJsonObject("carbsGrams") { put("type", "INTEGER") }
                putJsonObject("fatGrams") { put("type", "INTEGER") }
                putJsonObject("summary") { put("type", "STRING") }
            },
            required = listOf("foodName", "caloriesKcal", "proteinGrams", "carbsGrams", "fatGrams", "summary")
        ))

        add(fnDecl(
            name = "stage_create_routine",
            toolDoc = "Stage creating a BRAND NEW routine for user approval. NEVER use this when editing or updating an existing routine (use stage_update_routine with its routineId instead). Preserve targetWeightKg and per-set setConfigs if specified or visible in screenshots.",
            props = {
                putJsonObject("title") { put("type", "STRING") }
                putJsonObject("splitCategory") { put("type", "STRING"); put("description", "e.g., Push, Pull, Legs, Upper / Lower, Full Body, Custom") }
                putJsonObject("muscleFocus") { put("type", "STRING") }
                putJsonObject("estimatedDurationMinutes") { put("type", "INTEGER") }
                putJsonObject("targetRpeTier") { put("type", "STRING"); put("description", "light, moderate, heavy, or maximal") }
                putJsonObject("scheduledDays") {
                    put("type", "ARRAY")
                    putJsonObject("items") { put("type", "INTEGER") }
                    put("description", "Optional ISO day numbers 1=Mon..7=Sun")
                }
                putJsonObject("exercises") {
                    put("type", "ARRAY")
                    putJsonObject("items") {
                        put("type", "OBJECT")
                        putJsonObject("properties") {
                            putJsonObject("exerciseId") { put("type", "STRING") }
                            putJsonObject("targetSets") { put("type", "INTEGER") }
                            putJsonObject("targetReps") { put("type", "INTEGER") }
                            putJsonObject("targetDurationSeconds") { put("type", "INTEGER"); put("description", "Hold duration in seconds for timed exercises") }
                            putJsonObject("targetWeightKg") { put("type", "NUMBER"); put("description", "Optional target load in kg") }
                            putJsonObject("targetImplementCount") { put("type", "INTEGER"); put("description", "Optional 1 or 2 implements for dumbbell/kettlebell exercises") }
                            putJsonObject("restTimerSeconds") { put("type", "INTEGER") }
                            putJsonObject("setConfigs") {
                                put("type", "ARRAY")
                                put("description", "Optional per-set reps, durationSeconds, weightKg, restTimerSeconds, implementCount")
                                putJsonObject("items") {
                                    put("type", "OBJECT")
                                    putJsonObject("properties") {
                                        putJsonObject("reps") { put("type", "INTEGER") }
                                        putJsonObject("durationSeconds") { put("type", "INTEGER") }
                                        putJsonObject("weightKg") { put("type", "NUMBER") }
                                        putJsonObject("restTimerSeconds") { put("type", "INTEGER") }
                                        putJsonObject("implementCount") { put("type", "INTEGER") }
                                    }
                                }
                            }
                        }
                        putJsonArray("required") { add(JsonPrimitive("exerciseId")) }
                    }
                }
            },
            required = listOf("title", "exercises")
        ))

        add(fnDecl(
            name = "stage_update_routine",
            toolDoc = "Stage updating an EXISTING routine IN PLACE (keeping its routineId) for user approval. STRICT PRESERVATION POLICY: Always call get_routines first if needed and ONLY modify the specific fields or exercises the user explicitly asked to change. Preserve every untouched exercise, targetSets, targetReps, targetWeightKg, restTimerSeconds, setConfigs, title, splitCategory, estimatedDurationMinutes, and scheduledDays verbatim; omit unchanged top-level fields.",
            props = {
                putJsonObject("routineId") { put("type", "STRING") }
                putJsonObject("title") { put("type", "STRING") }
                putJsonObject("splitCategory") { put("type", "STRING") }
                putJsonObject("muscleFocus") { put("type", "STRING") }
                putJsonObject("estimatedDurationMinutes") { put("type", "INTEGER") }
                putJsonObject("scheduledDays") {
                    put("type", "ARRAY")
                    putJsonObject("items") { put("type", "INTEGER") }
                }
                putJsonObject("exercises") {
                    put("type", "ARRAY")
                    putJsonObject("items") {
                        put("type", "OBJECT")
                        putJsonObject("properties") {
                            putJsonObject("exerciseId") { put("type", "STRING") }
                            putJsonObject("targetSets") { put("type", "INTEGER") }
                            putJsonObject("targetReps") { put("type", "INTEGER") }
                            putJsonObject("targetDurationSeconds") { put("type", "INTEGER") }
                            putJsonObject("targetWeightKg") { put("type", "NUMBER") }
                            putJsonObject("targetImplementCount") { put("type", "INTEGER") }
                            putJsonObject("restTimerSeconds") { put("type", "INTEGER") }
                            putJsonObject("setConfigs") {
                                put("type", "ARRAY")
                                putJsonObject("items") {
                                    put("type", "OBJECT")
                                    putJsonObject("properties") {
                                        putJsonObject("reps") { put("type", "INTEGER") }
                                        putJsonObject("durationSeconds") { put("type", "INTEGER") }
                                        putJsonObject("weightKg") { put("type", "NUMBER") }
                                        putJsonObject("restTimerSeconds") { put("type", "INTEGER") }
                                        putJsonObject("implementCount") { put("type", "INTEGER") }
                                    }
                                }
                            }
                        }
                        putJsonArray("required") { add(JsonPrimitive("exerciseId")) }
                    }
                }
            },
            required = listOf("routineId")
        ))

        add(fnDecl(
            name = "stage_delete_routine",
            toolDoc = "Stage deleting an existing routine for user approval.",
            props = {
                putJsonObject("routineId") { put("type", "STRING") }
            },
            required = listOf("routineId")
        ))

        add(fnDecl(
            name = "stage_schedule_workout",
            toolDoc = "Stage scheduling a routine on a specific YYYY-MM-DD date for user approval.",
            props = {
                putJsonObject("routineId") { put("type", "STRING") }
                putJsonObject("scheduledDate") { put("type", "STRING"); put("description", "ISO date YYYY-MM-DD") }
                putJsonObject("notes") { put("type", "STRING") }
            },
            required = listOf("routineId", "scheduledDate")
        ))

        add(fnDecl(
            name = "stage_cancel_or_delete_schedule",
            toolDoc = "Stage cancelling or deleting a scheduled workout event for user approval.",
            props = {
                putJsonObject("eventId") { put("type", "STRING") }
                putJsonObject("deletePermanently") { put("type", "BOOLEAN") }
            },
            required = listOf("eventId")
        ))

        add(fnDecl(
            name = "stage_start_mesocycle",
            toolDoc = "Stage starting a new multi-week mesocycle block for user approval.",
            props = {
                putJsonObject("name") { put("type", "STRING") }
                putJsonObject("totalWeeks") { put("type", "INTEGER") }
                putJsonObject("deloadWeek") { put("type", "INTEGER") }
                putJsonObject("notes") { put("type", "STRING") }
            },
            required = listOf("name")
        ))

        add(fnDecl(
            name = "stage_log_bodyweight",
            toolDoc = "Stage updating user bodyweight (kg) in profile & log for user approval.",
            props = {
                putJsonObject("weightKg") { put("type", "NUMBER") }
            },
            required = listOf("weightKg")
        ))

        add(fnDecl(
            name = "stage_update_training_goal",
            toolDoc = "Stage changing user training goal (HYPERTROPHY, STRENGTH, ENDURANCE, FAT_LOSS, GENERAL) for user approval.",
            props = {
                putJsonObject("goal") { put("type", "STRING") }
            },
            required = listOf("goal")
        ))

        add(fnDecl(
            name = "stage_add_exercise_to_active_workout",
            toolDoc = "Stage adding an exercise from Exercise Library to the currently active workout session.",
            props = {
                putJsonObject("exerciseId") { put("type", "STRING") }
            },
            required = listOf("exerciseId")
        ))

        add(fnDecl(
            name = "stage_update_ai_preferences",
            toolDoc = "Stage updating long-term AI coaching constraints/preferences (injuries, available equipment) remembered across chats. Only call when the user explicitly asks to save or change preferences.",
            props = {
                putJsonObject("preferencesNote") { put("type", "STRING") }
            },
            required = listOf("preferencesNote")
        ))

        add(fnDecl(
            name = "search_chat_history",
            toolDoc = "Search or inspect messages from past saved conversations (by keyword query and/or threadId) so you understand full details from previous chat histories.",
            props = {
                putJsonObject("query") { put("type", "STRING"); put("description", "Optional keyword or topic to search across past saved chats") }
                putJsonObject("threadId") { put("type", "STRING"); put("description", "Optional threadId from savedChatHistories to read exact messages") }
                putJsonObject("limit") { put("type", "INTEGER"); put("description", "Max messages to return (default 8)") }
            }
        ))

        add(fnDecl(
            name = "show_exercise_visuals",
            toolDoc = "Attach exercise form/movement illustrations from KumaLift Exercise Library directly into your reply bubble. Use this when the user asks for exercise movement demonstrations or lifting form. Always call search_exercises first to get exact exerciseId values. Do not use for standalone gym equipment photos.",
            props = {
                putJsonObject("exerciseIds") {
                    put("type", "ARRAY")
                    putJsonObject("items") { put("type", "STRING") }
                    put("description", "Up to 6 exerciseId strings to display visually")
                }
            },
            required = listOf("exerciseIds")
        ))

        add(fnDecl(
            name = "get_progress_photos",
            toolDoc = "Read the user's saved private progress photos & body check-ins, and optionally attach them into your reply for visual feedback or comparison.",
            props = {
                putJsonObject("limit") { put("type", "INTEGER"); put("description", "Max records to read (default 4, max 8)") }
                putJsonObject("attachImages") { put("type", "BOOLEAN"); put("description", "Set true when user asks to view/show/compare their photos (default false)") }
            }
        ))

        add(fnDecl(
            name = "generate_image",
            toolDoc = "Generate a custom image or illustration using Gemini when the user asks to create, draw, or visualize an image or gym equipment. When generating gym machines or equipment (e.g. Smith machine, cable crossover, leg press), specify mechanical details in English (guide rails, fixed bars, steel frames) and explicitly exclude unrelated weights like dumbbells or dumbbell racks.",
            props = {
                putJsonObject("prompt") { put("type", "STRING"); put("description", "Detailed visual description in English for generating the image") }
            },
            required = listOf("prompt")
        ))

        add(fnDecl(
            name = "stage_create_program",
            toolDoc = "Stage creating a new training program (and optionally switching to it as active) for user approval.",
            props = {
                putJsonObject("name") { put("type", "STRING") }
                putJsonObject("description") { put("type", "STRING") }
                putJsonObject("category") { put("type", "STRING"); put("description", "HYPERTROPHY, STRENGTH, ENDURANCE, FAT_LOSS, or GENERAL") }
                putJsonObject("activeDays") { put("type", "ARRAY"); putJsonObject("items") { put("type", "INTEGER") } }
                putJsonObject("setActive") { put("type", "BOOLEAN"); put("description", "Default true: switch active program so staged routines belong to it") }
            },
            required = listOf("name")
        ))

        add(fnDecl(
            name = "stage_create_exercise",
            toolDoc = "Stage creating a new custom exercise in KumaLift Exercise Library when no matching movement exists.",
            props = {
                putJsonObject("name") { put("type", "STRING") }
                putJsonObject("primaryMuscle") { put("type", "STRING"); put("description", "CHEST, BACK, SHOULDERS, ARMS, LEGS, CORE, CARDIO, NECK, or FULL_BODY") }
                putJsonObject("equipment") { put("type", "STRING"); put("description", "BARBELL, DUMBBELL, CABLE, MACHINE, SMITH_MACHINE, BODYWEIGHT, KETTLEBELL, BAND, or OTHER") }
                putJsonObject("secondaryMuscles") { put("type", "ARRAY"); putJsonObject("items") { put("type", "STRING") } }
                putJsonObject("loggingType") { put("type", "STRING"); put("description", "REPS or TIME (for isometric holds)") }
            },
            required = listOf("name", "primaryMuscle")
        ))

        add(fnDecl(
            name = "stage_save_exercise_note",
            toolDoc = "Stage saving a persistent pinned coaching/technique note on an existing exercise.",
            props = {
                putJsonObject("exerciseId") { put("type", "STRING") }
                putJsonObject("note") { put("type", "STRING") }
            },
            required = listOf("exerciseId", "note")
        ))

        add(fnDecl(
            name = "stage_log_readiness",
            toolDoc = "Stage logging today's daily readiness check-in (sleep, soreness, energy, stress from 1..5).",
            props = {
                putJsonObject("sleep") { put("type", "INTEGER"); put("description", "1 (poor) to 5 (great)") }
                putJsonObject("soreness") { put("type", "INTEGER"); put("description", "1 (very sore) to 5 (fresh)") }
                putJsonObject("energy") { put("type", "INTEGER"); put("description", "1 (exhausted) to 5 (energized)") }
                putJsonObject("stress") { put("type", "INTEGER"); put("description", "1 (high stress) to 5 (relaxed)") }
                putJsonObject("notes") { put("type", "STRING") }
            },
            required = listOf("sleep", "soreness", "energy", "stress")
        ))

        add(fnDecl(
            name = "search_web_live",
            toolDoc = "Search the live internet via Google Search for up-to-date facts, scientific studies, nutrition info, guides, products, or clickable web URLs.",
            props = {
                putJsonObject("query") { put("type", "STRING"); put("description", "Concise search query") }
            },
            required = listOf("query")
        ))

        add(fnDecl(
            name = "fetch_web_page",
            toolDoc = "Fetch and read readable text content from a specific https:// or http:// web page URL.",
            props = {
                putJsonObject("url") { put("type", "STRING"); put("description", "Full https:// or http:// URL to read") }
            },
            required = listOf("url")
        ))

        add(fnDecl(
            name = "remember_fact",
            toolDoc = "Save a structured durable long-term memory across conversations (user preferences, ongoing projects/roadmaps, injuries/constraints, equipment, goals, or personal facts).",
            props = {
                putJsonObject("category") { put("type", "STRING"); put("description", "PREFERENCE, GOAL, CONSTRAINT_INJURY, PROJECT_PLAN, EQUIPMENT, FACT, or ROUTINE_CONTEXT") }
                putJsonObject("content") { put("type", "STRING"); put("description", "Concise clear statement to remember across future chats") }
                putJsonObject("keywords") { put("type", "STRING"); put("description", "Comma-separated search keywords") }
                putJsonObject("importance") { put("type", "INTEGER"); put("description", "1 (low) to 5 (critical constraint/goal, default 4)") }
            },
            required = listOf("category", "content")
        ))

        add(fnDecl(
            name = "recall_memories",
            toolDoc = "Search long-term structured memories and active project/conversation records across sessions.",
            props = {
                putJsonObject("query") { put("type", "STRING"); put("description", "Optional keyword or topic filter") }
                putJsonObject("category") { put("type", "STRING"); put("description", "Optional category filter") }
                putJsonObject("limit") { put("type", "INTEGER"); put("description", "Max memories (default 12)") }
            }
        ))

        add(fnDecl(
            name = "forget_memory",
            toolDoc = "Deactivate an outdated or incorrect long-term memory entry by memoryId or matching query.",
            props = {
                putJsonObject("memoryId") { put("type", "STRING") }
                putJsonObject("query") { put("type", "STRING") }
            }
        ))

        add(fnDecl(
            name = "stage_update_program",
            toolDoc = "Update an existing training program's name, goal category, description, active days, or make it the active program. Only pass fields the user explicitly asked to change; preserve all other settings.",
            props = {
                putJsonObject("programId") { put("type", "STRING") }
                putJsonObject("name") { put("type", "STRING") }
                putJsonObject("description") { put("type", "STRING") }
                putJsonObject("category") { put("type", "STRING") }
                putJsonObject("activeDays") { put("type", "ARRAY"); putJsonObject("items") { put("type", "INTEGER") } }
                putJsonObject("setActive") { put("type", "BOOLEAN") }
            },
            required = listOf("programId")
        ))

        add(fnDecl(
            name = "stage_reschedule_workout",
            toolDoc = "Move an existing scheduled workout event on the calendar to a new YYYY-MM-DD date.",
            props = {
                putJsonObject("eventId") { put("type", "STRING") }
                putJsonObject("scheduledDate") { put("type", "STRING"); put("description", "YYYY-MM-DD") }
                putJsonObject("notes") { put("type", "STRING") }
            },
            required = listOf("eventId", "scheduledDate")
        ))

        add(fnDecl(
            name = "stage_update_mesocycle",
            toolDoc = "Update the currently active mesocycle: advance week, toggle deload status, or complete the block.",
            props = {
                putJsonObject("action") { put("type", "STRING"); put("description", "ADVANCE_WEEK, TOGGLE_DELOAD, or COMPLETE") }
                putJsonObject("forceDeloadActive") { put("type", "BOOLEAN") }
            },
            required = listOf("action")
        ))

        add(fnDecl(
            name = "stage_start_workout",
            toolDoc = "Start an active workout session right now from a saved routineId (or omit routineId to start a freestyle workout).",
            props = {
                putJsonObject("routineId") { put("type", "STRING") }
                putJsonObject("title") { put("type", "STRING") }
            }
        ))
    }

    fun stepLabelForCall(name: String, strings: AppStrings): String = when (name) {
        "get_routines", "get_user_overview" -> strings.aiStepReadingRoutines
        "get_schedule_events" -> strings.aiStepReadingSchedule
        "get_recent_workouts", "get_personal_records", "get_muscle_recovery_and_volume", "get_active_workout" -> strings.aiStepReadingProgress
        "search_exercises" -> strings.aiStepReadingExercises
        "search_chat_history" -> strings.aiStepSearchingHistory
        "present_nutrition_analysis" -> strings.aiStepPreparingNutrition
        "show_exercise_visuals" -> strings.aiStepLoadingVisuals
        "get_progress_photos" -> strings.aiStepReadingProgressPhotos
        "generate_image" -> strings.aiStepGeneratingImage
        "search_web_live" -> strings.aiStepSearchingWeb
        "fetch_web_page" -> strings.aiStepReadingWebPage
        "remember_fact", "recall_memories", "forget_memory" -> strings.aiStepRememberingMemory
        "stage_start_workout" -> strings.aiStepStartingWorkout
        else -> strings.aiStepStagingDraft
    }

    fun executeCall(
        call: GeminiFunctionCall,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        return when (call.name) {
            "get_user_overview" -> handleGetUserOverview(strings)
            "search_exercises" -> handleSearchExercises(call.args)
            "get_routines" -> handleGetRoutines(strings)
            "get_schedule_events" -> handleGetScheduleEvents(strings)
            "get_recent_workouts" -> handleGetRecentWorkouts(call.args, strings)
            "get_personal_records" -> handleGetPersonalRecords()
            "get_muscle_recovery_and_volume" -> handleGetMuscleRecoveryAndVolume()
            "get_active_workout" -> handleGetActiveWorkout()
            "search_chat_history" -> handleSearchChatHistory(call.args, strings)
            "show_exercise_visuals" -> handleShowExerciseVisuals(call.args, session)
            "get_progress_photos" -> handleGetProgressPhotos(call.args, session)
            "present_nutrition_analysis" -> handlePresentNutritionAnalysis(call.args, session)
            "remember_fact" -> handleRememberFact(call.args)
            "recall_memories" -> handleRecallMemories(call.args)
            "forget_memory" -> handleForgetMemory(call.args)
            "stage_create_routine" -> handleStageCreateRoutine(call.args, session, strings)
            "stage_update_routine" -> handleStageUpdateRoutine(call.args, session, strings)
            "stage_delete_routine" -> handleStageDeleteRoutine(call.args, session, strings)
            "stage_create_program" -> handleStageCreateProgram(call.args, session, strings)
            "stage_update_program" -> handleStageUpdateProgram(call.args, session, strings)
            "stage_create_exercise" -> handleStageCreateExercise(call.args, session, strings)
            "stage_save_exercise_note" -> handleStageSaveExerciseNote(call.args, session, strings)
            "stage_log_readiness" -> handleStageLogReadiness(call.args, session, strings)
            "stage_schedule_workout" -> handleStageScheduleWorkout(call.args, session, strings)
            "stage_reschedule_workout" -> handleStageRescheduleWorkout(call.args, session, strings)
            "stage_cancel_or_delete_schedule" -> handleStageCancelOrDeleteSchedule(call.args, session, strings)
            "stage_start_mesocycle" -> handleStageStartMesocycle(call.args, session, strings)
            "stage_update_mesocycle" -> handleStageUpdateMesocycle(call.args, session, strings)
            "stage_log_bodyweight" -> handleStageLogBodyweight(call.args, session, strings)
            "stage_update_training_goal" -> handleStageUpdateGoal(call.args, session, strings)
            "stage_add_exercise_to_active_workout" -> handleStageAddExerciseToActiveWorkout(call.args, session)
            "stage_start_workout" -> handleStageStartWorkout(call.args, session, strings)
            "stage_update_ai_preferences" -> handleStageUpdateAiPreferences(call.args, session, strings)
            else -> errorJson("Unknown function: ${call.name}")
        }
    }

    private fun resolveTodayScheduledItems(isoDay: Int): List<Pair<TrainingProgram, RoutineBlueprint?>> {
        val programs = trainingProgramRepository.programs.value
        val routines = routineRepository.routines.value

        val routineItems = routines
            .filter { it.scheduledDays.contains(isoDay) }
            .map { routine ->
                val parentProgram = programs.find { it.id == routine.programId }
                    ?: programs.firstOrNull()
                    ?: TrainingProgram.DEFAULT_HYPERTROPHY
                parentProgram to routine
            }

        val includedProgramIds = routineItems.map { it.first.id }.toSet()
        val programItems = programs
            .filter { !includedProgramIds.contains(it.id) && it.activeDays.contains(isoDay) }
            .mapNotNull { program ->
                val programRoutines = routines.filter { it.programId == program.id }
                val routine = programRoutines.firstOrNull { it.scheduledDays.isEmpty() }
                if (routine != null || programRoutines.isEmpty()) program to routine else null
            }

        return routineItems + programItems
    }

    private fun buildTodayScheduledWorkoutsJson(
        todayItems: List<Pair<TrainingProgram, RoutineBlueprint?>>,
        strings: AppStrings
    ): JsonArray = buildJsonArray {
        todayItems.forEach { (program, routine) ->
            add(buildJsonObject {
                put("programName", program.name)
                if (routine != null) {
                    put("routineId", routine.id)
                    put("routineTitle", routine.localizedTitle(strings))
                    put("splitCategory", routine.splitCategory)
                    put("durationMinutes", routine.estimatedDurationMinutes)
                    putJsonArray("exercises") {
                        routine.effectiveConfigs.forEach { cfg ->
                            add(buildJsonObject {
                                put("name", cfg.exercise.name)
                                put("sets", cfg.targetSets)
                                cfg.targetReps?.let { put("reps", it) }
                                cfg.targetDurationSeconds?.let { put("durationSeconds", it) }
                            })
                        }
                    }
                } else {
                    put("routineTitle", program.name)
                }
            })
        }
    }

    private fun buildCompletedWorkoutJson(
        w: Workout,
        todayCtx: AiTodayContext,
        tz: TimeZone,
        includeSetDetails: Boolean
    ): JsonObject {
        val dt = Instant.fromEpochMilliseconds(w.startTimeEpochMs).toLocalDateTime(tz)
        val dateStr = dt.date.toString()
        val dayEn = EN_WEEKDAY_NAMES.getOrElse(dt.dayOfWeek.ordinal) { dt.dayOfWeek.name }
        val hhMm = "${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}"
        val relativeDay = when (dateStr) {
            todayCtx.isoDate -> "TODAY"
            todayCtx.yesterdayDate -> "YESTERDAY"
            else -> dateStr
        }
        val userSettings = settingsRepository.settings.value
        val volumeKg = com.bearbones.kumalift.core.util.VolumeCalculator.calculateWorkoutVolumeKg(
            workout = w,
            calcSettings = userSettings.calculations,
            userBodyweightKg = userSettings.profile.bodyweightKg
        )
        return buildJsonObject {
            put("id", w.id)
            put("title", w.title)
            put("date", dateStr)
            put("dayOfWeek", dayEn)
            put("time", hhMm)
            put("relativeDay", relativeDay)
            put("durationMin", (w.durationSeconds / 60).coerceAtLeast(1))
            put("volumeKg", volumeKg)
            put("completedSets", w.totalCompletedSets)
            putJsonArray("exercises") {
                w.exercises.forEach { we ->
                    val doneSets = we.sets.filter { it.isCompleted }
                    add(buildJsonObject {
                        if (includeSetDetails) {
                            put("exerciseId", we.exercise.id)
                        }
                        put("name", we.exercise.name)
                        put("completedSets", doneSets.size)
                        put("bestWeightKg", doneSets.maxOfOrNull { it.weightKg } ?: 0.0)
                        put("bestReps", doneSets.maxOfOrNull { it.reps ?: 0 } ?: 0)
                        if (includeSetDetails && doneSets.isNotEmpty()) {
                            putJsonArray("sets") {
                                doneSets.forEach { s ->
                                    add(buildJsonObject {
                                        s.reps?.let { put("reps", it) }
                                        s.durationSeconds?.let { put("durationSeconds", it) }
                                        put("weightKg", s.weightKg)
                                    })
                                }
                            }
                        }
                    })
                }
            }
        }
    }

    private fun buildOverviewPayload(strings: AppStrings): JsonObject {
        val settings = settingsRepository.settings.value
        val todayCtx = buildAiTodayContext(nowProvider(), strings)
        val activeProgram = trainingProgramRepository.activeProgram
        val activeMeso = mesocycleRepository.activeMesocycle.value
        val readiness = dailyReadinessRepository.todayCheckIn.value
        val todayItems = resolveTodayScheduledItems(todayCtx.isoDayNumber)
        val todayCalendarEvents = workoutScheduleRepository.events.value
            .filter { it.scheduledDate == todayCtx.isoDate }

        return buildJsonObject {
            put("todayDate", todayCtx.isoDate)
            put("yesterdayDate", todayCtx.yesterdayDate)
            put("todayDayOfWeek", todayCtx.dayNameLocalized)
            put("todayDayOfWeekEn", todayCtx.dayNameEn)
            put("todayIsoDayNumber", todayCtx.isoDayNumber)
            settings.profile.goal?.let { put("goal", it.name) }
            settings.profile.experienceLevel?.let { put("experienceLevel", it.name) }
            if (settings.profile.trainingDaysPerWeek > 0) {
                put("trainingDaysPerWeek", settings.profile.trainingDaysPerWeek)
            }
            settings.profile.bodyweightKg?.let { put("bodyweightKg", it) }
            put("activeProgramId", activeProgram.id)
            put("activeProgramName", activeProgram.name)
            val activeGym = settings.equipment.effectiveActiveProfile()
            putJsonObject("activeEquipmentProfile") {
                put("name", activeGym.name)
                put("dumbbellStyle", activeGym.dumbbellStyle.name)
                put("dumbbellCount", activeGym.dumbbellCount)
                put("kettlebellCount", activeGym.kettlebellCount)
                putJsonArray("availableEquipment") {
                    activeGym.availableEquipment.sortedBy { it.name }.forEach { add(JsonPrimitive(it.name)) }
                }
            }
            if (settings.ai.preferencesNote.isNotBlank()) {
                put("aiPreferencesNote", settings.ai.preferencesNote)
            }
            put(
                "todayWorkoutStatus",
                if (todayItems.isNotEmpty() || todayCalendarEvents.isNotEmpty()) "SCHEDULED" else "REST_DAY"
            )
            put("todayScheduledWorkouts", buildTodayScheduledWorkoutsJson(todayItems, strings))
            if (todayCalendarEvents.isNotEmpty()) {
                putJsonArray("todayCalendarEvents") {
                    todayCalendarEvents.take(5).forEach { ev ->
                        add(buildJsonObject {
                            put("id", ev.id)
                            put("status", ev.status.name)
                            put("routineTitle", ev.routineTitleSnapshot)
                        })
                    }
                }
            }
            if (activeMeso != null) {
                putJsonObject("activeMesocycle") {
                    put("name", activeMeso.name)
                    put("week", "${activeMeso.currentWeek}/${activeMeso.totalWeeks}")
                    put("isDeloadActive", activeMeso.isDeloadActive)
                }
            }
            if (readiness != null) {
                putJsonObject("todayReadiness") {
                    put("percentage", readiness.overallPercentage)
                    put("recommendation", readiness.recommendation.name)
                }
            }
        }
    }

    /** Builds an instant (<1ms) in-memory DB snapshot so read and hybrid queries avoid extra tool round-trips. */
    fun buildFastContextSnapshot(
        strings: AppStrings,
        activeThreadId: String? = null,
        includeChatHistories: Boolean = true,
        earlierMessagesSummary: String? = null
    ): String {
        val tz = TimeZone.currentSystemDefault()
        val todayCtx = buildAiTodayContext(nowProvider(), strings)
        val base = buildOverviewPayload(strings)
        val routines = routineRepository.routines.value
        val sortedWorkouts = workoutRepository.completedWorkouts.value
            .sortedByDescending { it.startTimeEpochMs }
        val todayWorkouts = sortedWorkouts.filter {
            Instant.fromEpochMilliseconds(it.startTimeEpochMs).toLocalDateTime(tz).date.toString() == todayCtx.isoDate
        }
        val yesterdayWorkouts = sortedWorkouts.filter {
            Instant.fromEpochMilliseconds(it.startTimeEpochMs).toLocalDateTime(tz).date.toString() == todayCtx.yesterdayDate
        }
        val prs = personalRecordRepository.personalRecords.value
        val active = workoutRepository.activeWorkout.value
        val programs = trainingProgramRepository.programs.value
        val activeProgramId = trainingProgramRepository.activeProgram.id
        val savedThreads = if (includeChatHistories) {
            databaseRepo?.getAllAiChatThreads().orEmpty().take(10)
        } else {
            emptyList()
        }
        val activeMemories = databaseRepo?.getActiveAiMemories(12).orEmpty()
        val recentTasks = databaseRepo?.getRecentAiTaskRuns(4).orEmpty()

        return buildJsonObject {
            base.forEach { (k, v) -> put(k, v) }
            if (programs.isNotEmpty()) {
                putJsonArray("trainingPrograms") {
                    programs.take(8).forEach { prog ->
                        add(buildJsonObject {
                            put("id", prog.id)
                            put("name", prog.name)
                            put("goal", prog.category.name)
                            putJsonArray("activeDays") { prog.activeDays.forEach { add(JsonPrimitive(it)) } }
                            put("isActive", prog.id == activeProgramId)
                        })
                    }
                }
            }
            if (activeMemories.isNotEmpty()) {
                putJsonArray("longTermMemories") {
                    activeMemories.forEach { mem ->
                        add(buildJsonObject {
                            put("memoryId", mem.id)
                            put("category", mem.category.name)
                            put("importance", mem.importance)
                            put("content", mem.content)
                        })
                    }
                }
            }
            if (recentTasks.isNotEmpty()) {
                putJsonArray("recentTaskRuns") {
                    recentTasks.forEach { run ->
                        add(buildJsonObject {
                            put("goal", run.goal)
                            put("status", run.status.name)
                            put("verifiedCount", run.verifiedCount)
                            put("failedCount", run.failedCount)
                        })
                    }
                }
            }
            put("todayWorkedOut", todayWorkouts.isNotEmpty())
            if (todayWorkouts.isNotEmpty()) {
                putJsonArray("todayCompletedWorkouts") {
                    todayWorkouts.forEach { add(buildCompletedWorkoutJson(it, todayCtx, tz, includeSetDetails = false)) }
                }
            }
            put("yesterdayWorkedOut", yesterdayWorkouts.isNotEmpty())
            if (yesterdayWorkouts.isNotEmpty()) {
                putJsonArray("yesterdayWorkouts") {
                    yesterdayWorkouts.forEach { add(buildCompletedWorkoutJson(it, todayCtx, tz, includeSetDetails = false)) }
                }
            }
            if (!earlierMessagesSummary.isNullOrBlank()) {
                put("currentThreadEarlierContext", earlierMessagesSummary)
            }
            if (savedThreads.isNotEmpty()) {
                putJsonArray("savedChatHistories") {
                    savedThreads.forEach { thread ->
                        val dateStr = Instant.fromEpochMilliseconds(thread.updatedAtEpochMs)
                            .toLocalDateTime(tz).date.toString()
                        add(buildJsonObject {
                            put("threadId", thread.id)
                            put("title", thread.title)
                            put("date", dateStr)
                            put("messageCount", thread.messageCount)
                            if (thread.id == activeThreadId) put("isCurrent", true)
                            if (thread.contextSummary.isNotBlank()) put("summary", thread.contextSummary)
                        })
                    }
                }
            }
            if (active != null) {
                putJsonObject("activeWorkout") {
                    put("title", active.title)
                    put("isPaused", active.isPaused)
                    put("exerciseCount", active.exercises.size)
                }
            }
            if (routines.isNotEmpty()) {
                putJsonArray("savedRoutines") {
                    routines.take(10).forEach { r ->
                        add(buildJsonObject {
                            put("id", r.id)
                            put("title", r.localizedTitle(strings))
                            put("split", r.splitCategory)
                            putJsonArray("days") { r.scheduledDays.forEach { add(JsonPrimitive(it)) } }
                            put(
                                "exercises",
                                r.effectiveConfigs.joinToString(", ") { cfg ->
                                    val wt = cfg.targetWeightKg?.let { " @ ${it}kg" } ?: ""
                                    val targetPart = cfg.targetDurationSeconds?.let { "${it}s" } ?: "${cfg.targetReps ?: 8}"
                                    "${cfg.exercise.name} [id=${cfg.exercise.id}] (${cfg.targetSets}x$targetPart$wt, rest ${cfg.restTimerSeconds}s)"
                                }
                            )
                        })
                    }
                }
            }
            if (sortedWorkouts.isNotEmpty()) {
                putJsonArray("recentWorkoutsTop5") {
                    sortedWorkouts.take(5).forEach { w ->
                        add(buildCompletedWorkoutJson(w, todayCtx, tz, includeSetDetails = false))
                    }
                }
            }
            if (prs.isNotEmpty()) {
                putJsonArray("topPrs") {
                    prs.take(5).forEach { pr ->
                        add(buildJsonObject {
                            put("exercise", pr.exerciseName)
                            put("weightKg", pr.weightKg)
                            put("reps", pr.reps)
                            put("e1rmKg", pr.estimated1RmKg)
                        })
                    }
                }
            }
            if (sortedWorkouts.isNotEmpty()) {
                val userSettings = settingsRepository.settings.value
                val recovery = MuscleRecoveryTracker.calculateRecovery(sortedWorkouts)
                val volume = MuscleVolumeCalculator.calculateWeeklyVolume(
                    completedWorkouts = sortedWorkouts,
                    calcSettings = userSettings.calculations,
                    userBodyweightKg = userSettings.profile.bodyweightKg
                )
                val notableMuscles = recovery.filter {
                    it.readinessPercentage < 95 || (volume[it.muscleGroup]?.weeklySets ?: 0) > 0
                }.take(8)
                if (notableMuscles.isNotEmpty()) {
                    putJsonArray("muscleStatus") {
                        notableMuscles.forEach { rec ->
                            add(buildJsonObject {
                                put("muscle", rec.muscleGroup.name)
                                put("readinessPct", rec.readinessPercentage)
                                volume[rec.muscleGroup]?.let { put("weeklySets", it.weeklySets) }
                            })
                        }
                    }
                }
            }
        }.toString()
    }

    private fun handleGetUserOverview(strings: AppStrings): JsonElement = buildOverviewPayload(strings)

    private fun handleSearchExercises(args: JsonObject): JsonElement {
        val query = args.str("query").orEmpty()
        val muscle = args.str("muscleGroup")?.let { resolveMuscleGroup(it) }
        val equipment = args.str("equipment")?.let { resolveEquipment(it) }
        val limit = (args.intVal("limit") ?: 30).coerceIn(1, 50)
        val matches = exerciseRepository.searchExercises(query, muscle, equipment).take(limit)
        return buildJsonObject {
            put("count", matches.size)
            putJsonArray("exercises") {
                matches.forEach { ex ->
                    add(buildJsonObject {
                        put("id", ex.id)
                        put("name", ex.name)
                        put("muscle", ex.primaryMuscle.name)
                        put("equipment", ex.equipment.name)
                        put("movementType", ex.movementType.name)
                        put("loggingType", ex.effectiveLoggingType().name)
                        put("allowsMultipleImplements", ex.allowsMultipleImplements)
                        put("defaultImplementCount", ex.defaultImplementCount())
                        if (ex.isCustomExercise) put("isCustomExercise", true)
                    })
                }
            }
        }
    }

    private fun resolveMuscleGroup(raw: String): MuscleGroup? {
        val norm = raw.trim().uppercase().replace(' ', '_').replace('-', '_')
        MuscleGroup.entries.firstOrNull { it.name == norm }?.let { return it }
        return when (norm) {
            "BICEPS", "TRICEPS", "FOREARMS", "ARM" -> MuscleGroup.ARMS
            "QUADS", "QUADRICEPS", "HAMSTRINGS", "GLUTES", "CALVES", "LEG" -> MuscleGroup.LEGS
            "TRAPS", "LATS", "LOWER_BACK", "UPPER_BACK" -> MuscleGroup.BACK
            "ABS", "ABDOMINALS", "OBLIQUES" -> MuscleGroup.CORE
            "DELTS", "DELTOIDS" -> MuscleGroup.SHOULDERS
            else -> null
        }
    }

    private fun resolveEquipment(raw: String): Equipment? {
        val norm = raw.trim().uppercase().replace(' ', '_').replace('-', '_')
        Equipment.entries.firstOrNull { it.name == norm }?.let { return it }
        return when (norm) {
            "RESISTANCE_BAND", "RESISTANCE_BANDS", "BANDS" -> Equipment.BAND
            "SMITH" -> Equipment.SMITH_MACHINE
            "BODY_WEIGHT", "BW" -> Equipment.BODYWEIGHT
            else -> null
        }
    }

    private fun handleGetRoutines(strings: AppStrings): JsonElement {
        val list = routineRepository.routines.value
        val todayIso = buildAiTodayContext(nowProvider(), strings).isoDayNumber
        return buildJsonObject {
            put("count", list.size)
            put("todayIsoDayNumber", todayIso)
            putJsonArray("routines") {
                list.forEach { r ->
                    add(buildJsonObject {
                        put("id", r.id)
                        put("title", r.localizedTitle(strings))
                        put("splitCategory", r.splitCategory)
                        put("durationMinutes", r.estimatedDurationMinutes)
                        put("isScheduledToday", r.scheduledDays.contains(todayIso))
                        putJsonArray("scheduledDays") { r.scheduledDays.forEach { add(JsonPrimitive(it)) } }
                        putJsonArray("scheduledDayNames") {
                            r.scheduledDays.forEach { dayNum ->
                                val name = strings.dayNamesFull.getOrNull(dayNum - 1) ?: "Day $dayNum"
                                add(JsonPrimitive(name))
                            }
                        }
                        putJsonArray("exercises") {
                            r.effectiveConfigs.forEach { cfg ->
                                add(buildJsonObject {
                                    put("exerciseId", cfg.exercise.id)
                                    put("name", cfg.exercise.name)
                                    put("sets", cfg.targetSets)
                                    put("reps", cfg.targetReps ?: 0)
                                    cfg.targetDurationSeconds?.let { put("targetDurationSeconds", it) }
                                    cfg.targetWeightKg?.let { put("targetWeightKg", it) }
                                    put("restSeconds", cfg.restTimerSeconds)
                                    if (cfg.setConfigs.isNotEmpty()) {
                                        putJsonArray("setConfigs") {
                                            cfg.setConfigs.forEach { setCfg ->
                                                add(buildJsonObject {
                                                    put("setNumber", setCfg.setNumber)
                                                    put("reps", setCfg.targetReps ?: 0)
                                                    setCfg.targetDurationSeconds?.let { put("durationSeconds", it) }
                                                    setCfg.targetWeightKg?.let { put("weightKg", it) }
                                                    setCfg.restTimerSeconds?.let { put("restTimerSeconds", it) }
                                                })
                                            }
                                        }
                                    }
                                })
                            }
                        }
                    })
                }
            }
        }
    }

    private fun handleGetScheduleEvents(strings: AppStrings): JsonElement {
        val todayCtx = buildAiTodayContext(nowProvider(), strings)
        val todayItems = resolveTodayScheduledItems(todayCtx.isoDayNumber)
        val list = workoutScheduleRepository.events.value
        return buildJsonObject {
            put("todayDate", todayCtx.isoDate)
            put("todayDayOfWeek", todayCtx.dayNameLocalized)
            put("todayIsoDayNumber", todayCtx.isoDayNumber)
            put("weeklyScheduledToday", buildTodayScheduledWorkoutsJson(todayItems, strings))
            put("count", list.size)
            putJsonArray("events") {
                list.take(30).forEach { ev ->
                    add(buildJsonObject {
                        put("id", ev.id)
                        put("date", ev.scheduledDate)
                        put("status", ev.status.name)
                        ev.routineId?.let { put("routineId", it) }
                        put("routineTitle", ev.routineTitleSnapshot)
                    })
                }
            }
        }
    }

    private fun handleGetRecentWorkouts(args: JsonObject, strings: AppStrings): JsonElement {
        val limit = (args.intVal("limit") ?: 5).coerceIn(1, 15)
        val tz = TimeZone.currentSystemDefault()
        val todayCtx = buildAiTodayContext(nowProvider(), strings)
        val sortedWorkouts = workoutRepository.completedWorkouts.value
            .sortedByDescending { it.startTimeEpochMs }
        val workouts = sortedWorkouts.take(limit)
        val yesterdayWorkedOut = sortedWorkouts.any {
            Instant.fromEpochMilliseconds(it.startTimeEpochMs).toLocalDateTime(tz).date.toString() == todayCtx.yesterdayDate
        }
        return buildJsonObject {
            put("todayDate", todayCtx.isoDate)
            put("yesterdayDate", todayCtx.yesterdayDate)
            put("yesterdayWorkedOut", yesterdayWorkedOut)
            put("count", workouts.size)
            putJsonArray("workouts") {
                workouts.forEach { w ->
                    add(buildCompletedWorkoutJson(w, todayCtx, tz, includeSetDetails = true))
                }
            }
        }
    }

    private fun handleGetPersonalRecords(): JsonElement {
        val prs = personalRecordRepository.personalRecords.value.take(20)
        return buildJsonObject {
            put("count", prs.size)
            putJsonArray("records") {
                prs.forEach { pr ->
                    add(buildJsonObject {
                        put("exerciseName", pr.exerciseName)
                        put("weightKg", pr.weightKg)
                        put("reps", pr.reps)
                        put("estimated1RmKg", pr.estimated1RmKg)
                        put("date", pr.dateAchieved)
                    })
                }
            }
        }
    }

    private fun handleGetMuscleRecoveryAndVolume(): JsonElement {
        val workouts = workoutRepository.completedWorkouts.value
        val userSettings = settingsRepository.settings.value
        val recovery = MuscleRecoveryTracker.calculateRecovery(workouts)
        val volume = MuscleVolumeCalculator.calculateWeeklyVolume(
            completedWorkouts = workouts,
            calcSettings = userSettings.calculations,
            userBodyweightKg = userSettings.profile.bodyweightKg
        )
        return buildJsonObject {
            putJsonArray("muscles") {
                recovery.forEach { rec ->
                    val vol = volume[rec.muscleGroup]
                    if (rec.setsLast72h > 0 || (vol?.weeklySets ?: 0) > 0) {
                        add(buildJsonObject {
                            put("muscle", rec.muscleGroup.name)
                            put("readinessPct", rec.readinessPercentage)
                            put("recoveryStatus", rec.status.name)
                            if (vol != null) {
                                put("weeklySets", vol.weeklySets)
                                put("volumeStatus", vol.status.name)
                            }
                        })
                    }
                }
            }
        }
    }

    private fun handleGetActiveWorkout(): JsonElement {
        val active = workoutRepository.activeWorkout.value ?: return buildJsonObject {
            put("active", false)
        }
        return buildJsonObject {
            put("active", true)
            put("title", active.title)
            put("isPaused", active.isPaused)
            putJsonArray("exercises") {
                active.exercises.forEach { we ->
                    add(buildJsonObject {
                        put("workoutExerciseId", we.id)
                        put("exerciseId", we.exercise.id)
                        put("name", we.exercise.name)
                        put("completedSets", we.sets.count { it.isCompleted })
                        put("totalSets", we.sets.size)
                    })
                }
            }
        }
    }

    private fun handleSearchChatHistory(args: JsonObject, strings: AppStrings): JsonElement {
        val repo = databaseRepo ?: return buildJsonObject {
            put("threadsCount", 0)
            putJsonArray("matches") {}
        }
        val tz = TimeZone.currentSystemDefault()
        val targetThreadId = args.str("threadId")
        val rawQuery = args.str("query").orEmpty()
        val limit = (args.intVal("limit") ?: 8).coerceIn(1, 20)
        val allThreads = repo.getAllAiChatThreads()
        val threadById = allThreads.associateBy { it.id }

        if (targetThreadId != null) {
            val thread = threadById[targetThreadId] ?: return errorJson("Chat thread not found: $targetThreadId")
            val msgs = repo.getAiChatMessages(targetThreadId)
                .filter { !it.isError && it.text.isNotBlank() }
                .let { list ->
                    if (rawQuery.isBlank()) list
                    else list.filter { it.text.contains(rawQuery, ignoreCase = true) }
                }
                .takeLast(limit)
            return buildJsonObject {
                put("threadId", thread.id)
                put("title", thread.title)
                put("contextSummary", thread.contextSummary)
                put("matchCount", msgs.size)
                putJsonArray("messages") {
                    msgs.forEach { m ->
                        val dateStr = Instant.fromEpochMilliseconds(m.createdAtEpochMs)
                            .toLocalDateTime(tz).date.toString()
                        add(buildJsonObject {
                            put("role", m.role.name.lowercase())
                            put("date", dateStr)
                            put("text", m.text.take(420))
                        })
                    }
                }
            }
        }

        val tokens = rawQuery.split(Regex("""\s+""")).map { it.trim() }.filter { it.length >= 2 }
        val matchingThreads = if (tokens.isEmpty()) {
            allThreads.take(limit)
        } else {
            allThreads.filter { t ->
                tokens.any { kw ->
                    t.title.contains(kw, ignoreCase = true) ||
                        t.contextSummary.contains(kw, ignoreCase = true)
                }
            }.take(limit)
        }
        val directMsgHits = if (rawQuery.isNotBlank()) {
            val hits = repo.searchAiChatMessages(rawQuery, limit)
            if (hits.isNotEmpty()) hits
            else tokens.flatMap { repo.searchAiChatMessages(it, 6) }.distinctBy { it.id }.take(limit)
        } else {
            emptyList()
        }

        return buildJsonObject {
            put("todayDate", buildAiTodayContext(nowProvider(), strings).isoDate)
            put("totalSavedThreads", allThreads.size)
            putJsonArray("threads") {
                matchingThreads.forEach { t ->
                    val dateStr = Instant.fromEpochMilliseconds(t.updatedAtEpochMs)
                        .toLocalDateTime(tz).date.toString()
                    add(buildJsonObject {
                        put("threadId", t.id)
                        put("title", t.title)
                        put("date", dateStr)
                        put("messageCount", t.messageCount)
                        put("contextSummary", t.contextSummary)
                    })
                }
            }
            if (directMsgHits.isNotEmpty()) {
                putJsonArray("messages") {
                    directMsgHits.forEach { m ->
                        val dateStr = Instant.fromEpochMilliseconds(m.createdAtEpochMs)
                            .toLocalDateTime(tz).date.toString()
                        val parentTitle = threadById[m.threadId]?.title.orEmpty()
                        add(buildJsonObject {
                            put("threadId", m.threadId)
                            if (parentTitle.isNotBlank()) put("threadTitle", parentTitle)
                            put("role", m.role.name.lowercase())
                            put("date", dateStr)
                            put("text", m.text.take(420))
                        })
                    }
                }
            }
        }
    }

    private fun handleShowExerciseVisuals(args: JsonObject, session: KumaAiToolSessionState): JsonElement {
        val rawIds = (args["exerciseIds"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { id -> id.isNotBlank() } }
            ?.distinct()
            ?.take(6)
            .orEmpty()
        if (rawIds.isEmpty()) return errorJson("exerciseIds must be a non-empty array")

        val attachedNames = mutableListOf<String>()
        val missingIds = mutableListOf<String>()
        rawIds.forEach { id ->
            val ex = exerciseRepository.getExerciseById(id)
            val assetRel = ex?.thumbnailUrl?.trim()?.takeIf { it.isNotBlank() }
                ?: ex?.gifUrl?.trim()?.takeIf { it.endsWith(".gif", ignoreCase = true) }
            if (ex != null && assetRel != null) {
                val uri = if (
                    ex.hasLocalCustomMedia ||
                    assetRel.startsWith("/") ||
                    assetRel.startsWith("file://", ignoreCase = true) ||
                    assetRel.startsWith("http://", ignoreCase = true) ||
                    assetRel.startsWith("https://", ignoreCase = true)
                ) {
                    assetRel
                } else {
                    "file:///android_asset/${assetRel.removePrefix("/")}"
                }
                if (!session.assistantImages.contains(uri)) {
                    session.assistantImages.add(uri)
                }
                attachedNames.add(ex.name)
            } else {
                missingIds.add(id)
            }
        }
        return buildJsonObject {
            put("attachedCount", attachedNames.size)
            putJsonArray("attachedExercises") { attachedNames.forEach { add(JsonPrimitive(it)) } }
            if (missingIds.isNotEmpty()) {
                putJsonArray("missingIds") { missingIds.forEach { add(JsonPrimitive(it)) } }
            }
        }
    }

    private fun handleGetProgressPhotos(args: JsonObject, session: KumaAiToolSessionState): JsonElement {
        val repo = progressPhotoRepository ?: return errorJson("Progress photos repository unavailable")
        val limit = (args.intVal("limit") ?: 4).coerceIn(1, 8)
        val attachImages = (args["attachImages"] as? JsonPrimitive)?.booleanOrNull == true
        val photos = repo.photos.value
            .sortedByDescending { it.capturedDateEpochMs }
            .take(limit)
        val tz = TimeZone.currentSystemDefault()
        return buildJsonObject {
            put("count", photos.size)
            putJsonArray("photos") {
                photos.forEachIndexed { idx, photo ->
                    val dateStr = Instant.fromEpochMilliseconds(photo.capturedDateEpochMs)
                        .toLocalDateTime(tz).date.toString()
                    val shouldAttach = attachImages && idx < 4 && photo.imagePath.isNotBlank()
                    if (shouldAttach && !session.assistantImages.contains(photo.imagePath)) {
                        session.assistantImages.add(photo.imagePath)
                    }
                    add(buildJsonObject {
                        put("date", dateStr)
                        photo.bodyweightKg?.let { put("bodyweightKg", it) }
                        photo.waistCm?.let { put("waistCm", it) }
                        photo.chestCm?.let { put("chestCm", it) }
                        photo.armsCm?.let { put("armsCm", it) }
                        if (photo.note.isNotBlank()) put("note", photo.note.take(120))
                        put("attached", shouldAttach)
                    })
                }
            }
        }
    }

    private fun handlePresentNutritionAnalysis(args: JsonObject, session: KumaAiToolSessionState): JsonElement {
        val foodName = args.str("foodName")?.takeIf { it.isNotBlank() } ?: return errorJson("Missing foodName")
        val card = AiNutritionCardData(
            foodName = foodName,
            caloriesKcal = (args.intVal("caloriesKcal") ?: 0).coerceIn(0, 10_000),
            proteinGrams = (args.intVal("proteinGrams") ?: 0).coerceIn(0, 1_000),
            carbsGrams = (args.intVal("carbsGrams") ?: 0).coerceIn(0, 1_500),
            fatGrams = (args.intVal("fatGrams") ?: 0).coerceIn(0, 500),
            summary = args.str("summary").orEmpty()
        )
        session.nutritionCard = card
        return buildJsonObject { put("displayed", true) }
    }

    private fun findExerciseByIdOrPending(exerciseId: String, session: KumaAiToolSessionState): Pair<Exercise?, StageCreateExercisePayload?> {
        exerciseRepository.getExerciseById(exerciseId)?.let { return it to null }
        val stagedCreate = session.stagedOperations.firstOrNull {
            it.actionType == AiActionType.CREATE_EXERCISE && it.id == exerciseId
        }
        if (stagedCreate != null) {
            val dto = runCatching { json.decodeFromString<StageCreateExercisePayload>(stagedCreate.payloadJson) }.getOrNull()
            return null to dto
        }
        return null to null
    }

    private fun handleStageCreateRoutine(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val title = args.str("title")?.trim()?.takeIf { it.isNotBlank() } ?: return errorJson("Routine title cannot be blank")
        val exList = parseExercisesArg(args["exercises"]) ?: return errorJson("exercises must be a non-empty array")
        val missing = exList.filter { item ->
            val (existingEx, pendingDto) = findExerciseByIdOrPending(item.exerciseId, session)
            existingEx == null && pendingDto == null
        }.map { it.exerciseId }
        if (missing.isNotEmpty()) {
            return errorJson("Unknown exerciseId(s): ${missing.joinToString()}. Call search_exercises or stage_create_exercise first.")
        }

        val duration = (args.intVal("estimatedDurationMinutes") ?: 45).coerceIn(10, 180)
        val payload = StageCreateRoutinePayload(
            title = title,
            splitCategory = args.str("splitCategory")?.ifBlank { "Custom" } ?: "Custom",
            muscleFocus = args.str("muscleFocus").orEmpty(),
            estimatedDurationMinutes = duration,
            targetRpeTier = args.str("targetRpeTier")?.ifBlank { "moderate" } ?: "moderate",
            scheduledDays = parseIntList(args["scheduledDays"]).filter { it in 1..7 }.distinct(),
            exercises = exList
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.CREATE_ROUTINE,
            operationKind = AiOperationKind.ADD,
            title = "${strings.createRoutineTitle}: $title",
            subtitle = strings.routineSubtitle(exList.size, duration),
            payloadJson = json.encodeToString(payload),
            previewDetail = buildCreateRoutinePreview(payload, session)
        )
        session.stagedOperations.add(op)
        return buildJsonObject {
            put("status", "DRAFTED_FOR_USER_REVIEW")
            put("operationId", op.id)
            put("pendingRoutineId", op.id)
            put("title", op.title)
        }
    }

    private fun handleStageUpdateRoutine(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val routineId = args.str("routineId") ?: return errorJson("Missing routineId")
        val existing = routineRepository.getRoutineById(routineId) ?: return errorJson("Routine not found: $routineId")
        val exercises = args["exercises"]?.let { elem ->
            val parsed = parseExercisesArg(elem, existing.effectiveConfigs) ?: return errorJson("Invalid exercises array")
            val missing = parsed.filter { item ->
                val (ex, pending) = findExerciseByIdOrPending(item.exerciseId, session)
                ex == null && pending == null
            }.map { it.exerciseId }
            if (missing.isNotEmpty()) return errorJson("Unknown exerciseId(s): ${missing.joinToString()}")
            parsed
        }
        val payload = StageUpdateRoutinePayload(
            routineId = routineId,
            title = args.str("title"),
            splitCategory = args.str("splitCategory"),
            muscleFocus = args.str("muscleFocus"),
            estimatedDurationMinutes = args.intVal("estimatedDurationMinutes")?.coerceIn(10, 180),
            scheduledDays = args["scheduledDays"]?.let { parseIntList(it).filter { d -> d in 1..7 }.distinct() },
            exercises = exercises
        )
        val beforeTitle = existing.localizedTitle(strings)
        val targetTitle = payload.title ?: beforeTitle
        val preview = buildUpdateRoutinePreview(existing, payload, beforeTitle, targetTitle, session)
        val countInfo = exercises?.let { strings.exerciseCountLabel(it.size) } ?: strings.editRoutineTitle
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.UPDATE_ROUTINE,
            operationKind = AiOperationKind.UPDATE,
            title = "${strings.editRoutineTitle}: $targetTitle",
            subtitle = countInfo,
            payloadJson = json.encodeToString(payload),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageDeleteRoutine(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val routineId = args.str("routineId") ?: return errorJson("Missing routineId")
        val existing = routineRepository.getRoutineById(routineId) ?: return errorJson("Routine not found: $routineId")
        val existingTitle = existing.localizedTitle(strings)
        val beforeItems = existing.effectiveConfigs.map { it.toPreviewItem() }
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.DELETE_ROUTINE,
            operationKind = AiOperationKind.DELETE,
            title = "${strings.deleteRoutineContentDesc}: $existingTitle",
            subtitle = strings.exerciseCountLabel(existing.effectiveConfigs.size),
            payloadJson = json.encodeToString(StageIdPayload(routineId)),
            previewDetail = AiOperationPreviewDetail(
                routineId = routineId,
                beforeRoutineName = existingTitle,
                beforeSplitCategory = existing.splitCategory,
                beforeDurationMinutes = existing.estimatedDurationMinutes,
                beforeScheduledDays = existing.scheduledDays,
                exerciseDiffs = beforeItems.map { AiExerciseDiffEntry(AiExerciseDiffStatus.REMOVED, before = it) }
            )
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageScheduleWorkout(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val routineId = args.str("routineId") ?: return errorJson("Missing routineId")
        val dateStr = args.str("scheduledDate") ?: return errorJson("Missing scheduledDate")
        val parsedDate = try { LocalDate.parse(dateStr) } catch (_: Exception) {
            return errorJson("Invalid date format '$dateStr'. Expected YYYY-MM-DD.")
        }
        val existingRoutine = routineRepository.getRoutineById(routineId)
        val matchedStagedCreate = session.stagedOperations
            .firstOrNull { it.actionType == AiActionType.CREATE_ROUTINE && it.id == routineId }
            ?: session.stagedOperations.lastOrNull { it.actionType == AiActionType.CREATE_ROUTINE }
        val stagedRoutineTitle = matchedStagedCreate?.let {
            try { json.decodeFromString<StageCreateRoutinePayload>(it.payloadJson).title } catch (_: Exception) { null }
        }
        val titleSnapshot = existingRoutine?.localizedTitle(strings) ?: stagedRoutineTitle
            ?: return errorJson("Routine not found: $routineId. Create or query a routine first.")

        val payload = StageScheduleWorkoutPayload(
            routineId = routineId,
            scheduledDate = parsedDate.toString(),
            notes = args.str("notes")
        )
        val preview = AiOperationPreviewDetail(
            routineId = routineId,
            routineName = titleSnapshot,
            fieldChanges = buildList {
                add(AiFieldChangePreview("routine_name", afterValue = titleSnapshot))
                add(AiFieldChangePreview("schedule_date", afterValue = parsedDate.toString()))
                payload.notes?.takeIf { it.isNotBlank() }?.let { note ->
                    add(AiFieldChangePreview("notes", afterValue = note))
                }
            }
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.SCHEDULE_WORKOUT,
            operationKind = AiOperationKind.ADD,
            title = "${strings.scheduleRoutineTitle}: $parsedDate",
            subtitle = titleSnapshot,
            payloadJson = json.encodeToString(payload),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageCancelOrDeleteSchedule(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val eventId = args.str("eventId") ?: return errorJson("Missing eventId")
        val event = workoutScheduleRepository.events.value.find { it.id == eventId }
            ?: return errorJson("Schedule event not found: $eventId")
        val deletePerm = (args["deletePermanently"] as? JsonPrimitive)?.booleanOrNull == true
        val preview = AiOperationPreviewDetail(
            routineName = event.routineTitleSnapshot,
            fieldChanges = listOf(
                AiFieldChangePreview("routine_name", afterValue = event.routineTitleSnapshot),
                AiFieldChangePreview("schedule_date", afterValue = event.scheduledDate),
                AiFieldChangePreview(
                    fieldKey = "event_status",
                    beforeValue = event.status.name,
                    afterValue = if (deletePerm) "DELETED" else "CANCELLED"
                )
            )
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = if (deletePerm) AiActionType.DELETE_SCHEDULE else AiActionType.CANCEL_SCHEDULE,
            operationKind = if (deletePerm) AiOperationKind.DELETE else AiOperationKind.UPDATE,
            title = "${if (deletePerm) strings.deleteSchedule else strings.cancelSchedule}: ${event.scheduledDate}",
            subtitle = event.routineTitleSnapshot,
            payloadJson = json.encodeToString(StageCancelOrDeleteSchedulePayload(eventId, deletePerm)),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageStartMesocycle(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val name = args.str("name")?.trim()?.takeIf { it.isNotBlank() } ?: return errorJson("Missing mesocycle name")
        val weeks = (args.intVal("totalWeeks") ?: 5).coerceIn(2, 16)
        val deload = (args.intVal("deloadWeek") ?: weeks).coerceIn(2, weeks)
        val payload = StageStartMesocyclePayload(
            name = name,
            totalWeeks = weeks,
            deloadWeek = deload,
            notes = args.str("notes").orEmpty()
        )
        val beforeMeso = mesocycleRepository.activeMesocycle.value
        val preview = AiOperationPreviewDetail(
            fieldChanges = buildList {
                add(AiFieldChangePreview("routine_name", beforeValue = beforeMeso?.name, afterValue = name))
                add(
                    AiFieldChangePreview(
                        fieldKey = "weeks",
                        beforeValue = beforeMeso?.totalWeeks?.toString(),
                        afterValue = weeks.toString()
                    )
                )
                add(
                    AiFieldChangePreview(
                        fieldKey = "deload_week",
                        beforeValue = beforeMeso?.deloadWeek?.toString(),
                        afterValue = deload.toString()
                    )
                )
                if (payload.notes.isNotBlank()) {
                    add(AiFieldChangePreview("notes", afterValue = payload.notes))
                }
            }
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.START_MESOCYCLE,
            operationKind = AiOperationKind.ADD,
            title = name,
            subtitle = "${strings.mesocycleWeekShort(weeks)} · ${strings.phaseDeload}: ${strings.mesocycleWeekShort(deload)}",
            payloadJson = json.encodeToString(payload),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageLogBodyweight(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val weightKg = args.doubleVal("weightKg")
            ?: return errorJson("Missing weightKg")
        if (weightKg !in 20.0..400.0) return errorJson("weightKg out of realistic range (20..400)")
        val beforeWeight = settingsRepository.settings.value.profile.bodyweightKg
        val preview = AiOperationPreviewDetail(
            fieldChanges = listOf(
                AiFieldChangePreview(
                    fieldKey = "bodyweight",
                    beforeValue = beforeWeight?.let { "$it kg" },
                    afterValue = "$weightKg kg",
                    beforeWeightKg = beforeWeight,
                    afterWeightKg = weightKg
                )
            )
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.LOG_BODYWEIGHT,
            operationKind = AiOperationKind.UPDATE,
            title = "${strings.bodyWeightMeasureLabel}: $weightKg ${strings.unitKg}",
            subtitle = strings.profileTitle,
            payloadJson = json.encodeToString(StageLogBodyweightPayload(weightKg)),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageUpdateGoal(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val goalRaw = args.str("goal") ?: return errorJson("Missing goal")
        val goal = TrainingGoal.entries.firstOrNull { it.name.equals(goalRaw, ignoreCase = true) }
            ?: return errorJson("Invalid goal '$goalRaw'. Allowed: HYPERTROPHY, STRENGTH, ENDURANCE, FAT_LOSS, GENERAL")
        val beforeGoal = settingsRepository.settings.value.profile.goal
        val preview = AiOperationPreviewDetail(
            fieldChanges = listOf(
                AiFieldChangePreview(
                    fieldKey = "goal",
                    beforeValue = beforeGoal?.name ?: "",
                    afterValue = goal.name
                )
            )
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.UPDATE_TRAINING_GOAL,
            operationKind = AiOperationKind.UPDATE,
            title = "${strings.trainingGoalTitle}: ${goal.label(strings)}",
            subtitle = strings.profileTitle,
            payloadJson = json.encodeToString(StageUpdateGoalPayload(goal)),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageAddExerciseToActiveWorkout(
        args: JsonObject,
        session: KumaAiToolSessionState
    ): JsonElement {
        if (workoutRepository.activeWorkout.value == null) {
            return errorJson("No active workout session running.")
        }
        val exerciseId = args.str("exerciseId") ?: return errorJson("Missing exerciseId")
        val (existingExercise, pendingExercise) = findExerciseByIdOrPending(exerciseId, session)
        val resolvedName = existingExercise?.name ?: pendingExercise?.name
            ?: return errorJson("Unknown exerciseId: $exerciseId")
        val resolvedPrimary = existingExercise?.primaryMuscle ?: pendingExercise!!.primaryMuscle
        val resolvedEquipment = existingExercise?.equipment ?: pendingExercise!!.equipment
        val defaultSets = settingsRepository.settings.value.logging.defaultSetCount.coerceIn(1, 10)
        val item = AiExercisePreviewItem(
            exerciseId = exerciseId,
            name = resolvedName,
            primaryMuscleCode = resolvedPrimary.name,
            equipmentCode = resolvedEquipment.name,
            sets = defaultSets,
            reps = 10,
            restSeconds = settingsRepository.settings.value.logging.restTimerDefaultSec
        )
        val preview = AiOperationPreviewDetail(
            routineName = workoutRepository.activeWorkout.value?.title.orEmpty(),
            exerciseDiffs = listOf(AiExerciseDiffEntry(AiExerciseDiffStatus.ADDED, after = item)),
            updatedExercises = listOf(item),
            fieldChanges = listOf(
                AiFieldChangePreview("exercise", afterValue = resolvedName),
                AiFieldChangePreview("category", afterValue = resolvedPrimary.name),
                AiFieldChangePreview("equipment", afterValue = resolvedEquipment.name)
            )
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.ADD_EXERCISE_TO_ACTIVE_WORKOUT,
            operationKind = AiOperationKind.ADD,
            title = resolvedName,
            subtitle = workoutRepository.activeWorkout.value?.title.orEmpty(),
            payloadJson = json.encodeToString(StageIdPayload(exerciseId)),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageUpdateAiPreferences(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val note = args.str("preferencesNote")?.trim() ?: return errorJson("Missing preferencesNote")
        val beforeNote = settingsRepository.settings.value.ai.preferencesNote.trim().takeIf { it.isNotBlank() }
        val preview = AiOperationPreviewDetail(
            fieldChanges = listOf(
                AiFieldChangePreview(
                    fieldKey = "notes",
                    beforeValue = beforeNote,
                    afterValue = note
                )
            )
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.UPDATE_AI_PREFERENCES,
            operationKind = AiOperationKind.UPDATE,
            title = note.take(64),
            subtitle = strings.aiPreferencesLabel,
            payloadJson = json.encodeToString(StageTextPayload(note)),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleRememberFact(args: JsonObject): JsonElement {
        val repo = databaseRepo ?: return errorJson("Memory database unavailable")
        val content = args.str("content")?.trim()?.takeIf { it.isNotBlank() }
            ?: return errorJson("Memory content cannot be blank")
        val catRaw = args.str("category")?.uppercase()
        val category = AiMemoryCategory.entries.firstOrNull { it.name == catRaw } ?: AiMemoryCategory.FACT
        val importance = (args.intVal("importance") ?: 4).coerceIn(1, 5)
        val keywords = args.str("keywords")?.trim().orEmpty()
        val now = currentEpochMillis()

        val existing = repo.getActiveAiMemories(50).firstOrNull {
            it.content.equals(content, ignoreCase = true)
        }
        val entry = if (existing != null) {
            existing.copy(
                category = category,
                keywords = keywords.ifBlank { existing.keywords },
                importance = maxOf(existing.importance, importance),
                updatedAtEpochMs = now
            )
        } else {
            AiMemoryEntry(
                id = IdGenerator.nextId("aimem"),
                category = category,
                content = content,
                keywords = keywords,
                importance = importance,
                isActive = true,
                hitCount = 0,
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )
        }
        repo.saveAiMemory(entry)
        val verified = repo.getActiveAiMemories(50).any { it.id == entry.id }
        repo.saveAiAuditLog(
            AiAuditLogEntry(
                id = IdGenerator.nextId("aiaudit"),
                actionName = "remember_fact",
                riskLevel = AiActionRiskLevel.SAFE_WRITE,
                outcome = if (verified) "VERIFIED" else "FAILED",
                detail = entry.content.take(160),
                createdAtEpochMs = now
            )
        )
        return buildJsonObject {
            put("saved", true)
            put("verified", verified)
            put("memoryId", entry.id)
            put("category", entry.category.name)
            put("content", entry.content)
        }
    }

    private fun handleRecallMemories(args: JsonObject): JsonElement {
        val repo = databaseRepo ?: return buildJsonObject {
            put("count", 0)
            putJsonArray("memories") {}
        }
        val query = args.str("query").orEmpty()
        val categoryFilter = args.str("category")?.uppercase()?.let { raw ->
            AiMemoryCategory.entries.firstOrNull { it.name == raw }
        }
        val limit = (args.intVal("limit") ?: 12).coerceIn(1, 30)
        val rawMatches = if (query.isBlank()) {
            repo.getActiveAiMemories(limit * 2)
        } else {
            val direct = repo.searchAiMemories(query, limit * 2)
            if (direct.isNotEmpty()) direct
            else {
                val tokens = query.split(Regex("""\s+""")).filter { it.length >= 2 }
                tokens.flatMap { repo.searchAiMemories(it, 10) }.distinctBy { it.id }
            }
        }
        val filtered = rawMatches
            .filter { categoryFilter == null || it.category == categoryFilter }
            .take(limit)
        filtered.forEach { repo.bumpAiMemoryHit(it.id) }
        return buildJsonObject {
            put("count", filtered.size)
            putJsonArray("memories") {
                filtered.forEach { m ->
                    add(buildJsonObject {
                        put("memoryId", m.id)
                        put("category", m.category.name)
                        put("importance", m.importance)
                        put("content", m.content)
                        if (m.keywords.isNotBlank()) put("keywords", m.keywords)
                    })
                }
            }
        }
    }

    private fun handleForgetMemory(args: JsonObject): JsonElement {
        val repo = databaseRepo ?: return errorJson("Memory database unavailable")
        val targetId = args.str("memoryId")
        val query = args.str("query")
        val toDeactivate = when {
            targetId != null -> repo.getActiveAiMemories(60).filter { it.id == targetId }
            !query.isNullOrBlank() -> repo.searchAiMemories(query, 5)
            else -> return errorJson("Provide memoryId or query")
        }
        if (toDeactivate.isEmpty()) {
            return errorJson("No matching active memory found")
        }
        toDeactivate.forEach { repo.deactivateAiMemory(it.id) }
        val activeAfter = repo.getActiveAiMemories(60).map { it.id }.toSet()
        val verifiedCount = toDeactivate.count { it.id !in activeAfter }
        return buildJsonObject {
            put("deactivatedCount", verifiedCount)
            put("verified", verifiedCount == toDeactivate.size)
        }
    }

    private fun handleStageCreateProgram(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val name = args.str("name")?.trim() ?: return errorJson("Missing program name")
        val description = args.str("description")?.trim().orEmpty()
        val categoryRaw = args.str("category")?.uppercase()
        val category = TrainingGoal.entries.firstOrNull { it.name == categoryRaw } ?: TrainingGoal.HYPERTROPHY
        val activeDays = parseIntList(args["activeDays"]).filter { it in 1..7 }.distinct().sorted()
            .ifEmpty { listOf(1, 3, 5) }
        val setActive = (args["setActive"] as? JsonPrimitive)?.booleanOrNull ?: true
        val payload = StageCreateProgramPayload(
            name = name,
            description = description,
            category = category,
            activeDays = activeDays,
            setActive = setActive
        )
        val preview = buildCreateProgramPreview(payload, strings)
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.CREATE_PROGRAM,
            operationKind = AiOperationKind.ADD,
            title = name,
            subtitle = category.label(strings),
            payloadJson = json.encodeToString(payload),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return buildJsonObject {
            put("status", "DRAFTED_FOR_USER_REVIEW")
            put("operationId", op.id)
            put("pendingProgramId", op.id)
            put("title", op.title)
        }
    }

    private fun handleStageCreateExercise(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val name = args.str("name")?.trim() ?: return errorJson("Missing exercise name")
        val muscleRaw = args.str("primaryMuscle")?.uppercase()
        val primaryMuscle = MuscleGroup.entries.firstOrNull { it.name == muscleRaw }
            ?: return errorJson("Invalid primaryMuscle")
        val equipRaw = args.str("equipment")?.uppercase()
        val equipment = Equipment.entries.firstOrNull { it.name == equipRaw } ?: Equipment.OTHER
        val secondary = (args["secondaryMuscles"] as? JsonArray)
            ?.mapNotNull { el ->
                val raw = (el as? JsonPrimitive)?.contentOrNull?.uppercase()
                MuscleGroup.entries.firstOrNull { it.name == raw }
            }
            ?.distinct()
            .orEmpty()
        val loggingType = args.str("loggingType")
            ?.trim()
            ?.uppercase()
            ?.let { raw -> runCatching { ExerciseLoggingType.valueOf(raw) }.getOrNull() }
            ?: ExerciseLoggingType.REPS
        val payload = StageCreateExercisePayload(
            name = name,
            primaryMuscle = primaryMuscle,
            equipment = equipment,
            secondaryMuscles = secondary,
            loggingType = loggingType
        )
        val preview = AiOperationPreviewDetail(
            fieldChanges = listOf(
                AiFieldChangePreview("exercise", afterValue = name),
                AiFieldChangePreview("category", afterValue = primaryMuscle.label(strings)),
                AiFieldChangePreview("equipment", afterValue = equipment.label(strings))
            )
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.CREATE_EXERCISE,
            operationKind = AiOperationKind.ADD,
            title = name,
            subtitle = primaryMuscle.name,
            payloadJson = json.encodeToString(payload),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return buildJsonObject {
            put("status", "DRAFTED_FOR_USER_REVIEW")
            put("operationId", op.id)
            put("pendingExerciseId", op.id)
            put("title", op.title)
        }
    }

    private fun handleStageSaveExerciseNote(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val exerciseId = args.str("exerciseId") ?: return errorJson("Missing exerciseId")
        val note = args.str("note")?.trim() ?: return errorJson("Missing note")
        val (existingEx, pendingDto) = findExerciseByIdOrPending(exerciseId, session)
        val exName = existingEx?.name ?: pendingDto?.name
            ?: return errorJson("Exercise not found: $exerciseId")
        val resolvedId = existingEx?.id ?: exerciseId
        val payload = StageSaveExerciseNotePayload(exerciseId = resolvedId, note = note)
        val beforeNote = existingEx?.pinnedNote?.trim()?.takeIf { it.isNotBlank() }
        val preview = AiOperationPreviewDetail(
            fieldChanges = listOf(
                AiFieldChangePreview("exercise", afterValue = exName),
                AiFieldChangePreview("notes", beforeValue = beforeNote, afterValue = note)
            )
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.SAVE_EXERCISE_NOTE,
            operationKind = AiOperationKind.UPDATE,
            title = exName,
            subtitle = strings.aiPreviewFieldNotes,
            payloadJson = json.encodeToString(payload),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageUpdateProgram(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val programId = args.str("programId") ?: return errorJson("Missing programId")
        val existing = trainingProgramRepository.getProgramById(programId)
            ?: return errorJson("Program not found: $programId")
        val newName = args.str("name")?.trim()?.takeIf { it.isNotBlank() }
        val newDesc = args.str("description")?.trim()
        val catRaw = args.str("category")?.uppercase()
        val newCat = catRaw?.let { raw ->
            TrainingGoal.entries.firstOrNull { it.name == raw }
                ?: return errorJson("Invalid category: $raw")
        }
        val newDays = args["activeDays"]?.let { el ->
            parseIntList(el).filter { it in 1..7 }.distinct().sorted().ifEmpty { null }
        }
        val setActive = (args["setActive"] as? JsonPrimitive)?.booleanOrNull == true
        val payload = StageUpdateProgramPayload(
            programId = programId,
            name = newName,
            description = newDesc,
            category = newCat,
            activeDays = newDays,
            setActive = setActive
        )
        val targetName = newName ?: existing.name
        val preview = AiOperationPreviewDetail(
            routineName = targetName,
            scheduledDays = newDays ?: existing.activeDays,
            fieldChanges = buildList {
                add(AiFieldChangePreview("routine_name", beforeValue = existing.name, afterValue = targetName))
                val targetCat = newCat ?: existing.category
                if (newCat != null) {
                    add(AiFieldChangePreview("goal", beforeValue = existing.category.name, afterValue = targetCat.name))
                }
                if (newDays != null) {
                    add(AiFieldChangePreview("scheduled_days", beforeValue = existing.activeDays.joinToString(","), afterValue = newDays.joinToString(",")))
                }
                if (!newDesc.isNullOrBlank()) {
                    add(AiFieldChangePreview("notes", beforeValue = existing.description.takeIf { it.isNotBlank() }, afterValue = newDesc))
                }
            }
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.UPDATE_PROGRAM,
            operationKind = AiOperationKind.UPDATE,
            title = "${strings.aiActionUpdateProgram}: $targetName",
            subtitle = (newCat ?: existing.category).label(strings),
            payloadJson = json.encodeToString(payload),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageRescheduleWorkout(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val eventId = args.str("eventId") ?: return errorJson("Missing eventId")
        val dateStr = args.str("scheduledDate") ?: return errorJson("Missing scheduledDate")
        val parsedDate = try { LocalDate.parse(dateStr) } catch (_: Exception) {
            return errorJson("Invalid date '$dateStr'. Expected YYYY-MM-DD.")
        }
        val existing = workoutScheduleRepository.events.value.find { it.id == eventId }
            ?: return errorJson("Schedule event not found: $eventId")
        val notes = args.str("notes")
        val payload = StageRescheduleWorkoutPayload(
            eventId = eventId,
            scheduledDate = parsedDate.toString(),
            notes = notes
        )
        val preview = AiOperationPreviewDetail(
            routineName = existing.routineTitleSnapshot,
            fieldChanges = buildList {
                add(AiFieldChangePreview("routine_name", afterValue = existing.routineTitleSnapshot))
                add(AiFieldChangePreview("schedule_date", beforeValue = existing.scheduledDate, afterValue = parsedDate.toString()))
                if (!notes.isNullOrBlank()) {
                    add(AiFieldChangePreview("notes", beforeValue = existing.notes, afterValue = notes))
                }
            }
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.RESCHEDULE_WORKOUT,
            operationKind = AiOperationKind.UPDATE,
            title = "${strings.aiActionRescheduleWorkout}: $parsedDate",
            subtitle = existing.routineTitleSnapshot,
            payloadJson = json.encodeToString(payload),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageUpdateMesocycle(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val actionRaw = args.str("action")?.uppercase() ?: return errorJson("Missing action")
        if (actionRaw !in setOf("ADVANCE_WEEK", "TOGGLE_DELOAD", "COMPLETE")) {
            return errorJson("Invalid action '$actionRaw'. Use ADVANCE_WEEK, TOGGLE_DELOAD, or COMPLETE.")
        }
        val active = mesocycleRepository.activeMesocycle.value
            ?: return errorJson("No active mesocycle block to update.")
        val forceDeload = (args["forceDeloadActive"] as? JsonPrimitive)?.booleanOrNull
        val payload = StageUpdateMesocyclePayload(action = actionRaw, forceDeloadActive = forceDeload)
        val title = when (actionRaw) {
            "ADVANCE_WEEK" -> "${strings.aiActionAdvanceMesocycle}: ${active.name}"
            "TOGGLE_DELOAD" -> "${strings.aiActionToggleDeload}: ${active.name}"
            else -> "${active.name} (${strings.aiTaskStatusCompleted})"
        }
        val preview = AiOperationPreviewDetail(
            fieldChanges = buildList {
                add(AiFieldChangePreview("routine_name", afterValue = active.name))
                when (actionRaw) {
                    "ADVANCE_WEEK" -> add(
                        AiFieldChangePreview(
                            fieldKey = "weeks",
                            beforeValue = active.currentWeek.toString(),
                            afterValue = (active.currentWeek + 1).coerceAtMost(active.totalWeeks).toString()
                        )
                    )
                    "TOGGLE_DELOAD" -> add(
                        AiFieldChangePreview(
                            fieldKey = "notes",
                            afterValue = if (forceDeload ?: !active.isDeloadActive) strings.phaseDeload else active.name
                        )
                    )
                    else -> add(AiFieldChangePreview("notes", afterValue = strings.aiTaskStatusCompleted))
                }
            }
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.UPDATE_MESOCYCLE,
            operationKind = AiOperationKind.UPDATE,
            title = title,
            subtitle = active.name,
            payloadJson = json.encodeToString(payload),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageStartWorkout(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val routineId = args.str("routineId")
        val routine = routineId?.let {
            routineRepository.getRoutineById(it)
                ?: return errorJson("Routine not found: $it")
        }
        val customTitle = args.str("title")?.trim()
        val displayTitle = routine?.localizedTitle(strings) ?: customTitle?.ifBlank { null } ?: strings.freestyleWorkoutName
        val payload = StageStartWorkoutPayload(routineId = routine?.id, title = displayTitle)
        val preview = AiOperationPreviewDetail(
            routineId = routine?.id,
            routineName = displayTitle,
            fieldChanges = listOf(AiFieldChangePreview("routine_name", afterValue = displayTitle))
        )
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.START_WORKOUT_SESSION,
            operationKind = AiOperationKind.ADD,
            title = "${strings.aiActionStartWorkout}: $displayTitle",
            subtitle = strings.aiStepStartingWorkout,
            payloadJson = json.encodeToString(payload),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    private fun handleStageLogReadiness(
        args: JsonObject,
        session: KumaAiToolSessionState,
        strings: AppStrings
    ): JsonElement {
        val sleep = (args.intVal("sleep") ?: return errorJson("Missing sleep")).coerceIn(1, 5)
        val soreness = (args.intVal("soreness") ?: return errorJson("Missing soreness")).coerceIn(1, 5)
        val energy = (args.intVal("energy") ?: return errorJson("Missing energy")).coerceIn(1, 5)
        val stress = (args.intVal("stress") ?: return errorJson("Missing stress")).coerceIn(1, 5)
        val notes = args.str("notes")?.trim().orEmpty()
        val payload = StageLogReadinessPayload(
            sleep = sleep,
            soreness = soreness,
            energy = energy,
            stress = stress,
            notes = notes
        )
        val preview = buildLogReadinessPreview(payload, strings)
        val (pct, _) = DailyReadinessCheckIn.calculate(sleep, soreness, energy, stress)
        val op = AiProposedOperation(
            id = IdGenerator.nextId("aiop"),
            actionType = AiActionType.LOG_READINESS,
            operationKind = AiOperationKind.ADD,
            title = "${strings.dailyReadinessTitle} ($pct%)",
            subtitle = notes.ifBlank { "${sleep}/5 · ${soreness}/5 · ${energy}/5 · ${stress}/5" },
            payloadJson = json.encodeToString(payload),
            previewDetail = preview
        )
        session.stagedOperations.add(op)
        return stagedAck(op)
    }

    fun riskLevelForOperation(op: AiProposedOperation, totalBatchOps: Int = 1): AiActionRiskLevel {
        if (totalBatchOps > 6) return AiActionRiskLevel.CONFIRM_DESTRUCTIVE
        return when (op.actionType) {
            AiActionType.DELETE_ROUTINE,
            AiActionType.DELETE_SCHEDULE,
            AiActionType.CANCEL_SCHEDULE,
            AiActionType.UPDATE_AI_PREFERENCES -> AiActionRiskLevel.CONFIRM_DESTRUCTIVE
            AiActionType.START_WORKOUT_SESSION -> {
                if (workoutRepository.activeWorkout.value != null) {
                    AiActionRiskLevel.CONFIRM_DESTRUCTIVE
                } else {
                    AiActionRiskLevel.SAFE_WRITE
                }
            }
            else -> AiActionRiskLevel.SAFE_WRITE
        }
    }

    fun requiresExplicitConfirmation(operations: List<AiProposedOperation>): Boolean {
        return operations.any { riskLevelForOperation(it, operations.size) == AiActionRiskLevel.CONFIRM_DESTRUCTIVE }
    }

    fun commitProposal(proposal: AiActionProposal, strings: AppStrings? = null): Pair<Boolean, String> {
        val result = commitProposalWithSummary(proposal = proposal, strings = strings)
        return result.success to result.detail
    }

    fun commitProposalWithSummary(
        proposal: AiActionProposal,
        threadId: String = "",
        strings: AppStrings? = null,
        goalTitle: String = proposal.summary.ifBlank { proposal.operations.firstOrNull()?.title.orEmpty() }
    ): CommitExecutionResult {
        val taskId = IdGenerator.nextId("aitask")
        val cleanGoal = goalTitle.take(120).ifBlank { "Agent Task" }
        if (proposal.operations.isEmpty()) {
            val emptySummary = AiTaskExecutionSummary(
                taskId = taskId,
                goal = cleanGoal,
                status = AiTaskStatus.FAILED,
                errorMessage = strings?.aiCommitErrorGeneric ?: "No operations"
            )
            return CommitExecutionResult(false, emptySummary.errorMessage.orEmpty(), emptySummary)
        }
        var lastCreatedRoutineId: String? = null
        var createdProgramId: String? = null
        val createdRoutinesByOpId = mutableMapOf<String, String>()
        val createdExercisesByOpId = mutableMapOf<String, String>()
        val appliedTitles = mutableListOf<String>()
        val stepStates = proposal.operations.mapIndexed { idx, op ->
            AiTaskStepState(
                stepNumber = idx + 1,
                title = op.title,
                actionName = op.actionType.name,
                status = AiTaskStatus.PENDING
            )
        }.toMutableList()

        return try {
            // Pre-validate all operations before mutating any repository so batches remain atomic
            var pendingRoutineCreates = 0
            val pendingCreateRoutineOpIds = mutableSetOf<String>()
            val pendingCreateExerciseOpIds = mutableSetOf<String>()
            proposal.operations.forEach { op ->
                when (op.actionType) {
                    AiActionType.CREATE_EXERCISE -> {
                        val dto = json.decodeFromString<StageCreateExercisePayload>(op.payloadJson)
                        require(dto.name.isNotBlank()) { "Exercise name required" }
                        pendingCreateExerciseOpIds.add(op.id)
                    }
                    AiActionType.CREATE_ROUTINE -> {
                        val dto = json.decodeFromString<StageCreateRoutinePayload>(op.payloadJson)
                        val validCount = dto.exercises.count {
                            exerciseRepository.getExerciseById(it.exerciseId) != null || it.exerciseId in pendingCreateExerciseOpIds
                        }
                        require(validCount > 0) {
                            strings?.aiCommitErrorNoValidExercises ?: "No valid exercises in routine ${dto.title}"
                        }
                        pendingRoutineCreates++
                        pendingCreateRoutineOpIds.add(op.id)
                    }
                    AiActionType.UPDATE_ROUTINE -> {
                        val dto = json.decodeFromString<StageUpdateRoutinePayload>(op.payloadJson)
                        routineRepository.getRoutineById(dto.routineId)
                            ?: throw IllegalStateException(strings?.aiCommitErrorRoutineMissing ?: "Routine no longer exists")
                        dto.exercises?.let { list ->
                            val validCount = list.count {
                                exerciseRepository.getExerciseById(it.exerciseId) != null || it.exerciseId in pendingCreateExerciseOpIds
                            }
                            require(validCount > 0) {
                                strings?.aiCommitErrorNoValidExercises ?: "No valid exercises in routine update"
                            }
                        }
                    }
                    AiActionType.SCHEDULE_WORKOUT -> {
                        val dto = json.decodeFromString<StageScheduleWorkoutPayload>(op.payloadJson)
                        val hasRoutine = routineRepository.getRoutineById(dto.routineId) != null ||
                            dto.routineId in pendingCreateRoutineOpIds ||
                            pendingRoutineCreates > 0
                        require(hasRoutine) {
                            strings?.aiCommitErrorRoutineMissing ?: "Routine not found for scheduling"
                        }
                        LocalDate.parse(dto.scheduledDate)
                    }
                    AiActionType.RESCHEDULE_WORKOUT -> {
                        val dto = json.decodeFromString<StageRescheduleWorkoutPayload>(op.payloadJson)
                        check(workoutScheduleRepository.events.value.any { it.id == dto.eventId }) {
                            strings?.aiCommitErrorGeneric ?: "Scheduled event not found"
                        }
                        LocalDate.parse(dto.scheduledDate)
                    }
                    AiActionType.ADD_EXERCISE_TO_ACTIVE_WORKOUT -> {
                        val dto = json.decodeFromString<StageIdPayload>(op.payloadJson)
                        check(workoutRepository.activeWorkout.value != null) {
                            strings?.aiCommitErrorNoActiveWorkout ?: "No active workout session"
                        }
                        require(exerciseRepository.getExerciseById(dto.id) != null || dto.id in pendingCreateExerciseOpIds) {
                            strings?.aiCommitErrorGeneric ?: "Exercise not found"
                        }
                    }
                    AiActionType.START_WORKOUT_SESSION -> {
                        val dto = json.decodeFromString<StageStartWorkoutPayload>(op.payloadJson)
                        dto.routineId?.let { rid ->
                            val hasRoutine = routineRepository.getRoutineById(rid) != null ||
                                rid in pendingCreateRoutineOpIds ||
                                pendingRoutineCreates > 0
                            require(hasRoutine) { strings?.aiCommitErrorRoutineMissing ?: "Routine not found" }
                        }
                    }
                    AiActionType.DELETE_ROUTINE -> {
                        json.decodeFromString<StageIdPayload>(op.payloadJson)
                    }
                    AiActionType.CANCEL_SCHEDULE,
                    AiActionType.DELETE_SCHEDULE -> {
                        val dto = json.decodeFromString<StageCancelOrDeleteSchedulePayload>(op.payloadJson)
                        check(workoutScheduleRepository.events.value.any { it.id == dto.eventId }) {
                            strings?.aiCommitErrorGeneric ?: "Scheduled event not found"
                        }
                    }
                    AiActionType.START_MESOCYCLE -> {
                        json.decodeFromString<StageStartMesocyclePayload>(op.payloadJson)
                    }
                    AiActionType.UPDATE_MESOCYCLE -> {
                        json.decodeFromString<StageUpdateMesocyclePayload>(op.payloadJson)
                        check(mesocycleRepository.activeMesocycle.value != null) {
                            strings?.aiCommitErrorGeneric ?: "No active mesocycle"
                        }
                    }
                    AiActionType.LOG_BODYWEIGHT -> {
                        json.decodeFromString<StageLogBodyweightPayload>(op.payloadJson)
                    }
                    AiActionType.UPDATE_TRAINING_GOAL -> {
                        json.decodeFromString<StageUpdateGoalPayload>(op.payloadJson)
                    }
                    AiActionType.UPDATE_AI_PREFERENCES -> {
                        json.decodeFromString<StageTextPayload>(op.payloadJson)
                    }
                    AiActionType.CREATE_PROGRAM -> {
                        val dto = json.decodeFromString<StageCreateProgramPayload>(op.payloadJson)
                        require(dto.name.isNotBlank()) { "Program name required" }
                    }
                    AiActionType.UPDATE_PROGRAM -> {
                        val dto = json.decodeFromString<StageUpdateProgramPayload>(op.payloadJson)
                        check(trainingProgramRepository.getProgramById(dto.programId) != null) {
                            strings?.aiCommitErrorGeneric ?: "Program not found"
                        }
                    }
                    AiActionType.SAVE_EXERCISE_NOTE -> {
                        val dto = json.decodeFromString<StageSaveExerciseNotePayload>(op.payloadJson)
                        require(exerciseRepository.getExerciseById(dto.exerciseId) != null || dto.exerciseId in pendingCreateExerciseOpIds) {
                            strings?.aiCommitErrorGeneric ?: "Exercise not found"
                        }
                    }
                    AiActionType.LOG_READINESS -> {
                        json.decodeFromString<StageLogReadinessPayload>(op.payloadJson)
                    }
                }
            }

            fun resolveExerciseForExec(rawId: String): Exercise? =
                exerciseRepository.getExerciseById(rawId)
                    ?: createdExercisesByOpId[rawId]?.let { exerciseRepository.getExerciseById(it) }

            proposal.operations.forEachIndexed { idx, op ->
                stepStates[idx] = stepStates[idx].copy(status = AiTaskStatus.RUNNING)
                when (op.actionType) {
                    AiActionType.CREATE_PROGRAM -> {
                        val dto = json.decodeFromString<StageCreateProgramPayload>(op.payloadJson)
                        val created = trainingProgramRepository.createProgram(
                            name = dto.name,
                            description = dto.description,
                            category = dto.category,
                            activeDays = dto.activeDays
                        )
                        if (dto.setActive) {
                            trainingProgramRepository.setActiveProgramId(created.id)
                        }
                        check(trainingProgramRepository.getProgramById(created.id) != null) {
                            strings?.aiCommitErrorGeneric ?: "Program save verification failed"
                        }
                        createdProgramId = created.id
                        appliedTitles.add(created.name)
                    }
                    AiActionType.UPDATE_PROGRAM -> {
                        val dto = json.decodeFromString<StageUpdateProgramPayload>(op.payloadJson)
                        val existing = trainingProgramRepository.getProgramById(dto.programId)
                            ?: throw IllegalStateException(strings?.aiCommitErrorGeneric ?: "Program not found")
                        val updated = existing.copy(
                            name = dto.name ?: existing.name,
                            description = dto.description ?: existing.description,
                            category = dto.category ?: existing.category,
                            activeDays = dto.activeDays ?: existing.activeDays,
                            isUserRenamed = dto.name != null || existing.isUserRenamed
                        )
                        trainingProgramRepository.updateProgram(updated)
                        if (dto.setActive) {
                            trainingProgramRepository.setActiveProgramId(updated.id)
                        }
                        val persisted = trainingProgramRepository.getProgramById(updated.id)
                        check(persisted != null && persisted.name == updated.name) {
                            strings?.aiCommitErrorGeneric ?: "Program update verification failed"
                        }
                        appliedTitles.add(persisted.name)
                    }
                    AiActionType.CREATE_EXERCISE -> {
                        val dto = json.decodeFromString<StageCreateExercisePayload>(op.payloadJson)
                        val created = exerciseRepository.addCustomExercise(
                            name = dto.name,
                            primaryMuscle = dto.primaryMuscle,
                            equipment = dto.equipment,
                            secondaryMuscles = dto.secondaryMuscles,
                            loggingType = dto.loggingType
                        )
                        check(exerciseRepository.getExerciseById(created.id) != null) {
                            strings?.aiCommitErrorGeneric ?: "Exercise save verification failed"
                        }
                        createdExercisesByOpId[op.id] = created.id
                        appliedTitles.add(created.name)
                    }
                    AiActionType.SAVE_EXERCISE_NOTE -> {
                        val dto = json.decodeFromString<StageSaveExerciseNotePayload>(op.payloadJson)
                        val ex = resolveExerciseForExec(dto.exerciseId)
                            ?: throw IllegalStateException(strings?.aiCommitErrorGeneric ?: "Exercise not found")
                        exerciseRepository.updatePinnedNote(ex.id, dto.note)
                        check(exerciseRepository.getExerciseById(ex.id)?.pinnedNote == dto.note) {
                            strings?.aiCommitErrorGeneric ?: "Exercise note verification failed"
                        }
                        appliedTitles.add(ex.name)
                    }
                    AiActionType.LOG_READINESS -> {
                        val dto = json.decodeFromString<StageLogReadinessPayload>(op.payloadJson)
                        val checkIn = dailyReadinessRepository.recordCheckIn(
                            sleep = dto.sleep,
                            soreness = dto.soreness,
                            energy = dto.energy,
                            stress = dto.stress,
                            notes = dto.notes
                        )
                        check(dailyReadinessRepository.getCheckInForDate(checkIn.dateString)?.id == checkIn.id) {
                            strings?.aiCommitErrorGeneric ?: "Readiness save verification failed"
                        }
                        appliedTitles.add("${strings?.dailyReadinessTitle ?: "Daily Readiness"} (${checkIn.overallPercentage}%)")
                    }
                    AiActionType.CREATE_ROUTINE -> {
                        val dto = json.decodeFromString<StageCreateRoutinePayload>(op.payloadJson)
                        val configs = dto.exercises.mapNotNull { item ->
                            val ex = resolveExerciseForExec(item.exerciseId) ?: return@mapNotNull null
                            item.toRoutineExerciseConfig(ex)
                        }
                        require(configs.isNotEmpty()) {
                            strings?.aiCommitErrorNoValidExercises ?: "No valid exercises in routine ${dto.title}"
                        }
                        val routineId = IdGenerator.routineId(dto.title)
                        val blueprint = RoutineBlueprint(
                            id = routineId,
                            programId = createdProgramId ?: trainingProgramRepository.activeProgram.id,
                            title = dto.title,
                            splitCategory = dto.splitCategory,
                            muscleFocus = dto.muscleFocus.ifBlank {
                                configs.map { it.exercise.primaryMuscle.name }.distinct().take(3).joinToString(" · ")
                            },
                            estimatedDurationMinutes = dto.estimatedDurationMinutes,
                            targetRpeTier = RpeTier.fromValue(dto.targetRpeTier).code,
                            exerciseConfigs = configs,
                            plannedSetsPerExercise = configs.firstOrNull()?.targetSets ?: 3,
                            scheduledDays = dto.scheduledDays
                        )
                        routineRepository.addRoutine(blueprint)
                        check(routineRepository.getRoutineById(routineId) != null) {
                            strings?.aiCommitErrorGeneric ?: "Routine save failed"
                        }
                        lastCreatedRoutineId = routineId
                        createdRoutinesByOpId[op.id] = routineId
                        appliedTitles.add(dto.title)
                    }
                    AiActionType.UPDATE_ROUTINE -> {
                        val dto = json.decodeFromString<StageUpdateRoutinePayload>(op.payloadJson)
                        val existing = routineRepository.getRoutineById(dto.routineId)
                            ?: throw IllegalStateException(strings?.aiCommitErrorRoutineMissing ?: "Routine no longer exists")
                        val newConfigs = dto.exercises?.let { list ->
                            val resolved = list.mapNotNull { item ->
                                val ex = resolveExerciseForExec(item.exerciseId) ?: return@mapNotNull null
                                item.toRoutineExerciseConfig(ex)
                            }
                            require(resolved.isNotEmpty()) {
                                strings?.aiCommitErrorNoValidExercises ?: "No valid exercises in routine update"
                            }
                            resolved
                        } ?: existing.effectiveConfigs
                        val updated = existing.copy(
                            title = dto.title ?: existing.title,
                            splitCategory = dto.splitCategory ?: existing.splitCategory,
                            muscleFocus = dto.muscleFocus ?: existing.muscleFocus,
                            estimatedDurationMinutes = dto.estimatedDurationMinutes ?: existing.estimatedDurationMinutes,
                            scheduledDays = dto.scheduledDays ?: existing.scheduledDays,
                            exerciseTemplates = newConfigs.map { it.exercise },
                            plannedSetsPerExercise = newConfigs.firstOrNull()?.targetSets ?: existing.plannedSetsPerExercise,
                            exerciseConfigs = newConfigs,
                            isUserRenamed = dto.title != null || existing.isUserRenamed
                        )
                        routineRepository.updateRoutine(updated)
                        check(routineRepository.getRoutineById(updated.id) == updated) {
                            strings?.aiCommitErrorGeneric ?: "Routine update failed"
                        }
                        val displayName = strings?.let { updated.localizedTitle(it) } ?: updated.title
                        appliedTitles.add(displayName)
                    }
                    AiActionType.DELETE_ROUTINE -> {
                        val dto = json.decodeFromString<StageIdPayload>(op.payloadJson)
                        val existing = routineRepository.getRoutineById(dto.id)
                        val deletedName = existing?.let { r -> strings?.let { r.localizedTitle(it) } ?: r.title }
                            ?: op.previewDetail?.beforeRoutineName
                            ?: strings?.workoutRoutinesTitle
                            ?: "Routine"
                        routineRepository.deleteRoutine(dto.id)
                        check(routineRepository.getRoutineById(dto.id) == null) {
                            strings?.aiCommitErrorGeneric ?: "Routine delete failed"
                        }
                        appliedTitles.add(deletedName)
                    }
                    AiActionType.SCHEDULE_WORKOUT -> {
                        val dto = json.decodeFromString<StageScheduleWorkoutPayload>(op.payloadJson)
                        val resolvedRoutine = routineRepository.getRoutineById(dto.routineId)
                            ?: createdRoutinesByOpId[dto.routineId]?.let { routineRepository.getRoutineById(it) }
                            ?: lastCreatedRoutineId?.let { routineRepository.getRoutineById(it) }
                            ?: throw IllegalStateException(strings?.aiCommitErrorRoutineMissing ?: "Routine not found for scheduling")
                        val date = LocalDate.parse(dto.scheduledDate)
                        val displayTitle = strings?.let { resolvedRoutine.localizedTitle(it) } ?: resolvedRoutine.title
                        val createdEv = workoutScheduleRepository.scheduleRoutine(
                            routineId = resolvedRoutine.id,
                            routineTitle = displayTitle,
                            splitType = resolvedRoutine.splitCategory,
                            scheduledDate = date,
                            notes = dto.notes
                        )
                        check(workoutScheduleRepository.events.value.any { it.id == createdEv.id }) {
                            strings?.aiCommitErrorGeneric ?: "Schedule save verification failed"
                        }
                        appliedTitles.add("$displayTitle (${dto.scheduledDate})")
                    }
                    AiActionType.RESCHEDULE_WORKOUT -> {
                        val dto = json.decodeFromString<StageRescheduleWorkoutPayload>(op.payloadJson)
                        val newDate = LocalDate.parse(dto.scheduledDate)
                        workoutScheduleRepository.rescheduleEvent(dto.eventId, newDate)
                        dto.notes?.let { workoutScheduleRepository.updateEventNotes(dto.eventId, it) }
                        val verifiedEv = workoutScheduleRepository.events.value.firstOrNull { it.id == dto.eventId }
                        check(verifiedEv?.scheduledDate == newDate.toString()) {
                            strings?.aiCommitErrorGeneric ?: "Reschedule verification failed"
                        }
                        appliedTitles.add("${verifiedEv?.routineTitleSnapshot ?: op.title} ($newDate)")
                    }
                    AiActionType.CANCEL_SCHEDULE -> {
                        val dto = json.decodeFromString<StageCancelOrDeleteSchedulePayload>(op.payloadJson)
                        workoutScheduleRepository.cancelEvent(dto.eventId)
                        check(workoutScheduleRepository.events.value.firstOrNull { it.id == dto.eventId }?.status == ScheduleStatus.CANCELLED) {
                            strings?.aiCommitErrorGeneric ?: "Schedule cancel verification failed"
                        }
                        appliedTitles.add(op.title)
                    }
                    AiActionType.DELETE_SCHEDULE -> {
                        val dto = json.decodeFromString<StageCancelOrDeleteSchedulePayload>(op.payloadJson)
                        workoutScheduleRepository.deleteEvent(dto.eventId)
                        check(workoutScheduleRepository.events.value.none { it.id == dto.eventId }) {
                            strings?.aiCommitErrorGeneric ?: "Schedule delete verification failed"
                        }
                        appliedTitles.add(op.title)
                    }
                    AiActionType.START_MESOCYCLE -> {
                        val dto = json.decodeFromString<StageStartMesocyclePayload>(op.payloadJson)
                        val started = mesocycleRepository.startNewMesocycle(
                            name = dto.name,
                            totalWeeks = dto.totalWeeks,
                            programId = createdProgramId ?: trainingProgramRepository.activeProgram.id,
                            deloadWeek = dto.deloadWeek,
                            notes = dto.notes
                        )
                        check(mesocycleRepository.activeMesocycle.value?.id == started.id) {
                            strings?.aiCommitErrorGeneric ?: "Mesocycle save verification failed"
                        }
                        appliedTitles.add(dto.name)
                    }
                    AiActionType.UPDATE_MESOCYCLE -> {
                        val dto = json.decodeFromString<StageUpdateMesocyclePayload>(op.payloadJson)
                        val current = mesocycleRepository.activeMesocycle.value
                            ?: throw IllegalStateException(strings?.aiCommitErrorGeneric ?: "No active mesocycle")
                        val updatedBlock = when (dto.action) {
                            "ADVANCE_WEEK" -> mesocycleRepository.advanceWeek()
                            "TOGGLE_DELOAD" -> mesocycleRepository.toggleDeload(dto.forceDeloadActive)
                            else -> mesocycleRepository.completeMesocycle(current.id)
                        }
                        check(updatedBlock != null) { strings?.aiCommitErrorGeneric ?: "Mesocycle update failed" }
                        appliedTitles.add(updatedBlock.name)
                    }
                    AiActionType.LOG_BODYWEIGHT -> {
                        val dto = json.decodeFromString<StageLogBodyweightPayload>(op.payloadJson)
                        settingsRepository.updateProfile { it.copy(bodyweightKg = dto.weightKg) }
                        check(settingsRepository.settings.value.profile.bodyweightKg == dto.weightKg) {
                            strings?.aiCommitErrorGeneric ?: "Bodyweight verification failed"
                        }
                        appliedTitles.add("${dto.weightKg} ${strings?.unitKg ?: "kg"}")
                    }
                    AiActionType.UPDATE_TRAINING_GOAL -> {
                        val dto = json.decodeFromString<StageUpdateGoalPayload>(op.payloadJson)
                        settingsRepository.updateProfile { it.copy(goal = dto.goal) }
                        check(settingsRepository.settings.value.profile.goal == dto.goal) {
                            strings?.aiCommitErrorGeneric ?: "Goal update verification failed"
                        }
                        appliedTitles.add(strings?.let { dto.goal.label(it) } ?: dto.goal.name)
                    }
                    AiActionType.ADD_EXERCISE_TO_ACTIVE_WORKOUT -> {
                        val dto = json.decodeFromString<StageIdPayload>(op.payloadJson)
                        check(workoutRepository.activeWorkout.value != null) {
                            strings?.aiCommitErrorNoActiveWorkout ?: "No active workout session"
                        }
                        val ex = resolveExerciseForExec(dto.id)
                            ?: throw IllegalStateException(strings?.aiCommitErrorGeneric ?: "Exercise not found")
                        workoutRepository.addExerciseToActiveWorkout(ex)
                        check(workoutRepository.activeWorkout.value?.exercises?.any { it.exercise.id == ex.id } == true) {
                            strings?.aiCommitErrorGeneric ?: "Add exercise verification failed"
                        }
                        appliedTitles.add(ex.name)
                    }
                    AiActionType.START_WORKOUT_SESSION -> {
                        val dto = json.decodeFromString<StageStartWorkoutPayload>(op.payloadJson)
                        val resolvedRoutine = dto.routineId?.let { rid ->
                            routineRepository.getRoutineById(rid)
                                ?: createdRoutinesByOpId[rid]?.let { routineRepository.getRoutineById(it) }
                                ?: lastCreatedRoutineId?.let { routineRepository.getRoutineById(it) }
                        }
                        if (resolvedRoutine != null) {
                            workoutRepository.startWorkoutFromRoutine(resolvedRoutine)
                            appliedTitles.add(strings?.let { resolvedRoutine.localizedTitle(it) } ?: resolvedRoutine.title)
                        } else {
                            val title = dto.title?.ifBlank { null } ?: strings?.freestyleWorkoutName ?: "Freestyle Workout"
                            workoutRepository.startEmptyWorkout(title)
                            appliedTitles.add(title)
                        }
                        check(workoutRepository.activeWorkout.value != null) {
                            strings?.aiCommitErrorGeneric ?: "Start workout verification failed"
                        }
                    }
                    AiActionType.UPDATE_AI_PREFERENCES -> {
                        val dto = json.decodeFromString<StageTextPayload>(op.payloadJson)
                        settingsRepository.update { s -> s.copy(ai = s.ai.copy(preferencesNote = dto.text)) }
                        check(settingsRepository.settings.value.ai.preferencesNote == dto.text) {
                            strings?.aiCommitErrorGeneric ?: "Preferences update verification failed"
                        }
                        appliedTitles.add(op.title)
                    }
                }
                stepStates[idx] = stepStates[idx].copy(
                    status = AiTaskStatus.COMPLETED,
                    detail = appliedTitles.lastOrNull().orEmpty()
                )
                databaseRepo?.saveAiAuditLog(
                    AiAuditLogEntry(
                        id = IdGenerator.nextId("aiaudit"),
                        threadId = threadId,
                        actionName = op.actionType.name,
                        riskLevel = riskLevelForOperation(op, proposal.operations.size),
                        outcome = "VERIFIED",
                        detail = appliedTitles.lastOrNull().orEmpty()
                    )
                )
            }

            val completedSummary = AiTaskExecutionSummary(
                taskId = taskId,
                goal = cleanGoal,
                status = AiTaskStatus.COMPLETED,
                steps = stepStates.toList(),
                verifiedCount = stepStates.size,
                failedCount = 0
            )
            databaseRepo?.saveAiTaskRun(threadId, completedSummary)
            val joined = appliedTitles.joinToString(", ")
            val cleanJoined = if (strings != null) sanitizeUserFacingText(joined, strings) else joined
            CommitExecutionResult(true, cleanJoined, completedSummary)
        } catch (e: Exception) {
            val rawMsg = e.message
            val safeError = if (strings != null) {
                when (rawMsg) {
                    strings.aiCommitErrorRoutineMissing,
                    strings.aiCommitErrorNoActiveWorkout,
                    strings.aiCommitErrorNoValidExercises -> rawMsg
                    else -> strings.aiCommitErrorGeneric
                }
            } else {
                rawMsg ?: "Commit failed"
            }
            val failedIdx = stepStates.indexOfFirst { it.status == AiTaskStatus.RUNNING }.coerceAtLeast(0)
            if (failedIdx < stepStates.size) {
                stepStates[failedIdx] = stepStates[failedIdx].copy(status = AiTaskStatus.FAILED, detail = safeError)
            }
            val failedSummary = AiTaskExecutionSummary(
                taskId = taskId,
                goal = cleanGoal,
                status = AiTaskStatus.FAILED,
                steps = stepStates.toList(),
                verifiedCount = stepStates.count { it.status == AiTaskStatus.COMPLETED },
                failedCount = stepStates.count { it.status == AiTaskStatus.FAILED }.coerceAtLeast(1),
                errorMessage = safeError
            )
            databaseRepo?.saveAiTaskRun(threadId, failedSummary)
            databaseRepo?.saveAiAuditLog(
                AiAuditLogEntry(
                    id = IdGenerator.nextId("aiaudit"),
                    threadId = threadId,
                    actionName = stepStates.getOrNull(failedIdx)?.actionName ?: "BATCH",
                    riskLevel = AiActionRiskLevel.SAFE_WRITE,
                    outcome = "FAILED",
                    detail = safeError
                )
            )
            CommitExecutionResult(false, safeError, failedSummary)
        }
    }

    /**
     * Resolves an interactive preview detail for any proposed operation, verifying live routine state
     * when applied and synthesizing Before/After snapshots even for legacy persisted proposals.
     */
    fun resolveOperationPreview(
        op: AiProposedOperation,
        status: AiProposalStatus,
        strings: AppStrings
    ): AiOperationPreviewDetail {
        val base = op.previewDetail ?: synthesizeFallbackPreview(op, strings)
        if (status == AiProposalStatus.APPLIED && base.routineId != null && op.actionType == AiActionType.UPDATE_ROUTINE) {
            val liveRoutine = routineRepository.getRoutineById(base.routineId)
            if (liveRoutine != null) {
                return base.copy(
                    routineName = liveRoutine.localizedTitle(strings),
                    splitCategory = liveRoutine.splitCategory,
                    durationMinutes = liveRoutine.estimatedDurationMinutes,
                    scheduledDays = liveRoutine.scheduledDays,
                    updatedExercises = liveRoutine.effectiveConfigs.map { it.toPreviewItem() }
                )
            }
        }
        return base
    }

    private fun synthesizeFallbackPreview(op: AiProposedOperation, strings: AppStrings): AiOperationPreviewDetail {
        return try {
            when (op.actionType) {
                AiActionType.CREATE_ROUTINE -> {
                    val dto = json.decodeFromString<StageCreateRoutinePayload>(op.payloadJson)
                    buildCreateRoutinePreview(dto)
                }
                AiActionType.UPDATE_ROUTINE -> {
                    val dto = json.decodeFromString<StageUpdateRoutinePayload>(op.payloadJson)
                    val live = routineRepository.getRoutineById(dto.routineId)
                    val items = dto.exercises?.mapNotNull { item ->
                        exerciseRepository.getExerciseById(item.exerciseId)?.let { item.toRoutineExerciseConfig(it).toPreviewItem() }
                    } ?: live?.effectiveConfigs?.map { it.toPreviewItem() }.orEmpty()
                    AiOperationPreviewDetail(
                        routineId = dto.routineId,
                        routineName = dto.title ?: live?.localizedTitle(strings) ?: op.title,
                        splitCategory = dto.splitCategory ?: live?.splitCategory,
                        durationMinutes = dto.estimatedDurationMinutes ?: live?.estimatedDurationMinutes,
                        scheduledDays = dto.scheduledDays ?: live?.scheduledDays.orEmpty(),
                        exerciseDiffs = items.map { AiExerciseDiffEntry(AiExerciseDiffStatus.UNCHANGED, after = it) },
                        updatedExercises = items
                    )
                }
                AiActionType.DELETE_ROUTINE -> {
                    val dto = json.decodeFromString<StageIdPayload>(op.payloadJson)
                    val live = routineRepository.getRoutineById(dto.id)
                    AiOperationPreviewDetail(
                        routineId = dto.id,
                        beforeRoutineName = live?.localizedTitle(strings) ?: op.title,
                        exerciseDiffs = live?.effectiveConfigs?.map {
                            AiExerciseDiffEntry(AiExerciseDiffStatus.REMOVED, before = it.toPreviewItem())
                        }.orEmpty()
                    )
                }
                AiActionType.SCHEDULE_WORKOUT -> {
                    val dto = json.decodeFromString<StageScheduleWorkoutPayload>(op.payloadJson)
                    val rTitle = routineRepository.getRoutineById(dto.routineId)?.localizedTitle(strings) ?: op.subtitle
                    AiOperationPreviewDetail(
                        routineId = dto.routineId,
                        routineName = rTitle,
                        fieldChanges = listOf(
                            AiFieldChangePreview("routine_name", afterValue = rTitle),
                            AiFieldChangePreview("schedule_date", afterValue = dto.scheduledDate)
                        )
                    )
                }
                AiActionType.LOG_BODYWEIGHT -> {
                    val dto = json.decodeFromString<StageLogBodyweightPayload>(op.payloadJson)
                    AiOperationPreviewDetail(
                        fieldChanges = listOf(
                            AiFieldChangePreview("bodyweight", afterValue = "${dto.weightKg} kg", afterWeightKg = dto.weightKg)
                        )
                    )
                }
                AiActionType.UPDATE_TRAINING_GOAL -> {
                    val dto = json.decodeFromString<StageUpdateGoalPayload>(op.payloadJson)
                    AiOperationPreviewDetail(
                        fieldChanges = listOf(AiFieldChangePreview("goal", afterValue = dto.goal.name))
                    )
                }
                AiActionType.ADD_EXERCISE_TO_ACTIVE_WORKOUT -> {
                    val dto = json.decodeFromString<StageIdPayload>(op.payloadJson)
                    val ex = exerciseRepository.getExerciseById(dto.id)
                    val item = ex?.let {
                        AiExercisePreviewItem(
                            exerciseId = it.id,
                            name = it.name,
                            primaryMuscleCode = it.primaryMuscle.name,
                            equipmentCode = it.equipment.name,
                            sets = settingsRepository.settings.value.logging.defaultSetCount.coerceIn(1, 10),
                            reps = 10,
                            restSeconds = settingsRepository.settings.value.logging.restTimerDefaultSec
                        )
                    }
                    AiOperationPreviewDetail(
                        routineName = op.subtitle,
                        exerciseDiffs = listOfNotNull(item?.let { AiExerciseDiffEntry(AiExerciseDiffStatus.ADDED, after = it) }),
                        updatedExercises = listOfNotNull(item)
                    )
                }
                AiActionType.START_MESOCYCLE -> {
                    val dto = json.decodeFromString<StageStartMesocyclePayload>(op.payloadJson)
                    AiOperationPreviewDetail(
                        fieldChanges = listOf(
                            AiFieldChangePreview("routine_name", afterValue = dto.name),
                            AiFieldChangePreview("weeks", afterValue = dto.totalWeeks.toString()),
                            AiFieldChangePreview("deload_week", afterValue = dto.deloadWeek.toString())
                        )
                    )
                }
                AiActionType.CANCEL_SCHEDULE,
                AiActionType.DELETE_SCHEDULE -> {
                    val dto = json.decodeFromString<StageCancelOrDeleteSchedulePayload>(op.payloadJson)
                    AiOperationPreviewDetail(
                        fieldChanges = listOf(
                            AiFieldChangePreview("routine_name", afterValue = op.subtitle.ifBlank { op.title }),
                            AiFieldChangePreview(
                                "event_status",
                                afterValue = if (dto.deletePermanently || op.actionType == AiActionType.DELETE_SCHEDULE) "DELETED" else "CANCELLED"
                            )
                        )
                    )
                }
                AiActionType.UPDATE_AI_PREFERENCES -> {
                    val dto = json.decodeFromString<StageTextPayload>(op.payloadJson)
                    AiOperationPreviewDetail(
                        fieldChanges = listOf(AiFieldChangePreview("notes", afterValue = dto.text))
                    )
                }
                AiActionType.CREATE_PROGRAM -> {
                    val dto = json.decodeFromString<StageCreateProgramPayload>(op.payloadJson)
                    buildCreateProgramPreview(dto, strings)
                }
                AiActionType.CREATE_EXERCISE -> {
                    val dto = json.decodeFromString<StageCreateExercisePayload>(op.payloadJson)
                    AiOperationPreviewDetail(
                        fieldChanges = listOf(
                            AiFieldChangePreview("exercise", afterValue = dto.name),
                            AiFieldChangePreview("category", afterValue = dto.primaryMuscle.label(strings)),
                            AiFieldChangePreview("equipment", afterValue = dto.equipment.label(strings))
                        )
                    )
                }
                AiActionType.SAVE_EXERCISE_NOTE -> {
                    val dto = json.decodeFromString<StageSaveExerciseNotePayload>(op.payloadJson)
                    val ex = exerciseRepository.getExerciseById(dto.exerciseId)
                    AiOperationPreviewDetail(
                        fieldChanges = listOf(
                            AiFieldChangePreview("exercise", afterValue = ex?.name ?: op.title),
                            AiFieldChangePreview("notes", afterValue = dto.note)
                        )
                    )
                }
                AiActionType.LOG_READINESS -> {
                    val dto = json.decodeFromString<StageLogReadinessPayload>(op.payloadJson)
                    buildLogReadinessPreview(dto, strings)
                }
                AiActionType.UPDATE_PROGRAM -> {
                    val dto = json.decodeFromString<StageUpdateProgramPayload>(op.payloadJson)
                    val target = dto.name ?: trainingProgramRepository.getProgramById(dto.programId)?.name ?: op.title
                    AiOperationPreviewDetail(
                        routineName = target,
                        fieldChanges = listOf(AiFieldChangePreview("routine_name", afterValue = target))
                    )
                }
                AiActionType.RESCHEDULE_WORKOUT -> {
                    val dto = json.decodeFromString<StageRescheduleWorkoutPayload>(op.payloadJson)
                    AiOperationPreviewDetail(
                        fieldChanges = listOf(
                            AiFieldChangePreview("routine_name", afterValue = op.subtitle.ifBlank { op.title }),
                            AiFieldChangePreview("schedule_date", afterValue = dto.scheduledDate)
                        )
                    )
                }
                AiActionType.UPDATE_MESOCYCLE -> {
                    val dto = json.decodeFromString<StageUpdateMesocyclePayload>(op.payloadJson)
                    val localizedAction = when (dto.action) {
                        "ADVANCE_WEEK" -> strings.advanceWeekAction
                        "TOGGLE_DELOAD" -> strings.toggleDeloadAction
                        "COMPLETE" -> strings.completeMesocycleAction
                        else -> dto.action
                    }
                    AiOperationPreviewDetail(
                        fieldChanges = listOf(
                            AiFieldChangePreview("routine_name", afterValue = op.subtitle.ifBlank { op.title }),
                            AiFieldChangePreview("notes", afterValue = localizedAction)
                        )
                    )
                }
                AiActionType.START_WORKOUT_SESSION -> {
                    val dto = json.decodeFromString<StageStartWorkoutPayload>(op.payloadJson)
                    val title = dto.title ?: op.title
                    AiOperationPreviewDetail(
                        routineId = dto.routineId,
                        routineName = title,
                        fieldChanges = listOf(AiFieldChangePreview("routine_name", afterValue = title))
                    )
                }
            }
        } catch (_: Exception) {
            AiOperationPreviewDetail()
        }
    }

    private fun buildCreateProgramPreview(dto: StageCreateProgramPayload, strings: AppStrings): AiOperationPreviewDetail {
        val changes = buildList {
            add(AiFieldChangePreview("routine_name", afterValue = dto.name))
            add(AiFieldChangePreview("goal", afterValue = dto.category.label(strings)))
            if (dto.activeDays.isNotEmpty()) {
                add(AiFieldChangePreview("scheduled_days", afterValue = dto.activeDays.joinToString(",")))
            }
            if (dto.description.isNotBlank()) {
                add(AiFieldChangePreview("notes", afterValue = dto.description))
            }
        }
        return AiOperationPreviewDetail(
            routineName = dto.name,
            scheduledDays = dto.activeDays,
            fieldChanges = changes
        )
    }

    private fun buildLogReadinessPreview(dto: StageLogReadinessPayload, strings: AppStrings): AiOperationPreviewDetail {
        val (pct, _) = DailyReadinessCheckIn.calculate(dto.sleep, dto.soreness, dto.energy, dto.stress)
        val changes = buildList {
            add(
                AiFieldChangePreview(
                    fieldKey = "notes",
                    afterValue = "$pct% (${strings.sleepQualityLabel} ${dto.sleep}/5 · ${strings.muscleSorenessLabel} ${dto.soreness}/5 · ${strings.energyLevelLabel} ${dto.energy}/5 · ${strings.stressLevelLabel} ${dto.stress}/5)" +
                        if (dto.notes.isNotBlank()) " — ${dto.notes}" else ""
                )
            )
        }
        return AiOperationPreviewDetail(fieldChanges = changes)
    }

    private fun resolvePreviewItem(
        item: StageRoutineExerciseDto,
        session: KumaAiToolSessionState?
    ): AiExercisePreviewItem? {
        val (existingEx, pendingEx) = session?.let { findExerciseByIdOrPending(item.exerciseId, it) }
            ?: (exerciseRepository.getExerciseById(item.exerciseId) to null)
        return when {
            existingEx != null -> item.toRoutineExerciseConfig(existingEx).toPreviewItem()
            pendingEx != null -> AiExercisePreviewItem(
                exerciseId = item.exerciseId,
                name = pendingEx.name,
                primaryMuscleCode = pendingEx.primaryMuscle.name,
                equipmentCode = pendingEx.equipment.name,
                sets = item.targetSets,
                reps = item.targetReps,
                durationSeconds = item.targetDurationSeconds,
                implementCount = item.targetImplementCount ?: 1,
                weightKg = item.targetWeightKg,
                restSeconds = item.restTimerSeconds,
                setDetails = item.setConfigs.mapIndexed { idx, sCfg ->
                    AiSetPreview(
                        setNumber = idx + 1,
                        reps = sCfg.reps,
                        durationSeconds = sCfg.durationSeconds,
                        weightKg = sCfg.weightKg,
                        restSeconds = sCfg.restTimerSeconds ?: item.restTimerSeconds,
                        implementCount = sCfg.implementCount ?: item.targetImplementCount ?: 1
                    )
                }
            )
            else -> null
        }
    }

    private fun buildCreateRoutinePreview(
        dto: StageCreateRoutinePayload,
        session: KumaAiToolSessionState? = null
    ): AiOperationPreviewDetail {
        val afterItems = dto.exercises.mapNotNull { item -> resolvePreviewItem(item, session) }
        return AiOperationPreviewDetail(
            routineName = dto.title,
            splitCategory = dto.splitCategory,
            durationMinutes = dto.estimatedDurationMinutes,
            scheduledDays = dto.scheduledDays,
            exerciseDiffs = afterItems.map { AiExerciseDiffEntry(AiExerciseDiffStatus.ADDED, after = it) },
            updatedExercises = afterItems,
            fieldChanges = buildList {
                add(AiFieldChangePreview("routine_name", afterValue = dto.title))
                add(AiFieldChangePreview("split", afterValue = dto.splitCategory))
                add(AiFieldChangePreview("duration", afterValue = dto.estimatedDurationMinutes.toString()))
                if (dto.scheduledDays.isNotEmpty()) {
                    add(AiFieldChangePreview("scheduled_days", afterValue = dto.scheduledDays.joinToString(",")))
                }
            }
        )
    }

    private fun buildUpdateRoutinePreview(
        existing: RoutineBlueprint,
        payload: StageUpdateRoutinePayload,
        beforeTitle: String,
        targetTitle: String,
        session: KumaAiToolSessionState? = null
    ): AiOperationPreviewDetail {
        val beforeItems = existing.effectiveConfigs.map { it.toPreviewItem() }
        val afterItems = payload.exercises?.mapNotNull { item -> resolvePreviewItem(item, session) } ?: beforeItems
        val diffs = buildRoutineExerciseDiffs(beforeItems, afterItems)
        val afterSplit = payload.splitCategory ?: existing.splitCategory
        val afterDuration = payload.estimatedDurationMinutes ?: existing.estimatedDurationMinutes
        val afterDays = payload.scheduledDays ?: existing.scheduledDays
        val changes = buildList {
            if (beforeTitle != targetTitle) {
                add(AiFieldChangePreview("routine_name", beforeValue = beforeTitle, afterValue = targetTitle))
            }
            if (existing.splitCategory != afterSplit) {
                add(AiFieldChangePreview("split", beforeValue = existing.splitCategory, afterValue = afterSplit))
            }
            if (existing.estimatedDurationMinutes != afterDuration) {
                add(
                    AiFieldChangePreview(
                        "duration",
                        beforeValue = existing.estimatedDurationMinutes.toString(),
                        afterValue = afterDuration.toString()
                    )
                )
            }
            if (existing.scheduledDays.sorted() != afterDays.sorted()) {
                add(
                    AiFieldChangePreview(
                        "scheduled_days",
                        beforeValue = existing.scheduledDays.joinToString(","),
                        afterValue = afterDays.joinToString(",")
                    )
                )
            }
        }
        return AiOperationPreviewDetail(
            routineId = existing.id,
            routineName = targetTitle,
            beforeRoutineName = beforeTitle,
            splitCategory = afterSplit,
            beforeSplitCategory = existing.splitCategory,
            durationMinutes = afterDuration,
            beforeDurationMinutes = existing.estimatedDurationMinutes,
            scheduledDays = afterDays,
            beforeScheduledDays = existing.scheduledDays,
            exerciseDiffs = diffs,
            updatedExercises = afterItems,
            fieldChanges = changes
        )
    }

    private fun RoutineExerciseConfig.toPreviewItem(): AiExercisePreviewItem {
        val isTimed = exercise.isIsometricTimed()
        val resolvedSets = setConfigs.takeIf { it.isNotEmpty() }?.map { setCfg ->
            AiSetPreview(
                setNumber = setCfg.setNumber,
                reps = if (isTimed) 0 else (setCfg.targetReps ?: 0),
                durationSeconds = if (isTimed) setCfg.targetDurationSeconds else null,
                weightKg = setCfg.targetWeightKg,
                restSeconds = setCfg.restTimerSeconds ?: restTimerSeconds,
                implementCount = setCfg.targetImplementCount.coerceIn(1, 2)
            )
        } ?: emptyList()
        return AiExercisePreviewItem(
            exerciseId = exercise.id,
            name = exercise.name,
            primaryMuscleCode = exercise.primaryMuscle.name,
            equipmentCode = exercise.equipment.name,
            sets = targetSets,
            reps = if (isTimed) 0 else (targetReps ?: 0),
            durationSeconds = if (isTimed) targetDurationSeconds else null,
            implementCount = targetImplementCount.coerceIn(1, 2),
            weightKg = targetWeightKg,
            restSeconds = restTimerSeconds,
            setDetails = resolvedSets
        )
    }

    internal fun buildRoutineExerciseDiffs(
        before: List<AiExercisePreviewItem>,
        after: List<AiExercisePreviewItem>
    ): List<AiExerciseDiffEntry> {
        val matchedAfterByBeforeIdx = IntArray(before.size) { -1 }
        val usedAfter = BooleanArray(after.size)

        // Match identical exerciseId occurrences in sequence
        before.forEachIndexed { bIdx, bItem ->
            val matchIdx = after.indices.firstOrNull { aIdx ->
                !usedAfter[aIdx] && bItem.exerciseId.isNotBlank() && after[aIdx].exerciseId == bItem.exerciseId
            }
            if (matchIdx != null) {
                matchedAfterByBeforeIdx[bIdx] = matchIdx
                usedAfter[matchIdx] = true
            }
        }

        val unmatchedBefore = before.indices.filter { matchedAfterByBeforeIdx[it] < 0 }
        val unmatchedAfter = after.indices.filter { !usedAfter[it] }
        val replacedBeforeIndices = mutableMapOf<Int, Int>()
        val replacedAfterIndices = mutableSetOf<Int>()

        if (unmatchedBefore.size == 1 && unmatchedAfter.size == 1 && before.size == after.size) {
            // Single 1-for-1 swap preserving routine size -> treat cleanly as REPLACED
            val bIdx = unmatchedBefore.first()
            val aIdx = unmatchedAfter.first()
            replacedBeforeIndices[bIdx] = aIdx
            replacedAfterIndices.add(aIdx)
        } else if (unmatchedBefore.isNotEmpty() && unmatchedAfter.isNotEmpty()) {
            // Pair same-muscle swaps first (prefer closest list position) so extra removals/additions stay distinct
            val availableAfter = unmatchedAfter.toMutableList()
            unmatchedBefore.forEach { bIdx ->
                val bMuscle = before[bIdx].primaryMuscleCode
                val bTokens = before[bIdx].name.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
                val matchingMuscleIdx = if (bMuscle.isNotBlank()) {
                    availableAfter
                        .filter { aIdx -> after[aIdx].primaryMuscleCode == bMuscle }
                        .minWithOrNull(
                            compareByDescending<Int> { aIdx ->
                                val aTokens = after[aIdx].name.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
                                aTokens.count { it in bTokens }
                            }.thenBy { aIdx -> kotlin.math.abs(aIdx - bIdx) }
                        )
                } else {
                    null
                }
                if (matchingMuscleIdx != null) {
                    replacedBeforeIndices[bIdx] = matchingMuscleIdx
                    replacedAfterIndices.add(matchingMuscleIdx)
                    availableAfter.remove(matchingMuscleIdx)
                }
            }
        }

        val result = mutableListOf<AiExerciseDiffEntry>()
        val consumedAfter = BooleanArray(after.size)

        before.forEachIndexed { bIdx, bItem ->
            val matchedA = matchedAfterByBeforeIdx[bIdx]
            val replacedA = replacedBeforeIndices[bIdx]
            when {
                matchedA >= 0 -> {
                    val aItem = after[matchedA]
                    consumedAfter[matchedA] = true
                    val isModified = bItem.sets != aItem.sets ||
                        bItem.reps != aItem.reps ||
                        bItem.durationSeconds != aItem.durationSeconds ||
                        bItem.implementCount != aItem.implementCount ||
                        bItem.weightKg != aItem.weightKg ||
                        bItem.restSeconds != aItem.restSeconds ||
                        bItem.setDetails != aItem.setDetails
                    result.add(
                        AiExerciseDiffEntry(
                            status = if (isModified) AiExerciseDiffStatus.MODIFIED else AiExerciseDiffStatus.UNCHANGED,
                            before = bItem,
                            after = aItem
                        )
                    )
                }
                replacedA != null -> {
                    val aItem = after[replacedA]
                    consumedAfter[replacedA] = true
                    result.add(
                        AiExerciseDiffEntry(
                            status = AiExerciseDiffStatus.REPLACED,
                            before = bItem,
                            after = aItem
                        )
                    )
                }
                else -> {
                    result.add(AiExerciseDiffEntry(status = AiExerciseDiffStatus.REMOVED, before = bItem))
                }
            }
        }

        after.forEachIndexed { aIdx, aItem ->
            if (!consumedAfter[aIdx]) {
                result.add(AiExerciseDiffEntry(status = AiExerciseDiffStatus.ADDED, after = aItem))
            }
        }
        return result
    }

    /**
     * Converts accidental internal identifiers, raw JSON field keys, starter slugs, or enum codes
     * in AI-generated text into natural human-readable labels before showing to the user.
     */
    fun sanitizeUserFacingText(rawText: String, strings: AppStrings): String {
        if (rawText.isBlank()) return rawText
        var sanitized = rawText

        // Build resolution maps from live domain repositories + starter slugs
        val slugTitleMap = linkedMapOf<String, String>(
            "starter_push" to strings.routinePushDayTitle,
            "starter_pull" to strings.routinePullDayTitle,
            "starter_strength_a" to strings.routineFullBodyTitle,
            "starter_general_full" to strings.routineUpperLowerTitle,
            "program_hypertrophy" to trainingProgramRepository.activeProgram.name,
            "program_hypertrophy_default" to trainingProgramRepository.activeProgram.name
        )
        routineRepository.routines.value.forEach { r ->
            val label = r.localizedTitle(strings)
            slugTitleMap[r.id] = label
            r.presetKey?.takeIf { it.isNotBlank() }?.let { slugTitleMap[it] = label }
        }
        trainingProgramRepository.programs.value.forEach { p ->
            slugTitleMap[p.id] = p.name
            p.presetKey?.takeIf { it.isNotBlank() }?.let { slugTitleMap[it] = p.name }
        }
        exerciseRepository.exercises.value.forEach { ex ->
            // Skip bare all-digit dataset IDs (e.g. "1700", "2400") so numeric quantities like "1700 kcal" are never corrupted
            if (!ex.id.all { it.isDigit() }) {
                slugTitleMap[ex.id] = ex.name
            }
        }

        // 1. Strip parenthetical or bracketed internal key-value debug leaks e.g. "(yesterdayWorkedOut: false)"
        sanitized = PARENTHETICAL_INTERNAL_KV_REGEX.replace(sanitized, "")

        // 2. Strip bare key: true/false debug leaks e.g. "yesterdayWorkedOut: false"
        sanitized = BARE_INTERNAL_KV_REGEX.replace(sanitized) { match ->
            val key = match.groupValues[1]
            val value = match.groupValues[2].trim().lowercase()
            when {
                key == "todayWorkoutStatus" && value == "rest_day" -> strings.aiStatusRestDay
                key == "todayWorkoutStatus" && value == "scheduled" -> strings.aiStatusScheduled
                else -> ""
            }
        }

        // 3. Replace or deduplicate known slugs/IDs (e.g. "starter_pull", "ex_db_press", "routine_...")
        val orderedKeys = slugTitleMap.keys.sortedByDescending { it.length }
        orderedKeys.forEach { key ->
            val humanLabel = slugTitleMap[key] ?: return@forEach
            val escaped = Regex.escape(key)
            val shortPrefix = humanLabel.substringBefore(" (").trim()
            val parenRegex = Regex("""\s*[(\[]\s*`?$escaped`?\s*[)\]]""")
            sanitized = parenRegex.replace(sanitized) { m ->
                val lookbackStart = (m.range.first - 140).coerceAtLeast(0)
                val recentWindow = sanitized.substring(lookbackStart, m.range.first)
                if (recentWindow.contains(humanLabel, ignoreCase = true) ||
                    (shortPrefix.length >= 4 && recentWindow.contains(shortPrefix, ignoreCase = true))
                ) {
                    ""
                } else {
                    " ($humanLabel)"
                }
            }
            val bareRegex = Regex("""(?<![A-Za-z0-9_])`?$escaped`?(?![A-Za-z0-9_])""")
            sanitized = bareRegex.replace(sanitized) { humanLabel }
        }

        // 4. Strip leftover generated internal ID prefixes and raw backticked field names
        sanitized = GENERATED_PAREN_ID_REGEX.replace(sanitized, "")
        sanitized = GENERATED_BARE_ID_REGEX.replace(sanitized, "")
        sanitized = BACKTICKED_INTERNAL_KEY_REGEX.replace(sanitized, "")

        // 5. Translate standalone raw uppercase enum codes into localized labels
        TrainingGoal.entries.forEach { goal ->
            val labelText = goal.label(strings)
            sanitized = Regex("""\b${goal.name}\b""").replace(sanitized) { labelText }
        }
        ExperienceLevel.entries.forEach { level ->
            val labelText = level.label(strings)
            sanitized = Regex("""\b${level.name}\b""").replace(sanitized) { labelText }
        }
        sanitized = Regex("""\bREST_DAY\b""").replace(sanitized, strings.aiStatusRestDay)
        sanitized = Regex("""\bSCHEDULED\b""").replace(sanitized, strings.aiStatusScheduled)

        // 6. Polish spacing/punctuation artifacts without altering markdown indentation or newlines
        sanitized = EMPTY_PARENS_REGEX.replace(sanitized, "")
        sanitized = SPACE_BEFORE_PUNCT_REGEX.replace(sanitized, "$1")
        sanitized = DOUBLE_COMMA_REGEX.replace(sanitized, ", ")
        sanitized = MULTI_SPACE_MIDLINE_REGEX.replace(sanitized, " ")
        return sanitized.trim()
    }

    private companion object {
        private const val INTERNAL_KEY_ALTERNATION =
            "yesterdayWorkedOut|todayWorkedOut|yesterdayWorkouts|todayCompletedWorkouts|" +
                "todayScheduledWorkouts|todayCalendarEvents|todayWorkoutStatus|recentWorkoutsTop5|" +
                "savedChatHistories|savedRoutines|currentThreadEarlierContext|activeProgramId|" +
                "activeProgramName|activeMesocycle|todayReadiness|aiPreferencesNote|todayDate|" +
                "yesterdayDate|todayDayOfWeekEn|todayIsoDayNumber|routineId|exerciseId|eventId|" +
                "threadId|workoutExerciseId|targetWeightKg|setConfigs|targetSets|targetReps|" +
                "restTimerSeconds|isScheduledToday|scheduledDays|scheduledDayNames|splitCategory|" +
                "muscleFocus|estimatedDurationMinutes|bestWeightKg|bestReps|volumeKg|durationMin|" +
                "completedSets|readinessPct|weeklySets|weeklyScheduledToday|isDeloadActive|payloadJson|" +
                "longTermMemories|recentTaskRuns|trainingPrograms|pendingExerciseId|pendingProgramId|memoryId"

        private val PARENTHETICAL_INTERNAL_KV_REGEX = Regex(
            """\s*[(\[]\s*`?(?:$INTERNAL_KEY_ALTERNATION|id)`?\s*[:=]\s*[^)\]\n]+[)\]]"""
        )
        private val BARE_INTERNAL_KV_REGEX = Regex(
            """\b($INTERNAL_KEY_ALTERNATION)\s*[:=]\s*([A-Za-z0-9_.\-]+)"""
        )
        private val BACKTICKED_INTERNAL_KEY_REGEX = Regex(
            """`(?:$INTERNAL_KEY_ALTERNATION)`"""
        )
        private val GENERATED_PAREN_ID_REGEX = Regex(
            """\s*[(\[]\s*`?(?:aichat|aimsg|aiop|aiprop|routine|rt|ex|we|set|pr|sched|meso|program)_[A-Za-z0-9_-]+`?\s*[)\]]"""
        )
        private val GENERATED_BARE_ID_REGEX = Regex(
            """(?<![A-Za-z0-9_])`?(?:aichat|aimsg|aiop|aiprop|sched|meso)_[A-Za-z0-9_-]+`?(?![A-Za-z0-9_])"""
        )
        private val EMPTY_PARENS_REGEX = Regex("""\s*\(\s*\)""")
        private val SPACE_BEFORE_PUNCT_REGEX = Regex(""" +([,.!?;:])""")
        private val DOUBLE_COMMA_REGEX = Regex(""",\s*,""")
        private val MULTI_SPACE_MIDLINE_REGEX = Regex("""(?<=[^\s]) {2,}""")
    }

    private fun StageRoutineExerciseDto.toRoutineExerciseConfig(ex: Exercise): RoutineExerciseConfig {
        val isTimed = ex.isIsometricTimed()
        val implOverride = settingsRepository.settings.value.logging.implementCountOverrides[ex.id]
        val profileCap = settingsRepository.settings.value.equipment.effectiveActiveProfile().maxImplementCountFor(ex.equipment)
        val resolvedImpl = if (ex.allowsMultipleImplements) {
            (targetImplementCount ?: ex.defaultImplementCount(implOverride, profileCap)).coerceIn(1, 2)
        } else 1
        val defaultRest = restTimerSeconds.coerceIn(15, 300)
        val uniformWeight = targetWeightKg?.takeIf { it.isFinite() && it > 0.0 && it <= 1500.0 }
        val uniformDur = (targetDurationSeconds ?: setConfigs.firstOrNull()?.durationSeconds ?: 45).coerceIn(5, 3600)
        val resolvedSetConfigs = if (setConfigs.isNotEmpty()) {
            setConfigs.take(12).mapIndexed { index, setDto ->
                RoutineSetConfig(
                    setNumber = index + 1,
                    targetReps = if (isTimed) null else setDto.reps.coerceIn(1, 50),
                    targetDurationSeconds = if (isTimed) (setDto.durationSeconds ?: uniformDur).coerceIn(5, 3600) else null,
                    targetWeightKg = (setDto.weightKg ?: uniformWeight)?.takeIf { it.isFinite() && it > 0.0 && it <= 1500.0 },
                    targetImplementCount = if (ex.allowsMultipleImplements) {
                        (setDto.implementCount ?: resolvedImpl).coerceIn(1, 2)
                    } else 1,
                    restTimerSeconds = (setDto.restTimerSeconds ?: defaultRest).coerceIn(15, 300)
                )
            }
        } else if (uniformWeight != null && !preserveEmptySetConfigs) {
            val setsCount = targetSets.coerceIn(1, 12)
            val repsCount = targetReps.coerceIn(1, 50)
            (1..setsCount).map { idx ->
                RoutineSetConfig(
                    setNumber = idx,
                    targetReps = if (isTimed) null else repsCount,
                    targetDurationSeconds = if (isTimed) uniformDur else null,
                    targetWeightKg = uniformWeight,
                    targetImplementCount = resolvedImpl,
                    restTimerSeconds = defaultRest
                )
            }
        } else {
            emptyList()
        }
        val effectiveSetsCount = resolvedSetConfigs.size.takeIf { it > 0 } ?: targetSets.coerceIn(1, 12)
        val effectiveReps = if (isTimed) null else (resolvedSetConfigs.firstOrNull()?.targetReps ?: targetReps.coerceIn(1, 50))
        val effectiveDur = if (isTimed) (resolvedSetConfigs.firstOrNull()?.targetDurationSeconds ?: uniformDur) else null
        val effectiveWeight = uniformWeight ?: resolvedSetConfigs.mapNotNull { it.targetWeightKg }.maxOrNull()
        val effectiveImpl = resolvedSetConfigs.firstOrNull()?.targetImplementCount ?: resolvedImpl
        return RoutineExerciseConfig(
            exercise = ex,
            targetSets = effectiveSetsCount,
            targetReps = effectiveReps,
            targetDurationSeconds = effectiveDur,
            targetWeightKg = effectiveWeight,
            targetImplementCount = effectiveImpl,
            restTimerSeconds = defaultRest,
            setConfigs = resolvedSetConfigs
        )
    }

    private fun parseExercisesArg(
        element: JsonElement?,
        existingConfigs: List<RoutineExerciseConfig> = emptyList()
    ): List<StageRoutineExerciseDto>? {
        val arr = element as? JsonArray ?: return null
        if (arr.isEmpty()) return null
        val fallbackRest = settingsRepository.settings.value.logging.restTimerDefaultSec.coerceIn(15, 300)
        val remainingExisting = existingConfigs.toMutableList()
        return arr.mapNotNull { item ->
            val obj = item as? JsonObject ?: return@mapNotNull null
            val id = obj.str("exerciseId") ?: return@mapNotNull null
            val prevIdx = remainingExisting.indexOfFirst { it.exercise.id == id }
            val prev = if (prevIdx >= 0) remainingExisting.removeAt(prevIdx) else null

            val explicitSets = obj.intVal("targetSets")?.coerceIn(1, 12)
            val explicitReps = obj.intVal("targetReps")?.coerceIn(1, 50)
            val explicitDur = (obj.intVal("targetDurationSeconds") ?: obj.intVal("durationSeconds"))?.coerceIn(5, 3600)
            val explicitWeight = obj.doubleVal("targetWeightKg")?.takeIf { it.isFinite() && it > 0.0 && it <= 1500.0 }
            val explicitImpl = (obj.intVal("targetImplementCount") ?: obj.intVal("implementCount"))?.coerceIn(1, 2)
            val explicitRest = obj.intVal("restTimerSeconds")?.coerceIn(15, 300)

            val resolvedReps = explicitReps ?: prev?.targetReps ?: 10
            val resolvedDur = explicitDur ?: prev?.targetDurationSeconds
            val resolvedWeight = explicitWeight ?: prev?.targetWeightKg
            val resolvedImpl = explicitImpl ?: prev?.targetImplementCount
            val resolvedRest = explicitRest ?: prev?.restTimerSeconds ?: fallbackRest

            val rawSetsArray = obj["setConfigs"] as? JsonArray
            val parsedSets = if (rawSetsArray != null && rawSetsArray.isNotEmpty()) {
                rawSetsArray.mapIndexedNotNull { idx, setElem ->
                    val setObj = setElem as? JsonObject ?: return@mapIndexedNotNull null
                    val prevSet = prev?.setConfigs?.getOrNull(idx)
                    StageRoutineSetDto(
                        reps = (setObj.intVal("reps") ?: explicitReps ?: prevSet?.targetReps ?: resolvedReps).coerceIn(1, 50),
                        durationSeconds = (setObj.intVal("durationSeconds") ?: setObj.intVal("targetDurationSeconds"))?.coerceIn(5, 3600)
                            ?: explicitDur
                            ?: prevSet?.targetDurationSeconds
                            ?: resolvedDur,
                        weightKg = setObj.doubleVal("weightKg")?.takeIf { it.isFinite() && it > 0.0 && it <= 1500.0 }
                            ?: explicitWeight
                            ?: prevSet?.targetWeightKg
                            ?: resolvedWeight,
                        restTimerSeconds = setObj.intVal("restTimerSeconds")?.coerceIn(15, 300)
                            ?: explicitRest
                            ?: prevSet?.restTimerSeconds,
                        implementCount = setObj.intVal("implementCount")?.coerceIn(1, 2)
                            ?: explicitImpl
                            ?: prevSet?.targetImplementCount
                            ?: resolvedImpl
                    )
                }.take(12)
            } else if (prev != null && prev.setConfigs.isNotEmpty()) {
                val targetCount = (explicitSets ?: prev.setConfigs.size).coerceIn(1, 12)
                val kept = prev.setConfigs.take(targetCount).map { prevSet ->
                    StageRoutineSetDto(
                        reps = explicitReps ?: prevSet.targetReps ?: resolvedReps,
                        durationSeconds = explicitDur ?: prevSet.targetDurationSeconds ?: resolvedDur,
                        weightKg = explicitWeight ?: prevSet.targetWeightKg,
                        restTimerSeconds = explicitRest ?: prevSet.restTimerSeconds,
                        implementCount = explicitImpl ?: prevSet.targetImplementCount ?: resolvedImpl
                    )
                }
                if (targetCount > kept.size) {
                    val template = kept.lastOrNull() ?: StageRoutineSetDto(
                        reps = resolvedReps,
                        durationSeconds = resolvedDur,
                        weightKg = resolvedWeight,
                        restTimerSeconds = resolvedRest,
                        implementCount = resolvedImpl
                    )
                    kept + List(targetCount - kept.size) { template }
                } else {
                    kept
                }
            } else {
                emptyList()
            }

            val resolvedSets = explicitSets
                ?: parsedSets.size.takeIf { it > 0 }?.coerceIn(1, 12)
                ?: prev?.targetSets
                ?: 3

            val preserveEmpty = prev != null &&
                prev.setConfigs.isEmpty() &&
                (rawSetsArray == null || rawSetsArray.isEmpty())

            StageRoutineExerciseDto(
                exerciseId = id,
                targetSets = resolvedSets,
                targetReps = resolvedReps,
                targetDurationSeconds = resolvedDur,
                targetWeightKg = resolvedWeight,
                targetImplementCount = resolvedImpl,
                restTimerSeconds = resolvedRest,
                setConfigs = parsedSets,
                preserveEmptySetConfigs = preserveEmpty
            )
        }.takeIf { it.isNotEmpty() }
    }

    private fun parseIntList(element: JsonElement?): List<Int> {
        val arr = element as? JsonArray ?: return emptyList()
        return arr.mapNotNull { (it as? JsonPrimitive)?.intOrNull }
    }

    private fun stagedAck(op: AiProposedOperation): JsonElement = buildJsonObject {
        put("status", "DRAFTED_FOR_USER_REVIEW")
        put("operationId", op.id)
        put("title", op.title)
    }

    private fun errorJson(msg: String): JsonElement = buildJsonObject {
        put("error", msg)
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    private fun JsonObject.intVal(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull

    private fun JsonObject.doubleVal(key: String): Double? =
        (this[key] as? JsonPrimitive)?.doubleOrNull

    private fun fnDecl(
        name: String,
        toolDoc: String,
        required: List<String> = emptyList(),
        props: (kotlinx.serialization.json.JsonObjectBuilder.() -> Unit)? = null
    ): JsonObject = buildJsonObject {
        put("name", name)
        put("description", toolDoc)
        if (props != null) {
            putJsonObject("parameters") {
                put("type", "OBJECT")
                putJsonObject("properties", props)
                if (required.isNotEmpty()) {
                    putJsonArray("required") { required.forEach { add(JsonPrimitive(it)) } }
                }
            }
        }
    }
}
