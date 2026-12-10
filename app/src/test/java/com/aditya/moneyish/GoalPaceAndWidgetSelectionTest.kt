package com.aditya.moneyish

import com.aditya.moneyish.core.widget.CapWidgetConfigureActivity
import com.aditya.moneyish.core.widget.GoalWidgetConfigureActivity
import com.aditya.moneyish.core.widget.WidgetUpdater
import com.aditya.moneyish.feature.insights.CategoryCap
import com.aditya.moneyish.feature.insights.QuitTracker
import com.aditya.moneyish.feature.insights.SavingsGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class GoalPaceAndWidgetSelectionTest {

    @Test
    fun liveMonthlyPace_recalculatesAfterContributionsWithSameTargetDate() {
        val now = YearMonth.of(2026, 12)
        val goal = SavingsGoal(
            id = "g1",
            name = "Pixel 11 Pro",
            targetAmountMinor = 134_000_00L,
            savedAmountMinor = 104_700_00L,
            monthlyPaceMinor = 9_584_00L, // stale creation-time pace
            targetDateMonthYear = "Nov 2027",
            isPinned = true,
        )

        // 11 months remaining (Dec 2026 -> Nov 2027); 29,300 / 11 = 2663.63 -> ceil = 2,664
        assertEquals(11, goal.remainingMonthsUntilTarget(now))
        assertEquals(2_664_00L, goal.liveMonthlyPaceMinor(now))
        assertFalse(goal.isGoalReached)

        // Adding ₹4,700 more drops remaining to ₹24,600 -> ceil(24600 / 11) = 2,237
        val updated = goal.copy(savedAmountMinor = 109_400_00L)
        assertEquals(2_237_00L, updated.liveMonthlyPaceMinor(now))
    }

    @Test
    fun liveMonthlyPace_returnsZeroWhenGoalReachedAndClampsPastDatesToOneMonth() {
        val now = YearMonth.of(2026, 12)
        val reached = SavingsGoal(
            name = "Emergency",
            targetAmountMinor = 50_000_00L,
            savedAmountMinor = 50_000_00L,
            monthlyPaceMinor = 5_000_00L,
            targetDateMonthYear = "Nov 2027",
        )
        assertTrue(reached.isGoalReached)
        assertEquals(0L, reached.liveMonthlyPaceMinor(now))

        val currentMonthTarget = SavingsGoal(
            name = "Trip",
            targetAmountMinor = 10_000_00L,
            savedAmountMinor = 7_500_00L,
            monthlyPaceMinor = 1_000_00L,
            targetDateMonthYear = "Dec 2026",
        )
        assertEquals(1, currentMonthTarget.remainingMonthsUntilTarget(now))
        assertEquals(2_500_00L, currentMonthTarget.liveMonthlyPaceMinor(now))

        val pastTarget = currentMonthTarget.copy(targetDateMonthYear = "Oct 2026")
        assertEquals(1, pastTarget.remainingMonthsUntilTarget(now))
        assertEquals(2_500_00L, pastTarget.liveMonthlyPaceMinor(now))
    }

    @Test
    fun liveMonthlyPace_fallsBackToStoredPaceWhenTargetUnparseable() {
        val goal = SavingsGoal(
            name = "Custom",
            targetAmountMinor = 20_000_00L,
            savedAmountMinor = 5_000_00L,
            monthlyPaceMinor = 1_500_00L,
            targetDateMonthYear = "Someday",
        )
        assertNull(SavingsGoal.parseTargetMonthYear(goal.targetDateMonthYear))
        assertEquals(1_500_00L, goal.liveMonthlyPaceMinor(YearMonth.of(2026, 12)))
    }

    @Test
    fun widgetSelection_autoFollowsPinnedAndBoardOrder() {
        val g1 = SavingsGoal(id = "g1", name = "Phone", targetAmountMinor = 100_00L, isPinned = false)
        val g2 = SavingsGoal(id = "g2", name = "Laptop", targetAmountMinor = 200_00L, isPinned = true)
        val g3 = SavingsGoal(id = "g3", name = "Trip", targetAmountMinor = 300_00L, isPinned = true)
        val goals = listOf(g1, g2, g3)

        // Board order puts g3 ahead of g2 -> Auto selects g3
        val (autoSelected, autoStale) = WidgetUpdater.resolveConfiguredGoal(
            goals = goals,
            boardOrder = listOf("GOAL:g3", "GOAL:g2"),
            configuredGoalId = GoalWidgetConfigureActivity.VALUE_AUTO_PINNED,
        )
        assertEquals("g3", autoSelected?.id)
        assertFalse(autoStale)

        // Unpinning g3 automatically switches Auto widget to g2
        val goalsAfterUnpin = listOf(g1, g2, g3.copy(isPinned = false))
        val (switchedSelected, _) = WidgetUpdater.resolveConfiguredGoal(
            goals = goalsAfterUnpin,
            boardOrder = listOf("GOAL:g2"),
            configuredGoalId = GoalWidgetConfigureActivity.VALUE_AUTO_PINNED,
        )
        assertEquals("g2", switchedSelected?.id)

        // Locked ID stays pinned to g1 until deleted
        val (lockedSelected, lockedStale) = WidgetUpdater.resolveConfiguredGoal(
            goals = goals,
            boardOrder = listOf("GOAL:g3"),
            configuredGoalId = "g1",
        )
        assertEquals("g1", lockedSelected?.id)
        assertFalse(lockedStale)

        // Deleted locked ID falls back to Auto primary goal and marks preference stale
        val (deletedFallback, deletedStale) = WidgetUpdater.resolveConfiguredGoal(
            goals = listOf(g2, g3),
            boardOrder = listOf("GOAL:g3"),
            configuredGoalId = "g1",
        )
        assertEquals("g3", deletedFallback?.id)
        assertTrue(deletedStale)
    }

    @Test
    fun widgetSelection_capsAndQuitsRespectBoardOrder() {
        val c1 = CategoryCap(id = "c1", categoryId = 1L, categoryName = "Food", limitMinor = 500_00L, isPinned = false)
        val c2 = CategoryCap(id = "c2", categoryId = 2L, categoryName = "Travel", limitMinor = 800_00L, isPinned = true)
        val c3 = CategoryCap(id = "c3", categoryId = 3L, categoryName = "Shopping", limitMinor = 900_00L, isPinned = true)

        val (capAuto, capStale) = WidgetUpdater.resolveConfiguredCap(
            caps = listOf(c1, c2, c3),
            boardOrder = listOf("CAP:c3", "CAP:c2"),
            configuredCapId = CapWidgetConfigureActivity.VALUE_AUTO_PINNED,
        )
        assertEquals("c3", capAuto?.id)
        assertFalse(capStale)

        val (capDeletedFallback, capDeletedStale) = WidgetUpdater.resolveConfiguredCap(
            caps = listOf(c2, c3),
            boardOrder = listOf("CAP:c2"),
            configuredCapId = "deleted-id",
        )
        assertEquals("c2", capDeletedFallback?.id)
        assertTrue(capDeletedStale)

        val q1 = QuitTracker(id = "q1", title = "Coffee", isPinned = true)
        val q2 = QuitTracker(id = "q2", title = "Soda", isPinned = true)
        assertEquals("q2", WidgetUpdater.selectPrimaryQuit(listOf(q1, q2), listOf("QUIT:q2", "QUIT:q1"))?.id)
    }

    @Test
    fun widgetTextSizing_preservesFullSizeForSmallAmountsAndScalesDownForLargeAmounts() {
        // Goal 4x2 Hero: small amounts keep full 33sp; lakh+ amounts scale down cleanly
        assertEquals(33f, WidgetUpdater.goalHeroAmountTextSizeSp("₹20,100", "of ₹55,000"), 0.01f)
        assertEquals(33f, WidgetUpdater.goalHeroAmountTextSizeSp("₹500", "of ₹12,00,000"), 0.01f)
        assertEquals(22f, WidgetUpdater.goalHeroAmountTextSizeSp("₹3,07,000", "of ₹12,00,000"), 0.01f)
        assertEquals(16.5f, WidgetUpdater.goalHeroAmountTextSizeSp("₹1,00,00,000", "of ₹5,00,00,000"), 0.01f)

        // Bill Cap 2x2: small stays 40sp; large scales down
        assertEquals(40f, WidgetUpdater.billCapLeftTextSizeSp("₹250"), 0.01f)
        assertEquals(22.5f, WidgetUpdater.billCapLeftTextSizeSp("₹1,25,000"), 0.01f)

        // Safe Spend 2x2: small stays 28sp; large scales down
        assertEquals(28f, WidgetUpdater.safeSpendAmountTextSizeSp("793"), 0.01f)
        assertEquals(19.5f, WidgetUpdater.safeSpendAmountTextSizeSp("1,25,000"), 0.01f)

        // Month Overview 4x2: small stays 42sp / 34sp; large scales down
        assertEquals(42f, WidgetUpdater.monthLeftTextSizeSp("₹793"), 0.01f)
        assertEquals(26f, WidgetUpdater.monthLeftTextSizeSp("₹1,25,000"), 0.01f)
        assertEquals(34f, WidgetUpdater.nextBillAmountTextSizeSp("₹349"), 0.01f)
        assertEquals(22f, WidgetUpdater.nextBillAmountTextSizeSp("₹1,25,000"), 0.01f)

        // Quit Streak 2x2: 1..99 stays 62sp; 100+ scales down
        assertEquals(62f, WidgetUpdater.quitDaysTextSizeSp("17"), 0.01f)
        assertEquals(48f, WidgetUpdater.quitDaysTextSizeSp("365"), 0.01f)
    }
}
