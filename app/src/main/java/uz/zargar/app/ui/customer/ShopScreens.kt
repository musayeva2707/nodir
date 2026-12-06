package uz.zargar.app.ui.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import uz.zargar.app.AppContainer
import uz.zargar.app.CartLine
import uz.zargar.app.ai.ItemType
import uz.zargar.app.ai.Metal
import uz.zargar.app.data.Piece
import uz.zargar.app.data.PriceEstimator
import uz.zargar.app.data.SampleData
import uz.zargar.app.ui.components.*
import uz.zargar.app.ui.onboarding.FlowRowChips
import uz.zargar.app.ui.theme.Zc
import uz.zargar.app.ui.theme.Zs
import uz.zargar.app.ui.theme.Zt

// Customer shopping screens: design only, driven by SampleData.

private fun gridSpan() = GridItemSpan(2)

@Composable
fun HomeScreen(
    container: AppContainer,
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    onCart: () -> Unit,
    onCreate: () -> Unit,
    onCategory: (ItemType) -> Unit,
    onPiece: (String) -> Unit,
    onMaster: (String) -> Unit,
) {
    val session by container.session.collectAsState()
    val saved by container.savedPieces.collectAsState()
    val cart by container.cart.collectAsState()
    LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item(span = { gridSpan() }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Salom, ${session.name}", style = Zt.Title1)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, null, tint = Zc.TextSecondary, modifier = Modifier.size(14.dp))
                        Text(session.city, style = Zt.BodySmall)
                    }
                }
                IconButton(onNotifications) {
                    BadgedBox(badge = { Badge(containerColor = Zc.Error) { Text("2") } }) { Icon(Icons.Rounded.Notifications, "Notifications") }
                }
                IconButton(onCart) {
                    BadgedBox(badge = { if (cart.isNotEmpty()) Badge(containerColor = Zc.Primary) { Text("${cart.size}") } }) { Icon(Icons.Rounded.ShoppingBag, "Cart") }
                }
            }
        }
        item(span = { gridSpan() }) {
            Row(
                Modifier.fillMaxWidth().clip(Zs.Control).background(Zc.Surface).border(1.dp, Zc.Border, Zs.Control).clickable(onClick = onSearch).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = Zc.TextSecondary)
                Spacer(Modifier.width(10.dp))
                Text("Rings, earrings, masters…", style = Zt.Body.copy(color = Zc.TextSecondary))
            }
        }
        item(span = { gridSpan() }) { CreateBanner(onCreate) }
        item(span = { gridSpan() }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(ItemType.entries.toList()) { t ->
                    Column(Modifier.width(72.dp).clickable { onCategory(t) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        ArtFor(t, Metal.YELLOW_GOLD, 0, 0, t.label, Modifier.size(64.dp).clip(CircleShape))
                        Spacer(Modifier.height(4.dp))
                        Text(t.label, style = Zt.Caption, color = Zc.TextPrimary)
                    }
                }
            }
        }
        item(span = { gridSpan() }) { SectionHeader("Masters near you", action = "See all", onAction = onSearch) }
        item(span = { gridSpan() }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(SampleData.masters.filter { !it.paused }) { m ->
                    ZCard(Modifier.width(180.dp), onClick = { onMaster(m.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(m.initials, m.avatarColor, 36.dp)
                            Spacer(Modifier.width(8.dp))
                            if (m.verified) VerifiedBadge()
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(m.shop, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                        Text(m.district, style = Zt.BodySmall)
                        Spacer(Modifier.height(4.dp))
                        Rating(m.ratingAvg, m.ratingCount)
                    }
                }
            }
        }
        item(span = { gridSpan() }) { SectionHeader("New this week") }
        items(SampleData.pieces) { p ->
            PieceCard(p, p.id in saved, { container.toggleSaved(p.id) }, { onPiece(p.id) })
        }
    }
}

@Composable
private fun CreateBanner(onCreate: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(Zs.Card).background(Zc.Primary).clickable(onClick = onCreate).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Design your own", style = Zt.Title2, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text("Describe it or upload a photo. AI draws four concepts, a master makes it.", style = Zt.BodySmall, color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.clip(Zs.Pill).background(Zc.Gold).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Start designing", style = Zt.Button, color = Color.White)
            }
        }
        ArtFor(ItemType.RING, Metal.YELLOW_GOLD, 1, 0, "Ring design", Modifier.size(92.dp))
    }
}

