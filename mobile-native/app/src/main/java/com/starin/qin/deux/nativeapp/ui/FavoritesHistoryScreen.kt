package com.starin.qin.deux.nativeapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 14.dp, top = 22.dp, end = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            PageHeading("TASTE MATCH", "我们喜欢的味道", "点亮自己的爱心，两个人都喜欢就会进入共同收藏。")
        }
        if (shared.isNotEmpty()) {
            item {
                HardShadowCard(background = Rose, shadow = Ink, shape = RoundedCornerShape(20.dp), contentPadding = 16.dp) {
                    Column {
                        Text("两个人都点了头", color = Ink, style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                            shared.forEach { TicketChip("♥ ${it.name}") }
                        }
                    }
                }
            }
        }
        items(available, key = { it.id }) { dish ->
            val mine = state.currentMemberId in dish.favoriteMemberIds
            HardShadowCard(
                modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleFavorite(dish) },
                shape = RoundedCornerShape(20.dp),
                shadow = if (dish.favoriteMemberIds.size >= 2) Rose else Ink.copy(alpha = 0.25f),
                contentPadding = 16.dp,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(dish.category, style = MaterialTheme.typography.labelMedium, color = MutedInk)
                        Text(dish.name, style = MaterialTheme.typography.titleLarge)
                        if (dish.description.isNotBlank()) Text(dish.description, color = MutedInk)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        bootstrap.members.filter { it.active }.forEach { member ->
                            AvatarStamp(member.name, member.id in dish.favoriteMemberIds)
                        }
                    }
                    Text(if (mine) "♥" else "♡", color = if (mine) Rose else MutedInk, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(state: DeuxUiState, viewModel: DeuxViewModel, startInRecap: Boolean = false) {
    var recapMode by remember(startInRecap) { mutableStateOf(startInRecap) }
    var memberMenu by remember { mutableStateOf(false) }
    var cloneOrder by remember { mutableStateOf<MealOrder?>(null) }
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 14.dp, top = 22.dp, end = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            PageHeading("MEAL ARCHIVE", if (recapMode) "这个月，我们吃得怎样" else "以前吃过什么", if (recapMode) "把一起吃过的日子，寄成一张月度明信片。" else "按月份翻找，再把喜欢的一顿复刻到未来。")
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
                    HardShadowCard(background = Color.White, shadow = Violet, shape = RoundedCornerShape(28.dp), contentPadding = 0.dp, shadowOffset = 7.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            state.recapCover?.let { bitmap ->
                                Image(bitmap.asImageBitmap(), null, Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)), contentScale = ContentScale.Crop)
                            }
                            Column(
                                Modifier.padding(start = 20.dp, end = 20.dp, top = if (state.recapCover == null) 18.dp else 0.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(recap.month, style = MaterialTheme.typography.labelMedium, color = Violet)
                                Text("${recap.mealDays} 天一起好好吃饭", style = MaterialTheme.typography.headlineMedium, color = Ink)
                                Text("留下 ${recap.orderCount} 份点餐心愿，收藏了 ${recap.memoryCount} 张照片。", color = MutedInk)
                            }
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RecapNumber(recap.sharedFavoriteCount, "共同喜欢")
                                RecapNumber(recap.orderCount, "次点餐")
                                RecapNumber(recap.memoryCount, "张回忆")
                            }
                            if (recap.topItems.isNotEmpty()) {
                                Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                                    Text("本月常驻菜单", color = Violet, fontWeight = FontWeight.Bold)
                                    recap.topItems.forEachIndexed { index, item -> Text("${index + 1}. ${item.name}  ×${item.quantity}", color = Ink, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        } else if (state.history.isEmpty()) {
            item { EmptyInvitation("这个月没有点餐记录，换个月份看看。") }
        } else {
            items(state.history, key = { it.id }) { order ->
                HardShadowCard(shadow = Ink.copy(alpha = 0.18f), shape = RoundedCornerShape(18.dp), contentPadding = 15.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
private fun RowScope.RecapNumber(number: Int, label: String) {
    Column(Modifier.weight(1f).background(Sun, RoundedCornerShape(14.dp)).border(1.5.dp, Ink, RoundedCornerShape(14.dp)).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(number.toString(), style = MaterialTheme.typography.headlineMedium, color = Ink)
        Text(label, color = Ink, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun MonthStepper(month: String, onChange: (String) -> Unit) {
    val current = runCatching { YearMonth.parse(month) }.getOrElse { YearMonth.now() }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { onChange(current.minusMonths(1).toString()) }, modifier = Modifier.size(42.dp), shape = CircleShape, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), border = BorderStroke(2.dp, Ink)) { Text("‹", style = MaterialTheme.typography.titleLarge) }
        TicketChip(month, background = Color.White)
        OutlinedButton(onClick = { onChange(current.plusMonths(1).toString()) }, modifier = Modifier.size(42.dp), shape = CircleShape, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), border = BorderStroke(2.dp, Ink)) { Text("›", style = MaterialTheme.typography.titleLarge) }
    }
}
