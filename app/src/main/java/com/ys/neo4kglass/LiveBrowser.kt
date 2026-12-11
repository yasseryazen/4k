package com.ys.neo4kglass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException

private val LiveViolet = Color(0xFFAD7DFF)
private val LiveMuted = Color(0xFFBAC6E0)
private val LiveGold = Color(0xFFF0CC79)
private val LiveLine = Color(0xFFAD9159)

@Composable
internal fun LiveBrowser(
    entries:List<MediaEntry>, info:SectionInfo, categoryId:String, channelKey:String,
    categoryState:LazyListState, channelState:LazyListState, restoreFocus:Boolean,
    onCategory:(String)->Unit, onRestored:()->Unit, onChannel:(MediaEntry)->Unit,
    fetch:(suspend (MediaCategory)->Unit)?, onRetryCatalog:()->Unit
){
    val categories = remember(info.categories, entries) {
        val base = info.categories.ifEmpty {
            entries.filter { it.category.isNotBlank() }.groupBy { it.categoryIds.firstOrNull() ?: it.category }
                .map { (id, group) -> MediaCategory(id, group.first().category) }
        }
        listOf(MediaCategory("", "كل القنوات")) + base.filter { it.id.isNotBlank() }.distinctBy { it.id }
    }
    val counts = remember(entries) {
        val map = mutableMapOf<String, Int>()
        entries.forEach { e ->
            val ids = (e.categoryIds + e.category).filter { it.isNotBlank() }.toSet()
            ids.forEach { id -> map[id] = (map[id] ?: 0) + 1 }
        }
        map
    }
    val numbers = remember(entries) { entries.mapIndexed { i, e -> e.key to (e.number.ifBlank { (i + 1).toString() }) }.toMap() }
    val filtered = remember(entries, categoryId) {
        entries.filter { categoryId.isBlank() || categoryId in it.categoryIds || it.category == categoryId }
    }
    val title = categories.firstOrNull { it.id == categoryId }?.title ?: "القنوات"
    var loading by remember(categoryId) { mutableStateOf(false) }
    var error by remember(categoryId) { mutableStateOf("") }
    var retry by remember(categoryId) { mutableIntStateOf(0) }
    var focusedChannel by remember(categoryId) { mutableStateOf<MediaEntry?>(null) }
    val currentFetch by rememberUpdatedState(fetch)
    LaunchedEffect(categoryId, retry) {
        val c = info.categories.firstOrNull { it.id == categoryId }
        val load = currentFetch
        if (c != null && load != null && categoryId !in info.loadedIds && (info.partial || filtered.isEmpty() || retry > 0)) {
            loading = true; error = ""
            try { load(c) } catch (e: CancellationException) { throw e } catch (_: Exception) { error = "تعذر جلب القنوات" } finally { loading = false }
        }
    }
    val initialCategoryFocus = remember { !restoreFocus }
    val categoryFocus = remember { FocusRequester() }
    val channelFocus = remember { FocusRequester() }
    LaunchedEffect(restoreFocus, channelKey, filtered) {
        if (restoreFocus) {
            val index = filtered.indexOfFirst { it.key == channelKey }
            if (index >= 0) channelState.scrollToItem(index) else if (!loading) onRestored()
        }
    }
    // The visual order is always categories, channels, then optional information.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val showInfo = maxWidth >= 760.dp
            val rowHeight = (maxHeight / 11.5f).coerceIn(34.dp, 55.dp)
            val titleSize = if (maxWidth < 520.dp) 12.sp else 14.sp
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("القنوات المباشرة", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 19.sp)
                    Spacer(Modifier.weight(1f))
                    Text(if (info.partial && categoryId !in info.loadedIds) "${filtered.size} محمّلة" else "${filtered.size} قناة", color = LiveMuted, fontSize = 12.sp)
                }
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    LivePanel("الفئات", Modifier.weight(if (showInfo) .34f else .43f)) {
                        if (info.categories.isEmpty() && entries.isEmpty()) {
                            Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(info.note.ifBlank { "لم تصل قائمة الفئات من الخادم." }, color = LiveMuted, fontSize = 12.sp)
                                Text("إعادة جلب الفئات", color = LiveGold, fontSize = 13.sp, modifier = Modifier.clickable { onRetryCatalog() })
                            }
                        }
                        LazyColumn(state = categoryState, modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            items(categories, key = { it.id }) { c ->
                                val active = c.id == categoryId
                                val focusModifier = if (active) Modifier.focusRequester(categoryFocus) else Modifier
                                if (active && initialCategoryFocus && !restoreFocus) {
                                    LaunchedEffect(Unit) { withFrameNanos {}; runCatching { categoryFocus.requestFocus() } }
                                }
                                val count = if (c.id.isBlank()) entries.size else counts[c.id] ?: 0
                                val unknown = info.partial && c.id !in info.loadedIds
                                val countLabel = if (unknown) { if (count == 0) "—" else "$count+" } else count.toString()
                                LiveListItem(c.title, c.image, active, focusModifier, category = true, trailing = countLabel, height = rowHeight, titleSize = titleSize) { onCategory(c.id) }
                            }
                        }
                    }
                    LivePanel(title, Modifier.weight(if (showInfo) .40f else .57f)) {
                        if (loading) Row(Modifier.padding(5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CircularProgressIndicator(Modifier.size(17.dp)); Text("جلب القنوات...", fontSize = 12.sp, color = LiveMuted)
                        }
                        if (error.isNotBlank()) LiveListItem("$error · إعادة المحاولة", "", false, height = rowHeight, titleSize = titleSize) { retry++ }
                        if (filtered.isEmpty() && !loading) Text(if (entries.isEmpty() && info.categories.isEmpty()) "تعذر تحميل القنوات. راجع رسالة الفئات في العمود الأيسر." else "لا توجد قنوات محمّلة في هذه الفئة بعد.", color = LiveMuted, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
                        LazyColumn(state = channelState, modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            items(filtered, key = { it.key }) { e ->
                                val active = e.key == channelKey
                                val focusModifier = if (active) Modifier.focusRequester(channelFocus) else Modifier
                                if (active && restoreFocus) {
                                    LaunchedEffect(Unit) { withFrameNanos {}; runCatching { channelFocus.requestFocus() }; onRestored() }
                                }
                                LiveListItem(e.title, e.image, active, focusModifier, number = numbers[e.key].orEmpty(), height = rowHeight, titleSize = titleSize, onFocused = { focusedChannel = e }) { onChannel(e) }
                            }
                        }
                    }
                    if (showInfo) {
                        val current = focusedChannel ?: filtered.firstOrNull { it.key == channelKey } ?: filtered.firstOrNull()
                        LivePanel("معلومات القناة", Modifier.weight(.26f)) {
                            Box(Modifier.fillMaxWidth().aspectRatio(16f/9f).background(Color(0xFF0C141E)), contentAlignment = Alignment.Center) {
                                if (current != null) LiveLogo(current.image, false, Modifier.fillMaxSize().padding(18.dp))
                                else Text("TV", color = LiveMuted, fontSize = 28.sp)
                            }
                            Text(current?.title ?: title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(8.dp))
                            Text("اختر القناة للتشغيل المباشر", color = LiveMuted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LivePanel(title:String, modifier:Modifier, content:@Composable ColumnScope.()->Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.fillMaxHeight().clip(shape)
        .background(Brush.verticalGradient(listOf(Color(0xD91A2940), Color(0xE609101C), Color(0xD91B2135))))
        .border(1.dp, LiveLine.copy(alpha = .68f), shape).padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = LiveGold, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
        content()
    }
}

@Composable
private fun LiveLogo(image:String, category:Boolean, modifier:Modifier) {
    var artFailed by remember(image) { mutableStateOf(false) }
    Box(modifier.clip(RoundedCornerShape(3.dp)), contentAlignment = Alignment.Center) {
        Text(if (category) "▦" else "▣", color = LiveMuted, fontSize = 17.sp)
        if (image.isNotBlank() && !artFailed) AsyncImage(model = image, contentDescription = null, modifier = Modifier.fillMaxSize().background(Color(0xFF121D29)), contentScale = ContentScale.Fit, onError = { artFailed = true })
    }
}

@Composable
private fun LiveListItem(title:String, image:String, selected:Boolean, modifier:Modifier = Modifier,
                         category:Boolean = false, number:String = "", trailing:String = "",
                         height:androidx.compose.ui.unit.Dp, titleSize:androidx.compose.ui.unit.TextUnit,
                         onFocused:()->Unit = {}, action:()->Unit) {
    var focused by remember { mutableStateOf(false) }
    val active = selected || focused
    val color = if (active) LiveGold else Color.White
    val shape = RoundedCornerShape(7.dp)
    Row(modifier.fillMaxWidth().height(height).onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocused() }
        .clip(shape)
        .background(Brush.horizontalGradient(if (active) listOf(Color(0xFF3A3540), Color(0xFF27263B), Color(0xFF332E2A)) else listOf(Color(0xB3101E22), Color(0xB3141F29))))
        .border(if (focused) 2.dp else 1.dp, if (focused) LiveGold else if (selected) LiveViolet else Color(0xFF263747), shape)
        .clickable(onClick = action).padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!category && number.isNotBlank()) Text(number, color = color, fontSize = titleSize, modifier = Modifier.widthIn(min = 31.dp), maxLines = 1)
        LiveLogo(image, category, Modifier.size(if (category) 22.dp else 30.dp))
        Text(title, color = color, fontSize = titleSize, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (category) Text(trailing, color = color, fontSize = titleSize, modifier = Modifier.widthIn(min = 22.dp), maxLines = 1)
    }
}