@Composable
fun CategoryScreen(type: ItemType, container: AppContainer, onBack: () -> Unit, onPiece: (String) -> Unit) {
    val saved by container.savedPieces.collectAsState()
    var metal by remember { mutableStateOf<String?>(null) }
    var sort by remember { mutableStateOf("Popular") }
    val list = SampleData.pieces.filter { it.type == type && (metal == null || it.metal.label == metal) }.let { l ->
        when (sort) { "Price: low to high" -> l.sortedBy { it.salePrice ?: it.price }; "Newest" -> l.sortedByDescending { it.isNew }; else -> l }
    }
    Column(Modifier.fillMaxSize()) {
        ZTopBar(type.label + "s", onBack)
        LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item(span = { gridSpan() }) {
                Column {
                    FlowRowChips(listOf("Any metal") + Metal.entries.map { it.label }, metal ?: "Any metal") { metal = if (it == "Any metal") null else it }
                    Spacer(Modifier.height(8.dp))
                    FlowRowChips(listOf("Popular", "Newest", "Price: low to high"), sort) { sort = it }
                }
            }
            if (list.isEmpty()) item(span = { gridSpan() }) { EmptyState(Icons.Rounded.SearchOff, "Nothing matches. Try another metal.") }
            items(list) { p -> PieceCard(p, p.id in saved, { container.toggleSaved(p.id) }, { onPiece(p.id) }) }
        }
    }
}

@Composable
fun SearchScreen(container: AppContainer, onBack: () -> Unit, onPiece: (String) -> Unit, onMaster: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    val saved by container.savedPieces.collectAsState()
    val ql = q.trim().lowercase()
    val pieces = if (ql.isEmpty()) emptyList() else SampleData.pieces.filter { ql in it.title.lowercase() || ql in it.type.label.lowercase() || ql in it.metal.label.lowercase() }
    val masters = if (ql.isEmpty()) SampleData.masters.filter { !it.paused } else SampleData.masters.filter { ql in it.shop.lowercase() || ql in it.name.lowercase() || ql in it.city.lowercase() }
    Column(Modifier.fillMaxSize()) {
        ZTopBar("Search", onBack)
        ZTextField(q, { q = it }, "", Modifier.padding(horizontal = 16.dp), placeholder = "Try \"rose gold earrings\"")
        LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (ql.isEmpty()) item(span = { gridSpan() }) {
                Column {
                    Text("Popular searches", style = Zt.Caption)
                    Spacer(Modifier.height(8.dp))
                    FlowRowChips(listOf("engagement ring", "rose gold", "studs", "pendant", "silver"), null) { q = it }
                }
            }
            if (masters.isNotEmpty()) item(span = { gridSpan() }) { SectionHeader("Masters") }
            items(masters, span = { gridSpan() }) { m ->
                ZCard(Modifier.fillMaxWidth(), onClick = { onMaster(m.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(m.initials, m.avatarColor)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(m.shop, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold))
                            Text("${m.city}, ${m.district}", style = Zt.BodySmall)
                        }
                        Rating(m.ratingAvg, m.ratingCount)
                    }
                }
            }
            if (pieces.isNotEmpty()) item(span = { gridSpan() }) { SectionHeader("Pieces") }
            items(pieces) { p -> PieceCard(p, p.id in saved, { container.toggleSaved(p.id) }, { onPiece(p.id) }) }
            if (ql.isNotEmpty() && pieces.isEmpty() && masters.isEmpty()) item(span = { gridSpan() }) {
                EmptyState(Icons.Rounded.SearchOff, "No results for \"$q\".")
            }
        }
    }
}

