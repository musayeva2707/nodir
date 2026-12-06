package uz.zargar.app.ai

import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws jewelry concepts from parameters, with the same paint contract as the AI
 * (url(#metal), url(#metalShade), <g id="stones"> with url(#stone)). Used for the
 * offline fallback the spec asks for, and for the sample catalog art.
 */
object ParametricRenderer {

    data class Params(
        val type: ItemType,
        val variant: Int = 0,
        val bandWidth: BandWidth = BandWidth.MEDIUM,
        val stones: Boolean = true,
        val engraving: String = "",
        val motifLetter: String = "",
    )

    fun render(p: Params): String {
        val body = when (p.type) {
            ItemType.RING -> ring(p)
            ItemType.EARRINGS -> earrings(p, 0.0, 0.0, 1.0)
            ItemType.PENDANT -> pendant(p, 0.0, 0.0, 1.0, chain = true)
            ItemType.BRACELET -> bracelet(p)
            ItemType.CHAIN -> chain(p)
            ItemType.SET -> set(p)
        }
        return """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">$body</svg>"""
    }

    /** A plausible spec for an offline concept, so matching and pricing still work end to end. */
    fun specFor(p: Params, metal: Metal, stone: StoneColor?, size: String, style: String): DesignSpec {
        val (dims, wMin, wMax) = when (p.type) {
            ItemType.RING -> Triple("band ${p.bandWidth.mm}, head 8 × 8", 2.6, 4.2)
            ItemType.EARRINGS -> Triple("drop 22 × 9 each", 2.4, 3.6)
            ItemType.PENDANT -> Triple("pendant 18 × 14, chain 45 cm", 2.8, 4.6)
            ItemType.BRACELET -> Triple("inner Ø 60, width 5", 7.5, 11.0)
            ItemType.CHAIN -> Triple("length 50 cm, link 3", 5.0, 8.0)
            ItemType.SET -> Triple("pendant 16 × 12, earrings 15 × 7", 5.2, 7.8)
        }
        val density = if (metal == Metal.SILVER) 10.4 / 13.0 else 1.0
        val stones = if (!p.stones || stone == null) emptyList() else when (p.type) {
            ItemType.RING -> when (p.variant) {
                1 -> listOf(StoneSpec("lab-grown diamond", stone.label.lowercase(), 1, 5.0), StoneSpec("cubic zirconia", "white", 10, 1.3))
                2 -> listOf(StoneSpec("lab-grown diamond", stone.label.lowercase(), 1, 5.5), StoneSpec("lab-grown diamond", stone.label.lowercase(), 2, 3.5))
                3 -> listOf(StoneSpec("lab-grown diamond", stone.label.lowercase(), 1, 2.0))
                else -> listOf(StoneSpec("lab-grown diamond", stone.label.lowercase(), 1, 6.0))
            }
            ItemType.BRACELET -> listOf(StoneSpec("cubic zirconia", stone.label.lowercase(), if (p.variant == 0) 7 else 1, 3.0))
            ItemType.CHAIN -> emptyList()
            else -> listOf(StoneSpec("lab-grown diamond", stone.label.lowercase(), 2, 4.0))
        }
        return DesignSpec(
            itemType = p.type.label.lowercase(),
            metal = metal.label,
            fineness = metal.defaultFineness,
            colour = metal.label.substringBefore(' ').lowercase(),
            dimensionsMm = dims,
            weightGMin = round1(wMin * density),
            weightGMax = round1(wMax * density),
            stones = stones,
            engraving = if (p.engraving.isNotBlank()) EngravingSpec(p.engraving, "Classic", "outside") else EngravingSpec(),
            complexity = listOf("simple", "medium", "complex", "medium")[p.variant % 4],
            size = size,
            styleTags = listOfNotNull(style.takeIf { it.isNotBlank() }, VARIANT_NAMES[p.variant % 4].lowercase()),
            notes = "Concept from the offline generator. Proportions are indicative.",
        )
    }

    val VARIANT_NAMES = listOf("Classic", "Minimal", "Ornate", "Statement")

    fun nameFor(type: ItemType, variant: Int): String = when (type) {
        ItemType.RING -> listOf("Solitaire ring", "Halo ring", "Three-stone ring", "Samarkand signet")[variant % 4]
        ItemType.EARRINGS -> listOf("Teardrop drops", "Stone hoops", "Crescent chandeliers", "Petal studs")[variant % 4]
        ItemType.PENDANT -> listOf("Pear pendant", "Heart pendant", "Girih medallion", "Crescent and star")[variant % 4]
        ItemType.BRACELET -> listOf("Tennis bracelet", "Ornament bangle", "Cuff with centre stone", "Oval link bracelet")[variant % 4]
        ItemType.CHAIN -> listOf("Cable chain", "Rope chain", "Figaro chain", "Bead chain")[variant % 4]
        ItemType.SET -> listOf("Pear set", "Heart set", "Medallion set", "Crescent set")[variant % 4]
    }

    // ---------------------------------------------------------------- helpers

    private fun f(v: Double) = String.format(Locale.US, "%.1f", v)
    private fun round1(v: Double) = Math.round(v * 10) / 10.0
    private const val OUTLINE = """stroke="#3a2a10" stroke-opacity="0.35" stroke-width="1.5""""

    /** Half (or full) of an elliptical band. front=true gives the lower half that faces the viewer. */
    private fun bandHalf(cx: Double, cy: Double, ro: Double, ryo: Double, t: Double, front: Boolean, paint: String): String {
        val ri = ro - t
        val ryi = ryo - t * 0.45
        val s1 = if (front) 0 else 1
        val s2 = if (front) 1 else 0
        return """<path d="M${f(cx - ro)} ${f(cy)} A${f(ro)} ${f(ryo)} 0 0 $s1 ${f(cx + ro)} ${f(cy)} L${f(cx + ri)} ${f(cy)} A${f(ri)} ${f(ryi)} 0 0 $s2 ${f(cx - ri)} ${f(cy)} Z" fill="$paint" $OUTLINE/>"""
    }

    private fun highlightArc(cx: Double, cy: Double, r: Double, ry: Double): String =
        """<path d="M${f(cx - r * 0.75)} ${f(cy + ry * 0.55)} A${f(r)} ${f(ry)} 0 0 0 ${f(cx - r * 0.1)} ${f(cy + ry * 0.98)}" fill="none" stroke="#FFFFFF" stroke-opacity="0.55" stroke-width="3" stroke-linecap="round"/>"""

    private fun roundStone(cx: Double, cy: Double, r: Double): String = buildString {
        append("""<circle cx="${f(cx)}" cy="${f(cy)}" r="${f(r)}" fill="url(#stone)" stroke="#000000" stroke-opacity="0.25" stroke-width="1"/>""")
        // table and star facets
        val pts = (0 until 8).joinToString(" ") { i ->
            val a = PI / 8 + i * PI / 4
            "${f(cx + cos(a) * r * 0.55)},${f(cy + sin(a) * r * 0.55)}"
        }
        append("""<polygon points="$pts" fill="none" stroke="#FFFFFF" stroke-opacity="0.45" stroke-width="1"/>""")
        for (i in 0 until 8) {
            val a = PI / 8 + i * PI / 4
            append("""<line x1="${f(cx + cos(a) * r * 0.55)}" y1="${f(cy + sin(a) * r * 0.55)}" x2="${f(cx + cos(a) * r)}" y2="${f(cy + sin(a) * r)}" stroke="#FFFFFF" stroke-opacity="0.3" stroke-width="1"/>""")
        }
        append("""<ellipse cx="${f(cx - r * 0.3)}" cy="${f(cy - r * 0.35)}" rx="${f(r * 0.22)}" ry="${f(r * 0.12)}" fill="#FFFFFF" fill-opacity="0.7"/>""")
    }

    private fun pearStone(cx: Double, cy: Double, w: Double, h: Double): String = buildString {
        val top = cy - h / 2
        val bot = cy + h / 2
        append("""<path d="M${f(cx)} ${f(top)} C${f(cx + w * 0.15)} ${f(top + h * 0.25)} ${f(cx + w / 2)} ${f(cy)} ${f(cx + w / 2)} ${f(cy + h * 0.18)} A${f(w / 2)} ${f(h * 0.32)} 0 0 1 ${f(cx - w / 2)} ${f(cy + h * 0.18)} C${f(cx - w / 2)} ${f(cy)} ${f(cx - w * 0.15)} ${f(top + h * 0.25)} ${f(cx)} ${f(top)} Z" fill="url(#stone)" stroke="#000000" stroke-opacity="0.25" stroke-width="1"/>""")
        append("""<path d="M${f(cx)} ${f(top + h * 0.15)} L${f(cx + w * 0.25)} ${f(cy + h * 0.2)} L${f(cx)} ${f(bot - h * 0.12)} L${f(cx - w * 0.25)} ${f(cy + h * 0.2)} Z" fill="none" stroke="#FFFFFF" stroke-opacity="0.4" stroke-width="1"/>""")
        append("""<ellipse cx="${f(cx - w * 0.15)}" cy="${f(cy)}" rx="${f(w * 0.1)}" ry="${f(h * 0.08)}" fill="#FFFFFF" fill-opacity="0.65"/>""")
    }

    private fun prong(x: Double, y: Double, h: Double): String =
        """<rect x="${f(x - 3.5)}" y="${f(y)}" width="7" height="${f(h)}" rx="3.5" fill="url(#metal)" $OUTLINE/>"""

    private fun star8(cx: Double, cy: Double, r: Double, paint: String, extra: String = ""): String {
        val pts = (0 until 16).joinToString(" ") { i ->
            val rr = if (i % 2 == 0) r else r * 0.62
            val a = -PI / 2 + i * PI / 8
            "${f(cx + cos(a) * rr)},${f(cy + sin(a) * rr)}"
        }
        return """<polygon points="$pts" fill="$paint" $extra/>"""
    }

    private fun engraving(text: String, x: Double, y: Double, size: Double): String =
        if (text.isBlank()) "" else
            """<g id="engraving"><text x="${f(x)}" y="${f(y)}" font-size="${f(size)}" font-family="serif" font-style="italic" text-anchor="middle" fill="url(#metalShade)">${escape(text.take(20))}</text></g>"""

    private fun escape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    // ---------------------------------------------------------------- items

    private fun ring(p: Params): String = buildString {
        val cx = 256.0; val cy = 330.0; val ro = 150.0; val ryo = 64.0
        val t = when (p.bandWidth) { BandWidth.THIN -> 13.0; BandWidth.MEDIUM -> 21.0; BandWidth.WIDE -> 34.0 }
        append(bandHalf(cx, cy, ro, ryo, t, front = false, paint = "url(#metalShade)"))
        val headY = cy - ryo
        val stones = StringBuilder()
        when (p.variant % 4) {
            0 -> { // solitaire
                append("""<path d="M${f(cx - 26)} ${f(headY + 8)} L${f(cx + 26)} ${f(headY + 8)} L${f(cx + 14)} ${f(headY - 26)} L${f(cx - 14)} ${f(headY - 26)} Z" fill="url(#metalShade)" $OUTLINE/>""")
                stones.append(roundStone(cx, headY - 52, 36.0))
                listOf(-30.0, -11.0, 11.0, 30.0).forEach { dx -> stones.append(prong(cx + dx, headY - 86 + kotlin.math.abs(dx) * 0.6, 26.0)) }
            }
            1 -> { // halo
                append("""<circle cx="${f(cx)}" cy="${f(headY - 40)}" r="50" fill="url(#metal)" $OUTLINE/>""")
                for (i in 0 until 12) {
                    val a = i * 2 * PI / 12
                    stones.append(roundStone(cx + cos(a) * 40, headY - 40 + sin(a) * 40, 7.5))
                }
                stones.append(roundStone(cx, headY - 40, 26.0))
            }
            2 -> { // three stones
                append("""<rect x="${f(cx - 70)}" y="${f(headY - 28)}" width="140" height="34" rx="14" fill="url(#metalShade)" $OUTLINE/>""")
                stones.append(roundStone(cx - 54, headY - 30, 19.0))
                stones.append(roundStone(cx + 54, headY - 30, 19.0))
                stones.append(roundStone(cx, headY - 44, 29.0))
            }
            else -> { // signet with Samarkand star
                append("""<ellipse cx="${f(cx)}" cy="${f(headY - 14)}" rx="62" ry="34" fill="url(#metal)" $OUTLINE/>""")
                append("""<ellipse cx="${f(cx)}" cy="${f(headY - 14)}" rx="50" ry="25" fill="none" stroke="#3a2a10" stroke-opacity="0.3" stroke-width="1.5"/>""")
                append(star8(cx, headY - 14, 22.0, "url(#metalShade)", """transform="translate(0 ${f(headY - 14)}) scale(1 0.55) translate(0 ${f(-(headY - 14))})""""))
                if (p.motifLetter.isNotBlank()) append(engraving(p.motifLetter.take(1).uppercase(), cx, headY - 6, 22.0))
                else stones.append(roundStone(cx, headY - 14, 7.0))
            }
        }
        append(bandHalf(cx, cy, ro, ryo, t, front = true, paint = "url(#metal)"))
        append(highlightArc(cx, cy, ro - t / 2, ryo - t / 4))
        if (stones.isNotEmpty()) append("""<g id="stones">$stones</g>""")
        if (p.variant % 4 != 3 || p.motifLetter.isBlank()) append(engraving(p.engraving, cx, cy + ryo - t * 0.25, (t * 0.55).coerceAtLeast(9.0)))
    }

    private fun earring(p: Params, cx: Double, top: Double): Pair<String, String> {
        val metal = StringBuilder(); val stones = StringBuilder()
        metal.append("""<circle cx="${f(cx)}" cy="${f(top)}" r="13" fill="url(#metal)" $OUTLINE/>""")
        when (p.variant % 4) {
            0 -> {
                metal.append("""<rect x="${f(cx - 3)}" y="${f(top + 12)}" width="6" height="40" rx="3" fill="url(#metalShade)"/>""")
                metal.append("""<path d="M${f(cx)} ${f(top + 50)} C${f(cx + 12)} ${f(top + 80)} ${f(cx + 40)} ${f(top + 110)} ${f(cx + 40)} ${f(top + 140)} A40 42 0 0 1 ${f(cx - 40)} ${f(top + 140)} C${f(cx - 40)} ${f(top + 110)} ${f(cx - 12)} ${f(top + 80)} ${f(cx)} ${f(top + 50)} Z" fill="url(#metal)" $OUTLINE/>""")
                stones.append(pearStone(cx, top + 128, 58.0, 100.0))
            }
            1 -> {
                metal.append(bandHalf(cx, top + 100, 62.0, 80.0, 14.0, false, "url(#metalShade)"))
                metal.append(bandHalf(cx, top + 100, 62.0, 80.0, 14.0, true, "url(#metal)"))
                for (i in 1..5) {
                    val a = PI * i / 6
                    stones.append(roundStone(cx + cos(a) * 55, top + 100 + sin(a) * 73, 6.5))
                }
            }
            2 -> {
                metal.append("""<rect x="${f(cx - 3)}" y="${f(top + 12)}" width="6" height="26" rx="3" fill="url(#metalShade)"/>""")
                metal.append("""<path d="M${f(cx - 60)} ${f(top + 50)} A64 64 0 0 0 ${f(cx + 60)} ${f(top + 50)} A52 44 0 0 1 ${f(cx - 60)} ${f(top + 50)} Z" fill="url(#metal)" $OUTLINE/>""")
                listOf(-36.0, 0.0, 36.0).forEachIndexed { i, dx ->
                    val len = if (i == 1) 70.0 else 48.0
                    metal.append("""<rect x="${f(cx + dx - 2)}" y="${f(top + 86 + (if (i == 1) 8.0 else 0.0))}" width="4" height="${f(len - 20)}" fill="url(#metalShade)"/>""")
                    stones.append(pearStone(cx + dx, top + 86 + len, 22.0, 34.0))
                }
            }
            else -> {
                for (i in 0 until 6) {
                    val a = i * PI / 3
                    metal.append("""<ellipse cx="${f(cx + cos(a) * 26)}" cy="${f(top + 60 + sin(a) * 26)}" rx="17" ry="17" fill="url(#metal)" $OUTLINE/>""")
                    stones.append(roundStone(cx + cos(a) * 26, top + 60 + sin(a) * 26, 11.0))
                }
                metal.append("""<circle cx="${f(cx)}" cy="${f(top + 60)}" r="14" fill="url(#metal)" $OUTLINE/>""")
                stones.append(roundStone(cx, top + 60, 9.0))
            }
        }
        return metal.toString() to stones.toString()
    }

    private fun earrings(p: Params, dx: Double, dy: Double, scale: Double): String {
        val (m1, s1) = earring(p, 170.0, 120.0)
        val (m2, s2) = earring(p, 342.0, 120.0)
        val body = "$m1$m2<g id=\"stones\">$s1$s2</g>"
        return if (scale == 1.0 && dx == 0.0 && dy == 0.0) body
        else """<g transform="translate(${f(dx)} ${f(dy)}) scale(${f(scale)})">$body</g>"""
    }

    private fun chainPoints(x0: Double, y0: Double, cx: Double, cy: Double, x1: Double, y1: Double, n: Int) =
        (0..n).map { i ->
            val t = i.toDouble() / n
            val x = (1 - t) * (1 - t) * x0 + 2 * (1 - t) * t * cx + t * t * x1
            val y = (1 - t) * (1 - t) * y0 + 2 * (1 - t) * t * cy + t * t * y1
            x to y
        }

    private fun pendant(p: Params, dx: Double, dy: Double, scale: Double, chain: Boolean): String {
        val metal = StringBuilder(); val stones = StringBuilder()
        val cx = 256.0; val cy = 330.0
        if (chain) {
            chainPoints(70.0, 20.0, 140.0, 190.0, 248.0, 212.0, 22).forEachIndexed { i, (x, y) ->
                metal.append("""<ellipse cx="${f(x)}" cy="${f(y)}" rx="${if (i % 2 == 0) 6 else 3}" ry="4" fill="url(#metal)" stroke="#3a2a10" stroke-opacity="0.3"/>""")
            }
            chainPoints(442.0, 20.0, 372.0, 190.0, 264.0, 212.0, 22).forEachIndexed { i, (x, y) ->
                metal.append("""<ellipse cx="${f(x)}" cy="${f(y)}" rx="${if (i % 2 == 0) 6 else 3}" ry="4" fill="url(#metal)" stroke="#3a2a10" stroke-opacity="0.3"/>""")
            }
        }
        metal.append("""<rect x="${f(cx - 9)}" y="208" width="18" height="34" rx="9" fill="url(#metalShade)" $OUTLINE/>""")
        when (p.variant % 4) {
            0 -> {
                metal.append("""<path d="M$cx 236 C${f(cx + 18)} 270 ${f(cx + 62)} 300 ${f(cx + 62)} 342 A62 64 0 0 1 ${f(cx - 62)} 342 C${f(cx - 62)} 300 ${f(cx - 18)} 270 $cx 236 Z" fill="url(#metal)" $OUTLINE/>""")
                stones.append(pearStone(cx, 330.0, 92.0, 150.0))
            }
            1 -> {
                metal.append("""<path d="M$cx 290 C$cx 260 ${f(cx - 80)} 250 ${f(cx - 80)} 300 C${f(cx - 80)} 340 ${f(cx - 30)} 370 $cx 400 C${f(cx + 30)} 370 ${f(cx + 80)} 340 ${f(cx + 80)} 300 C${f(cx + 80)} 250 $cx 260 $cx 290 Z" fill="url(#metal)" $OUTLINE/>""")
                metal.append("""<path d="M${f(cx - 56)} 296 C${f(cx - 52)} 330 ${f(cx - 20)} 356 $cx 374" fill="none" stroke="#FFFFFF" stroke-opacity="0.5" stroke-width="3" stroke-linecap="round"/>""")
                stones.append(roundStone(cx, 318.0, 20.0))
            }
            2 -> {
                metal.append("""<circle cx="$cx" cy="$cy" r="88" fill="url(#metal)" $OUTLINE/>""")
                metal.append("""<circle cx="$cx" cy="$cy" r="74" fill="url(#metalShade)"/>""")
                metal.append(star8(cx, cy, 66.0, "url(#metal)", OUTLINE))
                metal.append(star8(cx, cy, 40.0, "url(#metalShade)"))
                for (i in 0 until 8) {
                    val a = i * PI / 4
                    stones.append(roundStone(cx + cos(a) * 80, cy + sin(a) * 80, 5.5))
                }
                stones.append(roundStone(cx, cy, 16.0))
            }
            else -> {
                metal.append("""<path d="M${f(cx - 30)} 250 A90 90 0 1 0 ${f(cx + 70)} 390 A72 72 0 1 1 ${f(cx - 30)} 250 Z" fill="url(#metal)" $OUTLINE/>""")
                if (p.motifLetter.isNotBlank()) metal.append(engraving(p.motifLetter.take(1).uppercase(), cx + 34, 330.0, 54.0))
                else metal.append(star8(cx + 40, 300.0, 26.0, "url(#metal)", OUTLINE))
                for (i in 0 until 5) {
                    val a = PI * 0.62 + i * PI * 0.17
                    stones.append(roundStone(cx - 10 + cos(a) * 80, 320 + sin(a) * 80, 6.0))
                }
            }
        }
        if (p.engraving.isNotBlank()) metal.append(engraving(p.engraving, cx, 452.0, 20.0))
        val body = "$metal<g id=\"stones\">$stones</g>"
        return if (scale == 1.0 && dx == 0.0 && dy == 0.0) body
        else """<g transform="translate(${f(dx)} ${f(dy)}) scale(${f(scale)})">$body</g>"""
    }

    private fun bracelet(p: Params): String = buildString {
        val cx = 256.0; val cy = 270.0; val ro = 205.0; val ryo = 112.0
        val t = when (p.variant % 4) { 2 -> 54.0; 1 -> 30.0; else -> 26.0 }
        val stones = StringBuilder()
        if (p.variant % 4 == 3) {
            for (i in 0 until 22) {
                val a = i * 2 * PI / 22
                val x = cx + cos(a) * (ro - 14); val y = cy + sin(a) * (ryo - 6)
                val paint = if (sin(a) > 0) "url(#metal)" else "url(#metalShade)"
                append("""<ellipse cx="${f(x)}" cy="${f(y)}" rx="22" ry="12" fill="none" stroke="$paint" stroke-width="7" transform="rotate(${f(a * 180 / PI + 90)} ${f(x)} ${f(y)})"/>""")
            }
            stones.append(roundStone(cx, cy + ryo - 6, 9.0))
        } else {
            append(bandHalf(cx, cy, ro, ryo, t, false, "url(#metalShade)"))
            append(bandHalf(cx, cy, ro, ryo, t, true, "url(#metal)"))
            append(highlightArc(cx, cy, ro - t / 2, ryo - t / 4))
            when (p.variant % 4) {
                0 -> for (i in 1..9) {
                    val a = PI * i / 10
                    stones.append(roundStone(cx + cos(a) * (ro - t / 2), cy + sin(a) * (ryo - t * 0.22), 9.0))
                }
                1 -> for (i in 1..8) {
                    val a = PI * i / 9
                    append(star8(cx + cos(a) * (ro - t / 2), cy + sin(a) * (ryo - t * 0.22), 9.0, "url(#metalShade)"))
                }
                else -> {
                    append("""<ellipse cx="$cx" cy="${f(cy + ryo - t * 0.3)}" rx="40" ry="28" fill="url(#metal)" $OUTLINE/>""")
                    stones.append(roundStone(cx, cy + ryo - t * 0.3, 20.0))
                }
            }
        }
        append("""<g id="stones">$stones</g>""")
        append(engraving(p.engraving, cx, cy + ryo - t * 0.7, 16.0))
    }

    private fun chain(p: Params): String = buildString {
        val pts = chainPoints(40.0, 120.0, 256.0, 520.0, 472.0, 120.0, 30)
        pts.forEachIndexed { i, (x, y) ->
            val next = pts.getOrElse(i + 1) { pts[i - 1] }
            val ang = Math.toDegrees(kotlin.math.atan2(next.second - y, next.first - x))
            when (p.variant % 4) {
                0 -> append("""<ellipse cx="${f(x)}" cy="${f(y)}" rx="13" ry="${if (i % 2 == 0) 8 else 3}" fill="none" stroke="url(#metal)" stroke-width="5" transform="rotate(${f(ang)} ${f(x)} ${f(y)})"/>""")
                1 -> append("""<rect x="${f(x - 12)}" y="${f(y - 5)}" width="24" height="10" rx="5" fill="url(#metal)" stroke="#3a2a10" stroke-opacity="0.3" transform="rotate(${f(ang + 35)} ${f(x)} ${f(y)})"/>""")
                2 -> append("""<ellipse cx="${f(x)}" cy="${f(y)}" rx="${if (i % 4 == 0) 20 else 11}" ry="7" fill="none" stroke="url(#metal)" stroke-width="5" transform="rotate(${f(ang)} ${f(x)} ${f(y)})"/>""")
                else -> append("""<circle cx="${f(x)}" cy="${f(y)}" r="8" fill="url(#metal)" stroke="#3a2a10" stroke-opacity="0.3"/>""")
            }
        }
        append("""<rect x="244" y="314" width="24" height="14" rx="7" fill="url(#metalShade)" $OUTLINE/>""")
        append("<g id=\"stones\"></g>")
    }

    private fun set(p: Params): String =
        pendant(p.copy(type = ItemType.PENDANT), 40.0, 30.0, 0.62, chain = true) +
            earrings(p.copy(type = ItemType.EARRINGS, variant = if (p.variant % 4 == 2) 3 else p.variant), 210.0, 240.0, 0.55)
}
