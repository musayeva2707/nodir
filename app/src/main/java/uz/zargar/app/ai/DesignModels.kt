package uz.zargar.app.ai

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

enum class ItemType(val label: String) {
    RING("Ring"), EARRINGS("Earrings"), PENDANT("Pendant"), BRACELET("Bracelet"), CHAIN("Chain"), SET("Set");

    companion object {
        fun parse(text: String?): ItemType? {
            val t = text?.lowercase() ?: return null
            return when {
                "earring" in t || "sirg" in t || "серьг" in t -> EARRINGS
                "pendant" in t || "necklace" in t || "kulon" in t || "кулон" in t || "подвес" in t -> PENDANT
                "bracelet" in t || "bilaguzuk" in t || "браслет" in t -> BRACELET
                "chain" in t || "zanjir" in t || "цепь" in t || "цепоч" in t -> CHAIN
                "set" in t || "to'plam" in t || "комплект" in t || "гарнитур" in t -> SET
                "ring" in t || "uzuk" in t || "кольц" in t -> RING
                else -> null
            }
        }
    }
}

/** Metal colours, with the gradient stops the app injects as #metal / #metalShade into every design SVG. */
enum class Metal(
    val label: String,
    val defaultFineness: String,
    val light: String,
    val mid: String,
    val dark: String,
) {
    YELLOW_GOLD("Yellow gold", "585", "#FFF3B8", "#E2B64A", "#9A6E1C"),
    WHITE_GOLD("White gold", "585", "#FFFFFF", "#D9DCDF", "#8C9196"),
    ROSE_GOLD("Rose gold", "585", "#FFE1D2", "#DFA087", "#9E5A44"),
    SILVER("Silver", "925", "#FFFFFF", "#C8CDD3", "#7D848C");

    val swatch: Color get() = Color(android.graphics.Color.parseColor(mid))

    companion object {
        fun parse(text: String?): Metal? {
            val t = text?.lowercase() ?: return null
            return when {
                "rose" in t || "pushti" in t || "розов" in t || "red gold" in t -> ROSE_GOLD
                "white" in t || "oq oltin" in t || "бел" in t -> WHITE_GOLD
                "silver" in t || "kumush" in t || "серебр" in t || "925" in t -> SILVER
                "gold" in t || "oltin" in t || "золот" in t || "585" in t || "750" in t -> YELLOW_GOLD
                else -> null
            }
        }
    }
}

enum class StoneColor(val label: String, val light: String, val mid: String, val dark: String) {
    DIAMOND("Diamond", "#FFFFFF", "#E8F1F8", "#9FB3C4"),
    RUBY("Ruby", "#FF9AA8", "#C8102E", "#5E0715"),
    SAPPHIRE("Sapphire", "#9CC3FF", "#1F4FB0", "#0B1F52"),
    EMERALD("Emerald", "#A6F0C6", "#118A4E", "#044022"),
    AMETHYST("Amethyst", "#E2C3FF", "#8A4FC8", "#3F1A66"),
    CITRINE("Citrine", "#FFF1A8", "#F0A81C", "#8C5A05"),
    TURQUOISE("Turquoise", "#C9FBF4", "#2BB3A8", "#0E5E57");

    val swatch: Color get() = Color(android.graphics.Color.parseColor(mid))

    companion object {
        fun parse(text: String?): StoneColor? {
            val t = text?.lowercase() ?: return null
            return when {
                "ruby" in t || "red" in t || "qizil" in t || "рубин" in t || "красн" in t -> RUBY
                "sapphire" in t || "blue" in t || "ko'k" in t || "сапфир" in t || "син" in t -> SAPPHIRE
                "emerald" in t || "green" in t || "yashil" in t || "изумруд" in t || "зелен" in t -> EMERALD
                "amethyst" in t || "purple" in t || "violet" in t || "binafsha" in t || "аметист" in t -> AMETHYST
                "citrine" in t || "yellow" in t || "topaz" in t || "sariq" in t || "цитрин" in t -> CITRINE
                "turquoise" in t || "feruza" in t || "бирюз" in t -> TURQUOISE
                "diamond" in t || "brilliant" in t || "zirconia" in t || "olmos" in t || "бриллиант" in t || "clear" in t || "white" in t -> DIAMOND
                else -> null
            }
        }
    }
}

enum class BandWidth(val label: String, val mm: String) { THIN("Thin", "1.5 mm"), MEDIUM("Medium", "2.5 mm"), WIDE("Wide", "4 mm") }

enum class EngravingFont(val label: String) { SCRIPT("Script"), CLASSIC("Classic"), MODERN("Modern") }

