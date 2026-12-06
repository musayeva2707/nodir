package uz.zargar.app.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import uz.zargar.app.R
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uz.zargar.app.AppLanguage
import uz.zargar.app.Role
import uz.zargar.app.ai.ItemType
import uz.zargar.app.ai.Metal
import uz.zargar.app.ui.components.*
import uz.zargar.app.ui.theme.Zc
import uz.zargar.app.ui.theme.Zs
import uz.zargar.app.ui.theme.Zt

// Onboarding is design only: no real SMS, any 6 digits pass.

@Composable
fun SplashScreen(onDone: () -> Unit) {
    LaunchedEffect(Unit) { delay(1200); onDone() }
    Column(
        Modifier.fillMaxSize().background(Zc.Primary).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painterResource(R.drawable.logo_wordmark), "nodir",
            Modifier.width(220.dp), colorFilter = ColorFilter.tint(Color.White),
        )
        Spacer(Modifier.height(16.dp))
        Text("Jewelry made for you", style = Zt.Body, color = Color.White.copy(alpha = 0.8f))
    }
}

@Composable
fun LanguageScreen(current: AppLanguage, onPick: (AppLanguage) -> Unit, onNext: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Spacer(Modifier.height(48.dp))
        Text("Tilni tanlang · Выберите язык · Choose your language", style = Zt.Title2)
        Spacer(Modifier.height(8.dp))
        Text("The AI designer replies in this language. You can change it later in Profile.", style = Zt.BodySmall)
        Spacer(Modifier.height(24.dp))
        AppLanguage.entries.forEach { l ->
            val sel = l == current
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(Zs.Card)
                    .border(if (sel) 2.dp else 1.dp, if (sel) Zc.Primary else Zc.Border, Zs.Card)
                    .background(Zc.Surface).clickable { onPick(l) }.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(l.label, style = Zt.Title3, modifier = Modifier.weight(1f))
                Icon(if (sel) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, tint = if (sel) Zc.Primary else Zc.Border)
            }
        }
        Spacer(Modifier.weight(1f))
        PrimaryButton("Continue", onNext, Modifier.fillMaxWidth())
    }
}

private data class IntroCard(val icon: ImageVector, val title: String, val body: String)

@Composable
fun IntroScreen(onDone: () -> Unit) {
    val cards = listOf(
        IntroCard(Icons.Rounded.AutoAwesome, "Design it with AI", "Describe a piece or upload a photo. Get four concepts in under a minute, then change anything."),
        IntroCard(Icons.Rounded.Verified, "Made by verified masters", "Every master is checked. You see their reviews, prices and how fast they reply."),
        IntroCard(Icons.Rounded.ShoppingBag, "Watch it being made", "Photo updates at each step, from wax model to the final polish. Pay the balance only when it's ready."),
    )
    val pager = rememberPagerState { cards.size }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { TextAction("Skip", onDone) }
        HorizontalPager(pager, Modifier.weight(1f)) { i ->
            val c = cards[i]
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(200.dp).clip(CircleShape).background(Zc.GoldSoft), contentAlignment = Alignment.Center) {
                    ArtFor(ItemType.entries[i * 2], Metal.entries[i], i, i, c.title, Modifier.size(150.dp))
                }
                Spacer(Modifier.height(28.dp))
                Icon(c.icon, null, tint = Zc.Gold)
                Spacer(Modifier.height(8.dp))
                Text(c.title, style = Zt.Title1, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(c.body, style = Zt.Body.copy(color = Zc.TextSecondary), textAlign = TextAlign.Center)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
            repeat(cards.size) { i ->
                Box(Modifier.padding(4.dp).size(if (i == pager.currentPage) 20.dp else 8.dp, 8.dp).clip(Zs.Pill).background(if (i == pager.currentPage) Zc.Primary else Zc.Border))
            }
        }
        PrimaryButton(
            if (pager.currentPage == cards.lastIndex) "Get started" else "Next",
            { if (pager.currentPage == cards.lastIndex) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun RoleScreen(onPick: (Role) -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Spacer(Modifier.height(48.dp))
        Text("How will you use nodir?", style = Zt.Title1)
        Spacer(Modifier.height(6.dp))
        Text("You can switch any time in Profile.", style = Zt.BodySmall)
        Spacer(Modifier.height(24.dp))
        RoleCard(Icons.Rounded.ShoppingBag, "I want jewelry", "Buy ready pieces or design your own with AI.") { onPick(Role.CUSTOMER) }
        Spacer(Modifier.height(12.dp))
        RoleCard(Icons.Rounded.Handyman, "I'm a jewelry master", "Sell your work and take custom orders.") { onPick(Role.MASTER) }
    }
}

@Composable
private fun RoleCard(icon: ImageVector, title: String, body: String, onClick: () -> Unit) {
    ZCard(Modifier.fillMaxWidth(), onClick = onClick, padding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(CircleShape).background(Zc.PrimarySoft), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Zc.Primary) }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, style = Zt.Title3)
                Text(body, style = Zt.BodySmall)
            }
        }
    }
}

