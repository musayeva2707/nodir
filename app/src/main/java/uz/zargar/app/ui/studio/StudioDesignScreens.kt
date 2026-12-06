package uz.zargar.app.ui.studio

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import uz.zargar.app.ai.BandWidth
import uz.zargar.app.ai.DesignSource
import uz.zargar.app.ai.DesignVersion
import uz.zargar.app.ai.EngravingFont
import uz.zargar.app.ai.EngravingSpec
import uz.zargar.app.ai.ItemType
import uz.zargar.app.ai.Metal
import uz.zargar.app.ai.StoneColor
import uz.zargar.app.ai.SvgStyler
import uz.zargar.app.ai.WorkingDesign
import uz.zargar.app.data.PriceEstimator
import uz.zargar.app.ui.components.Banner
import uz.zargar.app.ui.components.BannerKind
import uz.zargar.app.ui.components.ColorSwatch
import uz.zargar.app.ui.components.ConceptNotice
import uz.zargar.app.ui.components.Divider
import uz.zargar.app.ui.components.KeyValue
import uz.zargar.app.ui.components.PrimaryButton
import uz.zargar.app.ui.components.SecondaryButton
import uz.zargar.app.ui.components.Tag
import uz.zargar.app.ui.components.TextAction
import uz.zargar.app.ui.components.ZCard
import uz.zargar.app.ui.components.ZChip
import uz.zargar.app.ui.components.ZTextField
import uz.zargar.app.ui.components.ZTopBar
import uz.zargar.app.ui.theme.Zc
import uz.zargar.app.ui.theme.Zs
import uz.zargar.app.ui.theme.Zt
import java.util.Locale

/** How a results tile looks with the brief's metal and stone choices applied. */
fun previewSvg(v: DesignVersion, metal: Metal?, stone: StoneColor?, noStones: Boolean): String =
    SvgStyler.style(v.svg, metal ?: PriceEstimator.metalOf(v.spec), stone ?: StoneColor.parse(v.spec.stones.firstOrNull()?.colour) ?: StoneColor.DIAMOND, !noStones)

// ------------------------------------------------------------------ A-04 Results

