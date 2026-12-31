package com.example.lumialauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private val viewModel: LauncherViewModel by viewModels()

    private val openDocument = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val name = getFileName(it) ?: "Document"
            viewModel.addDocumentTile(it.toString(), name)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LumiaLauncherTheme {
                StartScreen(
                    viewModel = viewModel,
                    onAddDocument = { openDocument.launch(arrayOf("*/*")) }
                )
            }
        }
    }

    private fun getFileName(uri: Uri): String? {
        return contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
        }
    }
}

@Composable
fun LumiaLauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF0078D7),
            background = Color(0xFF1F1F1F),
            surface = Color(0xFF2D2D2D)
        ),
        content = content
    )
}

@Composable
fun StartScreen(viewModel: LauncherViewModel, onAddDocument: () -> Unit) {
    val tiles by viewModel.tiles.collectAsState()
    val context = LocalContext.current
    var isEditMode by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { isEditMode = !isEditMode }) {
                Icon(if (isEditMode) Icons.Default.Check else Icons.Default.Edit, "Edit mode")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().background(Color(0xFF1F1F1F)).padding(padding)) {
            if (isEditMode) {
                Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onAddDocument) {
                        Icon(Icons.Default.Description, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Pin Document")
                    }
                    Button(onClick = { /* Future: app picker */ }) {
                        Icon(Icons.Default.Apps, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Pin App")
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(tiles, key = { it.id }) { tile ->
                    TileItem(
                        tile = tile,
                        isEditMode = isEditMode,
                        onClick = { openTile(context, tile) },
                        onResize = { viewModel.cycleSize(tile.id) },
                        onUnpin = { viewModel.removeTile(tile.id) },
                        onMove = { from, to -> viewModel.moveTile(from, to) }
                    )
                }
            }
        }
    }
}

@Composable
fun TileItem(
    tile: Tile,
    isEditMode: Boolean,
    onClick: () -> Unit,
    onResize: () -> Unit,
    onUnpin: () -> Unit,
    onMove: (String, String) -> Unit
) {
    val spanModifier = when (tile.size) {
        TileSize.SMALL -> Modifier.aspectRatio(1f)
        TileSize.MEDIUM -> Modifier.aspectRatio(1f)
        TileSize.WIDE -> Modifier.aspectRatio(2f)
        TileSize.LARGE -> Modifier.aspectRatio(1f)
    }

    Box(
        modifier = Modifier
            .then(spanModifier)
            .background(tile.color)
            .clickable(enabled = !isEditMode, onClick = onClick)
            .pointerInput(isEditMode) {
                if (isEditMode) {
                    detectDragGesturesAfterLongPress(
                        onDragEnd = { /* extend with real reorder */ }
                    ) { change, _ ->
                        change.consume()
                    }
                }
            }
    ) {
        if (tile.isLive) {
            LiveTileContent(tile)
        } else {
            StaticTileContent(tile)
        }

        if (isEditMode) {
            Row(Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                IconButton(onClick = onResize, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.AspectRatio, "Resize", tint = Color.White)
                }
                IconButton(onClick = onUnpin, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, "Unpin", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun StaticTileContent(tile: Tile) {
    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.Bottom) {
        Text(tile.title, color = Color.White, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        tile.subtitle?.let { Text(it, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp) }
    }
}

@Composable
fun LiveTileContent(tile: Tile) {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            tick++
        }
    }

    AnimatedContent(
        targetState = tick % 2,
        transitionSpec = {
            slideInVertically(tween(600)) { it } togetherWith slideOutVertically(tween(600)) { -it }
        },
        label = "live"
    ) { _ ->
        Column(
            Modifier.fillMaxSize().padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (tile.type) {
                TileType.LIVE_CLOCK -> {
                    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                    Text(time, color = Color.White, fontSize = 32.sp)
                }
                TileType.LIVE_CALENDAR -> {
                    val day = SimpleDateFormat("EEE", Locale.getDefault()).format(Date())
                    val date = SimpleDateFormat("d", Locale.getDefault()).format(Date())
                    Text(day, color = Color.White, fontSize = 16.sp)
                    Text(date, color = Color.White, fontSize = 36.sp)
                }
                TileType.LIVE_BATTERY -> {
                    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                    val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    Text("$level%", color = Color.White, fontSize = 28.sp)
                }
                TileType.LIVE_WEATHER -> {
                    Text("22°", color = Color.White, fontSize = 28.sp)
                    Text("Sunny", color = Color.White, fontSize = 12.sp)
                }
                else -> Text(tile.title, color = Color.White)
            }
            Text(tile.title, color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
        }
    }
}

fun openTile(context: Context, tile: Tile) {
    when (tile.type) {
        TileType.APP -> tile.packageName?.let { pkg ->
            context.packageManager.getLaunchIntentForPackage(pkg)?.let { context.startActivity(it) }
        }
        TileType.DOCUMENT -> tile.documentUri?.let { uriStr ->
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse(uriStr)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try { context.startActivity(intent) } catch (_: Exception) {}
        }
        else -> {}
    }
}
