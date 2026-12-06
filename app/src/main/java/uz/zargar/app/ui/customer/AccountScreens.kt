package uz.zargar.app.ui.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.zargar.app.AppContainer
import uz.zargar.app.AppLanguage
import uz.zargar.app.ai.DesignStatus
import uz.zargar.app.ai.WorkingDesign
import uz.zargar.app.data.ChecklistStep
import uz.zargar.app.data.Order
import uz.zargar.app.data.SampleData
import uz.zargar.app.data.StatusKind
import uz.zargar.app.ui.components.*
import uz.zargar.app.ui.onboarding.FlowRowChips
import uz.zargar.app.ui.studio.DesignArt
import uz.zargar.app.ui.theme.Zc
import uz.zargar.app.ui.theme.Zs
import uz.zargar.app.ui.theme.Zt

// ------------------------------------------------------------------ C-08 Orders

@Composable
fun OrdersScreen(onOrder: (String) -> Unit) {
    val tabs = listOf("Active", "Completed", "Cancelled")
    var tab by remember { mutableIntStateOf(0) }
    val list = SampleData.customerOrders.filter { it.tab == tabs[tab] }
    Column(Modifier.fillMaxSize()) {
        Text("Orders", style = Zt.Title1, modifier = Modifier.padding(16.dp))
        TabRow(tab, containerColor = Zc.Background, contentColor = Zc.Primary) {
            tabs.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t, style = Zt.Button) }) }
        }
        if (list.isEmpty()) EmptyState(Icons.Rounded.Inventory2, "No ${tabs[tab].lowercase()} orders.")
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(list) { o -> OrderCard(o) { onOrder(o.id) } }
        }
    }
}

@Composable
fun OrderCard(o: Order, showCustomer: Boolean = false, onClick: () -> Unit) {
    val m = SampleData.master(o.masterId)
    ZCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtFor(o.type, o.metal, o.variant, o.stoneColorIdx, o.title, Modifier.size(64.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(o.title, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1)
                    if (o.custom) Tag("Custom", Zc.GoldSoft, Zc.GoldText)
                }
                Text("${o.number} · ${if (showCustomer) o.customerName else m.shop}", style = Zt.BodySmall)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(o.status, o.statusKind)
                    if (o.late) { Spacer(Modifier.width(6.dp)); Tag("Late", Color(0xFFFBE4E2), Zc.Error) }
                }
            }
        }
        if (o.statusKind == StatusKind.IN_PROGRESS || o.statusKind == StatusKind.ACTION) {
            Spacer(Modifier.height(10.dp))
            ProgressLine(o.progress)
            Spacer(Modifier.height(6.dp))
            Text(o.nextStep, style = Zt.BodySmall)
        }
    }
}

// ------------------------------------------------------------------ C-09 Order detail

@Composable
fun OrderDetailScreen(id: String, onBack: () -> Unit, onChat: (String) -> Unit, onReview: (String) -> Unit) {
    val o = SampleData.order(id)
    val m = SampleData.master(o.masterId)
    Column(Modifier.fillMaxSize()) {
        ZTopBar("Order ${o.number}", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtFor(o.type, o.metal, o.variant, o.stoneColorIdx, o.title, Modifier.size(88.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(o.title, style = Zt.Title2)
                    Text(m.shop, style = Zt.BodySmall)
                    Spacer(Modifier.height(4.dp))
                    StatusChip(o.status, o.statusKind)
                }
            }
            if (o.statusKind != StatusKind.CANCELLED && o.statusKind != StatusKind.DONE) Banner("Ready by ${o.readyDate}. ${o.nextStep}.", BannerKind.INFO)
            if (o.statusKind == StatusKind.DONE) Banner("Delivered. How did it turn out?", BannerKind.SUCCESS, action = "Review", onAction = { onReview(o.id) })
            Text("Progress", style = Zt.Title3)
            Timeline(o.steps)
            ZCard(Modifier.fillMaxWidth()) {
                KeyValue("Total", formatSom(o.total))
                KeyValue("Paid", formatSom(o.paid))
                KeyValue("Balance", formatSom(o.total - o.paid), valueColor = if (o.total > o.paid) Zc.Warning else Zc.Success)
                if (o.custom) Text("Deposit is held by Zargar until you approve the final photos.", style = Zt.Caption)
            }
        }
        Row(Modifier.fillMaxWidth().background(Zc.Surface).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton("Message master", { onChat(o.masterId) }, Modifier.weight(1f), icon = Icons.AutoMirrored.Rounded.Chat)
            if (o.total > o.paid && o.statusKind != StatusKind.CANCELLED) PrimaryButton("Pay balance", {}, Modifier.weight(1f), enabled = o.progress > 0.85f)
        }
    }
}

