package uz.zargar.app.data

import uz.zargar.app.ai.ItemType
import uz.zargar.app.ai.Metal

enum class StoneKind { NATURAL, LAB_GROWN, CUBIC_ZIRCONIA;
    companion object {
        fun parse(type: String): StoneKind {
            val t = type.lowercase()
            return when {
                "zircon" in t || "cz" == t.trim() || "cubic" in t -> CUBIC_ZIRCONIA
                "lab" in t -> LAB_GROWN
                else -> NATURAL
            }
        }
    }
}

enum class Technique { ENGRAVING, STONE_SETTING, CASTING_3D, HAND_FORGING, ENAMEL, FILIGREE }

enum class Complexity(val key: String) { SIMPLE("simple"), MEDIUM("medium"), COMPLEX("complex");
    companion object { fun parse(s: String) = entries.firstOrNull { it.key == s.lowercase().trim() } ?: MEDIUM }
}

/** A master's custom price table (spec: "Instant price estimate"). Amounts in so'm. */
data class PriceTable(
    val metalPerGram: Map<Metal, Long>,
    val baseLabour: Map<ItemType, Long>,
    val complexity: Map<Complexity, Double> = mapOf(Complexity.SIMPLE to 1.0, Complexity.MEDIUM to 1.3, Complexity.COMPLEX to 1.7),
    /** Setting price per stone by size band: under 2 mm, 2–5 mm, over 5 mm. */
    val stoneSetting: List<Long> = listOf(25_000, 60_000, 120_000),
    /** Supply price per stone when the master provides it, by kind, for a 3 mm stone. */
    val stoneSupply: Map<StoneKind, Long> = mapOf(
        StoneKind.CUBIC_ZIRCONIA to 15_000,
        StoneKind.LAB_GROWN to 350_000,
        StoneKind.NATURAL to 1_100_000,
    ),
    val engraving: Long = 80_000,
    val rushPct: Int = 25,
    val minOrder: Long = 400_000,
)

data class Master(
    val id: String,
    val name: String,
    val shop: String,
    val city: String,
    val district: String,
    val initials: String,
    val avatarColor: Long,
    val ratingSum: Double,
    val ratingCount: Int,
    val completedOrders: Int,
    val onTimeRate: Double,
    val replyHours: Int,
    val yearsExperience: Int,
    val verified: Boolean = true,
    val paused: Boolean = false,
    val pro: Boolean = false,
    val makesReady: Boolean = true,
    val makesCustom: Boolean = true,
    val itemTypes: Set<ItemType>,
    val metals: Set<Metal>,
    val stoneKinds: Set<StoneKind>,
    val techniques: Set<Technique>,
    val capacityMax: Int,
    val activeCustomOrders: Int,
    val leadDays: Map<ItemType, Int>,
    val deliversTo: Set<String>,
    val pickup: Boolean = true,
    val portfolioTags: Set<String>,
    val prices: PriceTable,
    val bio: String,
) {
    val ratingAvg: Double get() = if (ratingCount == 0) 0.0 else ratingSum / ratingCount
}

data class Piece(
    val id: String,
    val title: String,
    val masterId: String,
    val type: ItemType,
    val metal: Metal,
    val fineness: String,
    val weightG: Double,
    val stones: String,
    val price: Long,
    val salePrice: Long? = null,
    val variant: Int,
    val stoneColorIdx: Int = 0,
    val sizes: List<String> = emptyList(),
    val daysToShip: Int = 2,
    val soldOut: Boolean = false,
    val isNew: Boolean = false,
    val description: String = "",
)

enum class StatusKind { IN_PROGRESS, ACTION, DONE, PROBLEM, CANCELLED }

data class ChecklistStep(
    val title: String,
    val done: Boolean,
    val date: String = "",
    val photoRequired: Boolean = false,
    val photos: Int = 0,
    val note: String = "",
    val automatic: Boolean = false,
)

data class Order(
    val id: String,
    val number: String,
    val custom: Boolean,
    val title: String,
    val masterId: String,
    val customerName: String,
    val type: ItemType,
    val metal: Metal,
    val variant: Int,
    val stoneColorIdx: Int,
    val status: String,
    val statusKind: StatusKind,
    val nextStep: String,
    val total: Long,
    val paid: Long,
    val readyDate: String,
    val steps: List<ChecklistStep>,
    val tab: String,
    val late: Boolean = false,
) {
    val progress: Float get() = if (steps.isEmpty()) 0f else steps.count { it.done }.toFloat() / steps.size
}

data class Friend(
    val id: String,
    val name: String,
    val initials: String,
    val color: Long,
    val birthday: String,
    val daysToBirthday: Int?,
    val sizeSaved: Boolean,
    val wishlist: List<String>,
)

data class Notification(val title: String, val body: String, val time: String, val unread: Boolean)

data class QuoteRequestCard(
    val id: String,
    val customer: String,
    val type: ItemType,
    val metal: Metal,
    val variant: Int,
    val summary: String,
    val budget: String,
    val neededBy: String,
    val estimate: String,
    val replyWithin: String,
    val openToAll: Boolean = false,
)
