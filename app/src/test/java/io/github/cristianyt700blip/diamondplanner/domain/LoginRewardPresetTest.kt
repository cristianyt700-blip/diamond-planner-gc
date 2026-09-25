package io.github.cristianyt700blip.diamondplanner.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginRewardPresetTest {
    @Test
    fun defaultCycleUsesDaysTwoSixNineAndThirteen() {
        val rewards = defaultLoginRewards()

        assertEquals(listOf(2, 6, 9, 13), rewards.map { it.dayOfCycle })
        assertEquals(listOf("login_day_2", "login_day_6", "login_day_9", "login_day_13"), rewards.map { it.id })
        assertTrue(rewards.all { it.amount == 5L })
        assertTrue(rewards.all { it.date == null })
    }

    @Test
    fun defaultCycleGrantsExactlyTwentyDiamonds() {
        assertEquals(20L, defaultLoginRewards().sumOf { it.amount })
        assertEquals(LOGIN_REWARD_CYCLE_TOTAL, defaultLoginRewards().sumOf { it.amount })
        assertEquals(LOGIN_REWARD_DAYS, defaultLoginRewards().map { it.dayOfCycle })
    }

    @Test
    fun legacyPresetIsDetectedAndMigrated() {
        val legacy = listOf(
            RewardRule("login_day_2", 5L, 2),
            RewardRule("login_day_5", 5L, 5),
            RewardRule("login_day_8", 5L, 8),
            RewardRule("login_day_11", 5L, 11),
        )

        assertTrue(isLegacyDefaultLoginRewards(legacy))
        assertEquals(defaultLoginRewards(), migrateLoginRewards(legacy))
    }

    @Test
    fun customizedRewardsAreNotMigrated() {
        val customized = listOf(
            RewardRule("login_day_2", 7L, 2),
            RewardRule("login_day_5", 5L, 5),
            RewardRule("login_day_8", 5L, 8),
            RewardRule("login_day_11", 5L, 11),
        )

        assertFalse(isLegacyDefaultLoginRewards(customized))
        assertEquals(customized, migrateLoginRewards(customized))
    }

    @Test
    fun rewardsWithCustomDaysAreNotMigrated() {
        val customDays = listOf(
            RewardRule("login_day_1", 5L, 1),
            RewardRule("login_day_2", 5L, 2),
            RewardRule("login_day_5", 5L, 5),
            RewardRule("login_day_8", 5L, 8),
        )

        assertFalse(isLegacyDefaultLoginRewards(customDays))
        assertEquals(customDays, migrateLoginRewards(customDays))
    }

    @Test
    fun currentDefaultIsNotConsideredLegacy() {
        assertFalse(isLegacyDefaultLoginRewards(defaultLoginRewards()))
        assertEquals(defaultLoginRewards(), migrateLoginRewards(defaultLoginRewards()))
    }

    @Test
    fun migratedCycleGrantsTwentyDiamondsInThePeriod() {
        val projection = successfulProjection(
            calculationInput(
                targetDate = TEST_START_DATE.plusDays(13),
                sources = listOf(
                    LoginRewardSource(
                        "standard_login_reward",
                        startDate = TEST_START_DATE,
                        cycleDurationDays = 14,
                        rewards = migrateLoginRewards(
                            listOf(
                                RewardRule("login_day_2", 5L, 2),
                                RewardRule("login_day_5", 5L, 5),
                                RewardRule("login_day_8", 5L, 8),
                                RewardRule("login_day_11", 5L, 11),
                            ),
                        ),
                        enabled = true,
                    ),
                ),
            ),
        )

        assertEquals(4L, projection.breakdown.single().occurrences)
        assertEquals(LOGIN_REWARD_CYCLE_TOTAL, projection.additionalDiamonds)
        assertEquals(20L, projection.projectedDiamonds)
    }

    @Test
    fun loginRewardSourceReportsConfiguredCycleTotal() {
        val source = LoginRewardSource("standard_login_reward", startDate = TEST_START_DATE, rewards = defaultLoginRewards())

        assertEquals(LOGIN_REWARD_CYCLE_TOTAL, source.totalConfiguredAmount())
        assertEquals(LOGIN_REWARD_CYCLE_TOTAL, source.amount)
    }
}