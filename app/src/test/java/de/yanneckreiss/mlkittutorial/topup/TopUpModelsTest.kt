package de.yanneckreiss.mlkittutorial.topup

import de.yanneckreiss.mlkittutorial.home.ActivityItem
import de.yanneckreiss.mlkittutorial.home.activityText
import de.yanneckreiss.mlkittutorial.home.formatRand
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutOutlook
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutUrgency
import de.yanneckreiss.mlkittutorial.topup.data.TopUp
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Log a top-up (progress 2.9): input rules, preview and copy. */
class TopUpModelsTest {

    private val today = LocalDate(2026, 11, 30)
    private val now = 1_764_500_000_000L
    private val est = RunOutOutlook.Estimate(36.2, 12.5, 2.896, LocalDate(2026, 12, 2), today, RunOutUrgency.Critical)

    @Test
    fun parsesNumbersLikePeopleTypeThem() {
        assertNull(parseAmount("  "))
        assertEquals(120.5, parseAmount("120,5")!!, 0.0)
        assertEquals(1200.0, parseAmount("1 200")!!, 0.0)
        assertTrue(parseAmount("12a")!!.isNaN())
    }

    @Test
    fun validation() {
        assertNull(unitsError(""))
        assertEquals("Units must be more than 0", unitsError("0"))
        assertTrue(unitsError("9000")!!.startsWith("That's more than"))
        assertEquals("Enter the units as a number, like 120.5", unitsError("abc"))
        assertEquals("Enter the amount in rand, like 350", amountError("-5"))
        assertNull(amountError(""))
        assertEquals(120.0, savableUnits("120", "")!!, 0.0)
        assertNull(savableUnits("120", "abc")) // a bad amount blocks saving
        assertNull(savableUnits("", "350"))
    }

    @Test
    fun previewMatchesThePrototype() {
        assertEquals(TopUpPreview.Now(36.2, 2.896), topUpPreview(est, null, null))
        val after = topUpPreview(est, 120.0, 350.0) as TopUpPreview.After
        assertEquals(156.2, after.left, 1e-9)
        assertEquals(12.496, after.days, 1e-9)
        assertEquals("R2.92 per kWh", perKwhText(after.perKwh!!))
        assertNull((topUpPreview(est, 120.0, null) as TopUpPreview.After).perKwh)
    }

    @Test
    fun noEstimateSaysWhy() {
        val needs = topUpPreview(RunOutOutlook.NeedsReadings(1), 120.0, 350.0) as TopUpPreview.NoEstimate
        assertEquals("R2.92 per kWh · Log 2 more meter readings, a day apart, to see how long your units last.", noEstimateText(needs))
        val notPrepaid = topUpPreview(null, null, null) as TopUpPreview.NoEstimate
        assertEquals("Your meter readings go up, not down, so there's no prepaid balance to add this to.", noEstimateText(notPrepaid))
    }

    @Test
    fun lastTopUpHelp() {
        assertNull(lastTopUpText(null, today, now))
        assertEquals(
            "Last top-up: R350 for 120.0 kWh, yesterday",
            lastTopUpText(TopUp(timestamp = 0, date = "2026-11-29", unitsKwh = 120.0, amountRand = 350.0), today, now),
        )
        assertEquals(
            "Last top-up: 80.0 kWh, on 12 Nov",
            lastTopUpText(TopUp(timestamp = 0, date = "2026-11-12", unitsKwh = 80.0), today, now),
        )
    }

    @Test
    fun activityCopy() {
        assertEquals(
            "You topped up 120.0 kWh for R350" to "Prepaid electricity",
            activityText(ActivityItem(UtilityType.ELECTRICITY, 120.0, "Just now", isTopUp = true, amountRand = 350.0)),
        )
        assertEquals(
            "You logged 3 732.8 kWh" to "Electricity reading",
            activityText(ActivityItem(UtilityType.ELECTRICITY, 3732.8, "28 Oct")),
        )
        assertEquals("1 250", formatRand(1250.0))
        assertEquals("349.50", formatRand(349.5))
    }
}
