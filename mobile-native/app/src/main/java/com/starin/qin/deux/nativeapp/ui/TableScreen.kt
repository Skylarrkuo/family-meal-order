package com.starin.qin.deux.nativeapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.starin.qin.deux.nativeapp.data.DraftDish
import com.starin.qin.deux.nativeapp.data.MealGroup
import com.starin.qin.deux.nativeapp.data.MealOrder
import com.starin.qin.deux.nativeapp.data.OrderDraft
import com.starin.qin.deux.nativeapp.ui.theme.Ink
import com.starin.qin.deux.nativeapp.ui.theme.Line
import com.starin.qin.deux.nativeapp.ui.theme.Mist
import com.starin.qin.deux.nativeapp.ui.theme.MutedInk
import com.starin.qin.deux.nativeapp.ui.theme.Rose
import com.starin.qin.deux.nativeapp.ui.theme.Sun
import com.starin.qin.deux.nativeapp.ui.theme.Violet
import java.time.LocalDate

@Composable
fun TableScreen(state: DeuxUiState, viewModel: DeuxViewModel, onOpenHistory: () -> Unit) {
    val bootstrap = state.bootstrap ?: return
    var editorMeal by remember { mutableStateOf<String?>(null) }
    var editingOrder by remember { mutableStateOf<MealOrder?>(null) }
    var seededItems by remember { mutableStateOf<List<DraftDish>>(emptyList()) }
    var cloneOrder by remember { mutableStateOf<MealOrder?>(null) }
    var deleteOrder by remember { mutableStateOf<MealOrder?>(null) }

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 14.dp, top = 18.dp, end = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            DateMemberHeader(state, viewModel, onOpenHistory)
        }
        item {
            InspirationCard(
                state = state,
                onRecommend = viewModel::loadRecommendations,
                onUse = {
                    seededItems = state.recommendations.map { DraftDish(it.id, it.name) }
                    editorMeal = "晚餐"
                },
            )
        }
        items(bootstrap.meals, key = { it.mealType }) { meal ->
            MealBoard(
                meal = meal,
                state = state,
                onNewOrder = { seededItems = emptyList(); editorMeal = meal.mealType },
                onEdit = { editingOrder = it; editorMeal = it.mealType },
                onClone = { cloneOrder = it },
                onDelete = { deleteOrder = it },
                onConfirm = { viewModel.toggleConfirmation(meal.mealType) },
                onNotify = { viewModel.sendNotification(meal.mealType) },
            )
        }
    }

    editorMeal?.let { mealType ->
        OrderEditorDialog(
            state = state,
            mealType = mealType,
            editingOrder = editingOrder,
            seededItems = seededItems,
            onDismiss = { editorMeal = null; editingOrder = null; seededItems = emptyList() },
            onSave = { draft, id ->
                viewModel.saveOrder(draft, id)
                editorMeal = null; editingOrder = null; seededItems = emptyList()
            },
        )
    }
    cloneOrder?.let { order ->
        CloneOrderDialog(order, onDismiss = { cloneOrder = null }) { target ->
            viewModel.cloneOrder(order.id, target)
            cloneOrder = null
        }
    }
    deleteOrder?.let { order ->
        ConfirmDialog(
            title = "删除这条点餐？",
            message = "${order.member}的${order.mealType}会从餐桌移除。",
            confirmLabel = "删除",
            onDismiss = { deleteOrder = null },
            onConfirm = { viewModel.deleteOrder(order.id); deleteOrder = null },
        )
    }
}

@Composable
private fun DateMemberHeader(state: DeuxUiState, viewModel: DeuxViewModel, onOpenHistory: () -> Unit) {
    val isToday = state.selectedDate == state.config?.serverDate
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { viewModel.shiftDate(-1) }, shape = CircleShape, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), modifier = Modifier.size(44.dp), border = BorderStroke(2.dp, Ink)) { Text("‹", style = MaterialTheme.typography.titleLarge) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (isToday) "今天" else "计划日", style = MaterialTheme.typography.labelMedium, color = Violet)
                Text(state.selectedDate, style = MaterialTheme.typography.headlineMedium, color = Ink)
                if (!isToday) {
                    TextButton(onClick = { viewModel.selectDate(state.config?.serverDate ?: LocalDate.now().toString()) }) { Text("回到今天", fontWeight = FontWeight.ExtraBold) }
                }
            }
            OutlinedButton(onClick = { viewModel.shiftDate(1) }, shape = CircleShape, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), modifier = Modifier.size(44.dp), border = BorderStroke(2.dp, Ink)) { Text("›", style = MaterialTheme.typography.titleLarge) }
        }
        TextButton(onClick = onOpenHistory) { Text("翻翻以前吃过什么 →", fontWeight = FontWeight.ExtraBold) }
    }
}