@Composable
fun Timeline(steps: List<ChecklistStep>, onToggle: ((Int) -> Unit)? = null) {
    val firstOpen = steps.indexOfFirst { !it.done }
    Column {
        steps.forEachIndexed { i, s ->
            Row(Modifier.fillMaxWidth().then(if (onToggle != null && !s.automatic) Modifier.clickable { onToggle(i) } else Modifier)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val current = i == firstOpen
                    Box(
                        Modifier.size(22.dp).clip(CircleShape).background(if (s.done) Zc.Success else if (current) Zc.Gold else Zc.SurfaceAlt),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (s.done) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        else if (current) Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
                    }
                    if (i < steps.lastIndex) Box(Modifier.width(2.dp).height(40.dp).background(if (s.done) Zc.Success else Zc.Border))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).padding(bottom = 8.dp)) {
                    Text(s.title, style = Zt.Body.copy(fontWeight = if (i == firstOpen) FontWeight.SemiBold else FontWeight.Normal, color = if (s.done || i == firstOpen) Zc.TextPrimary else Zc.TextSecondary))
                    val meta = listOfNotNull(s.date.ifBlank { null }, if (s.photos > 0) "${s.photos} photo${if (s.photos > 1) "s" else ""}" else null, if (s.photoRequired && !s.done) "photo needed" else null).joinToString(" · ")
                    if (meta.isNotBlank()) Text(meta, style = Zt.Caption)
                    if (s.note.isNotBlank()) Text(s.note, style = Zt.BodySmall)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ C-10 Chat with master (local only)

private data class Msg(val mine: Boolean, val text: String, val time: String)

@Composable
fun MasterChatScreen(masterId: String, onBack: () -> Unit) {
    val m = SampleData.master(masterId)
    val msgs = remember {
        mutableStateListOf(
            Msg(false, "Assalomu alaykum! The wax model is ready. Photos are in your order.", "10:12"),
            Msg(true, "It looks great. Can the band be a little thinner?", "10:20"),
            Msg(false, "Yes, 2 mm instead of 2.5 mm. No change to the price.", "10:24"),
        )
    }
    var input by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(msgs.size) { list.animateScrollToItem(msgs.lastIndex) }
    Column(Modifier.fillMaxSize().imePadding()) {
        ZTopBar(m.shop, onBack)
        Banner("Keep payments in Zargar. Your deposit is protected only here.", BannerKind.INFO, Modifier.padding(horizontal = 16.dp))
        LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(msgs) { msg ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.mine) Arrangement.End else Arrangement.Start) {
                    Column(
                        Modifier.widthIn(max = 280.dp)
                            .clip(RoundedCornerShape(16.dp, 16.dp, if (msg.mine) 4.dp else 16.dp, if (msg.mine) 16.dp else 4.dp))
                            .background(if (msg.mine) Zc.Primary else Zc.Surface).padding(12.dp),
                    ) {
                        Text(msg.text, style = Zt.Body, color = if (msg.mine) Color.White else Zc.TextPrimary)
                        Text(msg.time, style = Zt.Caption, color = if (msg.mine) Color.White.copy(alpha = 0.7f) else Zc.TextSecondary)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().background(Zc.Surface).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({}) { Icon(Icons.Rounded.AttachFile, "Attach photo") }
            OutlinedTextField(input, { input = it }, Modifier.weight(1f), placeholder = { Text("Message") }, shape = Zs.Pill, maxLines = 4)
            IconButton({ if (input.isNotBlank()) { msgs += Msg(true, input.trim(), "now"); input = "" } }) {
                Icon(Icons.AutoMirrored.Rounded.Send, "Send", tint = Zc.Primary)
            }
        }
    }
}

// ------------------------------------------------------------------ C-12 My designs (real: designs kept from the studio)

@Composable
fun MyDesignsScreen(container: AppContainer, onBack: () -> Unit, onOpen: (WorkingDesign) -> Unit, onCreate: () -> Unit) {
    val designs by container.designs.collectAsState()
    var confirm by remember { mutableStateOf<WorkingDesign?>(null) }
    Column(Modifier.fillMaxSize()) {
        ZTopBar("My designs", onBack)
        if (designs.isEmpty()) EmptyState(Icons.Rounded.AutoAwesome, "Designs you keep from the AI studio appear here.", "Design something", onCreate)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(designs, key = { it.id }) { d ->
                ZCard(Modifier.fillMaxWidth(), onClick = { onOpen(d) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DesignArt(d.styledSvg, d.current.name, Modifier.size(72.dp).clip(Zs.Control))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.current.name, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold))
                            Text("${d.metal.label} ${d.fineness} · ${d.versions.size} version${if (d.versions.size > 1) "s" else ""}", style = Zt.BodySmall)
                            Spacer(Modifier.height(4.dp))
                            StatusChip(d.status.label, if (d.status == DesignStatus.DRAFT) StatusKind.IN_PROGRESS else StatusKind.ACTION)
                        }
                        IconButton({ confirm = d }) { Icon(Icons.Rounded.DeleteOutline, "Delete design", tint = Zc.TextSecondary) }
                    }
                }
            }
        }
    }
    confirm?.let { d ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Delete this design?") },
            text = { Text("\"${d.current.name}\" and all its versions will be removed.") },
            confirmButton = { TextAction("Delete", { container.deleteDesign(d.id); confirm = null }, color = Zc.Error) },
            dismissButton = { TextAction("Keep", { confirm = null }) },
        )
    }
}

