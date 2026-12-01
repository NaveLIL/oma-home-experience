package dev.omalauncher.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.omalauncher.R
import dev.omalauncher.theme.Style
import dev.omalauncher.theme.StyleStore
import dev.omalauncher.ui.home.OmaHomeTokens
import dev.omalauncher.ui.BracketAction
import dev.omalauncher.ui.DialogFrame
import dev.omalauncher.ui.Mono
import dev.omalauncher.ui.Palette
import dev.omalauncher.ui.TextSize

private val gridPresets = listOf(4 to 5, 4 to 6, 5 to 5, 5 to 6, 5 to 7, 6 to 7, 6 to 8)

@Composable
internal fun OmaGridSettings(style: StyleStore, onClose: () -> Unit) {
    var columns by remember { mutableIntStateOf(style.style[Style.COLUMNS]) }
    var rows by remember { mutableIntStateOf(style.style[Style.HOME_ROWS]) }

    DialogFrame(onClose) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(stringResource(R.string.style_preview), style = Mono.copy(fontSize = TextSize.Title))
            GridDiagram(columns, rows.takeIf { it > 0 } ?: columns + 1)
            for (group in gridPresets.chunked(3)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    for ((width, height) in group) {
                        BracketAction("$width × $height", if (columns == width && rows == height) Palette.accent else Palette.foreground) {
                            columns = width
                            rows = height
                        }
                    }
                }
            }
            val auto = stringResource(R.string.style_pages_auto)
            GridDimension(stringResource(R.string.style_columns), columns.toString(), columns > 4, columns < 9, { columns-- }, { columns++ })
            GridDimension(stringResource(R.string.oma_rows), if (rows == 0) auto else rows.toString(), rows > 0, rows < 8, { rows-- }, { rows++ })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                BracketAction(stringResource(R.string.files_cancel), Palette.muted, onClick = onClose)
                BracketAction(stringResource(R.string.editor_save), Palette.accent) {
                    style.update { it.with(Style.COLUMNS, columns).with(Style.HOME_ROWS, rows) }
                    onClose()
                }
            }
        }
    }
}

@Composable
private fun GridDimension(
    label: String,
    value: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(label, Modifier.weight(1f), style = Mono.copy(color = Palette.foreground))
        if (canDecrease) BracketAction("−", Palette.accent, onClick = onDecrease)
        BasicText(value, style = Mono.copy(color = Palette.foreground))
        if (canIncrease) BracketAction("+", Palette.accent, onClick = onIncrease)
    }
}

@Composable
private fun GridDiagram(columns: Int, rows: Int) {
    val ink = Palette.accent
    val base = Palette.background
    Canvas(Modifier.fillMaxWidth().height(128.dp).background(base)) {
        val gap = OmaHomeTokens.unit.toPx()
        val cellWidth = (size.width - gap) / columns
        val cellHeight = (size.height - gap) / rows
        val pill = CornerRadius(gap)
        repeat(rows) { row ->
            repeat(columns) { column ->
                drawRoundRect(
                    color = ink.copy(alpha = 0.36f),
                    topLeft = Offset(gap + column * cellWidth, gap + row * cellHeight),
                    size = Size((cellWidth - gap).coerceAtLeast(0f), (cellHeight - gap).coerceAtLeast(0f)),
                    cornerRadius = pill,
                )
            }
        }
    }
}