@Composable
fun PieceDetailScreen(
    id: String,
    container: AppContainer,
    onBack: () -> Unit,
    onMaster: (String) -> Unit,
    onCart: () -> Unit,
    onSizeGuide: () -> Unit,
    onCustomize: (Piece) -> Unit,
) {
    val p = SampleData.piece(id)
    val m = SampleData.master(p.masterId)
    val saved by container.savedPieces.collectAsState()
    var size by remember { mutableStateOf(p.sizes.firstOrNull()) }
    var added by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        ZTopBar("", onBack) {
            IconButton({ container.toggleSaved(p.id) }) {
                Icon(if (p.id in saved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Save", tint = if (p.id in saved) Zc.Error else Zc.TextPrimary)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            PieceArt(p, Modifier.fillMaxWidth().aspectRatio(1f).padding(horizontal = 16.dp))
            Column(Modifier.padding(16.dp)) {
                Text(p.title, style = Zt.Title1)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(formatSom(p.salePrice ?: p.price), style = Zt.Price.copy(fontSize = Zt.Title2.fontSize))
                    if (p.salePrice != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(formatSom(p.price), style = Zt.BodySmall.copy(textDecoration = TextDecoration.LineThrough))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(if (p.soldOut) "Sold out. Ask the master to make one." else "Ships in ${p.daysToShip} days", style = Zt.BodySmall, color = if (p.soldOut) Zc.Warning else Zc.Success)
                if (p.sizes.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Size", style = Zt.Title3, modifier = Modifier.weight(1f))
                        TextAction("Size guide", onSizeGuide)
                    }
                    FlowRowChips(p.sizes, size) { size = it }
                }
                Spacer(Modifier.height(16.dp))
                ZCard(Modifier.fillMaxWidth()) {
                    KeyValue("Metal", "${p.metal.label} ${p.fineness}")
                    KeyValue("Weight", "${p.weightG} g")
                    KeyValue("Stones", p.stones)
                    KeyValue("Purity mark", "Yes, state assay")
                }
                if (p.description.isNotBlank()) { Spacer(Modifier.height(12.dp)); Text(p.description, style = Zt.Body) }
                Spacer(Modifier.height(16.dp))
                ZCard(Modifier.fillMaxWidth(), onClick = { onMaster(m.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(m.initials, m.avatarColor)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(m.shop, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold))
                                Spacer(Modifier.width(4.dp)); if (m.verified) VerifiedBadge()
                            }
                            Rating(m.ratingAvg, m.ratingCount)
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = Zc.TextSecondary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Banner("Want it different? Change the metal, stones or shape with AI.", action = "Customize", onAction = { onCustomize(p) })
            }
        }
        Row(Modifier.fillMaxWidth().background(Zc.Surface).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton("Customize", { onCustomize(p) }, Modifier.weight(1f), icon = Icons.Rounded.AutoAwesome)
            if (added) PrimaryButton("Go to cart", onCart, Modifier.weight(1f))
            else PrimaryButton("Add to cart", { container.addToCart(CartLine(p.id, size ?: "One size")); added = true }, Modifier.weight(1f), enabled = !p.soldOut)
        }
    }
}

@Composable
fun MasterProfileScreen(id: String, container: AppContainer, onBack: () -> Unit, onPiece: (String) -> Unit, onChat: () -> Unit, onCreate: () -> Unit) {
    val m = SampleData.master(id)
    val saved by container.savedPieces.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    val pieces = SampleData.pieces.filter { it.masterId == id }
    Column(Modifier.fillMaxSize()) {
        ZTopBar(m.shop, onBack)
        LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(span = { gridSpan() }) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(m.initials, m.avatarColor, 64.dp)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(m.name, style = Zt.Title2); Spacer(Modifier.width(6.dp)); if (m.verified) VerifiedBadge()
                            }
                            Text("${m.city}, ${m.district} · ${m.yearsExperience} years", style = Zt.BodySmall)
                            Rating(m.ratingAvg, m.ratingCount)
                        }
                    }
                    if (m.paused) { Spacer(Modifier.height(12.dp)); Banner("Not taking custom orders right now.", BannerKind.WARNING) }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Stat("${m.completedOrders}", "orders", Modifier.weight(1f))
                        Stat("${(m.onTimeRate * 100).toInt()}%", "on time", Modifier.weight(1f))
                        Stat("~${m.replyHours} h", "replies", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(m.bio, style = Zt.Body)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SecondaryButton("Message", onChat, Modifier.weight(1f), icon = Icons.AutoMirrored.Rounded.Chat)
                        PrimaryButton("Custom order", onCreate, Modifier.weight(1f), enabled = !m.paused)
                    }
                    Spacer(Modifier.height(12.dp))
                    TabRow(tab, containerColor = Zc.Background, contentColor = Zc.Primary) {
                        listOf("Shop", "Reviews", "Prices").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t, style = Zt.Button) }) }
                    }
                }
            }
            when (tab) {
                0 -> if (pieces.isEmpty()) item(span = { gridSpan() }) { EmptyState(Icons.Rounded.Storefront, "No ready pieces. Order a custom one.") }
                     else items(pieces) { p -> PieceCard(p, p.id in saved, { container.toggleSaved(p.id) }, { onPiece(p.id) }) }
                1 -> items(sampleReviews, span = { gridSpan() }) { (who, stars, text) ->
                    ZCard(Modifier.fillMaxWidth()) {
                        Row { Text(who, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f)); repeat(stars) { Icon(Icons.Rounded.Star, null, tint = Zc.Gold, modifier = Modifier.size(14.dp)) } }
                        Spacer(Modifier.height(4.dp)); Text(text, style = Zt.Body)
                    }
                }
                else -> item(span = { gridSpan() }) {
                    ZCard(Modifier.fillMaxWidth()) {
                        Text("Starting prices", style = Zt.Title3)
                        Spacer(Modifier.height(6.dp))
                        m.prices.baseLabour.forEach { (t, v) -> if (t in m.itemTypes) KeyValue("${t.label}, labour", "from ${formatSom(v)}") }
                        m.prices.metalPerGram.forEach { (mt, v) -> if (mt in m.metals) KeyValue("${mt.label}, per gram", formatSom(v)) }
                        KeyValue("Minimum order", formatSom(m.prices.minOrder))
                        KeyValue("Rush", "+${m.prices.rushPct}%")
                    }
                }
            }
        }
    }
}

