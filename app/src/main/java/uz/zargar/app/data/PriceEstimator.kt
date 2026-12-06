package uz.zargar.app.data

import uz.zargar.app.ai.DesignSpec
import uz.zargar.app.ai.ItemType
import uz.zargar.app.ai.Metal
import kotlin.math.abs
import kotlin.math.roundToLong

/** One master in the "Masters for your design" list (A-08). */
data class MasterMatch(
    val master: Master,
    val estimateLow: Long,
    val estimateHigh: Long,
    val readyDays: Int,
    val adjustedRating: Double,
    val score: Double,
    val promoted: Boolean,
    val badges: List<String>,
)

enum class MatchSort(val label: String) { BEST("Best match"), PRICE("Lowest price"), FASTEST("Fastest"), RATING("Highest rating") }

data class MatchQuery(
    val spec: DesignSpec,
    val customerCity: String = "Tashkent",
    val pickup: Boolean = false,
    val budgetMin: Long = 0,
    val budgetMax: Long = 0,
    val minRating: Double = 0.0,
    val maxReadyDays: Int = 0,
    val sort: MatchSort = MatchSort.BEST,
)

/**
 * The spec's matching, pricing and ranking rules:
 *  estimate = w·p_metal + L_type·k_complexity + n_stones·(s_setting + s_supply) + E_engraving
 *  R_adjusted = (C·m + Σr) / (C + n)
 */
object PriceEstimator {
    const val CONFIDENCE = 10.0
    const val APP_MEAN_RATING = 4.6

    fun adjustedRating(ratingSum: Double, count: Int, mean: Double = APP_MEAN_RATING, c: Double = CONFIDENCE): Double =
        (c * mean + ratingSum) / (c + count)

    fun metalOf(spec: DesignSpec): Metal = Metal.parse("${spec.colour} ${spec.metal}") ?: Metal.YELLOW_GOLD

    /** Gold 750 costs more per gram than 585; the table stores 585 prices. */
    private fun finenessFactor(spec: DesignSpec, metal: Metal): Double =
        if (metal != Metal.SILVER && spec.fineness.contains("750")) 750.0 / 585.0 else 1.0

    private fun settingBand(sizeMm: Double): Int = when {
        sizeMm < 2.0 -> 0
        sizeMm <= 5.0 -> 1
        else -> 2
    }

    /** Returns the estimate as a (low, high) range from the weight range, or null if the master can't price it. */
    fun estimate(spec: DesignSpec, t: PriceTable): Pair<Long, Long>? {
        val metal = metalOf(spec)
        val perGram = t.metalPerGram[metal] ?: return null
        val labour = t.baseLabour[spec.item] ?: return null
        val k = t.complexity[Complexity.parse(spec.complexity)] ?: 1.0
        val stones = spec.stones.sumOf { s ->
            val setting = t.stoneSetting[settingBand(s.sizeMm)]
            val sizeFactor = ((if (s.sizeMm > 0) s.sizeMm else 3.0) / 3.0).let { it * it }.coerceIn(0.2, 6.0)
            val supply = ((t.stoneSupply[StoneKind.parse(s.type)] ?: 0L) * sizeFactor).roundToLong()
            s.count * (setting + supply)
        }
        val engraving = if (spec.engraving.text.isNotBlank()) t.engraving else 0L
        val wMin = spec.weightGMin.coerceAtLeast(0.1)
        val wMax = spec.weightGMax.coerceAtLeast(wMin)
        val p = perGram * finenessFactor(spec, metal)
        fun total(w: Double) = (w * p + labour * k + stones + engraving).roundToLong()
        val low = maxOf(t.minOrder, roundTo(total(wMin), 10_000))
        val high = maxOf(low, roundTo(total(wMax), 10_000))
        return low to high
    }

    private fun roundTo(v: Long, step: Long) = ((v + step / 2) / step) * step

    fun readyDays(master: Master, type: ItemType, customerCity: String, pickup: Boolean): Int {
        val base = master.leadDays[type] ?: 10
        val load = master.activeCustomOrders.toDouble() / master.capacityMax
        val queue = when {
            load >= 0.8 -> 5
            load >= 0.5 -> 2
            else -> 0
        }
        val delivery = when {
            pickup -> 0
            master.city == customerCity -> 1
            else -> 3
        }
        return base + queue + delivery
    }

