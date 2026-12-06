package uz.zargar.app.ui.master

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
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
import uz.zargar.app.ai.ItemType
import uz.zargar.app.ai.Metal
import uz.zargar.app.data.SampleData
import uz.zargar.app.ui.components.*
import uz.zargar.app.ui.customer.OrderCard
import uz.zargar.app.ui.customer.Stat
import uz.zargar.app.ui.customer.Timeline
import uz.zargar.app.ui.onboarding.FlowRowChips
import uz.zargar.app.ui.theme.Zc
import uz.zargar.app.ui.theme.Zs
import uz.zargar.app.ui.theme.Zt

// Master side: design only. "Dilnoza's Workshop" (m1) is the signed-in master.
private val me get() = SampleData.master("m1")

// ------------------------------------------------------------------ M-01 Orders

@Composable
fun MasterOrdersScreen(onOrder: (String) -> Unit) {
    val tabs = listOf("Needs action", "In progress", "Ready to ship", "Completed")
    var tab by remember { mutableIntStateOf(0) }
    val list = SampleData.masterOrders.filter { it.tab == tabs[tab] }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Orders", style = Zt.Title1)
                Text("${me.activeCustomOrders} of ${me.capacityMax} custom slots in use", style = Zt.BodySmall)
            }
            Avatar(me.initials, me.avatarColor, 40.dp)
        }
        ScrollableTabRow(tab, containerColor = Zc.Background, contentColor = Zc.Primary, edgePadding = 16.dp) {
            tabs.forEachIndexed { i, t ->
                val n = SampleData.masterOrders.count { it.tab == t }
                Tab(tab == i, { tab = i }, text = { Text(if (n > 0) "$t ($n)" else t, style = Zt.Button) })
            }
        }
        if (list.isEmpty()) EmptyState(Icons.Rounded.Inventory2, "Nothing here.")
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (list.any { it.late }) item { Banner("1 order is past its ship date. Customers see this.", BannerKind.WARNING) }
            items(list) { o -> OrderCard(o, showCustomer = true) { onOrder(o.id) } }
        }
    }
}

// ------------------------------------------------------------------ M-02 Order detail with checklist

@Composable
fun MasterOrderDetailScreen(id: String, onBack: () -> Unit, onChat: () -> Unit) {
    val o = SampleData.order(id)
    var steps by remember { mutableStateOf(o.steps) }
    var pending by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize()) {
        ZTopBar("Order ${o.number}", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtFor(o.type, o.metal, o.variant, o.stoneColorIdx, o.title, Modifier.size(88.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(o.title, style = Zt.Title2)
                    Text("For ${o.customerName} · due ${o.readyDate}", style = Zt.BodySmall)
                    Spacer(Modifier.height(4.dp)); StatusChip(o.status, o.statusKind)
                }
            }
            ZCard(Modifier.fillMaxWidth()) {
                KeyValue("Metal", "${o.metal.label} 585")
                KeyValue("Total", formatSom(o.total))
                KeyValue("Deposit received", formatSom(o.paid))
                KeyValue("Your payout", formatSom((o.total * 0.9).toLong()))
                Text("Zargar fee 10%. Paid out 3 days after delivery.", style = Zt.Caption)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Checklist", style = Zt.Title3, modifier = Modifier.weight(1f))
                Text("${steps.count { it.done }}/${steps.size}", style = Zt.BodySmall)
            }
            Text("Tap a step to mark it done. Steps marked \"photo needed\" ask for a photo the customer will see.", style = Zt.Caption)
            Timeline(steps) { i -> if (steps[i].done) steps = steps.toMutableList().also { it[i] = it[i].copy(done = false, date = "") } else pending = i }
        }
        Row(Modifier.fillMaxWidth().background(Zc.Surface).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton("Message", onChat, Modifier.weight(1f), icon = Icons.AutoMirrored.Rounded.Chat)
            val next = steps.indexOfFirst { !it.done && !it.automatic }
            PrimaryButton(if (next >= 0) "Mark next step" else "All done", { if (next >= 0) pending = next }, Modifier.weight(1f), enabled = next >= 0)
        }
    }
    pending?.let { i ->
        val s = steps[i]
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(s.title) },
            text = { Text(if (s.photoRequired) "Add a photo so the customer can see the progress. (Prototype: a placeholder photo is attached.)" else "Mark this step as done?") },
            confirmButton = {
                TextAction(if (s.photoRequired) "Attach photo and mark done" else "Mark done", {
                    steps = steps.toMutableList().also { it[i] = it[i].copy(done = true, date = "Today", photos = if (s.photoRequired) 1 else it[i].photos) }
                    pending = null
                })
            },
            dismissButton = { TextAction("Cancel", { pending = null }) },
        )
    }
}

// ------------------------------------------------------------------ M-03 Requests

