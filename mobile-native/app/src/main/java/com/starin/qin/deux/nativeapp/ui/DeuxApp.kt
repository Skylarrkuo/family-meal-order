package com.starin.qin.deux.nativeapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starin.qin.deux.nativeapp.ui.theme.Canvas
import com.starin.qin.deux.nativeapp.ui.theme.Ink
import com.starin.qin.deux.nativeapp.ui.theme.MutedInk
import com.starin.qin.deux.nativeapp.ui.theme.Rose
import com.starin.qin.deux.nativeapp.ui.theme.Sun
import com.starin.qin.deux.nativeapp.ui.theme.Violet

@Composable
fun DeuxApp(viewModel: DeuxViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        PaperBackdrop()
        when {
            state.checkingSession -> NativeSplash()
            !state.authenticated -> LoginScreen(state, viewModel::login, viewModel::restoreSession)
            else -> MainShell(state, viewModel)
        }
    }
}

@Composable
private fun NativeSplash() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DoubleRingMark(Modifier.size(112.dp))
            Spacer(Modifier.height(20.dp))
            Text("正在摆好两个人的餐桌", color = MutedInk, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LoginScreen(state: DeuxUiState, onLogin: (String) -> Unit, onRetry: () -> Unit) {
    var password by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    Box(Modifier.fillMaxSize().imePadding().padding(horizontal = 22.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Rose.copy(alpha = 0.20f), size.minDimension * 0.19f, Offset(0f, size.height * 0.16f))
            drawCircle(Sun.copy(alpha = 0.24f), size.minDimension * 0.17f, Offset(size.width, size.height * 0.84f))
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                HardShadowCard(
                    modifier = Modifier.fillMaxWidth(),
                    shadow = Violet,
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = 24.dp,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier.size(76.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White,
                            shadowElevation = 8.dp,
                        ) { DoubleRingMark(Modifier.padding(8.dp)) }
                        Spacer(Modifier.height(20.dp))
                        Text("DEUX · TWO OF US", style = MaterialTheme.typography.labelMedium, color = Violet)
                        Text("进入双人份", style = MaterialTheme.typography.displaySmall, color = Ink)
                        Text("输入我们约定的密码，继续决定今天吃什么。", color = MutedInk, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(22.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.busy,
                            singleLine = true,
                            label = { Text("共享密码") },
                            placeholder = { Text("输入只有你们知道的密码") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus(); onLogin(password) }),
                            shape = RoundedCornerShape(14.dp),
                            colors = DeuxFieldColors,
                        )
                        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 10.dp)) }
                        Spacer(Modifier.height(14.dp))
                        DeuxPrimaryButton(
                            text = if (state.busy) "正在开门…" else "一起开饭",
                            onClick = { focusManager.clearFocus(); onLogin(password) },
                            enabled = password.isNotBlank() && !state.busy,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                        )
                        if (state.error?.contains("连接") == true) {
                            DeuxPrimaryButton("重新连接", onRetry, Modifier.fillMaxWidth().padding(top = 8.dp), color = Ink)
                        }
                    }
                }
            }
        }
    }
}

private data class NativeTab(val label: String, val icon: ImageVector)

@Composable
private fun MainShell(state: DeuxUiState, viewModel: DeuxViewModel) {
    val tabs = remember {
        listOf(
            NativeTab("餐桌", Icons.Filled.Home),
            NativeTab("喜欢", Icons.Filled.FavoriteBorder),
            NativeTab("回忆", Icons.Filled.Face),
            NativeTab("月报", Icons.Filled.Star),
            NativeTab("设置", Icons.Filled.Settings),
        )
    }
    var selected by remember { mutableIntStateOf(0) }
    var showHistory by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val notice = state.error ?: state.message
    BackHandler(showHistory) { showHistory = false }
    LaunchedEffect(notice) {
        if (notice != null) {
            snackbar.showSnackbar(notice)
            viewModel.clearNotice()
        }
    }
    LaunchedEffect(selected, showHistory) {
        when {
            showHistory -> viewModel.loadHistory()
            selected == 2 -> viewModel.loadMemories()
            selected == 3 -> viewModel.loadRecap()
            selected == 4 -> viewModel.loadSettings()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(horizontal = 16.dp)) },
        topBar = { DeuxTopBar(state, viewModel) },
        bottomBar = {
            FloatingBottomNav(tabs, selected) { index ->
                selected = index
                showHistory = false
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                showHistory -> HistoryScreen(state, viewModel, startInRecap = false)
                selected == 0 -> TableScreen(state, viewModel, onOpenHistory = { showHistory = true })
                selected == 1 -> FavoritesScreen(state, viewModel)
                selected == 2 -> MemoriesScreen(state, viewModel)
                selected == 3 -> HistoryScreen(state, viewModel, startInRecap = true)
                else -> SettingsScreen(state, viewModel)
            }
            if (state.busy) {
                Box(Modifier.fillMaxSize().background(Canvas.copy(alpha = 0.58f)), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Violet)
                }
            }
        }
    }
}

