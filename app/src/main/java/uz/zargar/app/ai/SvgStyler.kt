package uz.zargar.app.ai

/**
 * Every design SVG paints metal with url(#metal) / url(#metalShade) and stones with url(#stone)
 * inside <g id="stones">. The app owns those paint servers, so switching metal or stone colour is
 * instant and never needs a new AI call.
 */
object SvgStyler {
    private val ownedDefs = Regex(
        """<(linearGradient|radialGradient)\b[^>]*\bid\s*=\s*["'](metal|metalShade|stone)["'][^>]*?(/>|>[\s\S]*?</\1\s*>)""",
    )
    private val unsafe = listOf(
        Regex("""<script[\s\S]*?</script\s*>""", RegexOption.IGNORE_CASE),
        Regex("""<foreignObject[\s\S]*?</foreignObject\s*>""", RegexOption.IGNORE_CASE),
        Regex("""<image\b[^>]*?/?>""", RegexOption.IGNORE_CASE),
        Regex("""<style[\s\S]*?</style\s*>""", RegexOption.IGNORE_CASE),
        Regex("""\son\w+\s*=\s*"[^"]*"""", RegexOption.IGNORE_CASE),
    )
    private val svgOpen = Regex("""<svg\b[^>]*>""")
    private val stonesGroup = Regex("""<g\b([^>]*?)\bid\s*=\s*["']stones["']""")

    /** Clean up model output: keep only the <svg> element, drop unsafe parts, make sure it scales. */
    fun sanitize(raw: String): String {
        var s = raw.trim()
        val start = s.indexOf("<svg")
        val end = s.lastIndexOf("</svg>")
        if (start >= 0 && end > start) s = s.substring(start, end + 6)
        unsafe.forEach { s = it.replace(s, "") }
        val open = svgOpen.find(s) ?: return s
        var tag = open.value
        if (!tag.contains("viewBox")) tag = tag.replaceFirst("<svg", "<svg viewBox=\"0 0 512 512\"")
        if (!tag.contains("xmlns=")) tag = tag.replaceFirst("<svg", "<svg xmlns=\"http://www.w3.org/2000/svg\"")
        // Let the view decide the size; the viewBox keeps the proportions.
        tag = tag.replace(Regex("""\s(width|height)\s*=\s*["'][^"']*["']"""), "")
        return s.replaceRange(open.range, tag)
    }

    fun defs(metal: Metal, stone: StoneColor): String = """
        <defs>
          <linearGradient id="metal" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stop-color="${metal.light}"/>
            <stop offset="0.45" stop-color="${metal.mid}"/>
            <stop offset="1" stop-color="${metal.dark}"/>
          </linearGradient>
          <linearGradient id="metalShade" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stop-color="${metal.dark}"/>
            <stop offset="1" stop-color="${metal.mid}"/>
          </linearGradient>
          <radialGradient id="stone" cx="0.35" cy="0.3" r="0.85">
            <stop offset="0" stop-color="${stone.light}"/>
            <stop offset="0.55" stop-color="${stone.mid}"/>
            <stop offset="1" stop-color="${stone.dark}"/>
          </radialGradient>
        </defs>
    """.trimIndent()

    fun style(svg: String, metal: Metal, stone: StoneColor, stonesVisible: Boolean): String {
        var s = ownedDefs.replace(sanitize(svg), "")
        val open = svgOpen.find(s) ?: return s
        s = s.substring(0, open.range.last + 1) + defs(metal, stone) + s.substring(open.range.last + 1)
        if (!stonesVisible) s = stonesGroup.replace(s) { m -> "<g display=\"none\"${m.groupValues[1]}id=\"stones\"" }
        return s
    }
}