// ------------------------------------------------------------------ C-16 Notifications

@Composable
fun NotificationsScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ZTopBar("Notifications", onBack)
        LazyColumn {
            items(SampleData.notifications) { n ->
                Row(Modifier.fillMaxWidth().background(if (n.unread) Zc.PrimarySoft.copy(alpha = 0.4f) else Color.Transparent).padding(16.dp)) {
                    Box(Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(if (n.unread) Zc.Primary else Color.Transparent))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(n.title, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold))
                        Text(n.body, style = Zt.BodySmall)
                    }
                    Text(n.time, style = Zt.Caption)
                }
                Divider()
            }
        }
    }
}

// ------------------------------------------------------------------ C-18 Review

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewScreen(orderId: String, onBack: () -> Unit, onDone: () -> Unit) {
    val o = SampleData.order(orderId)
    var stars by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf(setOf<String>()) }
    Column(Modifier.fillMaxSize()) {
        ZTopBar("Review", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtFor(o.type, o.metal, o.variant, o.stoneColorIdx, o.title, Modifier.size(64.dp))
                Spacer(Modifier.width(12.dp))
                Column { Text(o.title, style = Zt.Title3); Text(SampleData.master(o.masterId).shop, style = Zt.BodySmall) }
            }
            Text("How was it?", style = Zt.Title2)
            Row {
                (1..5).forEach { i ->
                    IconButton({ stars = i }) { Icon(if (i <= stars) Icons.Rounded.Star else Icons.Rounded.StarBorder, "$i stars", tint = Zc.Gold, modifier = Modifier.size(36.dp)) }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Like the design", "On time", "Good quality", "Kept me updated", "Well packed").forEach { t ->
                    ZChip(t, t in tags, { tags = if (t in tags) tags - t else tags + t })
                }
            }
            ZTextField(text, { text = it }, "Tell others more (optional)", singleLine = false)
            SecondaryButton("Add photos", {}, icon = Icons.Rounded.AddAPhoto)
        }
        Box(Modifier.background(Zc.Surface).padding(16.dp)) { PrimaryButton("Post review", onDone, Modifier.fillMaxWidth(), enabled = stars > 0) }
    }
}

// ------------------------------------------------------------------ Friends

@Composable
fun FriendsScreen(onFriend: (String) -> Unit, onAdd: () -> Unit, onPrivacy: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Friends", style = Zt.Title1, modifier = Modifier.weight(1f))
            IconButton(onPrivacy) { Icon(Icons.Rounded.Lock, "Privacy") }
            IconButton(onAdd) { Icon(Icons.Rounded.PersonAdd, "Add friends") }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val soon = SampleData.friends.filter { (it.daysToBirthday ?: 999) <= 30 }
            if (soon.isNotEmpty()) item { SectionHeader("Birthdays soon") }
            items(soon) { f ->
                ZCard(Modifier.fillMaxWidth(), color = Zc.GoldSoft, onClick = { onFriend(f.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(f.initials, f.color)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(f.name, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold))
                            Text("${f.birthday} · in ${f.daysToBirthday} days", style = Zt.BodySmall)
                        }
                        Icon(Icons.Rounded.CardGiftcard, null, tint = Zc.GoldText)
                    }
                }
            }
            item { SectionHeader("All friends") }
            items(SampleData.friends) { f ->
                ListRowCard(f.name, if (f.sizeSaved) "Ring size saved" else "No sizes shared", f.initials, f.color) { onFriend(f.id) }
            }
        }
    }
}

