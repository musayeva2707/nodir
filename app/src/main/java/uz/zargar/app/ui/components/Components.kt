package uz.zargar.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import uz.zargar.app.data.StatusKind
import uz.zargar.app.ui.theme.Zc
import uz.zargar.app.ui.theme.Zs
import uz.zargar.app.ui.theme.Zt
import java.text.NumberFormat
import java.util.Locale

// ------------------------------------------------------------------ formatting

/** "1 350 000 so'm": full number, spaces as thousand separators. */
fun formatSom(amount: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(amount).replace(',', ' ') + " so'm"

/** "1 200 000 – 1 450 000 so'm" */
fun formatSomRange(low: Long, high: Long): String =
    if (low == high) formatSom(low)
    else NumberFormat.getIntegerInstance(Locale.US).format(low).replace(',', ' ') + " – " + formatSom(high)

// ------------------------------------------------------------------ buttons (height 48)

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = 48.dp),
        shape = Zs.Control,
        colors = ButtonDefaults.buttonColors(containerColor = Zc.Primary, contentColor = Color.White, disabledContainerColor = Zc.Primary.copy(alpha = 0.35f), disabledContentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
            Text(text, style = Zt.Button)
        }
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = Zs.Control,
        border = BorderStroke(1.dp, if (enabled) Zc.Primary else Zc.Border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Zc.Primary),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = Zt.Button)
    }
}

@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Zc.Primary) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp)) { Text(text, style = Zt.Button, color = color) }
}

@Composable
fun DestructiveButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = Zs.Control,
        border = BorderStroke(1.dp, Zc.Error),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Zc.Error),
    ) { Text(text, style = Zt.Button) }
}

// ------------------------------------------------------------------ surfaces

@Composable
fun ZCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = Zc.Surface,
    padding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(Zs.Card)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = Zs.Card,
        color = color,
        border = BorderStroke(1.dp, Zc.Border),
    ) { Column(Modifier.padding(padding), content = content) }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = Zt.Title3, modifier = Modifier.weight(1f))
        if (action != null) TextAction(action, onAction)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZTopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Text(title, style = Zt.Title3, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Zc.Background),
    )
}

@Composable
fun Divider() = HorizontalDivider(color = Zc.Border, thickness = 1.dp)

// ------------------------------------------------------------------ chips, badges, swatches

@Composable
fun ZChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null) {
    Row(
        modifier
            .clip(Zs.Pill)
            .background(if (selected) Zc.Primary else Zc.Surface)
            .border(1.dp, if (selected) Zc.Primary else Zc.Border, Zs.Pill)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .heightIn(min = 36.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) { leading(); Spacer(Modifier.width(6.dp)) }
        Text(label, style = Zt.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = if (selected) Color.White else Zc.TextPrimary)
    }
}

/** Metal swatches are circles in the metal's colour with a label. */
@Composable
fun ColorSwatch(color: Color, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(Zs.Control).clickable(onClick = onClick).padding(4.dp).semantics { contentDescription = "$label${if (selected) ", selected" else ""}" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(color)
                .border(if (selected) 3.dp else 1.dp, if (selected) Zc.Gold else Zc.Border, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (selected) Icon(Icons.Rounded.Check, null, tint = Zc.TextPrimary.copy(alpha = 0.7f), modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.height(4.dp))
        Text(label, style = Zt.Caption, color = if (selected) Zc.TextPrimary else Zc.TextSecondary, maxLines = 1)
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Verified, contentDescription = null, tint = Zc.Primary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(3.dp))
        Text("Verified", style = Zt.Caption, color = Zc.Primary)
    }
}

/** Promoted: surface-alt background, secondary text, no icon. Visible but quiet. */
@Composable
fun PromotedLabel() = Tag("Promoted", Zc.SurfaceAlt, Zc.TextSecondary)

