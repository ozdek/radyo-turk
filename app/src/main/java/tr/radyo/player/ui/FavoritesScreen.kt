package tr.radyo.player.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.background
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tr.radyo.core.RadioStation
import tr.radyo.player.MainViewModel
import androidx.compose.foundation.lazy.grid.items as gridItems

/** Dragging a row of a list to another place: the row follows the finger, the others make room. */
private class Dragging(private val list: LazyListState) {
    var order by mutableStateOf(emptyList<RadioStation>())
    var key by mutableStateOf<String?>(null)
    private var top by mutableFloatStateOf(0f)

    private fun item(k: Any?) = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == k }
    fun shift(k: String): Float = if (k == key) item(k)?.let { top - it.offset } ?: 0f else 0f

    fun start(k: String) { item(k)?.let { top = it.offset.toFloat(); key = k } }
    fun by(dy: Float) { top += dy; swap() }

    fun swap() {
        val me = item(key) ?: return
        val middle = top + me.size / 2
        val to = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key != me.key && middle >= it.offset && middle < it.offset + it.size } ?: return
        val a = order.indexOfFirst { it.uuid == me.key }
        val b = order.indexOfFirst { it.uuid == to.key }
        if (a < 0 || b < 0) return
        // The list holds on to its first row when rows change places; hold on to the place instead, or it would jump.
        if (me.index == list.firstVisibleItemIndex || to.index == list.firstVisibleItemIndex) list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        order = order.toMutableList().apply { add(b, removeAt(a)) }
    }

    /** How far the list should move by itself this frame: the row is held at one of its ends. */
    fun edge(step: Float): Float {
        val me = item(key) ?: return 0f
        val info = list.layoutInfo
        return when {
            top < info.viewportStartOffset + me.size / 3 -> -step
            top + me.size > info.viewportEndOffset - me.size / 3 -> step
            else -> 0f
        }
    }
}

@Composable
internal fun FavoritesScreen(vm: MainViewModel) {
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val grid by vm.grid.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }
    if (add) AddStationDialog(vm) { add = false }
    Column(Modifier.fillMaxSize()) {
        PageTitle("Favoriler") {
            IconDot(Icons.Rounded.Add, "Kendi radyonu ekle", iconSize = 26.dp) { add = true }
            GridToggle(vm)
        }
        when {
            favs.isEmpty() -> Text("Henüz favori yok. Bir radyonun yanındaki kalbe dokun, burada dursun.", Modifier.padding(16.dp), color = Quiet)
            grid -> LazyVerticalGrid(GridCells.Adaptive(104.dp), contentPadding = PaddingValues(8.dp)) {
                gridItems(favs, key = { it.uuid }) { s -> StationTile(vm, s, canHide = false, queue = favs) }
            }
            else -> SortableFavorites(vm, favs)
        }
    }
}

@Composable
private fun SortableFavorites(vm: MainViewModel, favs: List<RadioStation>) {
    val list = rememberLazyListState()
    val drag = remember(list) { Dragging(list).apply { order = favs } }
    LaunchedEffect(favs) { if (drag.key == null) drag.order = favs }
    val step = with(LocalDensity.current) { 7.dp.toPx() }
    LaunchedEffect(drag.key) {
        while (drag.key != null) {
            withFrameNanos { }
            val d = drag.edge(step)
            if (d != 0f && list.scrollBy(d) != 0f) drag.swap()
        }
    }
    val drop = { drag.key = null; vm.favorites.arrange(drag.order.map { it.uuid }) }
    LazyColumn(state = list, contentPadding = PaddingValues(bottom = 12.dp)) {
        if (favs.size > 1) item(key = "hint") { Text("Sıralamak için tutup sürükle", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Quiet, fontSize = 14.sp) }
        items(drag.order, key = { it.uuid }) { s ->
            val held = drag.key == s.uuid
            Box(
                (if (held) Modifier.zIndex(1f).graphicsLayer { translationY = drag.shift(s.uuid) } else Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null))
                    .pointerInput(s.uuid) {
                        detectDragGesturesAfterLongPress(onDragStart = { drag.start(s.uuid) }, onDragEnd = drop, onDragCancel = drop) { c, d -> c.consume(); drag.by(d.y) }
                    }
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction("Yukarı al") { vm.favorites.move(s.uuid, -1); true },
                            CustomAccessibilityAction("Aşağı al") { vm.favorites.move(s.uuid, 1); true },
                        )
                    },
            ) {
                if (held) Box(
                    Modifier.matchParentSize().padding(horizontal = 6.dp).shadow(10.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                StationRow(vm, s, queue = favs, onClick = { if (drag.key == null) vm.play(s, favs) }) {
                    if (favs.size > 1) Box(
                        Modifier.size(width = 40.dp, height = 48.dp).pointerInput(s.uuid) {
                            detectDragGestures(onDragStart = { drag.start(s.uuid) }, onDragEnd = drop, onDragCancel = drop) { c, d -> c.consume(); drag.by(d.y) }
                        },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.DragHandle, null, tint = Quiet) }
                }
            }
        }
    }
}