@Composable
private fun DeuxTopBar(state: DeuxUiState, viewModel: DeuxViewModel) {
    val members = state.bootstrap?.members?.filter { it.active }.orEmpty()
    val selected = members.find { it.id == state.currentMemberId }
    var expanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Canvas.copy(alpha = 0.97f),
        border = androidx.compose.foundation.BorderStroke(0.dp, Color.Transparent),
        shadowElevation = 2.dp,
    ) {
        Row(
            Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DoubleRingMark(Modifier.size(49.dp))
            Column(Modifier.weight(1f)) {
                Text("DEUX · TWO OF US", style = MaterialTheme.typography.labelMedium, color = Violet)
                Text("双人份", style = MaterialTheme.typography.titleLarge, color = Ink)
            }
            Box {
                Row(
                    Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White)
                        .border(2.dp, Ink, RoundedCornerShape(999.dp))
                        .clickable { expanded = true }.padding(5.dp, 5.dp, 8.dp, 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AvatarStamp(selected?.name ?: "我", true)
                    Text(selected?.name ?: "我是谁", Modifier.padding(start = 7.dp), fontWeight = FontWeight.ExtraBold)
                    Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(18.dp))
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    members.forEach { member ->
                        DropdownMenuItem(
                            text = { Text(member.name, fontWeight = FontWeight.Bold) },
                            leadingIcon = { AvatarStamp(member.name, member.id == state.currentMemberId) },
                            onClick = { viewModel.selectMember(member.id); expanded = false },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingBottomNav(tabs: List<NativeTab>, selected: Int, onSelect: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp)) {
        Box(
            Modifier.fillMaxWidth().padding(start = 5.dp, top = 5.dp)
                .height(68.dp).background(Ink, RoundedCornerShape(24.dp)),
        )
        Surface(
            modifier = Modifier.fillMaxWidth().height(68.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(2.dp, Ink),
        ) {
            Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                tabs.forEachIndexed { index, tab ->
                    val active = selected == index
                    Column(
                        Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(16.dp))
                            .background(if (active) Violet else Color.Transparent)
                            .clickable { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(tab.icon, tab.label, Modifier.size(22.dp), tint = if (active) Color.White else MutedInk)
                        Text(tab.label, color = if (active) Color.White else MutedInk, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun DoubleRingMark(modifier: Modifier = Modifier) {
    Canvas(modifier.semantics { contentDescription = "双人份双环标志" }) {
        val stroke = size.minDimension * 0.095f
        val radius = size.minDimension * 0.23f
        val ringY = size.height * 0.38f
        drawCircle(Violet, radius, Offset(size.width * 0.38f, ringY), style = Stroke(stroke))
        drawCircle(Rose, radius, Offset(size.width * 0.62f, ringY), style = Stroke(stroke))
        val railY = size.height * 0.76f
        drawLine(Ink, Offset(size.width * 0.16f, railY), Offset(size.width * 0.84f, railY), strokeWidth = stroke * 0.72f, cap = StrokeCap.Round)
        drawCircle(Ink, stroke * 0.72f, Offset(size.width * 0.5f, railY))
        drawCircle(Sun, stroke * 0.46f, Offset(size.width * 0.5f, railY))
    }
}