@Composable
fun PhoneScreen(onBack: () -> Unit, onNext: (String) -> Unit) {
    var phone by remember { mutableStateOf("") }
    val digits = phone.filter { it.isDigit() }.take(9)
    Column(Modifier.fillMaxSize()) {
        ZTopBar("", onBack)
        Column(Modifier.padding(24.dp).weight(1f)) {
            Text("Your phone number", style = Zt.Title1)
            Spacer(Modifier.height(6.dp))
            Text("We'll text you a 6-digit code.", style = Zt.BodySmall)
            Spacer(Modifier.height(24.dp))
            ZTextField(digits, { phone = it }, "Phone", placeholder = "90 123 45 67", prefix = "+998 ", keyboardType = KeyboardType.Phone,
                helper = "Prototype: no SMS is sent.")
            Spacer(Modifier.weight(1f))
            PrimaryButton("Send code", { onNext("+998 $digits") }, Modifier.fillMaxWidth(), enabled = digits.length == 9)
        }
    }
}

@Composable
fun OtpScreen(phone: String, onBack: () -> Unit, onVerified: () -> Unit) {
    var code by remember { mutableStateOf("") }
    var seconds by remember { mutableIntStateOf(59) }
    LaunchedEffect(seconds) { if (seconds > 0) { delay(1000); seconds-- } }
    LaunchedEffect(code) { if (code.length == 6) { delay(400); onVerified() } }
    Column(Modifier.fillMaxSize()) {
        ZTopBar("", onBack)
        Column(Modifier.padding(24.dp)) {
            Text("Enter the code", style = Zt.Title1)
            Spacer(Modifier.height(6.dp))
            Text("Sent to $phone. Any 6 digits work in this prototype.", style = Zt.BodySmall)
            Spacer(Modifier.height(24.dp))
            BasicTextField(
                value = code,
                onValueChange = { code = it.filter(Char::isDigit).take(6) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                textStyle = TextStyle(color = Color.Transparent),
                decorationBox = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(6) { i ->
                            val ch = code.getOrNull(i)?.toString() ?: ""
                            Box(
                                Modifier.size(46.dp, 56.dp).clip(Zs.Control).background(Zc.Surface)
                                    .border(if (i == code.length) 2.dp else 1.dp, if (i == code.length) Zc.Primary else Zc.Border, Zs.Control),
                                contentAlignment = Alignment.Center,
                            ) { Text(ch, style = Zt.Title2) }
                        }
                    }
                },
            )
            Spacer(Modifier.height(20.dp))
            if (seconds > 0) Text("Send again in 0:${seconds.toString().padStart(2, '0')}", style = Zt.BodySmall)
            else TextAction("Send the code again", { seconds = 59 })
        }
    }
}

@Composable
fun NameScreen(onDone: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Tashkent") }
    Column(Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(48.dp))
        Text("What should we call you?", style = Zt.Title1)
        Spacer(Modifier.height(24.dp))
        ZTextField(name, { name = it }, "Your name", placeholder = "Aziz")
        Spacer(Modifier.height(16.dp))
        Text("City", style = Zt.Caption, color = Zc.TextPrimary)
        Spacer(Modifier.height(6.dp))
        FlowRowChips(listOf("Tashkent", "Samarkand", "Bukhara", "Namangan", "Andijan", "Fergana"), city) { city = it }
        Spacer(Modifier.height(32.dp))
        PrimaryButton("Done", { onDone(name.ifBlank { "Aziz" }, city) }, Modifier.fillMaxWidth())
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun FlowRowChips(options: List<String>, selected: String?, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { ZChip(it, it == selected, { onPick(it) }) }
    }
}
