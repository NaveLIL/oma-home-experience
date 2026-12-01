package dev.omalauncher.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import dev.omalauncher.R
import dev.omalauncher.theme.Style
import dev.omalauncher.ui.LauncherStyle

private val Squircle = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w / 2, 0f)
    cubicTo(w * 0.91f, 0f, w, h * 0.09f, w, h / 2)
    cubicTo(w, h * 0.91f, w * 0.91f, h, w / 2, h)
    cubicTo(w * 0.09f, h, 0f, h * 0.91f, 0f, h / 2)
    cubicTo(0f, h * 0.09f, w * 0.09f, 0f, w / 2, 0f)
    close()
}

internal enum class OmaIconShape(val title: Int, val plate: Shape?, val inset: Float) {
    Original(R.string.oma_icon_original, null, 1f),
    Circle(R.string.oma_icon_circle, CircleShape, 0.70f),
    Rounded(R.string.oma_icon_rounded, RoundedCornerShape(26), 0.76f),
    SquircleShape(R.string.oma_icon_squircle, Squircle, 0.76f),
    SoftRectangle(R.string.oma_icon_rectangle, RoundedCornerShape(26), 0.69f),
}

@Composable
internal fun OmaAppGlyph(
    label: String,
    spoken: String?,
    bitmap: ImageBitmap?,
    monochrome: Boolean,
    surface: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val chosen = OmaIconShape.entries[LauncherStyle.style[Style.OMA_ICON_SHAPE]]
    val shape = chosen.plate ?: CircleShape.takeIf { monochrome || bitmap == null }
    val fit = if (shape == null) 1f else if (chosen.plate == null) 0.70f else chosen.inset
    val foreground = OmaHomeTokens.inkOn(surface)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        val plateHeight = if (chosen == OmaIconShape.SoftRectangle) size * 0.84f else size
        if (shape != null) Box(Modifier.width(size).height(plateHeight).background(surface, shape))
        if (bitmap != null) {
            Image(bitmap, spoken, Modifier.size(size * fit), colorFilter = if (monochrome) ColorFilter.tint(foreground) else null)
        } else {
            val semantics = if (spoken == null) Modifier else Modifier.semantics { contentDescription = spoken }
            BasicText(initials(label), semantics, TextStyle(color = foreground, fontSize = (size.value * 0.32f).sp, fontFamily = FontFamily.SansSerif))
        }
    }
}