@Composable
fun Tag(text: String, bg: Color = Zc.SurfaceAlt, fg: Color = Zc.TextSecondary, modifier: Modifier = Modifier) {
    Text(
        text,
        style = Zt.Caption,
        color = fg,
        modifier = modifier.clip(Zs.Pill).background(bg).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** Status chips always carry words; colour only reinforces. */
@Composable
fun StatusChip(text: String, kind: StatusKind) {
    val (bg, fg) = when (kind) {
        StatusKind.IN_PROGRESS -> Zc.PrimarySoft to Zc.Primary
        StatusKind.ACTION -> Color(0xFFFFF1DC) to Zc.Warning
        StatusKind.DONE -> Color(0xFFE3F2E8) to Zc.Success
        StatusKind.PROBLEM -> Color(0xFFFBE4E2) to Zc.Error
        StatusKind.CANCELLED -> Zc.SurfaceAlt to Zc.TextSecondary
    }
    Tag(text, bg, fg)
}

@Composable
fun Rating(rating: Double, count: Int, modifier: Modifier = Modifier) {
    Row(modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        if (count < 3) {
            Tag("New on Zargar", Zc.GoldSoft, Zc.GoldText)
        } else {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = Zc.Gold, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(2.dp))
            Text(String.format(Locale.US, "%.1f", rating), style = Zt.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Zc.TextPrimary)
            Spacer(Modifier.width(4.dp))
            Text("· $count reviews", style = Zt.BodySmall)
        }
    }
}

@Composable
fun ProgressLine(progress: Float, modifier: Modifier = Modifier, color: Color = Zc.Gold) {
    Box(modifier.fillMaxWidth().height(6.dp).clip(Zs.Pill).background(Zc.SurfaceAlt)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(6.dp).clip(Zs.Pill).background(color))
    }
}

@Composable
fun Avatar(initials: String, color: Long, size: Dp = 44.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Color(color)), contentAlignment = Alignment.Center) {
        Text(initials, style = Zt.Button, color = Color.White)
    }
}

enum class BannerKind { INFO, WARNING, SUCCESS, ERROR }

@Composable
fun Banner(text: String, kind: BannerKind = BannerKind.INFO, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    val (bg, fg) = when (kind) {
        BannerKind.INFO -> Zc.PrimarySoft to Zc.Primary
        BannerKind.WARNING -> Color(0xFFFFF1DC) to Zc.Warning
        BannerKind.SUCCESS -> Color(0xFFE3F2E8) to Zc.Success
        BannerKind.ERROR -> Color(0xFFFBE4E2) to Zc.Error
    }
    Row(
        modifier.fillMaxWidth().clip(Zs.Control).background(bg).padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Info, null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = Zt.BodySmall, color = fg, modifier = Modifier.weight(1f))
        if (action != null) TextAction(action, onAction, color = fg)
    }
}

/** Honest label on every AI image. */
@Composable
fun ConceptNotice(modifier: Modifier = Modifier) =
    Banner("AI concept. Your master will send a final design or photo for your approval before making it.", BannerKind.INFO, modifier)

@Composable
fun EmptyState(icon: ImageVector, text: String, action: String? = null, onAction: () -> Unit = {}, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Zc.Gold, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(12.dp))
        Text(text, style = Zt.Body, color = Zc.TextSecondary)
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            PrimaryButton(action, onAction)
        }
    }
}

@Composable
fun ZTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    helper: String? = null,
    error: String? = null,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    prefix: String? = null,
) {
    Column(modifier) {
        Text(label, style = Zt.Caption, color = Zc.TextPrimary)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            placeholder = { Text(placeholder, style = Zt.Body, color = Zc.TextSecondary) },
            prefix = prefix?.let { { Text(it, style = Zt.Body) } },
            singleLine = singleLine,
            isError = error != null,
            shape = Zs.Control,
            textStyle = Zt.Body,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Zc.Surface, unfocusedContainerColor = Zc.Surface,
                unfocusedBorderColor = Zc.Border, focusedBorderColor = Zc.Primary,
            ),
        )
        if (error != null || helper != null) {
            Spacer(Modifier.height(4.dp))
            Text(error ?: helper!!, style = Zt.Caption, color = if (error != null) Zc.Error else Zc.TextSecondary)
        }
    }
}

@Composable
fun KeyValue(key: String, value: String, modifier: Modifier = Modifier, valueColor: Color = Zc.TextPrimary) {
    Row(modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(key, style = Zt.BodySmall, modifier = Modifier.weight(0.45f))
        Text(value, style = Zt.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = valueColor, modifier = Modifier.weight(0.55f))
    }
}

@Composable
fun ListRow(title: String, subtitle: String? = null, icon: ImageVector? = null, onClick: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = Zc.Primary); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = Zt.Body)
            if (subtitle != null) Text(subtitle, style = Zt.BodySmall)
        }
        trailing()
    }
}
