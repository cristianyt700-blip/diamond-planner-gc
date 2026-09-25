package io.github.cristianyt700blip.diamondplanner.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Pure calculation engine. Date limits are inclusive; advanced event end is exclusive. */
object DiamondCalculationEngine {
    private data class Occurrence(val key: String, val dateTime: LocalDateTime, val amount: Long)

    fun calculate(input: CalculationInput): CalculationResult {
        validate(input)?.let { return CalculationResult.Failure(it) }
        return try {
            calculateInternal(input)
        } catch (_: DateTimeException) {
            CalculationResult.Failure(CalculationError(CalculationErrorCode.INVALID_EVENT))
        } catch (_: ArithmeticException) {
            CalculationResult.Failure(CalculationError(CalculationErrorCode.OVERFLOW))
        }
    }

    private fun calculateInternal(input: CalculationInput): CalculationResult {
        val requestedFirstDate = if (input.includeStartDate) input.startDate else input.startDate.plusDays(1)
        // A start date already in the past must not inflate the projection: the period begins on the
        // reference date at the earliest. "Include start date" is still honoured, because it is applied
        // before the clamp, so a start date equal to the reference date is only dropped when excluded.
        val firstDate = if (requestedFirstDate.isBefore(input.todayDate)) input.todayDate else requestedFirstDate
        val lastDate = input.targetDate
        val effectiveDays = if (firstDate.isAfter(lastDate)) 0L
        else Math.addExact(ChronoUnit.DAYS.between(firstDate, lastDate), 1L)
        val zone = runCatching { ZoneId.of(input.zoneId) }.getOrElse { ZoneId.systemDefault() }
        val breakdown = ArrayList<BreakdownLine>(input.sources.size)
        val allOccurrences = ArrayList<Pair<DiamondSource, Occurrence>>()
        var additionalDiamonds = 0L
        input.sources.forEach { source ->
            try {
                val raw = if (source.enabled && source.includeInCalculation) {
                    occurrences(source, input, firstDate, lastDate, zone)
                } else emptyList()
                val unique = LinkedHashMap<String, Occurrence>()
                raw.forEach { unique.putIfAbsent(it.key, it) }
                var total = 0L
                unique.values.forEach { total = Math.addExact(total, it.amount) }
                additionalDiamonds = Math.addExact(additionalDiamonds, total)
                unique.values.forEach { allOccurrences += source to it }
                breakdown += BreakdownLine(
                    sourceId = source.id,
                    name = source.name,
                    type = sourceType(source),
                    enabled = source.enabled,
                    included = source.enabled && source.includeInCalculation && unique.isNotEmpty(),
                    occurrences = unique.size.toLong(),
                    amountPerOccurrence = source.amount,
                    total = total,
                    eventDate = eventDate(source),
                    loginCycleStartDate = (source as? LoginCycleSource)?.let {
                        input.startDate.plusDays(it.cycleStartOffsetDays.toLong())
                    },
                    loginCycleDurationDays = (source as? LoginCycleSource)?.cycleDurationDays,
                    category = source.category(),
                    nextRewardDates = unique.values.map { it.dateTime }.sorted().take(8),
                )
            } catch (_: ArithmeticException) {
                return CalculationResult.Failure(
                    CalculationError(CalculationErrorCode.OVERFLOW, sourceId = source.id),
                )
            }
        }
        val projected = Math.addExact(input.currentDiamonds, additionalDiamonds)
        val target = input.targetDiamonds
        val remaining = target?.let { (it - projected).coerceAtLeast(0L) } ?: 0L
        val excess = target?.let { (projected - it).coerceAtLeast(0L) } ?: 0L
        val upcoming = allOccurrences.asSequence()
            .filter { (_, occurrence) -> !occurrence.dateTime.isBefore(input.todayDate.atStartOfDay()) }
            .filter { (_, occurrence) -> !occurrence.dateTime.toLocalDate().isAfter(lastDate) }
            .sortedBy { (_, occurrence) -> occurrence.dateTime }
            .take(20)
            .map { (source, occurrence) ->
                UpcomingReward(source.id, source.name, occurrence.amount, occurrence.dateTime, source.category(), source.icon())
            }.toList()
        val categoryTotals = breakdown.groupBy { it.category }.mapValues { (_, lines) ->
            lines.fold(0L) { total, line -> Math.addExact(total, line.total) }
        }
        val average = if (effectiveDays > 0L) {
            BigDecimal.valueOf(additionalDiamonds).divide(BigDecimal.valueOf(effectiveDays), 2, RoundingMode.HALF_UP)
        } else BigDecimal.ZERO.setScale(2)
        val daysRemaining = ChronoUnit.DAYS.between(input.todayDate, input.targetDate).coerceAtLeast(0L)
        val estimatedDaysToTarget = estimateDaysToTarget(remaining, average)
        return CalculationResult.Success(Projection(
            currentDiamonds = input.currentDiamonds,
            startDate = input.startDate,
            targetDate = input.targetDate,
            effectiveEndDate = lastDate.takeUnless { effectiveDays == 0L },
            includeStartDate = input.includeStartDate,
            effectiveDays = effectiveDays,
            weeklyCalculationMode = input.weeklyCalculationMode,
            breakdown = breakdown,
            additionalDiamonds = additionalDiamonds,
            projectedDiamonds = projected,
            targetDiamonds = target,
            remainingDiamonds = remaining,
            excessDiamonds = excess,
            progressPercent = progress(projected, target),
            targetReached = target?.let { projected >= it },
            averagePerDay = average,
            daysRemaining = daysRemaining,
            categoryTotals = categoryTotals,
            upcomingRewards = upcoming,
            estimatedDaysToTarget = estimatedDaysToTarget,
        ))
    }

