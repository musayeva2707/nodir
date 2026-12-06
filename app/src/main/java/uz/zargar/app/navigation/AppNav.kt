package uz.zargar.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import uz.zargar.app.AppContainer
import uz.zargar.app.Role
import uz.zargar.app.ai.ItemType
import uz.zargar.app.ui.customer.*
import uz.zargar.app.ui.master.*
import uz.zargar.app.ui.onboarding.*
import uz.zargar.app.ui.studio.*
import uz.zargar.app.ui.theme.Zc
import uz.zargar.app.ui.theme.Zt

object Routes {
    const val SPLASH = "splash"; const val LANGUAGE = "language"; const val INTRO = "intro"; const val ROLE = "role"
    const val PHONE = "phone"; const val OTP = "otp"; const val NAME = "name"

    // Customer tabs
    const val HOME = "home"; const val ORDERS = "orders"; const val FRIENDS = "friends"; const val PROFILE = "profile"
    // Customer stack
    const val CATEGORY = "category/{type}"; const val SEARCH = "search"; const val PIECE = "piece/{id}"; const val MASTER = "master/{id}"
    const val CART = "cart"; const val CHECKOUT = "checkout"; const val ORDER = "order/{id}"; const val CHAT = "chat/{id}"
    const val SAVED = "saved"; const val MY_DESIGNS = "my_designs"; const val NOTIFICATIONS = "notifications"; const val SIZE_GUIDE = "size_guide"
    const val REVIEW = "review/{id}"; const val ADD_FRIENDS = "add_friends"; const val FRIEND = "friend/{id}"; const val PRIVACY = "privacy"
    const val GIFT = "gift?friend={friend}"

    // AI studio (the working part)
    const val STUDIO = "studio"; const val STUDIO_UPLOAD = "studio_upload"; const val STUDIO_BASICS = "studio_basics"
    const val STUDIO_GENERATING = "studio_generating"; const val STUDIO_RESULTS = "studio_results"; const val STUDIO_EDIT = "studio_edit"
    const val STUDIO_CHAT = "studio_chat"; const val STUDIO_CARD = "studio_card"; const val STUDIO_MASTERS = "studio_masters"; const val STUDIO_QUOTES = "studio_quotes"

    // Master
    const val M_ORDERS = "m_orders"; const val M_REQUESTS = "m_requests"; const val M_SHOP = "m_shop"; const val M_EARNINGS = "m_earnings"
    const val M_PROFILE = "m_profile"; const val M_ORDER = "m_order/{id}"; const val M_ADD = "m_add"; const val M_PRICES = "m_prices"

    fun with(route: String, arg: String) = route.substringBefore('{') + arg
}

private data class NavTab(val route: String, val label: String, val icon: ImageVector, val accent: Boolean = false)

private val customerTabs = listOf(
    NavTab(Routes.HOME, "Home", Icons.Rounded.Home),
    NavTab(Routes.STUDIO, "Create", Icons.Rounded.AutoAwesome, accent = true),
    NavTab(Routes.ORDERS, "Orders", Icons.Rounded.Inventory2),
    NavTab(Routes.FRIENDS, "Friends", Icons.Rounded.People),
    NavTab(Routes.PROFILE, "Profile", Icons.Rounded.Person),
)
private val masterTabs = listOf(
    NavTab(Routes.M_ORDERS, "Orders", Icons.Rounded.Inventory2),
    NavTab(Routes.M_REQUESTS, "Requests", Icons.Rounded.RequestQuote),
    NavTab(Routes.M_SHOP, "Shop", Icons.Rounded.Storefront),
    NavTab(Routes.M_EARNINGS, "Earnings", Icons.Rounded.Payments),
    NavTab(Routes.M_PROFILE, "Profile", Icons.Rounded.Person),
)

@Composable
fun ZargarApp(container: AppContainer, studio: StudioViewModel) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val session by container.session.collectAsState()
    val tabs = if (session.role == Role.MASTER) masterTabs else customerTabs
    val showBar = tabs.any { it.route == route }

    Scaffold(
        containerColor = Zc.Background,
        bottomBar = { if (showBar) BottomBar(tabs, route) { nav.goTab(it) } },
    ) { pad ->
        NavHost(nav, startDestination = Routes.SPLASH, modifier = Modifier.padding(pad).consumeWindowInsets(pad)) {
            onboarding(nav, container)
            customer(nav, container, studio)
            studio(nav, container, studio)
            master(nav, container)
        }
    }
}

