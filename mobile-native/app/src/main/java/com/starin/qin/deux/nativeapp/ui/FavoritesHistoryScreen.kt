package com.starin.qin.deux.nativeapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.starin.qin.deux.nativeapp.data.MealOrder
import com.starin.qin.deux.nativeapp.ui.theme.Ink
import com.starin.qin.deux.nativeapp.ui.theme.Line
import com.starin.qin.deux.nativeapp.ui.theme.Mist
import com.starin.qin.deux.nativeapp.ui.theme.MutedInk
import com.starin.qin.deux.nativeapp.ui.theme.Rose
import com.starin.qin.deux.nativeapp.ui.theme.Sun
import com.starin.qin.deux.nativeapp.ui.theme.Violet
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun FavoritesScreen(state: DeuxUiState, viewModel: DeuxViewModel) {
    val bootstrap = state.bootstrap ?: return
    val available = bootstrap.menu.filter { it.available }
    val shared = available.filter { it.favoriteMemberIds.size >= 2 }
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("TASTE MATCH", style = MaterialTheme.typography.labelMedium, color = Violet)
            Text("我们喜欢的味道", style = MaterialTheme.typography.headlineMedium)
            Text("点亮自己的爱心，两个人都喜欢就会进入共同收藏。", color = MutedInk)
        }
        if (shared.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Ink), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("共同喜欢", color = Sun, style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            shared.forEach { Text("♥ ${it.name}", color = Color.White, modifier = Modifier.padding(vertical = 5.dp)) }
                        }
                    }
                }
            }
        }
        items(available, key = { it.id }) { dish ->
            val mine = state.currentMemberId in dish.favoriteMemberIds
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, if (dish.favoriteMemberIds.size >= 2) Rose else Line),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                onClick = { viewModel.toggleFavorite(dish) },
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(dish.category, style = MaterialTheme.typography.labelMedium, color = MutedInk)
                        Text(dish.name, style = MaterialTheme.typography.titleLarge)
                        if (dish.description.isNotBlank()) Text(dish.description, color = MutedInk)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        bootstrap.members.filter { it.active }.forEach { member ->
                            Box(
                                Modifier.size(30.dp).clip(CircleShape).background(if (member.id in dish.favoriteMemberIds) Violet else Line),
                                contentAlignment = Alignment.Center,
                            ) { Text(member.name.take(1), color = Color.White) }
                        }
                    }
                    Text(if (mine) " ♥" else " ♡", color = if (mine) Rose else MutedInk, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(state: DeuxUiState, viewModel: DeuxViewModel) {
    var recapMode by remember { mutableStateOf(false) }
    var memberMenu by remember { mutableStateOf(false) }
    var cloneOrder by remember { mutableStateOf<MealOrder?>(null) }
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("MEAL ARCHIVE", style = MaterialTheme.typography.labelMedium, color = Violet)
            Text(if (recapMode) "这个月，我们吃得怎样" else "以前吃过什么", style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !recapMode, onClick = { recapMode = false; viewModel.loadHistory() }, label = { Text("点餐历史") })
                FilterChip(selected = recapMode, onClick = { recapMode = true; viewModel.loadRecap() }, label = { Text("月度明信片") })
            }
        }
        item {
            MonthStepper(
                month = if (recapMode) state.recapMonth else state.historyMonth,
                onChange = { if (recapMode) viewModel.setRecapMonth(it) else viewModel.setHistoryMonth(it) },
            )
            if (!recapMode) {
                Box {
                    OutlinedButton(onClick = { memberMenu = true }) {
                        Text(state.bootstrap?.members?.find { it.id == state.historyMemberId }?.name ?: "全部成员")
                    }
                    DropdownMenu(expanded = memberMenu, onDismissRequest = { memberMenu = false }) {
                        DropdownMenuItem(text = { Text("全部成员") }, onClick = { viewModel.setHistoryMember(null); memberMenu = false })
                        state.bootstrap?.members.orEmpty().forEach { member ->
                            DropdownMenuItem(text = { Text(member.name) }, onClick = { viewModel.setHistoryMember(member.id); memberMenu = false })
                        }
                    }
                }
            }
        }
        if (recapMode) {
            state.recap?.let { recap ->
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Ink), shape = RoundedCornerShape(28.dp)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            state.recapCover?.let { bitmap ->
                                Image(bitmap.asImageBitmap(), null, Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop)
                            }
                            Text(recap.month, style = MaterialTheme.typography.labelMedium, color = Sun)
                            Text("${recap.mealDays} 天一起好好吃饭", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text("留下 ${recap.orderCount} 份点餐心愿，收藏了 ${recap.memoryCount} 张照片。", color = Color.White.copy(alpha = 0.75f))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                RecapNumber(recap.sharedFavoriteCount, "共同喜欢")
                                RecapNumber(recap.orderCount, "次点餐")
                                RecapNumber(recap.memoryCount, "张回忆")
                            }
                            if (recap.topItems.isNotEmpty()) {
                                Text("本月常驻菜单", color = Sun, fontWeight = FontWeight.Bold)
                                recap.topItems.forEachIndexed { index, item -> Text("${index + 1}. ${item.name}  ×${item.quantity}", color = Color.White) }
                            }
                        }
                    }
                }
            }
        } else if (state.history.isEmpty()) {
            item { EmptyInvitation("这个月没有点餐记录，换个月份看看。") }
        } else {
            items(state.history, key = { it.id }) { order ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, Line)) {
                    Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.width(58.dp)) {
                            Text(order.orderDate.takeLast(5).replace('-', '/'), style = MaterialTheme.typography.labelMedium, color = Violet)
                            Text(order.mealType, color = MutedInk)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(order.member, fontWeight = FontWeight.Bold)
                            Text(order.items.joinToString(" · ") { "${it.name}${if (it.quantity > 1) "×${it.quantity}" else ""}" })
                            if (order.note.isNotBlank()) Text("“${order.note}”", color = MutedInk)
                        }
                        TextButton(onClick = { cloneOrder = order }) { Text("复刻") }
                    }
                }
            }
        }
    }
    cloneOrder?.let { order ->
        CloneOrderDialog(order, onDismiss = { cloneOrder = null }) { target ->
            viewModel.cloneOrder(order.id, target)
            cloneOrder = null
        }
    }
}

@Composable
private fun RecapNumber(number: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(number.toString(), style = MaterialTheme.typography.headlineMedium, color = Rose)
        Text(label, color = Color.White.copy(alpha = 0.72f), textAlign = TextAlign.Center)
    }
}

@Composable
fun MonthStepper(month: String, onChange: (String) -> Unit) {
    val current = runCatching { YearMonth.parse(month) }.getOrElse { YearMonth.now() }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { onChange(current.minusMonths(1).toString()) }) { Text("←") }
        Text(month, style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = { onChange(current.plusMonths(1).toString()) }) { Text("→") }
    }
}

@Composable
fun EmptyInvitation(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Mist), shape = RoundedCornerShape(22.dp)) {
        Text(text, modifier = Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center, color = MutedInk)
    }
}