    /**
     * Estimated days needed to cover the missing diamonds using the average obtained in the
     * selected period. This is deliberately independent from the period length and from
     * [daysRemaining]; it returns null when there is nothing to estimate.
     */
    private fun estimateDaysToTarget(remaining: Long, averagePerDay: BigDecimal): Long? {
        if (remaining <= 0L) return null
        if (averagePerDay.signum() <= 0) return null
        val needed = BigDecimal.valueOf(remaining).divide(averagePerDay, 0, RoundingMode.CEILING)
        return needed.toLong().coerceAtLeast(1L)
    }

    private fun validate(input: CalculationInput): CalculationError? {
        if (input.currentDiamonds < 0L) return CalculationError(CalculationErrorCode.NEGATIVE_CURRENT_DIAMONDS)
        if (input.targetDiamonds?.let { it < 0L } == true) return CalculationError(CalculationErrorCode.NEGATIVE_TARGET_DIAMONDS)
        if (input.targetDate.isBefore(input.startDate)) return CalculationError(CalculationErrorCode.INVALID_DATE_RANGE)
        val ids = HashSet<String>()
        input.sources.forEach { source ->
            if (source.id.isBlank()) return CalculationError(CalculationErrorCode.INVALID_SOURCE_ID, sourceId = source.id)
            if (!ids.add(source.id)) return CalculationError(CalculationErrorCode.DUPLICATE_SOURCE_ID, sourceId = source.id)
            if (source.amount < 0L) return CalculationError(CalculationErrorCode.NEGATIVE_AMOUNT, sourceId = source.id)
            when (source) {
                is LoginCycleSource -> {
                    if (source.cycleStartOffsetDays < 0 || source.cycleDurationDays <= 0) {
                        return CalculationError(CalculationErrorCode.INVALID_LOGIN_CYCLE, sourceId = source.id)
                    }
                }
                is LoginRewardSource -> {
                    if (source.rewards.any { it.amount < 0L }) {
                        return CalculationError(CalculationErrorCode.NEGATIVE_AMOUNT, sourceId = source.id)
                    }
                    val cycleDays = source.rewards.map { it.dayOfCycle }
                    val invalid = source.cycleDurationDays <= 0 ||
                        source.rewards.isEmpty() ||
                        source.endDate?.isBefore(source.startDate) == true ||
                        source.rewards.any { rule ->
                            val day = rule.dayOfCycle
                            rule.date != null || day == null || day < 1 || day > source.cycleDurationDays
                        } ||
                        cycleDays.distinct().size != cycleDays.size
                    if (invalid) {
                        return CalculationError(CalculationErrorCode.INVALID_LOGIN_CYCLE, sourceId = source.id)
                    }
                }
                is SpecialLoginSource -> {
                    if (source.everyNDays <= 0 || source.rewards.any { it.amount < 0L }) {
                        return CalculationError(CalculationErrorCode.INVALID_EVENT, sourceId = source.id)
                    }
                }
                is AdvancedEventSource -> {
                    if (source.everyNDays <= 0 || source.rewards.any { it.amount < 0L }) {
                        return CalculationError(CalculationErrorCode.INVALID_EVENT, sourceId = source.id)
                    }
                }
                else -> Unit
            }
        }
        return null
    }

