package dev.omalauncher.ui.home

import java.net.URLDecoder
import java.net.URLEncoder

internal object DockFavorites {
    private const val UTF8 = "UTF-8"
    private const val MAX_ITEMS = 7

    fun read(value: String?): List<String> =
        value.orEmpty().split(',').asSequence()
            .mapNotNull { token -> runCatching { URLDecoder.decode(token, UTF8) }.getOrNull() }
            .filter(String::isNotBlank)
            .distinct()
            .take(MAX_ITEMS)
            .toList()

    fun write(keys: List<String>): String? =
        keys.filter(String::isNotBlank).distinct().take(MAX_ITEMS)
            .joinToString(",") { URLEncoder.encode(it, UTF8) }
            .ifEmpty { null }

    fun visible(
        favorites: List<String>,
        available: Set<String>,
        recent: List<String>,
        capacity: Int,
    ): List<String> =
        (favorites.asSequence() + recent.asSequence())
            .filter { it in available }
            .distinct()
            .take(capacity.coerceIn(0, MAX_ITEMS))
            .toList()

    fun move(keys: List<String>, key: String, offset: Int): List<String> {
        val from = keys.indexOf(key)
        if (from < 0) return keys
        val to = (from + offset).coerceIn(keys.indices)
        if (from == to) return keys
        return keys.toMutableList().apply { add(to, removeAt(from)) }
    }
}
