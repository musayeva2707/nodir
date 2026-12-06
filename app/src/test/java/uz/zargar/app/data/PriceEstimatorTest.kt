package uz.zargar.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.zargar.app.ai.DesignSpec
import uz.zargar.app.ai.EngravingSpec
import uz.zargar.app.ai.ItemType
import uz.zargar.app.ai.Metal
import uz.zargar.app.ai.StoneSpec

class PriceEstimatorTest {

    private val table = PriceTable(
        metalPerGram = mapOf(Metal.YELLOW_GOLD to 800_000L),
        baseLabour = mapOf(ItemType.RING to 350_000L),
    )

    private val ring = DesignSpec(
        itemType = "ring", metal = "Yellow gold", fineness = "585", colour = "yellow",
        weightGMin = 3.0, weightGMax = 3.5,
        stones = listOf(StoneSpec(type = "cubic zirconia", colour = "white", count = 1, sizeMm = 3.0)),
        engraving = EngravingSpec(text = "A+K"),
        complexity = "medium",
    )

    @Test fun estimateFollowsTheFormula() {
        // w·p + L·k + n·(setting + supply) + engraving
        // low:  3.0·800 000 + 350 000·1.3 + 1·(60 000 + 15 000) + 80 000 = 3 010 000
        // high: 3.5·800 000 + 455 000 + 75 000 + 80 000 = 3 410 000
        assertEquals(3_010_000L to 3_410_000L, PriceEstimator.estimate(ring, table))
    }

    @Test fun estimateNeverGoesBelowTheMinimumOrder() {
        val tiny = ring.copy(weightGMin = 0.1, weightGMax = 0.1, stones = emptyList(), engraving = EngravingSpec(), complexity = "simple")
        val (low, high) = PriceEstimator.estimate(tiny, table.copy(minOrder = 900_000))!!
        assertEquals(900_000L, low)
        assertTrue(high >= low)
    }

    @Test fun gold750CostsMoreThan585() {
        val (low585, _) = PriceEstimator.estimate(ring, table)!!
        val (low750, _) = PriceEstimator.estimate(ring.copy(fineness = "750"), table)!!
        assertTrue(low750 > low585)
    }

    @Test fun unknownMetalOrTypeCannotBePriced() {
        assertEquals(null, PriceEstimator.estimate(ring.copy(itemType = "bracelet"), table))
        assertEquals(null, PriceEstimator.estimate(ring.copy(metal = "Silver", colour = "silver", fineness = "925"), table))
    }

    @Test fun adjustedRatingPullsFewReviewsTowardsTheMean() {
        // (C·m + Σr) / (C + n) with C = 10, m = 4.6: two 5-star reviews → 56 / 12
        assertEquals(56.0 / 12.0, PriceEstimator.adjustedRating(10.0, 2), 1e-9)
        // Many reviews: close to the real average.
        assertEquals(4.9, PriceEstimator.adjustedRating(4.9 * 1000, 1000), 0.01)
    }

    @Test fun matchingSkipsPausedMastersAndCapsPromotedSlots() {
        val q = MatchQuery(spec = ring.copy(stones = emptyList(), engraving = EngravingSpec()), customerCity = "Tashkent")
        val result = PriceEstimator.match(SampleData.masters, q)
        assertFalse(result.isEmpty())
        assertTrue(result.none { it.master.paused })
        val promoted = result.filter { it.promoted }
        assertTrue(promoted.size <= 2)
        assertTrue(promoted.all { it.master.pro })
        // Promoted entries come first.
        assertEquals(promoted, result.take(promoted.size))
    }

    @Test fun budgetFilterDropsMastersOutsideTheRange() {
        val q = MatchQuery(spec = ring, customerCity = "Tashkent", budgetMin = 1, budgetMax = 1_000_000)
        val result = PriceEstimator.match(SampleData.masters, q)
        assertTrue(result.all { it.estimateLow <= 1_000_000 })
    }

    @Test fun everyMatchCanActuallyMakeThePiece() {
        val q = MatchQuery(spec = ring, customerCity = "Samarkand")
        PriceEstimator.match(SampleData.masters, q).forEach {
            assertTrue(PriceEstimator.canMake(it.master, q))
            assertNotNull(PriceEstimator.estimate(ring, it.master.prices))
        }
    }
}
