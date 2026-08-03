package com.starin.qin.deux.nativeapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.starin.qin.deux.nativeapp.data.CustomTail
import com.starin.qin.deux.nativeapp.data.Member
import com.starin.qin.deux.nativeapp.data.MenuDish
import com.starin.qin.deux.nativeapp.ui.theme.Line
import com.starin.qin.deux.nativeapp.ui.theme.Ink
import com.starin.qin.deux.nativeapp.ui.theme.Mint
import com.starin.qin.deux.nativeapp.ui.theme.Mist
import com.starin.qin.deux.nativeapp.ui.theme.MutedInk
import com.starin.qin.deux.nativeapp.ui.theme.Rose
import com.starin.qin.deux.nativeapp.ui.theme.Sun
import com.starin.qin.deux.nativeapp.ui.theme.Violet

@Composable
fun SettingsScreen(state: DeuxUiState, viewModel: DeuxViewModel) {
    var memberEditor by remember { mutableStateOf<Member?>(null) }
    var addMember by remember { mutableStateOf(false) }
    var dishEditor by remember { mutableStateOf<MenuDish?>(null) }
    var addDish by remember { mutableStateOf(false) }
    var addTail by remember { mutableStateOf(false) }
    var deleteTail by remember { mutableStateOf<CustomTail?>(null) }
    val bootstrap = state.bootstrap ?: return

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 14.dp, top = 22.dp, end = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeading("TABLE SETTINGS", "餐桌设置", "座位、菜单和通知寄语都在这里整理。")
        }
        item {
            val ready = state.settingsStatus?.wechatConfigured == true
            HardShadowCard(background = if (ready) Color(0xFFD1FAE5) else Sun, shadow = Ink, shape = RoundedCornerShape(18.dp), contentPadding = 16.dp) {
                Column {
                    Text(if (ready) "微信通知已就绪" else "微信通知尚未配置", fontWeight = FontWeight.Bold)
                    Text(if (ready) "可以从餐桌按餐次发送通知。" else "在服务端环境变量中补齐微信公众号配置。", color = MutedInk)
                    Text("HTTPS Cookie：${if (state.settingsStatus?.httpsCookie == true) "安全" else "未启用"} · 上传上限 ${state.settingsStatus?.uploadLimitMb ?: 8} MB", color = MutedInk)
                }
            }
        }
        item {
            SettingsSectionHeader("座位与通知", "添加成员") { addMember = true }
        }
        items(bootstrap.members, key = { "member-${it.id}" }) { member ->
            Card(border = BorderStroke(1.5.dp, Ink), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(member.name, fontWeight = FontWeight.Bold)
                        Text(if (member.wechatOpenId.isBlank()) "未绑定 OpenID" else "已绑定微信", color = MutedInk)
                    }
                    Text(if (member.active) "在席" else "停用", color = Violet)
                    TextButton(onClick = { memberEditor = member }) { Text("编辑") }
                    Switch(checked = member.active, onCheckedChange = { viewModel.updateMember(member.copy(active = it, notify = if (it) member.notify else false)) })
                }
            }
        }
        item { SettingsSectionHeader("菜单", "添加菜品") { addDish = true } }
        items(bootstrap.menu, key = { "dish-${it.id}" }) { dish ->
            Card(border = BorderStroke(1.5.dp, Ink), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(dish.name, fontWeight = FontWeight.Bold)
                        Text("${dish.category}${dish.description.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()}", color = MutedInk)
                    }
                    TextButton(onClick = { dishEditor = dish }) { Text("编辑") }
                    Switch(checked = dish.available, onCheckedChange = { viewModel.updateMenuDish(dish.copy(available = it)) })
                }
            }
        }
        item { SettingsSectionHeader("温馨寄语", "添加寄语") { addTail = true } }
        if (state.tails.isEmpty()) item { EmptyInvitation("还没有自定义寄语，通知会使用内置文案。") }
        items(state.tails, key = { "tail-${it.id}" }) { tail ->
            Card(border = BorderStroke(1.5.dp, Ink), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Rose.copy(alpha = 0.12f))) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("♥ ${tail.content}", modifier = Modifier.weight(1f))
                    Switch(checked = tail.enabled, onCheckedChange = { viewModel.toggleTail(tail) })
                    TextButton(onClick = { deleteTail = tail }) { Text("删除", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = viewModel::logout, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(999.dp), border = BorderStroke(2.dp, Ink)) { Text("退出登录", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.ExtraBold) }
        }
    }

    if (addMember) TextInputDialog("添加成员", "昵称", onDismiss = { addMember = false }) {
        viewModel.addMember(it); addMember = false
    }
    memberEditor?.let { member -> MemberEditorDialog(member, onDismiss = { memberEditor = null }) {
        viewModel.updateMember(it); memberEditor = null
    } }
    if (addDish) DishEditorDialog(null, onDismiss = { addDish = false }) { name, category, _ ->
        viewModel.addMenuDish(name, category); addDish = false
    }
    dishEditor?.let { dish -> DishEditorDialog(dish, onDismiss = { dishEditor = null }) { name, category, description ->
        viewModel.updateMenuDish(dish.copy(name = name, category = category, description = description)); dishEditor = null
    } }
    if (addTail) TextInputDialog("添加温馨寄语", "写一句只属于你们的话", onDismiss = { addTail = false }) {
        viewModel.addTail(it); addTail = false
    }
    deleteTail?.let { tail -> ConfirmDialog(
        title = "删除这条寄语？", message = tail.content, confirmLabel = "删除",
        onDismiss = { deleteTail = null }, onConfirm = { viewModel.deleteTail(tail.id); deleteTail = null },
    ) }
}