@Composable
private fun ListRowCard(title: String, subtitle: String, initials: String, color: Long, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(Zs.Card).clickable(onClick = onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(initials, color)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(title, style = Zt.Body); Text(subtitle, style = Zt.BodySmall) }
        Icon(Icons.Rounded.ChevronRight, null, tint = Zc.TextSecondary)
    }
}

@Composable
fun AddFriendsScreen(onBack: () -> Unit) {
    var q by remember { mutableStateOf("") }
    var sent by remember { mutableStateOf(setOf<String>()) }
    val people = listOf("Shahzoda" to "+998 90 *** ** 14", "Bekzod" to "+998 93 *** ** 02", "Gulnora" to "+998 97 *** ** 88")
    Column(Modifier.fillMaxSize()) {
        ZTopBar("Add friends", onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ZTextField(q, { q = it }, "Phone number or name", prefix = "+998 ")
            SecondaryButton("Share invite link", {}, Modifier.fillMaxWidth(), icon = Icons.Rounded.Share)
            Text("From your contacts", style = Zt.Caption)
            people.filter { q.isBlank() || q.lowercase() in it.first.lowercase() }.forEach { (n, p) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(n.take(1), 0xFF6B6258)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(n, style = Zt.Body); Text(p, style = Zt.BodySmall) }
                    if (n in sent) Tag("Sent") else TextAction("Add", { sent = sent + n })
                }
            }
        }
    }
}

@Composable
fun FriendProfileScreen(id: String, onBack: () -> Unit, onGift: (String) -> Unit) {
    val f = SampleData.friends.first { it.id == id }
    Column(Modifier.fillMaxSize()) {
        ZTopBar(f.name, onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(f.initials, f.color, 64.dp)
                Spacer(Modifier.width(14.dp))
                Column { Text(f.name, style = Zt.Title2); Text("Birthday: ${f.birthday}", style = Zt.BodySmall) }
            }
            ZCard(Modifier.fillMaxWidth()) {
                Text("Sizes", style = Zt.Title3)
                if (f.sizeSaved) { KeyValue("Ring", "16.5"); KeyValue("Bracelet", "16 cm"); KeyValue("Chain", "45 cm") }
                else Text("${f.name} hasn't shared sizes. Gift a piece without a size, or ask.", style = Zt.BodySmall)
            }
            ZCard(Modifier.fillMaxWidth()) {
                Text("Wishlist", style = Zt.Title3)
                if (f.wishlist.isEmpty()) Text("Nothing here yet.", style = Zt.BodySmall)
                f.wishlist.forEach { Text("• $it", style = Zt.Body) }
            }
        }
        Box(Modifier.background(Zc.Surface).padding(16.dp)) { PrimaryButton("Send a gift", { onGift(f.id) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.CardGiftcard) }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    var sizes by remember { mutableStateOf(true) }
    var birthday by remember { mutableStateOf(true) }
    var wishlist by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        ZTopBar("What friends see", onBack)
        Column(Modifier.padding(16.dp)) {
            listOf(Triple("My sizes", sizes) { v: Boolean -> sizes = v }, Triple("My birthday", birthday) { v: Boolean -> birthday = v }, Triple("My wishlist", wishlist) { v: Boolean -> wishlist = v }).forEach { (label, value, set) ->
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = Zt.Body, modifier = Modifier.weight(1f))
                    Switch(value, set, colors = SwitchDefaults.colors(checkedTrackColor = Zc.Primary))
                }
                Divider()
            }
            Spacer(Modifier.height(12.dp))
            Text("Only friends you accept can see these. Masters never see them.", style = Zt.BodySmall)
        }
    }
}

// ------------------------------------------------------------------ Gift flow