@Composable
fun RequestsScreen(onBack: (() -> Unit)? = null) {
    var replied by remember { mutableStateOf(mapOf<String, String>()) }
    var quoting by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        Text("Quote requests", style = Zt.Title1, modifier = Modifier.padding(16.dp))
        LazyColumn(contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Banner("Reply within 24 hours. Fast replies get the \"Replies fast\" badge.", BannerKind.INFO) }
            items(SampleData.quoteRequests) { q ->
                ZCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ArtFor(q.type, q.metal, q.variant, 0, q.summary, Modifier.size(72.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(q.customer, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                                if (q.openToAll) Tag("Open to all") else Tag(q.replyWithin, Color(0xFFFFF1DC), Zc.Warning)
                            }
                            Text(q.summary, style = Zt.BodySmall)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    KeyValue("Budget", q.budget)
                    KeyValue("Needed", q.neededBy)
                    KeyValue("Your price table says", q.estimate, valueColor = Zc.GoldText)
                    Spacer(Modifier.height(8.dp))
                    val r = replied[q.id]
                    if (r != null) Banner(r, BannerKind.SUCCESS)
                    else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryButton("Decline", { replied = replied + (q.id to "Declined") }, Modifier.weight(1f))
                        PrimaryButton("Send quote", { quoting = q.id }, Modifier.weight(1f))
                    }
                }
            }
        }
    }
    quoting?.let { id ->
        val q = SampleData.quoteRequests.first { it.id == id }
        var price by remember(id) { mutableStateOf(q.estimate.substringAfter("– ").substringBefore(" so'm").filter(Char::isDigit)) }
        var days by remember(id) { mutableStateOf("14") }
        AlertDialog(
            onDismissRequest = { quoting = null },
            title = { Text("Quote for ${q.customer}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZTextField(price, { price = it.filter(Char::isDigit) }, "Price, so'm", keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                    ZTextField(days, { days = it.filter(Char::isDigit) }, "Ready in, days", keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                    Text("50% deposit when the customer accepts.", style = Zt.Caption)
                }
            },
            confirmButton = { TextAction("Send", { replied = replied + (id to "Quote sent: ${formatSom(price.toLongOrNull() ?: 0)}, $days days"); quoting = null }) },
            dismissButton = { TextAction("Cancel", { quoting = null }) },
        )
    }
}

// ------------------------------------------------------------------ M-04 Shop / M-05 Add piece

@Composable
fun MasterShopScreen(onAdd: () -> Unit) {
    val mine = SampleData.pieces.filter { it.masterId == "m1" || it.masterId == "m3" }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("My shop", style = Zt.Title1, modifier = Modifier.weight(1f))
            PrimaryButton("Add", onAdd, icon = Icons.Rounded.Add)
        }
        LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items(mine) { p ->
                Column {
                    PieceArt(p, Modifier.fillMaxWidth().aspectRatio(1f))
                    Spacer(Modifier.height(6.dp))
                    Text(p.title, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                    Text(formatSom(p.salePrice ?: p.price), style = Zt.Price.copy(fontSize = Zt.Body.fontSize))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (p.soldOut) "Sold out" else "In stock: 1", style = Zt.Caption, modifier = Modifier.weight(1f))
                        Text("${(p.price % 97).toInt()} views", style = Zt.Caption)
                    }
                }
            }
        }
    }
}

@Composable
fun AddPieceScreen(onBack: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ItemType.RING.label) }
    var metal by remember { mutableStateOf(Metal.YELLOW_GOLD.label) }
    var weight by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var stones by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        ZTopBar("Add a piece", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(4) { i ->
                    Box(Modifier.size(76.dp).clip(Zs.Control).background(Zc.SurfaceAlt).border(1.dp, Zc.Border, Zs.Control).clickable {}, contentAlignment = Alignment.Center) {
                        Icon(if (i == 0) Icons.Rounded.AddAPhoto else Icons.Rounded.Add, "Add photo", tint = Zc.TextSecondary)
                    }
                }
            }
            Text("At least 3 photos on a plain background. The first one is the cover.", style = Zt.Caption)
            ZTextField(title, { title = it }, "Title", placeholder = "Halo ring")
            Text("Type", style = Zt.Caption, color = Zc.TextPrimary)
            FlowRowChips(ItemType.entries.map { it.label }, type) { type = it }
            Text("Metal", style = Zt.Caption, color = Zc.TextPrimary)
            FlowRowChips(Metal.entries.map { it.label }, metal) { metal = it }
            ZTextField(weight, { weight = it }, "Weight, g", keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
            ZTextField(stones, { stones = it }, "Stones", placeholder = "Cubic zirconia 3 mm × 12")
            ZTextField(price, { price = it.filter(Char::isDigit) }, "Price, so'm", keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                helper = "Zargar fee 10%. You receive ${formatSom(((price.toLongOrNull() ?: 0) * 0.9).toLong())}.")
        }
        Box(Modifier.background(Zc.Surface).padding(16.dp)) { PrimaryButton("Publish", onBack, Modifier.fillMaxWidth(), enabled = title.isNotBlank() && price.isNotBlank()) }
    }
}

// ------------------------------------------------------------------ M-06 Prices

