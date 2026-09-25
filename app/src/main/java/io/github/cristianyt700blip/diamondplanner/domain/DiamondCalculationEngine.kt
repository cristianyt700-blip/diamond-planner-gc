package io.github.cristianyt700blip.diamondplanner.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DateTimeException
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object DiamondCalculationEngine {
    fun calculate(input: CalculationInput): CalculationResult {
        validate(input)?.let { return CalculationResult.Failure(it) }
        return try {
            calculateInternal(input)
        } catch (_: DateTimeException) {
            CalculationResult.Failure(
                failure(
                    CalculationErrorCode.INVALID_LOGIN_CYCLE,
                    "No se puede representar el ciclo de inicio de sesión con las fechas recibidas.",
                ),
            )
        }
    }

    private fun calculateInternal(input: CalculationInput): CalculationResult {
        val daysBetween = ChronoUnit.DAYS.between(input.startDate, input.targetDate)
        val effectiveDays = if (input.includeStartDate) {
            Math.addExact(daysBetween, 1L)
        } else {
            daysBetween
        }
        val effectiveEndDate = if (effectiveDays == 0L) {
            null
        } else {
            input.targetDate.minusDays(if (input.includeStartDate) 0L else 1L)
        }

        val breakdown = ArrayList<BreakdownLine>(input.sources.size)
        var additionalDiamonds = 0L
        for (source in input.sources) {
            val occurrences = if (source.enabled) {
                occurrences(source, input, effectiveDays, effectiveEndDate)
            } else {
                0L
            }
            val total = safeMultiply(occurrences, source.amount)
                ?: return overflow(source.id)
            additionalDiamonds = safeAdd(additionalDiamonds, total)
                ?: return overflow(source.id)
            breakdown += breakdownLine(source, input, occurrences, total)
        }

        val projectedDiamonds = safeAdd(input.currentDiamonds, additionalDiamonds)
            ?: return overflow(null)
        val target = input.targetDiamonds
        val remaining = if (target != null && projectedDiamonds < target) {
            target - projectedDiamonds
        } else {
            0L
        }
        val excess = if (target != null && projectedDiamonds > target) {
            projectedDiamonds - target
        } else {
            0L
        }
        val reached = target?.let { projectedDiamonds >= it }

        return CalculationResult.Success(
            Projection(
                currentDiamonds = input.currentDiamonds,
                startDate = input.startDate,
                targetDate = input.targetDate,
                effectiveEndDate = effectiveEndDate,
                includeStartDate = input.includeStartDate,
                effectiveDays = effectiveDays,
                weeklyCalculationMode = input.weeklyCalculationMode,
                breakdown = breakdown,
                additionalDiamonds = additionalDiamonds,
                projectedDiamonds = projectedDiamonds,
                targetDiamonds = target,
                remainingDiamonds = remaining,
                excessDiamonds = excess,
                progressPercent = progressPercent(projectedDiamonds, target),
                targetReached = reached,
            ),
        )
    }
    private fun validate(input: CalculationInput): CalculationError? {
        if (input.currentDiamonds < 0L) {
            return failure(
                CalculationErrorCode.NEGATIVE_CURRENT_DIAMONDS,
                "La cantidad actual de diamantes no puede ser negativa.",
            )
        }
        if (input.targetDiamonds != null && input.targetDiamonds < 0L) {
            return failure(
                CalculationErrorCode.NEGATIVE_TARGET_DIAMONDS,
                "El objetivo de diamantes no puede ser negativa.",
            )
        }
        if (input.targetDate.isBefore(input.startDate)) {
            return failure(
                CalculationErrorCode.INVALID_DATE_RANGE,
                "La fecha objetivo no puede ser anterior a la fecha inicial.",
            )
        }

        val ids = HashSet<String>()
        for (source in input.sources) {
            if (source.id.isBlank()) {
                return failure(
                    CalculationErrorCode.INVALID_SOURCE_ID,
                    "Todas las fuentes deben tener un identificador.",
                )
            }
            if (!ids.add(source.id)) {
                return failure(
                    CalculationErrorCode.DUPLICATE_SOURCE_ID,
                    "Hay más de una fuente con el identificador '${source.id}'.",
                    source.id,
                )
            }
            if (source.amount < 0L) {
                return failure(
                    CalculationErrorCode.NEGATIVE_AMOUNT,
                    "La cantidad de '${source.name}' no puede ser negativa.",
                    source.id,
                )
            }
            if (source is LoginCycleSource) {
                if (source.cycleStartOffsetDays < 0 || source.cycleDurationDays <= 0) {
                    return failure(
                        CalculationErrorCode.INVALID_LOGIN_CYCLE,
                        "El ciclo necesita un desplazamiento no negativo y una duración positiva.",
                        source.id,
                    )
                }
                try {
                    sourceCycle(source, input.startDate)
                } catch (_: DateTimeException) {
                    return failure(
                        CalculationErrorCode.INVALID_LOGIN_CYCLE,
                        "El ciclo de inicio de sesión no tiene fechas compatibles.",
                        source.id,
                    )
                }
            }
        }
        return null
    }

    private fun sourceCycle(
        source: LoginCycleSource,
        startDate: LocalDate,
    ): Pair<LocalDate, LocalDate> {
        val cycleStart = startDate.plusDays(source.cycleStartOffsetDays.toLong())
        val cycleEnd = cycleStart.plusDays((source.cycleDurationDays - 1).toLong())
        return cycleStart to cycleEnd
    }

    private fun occurrences(
        source: DiamondSource,
        input: CalculationInput,
        effectiveDays: Long,
        effectiveEndDate: LocalDate?,
    ): Long = when (source) {
        is DailyMissionSource, is CustomDailySource -> effectiveDays
        is WeeklyMissionSource, is WeeklyPvpSource, is CustomWeeklySource ->
            weeklyDeliveries(effectiveDays, input.startDate, input.weeklyCalculationMode)
        is LoginCycleSource -> loginOccurrences(source, input, effectiveEndDate)
        is OneTimeEventSource -> oneTimeOccurrences(source.date, input, effectiveEndDate)
        is CustomOneTimeSource -> oneTimeOccurrences(source.date, input, effectiveEndDate)
    }

    private fun weeklyDeliveries(
        effectiveDays: Long,
        startDate: LocalDate,
        mode: WeeklyCalculationMode,
    ): Long {
        if (effectiveDays <= 0L) return 0L
        return when (mode) {
            WeeklyCalculationMode.CompleteWeeks -> effectiveDays / 7L
            is WeeklyCalculationMode.ResetDay -> {
                val startIndex = startDate.dayOfWeek.value - 1
                val resetIndex = mode.dayOfWeek.value - 1
                val offset = Math.floorMod(resetIndex - startIndex, 7).toLong()
                if (offset >= effectiveDays) {
                    0L
                } else {
                    1L + (effectiveDays - offset - 1L) / 7L
                }
            }
        }
    }

    private fun loginOccurrences(
        source: LoginCycleSource,
        input: CalculationInput,
        effectiveEndDate: LocalDate?,
    ): Long {
        val endDate = effectiveEndDate ?: return 0L
        val (cycleStart, cycleEnd) = sourceCycle(source, input.startDate)
        val overlapStart = if (cycleStart.isBefore(input.startDate)) input.startDate else cycleStart
        val overlapEnd = if (cycleEnd.isAfter(endDate)) endDate else cycleEnd
        if (overlapStart.isAfter(overlapEnd)) return 0L
        return Math.addExact(ChronoUnit.DAYS.between(overlapStart, overlapEnd), 1L)
    }

    private fun oneTimeOccurrences(
        eventDate: LocalDate,
        input: CalculationInput,
        effectiveEndDate: LocalDate?,
    ): Long {
        if (effectiveEndDate == null) return 0L
        return if (!eventDate.isBefore(input.startDate) && !eventDate.isAfter(effectiveEndDate)) 1L else 0L
    }

    private fun breakdownLine(
        source: DiamondSource,
        input: CalculationInput,
        occurrences: Long,
        total: Long,
    ): BreakdownLine {
        val eventDate = when (source) {
            is OneTimeEventSource -> source.date
            is CustomOneTimeSource -> source.date
            else -> null
        }
        val cycle = (source as? LoginCycleSource)?.let { sourceCycle(it, input.startDate) }
        return BreakdownLine(
            sourceId = source.id,
            name = source.name,
            type = sourceType(source),
            enabled = source.enabled,
            included = source.enabled && occurrences > 0L,
            occurrences = occurrences,
            amountPerOccurrence = source.amount,
            total = total,
            eventDate = eventDate,
            loginCycleStartDate = cycle?.first,
            loginCycleDurationDays = (source as? LoginCycleSource)?.cycleDurationDays,
        )
    }

    private fun sourceType(source: DiamondSource): SourceType = when (source) {
        is DailyMissionSource -> SourceType.DAILY_MISSION
        is WeeklyMissionSource -> SourceType.WEEKLY_MISSION
        is WeeklyPvpSource -> SourceType.WEEKLY_PVP
        is LoginCycleSource -> SourceType.LOGIN_CYCLE
        is OneTimeEventSource -> SourceType.EVENT
        is CustomDailySource -> SourceType.CUSTOM_DAILY
        is CustomWeeklySource -> SourceType.CUSTOM_WEEKLY
        is CustomOneTimeSource -> SourceType.CUSTOM_ONE_TIME
    }

    private fun progressPercent(projected: Long, target: Long?): BigDecimal? {
        if (target == null) return null
        if (target == 0L) return BigDecimal("100.00")
        val percent = BigDecimal.valueOf(projected)
            .multiply(BigDecimal.valueOf(100L))
            .divide(BigDecimal.valueOf(target), 2, RoundingMode.HALF_UP)
        return if (percent > BigDecimal("100.00")) BigDecimal("100.00") else percent
    }

    private fun safeAdd(left: Long, right: Long): Long? = try {
        Math.addExact(left, right)
    } catch (_: ArithmeticException) {
        null
    }

    private fun safeMultiply(left: Long, right: Long): Long? = try {
        Math.multiplyExact(left, right)
    } catch (_: ArithmeticException) {
        null
    }

    private fun overflow(sourceId: String?): CalculationResult.Failure = CalculationResult.Failure(
        failure(
            CalculationErrorCode.OVERFLOW,
            "El cálculo supera el rango seguro de números enteros de 64 bits.",
            sourceId,
        ),
    )

    private fun failure(
        code: CalculationErrorCode,
        message: String,
        sourceId: String? = null,
    ): CalculationError = CalculationError(code, message, sourceId)
}