    private fun occurrences(
        source: DiamondSource,
        input: CalculationInput,
        firstDate: LocalDate,
        lastDate: LocalDate,
        zone: ZoneId,
    ): List<Occurrence> {
        if (lastDate.isBefore(firstDate)) return emptyList()
        return when (source) {
            is DailyMissionSource, is CustomDailySource, is KnighthoodLoginSource ->
                dates(firstDate, lastDate).map { date -> occurrence(source.id, "date:$date", date, source.amount) }
            is WeeklyMissionSource, is WeeklyPvpSource, is CustomWeeklySource ->
                weeklyDates(firstDate, lastDate, input).map { date -> occurrence(source.id, "date:$date", date, source.amount) }
            is LoginCycleSource -> legacyLoginDates(source, input, firstDate, lastDate)
                .map { date -> occurrence(source.id, "date:$date", date, source.amount) }
            is LoginRewardSource -> loginRewardDates(source, firstDate, lastDate)
                .map { (date, reward) -> occurrence(source.id, "reward:${reward.id}:$date", date, reward.amount) }
            is SpecialLoginSource -> specialLoginDates(source, firstDate, lastDate)
                .map { (date, amount) -> occurrence(source.id, "date:$date", date, amount) }
            is OneTimeEventSource -> listOfNotNull(
                occurrence(source.id, "event:${source.date}", source.date, source.amount)
                    .takeIf { !source.date.isBefore(firstDate) && !source.date.isAfter(lastDate) },
            )
            is CustomOneTimeSource -> listOfNotNull(
                occurrence(source.id, "event:${source.date}", source.date, source.amount)
                    .takeIf { !source.date.isBefore(firstDate) && !source.date.isAfter(lastDate) },
            )
            is AdvancedEventSource -> advancedDates(source, firstDate, lastDate, zone)
        }
    }

    private fun dates(first: LocalDate, last: LocalDate): List<LocalDate> {
        val result = ArrayList<LocalDate>()
        var date = first
        while (!date.isAfter(last)) {
            result += date
            date = date.plusDays(1)
        }
        return result
    }

    private fun occurrence(sourceId: String, suffix: String, date: LocalDate, amount: Long): Occurrence =
        Occurrence("$sourceId:$suffix", date.atStartOfDay(), amount)

    private fun weeklyDates(first: LocalDate, last: LocalDate, input: CalculationInput): List<LocalDate> =
        when (val mode = input.weeklyCalculationMode) {
            WeeklyCalculationMode.CompleteWeeks ->
                generateSequence(first.plusDays(6L)) { it.plusDays(7L) }.takeWhile { !it.isAfter(last) }.toList()
            is WeeklyCalculationMode.ResetDay -> dates(first, last).filter { it.dayOfWeek == mode.dayOfWeek }
        }

    private fun legacyLoginDates(source: LoginCycleSource, input: CalculationInput, first: LocalDate, last: LocalDate): List<LocalDate> {
        val start = input.startDate.plusDays(source.cycleStartOffsetDays.toLong())
        val end = start.plusDays(source.cycleDurationDays.toLong() - 1L)
        return dates(maxOf(start, first), minOf(end, last))
    }

    private fun loginRewardDates(source: LoginRewardSource, first: LocalDate, last: LocalDate): List<Pair<LocalDate, RewardRule>> {
        val result = ArrayList<Pair<LocalDate, RewardRule>>()
        var cycleStart = source.startDate
        var cycle = 0
        while (!cycleStart.isAfter(last) && (source.repeats || cycle == 0)) {
            source.rewards.forEach { rule ->
                val date = rule.date ?: cycleStart.plusDays((rule.dayOfCycle ?: 1).toLong() - 1L)
                if (!date.isBefore(first) && !date.isAfter(last) && !date.isBefore(source.startDate) &&
                    (source.endDate == null || !date.isAfter(source.endDate))
                ) result += date to rule
            }
            cycle++
            cycleStart = cycleStart.plusDays(source.cycleDurationDays.toLong())
        }
        return result
    }