@Composable
private fun SettingsSectionHeader(title: String, action: String, onAction: () -> Unit) {
    SettingsHeader(title, action, onAction)
}

@Composable
private fun TextInputDialog(title: String, label: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(value, { value = it }, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp), colors = DeuxFieldColors) },
        confirmButton = { Button(onClick = { onSave(value.trim()) }, enabled = value.isNotBlank()) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        shape = RoundedCornerShape(24.dp),
        containerColor = com.starin.qin.deux.nativeapp.ui.theme.Canvas,
        tonalElevation = 0.dp,
    )
}

@Composable
private fun MemberEditorDialog(member: Member, onDismiss: () -> Unit, onSave: (Member) -> Unit) {
    var name by remember { mutableStateOf(member.name) }
    var openId by remember { mutableStateOf(member.wechatOpenId) }
    var notify by remember { mutableStateOf(member.notify) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑成员") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("昵称") }, shape = RoundedCornerShape(13.dp), colors = DeuxFieldColors)
                OutlinedTextField(openId, { openId = it }, label = { Text("微信 OpenID（可选）") }, shape = RoundedCornerShape(13.dp), colors = DeuxFieldColors)
                Row(verticalAlignment = Alignment.CenterVertically) { Text("接收通知", Modifier.weight(1f)); Switch(notify, { notify = it }) }
            }
        },
        confirmButton = { Button(onClick = { onSave(member.copy(name = name.trim(), wechatOpenId = openId.trim(), notify = notify)) }, enabled = name.isNotBlank()) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        shape = RoundedCornerShape(24.dp),
        containerColor = com.starin.qin.deux.nativeapp.ui.theme.Canvas,
        tonalElevation = 0.dp,
    )
}

@Composable
private fun DishEditorDialog(dish: MenuDish?, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf(dish?.name.orEmpty()) }
    var category by remember { mutableStateOf(dish?.category ?: "家常菜") }
    var description by remember { mutableStateOf(dish?.description.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (dish == null) "添加菜品" else "编辑菜品") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("菜名") }, shape = RoundedCornerShape(13.dp), colors = DeuxFieldColors)
                OutlinedTextField(category, { category = it }, label = { Text("分类") }, shape = RoundedCornerShape(13.dp), colors = DeuxFieldColors)
                OutlinedTextField(description, { description = it }, label = { Text("描述（可选）") }, shape = RoundedCornerShape(13.dp), colors = DeuxFieldColors)
            }
        },
        confirmButton = { Button(onClick = { onSave(name.trim(), category.trim(), description.trim()) }, enabled = name.isNotBlank() && category.isNotBlank()) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        shape = RoundedCornerShape(24.dp),
        containerColor = com.starin.qin.deux.nativeapp.ui.theme.Canvas,
        tonalElevation = 0.dp,
    )
}
