package dev.omalauncher.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DockFavoritesTest {
    @Test
    fun savedKeysRestoreInOrderAcrossCatalogChanges() {
        val keys = listOf("a:com.example/.Main@10", "o:Заметки, дела + 100%.owl", "l:files")
        val stored = DockFavorites.write(keys)
        assertEquals(keys, DockFavorites.read(stored))
        assertEquals(listOf(keys[0], keys[2]), DockFavorites.visible(DockFavorites.read(stored), setOf(keys[0], keys[2]), emptyList(), 3))
        assertEquals(keys, DockFavorites.read(stored))
    }

    @Test
    fun malformedEntriesDoNotDisplaceValidFavorites() {
        assertEquals(listOf("a:first", "a:second"), DockFavorites.read(",a:first,%GG,a:first,a:second,,"))
        assertNull(DockFavorites.write(listOf("", " ")))
    }

    @Test
    fun recommendationsFillOnlyAvailableSlots() {
        val favorites = listOf("pinned", "missing", "third")
        val available = setOf("pinned", "third", "recent", "other")
        assertEquals(listOf("pinned", "third", "recent"), DockFavorites.visible(favorites, available, listOf("missing", "pinned", "recent", "other"), 3))
        assertEquals(listOf("pinned", "third"), DockFavorites.visible(favorites, available, emptyList(), 3))
    }

    @Test
    fun reorderPreservesAllFavoritesAndIgnoresUnknownKeys() {
        val original = listOf("first", "second", "third")
        assertEquals(listOf("first", "third", "second"), DockFavorites.move(original, "second", 1))
        assertEquals(listOf("second", "first", "third"), DockFavorites.move(original, "second", -1))
        assertEquals(original, DockFavorites.move(original, "missing", 1))
        assertEquals(original, DockFavorites.move(original, "first", -1))
    }

    @Test
    fun narrowDockDoesNotChangeSavedCapacityOrOrder() {
        val keys = (1..9).map(Int::toString)
        val saved = DockFavorites.read(DockFavorites.write(keys))
        assertEquals(keys.take(7), saved)
        assertEquals(saved.take(2), DockFavorites.visible(saved, keys.toSet(), emptyList(), 2))
        assertEquals(saved, DockFavorites.visible(saved, keys.toSet(), emptyList(), 7))
    }
}
