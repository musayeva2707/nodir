package uz.zargar.app.ui.studio

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uz.zargar.app.ai.ImageUtils
import uz.zargar.app.ai.ItemType
import uz.zargar.app.ai.Metal
import uz.zargar.app.ai.StoneColor
import uz.zargar.app.ai.WorkingDesign
import uz.zargar.app.ui.components.Banner
import uz.zargar.app.ui.components.BannerKind
import uz.zargar.app.ui.components.ColorSwatch
import uz.zargar.app.ui.components.PrimaryButton
import uz.zargar.app.ui.components.ProgressLine
import uz.zargar.app.ui.components.SecondaryButton
import uz.zargar.app.ui.components.SectionHeader
import uz.zargar.app.ui.components.SvgImage
import uz.zargar.app.ui.components.TextAction
import uz.zargar.app.ui.components.ZCard
import uz.zargar.app.ui.components.ZChip
import uz.zargar.app.ui.components.ZTextField
import uz.zargar.app.ui.components.ZTopBar
import uz.zargar.app.ui.components.productBackdrop
import uz.zargar.app.ui.theme.Zc
import uz.zargar.app.ui.theme.Zs
import uz.zargar.app.ui.theme.Zt

// ------------------------------------------------------------------ A-01 Studio start

@Composable
fun StudioStartScreen(
    vm: StudioViewModel,
    recent: List<WorkingDesign>,
    onUpload: () -> Unit,
    onChat: () -> Unit,
    onOpenDesign: (WorkingDesign) -> Unit,
) {
    val s by vm.state.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Spacer(Modifier.height(8.dp))
        Text("Design with AI", style = Zt.Display)
        Spacer(Modifier.height(4.dp))
        Text("Start from a sketch or photo, or just describe it.", style = Zt.Body, color = Zc.TextSecondary)
        Spacer(Modifier.height(16.dp))
        UsageMeter(s.left, s.dailyLimit)
        if (!s.aiAvailable) {
            Spacer(Modifier.height(12.dp))
            Banner("Demo mode: no AI key in this build, so concepts come from the built-in generator. Add ANTHROPIC_API_KEY to local.properties for AI designs.", BannerKind.WARNING)
        }
        Spacer(Modifier.height(16.dp))
        BigOption(Icons.Rounded.AddPhotoAlternate, "Upload a sketch or photo", "A drawing on paper, jewelry you like, or a symbol to turn into a piece.") {
            vm.reset(); onUpload()
        }
        Spacer(Modifier.height(12.dp))
        BigOption(Icons.AutoMirrored.Rounded.Chat, "Describe it in chat", "Answer a few short questions and see four concepts.") {
            vm.reset(); onChat()
        }
        Spacer(Modifier.height(20.dp))
        Text("Quick start", style = Zt.Title3)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(ItemType.RING, ItemType.EARRINGS, ItemType.PENDANT, ItemType.BRACELET, ItemType.SET)) { t ->
                    ZChip(t.label, false, { vm.reset(); vm.quickStart(t); onUpload() })
                }
            }
        }
        if (recent.isNotEmpty()) {
            SectionHeader("Recent designs")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(recent.take(8), key = { it.id }) { d ->
                    Column(Modifier.width(120.dp).clip(Zs.Card).clickable { onOpenDesign(d) }) {
                        DesignArt(d.styledSvg, d.current.name, Modifier.fillMaxWidth().aspectRatio(1f))
                        Spacer(Modifier.height(4.dp))
                        Text(d.current.name, style = Zt.BodySmall.copy(color = Zc.TextPrimary), maxLines = 1)
                        Text(d.status.label, style = Zt.Caption)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun UsageMeter(left: Int, limit: Int) {
    ZCard(color = Zc.SurfaceAlt, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = Zc.Gold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("$left of $limit free generations left today", style = Zt.BodySmall.copy(color = Zc.TextPrimary))
        }
        Spacer(Modifier.height(8.dp))
        ProgressLine(left.toFloat() / limit)
    }
}

@Composable
private fun BigOption(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String, onClick: () -> Unit) {
    ZCard(Modifier.fillMaxWidth(), onClick = onClick, padding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(CircleShape).background(Zc.PrimarySoft), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Zc.Primary)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = Zt.Title3)
                Text(body, style = Zt.BodySmall)
            }
        }
    }
}

