package dev.omalauncher.ui.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object OmaHomeTokens {
    val unit = 4.dp
    val inset = unit * 2
    val controlRadius = unit * 3
    val target = unit * 12
    val dockHeight = unit * 14
    val indicatorHeight = unit * 4
    val dockMaxWidth = unit * 120
    val indicatorActiveWidth = unit * 3
    val label = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp)
    val detail = label.copy(fontSize = 11.sp)
    val light = Color(0xFFF4F5F8)
    val dark = Color(0xFF202126)
    const val wallpaperTint = 0.14f
    const val wallpaperScrimStart = 0.52f
    const val wallpaperScrimAlpha = 0.48f
    const val indicatorInactiveAlpha = 0.55f
    const val pressedScale = 0.94f
    const val pressStiffness = 700f
    val focusStroke = 2.dp

    fun inkOn(surface: Color): Color = if (surface.luminance() < 0.179f) Color.White else Color.Black
}
