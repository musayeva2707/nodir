package uz.zargar.app.ui.studio

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uz.zargar.app.ai.ImageUtils
import uz.zargar.app.data.MasterMatch
import uz.zargar.app.data.MatchSort
import uz.zargar.app.ui.components.ArtFor
import uz.zargar.app.ui.components.Avatar
import uz.zargar.app.ui.components.Banner
import uz.zargar.app.ui.components.BannerKind
import uz.zargar.app.ui.components.EmptyState
import uz.zargar.app.ui.components.KeyValue
import uz.zargar.app.ui.components.PrimaryButton
import uz.zargar.app.ui.components.PromotedLabel
import uz.zargar.app.ui.components.Rating
import uz.zargar.app.ui.components.SecondaryButton
import uz.zargar.app.ui.components.Tag
import uz.zargar.app.ui.components.TextAction
import uz.zargar.app.ui.components.VerifiedBadge
import uz.zargar.app.ui.components.ZCard
import uz.zargar.app.ui.components.ZChip
import uz.zargar.app.ui.components.ZTopBar
import uz.zargar.app.ui.components.formatSom
import uz.zargar.app.ui.components.formatSomRange
import uz.zargar.app.ui.theme.Zc
import uz.zargar.app.ui.theme.Zs
import uz.zargar.app.ui.theme.Zt
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH)
fun readyBy(days: Int): String = LocalDate.now().plusDays(days.toLong()).format(dayFormat)

// ------------------------------------------------------------------ A-08 Masters for your design

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MastersForDesignScreen(vm: StudioViewModel, onBack: () -> Unit, onEdit: () -> Unit, onOpenMaster: (String) -> Unit, onRequested: () -> Unit) {
    val s by vm.state.collectAsState()
    val d = s.design ?: return
    val matches = remember(s.design, s.matchSort, s.pickup, s.minRating, s.brief.budgetMin, s.brief.budgetMax) { vm.matches() }
    var budgetOn by remember { mutableStateOf(s.brief.budgetMax > 0) }
    Scaffold(
        topBar = { ZTopBar("Masters for your design", onBack) },
        containerColor = Zc.Background,
        bottomBar = {
            if (matches.isNotEmpty()) Column(Modifier.navigationBarsPadding().padding(16.dp)) {
                PrimaryButton(
                    if (s.selectedMasters.isEmpty()) "Select up to 3 masters" else "Request quotes (${s.selectedMasters.size})",
                    { vm.requestQuotes(); onRequested() }, Modifier.fillMaxWidth(), enabled = s.selectedMasters.isNotEmpty(),
                )
                Text("Each master confirms a firm quote within 24 hours.", style = Zt.Caption, modifier = Modifier.padding(top = 6.dp).align(Alignment.CenterHorizontally))
            }
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { DesignHeader(d, onEdit) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MatchSort.entries) { sort -> ZChip(sort.label, s.matchSort == sort, { vm.setSort(sort) }) }
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZChip("Pickup in Tashkent", s.pickup, { vm.setPickup(!s.pickup) })
                    ZChip("Rating 4.7+", s.minRating > 0, { vm.setMinRating(if (s.minRating > 0) 0.0 else 4.7) })
                    ZChip("Budget up to 7 000 000", budgetOn, {
                        budgetOn = !budgetOn
                        vm.setBudget(0, if (budgetOn) 7_000_000 else 0)
                    })
                }
            }
            if (matches.isEmpty()) {
                item {
                    EmptyState(Icons.Rounded.SearchOff, "No masters can make this exactly as it is.")
                    Text("Try widening the search:", style = Zt.Body)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZChip("Try silver", false, { vm.setMetal(uz.zargar.app.ai.Metal.SILVER) })
                        ZChip("Remove stones", false, { vm.setStonesVisible(false) })
                        ZChip("Allow delivery", false, { vm.setPickup(false) })
                        ZChip("Any budget", false, { budgetOn = false; vm.setBudget(0, 0) })
                        ZChip("Any rating", false, { vm.setMinRating(0.0) })
                    }
                    Spacer(Modifier.height(16.dp))
                    SecondaryButton("Post to all masters", { vm.requestQuotes(); onRequested() }, Modifier.fillMaxWidth())
                }
            } else {
                item { Text("${matches.size} masters can make it · prices are estimates", style = Zt.Caption) }
                items(matches, key = { it.master.id }) { m ->
                    MasterMatchCard(m, selected = m.master.id in s.selectedMasters, onToggle = { vm.toggleMaster(m.master.id) }, onOpen = { onOpenMaster(m.master.id) })
                }
            }
        }
    }
}

