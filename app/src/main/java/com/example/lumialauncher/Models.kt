package com.example.lumialauncher

import androidx.compose.ui.graphics.Color

enum class TileSize(val spanX: Int, val spanY: Int) {
    SMALL(1, 1),
    MEDIUM(2, 2),
    WIDE(4, 2),
    LARGE(4, 4)
}

enum class TileType {
    APP,
    DOCUMENT,
    LIVE_CLOCK,
    LIVE_CALENDAR,
    LIVE_BATTERY,
    LIVE_WEATHER
}

data class Tile(
    val id: String,
    val type: TileType,
    val title: String,
    val size: TileSize = TileSize.MEDIUM,
    val color: Color = Color(0xFF0078D7),
    val packageName: String? = null,
    val documentUri: String? = null,
    val isLive: Boolean = false,
    val subtitle: String? = null
)