@Composable
fun ResultsScreen(vm: StudioViewModel, onBack: () -> Unit, onKeep: () -> Unit, onRegenerate: () -> Unit) {
    val s by vm.state.collectAsState()
    var enlarged by remember { mutableStateOf<Int?>(null) }
    var comparing by remember { mutableStateOf(false) }
    val b = s.brief
    Scaffold(
        topBar = { ZTopBar("Your designs", onBack) },
        containerColor = Zc.Background,
        bottomBar = {
            Row(Modifier.navigationBarsPadding().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Generate again", { if (vm.generate()) onRegenerate() }, Modifier.weight(1f), icon = Icons.Rounded.Refresh)
                PrimaryButton("Compare (${s.compare.size})", { comparing = true }, Modifier.weight(1f), enabled = s.compare.size == 2, icon = Icons.Rounded.Compare)
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text("Tap a design to enlarge it. Pick two to compare.", style = Zt.BodySmall)
            if (s.results.isNotEmpty() && s.results.all { it.source == DesignSource.OFFLINE }) {
                Spacer(Modifier.height(8.dp))
                Banner("Offline concepts from the built-in generator.", BannerKind.WARNING)
            }
            Spacer(Modifier.height(12.dp))
            s.results.chunked(2).forEachIndexed { row, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEachIndexed { col, v ->
                        val i = row * 2 + col
                        Column(Modifier.weight(1f).padding(bottom = 12.dp)) {
                            Box {
                                DesignArt(previewSvg(v, b.metal, b.stoneColor, b.noStones), v.name, Modifier.fillMaxWidth().aspectRatio(1f).clickable { enlarged = i })
                                IconButton({ vm.toggleCompare(i) }, Modifier.align(Alignment.TopEnd)) {
                                    Icon(if (i in s.compare) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, "Select to compare", tint = Zc.Primary)
                                }
                                Tag("Concept", Zc.Surface, Zc.TextSecondary, Modifier.align(Alignment.BottomStart).padding(8.dp))
                            }
                            Text(v.name, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                            Text(v.concept, style = Zt.Caption, maxLines = 2)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            ConceptNotice()
            Spacer(Modifier.height(16.dp))
        }
    }

    enlarged?.let { i ->
        val v = s.results.getOrNull(i) ?: return@let
        AlertDialog(
            onDismissRequest = { enlarged = null },
            containerColor = Zc.Surface,
            title = { Text(v.name, style = Zt.Title2) },
            text = {
                Column {
                    DesignArt(previewSvg(v, b.metal, b.stoneColor, b.noStones), v.name, Modifier.fillMaxWidth().aspectRatio(1f))
                    Spacer(Modifier.height(8.dp))
                    Text(v.concept, style = Zt.BodySmall)
                    if (v.feasibilityWarning.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Banner("This may be hard to make. Masters may suggest changes. ${v.feasibilityWarning}", BannerKind.WARNING)
                    }
                }
            },
            confirmButton = { PrimaryButton("Keep this one", { enlarged = null; vm.keep(v); onKeep() }) },
            dismissButton = { TextAction("Close", { enlarged = null }) },
        )
    }

    if (comparing && s.compare.size == 2) {
        AlertDialog(
            onDismissRequest = { comparing = false },
            containerColor = Zc.Surface,
            title = { Text("Side by side", style = Zt.Title2) },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    s.compare.forEach { i ->
                        val v = s.results[i]
                        Column(Modifier.weight(1f)) {
                            DesignArt(previewSvg(v, b.metal, b.stoneColor, b.noStones), v.name, Modifier.fillMaxWidth().aspectRatio(0.8f))
                            Text(v.name, style = Zt.BodySmall.copy(color = Zc.TextPrimary), maxLines = 1)
                            Text("${fmt(v.spec.weightGMin)}–${fmt(v.spec.weightGMax)} g · ${v.spec.complexity}", style = Zt.Caption)
                            TextAction("Keep", { comparing = false; vm.keep(v); onKeep() })
                        }
                    }
                }
            },
            confirmButton = { TextAction("Close", { comparing = false }) },
        )
    }
}

private fun fmt(d: Double) = String.format(Locale.US, "%.1f", d)

// ------------------------------------------------------------------ A-05 Edit

private val suggestions = listOf("Thinner band", "Add a small stone", "Rose gold", "Add initials", "More minimal", "Uzbek ornament")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditScreen(vm: StudioViewModel, onBack: () -> Unit, onDone: () -> Unit) {
    val s by vm.state.collectAsState()
    val d = s.design ?: return
    var prompt by remember { mutableStateOf("") }
    var brushOn by remember { mutableStateOf(false) }
    val strokes = remember { mutableStateListOf<Offset>() }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var engravingText by remember(d.id) { mutableStateOf(d.engraving.text) }

    fun region(): String? {
        if (strokes.isEmpty() || boxSize.width == 0) return null
        val sx = 512f / boxSize.width; val sy = 512f / boxSize.height
        val xs = strokes.map { it.x * sx }; val ys = strokes.map { it.y * sy }
        val pad = 18f
        return String.format(Locale.US, "x %.0f to %.0f, y %.0f to %.0f", (xs.min() - pad).coerceAtLeast(0f), (xs.max() + pad).coerceAtMost(512f), (ys.min() - pad).coerceAtLeast(0f), (ys.max() + pad).coerceAtMost(512f))
    }

    fun send(text: String) {
        val r = if (brushOn) region() else null
        vm.applyEdit(text, r)
        prompt = ""
        strokes.clear(); brushOn = false
    }

    Scaffold(
        topBar = {
            ZTopBar("Edit design", onBack) {
                IconButton(vm::undo, enabled = d.canUndo && !s.editing) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo") }
                IconButton(vm::redo, enabled = d.canRedo && !s.editing) { Icon(Icons.AutoMirrored.Rounded.Redo, "Redo") }
            }
        },
        containerColor = Zc.Background,
        bottomBar = {
            Column(Modifier.navigationBarsPadding().imePadding().background(Zc.Background).padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(if (brushOn) "Describe the change for the painted area" else "Describe a change", style = Zt.Body, color = Zc.TextSecondary) },
                        shape = Zs.Control,
                        maxLines = 3,
                        textStyle = Zt.Body,
                        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Zc.Surface, unfocusedContainerColor = Zc.Surface, unfocusedBorderColor = Zc.Border),
                    )
                    IconButton({ send(prompt) }, enabled = prompt.isNotBlank() && !s.editing) { Icon(Icons.AutoMirrored.Rounded.Send, "Apply change", tint = Zc.Primary) }
                }
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Done: see design card", onDone, Modifier.fillMaxWidth(), enabled = !s.editing)
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            // Image with brush overlay
            Box(Modifier.fillMaxWidth().aspectRatio(1f).onSizeChanged { boxSize = it }) {
                DesignArt(d.styledSvg, d.current.name, Modifier.fillMaxSize())
                if (brushOn || strokes.isNotEmpty()) {
                    Canvas(
                        Modifier.fillMaxSize().pointerInput(brushOn) {
                            if (brushOn) detectDragGestures { change, _ -> strokes.add(change.position) }
                        },
                    ) {
                        strokes.forEach { p -> drawCircle(Zc.Primary.copy(alpha = 0.28f), radius = 22.dp.toPx(), center = p) }
                    }
                }
                if (s.editing) {
                    Box(Modifier.fillMaxSize().clip(Zs.Card).background(Color.White.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Zc.Primary)
                            Spacer(Modifier.height(8.dp))
                            Text("Updating your design…", style = Zt.Body)
                            TextAction("Cancel", vm::cancelEdit)
                        }
                    }
                }
                Row(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                    if (strokes.isNotEmpty()) IconButton({ strokes.clear() }) { Icon(Icons.Rounded.LayersClear, "Clear painted area") }
                    IconButton({ brushOn = !brushOn }) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(if (brushOn) Zc.Primary else Zc.Surface), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Brush, "Brush edit", tint = if (brushOn) Color.White else Zc.Primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Tag(if (d.current.source == DesignSource.AI) "AI concept" else "Offline concept", Zc.Surface, Zc.TextSecondary, Modifier.align(Alignment.BottomStart).padding(8.dp))
            }
            if (brushOn) Text("Paint over the part you want to change, then describe the change below.", style = Zt.Caption, color = Zc.Primary, modifier = Modifier.padding(top = 6.dp))
            s.editMessage?.let { Spacer(Modifier.height(8.dp)); Banner(it, BannerKind.INFO, action = "OK", onAction = vm::dismissEditMessage) }
            if (d.current.feasibilityWarning.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Banner("This may be hard to make. Masters may suggest changes. ${d.current.feasibilityWarning}", BannerKind.WARNING)
            }

            // Version strip
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(d.versions, key = { _, v -> v.id }) { i, v ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(Zs.Control).clickable { vm.selectVersion(i) }) {
                        DesignArt(
                            SvgStyler.style(v.svg, d.metal, d.stoneColor, d.stonesVisible), "Version ${i + 1}",
                            Modifier.size(64.dp).border(if (i == d.index) 2.dp else 1.dp, if (i == d.index) Zc.Gold else Zc.Border, Zs.Card),
                        )
                        Text("v${i + 1}", style = Zt.Caption, color = if (i == d.index) Zc.TextPrimary else Zc.TextSecondary)
                    }
                }
            }

            // Prompt suggestions
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                suggestions.forEach { sug ->
                    ZChip(sug, false, {
                        when (sug) {
                            "Rose gold" -> vm.setMetal(Metal.ROSE_GOLD)
                            "Thinner band" -> { vm.setBandWidth(BandWidth.THIN); send("Make the band thinner (about ${BandWidth.THIN.mm}).") }
                            else -> send(sug)
                        }
                    }, leading = { Icon(Icons.Rounded.AutoAwesome, null, tint = Zc.Gold, modifier = Modifier.size(14.dp)) })
                }
            }

            // Direct controls
            Spacer(Modifier.height(20.dp))
            Text("Metal", style = Zt.Title3)
            Text("Changes instantly, no AI needed.", style = Zt.Caption)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Metal.entries.forEach { m -> ColorSwatch(m.swatch, m.label, d.metal == m, { vm.setMetal(m) }) }
            }
            if (d.metal != Metal.SILVER) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("585", "750").forEach { f -> ZChip("Gold $f", d.fineness == f, { vm.setFineness(f) }) }
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Stones", style = Zt.Title3, modifier = Modifier.weight(1f))
                Switch(d.stonesVisible, vm::setStonesVisible, colors = SwitchDefaults.colors(checkedTrackColor = Zc.Primary))
            }
            if (d.stonesVisible) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StoneColor.entries.forEach { c -> ColorSwatch(c.swatch, c.label, d.stoneColor == c, { vm.setStoneColor(c) }) }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(if (d.current.spec.item == ItemType.RING) "Band width and size" else "Thickness and size", style = Zt.Title3)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BandWidth.entries.forEach { w -> ZChip("${w.label} · ${w.mm}", d.bandWidth == w, { vm.setBandWidth(w) }) }
            }
            Spacer(Modifier.height(12.dp))
            ZTextField(d.size, vm::setSize, "Size", placeholder = if (d.current.spec.item == ItemType.RING) "e.g. 17" else "e.g. 45 cm")

            Spacer(Modifier.height(20.dp))
            Text("Engraving", style = Zt.Title3)
            Spacer(Modifier.height(8.dp))
            ZTextField(engravingText, { engravingText = it.take(20); vm.setEngraving(d.engraving.copy(text = engravingText)) }, "Text", placeholder = "Up to 20 characters", helper = "${engravingText.length}/20")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EngravingFont.entries.forEach { f -> ZChip(f.label, d.engraving.font == f.label, { vm.setEngraving(d.engraving.copy(font = f.label)) }) }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("inside", "outside").forEach { p -> ZChip(p.replaceFirstChar { it.uppercase() }, d.engraving.position == p, { vm.setEngraving(d.engraving.copy(position = p)) }) }
            }
            Spacer(Modifier.height(12.dp))
            SecondaryButton("Apply width, size and engraving", vm::applyControls, Modifier.fillMaxWidth(), enabled = !s.editing, icon = Icons.Rounded.AutoAwesome)
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ------------------------------------------------------------------ A-07 Design card