/** Switches bottom tabs, keeping each tab's own back stack. The role's first tab is the root. */
private fun NavHostController.goTab(route: String) = navigate(route) {
    val root = if (masterTabs.any { it.route == route }) Routes.M_ORDERS else Routes.HOME
    popUpTo(root) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Clears the back stack and lands on a role's first tab. */
private fun NavHostController.goHome(role: Role) = navigate(if (role == Role.MASTER) Routes.M_ORDERS else Routes.HOME) {
    popUpTo(0) { inclusive = true }
}

@Composable
private fun BottomBar(tabs: List<NavTab>, current: String?, onPick: (String) -> Unit) {
    NavigationBar(containerColor = Zc.Surface, tonalElevation = 0.dp) {
        tabs.forEach { t ->
            val selected = current == t.route
            NavigationBarItem(
                selected = selected,
                onClick = { onPick(t.route) },
                icon = {
                    if (t.accent) {
                        Box(Modifier.size(48.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(Zc.Gold), contentAlignment = Alignment.Center) {
                            Icon(t.icon, t.label, tint = Color.White)
                        }
                    } else Icon(t.icon, t.label)
                },
                label = { Text(t.label, style = Zt.Caption) },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = if (t.accent) Color.White else Zc.Primary,
                    selectedTextColor = Zc.Primary,
                    indicatorColor = if (t.accent) Color.Transparent else Zc.PrimarySoft,
                    unselectedIconColor = if (t.accent) Color.White else Zc.TextSecondary,
                    unselectedTextColor = Zc.TextSecondary,
                ),
            )
        }
    }
}

// ------------------------------------------------------------------ onboarding

private fun androidx.navigation.NavGraphBuilder.onboarding(nav: NavHostController, c: AppContainer) {
    composable(Routes.SPLASH) { SplashScreen { nav.navigate(Routes.LANGUAGE) { popUpTo(Routes.SPLASH) { inclusive = true } } } }
    composable(Routes.LANGUAGE) {
        val s by c.session.collectAsState()
        LanguageScreen(s.language, { l -> c.updateSession { it.copy(language = l) } }) { nav.navigate(Routes.INTRO) }
    }
    composable(Routes.INTRO) { IntroScreen { nav.navigate(Routes.ROLE) } }
    composable(Routes.ROLE) { RoleScreen { role -> c.updateSession { it.copy(role = role) }; nav.navigate(Routes.PHONE) } }
    composable(Routes.PHONE) { PhoneScreen({ nav.popBackStack() }) { phone -> c.updateSession { it.copy(phone = phone) }; nav.navigate(Routes.OTP) } }
    composable(Routes.OTP) {
        val s by c.session.collectAsState()
        OtpScreen(s.phone, { nav.popBackStack() }) { nav.navigate(Routes.NAME) }
    }
    composable(Routes.NAME) {
        NameScreen { name, city ->
            c.updateSession { it.copy(name = name, city = city) }
            nav.goHome(c.session.value.role)
        }
    }
}

// ------------------------------------------------------------------ customer (design only, except My designs)

private fun androidx.navigation.NavGraphBuilder.customer(nav: NavHostController, c: AppContainer, vm: StudioViewModel) {
    val openPiece: (String) -> Unit = { nav.navigate(Routes.with(Routes.PIECE, it)) }
    val openMaster: (String) -> Unit = { nav.navigate(Routes.with(Routes.MASTER, it)) }
    val newDesign: () -> Unit = { vm.reset(); nav.goTab(Routes.STUDIO) }
    val openDesign: (uz.zargar.app.ai.WorkingDesign) -> Unit = { vm.open(it); nav.navigate(Routes.STUDIO_CARD) }

    composable(Routes.HOME) {
        HomeScreen(c, { nav.navigate(Routes.SEARCH) }, { nav.navigate(Routes.NOTIFICATIONS) }, { nav.navigate(Routes.CART) }, newDesign,
            { nav.navigate(Routes.with(Routes.CATEGORY, it.name)) }, openPiece, openMaster)
    }
    composable(Routes.CATEGORY) { e ->
        CategoryScreen(ItemType.valueOf(e.arguments?.getString("type") ?: "RING"), c, { nav.popBackStack() }, openPiece)
    }
    composable(Routes.SEARCH) { SearchScreen(c, { nav.popBackStack() }, openPiece, openMaster) }
    composable(Routes.PIECE) { e ->
        PieceDetailScreen(e.arguments?.getString("id") ?: "p1", c, { nav.popBackStack() }, openMaster, { nav.navigate(Routes.CART) }, { nav.navigate(Routes.SIZE_GUIDE) }) { p ->
            // "Customize this": start the AI studio from the piece's type and metal.
            vm.reset()
            vm.updateBrief { it.copy(itemType = p.type, metal = p.metal, note = "Based on \"${p.title}\": ${p.description.ifBlank { p.stones }}") }
            nav.navigate(Routes.STUDIO_BASICS)
        }
    }
    composable(Routes.MASTER) { e ->
        val id = e.arguments?.getString("id") ?: "m1"
        MasterProfileScreen(id, c, { nav.popBackStack() }, openPiece, { nav.navigate(Routes.with(Routes.CHAT, id)) }, newDesign)
    }
    composable(Routes.CART) { CartScreen(c, { nav.popBackStack() }, { nav.navigate(Routes.CHECKOUT) }, openPiece) }
    composable(Routes.CHECKOUT) { CheckoutScreen(c, { nav.popBackStack() }) { nav.navigate(Routes.ORDERS) { popUpTo(Routes.HOME) } } }
    composable(Routes.ORDERS) { OrdersScreen { nav.navigate(Routes.with(Routes.ORDER, it)) } }
    composable(Routes.ORDER) { e ->
        OrderDetailScreen(e.arguments?.getString("id") ?: "o1", { nav.popBackStack() }, { nav.navigate(Routes.with(Routes.CHAT, it)) }, { nav.navigate(Routes.with(Routes.REVIEW, it)) })
    }
    composable(Routes.CHAT) { e -> MasterChatScreen(e.arguments?.getString("id") ?: "m1") { nav.popBackStack() } }
    composable(Routes.REVIEW) { e -> ReviewScreen(e.arguments?.getString("id") ?: "o3", { nav.popBackStack() }) { nav.popBackStack() } }
    composable(Routes.SAVED) { SavedScreen(c, { nav.popBackStack() }, openPiece) }
    composable(Routes.MY_DESIGNS) { MyDesignsScreen(c, { nav.popBackStack() }, openDesign, newDesign) }
    composable(Routes.NOTIFICATIONS) { NotificationsScreen { nav.popBackStack() } }
    composable(Routes.SIZE_GUIDE) { SizeGuideScreen { nav.popBackStack() } }
    composable(Routes.FRIENDS) { FriendsScreen({ nav.navigate(Routes.with(Routes.FRIEND, it)) }, { nav.navigate(Routes.ADD_FRIENDS) }, { nav.navigate(Routes.PRIVACY) }) }
    composable(Routes.ADD_FRIENDS) { AddFriendsScreen { nav.popBackStack() } }
    composable(Routes.PRIVACY) { PrivacyScreen { nav.popBackStack() } }
    composable(Routes.FRIEND) { e -> FriendProfileScreen(e.arguments?.getString("id") ?: "f1", { nav.popBackStack() }) { nav.navigate("gift?friend=$it") } }
    composable(Routes.GIFT, arguments = listOf(navArgument("friend") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
        val friend = e.arguments?.getString("friend")
        GiftScreen(friend, { nav.popBackStack() }, {
            vm.reset()
            val f = uz.zargar.app.data.SampleData.friends.firstOrNull { it.id == friend }
            if (f != null) vm.updateBrief { it.copy(recipient = f.name, occasion = "Gift") }
            nav.navigate(Routes.STUDIO_BASICS)
        }) { nav.goTab(Routes.HOME) }
    }
    composable(Routes.PROFILE) {
        ProfileScreen(
            c,
            onMyDesigns = { nav.navigate(Routes.MY_DESIGNS) },
            onSaved = { nav.navigate(Routes.SAVED) },
            onNotifications = { nav.navigate(Routes.NOTIFICATIONS) },
            onSizeGuide = { nav.navigate(Routes.SIZE_GUIDE) },
            onSwitchRole = { c.updateSession { it.copy(role = Role.MASTER) }; nav.goHome(Role.MASTER) },
            onLogout = { nav.navigate(Routes.LANGUAGE) { popUpTo(0) { inclusive = true } } },
        )
    }
}

// ------------------------------------------------------------------ AI studio: the working part

private fun androidx.navigation.NavGraphBuilder.studio(nav: NavHostController, c: AppContainer, vm: StudioViewModel) {
    val back: () -> Unit = { nav.popBackStack() }
    composable(Routes.STUDIO) {
        val recent by c.designs.collectAsState()
        StudioStartScreen(vm, recent, { nav.navigate(Routes.STUDIO_UPLOAD) }, { vm.startChat(); nav.navigate(Routes.STUDIO_CHAT) }) { d ->
            vm.open(d); nav.navigate(Routes.STUDIO_CARD)
        }
    }
    composable(Routes.STUDIO_UPLOAD) { UploadScreen(vm, back) { nav.navigate(Routes.STUDIO_BASICS) } }
    composable(Routes.STUDIO_BASICS) { BasicsScreen(vm, back) { nav.navigate(Routes.STUDIO_GENERATING) } }
    composable(Routes.STUDIO_GENERATING) {
        GeneratingScreen(vm, onDone = { nav.navigate(Routes.STUDIO_RESULTS) { popUpTo(Routes.STUDIO_GENERATING) { inclusive = true } } }, onCancel = back)
    }
    composable(Routes.STUDIO_RESULTS) {
        ResultsScreen(vm, back, onKeep = { nav.navigate(Routes.STUDIO_EDIT) }) {
            nav.navigate(Routes.STUDIO_GENERATING) { popUpTo(Routes.STUDIO_RESULTS) { inclusive = true } }
        }
    }
    composable(Routes.STUDIO_EDIT) { EditScreen(vm, back) { nav.navigate(Routes.STUDIO_CARD) { launchSingleTop = true } } }
    composable(Routes.STUDIO_CHAT) { StudioChatScreen(vm, back) { nav.navigate(Routes.STUDIO_EDIT) } }
    composable(Routes.STUDIO_CARD) {
        DesignCardScreen(
            vm, back,
            onEdit = { nav.navigate(Routes.STUDIO_EDIT) },
            onFindMasters = { nav.navigate(Routes.STUDIO_MASTERS) },
            onGift = { nav.navigate("gift?friend=") },
            onSaved = { nav.navigate(Routes.MY_DESIGNS) },
        )
    }
    composable(Routes.STUDIO_MASTERS) {
        MastersForDesignScreen(vm, back, onEdit = { nav.navigate(Routes.STUDIO_EDIT) }, onOpenMaster = { nav.navigate(Routes.with(Routes.MASTER, it)) }) {
            nav.navigate(Routes.STUDIO_QUOTES)
        }
    }
    composable(Routes.STUDIO_QUOTES) {
        QuotesScreen(vm, back) { nav.navigate(Routes.with(Routes.ORDER, "o1")) { popUpTo(Routes.STUDIO) } }
    }
}

// ------------------------------------------------------------------ master (design only)

private fun androidx.navigation.NavGraphBuilder.master(nav: NavHostController, c: AppContainer) {
    composable(Routes.M_ORDERS) { MasterOrdersScreen { nav.navigate(Routes.with(Routes.M_ORDER, it)) } }
    composable(Routes.M_ORDER) { e -> MasterOrderDetailScreen(e.arguments?.getString("id") ?: "mo1", { nav.popBackStack() }) { nav.navigate(Routes.with(Routes.CHAT, "m1")) } }
    composable(Routes.M_REQUESTS) { RequestsScreen() }
    composable(Routes.M_SHOP) { MasterShopScreen { nav.navigate(Routes.M_ADD) } }
    composable(Routes.M_ADD) { AddPieceScreen { nav.popBackStack() } }
    composable(Routes.M_PRICES) { PricesScreen { nav.popBackStack() } }
    composable(Routes.M_EARNINGS) { EarningsScreen() }
    composable(Routes.M_PROFILE) {
        MasterProfileSettingsScreen(
            onPrices = { nav.navigate(Routes.M_PRICES) },
            onShop = { nav.goTab(Routes.M_SHOP) },
            onSwitchRole = { c.updateSession { it.copy(role = Role.CUSTOMER) }; nav.goHome(Role.CUSTOMER) },
            onLogout = { nav.navigate(Routes.LANGUAGE) { popUpTo(0) { inclusive = true } } },
        )
    }
}
