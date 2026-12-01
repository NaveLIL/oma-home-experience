package dev.omalauncher.ui.home

import android.app.WallpaperManager
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.omalauncher.R
import dev.omalauncher.Runtime
import dev.omalauncher.theme.Style
import dev.omalauncher.ui.LauncherStyle
import dev.omalauncher.ui.DialogFrame
import dev.omalauncher.ui.OverlayPanel
import dev.omalauncher.ui.Palette
import dev.omalauncher.ui.settings.SettingsPage
import dev.omalauncher.widgets.Folder
import dev.omalauncher.widgets.Screen

internal enum class OmaPreset(
    val title: Int,
    val fill: Float,
    val radius: Int,
    val iconSize: Int,
    val amoled: Boolean = false,
) {
    Signature(R.string.oma_signature, 0.94f, 24, 36),
    Minimal(R.string.oma_minimal, 0f, 16, 36),
    Compact(R.string.oma_compact, 0.98f, 16, 32),
    Crystal(R.string.oma_crystal, 0.82f, 24, 36),
    Midnight(R.string.oma_midnight, 1f, 24, 36, true),
}

internal enum class OmaSurface(val title: Int) {
    Theme(R.string.style_theme),
    Light(R.string.store_theme_light),
    Dark(R.string.store_theme_dark),
    Amoled(R.string.oma_midnight),
    Wallpaper(R.string.oma_wallpaper_colors),
}

@Composable
private fun dockSurface(mode: OmaSurface, preset: OmaPreset): Color =
    when (mode) {
        OmaSurface.Theme -> if (preset.amoled) Color.Black else Palette.background
        OmaSurface.Light -> OmaHomeTokens.light
        OmaSurface.Dark -> OmaHomeTokens.dark
        OmaSurface.Amoled -> Color.Black
        OmaSurface.Wallpaper -> {
            val wallpaper = wallpaperPrimary() ?: Palette.accent
            val base = if (isSystemInDarkTheme()) OmaHomeTokens.dark else OmaHomeTokens.light
            lerp(base, wallpaper, OmaHomeTokens.wallpaperTint)
        }
    }

@Composable
private fun wallpaperPrimary(): Color? {
    val context = LocalContext.current
    val manager = remember(context) { WallpaperManager.getInstance(context) }
    var primary by remember(manager) { mutableStateOf<Color?>(null) }
    DisposableEffect(manager) {
        val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
            if (which and WallpaperManager.FLAG_SYSTEM != 0) primary = colors?.primaryColor?.toArgb()?.let { Color(it) }
        }
        val registered = runCatching {
            manager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
        }.isSuccess
        primary = runCatching { manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()?.primaryColor?.toArgb()?.let { Color(it) }
        onDispose { if (registered) manager.removeOnColorsChangedListener(listener) }
    }
    return primary
}

internal val omaDockRoom = OmaHomeTokens.dockHeight + OmaHomeTokens.indicatorHeight

