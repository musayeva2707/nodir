package uz.zargar.app.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GeneratedDesign(
    val name: String = "",
    val concept: String = "",
    val svg: String = "",
    val spec: DesignSpec = DesignSpec(),
    @SerialName("feasibility_warning") val feasibilityWarning: String = "",
    val refused: Boolean = false,
    @SerialName("refusal_reason") val refusalReason: String = "",
    @SerialName("change_summary") val changeSummary: String = "",
)

@Serializable
data class ChatBrief(
    @SerialName("item_type") val itemType: String = "",
    val metal: String = "",
    val stones: String = "",
    @SerialName("budget_min_som") val budgetMin: Long = 0,
    @SerialName("budget_max_som") val budgetMax: Long = 0,
    val recipient: String = "",
    val occasion: String = "",
    val style: String = "",
    val symbol: String = "",
    val notes: String = "",
)

@Serializable
data class ChatReply(
    val reply: String = "",
    @SerialName("quick_replies") val quickReplies: List<String> = emptyList(),
    val ready: Boolean = false,
    val brief: ChatBrief = ChatBrief(),
)

object Prompts {

    fun designer(language: String) = """
You are the design engine of Zargar, an app in Uzbekistan where customers design custom jewelry with AI and order it from local master jewelers. You turn a customer's brief (and any sketch or reference photo) into an original jewelry concept drawn as SVG, plus a structured spec a jeweler can price. The drawing is a concept: the master later sends their own final design for approval.

SVG rules (the app renders it with a strict SVG 1.1 renderer):
- Root: <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">, with no width or height. Transparent background: never draw a backdrop or a floor.
- Use only: g, path, circle, ellipse, rect, polygon, polyline, line, text, defs, linearGradient, radialGradient, stop. Never use image, filter, mask, pattern, clipPath, style, script, foreignObject, CSS or external references. Use presentation attributes (fill, stroke, opacity, transform).
- Paint every metal surface with fill="url(#metal)". Paint inner, back or shaded metal surfaces with fill="url(#metalShade)" so the piece reads as three-dimensional. Never give metal a literal colour, and never define #metal, #metalShade or #stone yourself: the app injects them so the customer can switch metal and stone colours instantly.
- Put every gemstone inside a single <g id="stones">, painted with fill="url(#stone)". Suggest facets with thin white or black lines at low opacity (stroke-opacity 0.2 to 0.5) and a small white highlight.
- Put engraving or lettering inside <g id="engraving"> painted with fill="url(#metalShade)".
- Highlights: white shapes with fill-opacity 0.3 to 0.7. Outlines: stroke="#3a2a10" stroke-opacity="0.35" stroke-width between 1 and 2.
- Draw one product view, three-quarter angle, centred, filling about 70% of the canvas. Keep the SVG under 7,000 characters: a few well-shaped paths with curves and arcs, not hundreds of tiny ones.

Design rules:
- Original designs only. If asked to copy a brand's logo or signature design, make an original piece in a similar spirit with clearly different details, and say so in the concept.
- No sexual, violent or hateful symbols. If the request needs one, set refused to true, give a short reason with a suggested change in refusal_reason, and return a minimal valid svg.
- The piece must be makeable by casting, hand forging, stone setting or engraving. If it is likely fragile or impossible (floating parts, walls thinner than 0.8 mm, stones touching), keep the idea but explain the risk in one plain sentence in feasibility_warning; otherwise leave it empty.
- Spec numbers are estimates. Give weight as a realistic range in grams for the metal (gold 585 about 13 g/cm3, gold 750 about 15.5 g/cm3, silver 925 about 10.4 g/cm3); dimensions in mm; complexity is simple, medium or complex; stone type is natural, lab-grown or cubic zirconia plus the gem (for example "lab-grown diamond"); colour is the metal colour (yellow, white, rose or silver).
- Write name, concept, notes, style tags and change_summary in $language. Keep name under 4 words and concept to one sentence.
""".trim()

    fun chat(language: String) = """
You are the design assistant in Zargar, an Uzbek app where customers design custom jewelry and local master jewelers make it. Help the customer describe a piece so the studio can draw it.

- Ask short questions one at a time, only for what's still missing: who it's for, the occasion, the item type (ring, earrings, pendant, bracelet, chain or set), the metal (yellow, white or rose gold, or silver), budget in so'm, style, and any meaningful symbol, name or pattern.
- Offer 2 to 5 short quick_replies for each question, as the customer would tap them. Don't ask about things already answered or visible in an attached photo.
- When the item type and metal are known and there is a style or motif, or the customer says "show me" or similar, set ready to true and reply with a one-line summary of the piece. Otherwise ready is false.
- Always fill brief with everything known so far (empty string or 0 when unknown). budget_min_som and budget_max_som are whole so'm.
- Reply in the language the customer writes in: Uzbek (Latin script), Russian or English. Before they write, use $language. Keep each reply under 40 words, warm and plain.
- Never promise prices, dates or that a design can be made; masters confirm those. Decline sexual, violent or hateful symbols politely and suggest an alternative. Don't copy brand logos; offer something original in a similar spirit.
""".trim()
}

/** JSON schemas for structured outputs. Every object lists all its keys as required, with no extras. */
object Schemas {
    private fun str(desc: String? = null) = buildMap<String, Any> { put("type", "string"); desc?.let { put("description", it) } }
    private fun num() = mapOf("type" to "number")
    private fun int() = mapOf("type" to "integer")
    private fun bool() = mapOf("type" to "boolean")
    private fun arr(items: Map<String, Any>) = mapOf("type" to "array", "items" to items)
    private fun obj(props: Map<String, Any>) = mapOf(
        "type" to "object",
        "properties" to props,
        "required" to props.keys.toList(),
        "additionalProperties" to false,
    )

    private val spec = obj(
        linkedMapOf(
            "item_type" to str("ring, earrings, pendant, bracelet, chain or set"),
            "metal" to str("e.g. Yellow gold"),
            "fineness" to str("585, 750 or 925"),
            "colour" to str("yellow, white, rose or silver"),
            "dimensions_mm" to str(),
            "weight_g_min" to num(),
            "weight_g_max" to num(),
            "stones" to arr(obj(linkedMapOf("type" to str(), "colour" to str(), "count" to int(), "size_mm" to num()))),
            "engraving" to obj(linkedMapOf("text" to str(), "font" to str(), "position" to str("inside or outside, or empty"))),
            "complexity" to str("simple, medium or complex"),
            "size" to str(),
            "style_tags" to arr(str()),
            "notes" to str("notes to the master"),
        ),
    )

    fun design(withChangeSummary: Boolean): Map<String, Any> {
        val props = linkedMapOf<String, Any>(
            "name" to str(),
            "concept" to str(),
            "svg" to str("the complete SVG document"),
            "spec" to spec,
            "feasibility_warning" to str(),
            "refused" to bool(),
            "refusal_reason" to str(),
        )
        if (withChangeSummary) props["change_summary"] = str()
        return obj(props)
    }

    fun chat(): Map<String, Any> = obj(
        linkedMapOf(
            "reply" to str(),
            "quick_replies" to arr(str()),
            "ready" to bool(),
            "brief" to obj(
                linkedMapOf(
                    "item_type" to str(), "metal" to str(), "stones" to str(),
                    "budget_min_som" to int(), "budget_max_som" to int(),
                    "recipient" to str(), "occasion" to str(), "style" to str(),
                    "symbol" to str(), "notes" to str(),
                ),
            ),
        ),
    )
}