@Composable
fun DesignArt(svg: String, description: String, modifier: Modifier = Modifier) {
    Box(modifier.clip(Zs.Card).productBackdrop(), contentAlignment = Alignment.Center) {
        SvgImage(svg, description, Modifier.fillMaxSize().padding(8.dp))
    }
}

// ------------------------------------------------------------------ A-02 Upload

@Composable
fun UploadScreen(vm: StudioViewModel, onBack: () -> Unit, onNext: () -> Unit) {
    val s by vm.state.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val img = withContext(Dispatchers.IO) { ImageUtils.load(ctx, uri) }
            if (img != null) vm.addImage(img) else Toast.makeText(ctx, "That image can't be used. Use a JPG, PNG or HEIC under 10 MB.", Toast.LENGTH_LONG).show()
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) vm.addImage(ImageUtils.fromBitmap(bmp))
    }
    Scaffold(
        topBar = { ZTopBar("Upload", onBack) },
        containerColor = Zc.Background,
        bottomBar = {
            Column(Modifier.navigationBarsPadding().padding(16.dp)) {
                PrimaryButton("Continue", onNext, Modifier.fillMaxWidth())
                if (s.images.isEmpty()) Text("No picture? Continue and describe it in the next step.", style = Zt.Caption, modifier = Modifier.padding(top = 6.dp))
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text("Add up to 3 images", style = Zt.Title2)
            Spacer(Modifier.height(4.dp))
            Text("What works: a hand sketch on paper, a photo of jewelry you like, or a symbol or object to turn into jewelry (a flower, a letter, a family pattern).", style = Zt.BodySmall)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Camera", { camera.launch(null) }, Modifier.weight(1f), enabled = s.images.size < 3, icon = Icons.Rounded.CameraAlt)
                SecondaryButton("Gallery", { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f), enabled = s.images.size < 3, icon = Icons.Rounded.PhotoLibrary)
            }
            Spacer(Modifier.height(16.dp))
            s.images.forEachIndexed { i, img ->
                ZCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), padding = 8.dp) {
                    Image(img.bitmap.asImageBitmap(), "Your image ${i + 1}", Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(Zs.Control), contentScale = ContentScale.Fit)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Image ${i + 1}", style = Zt.BodySmall, modifier = Modifier.weight(1f).padding(start = 8.dp))
                        IconButton({ vm.replaceImage(i, ImageUtils.cropSquare(img)) }) { Icon(Icons.Rounded.Crop, "Crop to square") }
                        IconButton({ vm.replaceImage(i, ImageUtils.rotate(img)) }) { Icon(Icons.AutoMirrored.Rounded.RotateRight, "Rotate") }
                        IconButton({ vm.removeImage(i) }) { Icon(Icons.Rounded.Close, "Remove") }
                    }
                }
            }
            if (s.images.isEmpty()) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(Zs.Card).border(1.dp, Zc.Border, Zs.Card).background(Zc.Surface)
                        .clickable { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Draw, null, tint = Zc.Gold, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Tap to choose a picture", style = Zt.Body, color = Zc.TextSecondary)
                        Text("JPG, PNG or HEIC, up to 10 MB", style = Zt.Caption)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ------------------------------------------------------------------ A-03 Basics

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BasicsScreen(vm: StudioViewModel, onBack: () -> Unit, onGenerate: () -> Unit) {
    val s by vm.state.collectAsState()
    val b = s.brief
    var missingType by remember { mutableLongStateOf(0L) }
    Scaffold(
        topBar = { ZTopBar("The basics", onBack) },
        containerColor = Zc.Background,
        bottomBar = {
            Column(Modifier.navigationBarsPadding().padding(16.dp)) {
                if (s.error != null) Banner(s.error!!, BannerKind.ERROR, Modifier.padding(bottom = 8.dp))
                PrimaryButton("Generate 4 designs", {
                    if (b.itemType == null) missingType = System.currentTimeMillis()
                    else if (vm.generate()) onGenerate()
                }, Modifier.fillMaxWidth(), icon = Icons.Rounded.AutoAwesome)
                Text("${s.left} of ${s.dailyLimit} free generations left today", style = Zt.Caption, modifier = Modifier.padding(top = 6.dp).align(Alignment.CenterHorizontally))
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text("Item type", style = Zt.Title3)
            if (missingType > 0 && b.itemType == null) Text("Choose an item type to continue.", style = Zt.Caption, color = Zc.Error)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ItemType.entries.forEach { t -> ZChip(t.label, b.itemType == t, { vm.updateBrief { it.copy(itemType = t) } }) }
            }
            Spacer(Modifier.height(20.dp))
            Text("Metal and colour", style = Zt.Title3)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Metal.entries.forEach { m -> ColorSwatch(m.swatch, m.label, b.metal == m, { vm.updateBrief { it.copy(metal = m) } }) }
            }
            Spacer(Modifier.height(20.dp))
            Text("Stones", style = Zt.Title3)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ColorSwatch(Zc.Surface, "None", b.noStones, { vm.updateBrief { it.copy(noStones = true, stoneColor = null) } })
                StoneColor.entries.forEach { c ->
                    ColorSwatch(c.swatch, c.label, !b.noStones && b.stoneColor == c, { vm.updateBrief { it.copy(noStones = false, stoneColor = c) } })
                }
            }
            Spacer(Modifier.height(20.dp))
            ZTextField(b.size, { v -> vm.updateBrief { it.copy(size = v) } }, "Size (if known)", placeholder = if (b.itemType == ItemType.RING) "e.g. 17" else "e.g. 45 cm", keyboardType = KeyboardType.Text)
            Spacer(Modifier.height(16.dp))
            ZTextField(b.note, { v -> vm.updateBrief { it.copy(note = v) } }, "Note (optional)", placeholder = "e.g. a tulip from my grandmother's suzani, her initial K", singleLine = false)
            Spacer(Modifier.height(16.dp))
            if (s.aiAvailable) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Use offline generator", style = Zt.Body)
                        Text("Instant concepts without the AI, for weak connections.", style = Zt.Caption)
                    }
                    Switch(s.forceOffline, vm::setForceOffline, colors = SwitchDefaults.colors(checkedTrackColor = Zc.Primary))
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ------------------------------------------------------------------ Generating

@Composable
fun GeneratingScreen(vm: StudioViewModel, onDone: () -> Unit, onCancel: () -> Unit) {
    val s by vm.state.collectAsState()
    val g = s.generation
    LaunchedEffect(g, s.results) { if (g == null && s.results.isNotEmpty() && s.error == null) onDone() }
    val steps = listOf(if (g?.withImages == true || s.images.isNotEmpty()) "Reading your sketch" else "Reading your brief", "Shaping the metal", "Adding details")
    Scaffold(containerColor = Zc.Background) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            if (g != null) {
                val pulse by animateFloatAsState(if ((g.ready + g.step) % 2 == 0) 1f else 0.6f, label = "pulse")
                Icon(Icons.Rounded.AutoAwesome, null, tint = Zc.Gold.copy(alpha = pulse), modifier = Modifier.size(56.dp).align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(16.dp))
                Text("Designing your piece", style = Zt.Display, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(24.dp))
                steps.forEachIndexed { i, label ->
                    Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        when {
                            i < g.step -> Icon(Icons.Rounded.CheckCircle, null, tint = Zc.Gold)
                            i == g.step -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Zc.Primary)
                            else -> Icon(Icons.Rounded.RadioButtonUnchecked, null, tint = Zc.Border)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(label, style = Zt.Body.copy(fontWeight = if (i == g.step) FontWeight.SemiBold else FontWeight.Normal), color = if (i > g.step) Zc.TextSecondary else Zc.TextPrimary)
                    }
                }
                Spacer(Modifier.height(16.dp))
                ProgressLine(g.ready / g.total.toFloat())
                Spacer(Modifier.height(8.dp))
                Text(
                    if (g.ready > 0) "${g.ready} of ${g.total} designs ready" else if (s.offline) "Usually a few seconds" else "Usually 20 to 40 seconds",
                    style = Zt.BodySmall,
                )
                Spacer(Modifier.height(32.dp))
                SecondaryButton("Cancel", { vm.cancelGeneration(); onCancel() }, Modifier.fillMaxWidth())
            } else if (s.error != null) {
                Text(if (s.refused) "We can't design this one" else "That didn't work", style = Zt.Title1)
                Spacer(Modifier.height(8.dp))
                Text(s.error!!, style = Zt.Body, color = Zc.TextSecondary)
                Spacer(Modifier.height(24.dp))
                if (!s.refused) PrimaryButton("Try again", { vm.clearError(); vm.generate() }, Modifier.fillMaxWidth())
                if (!s.refused && s.aiAvailable && !s.forceOffline) {
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton("Use offline concepts", { vm.clearError(); vm.setForceOffline(true); vm.generate() }, Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(8.dp))
                TextAction("Change the brief", { vm.clearError(); onCancel() }, Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

/** Short pause helper used by screens that animate in. */