private val sampleReviews = listOf(
    Triple("Kamola", 5, "Exactly like the design. She sent photos at every step."),
    Triple("Jasur", 5, "Ready two days early. The stone sits perfectly."),
    Triple("Nilufar", 4, "Beautiful work. Delivery took one extra day."),
)

@Composable
fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(Zs.Control).background(Zc.SurfaceAlt).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = Zt.Price)
        Text(label, style = Zt.Caption)
    }
}

@Composable
fun CartScreen(container: AppContainer, onBack: () -> Unit, onCheckout: () -> Unit, onPiece: (String) -> Unit) {
    val cart by container.cart.collectAsState()
    val total = cart.sumOf { SampleData.piece(it.pieceId).let { p -> p.salePrice ?: p.price } }
    Column(Modifier.fillMaxSize()) {
        ZTopBar("Cart", onBack)
        if (cart.isEmpty()) { EmptyState(Icons.Rounded.ShoppingBag, "Your cart is empty.", "Browse pieces", onBack); return@Column }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexedCompat(cart) { i, line ->
                val p = SampleData.piece(line.pieceId)
                ZCard(Modifier.fillMaxWidth(), onClick = { onPiece(p.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PieceArt(p, Modifier.size(72.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.title, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold))
                            Text("Size ${line.size} · ${SampleData.master(p.masterId).shop}", style = Zt.BodySmall)
                            Text(formatSom(p.salePrice ?: p.price), style = Zt.Price)
                        }
                        IconButton({ container.removeFromCart(i) }) { Icon(Icons.Rounded.DeleteOutline, "Remove", tint = Zc.TextSecondary) }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(Zc.Surface).padding(16.dp)) {
            KeyValue("Total", formatSom(total))
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Checkout", onCheckout, Modifier.fillMaxWidth())
        }
    }
}

private fun <T> androidx.compose.foundation.lazy.LazyListScope.itemsIndexedCompat(list: List<T>, content: @Composable (Int, T) -> Unit) {
    items(list.size) { i -> content(i, list[i]) }
}

@Composable
fun CheckoutScreen(container: AppContainer, onBack: () -> Unit, onPlaced: () -> Unit) {
    val cart by container.cart.collectAsState()
    val session by container.session.collectAsState()
    val subtotal = cart.sumOf { SampleData.piece(it.pieceId).let { p -> p.salePrice ?: p.price } }
    var delivery by remember { mutableStateOf("Courier") }
    var pay by remember { mutableStateOf("Click") }
    var placing by remember { mutableStateOf(false) }
    val fee = if (delivery == "Courier") 30_000L else 0L
    LaunchedEffect(placing) { if (placing) { kotlinx.coroutines.delay(1200); cart.indices.reversed().forEach { container.removeFromCart(it) }; onPlaced() } }
    Column(Modifier.fillMaxSize()) {
        ZTopBar("Checkout", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Delivery", style = Zt.Title3)
            FlowRowChips(listOf("Courier", "Pickup at the workshop"), delivery) { delivery = it }
            if (delivery == "Courier") ZCard(Modifier.fillMaxWidth()) {
                Text("${session.city}, Amir Temur 15, apt 8", style = Zt.Body)
                Text("Tomorrow, 10:00–14:00", style = Zt.BodySmall)
            }
            Text("Payment", style = Zt.Title3)
            FlowRowChips(listOf("Click", "Payme", "Uzcard", "Humo", "Cash on delivery"), pay) { pay = it }
            Banner("Prototype: no payment is taken.", BannerKind.INFO)
            ZCard(Modifier.fillMaxWidth()) {
                KeyValue("Items", formatSom(subtotal))
                KeyValue("Delivery", if (fee == 0L) "Free" else formatSom(fee))
                Divider()
                KeyValue("Total", formatSom(subtotal + fee))
            }
        }
        Box(Modifier.background(Zc.Surface).padding(16.dp)) {
            PrimaryButton("Pay ${formatSom(subtotal + fee)}", { placing = true }, Modifier.fillMaxWidth(), loading = placing, enabled = cart.isNotEmpty())
        }
    }
}

@Composable
fun SavedScreen(container: AppContainer, onBack: () -> Unit, onPiece: (String) -> Unit) {
    val saved by container.savedPieces.collectAsState()
    val list = SampleData.pieces.filter { it.id in saved }
    Column(Modifier.fillMaxSize()) {
        ZTopBar("Saved", onBack)
        if (list.isEmpty()) EmptyState(Icons.Rounded.FavoriteBorder, "Tap the heart on a piece to save it.")
        else LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items(list) { p -> PieceCard(p, true, { container.toggleSaved(p.id) }, { onPiece(p.id) }) }
        }
    }
}

@Composable
fun SizeGuideScreen(onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    val rings = listOf("15" to "47.1", "15.5" to "48.7", "16" to "50.3", "16.5" to "51.8", "17" to "53.4", "17.5" to "55.0", "18" to "56.5", "18.5" to "58.1", "19" to "59.7", "20" to "62.8")
    Column(Modifier.fillMaxSize()) {
        ZTopBar("Size guide", onBack)
        TabRow(tab, containerColor = Zc.Background, contentColor = Zc.Primary) {
            listOf("Ring", "Bracelet", "Chain").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t, style = Zt.Button) }) }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (tab) {
                0 -> {
                    Text("Measure the inside diameter of a ring that fits, in mm. That's your size.", style = Zt.Body)
                    ZCard(Modifier.fillMaxWidth()) {
                        Row { Text("Size", style = Zt.Caption, modifier = Modifier.weight(1f)); Text("Circumference, mm", style = Zt.Caption) }
                        rings.forEach { (s, c) -> KeyValue(s, c) }
                    }
                }
                1 -> { Text("Wrap a strip of paper around your wrist, add 1–2 cm.", style = Zt.Body); ZCard(Modifier.fillMaxWidth()) { listOf("15 cm" to "Small", "16 cm" to "Small–medium", "17 cm" to "Medium", "18 cm" to "Large", "19 cm" to "Extra large").forEach { KeyValue(it.first, it.second) } } }
                else -> { Text("Where the chain sits on the body.", style = Zt.Body); ZCard(Modifier.fillMaxWidth()) { listOf("40 cm" to "Close to the neck", "45 cm" to "Collarbone", "50 cm" to "Just below the collarbone", "55 cm" to "Above the chest", "60 cm" to "Over clothing").forEach { KeyValue(it.first, it.second) } } }
            }
            Banner("Not sure? Visit the master for a free fitting.", BannerKind.INFO)
        }
    }
}
