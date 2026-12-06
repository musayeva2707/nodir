package uz.zargar.app.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.xml.parsers.DocumentBuilderFactory

class SvgPipelineTest {

    private fun parse(svg: String) = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        .newDocumentBuilder().parse(svg.byteInputStream())

    @Test fun everyOfflineConceptIsWellFormedAfterStyling() {
        for (type in ItemType.entries) for (variant in 0 until 4) for (metal in Metal.entries) {
            val raw = ParametricRenderer.render(ParametricRenderer.Params(type, variant))
            val styled = SvgStyler.style(raw, metal, StoneColor.RUBY, true)
            parse(styled) // throws if malformed
            assertTrue("$type/$variant has no metal gradient", styled.contains("id=\"metal\""))
        }
    }

    @Test fun sanitizeRemovesScriptsAndHandlers() {
        val dirty = """<svg viewBox="0 0 100 100"><script>alert(1)</script><circle cx="50" cy="50" r="10" onclick="x()" fill="url(#metal)"/></svg>"""
        val clean = SvgStyler.sanitize(dirty)
        assertFalse(clean.contains("script"))
        assertFalse(clean.contains("onclick"))
        parse(SvgStyler.style(clean, Metal.ROSE_GOLD, StoneColor.DIAMOND, true))
    }

    @Test fun hidingStonesHidesTheStonesGroup() {
        val raw = ParametricRenderer.render(ParametricRenderer.Params(ItemType.RING, 1))
        val hidden = SvgStyler.style(raw, Metal.YELLOW_GOLD, StoneColor.DIAMOND, false)
        assertTrue(hidden.contains("display=\"none\""))
    }
}