@Composable
fun PricesScreen(onBack: () -> Unit) {
    val t = me.prices
    Column(Modifier.fillMaxSize()) {
        ZTopBar("My prices", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Customers see an instant estimate built from this table. You confirm the final price in your quote.", style = Zt.BodySmall)
            PriceCard("Metal, per gram", t.metalPerGram.map { it.key.label to formatSom(it.value) })
            PriceCard("Labour, by item", t.baseLabour.map { it.key.label to formatSom(it.value) })
            PriceCard("Complexity", t.complexity.map { it.key.key.replaceFirstChar(Char::uppercase) to "× ${it.value}" })
            PriceCard("Stone setting, per stone", listOf("Under 2 mm", "2–5 mm", "Over 5 mm").zip(t.stoneSetting.map { formatSom(it) }))
            PriceCard("Other", listOf("Engraving" to formatSom(t.engraving), "Rush" to "+${t.rushPct}%", "Minimum order" to formatSom(t.minOrder)))
        }
    }
}

@Composable
private fun PriceCard(title: String, rows: List<Pair<String, String>>) {
    ZCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = Zt.Title3, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.Edit, "Edit", tint = Zc.Primary, modifier = Modifier.size(18.dp))
        }
        rows.forEach { (k, v) -> KeyValue(k, v) }
    }
}

// ------------------------------------------------------------------ M-07 Earnings

@Composable
fun EarningsScreen() {
    val bars = listOf(4.2f, 6.8f, 5.1f, 9.4f, 7.7f, 12.3f)
    val months = listOf("Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Earnings", style = Zt.Title1)
        ZCard(Modifier.fillMaxWidth(), color = Zc.Primary) {
            Text("Available to withdraw", style = Zt.BodySmall, color = Color.White.copy(alpha = 0.8f))
            Text(formatSom(8_640_000), style = Zt.Title1, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Text("+ ${formatSom(4_410_000)} on hold until delivery", style = Zt.BodySmall, color = Color.White.copy(alpha = 0.8f))
        }
        PrimaryButton("Withdraw to Uzcard •• 7710", {}, Modifier.fillMaxWidth())
        Text("Last 6 months, million so'm", style = Zt.Title3)
        ZCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().height(160.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                bars.forEachIndexed { i, v ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(v.toString(), style = Zt.Caption)
                        Box(Modifier.width(26.dp).height((v / 12.3f * 110).dp).clip(Zs.Control).background(if (i == bars.lastIndex) Zc.Gold else Zc.PrimarySoft))
                        Text(months[i], style = Zt.Caption)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat("23", "orders", Modifier.weight(1f)); Stat("4.9", "rating", Modifier.weight(1f)); Stat("97%", "on time", Modifier.weight(1f))
        }
        Text("Recent payouts", style = Zt.Title3)
        listOf("3 Dec" to 2_115_000L, "28 Nov" to 4_410_000L, "21 Nov" to 1_890_000L).forEach { (d, a) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { Text(d, style = Zt.Body, modifier = Modifier.weight(1f)); Text(formatSom(a), style = Zt.Price) }
            Divider()
        }
    }
}

// ------------------------------------------------------------------ M-09 Profile

@Composable
fun MasterProfileSettingsScreen(onPrices: () -> Unit, onShop: () -> Unit, onSwitchRole: () -> Unit, onLogout: () -> Unit) {
    var paused by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(me.initials, me.avatarColor, 64.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) { Text(me.shop, style = Zt.Title2); Spacer(Modifier.width(6.dp)); VerifiedBadge() }
                Text("${me.city}, ${me.district}", style = Zt.BodySmall)
                Rating(me.ratingAvg, me.ratingCount)
            }
        }
        if (me.pro) Banner("Zargar Pro: promoted in matching, lower fees.", BannerKind.SUCCESS, Modifier.padding(horizontal = 16.dp))
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Take custom orders", style = Zt.Body)
                Text(if (paused) "Paused. You won't get new requests." else "${me.capacityMax - me.activeCustomOrders} free slots", style = Zt.BodySmall)
            }
            Switch(!paused, { paused = !it }, colors = SwitchDefaults.colors(checkedTrackColor = Zc.Primary))
        }
        Divider()
        ListRow("My prices", "Used for instant estimates", Icons.Rounded.Payments, onPrices)
        ListRow("My shop", null, Icons.Rounded.Storefront, onShop)
        ListRow("What I make", "All types · gold, silver · all stones", Icons.Rounded.Diamond, {})
        ListRow("Capacity and lead times", "${me.capacityMax} custom orders at a time", Icons.Rounded.Schedule, {})
        ListRow("Delivery and pickup", me.deliversTo.joinToString(), Icons.Rounded.LocalShipping, {})
        ListRow("Verification", "Passport and workshop checked", Icons.Rounded.Verified, {})
        ListRow("Payout card", "Uzcard •• 7710", Icons.Rounded.CreditCard, {})
        Divider()
        ListRow("Switch to customer mode", null, Icons.Rounded.ShoppingBag, onSwitchRole)
        ListRow("Log out", null, Icons.AutoMirrored.Rounded.Logout, onLogout)
    }
}
