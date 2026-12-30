package com.example.lumialauncher

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

class LauncherViewModel : ViewModel() {
    private val _tiles = MutableStateFlow(
        listOf(
            Tile(id = UUID.randomUUID().toString(), type = TileType.LIVE_CLOCK, title = "Clock", size = TileSize.MEDIUM, color = Color(0xFF0078D7), isLive = true),
            Tile(id = UUID.randomUUID().toString(), type = TileType.LIVE_CALENDAR, title = "Calendar", size = TileSize.MEDIUM, color = Color(0xFFD83B01), isLive = true),
            Tile(id = UUID.randomUUID().toString(), type = TileType.LIVE_BATTERY, title = "Battery", size = TileSize.SMALL, color = Color(0xFF107C10), isLive = true),
            Tile(id = UUID.randomUUID().toString(), type = TileType.LIVE_WEATHER, title = "Weather", size = TileSize.WIDE, color = Color(0xFF00BCF2), isLive = true),
            Tile(id = UUID.randomUUID().toString(), type = TileType.APP, title = "Settings", size = TileSize.SMALL, color = Color(0xFF5C2D91), packageName = "com.android.settings"),
            Tile(id = UUID.randomUUID().toString(), type = TileType.DOCUMENT, title = "Documents", size = TileSize.MEDIUM, color = Color(0xFFE81123), subtitle = "Pin files here")
        )
    )
    val tiles: StateFlow<List<Tile>> = _tiles

    fun addDocumentTile(uri: String, title: String) {
        val newTile = Tile(
            id = UUID.randomUUID().toString(),
            type = TileType.DOCUMENT,
            title = title,
            size = TileSize.MEDIUM,
            color = Color(0xFF0078D7),
            documentUri = uri
        )
        _tiles.value = _tiles.value + newTile
    }

    fun removeTile(id: String) {
        _tiles.value = _tiles.value.filter { it.id != id }
    }

    fun cycleSize(id: String) {
        _tiles.value = _tiles.value.map { tile ->
            if (tile.id == id) {
                val next = when (tile.size) {
                    TileSize.SMALL -> TileSize.MEDIUM
                    TileSize.MEDIUM -> TileSize.WIDE
                    TileSize.WIDE -> TileSize.LARGE
                    TileSize.LARGE -> TileSize.SMALL
                }
                tile.copy(size = next)
            } else tile
        }
    }

    fun moveTile(fromId: String, toId: String) {
        val list = _tiles.value.toMutableList()
        val fromIndex = list.indexOfFirst { it.id == fromId }
        val toIndex = list.indexOfFirst { it.id == toId }
        if (fromIndex >= 0 && toIndex >= 0) {
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            _tiles.value = list
        }
    }
}
