package uz.zargar.app.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The studio's single entry point. With an API key it uses Claude; without one (or when the
 * customer chooses to after a network failure) it uses the offline concept generator, which the
 * spec calls for as the demo fallback.
 */
class DesignEngine(private val claude: ClaudeDesignClient?) {

    val aiAvailable: Boolean get() = claude != null

    /** The four results tiles explore these directions. */
    val directions = listOf(
        "Faithful to the brief, classic proportions.",
        "Minimal and modern: clean lines, fewer elements, lighter weight.",
        "Ornate: richer detail, with Uzbek-inspired ornament such as islimi curls or Samarkand tile geometry, kept wearable.",
        "Bold statement: larger, sculptural, still comfortable to wear.",
    )

    suspend fun generate(
        brief: DesignBrief,
        variation: Int,
        images: List<ImageInput>,
        language: String,
        offline: Boolean,
    ): DesignVersion = withContext(Dispatchers.IO) {
        if (claude == null || offline) return@withContext offlineVersion(brief, variation)
        val g = claude.generate(brief, directions[variation % directions.size], images, language)
        DesignVersion(
            name = g.name.ifBlank { "Concept ${variation + 1}" },
            concept = g.concept,
            svg = g.svg,
            spec = g.spec,
            prompt = brief.describe(),
            source = DesignSource.AI,
            feasibilityWarning = g.feasibilityWarning,
        )
    }

    suspend fun edit(
        design: WorkingDesign,
        instruction: String,
        region: String?,
        language: String,
        offline: Boolean,
    ): Pair<DesignVersion, String> = withContext(Dispatchers.IO) {
        val current = design.current
        if (claude == null || offline) {
            return@withContext offlineEdit(design, instruction)
        }
        val controls = buildString {
            append("metal ${design.metal.label} ${design.fineness}; ")
            append(if (design.stonesVisible) "stones on (${design.stoneColor.label}); " else "no stones; ")
            append("band width ${design.bandWidth.label} (${design.bandWidth.mm})")
            if (design.engraving.text.isNotBlank()) append("; engraving \"${design.engraving.text}\" ${design.engraving.font} ${design.engraving.position}")
            if (design.size.isNotBlank()) append("; size ${design.size}")
        }
        val g = claude.edit(current, controls, instruction, region, language)
        DesignVersion(
            name = g.name.ifBlank { current.name },
            concept = g.concept.ifBlank { current.concept },
            svg = g.svg,
            spec = g.spec,
            prompt = instruction,
            source = DesignSource.AI,
            feasibilityWarning = g.feasibilityWarning,
        ) to g.changeSummary.ifBlank { "Updated: $instruction" }
    }

    suspend fun chat(history: List<ChatTurn>, language: String, offline: Boolean): ChatReply =
        withContext(Dispatchers.IO) {
            if (claude == null || offline) OfflineChat.reply(history) else claude.chat(history, language)
        }

    // ------------------------------------------------------------------ offline

    fun offlineVersion(brief: DesignBrief, variation: Int): DesignVersion {
        val type = brief.itemType ?: ItemType.RING
        val metal = brief.metal ?: Metal.YELLOW_GOLD
        val letter = Regex("""\b([A-Za-z])\b""").find(brief.symbol)?.value ?: ""
        val params = ParametricRenderer.Params(
            type = type,
            variant = variation,
            stones = !brief.noStones,
            motifLetter = letter,
        )
        return DesignVersion(
            name = ParametricRenderer.nameFor(type, variation),
            concept = "${ParametricRenderer.VARIANT_NAMES[variation % 4]} take on your ${type.label.lowercase()}.",
            svg = ParametricRenderer.render(params),
            spec = ParametricRenderer.specFor(params, metal, if (brief.noStones) null else brief.stoneColor ?: StoneColor.DIAMOND, brief.size, brief.style),
            prompt = brief.describe(),
            source = DesignSource.OFFLINE,
        )
    }