@Composable
fun GiftScreen(friendId: String?, onBack: () -> Unit, onDesign: () -> Unit, onShop: () -> Unit) {
    val f = friendId?.let { id -> SampleData.friends.firstOrNull { it.id == id } }
    var wrap by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        ZTopBar("Send a gift", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (f != null) Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(f.initials, f.color); Spacer(Modifier.width(12.dp))
                Column { Text("For ${f.name}", style = Zt.Title3); Text(if (f.sizeSaved) "Size saved: 16.5" else "Size unknown", style = Zt.BodySmall) }
            }
            ZCard(Modifier.fillMaxWidth(), onClick = onDesign) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Zc.Gold); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text("Design something unique", style = Zt.Body.copy(fontWeight = FontWeight.SemiBold)); Text("Made by a master in 1–3 weeks", style = Zt.BodySmall) }
                }
            }
            ZCard(Modifier.fillMaxWidth(), onClick = onShop) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Storefront, null, tint = Zc.Primary); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text("Pick a ready piece", style = Zt.Body.copy(fontWeight = FontWeight.SemiBold)); Text("Delivered in 1–3 days", style = Zt.BodySmall) }
                }
            }
            if (f != null && f.wishlist.isNotEmpty()) {
                Text("From ${f.name}'s wishlist", style = Zt.Caption)
                FlowRowChips(f.wishlist, null) { onShop() }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Gift wrap and card", style = Zt.Body, modifier = Modifier.weight(1f))
                Switch(wrap, { wrap = it }, colors = SwitchDefaults.colors(checkedTrackColor = Zc.Primary))
            }
            if (wrap) ZTextField(note, { note = it }, "Card message", placeholder = "Tug'ilgan kuning bilan!", singleLine = false)
        }
    }
}

// ------------------------------------------------------------------ C-15 Profile

@Composable
fun ProfileScreen(
    container: AppContainer,
    onMyDesigns: () -> Unit,
    onSaved: () -> Unit,
    onNotifications: () -> Unit,
    onSizeGuide: () -> Unit,
    onSwitchRole: () -> Unit,
    onLogout: () -> Unit,
) {
    val session by container.session.collectAsState()
    val designs by container.designs.collectAsState()
    var langOpen by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(session.name.take(1), 0xFF1E3A5F, 64.dp)
            Spacer(Modifier.width(14.dp))
            Column { Text(session.name, style = Zt.Title2); Text(session.phone.ifBlank { "+998 90 123 45 67" } + " · " + session.city, style = Zt.BodySmall) }
        }
        ListRow("My designs", "${designs.size} kept from the AI studio", Icons.Rounded.AutoAwesome, onMyDesigns)
        ListRow("Saved", null, Icons.Rounded.FavoriteBorder, onSaved)
        ListRow("My sizes", "Ring 17 · Bracelet 17 cm", Icons.Rounded.Straighten, onSizeGuide)
        ListRow("Addresses", "Amir Temur 15, apt 8", Icons.Rounded.Home, {})
        ListRow("Payment methods", "Uzcard •• 4821", Icons.Rounded.CreditCard, {})
        ListRow("Notifications", null, Icons.Rounded.Notifications, onNotifications)
        ListRow("Language", session.language.label, Icons.Rounded.Language, { langOpen = true })
        ListRow("Help", null, Icons.AutoMirrored.Rounded.HelpOutline, {})
        Divider()
        ListRow("Switch to master mode", "Sell your work on Zargar", Icons.Rounded.Handyman, onSwitchRole)
        ListRow("Log out", null, Icons.AutoMirrored.Rounded.Logout, onLogout)
        Text("Zargar prototype 0.1", style = Zt.Caption, modifier = Modifier.padding(16.dp))
    }
    if (langOpen) LanguageDialog(container) { langOpen = false }
}

@Composable
fun LanguageDialog(container: AppContainer, onClose: () -> Unit) {
    val session by container.session.collectAsState()
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Language") },
        text = {
            Column {
                Text("The AI designer will reply in this language.", style = Zt.BodySmall)
                AppLanguage.entries.forEach { l ->
                    Row(Modifier.fillMaxWidth().clickable { container.updateSession { it.copy(language = l) }; onClose() }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(l == session.language, null)
                        Spacer(Modifier.width(8.dp)); Text(l.label, style = Zt.Body)
                    }
                }
            }
        },
        confirmButton = { TextAction("Close", onClose) },
    )
}