    fun canMake(m: Master, q: MatchQuery): Boolean {
        val spec = q.spec
        if (!m.verified || m.paused || !m.makesCustom) return false
        if (spec.item !in m.itemTypes) return false
        if (metalOf(spec) !in m.metals) return false
        if (spec.stones.any { it.count > 0 && StoneKind.parse(it.type) !in m.stoneKinds }) return false
        if (spec.stoneCount > 0 && Technique.STONE_SETTING !in m.techniques) return false
        if (spec.engraving.text.isNotBlank() && Technique.ENGRAVING !in m.techniques) return false
        if (m.activeCustomOrders >= m.capacityMax) return false
        if (q.pickup) { if (!m.pickup || m.city != q.customerCity) return false }
        else if (q.customerCity !in m.deliversTo) return false
        return true
    }

    fun match(masters: List<Master>, q: MatchQuery, rotationSeed: Int = 0): List<MasterMatch> {
        val candidates = masters.filter { canMake(it, q) }.mapNotNull { m ->
            val (low, high) = estimate(q.spec, m.prices) ?: return@mapNotNull null
            if (q.budgetMax > 0 && (low > q.budgetMax || high < q.budgetMin)) return@mapNotNull null
            val adj = adjustedRating(m.ratingSum, m.ratingCount)
            if (q.minRating > 0 && adj < q.minRating) return@mapNotNull null
            val days = readyDays(m, q.spec.item, q.customerCity, q.pickup)
            if (q.maxReadyDays > 0 && days > q.maxReadyDays) return@mapNotNull null
            MasterMatch(m, low, high, days, adj, score(m, q, low, high, days, adj), false, badges(m, adj))
        }
        if (candidates.isEmpty()) return emptyList()

        // Promoted slots: Pro, fits the request, rating >= 4.0 once they have 5+ reviews. At most 2, rotated.
        val eligible = candidates.filter { it.master.pro && (it.master.ratingCount < 5 || it.adjustedRating >= 4.0) }
        val promoted = if (eligible.isEmpty()) emptyList() else {
            val start = Math.floorMod(rotationSeed, eligible.size)
            (eligible.drop(start) + eligible.take(start)).take(2).map { it.copy(promoted = true) }
        }
        val promotedIds = promoted.map { it.master.id }.toSet()
        val rest = candidates.filter { it.master.id !in promotedIds }
        val sorted = when (q.sort) {
            MatchSort.BEST -> rest.sortedByDescending { it.score }
            MatchSort.PRICE -> rest.sortedBy { it.estimateLow }
            MatchSort.FASTEST -> rest.sortedBy { it.readyDays }
            MatchSort.RATING -> rest.sortedByDescending { it.adjustedRating }
        }
        return promoted + sorted
    }

    private fun score(m: Master, q: MatchQuery, low: Long, high: Long, days: Int, adj: Double): Double {
        val tags = q.spec.styleTags.map { it.lowercase() }.toSet()
        val fit = if (tags.isEmpty()) 0.5 else tags.count { t -> m.portfolioTags.any { it.contains(t) || t.contains(it) } }.toDouble() / tags.size
        val rating = ((adj - 3.5) / 1.5).coerceIn(0.0, 1.0)
        val price = if (q.budgetMax <= 0) 0.5 else {
            val mid = (low + high) / 2.0
            val target = (q.budgetMin + q.budgetMax) / 2.0
            (1.0 - abs(mid - target) / target).coerceIn(0.0, 1.0)
        }
        val speed = (1.0 - (days - 5) / 25.0).coerceIn(0.0, 1.0)
        val reply = (1.0 - m.replyHours / 24.0).coerceIn(0.0, 1.0)
        return 0.30 * fit + 0.25 * rating + 0.15 * m.onTimeRate + 0.15 * price + 0.10 * speed + 0.05 * reply
    }

    private fun badges(m: Master, adj: Double): List<String> = buildList {
        if (adj >= 4.75 && m.ratingCount >= 50) add("Top rated")
        if (m.replyHours <= 2) add("Replies fast")
    }
}