    private fun offlineEdit(design: WorkingDesign, instruction: String): Pair<DesignVersion, String> {
        val t = instruction.lowercase()
        val spec = design.current.spec
        val type = spec.item
        val oldVariant = ParametricRenderer.VARIANT_NAMES.indexOfFirst { name -> spec.styleTags.any { it.equals(name, true) } }.coerceAtLeast(0)
        val variant = when {
            "minimal" in t || "simple" in t -> 1
            "ornament" in t || "uzbek" in t || "pattern" in t -> 2
            "bold" in t || "bigger" in t || "statement" in t -> 3
            else -> oldVariant
        }
        val width = when {
            "thin" in t || "slim" in t -> BandWidth.THIN
            "wide" in t || "thick" in t -> BandWidth.WIDE
            "medium" in t -> BandWidth.MEDIUM
            else -> design.bandWidth
        }
        val engraving = design.engraving.text
        val params = ParametricRenderer.Params(type, variant, width, stones = !("no stone" in t || "remove stone" in t), engraving = engraving)
        val newSpec = ParametricRenderer.specFor(params, design.metal, if (design.stonesVisible) design.stoneColor else null, design.size, spec.styleTags.firstOrNull() ?: "")
        return DesignVersion(
            name = ParametricRenderer.nameFor(type, variant),
            concept = "Offline edit: $instruction",
            svg = ParametricRenderer.render(params),
            spec = newSpec,
            prompt = instruction,
            source = DesignSource.OFFLINE,
        ) to "Offline generator applied what it understands from: \"$instruction\". Connect the AI for free-form edits."
    }
}

/** A scripted stand-in for the chat assistant when there is no AI connection. */
object OfflineChat {
    private val questions = listOf(
        "item" to ("What would you like to make?" to listOf("Ring", "Earrings", "Pendant", "Bracelet", "Set")),
        "who" to ("Who is it for?" to listOf("For me", "My partner", "My mother", "A friend")),
        "occasion" to ("What's the occasion?" to listOf("Engagement", "Birthday", "Wedding", "Just because")),
        "metal" to ("Which metal?" to listOf("Yellow gold", "White gold", "Rose gold", "Silver")),
        "style" to ("What style do you like?" to listOf("Minimal", "Classic", "Uzbek ornament", "Bold")),
    )

    fun reply(history: List<ChatTurn>): ChatReply {
        val userText = history.filter { it.fromUser }.joinToString(" ") { it.text }
        val brief = ChatBrief(
            itemType = ItemType.parse(userText)?.label ?: "",
            metal = Metal.parse(userText)?.label ?: "",
            recipient = listOf("me", "partner", "mother", "friend", "wife", "husband", "daughter").firstOrNull { it in userText.lowercase() } ?: "",
            occasion = listOf("engagement", "birthday", "wedding", "anniversary", "just because").firstOrNull { it in userText.lowercase() } ?: "",
            style = listOf("minimal", "classic", "uzbek ornament", "bold", "vintage", "modern").firstOrNull { it in userText.lowercase() } ?: "",
            stones = StoneColor.parse(userText)?.label ?: "",
        )
        val wantsNow = listOf("show me", "ko'rsat", "покажи").any { it in history.last().text.lowercase() }
        val asked = history.count { !it.fromUser }
        val missing = questions.firstOrNull { (key, _) ->
            when (key) {
                "item" -> brief.itemType.isBlank()
                "who" -> brief.recipient.isBlank() && asked < 2
                "occasion" -> brief.occasion.isBlank() && asked < 3
                "metal" -> brief.metal.isBlank()
                else -> brief.style.isBlank() && asked < 5
            }
        }
        return if (missing == null || wantsNow || asked >= 5) {
            ChatReply(
                reply = "Got it: a ${brief.metal.ifBlank { "gold" }.lowercase()} ${brief.itemType.ifBlank { "ring" }.lowercase()}${if (brief.style.isNotBlank()) ", ${brief.style.lowercase()}" else ""}. Tap Show me to see four concepts.",
                quickReplies = listOf("Show me"),
                ready = true,
                brief = brief,
            )
        } else {
            ChatReply(reply = missing.second.first, quickReplies = missing.second.second, ready = false, brief = brief)
        }
    }
}
