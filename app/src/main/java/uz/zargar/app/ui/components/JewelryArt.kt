package uz.zargar.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.caverock.androidsvg.RenderOptions
import com.caverock.androidsvg.SVG
import uz.zargar.app.ai.ParametricRenderer
import uz.zargar.app.ai.StoneColor
import uz.zargar.app.ai.SvgStyler
import uz.zargar.app.data.Piece
import uz.zargar.app.data.SampleData
import uz.zargar.app.ui.theme.Zc
import uz.zargar.app.ui.theme.Zs
import uz.zargar.app.ui.theme.Zt
import java.util.Locale

/** Renders an SVG string. Parsing is cached per string; drawing scales to the view. */
@Composable
fun SvgImage(svg: String, contentDescription: String?, modifier: Modifier = Modifier) {
    val parsed = remember(svg) { runCatching { SVG.getFromString(svg) }.getOrNull() }
    Canvas(modifier.semantics { if (contentDescription != null) this.contentDescription = contentDescription }) {
        val doc = parsed ?: return@Canvas
        drawIntoCanvas { canvas ->
            runCatching { doc.renderToCanvas(canvas.nativeCanvas, RenderOptions().viewPort(0f, 0f, size.width, size.height)) }
        }
    }
}

/** Light neutral "studio" backdrop for product art: photos first, clean background. */
fun Modifier.productBackdrop(): Modifier = this.background(
    Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF3EEE6)), radius = 900f),
)

@Composable
fun PieceArt(piece: Piece, modifier: Modifier = Modifier) {
    val svg = remember(piece.id) {
        SvgStyler.style(
            ParametricRenderer.render(ParametricRenderer.Params(piece.type, piece.variant, stones = piece.stones != "None")),
            piece.metal,
            StoneColor.entries[piece.stoneColorIdx % StoneColor.entries.size],
            piece.stones != "None",
        )
    }
    Box(modifier.clip(Zs.Card).productBackdrop(), contentAlignment = Alignment.Center) {
        SvgImage(svg, piece.title, Modifier.fillMaxSize().padding(10.dp))
    }
}

@Composable
fun ArtFor(type: uz.zargar.app.ai.ItemType, metal: uz.zargar.app.ai.Metal, variant: Int, stoneIdx: Int, description: String, modifier: Modifier = Modifier) {
    val svg = remember(type, metal, variant, stoneIdx) {
        SvgStyler.style(ParametricRenderer.render(ParametricRenderer.Params(type, variant)), metal, StoneColor.entries[stoneIdx % StoneColor.entries.size], true)
    }
    Box(modifier.clip(Zs.Control).productBackdrop(), contentAlignment = Alignment.Center) {
        SvgImage(svg, description, Modifier.fillMaxSize().padding(4.dp))
    }
}

/** Piece card: 4:5 photo, heart button, one-line title, price, master name with rating. */
@Composable
fun PieceCard(piece: Piece, saved: Boolean, onToggleSave: () -> Unit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val master = SampleData.master(piece.masterId)
    Column(modifier.clip(Zs.Card).clickable(onClick = onClick)) {
        Box {
            PieceArt(piece, Modifier.fillMaxWidth().aspectRatio(4f / 5f))
            IconButton(onClick = onToggleSave, modifier = Modifier.align(Alignment.TopEnd)) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f)), contentAlignment = Alignment.Center) {
                    Icon(
                        if (saved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (saved) "Remove from saved" else "Save",
                        tint = if (saved) Zc.Error else Zc.TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Row(Modifier.align(Alignment.TopStart).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (piece.isNew) Tag("New", Zc.Surface, Zc.Primary)
                if (piece.soldOut) Tag("Sold out", Zc.Surface, Zc.TextSecondary)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(piece.title, style = Zt.Body.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(formatSom(piece.salePrice ?: piece.price), style = Zt.Price.copy(fontSize = Zt.Body.fontSize))
            if (piece.salePrice != null) {
                Spacer(Modifier.width(6.dp))
                Text(formatSom(piece.price).removeSuffix(" so'm"), style = Zt.Caption.copy(textDecoration = TextDecoration.LineThrough))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(master.shop, style = Zt.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.Star, null, tint = Zc.Gold, modifier = Modifier.size(12.dp))
            Text(String.format(Locale.US, "%.1f", master.ratingAvg), style = Zt.Caption)
        }
        Spacer(Modifier.height(4.dp))
    }
}