@Serializable
data class StoneSpec(
    val type: String = "",
    val colour: String = "",
    val count: Int = 0,
    @SerialName("size_mm") val sizeMm: Double = 0.0,
)

@Serializable
data class EngravingSpec(
    val text: String = "",
    val font: String = "",
    val position: String = "",
)

/** The structured spec masters price (spec: "Design spec (JSON inside Design)"). */
@Serializable
data class DesignSpec(
    @SerialName("item_type") val itemType: String = "ring",
    val metal: String = "Yellow gold",
    val fineness: String = "585",
    val colour: String = "yellow",
    @SerialName("dimensions_mm") val dimensionsMm: String = "",
    @SerialName("weight_g_min") val weightGMin: Double = 0.0,
    @SerialName("weight_g_max") val weightGMax: Double = 0.0,
    val stones: List<StoneSpec> = emptyList(),
    val engraving: EngravingSpec = EngravingSpec(),
    val complexity: String = "medium",
    val size: String = "",
    @SerialName("style_tags") val styleTags: List<String> = emptyList(),
    val notes: String = "",
) {
    val stoneCount: Int get() = stones.sumOf { it.count }
    val item: ItemType get() = ItemType.parse(itemType) ?: ItemType.RING
}

enum class DesignSource { AI, OFFLINE }

/** One saved state of a design: its drawing, spec and the instruction that produced it. */
data class DesignVersion(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val concept: String,
    val svg: String,
    val spec: DesignSpec,
    val prompt: String,
    val source: DesignSource,
    val feasibilityWarning: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

enum class DesignStatus(val label: String) { DRAFT("Draft"), QUOTES_RECEIVED("Quotes received"), QUOTING("Waiting for quotes"), ORDERED("Ordered") }

/** The live design being edited: version history plus the direct controls that don't need typing. */
data class WorkingDesign(
    val id: String = UUID.randomUUID().toString(),
    val versions: List<DesignVersion>,
    val index: Int = versions.lastIndex,
    val metal: Metal,
    val fineness: String = metal.defaultFineness,
    val stoneColor: StoneColor = StoneColor.DIAMOND,
    val stonesVisible: Boolean = true,
    val bandWidth: BandWidth = BandWidth.MEDIUM,
    val engraving: EngravingSpec = EngravingSpec(),
    val size: String = "",
    val status: DesignStatus = DesignStatus.DRAFT,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val current: DesignVersion get() = versions[index.coerceIn(0, versions.lastIndex)]
    val canUndo: Boolean get() = index > 0
    val canRedo: Boolean get() = index < versions.lastIndex

    /** Final SVG with the chosen metal and stones painted in. */
    val styledSvg: String get() = SvgStyler.style(current.svg, metal, stoneColor, stonesVisible)

    /** The spec as the customer sees it: AI spec with the direct controls applied on top. */
    val effectiveSpec: DesignSpec
        get() {
            val s = current.spec
            return s.copy(
                metal = metal.label,
                fineness = fineness,
                colour = metal.label.substringBefore(' ').lowercase(),
                stones = if (stonesVisible) s.stones.map { it.copy(colour = stoneColor.label.lowercase()) } else emptyList(),
                engraving = if (engraving.text.isNotBlank()) engraving else s.engraving,
                size = size.ifBlank { s.size },
            )
        }
}

/** What the customer told us, from the Basics form (A-03) or the chat (A-06). */
data class DesignBrief(
    val itemType: ItemType? = null,
    val metal: Metal? = null,
    val stoneColor: StoneColor? = null,
    val noStones: Boolean = false,
    val size: String = "",
    val note: String = "",
    val recipient: String = "",
    val occasion: String = "",
    val style: String = "",
    val symbol: String = "",
    val budgetMin: Long = 0,
    val budgetMax: Long = 0,
) {
    fun describe(): String = buildString {
        appendLine("Item type: ${itemType?.label ?: "not chosen (pick what fits best)"}")
        appendLine("Metal: ${metal?.label ?: "not chosen"}")
        appendLine("Stones: ${if (noStones) "none" else stoneColor?.label ?: "designer's choice"}")
        if (size.isNotBlank()) appendLine("Size: $size")
        if (recipient.isNotBlank()) appendLine("For: $recipient")
        if (occasion.isNotBlank()) appendLine("Occasion: $occasion")
        if (style.isNotBlank()) appendLine("Style: $style")
        if (symbol.isNotBlank()) appendLine("Meaningful symbol, name or motif: $symbol")
        if (budgetMax > 0) appendLine("Budget: $budgetMin–$budgetMax so'm (the jewelers' price, not for the drawing)")
        if (note.isNotBlank()) appendLine("Customer's note: $note")
    }.trim()
}

val DesignJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    isLenient = true
    explicitNulls = false
}