@Composable
fun MasterMatchCard(m: MasterMatch, selected: Boolean, onToggle: () -> Unit, onOpen: () -> Unit) {
    val master = m.master
    ZCard(Modifier.fillMaxWidth().then(if (selected) Modifier.border(2.dp, Zc.Primary, Zs.Card) else Modifier), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(master.initials, master.avatarColor)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(master.shop, style = Zt.Title3, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(6.dp))
                    if (master.verified) VerifiedBadge()
                }
                Rating(m.adjustedRating, master.ratingCount)
            }
            IconButton(onToggle) {
                Icon(if (selected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, if (selected) "Selected" else "Select for quote", tint = Zc.Primary)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Estimate", style = Zt.Caption)
        Text(formatSomRange(m.estimateLow, m.estimateHigh), style = Zt.Price)
        Text("Ready by ${readyBy(m.readyDays)} · ${master.city} · ${master.completedOrders} orders", style = Zt.BodySmall)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (m.promoted) PromotedLabel()
            m.badges.forEach { Tag(it, Zc.GoldSoft, Zc.GoldText) }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0 until 3).forEach { i ->
                val p = uz.zargar.app.data.SampleData.pieces.filter { it.masterId == master.id }.getOrNull(i)
                ArtFor(
                    p?.type ?: uz.zargar.app.ai.ItemType.RING, p?.metal ?: master.metals.first(), p?.variant ?: i, p?.stoneColorIdx ?: i,
                    "Portfolio photo ${i + 1}", Modifier.weight(1f).aspectRatio(1f),
                )
            }
        }
    }
}

// ------------------------------------------------------------------ Quotes (design only)

@Composable
fun QuotesScreen(vm: StudioViewModel, onBack: () -> Unit, onAccepted: () -> Unit) {
    val s by vm.state.collectAsState()
    val d = s.design ?: return
    val all = remember(s.design) { vm.matches() }
    val chosen = all.filter { it.master.id in s.selectedMasters }.ifEmpty { all.take(2) }
    var accepted by remember { mutableStateOf<MasterMatch?>(null) }
    Scaffold(topBar = { ZTopBar("Quotes", onBack) }, containerColor = Zc.Background) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { DesignHeader(d) {} }
            item { Banner("Prototype: these quotes are simulated from each master's price table. Real masters reply within 24 hours.", BannerKind.INFO) }
            items(chosen, key = { it.master.id }) { m ->
                val final = ((m.estimateLow + m.estimateHigh) / 2 / 10_000) * 10_000
                ZCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(m.master.initials, m.master.avatarColor, 36.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(m.master.shop, style = Zt.Title3, modifier = Modifier.weight(1f))
                        Tag("Expires in 47 h", Color(0xFFFFF1DC), Zc.Warning)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(formatSom(final), style = Zt.Price.copy(fontSize = Zt.Title1.fontSize))
                    KeyValue("Deposit (50%)", formatSom(final / 2))
                    KeyValue("Ready by", readyBy(m.readyDays))
                    KeyValue("Included", "Gift box, purity mark, certificate")
                    KeyValue("Free design revisions", "2")
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton("Accept and pay deposit", { accepted = m }, Modifier.fillMaxWidth())
                }
            }
        }
    }
    accepted?.let { m ->
        val final = ((m.estimateLow + m.estimateHigh) / 2 / 10_000) * 10_000
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { accepted = null },
            containerColor = Zc.Surface,
            title = { Text("Pay deposit", style = Zt.Title2) },
            text = {
                Column {
                    Text("${formatSom(final / 2)} to ${m.master.shop}.", style = Zt.Body)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, null, tint = Zc.Success, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Your money is held until you receive your piece.", style = Zt.BodySmall)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Approved custom pieces are final sale. Test payment in this prototype.", style = Zt.Caption)
                }
            },
            confirmButton = { PrimaryButton("Pay with Click", { accepted = null; onAccepted() }) },
            dismissButton = { TextAction("Cancel", { accepted = null }) },
        )
    }
}