@Composable
internal fun OmaDock(
    runtime: Runtime,
    state: LauncherState,
    onLaunch: (AppHit) -> Unit,
    onFolder: (String) -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LauncherStyle.style
    val preset = OmaPreset.entries[style[Style.OMA_PRESET]]
    val keys = remember(style) { DockFavorites.read(style[Style.OMA_FAVORITES]) }
    val capacity = style[Style.OMA_CAPACITY]
    val folders by remember(runtime) { derivedStateOf { dockFolders(runtime).associateBy(Folder::key) } }
    val apps by remember(runtime) { derivedStateOf { allApps(runtime).associateBy(AppHit::key) } }
    val recent = if (style[Style.OMA_RECOMMEND]) recentApps(runtime, capacity).map(AppHit::key) else emptyList()
    val pages = runtime.widgets.pages
    val pageIndex = pages.indexOf(state.currentPage)
    val position = stringResource(R.string.oma_page_position, (pageIndex + 1).coerceAtLeast(1), pages.size)
    val shape = RoundedCornerShape(preset.radius.dp)
    val surface = dockSurface(OmaSurface.entries[style[Style.OMA_SURFACE]], preset)
    val onSurface = OmaHomeTokens.inkOn(surface)
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(OmaHomeTokens.indicatorHeight), contentAlignment = Alignment.Center) {
            if (pages.size in 2..9 && pageIndex >= 0) {
                Row(
                    Modifier.clip(CircleShape).background(surface).padding(horizontal = OmaHomeTokens.inset, vertical = OmaHomeTokens.unit)
                        .semantics { contentDescription = position },
                    horizontalArrangement = Arrangement.spacedBy(OmaHomeTokens.unit),
                ) {
                    pages.forEachIndexed { index, _ ->
                        Box(
                            Modifier.size(if (index == pageIndex) OmaHomeTokens.indicatorActiveWidth else OmaHomeTokens.unit, OmaHomeTokens.unit)
                                .background(if (index == pageIndex) onSurface else onSurface.copy(alpha = OmaHomeTokens.indicatorInactiveAlpha), CircleShape),
                        )
                    }
                }
            } else if (pages.size > 9 && pageIndex >= 0) {
                BasicText(
                    position,
                    Modifier.clip(CircleShape).background(surface).padding(horizontal = OmaHomeTokens.inset),
                    style = OmaHomeTokens.detail.copy(color = onSurface),
                    maxLines = 1,
                )
            }
        }
        BoxWithConstraints(
            Modifier.widthIn(max = OmaHomeTokens.dockMaxWidth).fillMaxWidth().height(OmaHomeTokens.dockHeight)
                .padding(horizontal = OmaHomeTokens.inset).clip(shape).background(surface.copy(alpha = preset.fill)),
        ) {
            val fitting = (maxWidth / OmaHomeTokens.target).toInt() - 1
            val visible = DockFavorites.visible(keys, apps.keys + folders.keys, recent, minOf(fitting, capacity))
            Row(
                Modifier.fillMaxWidth().height(OmaHomeTokens.dockHeight),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                visible.forEach { appKey ->
                    key(appKey) {
                        val folder = folders[appKey]
                        if (folder == null) {
                            val hit = apps.getValue(appKey)
                            DockAppIcon(runtime, hit, preset, surface, Modifier.weight(1f), onClick = { onLaunch(hit) })
                        } else {
                            DockFolderIcon(runtime, folder, preset, surface, Modifier.weight(1f)) { onFolder(folder.key) }
                        }
                    }
                }
                DockButton(
                    stringResource(R.string.oma_edit_dock),
                    if (visible.isEmpty()) Modifier.sizeIn(minWidth = OmaHomeTokens.target) else Modifier.weight(1f),
                    onClick = onEdit,
                ) {
                    Box(
                        Modifier.size(32.dp).background(surface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.size(24.dp)) {
                            val step = size.width / 4f
                            for (i in 1..3) drawCircle(onSurface, step / 4, center.copy(x = step * i))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockButton(
    label: String,
    modifier: Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(OmaHomeTokens.controlRadius)
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) OmaHomeTokens.pressedScale else 1f, spring(stiffness = OmaHomeTokens.pressStiffness), label = "dock press")
    Box(
        modifier.height(OmaHomeTokens.target).clip(shape)
            .onFocusChanged { focused = it.isFocused }
            .then(if (focused) Modifier.border(OmaHomeTokens.focusStroke, Palette.accent, shape) else Modifier)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }, contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun DockAppIcon(
    runtime: Runtime,
    hit: AppHit,
    preset: OmaPreset,
    surface: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val (icon, mask) = hit.icons(runtime)
    val mono = LauncherStyle.monochromeIcons && mask != null
    val bitmap = if (mono) mask else icon
    val plate = if (surface == Color.Black) OmaHomeTokens.dark else surface
    val onPlate = OmaHomeTokens.inkOn(plate)
    val a11y = if (hit.hasDot) stringResource(R.string.oma_app_notification, hit.spoken) else hit.spoken
    DockButton(a11y, modifier, onClick) {
        Box(
            Modifier.size(preset.iconSize.dp),
            contentAlignment = Alignment.Center,
        ) {
            OmaAppGlyph(hit.label, null, bitmap, mono, plate, preset.iconSize.dp)
            if (hit.hasDot) {
                Box(Modifier.align(Alignment.TopEnd).size(8.dp).background(onPlate, CircleShape).border(1.dp, plate, CircleShape))
            }
        }
    }
}

@Composable
internal fun OmaDockEditor(
    runtime: Runtime,
    onLaunch: (AppHit) -> Unit,
    onSettings: (SettingsPage) -> Unit,
    onClose: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(true) }
    val haptics = LocalHapticFeedback.current
    val catalog by remember(runtime) { derivedStateOf { allApps(runtime) } }
    val appByKey = remember(catalog) { catalog.associateBy(AppHit::key) }
    val folders by remember(runtime) { derivedStateOf { dockFolders(runtime) } }
    val folderLabels = folders.associate { it.key to folderLabel(it) }
    val style = LauncherStyle.style
    val favorites = remember(style) { DockFavorites.read(style[Style.OMA_FAVORITES]) }
    val capacity = style[Style.OMA_CAPACITY]
    val words = remember(query) { query.trim().split(Regex("\\s+")).filter(String::isNotBlank) }
    val matches = remember(catalog, words) {
        catalog.filter { app -> words.all { term -> app.label.contains(term, ignoreCase = true) || app.alias?.contains(term, ignoreCase = true) == true } }
            .distinctBy(AppHit::key).sortedBy { it.label.lowercase() }
    }

    val settings = if (editing || words.isEmpty()) emptyList() else listOf(
        SettingsPage.Settings to stringResource(R.string.settings_title),
        SettingsPage.Style to stringResource(R.string.style_title),
        SettingsPage.Pages to stringResource(R.string.pages_title),
        SettingsPage.Gestures to stringResource(R.string.settings_gestures),
    ).filter { (_, label) -> words.all { label.contains(it, ignoreCase = true) } }

    fun save(next: List<String>) {
        runtime.style.update { it.with(Style.OMA_FAVORITES, DockFavorites.write(next)) }
    }

    OverlayPanel(
        stringResource(if (editing) R.string.oma_edit_dock else R.string.oma_search_apps),
        onClose,
    ) {
        val switchMode = stringResource(if (editing) R.string.oma_search_apps else R.string.oma_edit_dock)
        BasicText(
            switchMode,
            Modifier.fillMaxWidth().heightIn(min = OmaHomeTokens.target).clickable(role = Role.Button) { editing = !editing }
                .padding(OmaHomeTokens.inset),
            style = OmaHomeTokens.label.copy(color = Palette.accent),
        )
        val hint = stringResource(R.string.oma_search_apps)
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            textStyle = OmaHomeTokens.label.copy(color = Palette.foreground),
            singleLine = true,
            cursorBrush = SolidColor(Palette.accent),
            modifier = Modifier.fillMaxWidth().heightIn(min = OmaHomeTokens.target).semantics { contentDescription = hint },
            decorationBox = { input ->
                Box(Modifier.padding(OmaHomeTokens.inset), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) BasicText(hint, style = OmaHomeTokens.label.copy(color = Palette.muted))
                    input()
                }
            },
        )
        LazyColumn(Modifier.weight(1f)) {
            if (!editing && settings.isEmpty() && matches.isEmpty()) {
                item { BasicText(stringResource(R.string.files_no_matches), style = OmaHomeTokens.label.copy(color = Palette.muted)) }
            }
            items(settings, key = { "settings:${it.first.name}" }) { (page, label) ->
                SearchResult(label) { onSettings(page) }
            }
            items(if (editing) favorites else emptyList(), key = { "favorite:$it" }) { key ->
                val index = favorites.indexOf(key)
                Row(Modifier.fillMaxWidth().heightIn(min = OmaHomeTokens.target), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        appByKey[key]?.label ?: folderLabels[key] ?: stringResource(R.string.oma_unavailable_app),
                        Modifier.weight(1f),
                        OmaHomeTokens.label.copy(color = Palette.foreground),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (index > 0) DockButton(stringResource(R.string.oma_move_earlier), Modifier.sizeIn(minWidth = OmaHomeTokens.target), { save(DockFavorites.move(favorites, key, -1)) }) {
                        BasicText("↑", style = OmaHomeTokens.label.copy(color = Palette.foreground))
                    }
                    if (index < favorites.lastIndex) DockButton(stringResource(R.string.oma_move_later), Modifier.sizeIn(minWidth = OmaHomeTokens.target), { save(DockFavorites.move(favorites, key, 1)) }) {
                        BasicText("↓", style = OmaHomeTokens.label.copy(color = Palette.foreground))
                    }
                    DockButton(stringResource(R.string.oma_remove_favorite), Modifier.sizeIn(minWidth = OmaHomeTokens.target), { save(favorites - key) }) {
                        BasicText("−", style = OmaHomeTokens.label.copy(color = Palette.foreground))
                    }
                }
            }
            if (!editing || favorites.size < capacity) {
                if (editing) {
                    items(folderLabels.entries.filter { (id, label) -> id !in favorites && words.all { label.contains(it, ignoreCase = true) } }, key = { it.key }) { (id, label) ->
                        SearchResult(label) {
                            save(favorites + id)
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        }
                    }
                }
                items(if (editing) matches.filter { it.key !in favorites } else matches, key = AppHit::key) { app ->
                    SearchResult(app.spoken) {
                        if (editing) {
                            save(favorites + app.key)
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        } else onLaunch(app)
                    }
                }
            } else {
                item { BasicText(stringResource(R.string.oma_dock_full), style = OmaHomeTokens.label.copy(color = Palette.muted)) }
            }
        }
    }
}

@Composable
private fun SearchResult(label: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = OmaHomeTokens.target).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = OmaHomeTokens.inset),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(label, style = OmaHomeTokens.label.copy(color = Palette.foreground), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

internal fun dockFolders(runtime: Runtime): List<Folder> =
    runtime.widgets.shortcuts.onGrid(Screen.MAIN).filterIsInstance<Folder>().filter { it.apps.isNotEmpty() }

@Composable
private fun folderLabel(folder: Folder): String = folder.name?.takeIf(String::isNotBlank)
    ?: stringResource(R.string.home_folder)

@Composable
private fun DockFolderIcon(
    runtime: Runtime,
    folder: Folder,
    preset: OmaPreset,
    surface: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val mono = LauncherStyle.monochromeIcons
    val preview = folder.apps.take(4)
    val cell = (preset.iconSize.dp - OmaHomeTokens.unit * 2) / 2
    val ink = OmaHomeTokens.inkOn(surface)
    val label = folderLabel(folder)
    val spoken = if (folder.apps.any(runtime::hasDot)) stringResource(R.string.oma_app_notification, label) else label
    DockButton(spoken, modifier, onClick) {
        Box(
            Modifier.size(preset.iconSize.dp).background(surface, RoundedCornerShape(OmaHomeTokens.inset))
                .border(1.dp, ink.copy(alpha = 0.3f), RoundedCornerShape(OmaHomeTokens.inset)),
            contentAlignment = Alignment.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                for (row in preview.chunked(2)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (app in row) {
                            val icon = runtime.shortcutIcon(app, mono)
                            OmaAppGlyph(runtime.shortcutLabel(app), null, icon, mono && icon != null, surface, cell)
                        }
                    }
                }
            }
            if (spoken != label) {
                Box(Modifier.align(Alignment.TopEnd).size(OmaHomeTokens.inset).background(ink, CircleShape).border(1.dp, surface, CircleShape))
            }
        }
    }
}

@Composable
internal fun OmaDockFolder(runtime: Runtime, folder: Folder, onClose: () -> Unit) {
    DialogFrame(onClose) {
        BasicText(folderLabel(folder), style = OmaHomeTokens.label.copy(color = Palette.foreground))
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
            items(folder.apps, key = { it.key }) { app ->
                SearchResult(runtime.shortcutLabel(app)) {
                    onClose()
                    runtime.open(app)
                }
            }
        }
    }
}
