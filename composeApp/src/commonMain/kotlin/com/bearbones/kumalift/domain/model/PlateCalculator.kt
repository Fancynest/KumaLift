package com.bearbones.kumalift.domain.model

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Serializable
data class PlateCount(
    val weightKg: Double,
    val countPerSide: Int,
    val maxPairsStock: Int? = null // null = unlimited
)

@Serializable
data class PlateCalculationResult(
    val targetWeightKg: Double,
    val barWeightKg: Double,
    val weightToLoadKg: Double,
    val weightPerSideKg: Double,
    val platesPerSide: List<PlateCount>,
    val totalCalculatedWeightKg: Double,
    val remainderKg: Double,
    val setsOfHandles: Int = 1,
    val maxAchievableWeightKg: Double? = null,
    val isCappedByStock: Boolean = false
) {
    val isExactMatch: Boolean
        get() = remainderKg < 0.001
}

object PlateCalculator {

    private data class CandidatePlate(
        val weight: Double,
        val units: Long,
        val maxPerSideCount: Int,
        val maxPairsStock: Int?
    )

    private const val UNIT_SCALE = 1000.0
    private const val MAX_DFS_VISITS = 60_000

    /**
     * Calculates an optimal symmetric plate combination respecting per-denomination pair stock (`maxPairs`)
     * and simultaneous implement count ([setsOfHandles]: 1 for barbell / 1 DB, 2 for a pair of adjustable DBs).
     *
     * Uses branch-and-bound DFS over centi-weight integer units so non-greedy combinations
     * (e.g., reaching 70 kg without 5 kg plates by picking 15 + 10 instead of 20) are found accurately.
     */
    fun calculateWithInventory(
        targetWeight: Double,
        barWeight: Double = 20.0,
        plateInventory: List<PlateItem>,
        setsOfHandles: Int = 1
    ): PlateCalculationResult {
        val safeTarget = (if (targetWeight.isFinite()) targetWeight else 0.0).coerceIn(0.0, 5000.0)
        val safeBar = (if (barWeight.isFinite()) barWeight else 0.0).coerceIn(0.0, 500.0)
        val safeHandles = setsOfHandles.coerceIn(1, 2)

        val weightToLoad = (safeTarget - safeBar).coerceAtLeast(0.0)
        val targetPerSideUnits = ((weightToLoad / 2.0) * UNIT_SCALE).roundToLong().coerceAtLeast(0L)

        // Merge duplicate denomination entries conservatively, preserving pair limits
        val dedupedByWeight = linkedMapOf<Long, PlateItem>()
        for (item in plateInventory) {
            if (!item.weight.isFinite() || item.weight <= 0.0) continue
            val u = (item.weight * UNIT_SCALE).roundToLong()
            if (u <= 0L) continue
            val prev = dedupedByWeight[u]
            if (prev == null) {
                dedupedByWeight[u] = item
            } else {
                val combinedMax = when {
                    !item.enabled -> prev.effectiveMaxPairs
                    !prev.enabled -> item.effectiveMaxPairs
                    prev.maxPairs == null || item.maxPairs == null -> null
                    else -> prev.maxPairs + item.maxPairs
                }
                dedupedByWeight[u] = PlateItem(
                    weight = item.weight,
                    enabled = prev.enabled || item.enabled,
                    maxPairs = combinedMax
                )
            }
        }

        val activeCandidates = dedupedByWeight.entries
            .mapNotNull { (units, item) ->
                val effMaxPairs = item.effectiveMaxPairs
                if (effMaxPairs == 0) return@mapNotNull null
                val perHandleMax = if (effMaxPairs == null) {
                    if (targetPerSideUnits == 0L) 0
                    else min(24L, targetPerSideUnits / units).toInt()
                } else {
                    (effMaxPairs / safeHandles).coerceAtMost(24)
                }
                if (perHandleMax <= 0) return@mapNotNull null
                CandidatePlate(
                    weight = item.weight,
                    units = units,
                    maxPerSideCount = perHandleMax,
                    maxPairsStock = effMaxPairs
                )
            }
            .sortedByDescending { it.units }

        val enabledAllLimited = dedupedByWeight.values.filter { it.enabled }.let { enabled ->
            enabled.isNotEmpty() && enabled.all { it.maxPairs != null }
        }
        val maxFinitePerSideUnits = if (enabledAllLimited) {
            activeCandidates.sumOf { it.units * it.maxPerSideCount }
        } else null
        val maxAchievableWeight = maxFinitePerSideUnits?.let {
            safeBar + (it.toDouble() / UNIT_SCALE) * 2.0
        }

        if (targetPerSideUnits == 0L || activeCandidates.isEmpty()) {
            val remainder = abs(safeTarget - safeBar)
            return PlateCalculationResult(
                targetWeightKg = safeTarget,
                barWeightKg = safeBar,
                weightToLoadKg = weightToLoad,
                weightPerSideKg = 0.0,
                platesPerSide = emptyList(),
                totalCalculatedWeightKg = safeBar,
                remainderKg = remainder,
                setsOfHandles = safeHandles,
                maxAchievableWeightKg = maxAchievableWeight,
                isCappedByStock = maxFinitePerSideUnits != null && targetPerSideUnits > maxFinitePerSideUnits
            )
        }

        val n = activeCandidates.size
        val suffixMax = LongArray(n + 1)
        for (i in n - 1 downTo 0) {
            val addUnits = activeCandidates[i].units * activeCandidates[i].maxPerSideCount
            suffixMax[i] = (suffixMax[i + 1] + addUnits).coerceAtMost(1_000_000_000L)
        }

        val candidateGcd = activeCandidates.fold(0L) { acc, c -> gcdLong(acc, c.units) }.coerceAtLeast(1L)
        val dfsOptimalCapUnits = (targetPerSideUnits / candidateGcd) * candidateGcd
        var bestUnits = 0L
        var bestPieceCount = Int.MAX_VALUE
        var bestCombo = IntArray(n)
        val currCombo = IntArray(n)
        var visitCount = 0

        fun isBetter(units: Long, pieces: Int): Boolean {
            if (units != bestUnits) return units > bestUnits
            return pieces < bestPieceCount
        }

        fun dfs(idx: Int, curUnits: Long, curPieces: Int) {
            if (visitCount >= MAX_DFS_VISITS) return
            visitCount++

            if (isBetter(curUnits, curPieces)) {
                bestUnits = curUnits
                bestPieceCount = curPieces
                bestCombo = currCombo.copyOf()
            }
            if (bestUnits == dfsOptimalCapUnits && curPieces >= bestPieceCount) return
            if (idx >= n) return
            if (curUnits + suffixMax[idx] < bestUnits) return

            val plate = activeCandidates[idx]
            val maxByTarget = ((targetPerSideUnits - curUnits) / plate.units).toInt()
            val maxTake = min(plate.maxPerSideCount, maxByTarget)
            for (count in maxTake downTo 0) {
                val nextUnits = curUnits + count * plate.units
                val nextPieces = curPieces + count
                if (bestUnits == dfsOptimalCapUnits && nextPieces >= bestPieceCount) {
                    continue
                }
                currCombo[idx] = count
                dfs(idx + 1, nextUnits, nextPieces)
            }
            currCombo[idx] = 0
        }

        dfs(0, 0L, 0)

        val resultPlates = buildList {
            for (i in 0 until n) {
                val count = bestCombo[i]
                if (count > 0) {
                    val cand = activeCandidates[i]
                    add(
                        PlateCount(
                            weightKg = cand.weight,
                            countPerSide = count,
                            maxPairsStock = cand.maxPairsStock
                        )
                    )
                }
            }
        }

        val totalLoadedPerSide = bestUnits.toDouble() / UNIT_SCALE
        val totalCalculated = safeBar + (totalLoadedPerSide * 2.0)
        val remainder = abs(safeTarget - totalCalculated)

        return PlateCalculationResult(
            targetWeightKg = safeTarget,
            barWeightKg = safeBar,
            weightToLoadKg = weightToLoad,
            weightPerSideKg = totalLoadedPerSide,
            platesPerSide = resultPlates,
            totalCalculatedWeightKg = totalCalculated,
            remainderKg = remainder,
            setsOfHandles = safeHandles,
            maxAchievableWeightKg = maxAchievableWeight,
            isCappedByStock = maxFinitePerSideUnits != null && targetPerSideUnits > maxFinitePerSideUnits
        )
    }

    private tailrec fun gcdLong(a: Long, b: Long): Long = if (b == 0L) abs(a) else gcdLong(b, a % b)
}