// ------------------------------------------------------------------ A-06 Chat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioChatScreen(vm: StudioViewModel, onBack: () -> Unit, onOpenDesign: () -> Unit) {
    val s by vm.state.collectAsState()
    var input by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val img = withContext(Dispatchers.IO) { ImageUtils.load(ctx, uri) }
            if (img != null) vm.attachChatImage(img) else Toast.makeText(ctx, "That image can't be used.", Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(Unit) { vm.startChat() }
    LaunchedEffect(s.chat.size) { if (s.chat.isNotEmpty()) list.animateScrollToItem(s.chat.lastIndex) }

    Scaffold(
        topBar = {
            ZTopBar("Design chat", onBack) {
                TextAction("Show me", vm::showMe)
            }
        },
        containerColor = Zc.Background,
        bottomBar = {
            Column(Modifier.navigationBarsPadding().imePadding().background(Zc.Background).padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (s.quickReplies.isNotEmpty() && !s.chatBusy) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        items(s.quickReplies) { q ->
                            ZChip(q, false, {
                                when (q) {
                                    "Show me" -> vm.showMe()
                                    "Try again" -> vm.retryChat()
                                    else -> vm.sendChat(q)
                                }
                            })
                        }
                    }
                }
                s.chatImage?.let { img ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                        Image(img.bitmap.asImageBitmap(), "Attached photo", Modifier.size(48.dp).clip(Zs.Control), contentScale = ContentScale.Crop)
                        Text("Photo attached", style = Zt.Caption, modifier = Modifier.padding(start = 8.dp).weight(1f))
                        IconButton({ vm.attachChatImage(null) }) { Icon(Icons.Rounded.Close, "Remove photo") }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Rounded.AddPhotoAlternate, "Attach a photo", tint = Zc.Primary)
                    }
                    OutlinedTextField(
                        value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                        placeholder = { Text("Type in Uzbek, Russian or English", style = Zt.Body, color = Zc.TextSecondary) },
                        shape = Zs.Control, maxLines = 4, textStyle = Zt.Body,
                        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Zc.Surface, unfocusedContainerColor = Zc.Surface, unfocusedBorderColor = Zc.Border),
                    )
                    IconButton({ vm.sendChat(input.trim()); input = "" }, enabled = !s.chatBusy && (input.isNotBlank() || s.chatImage != null)) {
                        Icon(Icons.AutoMirrored.Rounded.Send, "Send", tint = Zc.Primary)
                    }
                }
            }
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), state = list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (s.offline) item { Banner("Offline assistant: scripted questions and built-in concepts.", BannerKind.WARNING) }
            items(s.chat.size) { i ->
                when (val item = s.chat[i]) {
                    is ChatItem.Message -> Bubble(item)
                    is ChatItem.Error -> Banner(item.text, BannerKind.ERROR)
                    ChatItem.Generating -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Zc.Primary)
                            Spacer(Modifier.width(8.dp))
                            val g = s.generation
                            Text(if (g != null && g.ready > 0) "${g.ready} of 4 designs ready…" else "Drawing four concepts…", style = Zt.BodySmall)
                        }
                    }
                    is ChatItem.Designs -> {
                        Column {
                            item.designs.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                                    pair.forEach { v ->
                                        Column(Modifier.weight(1f).clip(Zs.Card).clickable { vm.keep(v); onOpenDesign() }) {
                                            DesignArt(previewSvg(v, s.brief.metal, s.brief.stoneColor, s.brief.noStones), v.name, Modifier.fillMaxWidth().aspectRatio(1f))
                                            Text(v.name, style = Zt.Caption.copy(color = Zc.TextPrimary, fontWeight = FontWeight.SemiBold), maxLines = 1, modifier = Modifier.padding(4.dp))
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                            Text("AI concepts. Tap one to edit it.", style = Zt.Caption)
                        }
                    }
                }
            }
            if (s.chatBusy && s.chat.lastOrNull() !is ChatItem.Generating) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = Zc.Gold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Thinking…", style = Zt.BodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun Bubble(m: ChatItem.Message) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.fromUser) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.widthIn(max = 300.dp)
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = if (m.fromUser) 16.dp else 4.dp, bottomEnd = if (m.fromUser) 4.dp else 16.dp))
                .background(if (m.fromUser) Zc.Primary else Zc.Surface)
                .then(if (m.fromUser) Modifier else Modifier.border(1.dp, Zc.Border, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp)))
                .padding(12.dp),
        ) {
            m.image?.let {
                Image(it.asImageBitmap(), "Your photo", Modifier.size(160.dp).clip(Zs.Control), contentScale = ContentScale.Crop)
                if (m.text.isNotBlank()) Spacer(Modifier.height(6.dp))
            }
            if (m.text.isNotBlank()) Text(m.text, style = Zt.Body, color = if (m.fromUser) Color.White else Zc.TextPrimary)
        }
    }
}