@Composable
private fun InspirationCard(state: DeuxUiState, onRecommend: () -> Unit, onUse: () -> Unit) {
    HardShadowCard(
        modifier = Modifier.fillMaxWidth(),
        background = Sun,
        shadow = Ink,
        shape = RoundedCornerShape(26.dp),
        contentPadding = 20.dp,
    ) {
        Column {
            Text("今晚灵感", style = MaterialTheme.typography.labelMedium, color = Violet)
            Text("别纠结，交给餐桌", style = MaterialTheme.typography.titleLarge, color = Ink)
            Text("偏爱共同收藏，也会避开最近常吃的菜。", color = Ink.copy(alpha = 0.75f))
            Spacer(Modifier.height(14.dp))
            if (state.recommendations.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.recommendations.forEach { item ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.5.dp, Ink), shape = RoundedCornerShape(10.dp)) {
                            Column(Modifier.padding(12.dp)) {
                                Text(item.name, color = Ink, fontWeight = FontWeight.Bold)
                                Text(if (item.recentlyEaten) "最近吃过" else "久违了", color = MutedInk)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DeuxPrimaryButton(if (state.recommendations.isEmpty()) "帮我们选" else "换一组", onRecommend, color = Ink)
                if (state.recommendations.isNotEmpty()) DeuxPrimaryButton("就吃这组", onUse, color = Rose)
            }
        }
    }
}

@Composable
private fun MealBoard(
    meal: MealGroup,
    state: DeuxUiState,
    onNewOrder: () -> Unit,
    onEdit: (MealOrder) -> Unit,
    onClone: (MealOrder) -> Unit,
    onDelete: (MealOrder) -> Unit,
    onConfirm: () -> Unit,
    onNotify: () -> Unit,
) {
    val plan = state.bootstrap?.plans?.find { it.mealType == meal.mealType }
    val members = state.bootstrap?.members?.filter { it.active }.orEmpty()
    HardShadowCard(
        background = Color.White,
        shadow = when (meal.mealType) { "早餐" -> Sun; "晚餐" -> Rose; else -> Violet },
        shape = RoundedCornerShape(26.dp),
        contentPadding = 0.dp,
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(if (meal.mealType == "晚餐") Rose else Violet))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(meal.mealType, style = MaterialTheme.typography.titleLarge)
                    Text(if (meal.orders.isEmpty()) "还没有人点餐" else "${meal.orders.size} 份心愿", color = MutedInk)
                }
                DeuxPrimaryButton("＋ 点餐", onNewOrder)
            }
            if (meal.items.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().background(Mist.copy(alpha = 0.75f), RoundedCornerShape(14.dp)).padding(12.dp)) {
                    Text("合起来要准备", style = MaterialTheme.typography.labelMedium, color = Violet, modifier = Modifier.padding(bottom = 7.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        meal.items.forEach { TicketChip("${it.name} ×${it.quantity}") }
                    }
                }
            }
            meal.orders.forEach { order ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF7)), border = BorderStroke(1.5.dp, Ink), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Row {
                            Text(order.member, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            TicketChip(when (order.status) { "sent" -> "已通知"; "partial" -> "部分通知"; else -> "待通知" }, background = if (order.status == "sent") com.starin.qin.deux.nativeapp.ui.theme.Mint else Sun)
                        }
                        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            order.items.forEach { TicketChip("${it.name}${if (it.quantity > 1) " ×${it.quantity}" else ""}", background = Mist) }
                        }
                        if (order.note.isNotBlank()) Text("“${order.note}”", color = MutedInk)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { onEdit(order) }) { Text("编辑") }
                            TextButton(onClick = { onClone(order) }) { Text("复刻") }
                            TextButton(onClick = { onDelete(order) }) { Text("删除", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            if (meal.orders.isNotEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = if (plan?.status == "confirmed") Color(0xFFD1FAE5) else Color(0xFFF8FAFC)), border = BorderStroke(1.5.dp, Ink), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (plan?.status == "confirmed") "这顿饭，说定了" else "等两个人都点头", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                members.forEach { member ->
                                    AvatarStamp(member.name, member.id in plan?.confirmedMemberIds.orEmpty())
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onNotify) { Text("发微信通知") }
                            DeuxPrimaryButton(if (state.currentMemberId in plan?.confirmedMemberIds.orEmpty()) "撤回确认" else "我确认", onConfirm, color = if (plan?.status == "confirmed") Ink else Violet)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderEditorDialog(
    state: DeuxUiState,
    mealType: String,
    editingOrder: MealOrder?,
    seededItems: List<DraftDish>,
    onDismiss: () -> Unit,
    onSave: (OrderDraft, Int?) -> Unit,
) {
    val bootstrap = state.bootstrap ?: return
    var memberId by remember(editingOrder) { mutableIntStateOf(editingOrder?.memberId ?: state.currentMemberId ?: bootstrap.members.firstOrNull { it.active }?.id ?: 0) }
    var selectedMeal by remember(editingOrder) { mutableStateOf(editingOrder?.mealType ?: mealType) }
    var note by remember(editingOrder) { mutableStateOf(editingOrder?.note.orEmpty()) }
    var customName by remember { mutableStateOf("") }
    val draftItems = remember(editingOrder, seededItems) {
        mutableStateListOf<DraftDish>().apply {
            addAll(editingOrder?.items?.map { DraftDish(it.menuItemId, it.name, it.quantity) } ?: seededItems)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editingOrder == null) "把心愿放上餐桌" else "编辑点餐") },
        text = {
            LazyColumn(Modifier.heightIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text("点餐人", fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        bootstrap.members.filter { it.active || it.id == memberId }.forEach { member ->
                            FilterChip(selected = memberId == member.id, onClick = { memberId = member.id }, label = { Text(member.name) })
                        }
                    }
                    Text("餐次", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("早餐", "午餐", "晚餐").forEach { value ->
                            FilterChip(selected = selectedMeal == value, onClick = { selectedMeal = value }, label = { Text(value) })
                        }
                    }
                }
                items(bootstrap.menu.filter { it.available }, key = { it.id }) { dish ->
                    val index = draftItems.indexOfFirst { it.menuItemId == dish.id }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                            if (index >= 0) draftItems.removeAt(index) else draftItems.add(DraftDish(dish.id, dish.name))
                        }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(dish.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (index >= 0) {
                            TextButton(onClick = { val old = draftItems[index]; if (old.quantity > 1) draftItems[index] = old.copy(quantity = old.quantity - 1) }) { Text("−") }
                            Text("${draftItems[index].quantity}")
                            TextButton(onClick = { val old = draftItems[index]; draftItems[index] = old.copy(quantity = old.quantity + 1) }) { Text("＋") }
                        } else Text("添加", color = Violet)
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(customName, { customName = it }, label = { Text("自定义菜品") }, modifier = Modifier.weight(1f), singleLine = true)
                        TextButton(onClick = { if (customName.isNotBlank()) { draftItems.add(DraftDish(name = customName.trim())); customName = "" } }) { Text("加入") }
                    }
                    if (draftItems.any { it.menuItemId == null }) Text("自定义：${draftItems.filter { it.menuItemId == null }.joinToString { it.name }}", color = MutedInk)
                    OutlinedTextField(note, { note = it }, label = { Text("备注") }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                enabled = memberId > 0 && draftItems.isNotEmpty(),
                onClick = { onSave(OrderDraft(memberId, selectedMeal, state.selectedDate, note, draftItems.toList()), editingOrder?.id) },
            ) { Text("保存点餐") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        shape = RoundedCornerShape(26.dp),
        containerColor = com.starin.qin.deux.nativeapp.ui.theme.Canvas,
        tonalElevation = 0.dp,
    )
}

@Composable
fun CloneOrderDialog(order: MealOrder, onDismiss: () -> Unit, onClone: (String) -> Unit) {
    var target by remember { mutableStateOf(LocalDate.parse(order.orderDate).plusDays(1).toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("复刻这顿饭") },
        text = { OutlinedTextField(target, { target = it }, label = { Text("目标日期 YYYY-MM-DD") }) },
        confirmButton = { Button(onClick = { if (runCatching { LocalDate.parse(target) }.isSuccess) onClone(target) }) { Text("复刻") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        shape = RoundedCornerShape(24.dp),
        containerColor = com.starin.qin.deux.nativeapp.ui.theme.Canvas,
        tonalElevation = 0.dp,
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { Button(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        shape = RoundedCornerShape(24.dp),
        containerColor = com.starin.qin.deux.nativeapp.ui.theme.Canvas,
        tonalElevation = 0.dp,
    )
}