    private fun specialLoginDates(source: SpecialLoginSource, first: LocalDate, last: LocalDate): List<Pair<LocalDate, Long>> {
        val end = minOf(source.endDate ?: last, last)
        val values = when (source.recurrence) {
            RecurrenceType.ONCE -> listOf(source.startDate)
            RecurrenceType.DAILY -> dates(maxOf(source.startDate, first), end)
            RecurrenceType.EVERY_N_DAYS -> generateSequence(maxOf(source.startDate, first)) { it.plusDays(source.everyNDays.toLong()) }
                .takeWhile { !it.isAfter(end) }.toList()
            RecurrenceType.WEEKLY -> dates(maxOf(source.startDate, first), end).filter { it.dayOfWeek == source.startDate.dayOfWeek }
            RecurrenceType.SELECTED_WEEKDAYS -> dates(maxOf(source.startDate, first), end).filter { it.dayOfWeek in source.selectedWeekdays }
            RecurrenceType.EXACT_DATES -> source.exactDates
        }
        return values.filter { !it.isBefore(source.startDate) && !it.isAfter(last) }
            .map { date ->
                date to if (source.rewards.isEmpty()) source.amount else source.rewards.fold(0L) { total, reward ->
                    Math.addExact(total, reward.amount)
                }
            }
    }

    private fun advancedDates(source: AdvancedEventSource, first: LocalDate, last: LocalDate, zone: ZoneId): List<Occurrence> {
        val startDate = source.startDateTime.toLocalDate()
        val endDate = source.endDateTime?.toLocalDate() ?: last
        val values = when (source.recurrence) {
            RecurrenceType.ONCE -> listOf(startDate)
            RecurrenceType.DAILY -> dates(maxOf(startDate, first), minOf(endDate, last))
            RecurrenceType.EVERY_N_DAYS -> generateSequence(maxOf(startDate, first)) { it.plusDays(source.everyNDays.toLong()) }
                .takeWhile { !it.isAfter(minOf(endDate, last)) }.toList()
            RecurrenceType.WEEKLY -> dates(maxOf(startDate, first), minOf(endDate, last)).filter { it.dayOfWeek == startDate.dayOfWeek }
            RecurrenceType.SELECTED_WEEKDAYS -> dates(maxOf(startDate, first), minOf(endDate, last)).filter { it.dayOfWeek in source.selectedWeekdays }
            RecurrenceType.EXACT_DATES -> source.exactDates
        }
        val firstInstant = first.atStartOfDay(zone).toInstant()
        val lastInstant = last.plusDays(1).atStartOfDay(zone).toInstant()
        return values.flatMap { date ->
            val dateTime = if (source.recurrence == RecurrenceType.ONCE) source.startDateTime else LocalDateTime.of(date, source.deliveryTime)
            val instant = dateTime.atZone(zone).toInstant()
            val endInstant = source.endDateTime?.atZone(zone)?.toInstant()
            if (instant >= firstInstant && instant < lastInstant && (endInstant == null || instant.isBefore(endInstant))) {
                val amount = if (source.rewards.isEmpty()) source.amount else source.rewards.fold(0L) { total, reward ->
                    Math.addExact(total, reward.amount)
                }
                listOf(Occurrence("${source.id}:advanced:$date", dateTime, amount))
            } else emptyList()
        }
    }

    private fun eventDate(source: DiamondSource): LocalDate? = when (source) {
        is OneTimeEventSource -> source.date
        is CustomOneTimeSource -> source.date
        is AdvancedEventSource -> source.startDateTime.toLocalDate()
        else -> null
    }

    private fun sourceType(source: DiamondSource): SourceType = when (source) {
        is DailyMissionSource -> SourceType.DAILY_MISSION
        is WeeklyMissionSource -> SourceType.WEEKLY_MISSION
        is KnighthoodLoginSource -> SourceType.KNIGHTHOOD_LOGIN
        is WeeklyPvpSource -> SourceType.WEEKLY_PVP
        is LoginRewardSource -> SourceType.LOGIN_REWARD
        is LoginCycleSource -> SourceType.LOGIN_CYCLE
        is SpecialLoginSource -> SourceType.SPECIAL_LOGIN
        is OneTimeEventSource -> SourceType.EVENT
        is AdvancedEventSource -> SourceType.ADVANCED_EVENT
        is CustomDailySource -> SourceType.CUSTOM_DAILY
        is CustomWeeklySource -> SourceType.CUSTOM_WEEKLY
        is CustomOneTimeSource -> SourceType.CUSTOM_ONE_TIME
    }

    private fun progress(projected: Long, target: Long?): BigDecimal? {
        if (target == null) return null
        if (target == 0L) return BigDecimal("100.00")
        return BigDecimal.valueOf(projected).multiply(BigDecimal.valueOf(100L))
            .divide(BigDecimal.valueOf(target), 2, RoundingMode.HALF_UP)
            .coerceAtMost(BigDecimal("100.00"))
    }
}