@Composable
fun DesignCardScreen(vm: StudioViewModel, onBack: () -> Unit, onEdit: () -> Unit, onFindMasters: () -> Unit, onGift: () -> Unit, onSaved: () -> Unit) {
    val s by vm.state.collectAsState()
    val d = s.design ?: return
    val spec = d.effectiveSpec
    val ctx = LocalContext.current
    Scaffold(
        topBar = {
            ZTopBar("Design card", onBack) {
                IconButton({
                    val text = "My Zargar design: ${d.current.name}. ${spec.metal} ${spec.fineness}, ${spec.itemType}, about ${fmt(spec.weightGMin)}–${fmt(spec.weightGMax)} g. Made with Zargar's AI studio."
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Share design"))
                }) { Icon(Icons.Rounded.Share, "Share") }
            }
        },
        containerColor = Zc.Background,
        bottomBar = {
            Column(Modifier.navigationBarsPadding().padding(16.dp)) {
                PrimaryButton("Find masters", onFindMasters, Modifier.fillMaxWidth(), icon = Icons.Rounded.Search)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("Save", onSaved, Modifier.weight(1f))
                    SecondaryButton("Gift this design", onGift, Modifier.weight(1f), icon = Icons.Rounded.CardGiftcard)
                }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            DesignArt(d.styledSvg, d.current.name, Modifier.fillMaxWidth().aspectRatio(1f))
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(d.versions, key = { _, v -> v.id }) { i, v ->
                    DesignArt(
                        SvgStyler.style(v.svg, d.metal, d.stoneColor, d.stonesVisible), "Version ${i + 1}",
                        Modifier.size(56.dp).border(if (i == d.index) 2.dp else 1.dp, if (i == d.index) Zc.Gold else Zc.Border, Zs.Card).clickable { vm.selectVersion(i) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(d.current.name, style = Zt.Title1)
                    if (d.current.concept.isNotBlank()) Text(d.current.concept, style = Zt.BodySmall)
                }
                TextAction("Edit", onEdit)
            }
            Spacer(Modifier.height(12.dp))
            ConceptNotice()
            if (d.current.feasibilityWarning.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Banner("This may be hard to make. Masters may suggest changes.", BannerKind.WARNING)
            }
            Spacer(Modifier.height(12.dp))
            ZCard(Modifier.fillMaxWidth()) {
                Text("Spec", style = Zt.Title3)
                Text("Filled by AI. Weight and price are estimates until a master confirms a quote.", style = Zt.Caption)
                Spacer(Modifier.height(8.dp))
                KeyValue("Item type", spec.itemType.replaceFirstChar { it.uppercase() })
                KeyValue("Metal and fineness", "${spec.metal} ${spec.fineness}")
                KeyValue("Dimensions", spec.dimensionsMm.ifBlank { "—" })
                KeyValue("Estimated weight", "${fmt(spec.weightGMin)} – ${fmt(spec.weightGMax)} g")
                KeyValue("Stones", if (spec.stones.isEmpty()) "None" else spec.stones.joinToString("; ") { "${it.count} × ${it.type}${if (it.sizeMm > 0) " ${fmt(it.sizeMm)} mm" else ""}" })
                KeyValue("Engraving", if (spec.engraving.text.isBlank()) "None" else "\"${spec.engraving.text}\" · ${spec.engraving.font} · ${spec.engraving.position}")
                KeyValue("Complexity", spec.complexity.replaceFirstChar { it.uppercase() })
                KeyValue("Size", spec.size.ifBlank { "Not set" })
                KeyValue("Style", spec.styleTags.joinToString(", ").ifBlank { "—" })
                if (spec.notes.isNotBlank()) {
                    Divider()
                    Spacer(Modifier.height(6.dp))
                    Text("Notes to the master", style = Zt.Caption)
                    Text(spec.notes, style = Zt.BodySmall.copy(color = Zc.TextPrimary))
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Small warning icon used inline. */
@Composable
fun WarningDot() = Icon(Icons.Rounded.Warning, null, tint = Zc.Warning, modifier = Modifier.size(16.dp))

@Composable
fun EditButton(onClick: () -> Unit) = IconButton(onClick) { Icon(Icons.Rounded.Edit, "Edit design") }

/** Used by both the masters list and the quotes screen. */
@Composable
fun DesignHeader(d: WorkingDesign, onEdit: () -> Unit) {
    val spec = d.effectiveSpec
    Row(verticalAlignment = Alignment.CenterVertically) {
        DesignArt(d.styledSvg, d.current.name, Modifier.size(64.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(d.current.name, style = Zt.Title3, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tag(spec.itemType.replaceFirstChar { it.uppercase() })
                Tag("${spec.metal.substringBefore(' ').let { if (it == "Silver") "Silver" else "Gold" }} ${spec.fineness}")
                Tag(if (spec.stoneCount == 0) "No stones" else "${spec.stoneCount} stone${if (spec.stoneCount > 1) "s" else ""}")
            }
        }
        EditButton(onEdit)
    }
}
